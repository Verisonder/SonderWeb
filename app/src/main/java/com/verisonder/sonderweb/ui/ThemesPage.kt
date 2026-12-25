package com.verisonder.sonderweb.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.BrightnessAuto
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.FilterNone
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.verisonder.sonderweb.browser.Browser
import com.verisonder.sonderweb.core.Edge
import com.verisonder.sonderweb.core.SonderThemes
import com.verisonder.sonderweb.core.ThemePart
import com.verisonder.sonderweb.core.ThemeSpec
import com.verisonder.sonderweb.data.AppTheme
import kotlinx.coroutines.launch

/** The size, in dp, of the phone a small picture of a theme shows. */
internal const val PHONE_W = 392f
internal const val PHONE_H = 780f

/** Uses exactly these parts, everywhere at once. */
internal fun use(ui: UiState, parts: Map<ThemePart, ThemeSpec>) {
    AppTheme.use(parts)
    Browser.applySettings()
    Browser.host?.applySystemBars()
    ui.themeVersion++
}

/** The same, saying [what] happened, with a way back. */
internal fun change(ui: UiState, parts: Map<ThemePart, ThemeSpec>, what: String) {
    val before = AppTheme.parts
    if (before == parts) return
    use(ui, parts)
    val note = if (parts.isNotEmpty() && Browser.current?.isPrivate == true) ". Private tabs keep their own look" else ""
    Browser.host?.toast(what + note, "Undo") { use(ui, before) }
}

private fun turnOff(ui: UiState) = change(ui, emptyMap(), "SonderWeb's own look is on")

/** What's in use, in a word: the theme, or that it's a mix. */
private fun inUse(): String {
    val t = AppTheme.themes
    return when (t.size) {
        0 -> "SonderWeb"
        1 -> t[0].name
        else -> "Your own mix"
    }
}

/** Who made it; without a name it's one of yours. */
internal fun byLine(t: ThemeSpec?): String = "by " + (t?.author ?: SonderThemes.AUTHOR).ifEmpty { "you" }

/** The parts [t] can give (null: the ones to give back to SonderWeb's own look). */
internal fun offered(t: ThemeSpec?): List<ThemePart> = ThemePart.entries.filter { part ->
    when {
        t == null -> part in AppTheme.parts
        part == ThemePart.BEHAVIOR -> t.behavior.any
        else -> true
    }
}

private fun nameOf(part: ThemePart): String = when (part) {
    ThemePart.COLORS -> "Colours"
    ThemePart.FONT -> "Font"
    ThemePart.BAR -> "Address bar and buttons"
    ThemePart.MENU -> "Menu"
    ThemePart.TABS -> "Tab list"
    ThemePart.START -> "Start page"
    ThemePart.SETTINGS -> "Settings"
    ThemePart.BEHAVIOR -> "Swipes and long presses"
    ThemePart.WIDGET -> "Search widget"
    ThemePart.SEARCH -> "Search page"
}

private fun about(part: ThemePart, t: ThemeSpec?): String? = when (part) {
    ThemePart.BEHAVIOR -> t?.behavior?.let { b ->
        listOfNotNull(
            "swipe the bar up for tabs".takeIf { b.swipeUpTabs },
            "hold the address to copy it".takeIf { b.holdToCopy },
            "jump to bottom or top in the menu".takeIf { b.jumps },
        ).joinToString(", ").replaceFirstChar { it.uppercase() }
    }
    ThemePart.WIDGET -> if (t == null) null else "On your home screen, now or when you add it"
    ThemePart.SEARCH -> if (t == null) null else "DuckDuckGo's results"
    ThemePart.BAR -> if (t == null) null else "Where it sits, its buttons and the search box"
    else -> null
}

