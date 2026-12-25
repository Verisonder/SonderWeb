package com.verisonder.sonderweb.data

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.verisonder.sonderweb.browser.Browser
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

    /** The same, each knowing the font that's really in use (not necessarily its own). */
    private var dressed: Map<ThemePart, ThemeSpec> by mutableStateOf(emptyMap())

    /** The theme [part] comes from; null = SonderWeb's own look. */
    fun of(part: ThemePart): ThemeSpec? = dressed[part]

    /** The themes in use, each once. */
    val themes: List<ThemeSpec> get() = parts.values.distinctBy { it.id to it.author }

    /** The themes from last time, once the settings are there. */
    fun load() {
        parts = runCatching { read(Browser.prefs.look) }.getOrDefault(emptyMap())
        dress()
    }

    /** Uses exactly [next] from now on. */
    fun use(next: Map<ThemePart, ThemeSpec>) {
        parts = next.mapValues { it.value.safe() }
        Browser.prefs.look = write(parts)
        dress()
        behave()
        runCatching { WidgetLook.dress(Browser.app, SearchWidget.placed(Browser.app), parts[ThemePart.WIDGET]?.colors) }
    }

    /** Settings › Font changed: without a theme's font, that one is in use. */
    fun dress() {
        val font = parts[ThemePart.FONT]?.font ?: if (Browser.prefs.phoneFont) ThemeFont.PHONE else ThemeFont.INTER
        dressed = parts.mapValues { it.value.copy(font = font) }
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
        return JSONObject().put("themes", JSONArray().also { a -> themes.forEach { a.put(ThemeFile.json(it)) } }).put("parts", which).toString()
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
        val themes = (0 until list.length()).map { i -> ThemeFile.read(list.getJSONObject(i).toString())?.let { SonderThemes.latest(it) } }
        val which = o.getJSONObject("parts")
        return ThemePart.entries.mapNotNull { part ->
            if (!which.has(part.name)) return@mapNotNull null
            themes.getOrNull(which.getInt(part.name))?.let { part to it }
        }.toMap()
    }
}
