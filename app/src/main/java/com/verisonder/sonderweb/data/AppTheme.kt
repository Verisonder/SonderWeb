package com.verisonder.sonderweb.data

import android.content.Context
import android.content.res.Configuration
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.verisonder.sonderweb.browser.Browser
import com.verisonder.sonderweb.browser.Look
import com.verisonder.sonderweb.core.SonderThemes
import com.verisonder.sonderweb.core.ThemeFont
import com.verisonder.sonderweb.core.ThemePart
import com.verisonder.sonderweb.core.ThemeSpec
import com.verisonder.sonderweb.core.safe
import com.verisonder.sonderweb.ui.SearchWidget
import com.verisonder.sonderweb.ui.WidgetLook
import org.json.JSONArray
import org.json.JSONObject

/**
 * The themes in use, part by part: usually all from one, but the menu can come from one theme and
 * the colours from another. A part that isn't here has SonderWeb's own look. Private tabs always
 * keep their own.
 */
object AppTheme {
    var parts: Map<ThemePart, ThemeSpec> by mutableStateOf(emptyMap())
        private set

    /** Whether themes that have both are in their dark colours: Settings › Theme, or the phone. */
    var dark by mutableStateOf(false)
        private set

    /** [Prefs.theme] as the widgets were last drawn for. */
    private var drawnFor = -1

    /** The same, each in its colours of the moment and knowing the font that's really in use (not
     *  necessarily its own). */
    private var dressed: Map<ThemePart, ThemeSpec> by mutableStateOf(emptyMap())

    /** The theme [part] comes from; null = SonderWeb's own look. */
    fun of(part: ThemePart): ThemeSpec? = dressed[part]

    /** The themes in use, each once. */
    val themes: List<ThemeSpec> get() = parts.values.distinctBy { it.id to it.author }

    /** The themes from last time, once the settings are there. */
    fun load() {
        parts = runCatching { read(Browser.prefs.look) }.getOrDefault(emptyMap())
        drawnFor = Browser.prefs.theme
        dark = isDark(Browser.app, drawnFor)
        dress()
    }

    /** Light or dark, by [theme] (as in [Prefs.theme]) and the phone. */
    fun isDark(context: Context, theme: Int): Boolean = when (theme) {
        1 -> false
        2, 3 -> true
        else -> context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK == Configuration.UI_MODE_NIGHT_YES
    }

    /** Settings › Theme or the phone's dark mode may have changed ([context] knows the phone's):
     *  themes and widgets follow. True if light turned dark or the other way round. */
    fun relight(context: Context = Browser.app): Boolean {
        val theme = Browser.prefs.theme
        val now = isDark(context, theme)
        val turned = now != dark
        if (turned) {
            dark = now
            dress()
        }
        if (theme != drawnFor || turned) {
            drawnFor = theme
            runCatching { SearchWidget.placed(Browser.app).forEach { SearchWidget.update(Browser.app, it) } }
        }
        return turned
    }

    /** The theme for widgets that aren't set up yet (the browser itself may not be running). */
    fun widget(context: Context): ThemeSpec? =
        runCatching { read(Prefs(context).look)[ThemePart.WIDGET] }.getOrNull()

    /** Uses exactly [next] from now on. */
    fun use(next: Map<ThemePart, ThemeSpec>) {
        val widget = parts[ThemePart.WIDGET]
        // (One that only says it's ours becomes the real one.)
        parts = next.mapValues { SonderThemes.latest(it.value.safe()) }
        Browser.prefs.look = write(parts)
        dress()
        behave()
        // Only when it's another one: a widget you've since given its own look keeps that.
        val now = parts[ThemePart.WIDGET]
        if (now != widget) runCatching { WidgetLook.dress(Browser.app, SearchWidget.placed(Browser.app), now) }
    }

    /** Settings › Font changed: without a theme's font, that one is in use. */
    fun dress() {
        val file = parts[ThemePart.FONT]?.fontFile.orEmpty()
        val font = parts[ThemePart.FONT]?.font ?: if (Browser.prefs.phoneFont) ThemeFont.PHONE else ThemeFont.INTER
        dressed = parts.mapValues { it.value.shown(dark).copy(font = font, fontFile = file) }
        Look.dress()
    }

    /**
     * Swipes and long presses are your own settings, which a theme switches on: what it switched on
     * is remembered, and goes off again with the theme. You can still change each one in Settings.
     */
    private fun behave() {
        val prefs = Browser.prefs
        val before = prefs.lookSwitched
        if ("swipe" in before) prefs.swipeUpTabs = false
        if ("copy" in before) prefs.holdToCopy = false
        if ("jumps" in before) prefs.menuJump = false
        val b = parts[ThemePart.BEHAVIOR]?.behavior
        val now = mutableSetOf<String>()
        if (b?.swipeUpTabs == true && !prefs.swipeUpTabs) {
            prefs.swipeUpTabs = true
            now += "swipe"
        }
        if (b?.holdToCopy == true && !prefs.holdToCopy) {
            prefs.holdToCopy = true
            now += "copy"
        }
        if (b?.jumps == true && !prefs.menuJump) {
            prefs.menuJump = true
            now += "jumps"
        }
        prefs.lookSwitched = now
    }

    private fun write(parts: Map<ThemePart, ThemeSpec>): String {
        if (parts.isEmpty()) return ""
        val themes = parts.values.distinct()
        val which = JSONObject()
        parts.forEach { (part, t) -> which.put(part.name, themes.indexOf(t)) }
        return JSONObject().put("version", 3).put("themes", JSONArray().also { a -> themes.forEach { a.put(ThemeFile.json(it)) } }).put("parts", which).toString()
    }

    private fun read(text: String): Map<ThemePart, ThemeSpec> {
        if (text.isEmpty()) return emptyMap()
        val o = JSONObject(text)
        val list = o.optJSONArray("themes")
        if (list == null) {
            // One whole theme, as the first test build saved it.
            val t = ThemeFile.read(text)?.let { SonderThemes.latest(it) } ?: return emptyMap()
            return ThemePart.entries.filter { it != ThemePart.BEHAVIOR && it != ThemePart.WIDGET }.associateWith { t }
        }
        // Saved before themes had a search page: it goes with the colours.
        val old = o.optInt("version") < 2
        // And before the start page's icons were a part of their own: they go with it.
        val older = o.optInt("version") < 3
        val themes = (0 until list.length()).map { i -> ThemeFile.read(list.getJSONObject(i).toString())?.let { SonderThemes.latest(it) } }
        val which = o.getJSONObject("parts")
        return ThemePart.entries.mapNotNull { part ->
            val from = when {
                part == ThemePart.SEARCH && old -> ThemePart.COLORS
                part == ThemePart.ICONS && older -> ThemePart.START
                else -> part
            }
            if (!which.has(from.name)) return@mapNotNull null
            themes.getOrNull(which.getInt(from.name))?.let { part to it }
        }.toMap()
    }
}