/** Asked before a theme goes on: all of it, or only the parts you tick. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ThemeSheet(ui: UiState, theme: ThemeSpec?, onDone: () -> Unit) {
    val p = LocalPalette.current
    val state = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    val list = remember { offered(theme) }
    // Already on: ticked are the parts it has now.
    var ticked by remember {
        val has = AppTheme.parts.filterValues { it.id == theme?.id && it.author == theme.author }.keys
        mutableStateOf(if (has.isEmpty()) list.toSet() else has.toSet())
    }
    var choosing by remember { mutableStateOf(false) }
    val name = theme?.name ?: "SonderWeb"
    val apply: (Set<ThemePart>) -> Unit = { chosen ->
        scope.launch { state.hide() }.invokeOnCompletion {
            onDone()
            val next = if (theme == null) {
                AppTheme.parts - chosen
            } else {
                // Parts it had and you unticked go back; other themes keep theirs.
                AppTheme.parts.filterValues { it.id != theme.id || it.author != theme.author } + chosen.associateWith { theme }
            }
            change(ui, next, if (chosen.isEmpty()) "$name is off" else if (chosen.size == list.size) "$name is on" else "Parts of $name are on")
        }
    }
    ModalBottomSheet(onDismissRequest = onDone, sheetState = state, containerColor = p.bg, contentColor = p.text, dragHandle = null) {
        Column(Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 24.dp, bottom = 20.dp)) {
            Text(name, color = p.text, fontSize = 22.sp, fontWeight = FontWeight.Medium)
            Text(byLine(theme), color = p.faint, fontSize = 14.sp, modifier = Modifier.padding(top = 2.dp))
            if (theme != null && theme.about.isNotEmpty()) {
                Text(theme.about, color = p.text, fontSize = 15.sp, lineHeight = 21.sp, modifier = Modifier.padding(top = 10.dp))
            }
            AnimatedVisibility(choosing, modifier = Modifier.weight(1f, fill = false)) {
                Column(Modifier.padding(top = 14.dp).verticalScroll(rememberScrollState())) {
                    list.forEach { part ->
                        val on = part in ticked
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .toggleable(on, role = Role.Checkbox) { ticked = if (it) ticked + part else ticked - part }
                                .padding(vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(nameOf(part), color = p.text, fontSize = 16.sp)
                                about(part, theme)?.let { Text(it, color = p.faint, fontSize = 13.sp, lineHeight = 18.sp) }
                            }
                            Spacer(Modifier.width(12.dp))
                            Checkbox(on, null, colors = CheckboxDefaults.colors(checkedColor = p.accentInk, uncheckedColor = p.mute, checkmarkColor = p.bg))
                        }
                    }
                }
            }
            Spacer(Modifier.height(20.dp))
            if (choosing) {
                SheetAction(if (ticked.isEmpty() && theme != null) "Turn off $name" else "Apply selected", main = true, enabled = ticked.isNotEmpty() || AppTheme.parts.values.any { it.id == theme?.id }) { apply(ticked) }
            } else {
                SheetAction("Apply all", main = true) { apply(list.toSet()) }
                Spacer(Modifier.height(10.dp))
                SheetAction("Choose what to apply", main = false) { choosing = true }
            }
        }
    }
}

@Composable
private fun SheetAction(label: String, main: Boolean, enabled: Boolean = true, onClick: () -> Unit) {
    val p = LocalPalette.current
    Box(
        Modifier
            .fillMaxWidth()
            .height(52.dp)
            .alpha(if (enabled) 1f else 0.4f)
            .clip(RoundedCornerShape(26.dp))
            .background(if (main) p.accent else p.field)
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { Text(label, color = if (main) p.onAccent else p.text, fontSize = 16.sp, fontWeight = FontWeight.Medium) }
}

/** Settings › Appearance: the look in use, themes to pick from, and your own. */
@Composable
internal fun AppearancePage(ui: UiState, onThemes: () -> Unit, onMake: () -> Unit) {
    val p = LocalPalette.current
    val themes = AppTheme.themes
    Row(
        Modifier
            .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 18.dp)
            .fillMaxWidth()
            .settingsCard(18.dp)
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box {
            ThemePicture(
                ui,
                AppTheme.of(ThemePart.START),
                Modifier.width(44.dp).clip(RoundedCornerShape(8.dp)),
                bar = AppTheme.of(ThemePart.BAR),
                colors = AppTheme.of(ThemePart.COLORS),
                font = AppTheme.of(ThemePart.FONT),
            )
            // Nothing in the little picture itself reacts.
            Box(Modifier.matchParentSize().clickable(onClick = onThemes))
        }
        Spacer(Modifier.width(16.dp))
        Column(Modifier.weight(1f)) {
            Text("In use", color = p.faint, fontSize = 14.sp)
            Text(inUse(), color = p.text, fontSize = 17.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            when {
                themes.size > 1 -> Text(themes.joinToString(", ") { it.name }, color = p.faint, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                themes.size == 1 -> Text(byLine(themes[0]), color = p.faint, fontSize = 13.sp, maxLines = 1)
            }
        }
        if (themes.isNotEmpty()) {
            Text(
                "Turn off",
                color = p.accentInk,
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.clip(RoundedCornerShape(12.dp)).clickable { turnOff(ui) }.padding(horizontal = 12.dp, vertical = 10.dp),
            )
        }
    }

    LightOrDark(ui)
    Spacer(Modifier.height(18.dp))

    BigCard("Community themes", "Change how the whole browser looks, or only parts of it", onThemes) {
        // Three of them, fanned out.
        val fan = listOf(SonderThemes.Thumbline, SonderThemes.Sidecar, SonderThemes.Cartridge)
        val w = 116.dp
        listOf(-88.dp to -7f, 88.dp to 7f, 0.dp to 0f).forEachIndexed { i, (x, turn) ->
            ThemePicture(
                ui,
                fan[i],
                Modifier
                    .align(Alignment.TopCenter)
                    .offset(x = x, y = if (turn == 0f) 18.dp else 30.dp)
                    .rotate(turn)
                    // Taller than the card: it runs off the bottom, not half off the top.
                    .wrapContentHeight(Alignment.Top, unbounded = true)
                    .width(w)
                    .clip(RoundedCornerShape(16.dp))
                    .border(1.dp, p.line, RoundedCornerShape(16.dp)),
            )
        }
    }
    Spacer(Modifier.height(14.dp))
    BigCard("Make your own", "Build a theme of your own, with your picture and font", onMake) {
        val line = p.accentInk
        Box(
            Modifier
                .align(Alignment.TopCenter)
                .padding(start = 26.dp, end = 26.dp, top = 30.dp)
                .fillMaxWidth()
                .height(58.dp)
                .drawBehind {
                    drawRoundRect(
                        line,
                        cornerRadius = CornerRadius(size.height / 2),
                        style = Stroke(2.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(7.dp.toPx(), 5.dp.toPx()))),
                    )
                },
        ) {
            Row(
                Modifier.padding(start = 9.dp, top = 9.dp).width(210.dp).height(40.dp).clip(RoundedCornerShape(20.dp)).background(p.line).padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Outlined.Lock, null, tint = p.text, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(9.dp))
                Text("Address", color = p.text, fontSize = 15.sp)
            }
            Box(
                Modifier.align(Alignment.CenterEnd).offset(x = (-10).dp, y = 8.dp).rotate(9f).size(50.dp).clip(RoundedCornerShape(16.dp)).background(p.accent),
                contentAlignment = Alignment.Center,
            ) { Icon(Icons.Outlined.FilterNone, null, tint = p.onAccent, modifier = Modifier.size(22.dp)) }
        }
        Row(Modifier.align(Alignment.TopCenter).padding(top = 110.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            listOf(Icons.Outlined.Add, Icons.Outlined.BookmarkBorder, Icons.Outlined.Translate, Icons.Outlined.MoreHoriz).forEach {
                Box(Modifier.size(50.dp).clip(RoundedCornerShape(16.dp)).background(p.line), contentAlignment = Alignment.Center) {
                    Icon(it, null, tint = p.text, modifier = Modifier.size(22.dp))
                }
            }
        }
    }
}

/** Follow the phone, always light or always dark: for SonderWeb's own look and themes with both. */
@Composable
private fun LightOrDark(ui: UiState) {
    val p = LocalPalette.current
    val prefs = Browser.prefs
    val now = ui.themeVersion.let { prefs.theme }
    val round = RoundedCornerShape((minOf(LocalSettingsLook.current?.surface?.corner ?: 18, 28) - 6).coerceAtLeast(0).dp)
    Row(
        Modifier.padding(horizontal = 16.dp).fillMaxWidth().settingsCard(18.dp).padding(6.dp).selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        listOf(
            Triple(0, "System", Icons.Outlined.BrightnessAuto),
            Triple(1, "Light", Icons.Outlined.LightMode),
            Triple(2, "Dark", Icons.Outlined.DarkMode),
        ).forEach { (value, name, icon) ->
            // (3: dark, as an old version saved it.)
            val on = now == value || (value == 2 && now == 3)
            val ink = if (on) p.onAccent else p.text
            Row(
                Modifier
                    .weight(1f)
                    .height(46.dp)
                    .clip(round)
                    .then(if (on) Modifier.background(p.accent) else Modifier)
                    .selectable(on, role = Role.RadioButton) {
                        prefs.theme = value
                        Browser.applySettings()
                        Browser.host?.applySystemBars()
                        ui.themeVersion++
                    },
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(icon, null, tint = ink, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text(name, color = ink, fontSize = 15.sp, fontWeight = FontWeight.Medium, maxLines = 1)
            }
        }
    }
}

@Composable
private fun BigCard(title: String, sub: String, onClick: () -> Unit, picture: @Composable androidx.compose.foundation.layout.BoxScope.() -> Unit) {
    val p = LocalPalette.current
    Box(Modifier.padding(horizontal = 16.dp).fillMaxWidth().settingsCard(24.dp)) {
        Column {
            Box(Modifier.fillMaxWidth().height(186.dp).then(if (LocalSettingsLook.current == null) Modifier.clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)) else Modifier.clipToBounds()).background(p.card), content = picture)
            Row(Modifier.padding(horizontal = 20.dp, vertical = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(title, color = p.text, fontSize = 18.sp, fontWeight = FontWeight.Medium)
                    Spacer(Modifier.height(3.dp))
                    Text(sub, color = p.faint, fontSize = 14.sp, lineHeight = 19.sp)
                }
                Spacer(Modifier.width(12.dp))
                Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, null, tint = p.mute, modifier = Modifier.size(24.dp))
            }
        }
        // The whole card is one button; nothing in the pictures reacts.
        Box(Modifier.matchParentSize().clickable(onClick = onClick))
    }
}

/** Settings › Appearance › Community themes: tap one, then all of it or only some parts. */
@Composable
internal fun ThemesPage(ui: UiState) {
    val p = LocalPalette.current
    // The one you tapped; [null] inside is SonderWeb's own look.
    var asking by remember { mutableStateOf<List<ThemeSpec?>>(emptyList()) }
    asking.forEach { ThemeSheet(ui, it) { asking = emptyList() } }
    GroupTitle("Official")
    (listOf<ThemeSpec?>(null) + SonderThemes.all).chunked(2).forEach { line ->
        Row(
            Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, bottom = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            line.forEach { t ->
                val on = if (t == null) AppTheme.parts.isEmpty() else AppTheme.themes.any { it.id == t.id && it.author == t.author }
                val shape = RoundedCornerShape(20.dp)
                Column(Modifier.weight(1f)) {
                    Box(Modifier.fillMaxWidth().clip(shape).border(if (on) 3.dp else 1.dp, if (on) p.accentInk else p.line, shape)) {
                        ThemePicture(ui, t, Modifier.fillMaxWidth().padding(if (on) 3.dp else 1.dp).clip(RoundedCornerShape(18.dp)))
                        if (on) {
                            Box(
                                Modifier.align(Alignment.TopEnd).padding(12.dp).size(28.dp).clip(CircleShape).background(p.accent),
                                contentAlignment = Alignment.Center,
                            ) { Icon(Icons.Outlined.Check, "In use", tint = p.onAccent, modifier = Modifier.size(18.dp)) }
                        }
                        Box(Modifier.matchParentSize().clickable { if (t != null || AppTheme.parts.isNotEmpty()) asking = listOf(t) })
                    }
                    Text(
                        t?.name ?: "SonderWeb",
                        color = p.text,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(start = 4.dp, top = 10.dp),
                    )
                    Text(
                        "by " + (t?.author ?: SonderThemes.AUTHOR),
                        color = p.faint,
                        fontSize = 13.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(start = 4.dp, top = 1.dp),
                    )
                }
            }
            if (line.size == 1) Spacer(Modifier.weight(1f))
        }
    }
    Hint("Private tabs always keep their own look.")
}

/** On Make your own while a theme is on: why some choices don't show, and the way back. */
@Composable
internal fun ThemeInTheWay(ui: UiState) {
    if (AppTheme.parts.isEmpty()) return
    val p = LocalPalette.current
    Row(
        Modifier
            .padding(start = 16.dp, end = 16.dp, top = 8.dp)
            .fillMaxWidth()
            .settingsCard(18.dp)
            .padding(start = 20.dp, end = 8.dp, top = 12.dp, bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            inUse() + " is on. The parts it covers are used instead of the choices here.",
            color = p.text,
            fontSize = 14.sp,
            lineHeight = 19.sp,
            modifier = Modifier.weight(1f),
        )
        Text(
            "Turn off",
            color = p.accentInk,
            fontSize = 15.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.clip(RoundedCornerShape(12.dp)).clickable { turnOff(ui) }.padding(horizontal = 12.dp, vertical = 10.dp),
        )
    }
}

/** The accent for text and thin lines on [Palette.bg] and [Palette.field]: a theme's accent can be
 *  too close to them to read, then it's the text's own colour. */
internal val Palette.accentInk: androidx.compose.ui.graphics.Color
    get() = if (com.verisonder.sonderweb.core.contrast(accent.argb(), field.argb()) >= 3.0) accent else text

private fun androidx.compose.ui.graphics.Color.argb(): Int =
    android.graphics.Color.argb(255, (red * 255).toInt(), (green * 255).toInt(), (blue * 255).toInt())

/**
 * The theme's real start page and bar, drawn small (null: SonderWeb's own look, as you've set it).
 * [modifier] gives it a width; the height follows. The rest can come from other themes.
 */
@Composable
internal fun ThemePicture(
    ui: UiState,
    start: ThemeSpec?,
    modifier: Modifier,
    bar: ThemeSpec? = start,
    colors: ThemeSpec? = start,
    font: ThemeSpec? = start,
    // In light or dark colours, like the browser itself.
    dark: Boolean = AppTheme.dark,
    /** How high the phone in it is, in dp: a lower one for a wide picture. */
    high: Float = PHONE_H,
    over: (@Composable BoxScope.() -> Unit)? = null,
) {
    val prefs = Browser.prefs
    @Suppress("NAME_SHADOWING") val start = remember(start, dark) { start?.shown(dark) }
    @Suppress("NAME_SHADOWING") val bar = remember(bar, dark) { bar?.shown(dark) }
    val palette = colors?.let { paletteOf(it.shown(dark)) } ?: paletteFor(prefs.theme, prefs.pureBlack)
    BoxWithConstraints(modifier.aspectRatio(PHONE_W / high)) {
        val scale = maxWidth.value / PHONE_W
        CompositionLocalProvider(
            LocalPalette provides palette,
            LocalTextStyle provides LocalTextStyle.current.copy(fontFamily = fontOf(font)),
        ) {
            Scaled(scale) {
                // (The phone in the picture has no gesture bar or camera hole.)
                Box(Modifier.fillMaxSize().background(palette.bg).consumeWindowInsets(WindowInsets.safeDrawing)) {
                    val tab = Browser.tabs.firstOrNull { !it.isPrivate }
                    if (start != null) ThemeStart(ui, null, start, bar, small = true) else if (tab != null) StartPage(ui, preview = tab, theme = null)
                    if (bar != null) {
                        var barPx by remember(bar.id) { mutableIntStateOf(0) }
                        val main = bar.mainStrip
                        Box(Modifier.align(bar.stripSpot(main)).onSizeChanged { barPx = it.height }) { ThemeStrip(ui, null, bar, main) }
                        ThemeStrips(ui, null, bar, bottomPx = if (main.edge == Edge.BOTTOM) barPx else 0, away = { 0f }) { }
                    } else if (tab != null) {
                        StartControls(ui, tab, Modifier.align(Alignment.BottomEnd).padding(14.dp))
                    }
                    over?.invoke(this)
                }
            }
        }
    }
}
