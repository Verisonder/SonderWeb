package com.verisonder.sonderweb.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.Redo
import androidx.compose.material.icons.automirrored.outlined.Undo
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.ColorUtils
import com.verisonder.sonderweb.browser.Browser
import com.verisonder.sonderweb.core.BarPlace
import com.verisonder.sonderweb.core.ClockStyle
import com.verisonder.sonderweb.core.Fill
import com.verisonder.sonderweb.core.MenuStyle
import com.verisonder.sonderweb.core.SettingsStyle
import com.verisonder.sonderweb.core.Shade
import com.verisonder.sonderweb.core.SitesStyle
import com.verisonder.sonderweb.core.SonderThemes
import com.verisonder.sonderweb.core.StartArt
import com.verisonder.sonderweb.core.TabsStyle
import com.verisonder.sonderweb.core.ThemeChanges
import com.verisonder.sonderweb.core.ThemeFont
import com.verisonder.sonderweb.core.ThemeIcons
import com.verisonder.sonderweb.core.ThemePart
import com.verisonder.sonderweb.core.ThemeSpec
import com.verisonder.sonderweb.core.ThemeTint
import com.verisonder.sonderweb.core.of
import com.verisonder.sonderweb.core.place
import com.verisonder.sonderweb.core.placed
import com.verisonder.sonderweb.core.rounded
import com.verisonder.sonderweb.core.safe
import com.verisonder.sonderweb.core.styled
import com.verisonder.sonderweb.core.with
import com.verisonder.sonderweb.core.withArt
import com.verisonder.sonderweb.data.AppTheme
import com.verisonder.sonderweb.data.Community
import com.verisonder.sonderweb.data.MyThemes
import com.verisonder.sonderweb.data.ThemeFile
import com.verisonder.sonderweb.data.ThemeFiles
import kotlin.math.roundToInt
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import org.json.JSONObject

/** A theme while it's being made. [from]: what it started as; [isNew]: not saved before. */
class ThemeDraft(private val start: ThemeSpec, from: String, val isNew: Boolean) {
    var spec by mutableStateOf(start)
        private set
    var from by mutableStateOf(from)
    private var back by mutableStateOf<List<ThemeSpec>>(emptyList())
    private var ahead by mutableStateOf<List<ThemeSpec>>(emptyList())

    /** Counts jumps (Undo, another start): what's being slid starts over from the new values. */
    var jumps by mutableIntStateOf(0)
        private set
    private var before: ThemeSpec? = null

    val changed get() = back.isNotEmpty()
    val canRedo get() = ahead.isNotEmpty()

    /** Basic, Advanced or Code. */
    var level by mutableStateOf(Level.BASIC)

    /** Code with a mistake in it, and the theme it was written on: there again when you come back. */
    var rough: Pair<ThemeSpec, String>? = null

    /** While in Code: reads the text at once; false when something in it is wrong. */
    var check: (() -> Boolean)? = null

    fun set(next: ThemeSpec) {
        if (next == spec) return
        back = (back + spec).takeLast(100)
        ahead = emptyList()
        spec = next
    }

    /** While a finger is still sliding: shown at once, one step for Undo when it lets go ([settle]). */
    fun live(next: ThemeSpec) {
        if (before == null) before = spec
        spec = next
    }

    fun settle() {
        val b = before ?: return
        before = null
        if (b == spec) return
        back = (back + b).takeLast(100)
        ahead = emptyList()
    }

    fun undo() {
        settle()
        val last = back.lastOrNull() ?: return
        ahead = ahead + spec
        back = back.dropLast(1)
        spec = last
        jumps++
    }

    fun redo() {
        val next = ahead.lastOrNull() ?: return
        back = back + spec
        ahead = ahead.dropLast(1)
        spec = next
        jumps++
    }

    fun restart(next: ThemeSpec, name: String) {
        set(next.copy(id = spec.id, name = spec.name, author = "", credit = "", link = "", about = spec.about))
        from = name
        jumps++
    }

    /** Written down for when Android closes the app; "" while nothing has changed. */
    fun note(): String {
        if (spec == start) return ""
        // (A theme read back always has a name, so an empty one is kept beside it.)
        return JSONObject().put("start", ThemeFile.write(start)).put("start_name", start.name).put("now", ThemeFile.write(spec)).put("name", spec.name)
            .put("from", from).put("new", isNew).toString()
    }

    companion object {
        /** The draft in [note], as it was; null when there's none. */
        fun read(note: String): ThemeDraft? = runCatching {
            if (note.isEmpty()) return null
            val o = JSONObject(note)
            val now = ThemeFile.read(o.getString("now"))?.copy(name = o.getString("name")) ?: return null
            val start = ThemeFile.read(o.getString("start"))?.copy(name = o.getString("start_name")) ?: return null
            // The theme it changes may be deleted by now: then it's a new one.
            val new = o.getBoolean("new") || MyThemes.list.none { it.id == now.id }
            ThemeDraft(start, o.getString("from"), new).also { it.set(now) }
        }.getOrNull()
    }
}

enum class Level(val label: String) { BASIC("Basic"), ADVANCED("Advanced"), CODE("Code") }

/** Settings, or the theme editor in its place while there's a theme being made. */
@Composable
internal fun SettingsOrEditor(ui: UiState) {
    AnimatedContent(
        targetState = ui.draft,
        transitionSpec = { fadeIn(tween(200)).togetherWith(fadeOut(tween(140))) },
        label = "editor",
    ) { draft -> if (draft == null) SettingsScreen(ui) else ThemeEditor(ui, draft) }
}

/** SonderWeb's own colours and font around [content], whatever theme is on. */
@Composable
private fun OwnLook(ui: UiState, content: @Composable () -> Unit) {
    val prefs = Browser.prefs
    val palette = ui.themeVersion.let { paletteFor(prefs.theme, prefs.pureBlack) }
    CompositionLocalProvider(
        LocalPalette provides palette,
        LocalSettingsLook provides null,
        LocalTextStyle provides LocalTextStyle.current.copy(fontFamily = InterFonts),
        content = content,
    )
}

private fun leave(ui: UiState) {
    ui.settingsPage = "Make"
    Browser.prefs.themeDraft = ""
    ui.draft = null
}

/** Still what it started from, under another name: not a theme of your own yet. Says so. */
private fun untouched(draft: ThemeDraft): Boolean {
    // (A font of your own is a change, for you: only sharing leaves it out.)
    if (draft.spec.font == ThemeFont.OWN || !Community.isOurs(draft.spec)) return false
    Browser.host?.toast("Change something in it first")
    return true
}

/** Saves the theme and turns it on (or, if parts of it are on, those as they are now). */
private fun save(ui: UiState, draft: ThemeDraft, name: String) {
    if (untouched(draft)) return
    val saved = MyThemes.save(draft.spec.copy(name = name, author = ""))
    val used = AppTheme.parts.filterValues { it.id == saved.id }.keys
    val next = if (used.isEmpty()) offered(saved).associateWith { saved } else AppTheme.parts + used.associateWith { saved }
    leave(ui)
    change(ui, next, saved.name + " is on")
}

@Composable
private fun ThemeEditor(ui: UiState, draft: ThemeDraft) = OwnLook(ui) {
    val p = LocalPalette.current
    val ctx = LocalContext.current
    val t = draft.spec
    // As it will really be: unreadable text and impossible sizes put right.
    val shown = remember(t) { t.safe() }
    var dark by remember { mutableStateOf(AppTheme.dark) }
    var naming by remember { mutableStateOf(false) }
    var savingAfter by remember { mutableStateOf(false) }
    var leaving by remember { mutableStateOf(false) }
    var starting by remember { mutableStateOf(false) }
    var tint by remember { mutableStateOf<ThemeTint?>(null) }
    var more by remember { mutableStateOf(false) }
    val close = {
        // (Code with a mistake in it is a change too.)
        val read = draft.check?.invoke() != false
        if (draft.changed || !read) leaving = true else leave(ui)
    }
    BackHandler(onBack = close)
    // Noted as you go, a moment after each change.
    LaunchedEffect(draft) {
        var noted = false
        snapshotFlow { draft.spec }.collectLatest {
            delay(500)
            val note = draft.note()
            // (Nothing changed: an older unfinished one stays. Left already: nothing to keep.)
            if (ui.draft === draft && (noted || note.isNotEmpty())) {
                Browser.prefs.themeDraft = note
                noted = true
            }
        }
    }

    Column(Modifier.fillMaxSize().background(p.bg)) {
        Row(Modifier.fillMaxWidth().padding(start = 4.dp, end = 14.dp, top = 6.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButtonSmall(Icons.AutoMirrored.Outlined.ArrowBack, "Back", size = 48, onClick = close)
            Text(
                t.name.ifEmpty { "New theme" },
                color = p.text,
                fontSize = 20.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(onClickLabel = "Name and description") {
                        savingAfter = false
                        naming = true
                    }
                    .padding(horizontal = 6.dp, vertical = 10.dp),
            )
            Step(Icons.AutoMirrored.Outlined.Undo, "Undo", draft.changed) { draft.undo() }
            Step(Icons.AutoMirrored.Outlined.Redo, "Redo", draft.canRedo) { draft.redo() }
            Spacer(Modifier.width(6.dp))
            Box(
                Modifier.height(40.dp).clip(RoundedCornerShape(20.dp)).background(p.accent).clickable {
                    if (draft.check?.invoke() == false || untouched(draft)) return@clickable
                    if (draft.spec.name.isBlank()) {
                        savingAfter = true
                        naming = true
                    } else {
                        save(ui, draft, draft.spec.name)
                    }
                }.padding(horizontal = 20.dp),
                contentAlignment = Alignment.Center,
            ) { Text("Save", color = p.onAccent, fontSize = 15.sp, fontWeight = FontWeight.Medium) }
        }

        Row(
            Modifier.padding(horizontal = 16.dp).fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(p.card).padding(4.dp).selectableGroup(),
        ) {
            Level.entries.forEach { l ->
                val on = l == draft.level
                Box(
                    Modifier.weight(1f).height(40.dp).clip(RoundedCornerShape(20.dp)).background(if (on) p.accent else Color.Transparent).selectable(on, role = Role.Tab) { draft.level = l },
                    contentAlignment = Alignment.Center,
                ) { Text(l.label, color = if (on) p.onAccent else p.text, fontSize = 15.sp, fontWeight = FontWeight.Medium, maxLines = 1) }
            }
        }
        Spacer(Modifier.height(12.dp))
        if (draft.level == Level.ADVANCED) AdvancedEditor(ui, draft, shown, dark) { dark = !dark }
        if (draft.level == Level.CODE) CodeEditor(ui, draft, shown, dark) { dark = !dark }
        if (draft.level == Level.BASIC) {
            // The theme itself, always in sight: only what's under it scrolls.
            Row(
                Modifier.padding(horizontal = 16.dp).fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(p.card).padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.width(118.dp).clip(RoundedCornerShape(16.dp)).border(1.dp, p.line, RoundedCornerShape(16.dp))) {
                    ThemePicture(ui, shown, Modifier.fillMaxWidth(), dark = dark)
                    // Nothing in the little picture itself reacts.
                    Box(Modifier.matchParentSize().clickable(interactionSource = null, indication = null) { })
                }
                Spacer(Modifier.width(18.dp))
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Column {
                        Text("Started from", color = p.faint, fontSize = 13.sp)
                        Text(draft.from, color = p.text, fontSize = 17.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Wide("Change") { starting = true }
                    if (t.other != null) Wide(if (dark) "See it light" else "See it dark") { dark = !dark }
                    Wide(if (t.start.art == StartArt.PICTURE) "Other picture" else "Own picture") {
                        Browser.host?.pickFiles(arrayOf("image/*"), multiple = false) { uris ->
                            val uri = uris.firstOrNull() ?: return@pickFiles
                            ThemeFiles.addPicture(ctx, uri) { name ->
                                if (name == null) {
                                    Browser.host?.toast("Couldn't use that picture")
                                } else {
                                    draft.set(draft.spec.copy(start = draft.spec.start.copy(art = StartArt.PICTURE, picture = name)))
                                }
                            }
                        }
                    }
                }
            }

            Column(
                Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.ime))
                    .padding(bottom = 28.dp),
            ) {
                val colors = t.shown(dark).colors
                Label(if (t.other == null) "Colours" else if (dark) "Colours, dark version" else "Colours, light version")
                Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                    listOf(
                        ThemeTint.PAGE to "Page",
                        ThemeTint.BAR to "Bar",
                        ThemeTint.CARDS to "Cards",
                        ThemeTint.TEXT to "Text",
                        ThemeTint.ACCENT to "Accent",
                    ).forEach { (which, name) ->
                        ColorDot(Color(colors.of(which)), name, tint == which) { tint = if (tint == which) null else which }
                    }
                }
                AnimatedVisibility(tint != null) {
                    // Kept while it closes.
                    val which = remember { arrayOf(ThemeTint.PAGE) }.also { a -> tint?.let { a[0] = it } }[0]
                    ColorSliders(
                        key = listOf(which, dark, draft.jumps),
                        color = colors.of(which),
                        onLive = { draft.live(draft.spec.with(dark, which, it)) },
                        onDone = { draft.settle() },
                    )
                }
                if (shown.shown(dark).colors.text != colors.text) {
                    Note("Your text colour can't be read on these colours, so it's shown in black or white.")
                }

                Label("Font")
                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 18.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    val fonts = listOf(ThemeFont.INTER, ThemeFont.MANROPE, ThemeFont.PIXEL, ThemeFont.BRICOLAGE, ThemeFont.DOTS, ThemeFont.PHONE) +
                        if (t.fontFile.isNotEmpty()) listOf(ThemeFont.OWN) else emptyList()
                    fonts.forEach { f -> FontChip(t.copy(font = f), t.font == f) { draft.set(t.copy(font = f)) } }
                    Box(
                        Modifier.size(54.dp).clip(RoundedCornerShape(16.dp)).border(1.5.dp, p.line, RoundedCornerShape(16.dp)).clickable {
                            Browser.host?.pickFiles(arrayOf("font/*", "application/x-font-ttf", "application/x-font-otf", "application/vnd.ms-opentype", "application/octet-stream"), multiple = false) { uris ->
                                val uri = uris.firstOrNull() ?: return@pickFiles
                                ThemeFiles.addFont(ctx, uri) { name ->
                                    if (name == null) {
                                        Browser.host?.toast("That isn't a font SonderWeb can use (TTF or OTF)")
                                    } else {
                                        draft.set(draft.spec.copy(font = ThemeFont.OWN, fontFile = name))
                                    }
                                }
                            }
                        },
                        contentAlignment = Alignment.Center,
                    ) { Icon(Icons.Outlined.Add, "Your own font", tint = p.accent, modifier = Modifier.size(24.dp)) }
                }

                Label("Roundness")
                Amount(t.surface.corner, 0..40, onLive = { draft.live(draft.spec.rounded(it)) }) { draft.settle() }

                Label("Bar")
                Picks(listOf("Bottom" to BarPlace.BOTTOM, "Top" to BarPlace.TOP, "Side" to BarPlace.SIDE), t.place) { draft.set(t.placed(it)) }

                Row(
                    Modifier
                        .padding(start = 18.dp, end = 18.dp, top = 20.dp)
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(p.field)
                        .clickable { more = !more }
                        .padding(horizontal = 18.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Icons, clock, menu, tabs and more", color = p.text, fontSize = 16.sp, modifier = Modifier.weight(1f))
                    Icon(Icons.Outlined.ExpandMore, if (more) "Close" else "Open", tint = p.mute, modifier = Modifier.size(22.dp).rotate(if (more) 180f else 0f))
                }
                AnimatedVisibility(more) { Column { More(draft, t) } }
            }
        }
    }

    if (starting) StartSheet(ui, onDismiss = { starting = false }) {
        starting = false
        draft.restart(it, it.name)
    }
    if (naming) {
        NameDialog(t.name, t.about, if (savingAfter) "Save" else "Done", onDismiss = { naming = false }) { name, about ->
            naming = false
            draft.set(draft.spec.copy(name = name, about = about))
            if (savingAfter) save(ui, draft, name)
        }
    }
    if (leaving) {
        AlertDialog(
            onDismissRequest = { leaving = false },
            containerColor = p.card,
            title = { Text("Save your changes?", color = p.text) },
            text = { Text(if (draft.isNew) "This theme isn't saved yet." else "The changes to ${t.name} aren't saved yet.", color = p.mute) },
            confirmButton = {
                TextButton({
                    leaving = false
                    if (draft.check?.invoke() == false || untouched(draft)) return@TextButton
                    if (draft.spec.name.isBlank()) {
                        savingAfter = true
                        naming = true
                    } else {
                        save(ui, draft, draft.spec.name)
                    }
                }) { Text("Save", color = p.accent) }
            },
            dismissButton = {
                TextButton({
                    leaving = false
                    leave(ui)
                }) { Text("Don't save", color = p.danger) }
            },
        )
    }
}

/** What isn't needed for a first theme. */
@Composable
private fun ColumnScope.More(draft: ThemeDraft, t: ThemeSpec) {
    Label("Icons")
    Picks(listOf("SonderWeb" to ThemeIcons.SONDER, "Line" to ThemeIcons.LINE, "Bold" to ThemeIcons.BOLD, "Pixel" to ThemeIcons.PIXEL), t.icons) { draft.set(t.copy(icons = it)) }

    Label("Lines around things")
    Picks(listOf("None" to 0, "Thin" to 1, "Medium" to 2, "Thick" to 3), t.surface.border) { draft.set(t.copy(surface = t.surface.copy(border = it))) }

    Label("Shadow")
    Picks(listOf("None" to Shade.NONE, "Soft" to Shade.SOFT, "Hard" to Shade.HARD), t.surface.shade) { draft.set(t.copy(surface = t.surface.copy(shade = it))) }

    Label("Bar and buttons")
    Picks(listOf("Solid" to Fill.SOLID, "Glass" to Fill.GLASS), t.surface.fill) { draft.set(t.copy(surface = t.surface.copy(fill = it))) }

    val main = t.mainStrip
    Label("Address bar size")
    Amount(main.height, 48..72, onLive = { h ->
        val s = draft.spec
        val at = s.mainStrip
        draft.live(s.copy(strips = s.strips.map { if (it == at) it.copy(height = h) else it }))
    }) { draft.settle() }

    Label("Behind the start page")
    val drawings = listOf("Nothing" to StartArt.NONE, "Waves" to StartArt.WAVES, "Checks" to StartArt.CHECKS, "Circle" to StartArt.DISC, "Dots" to StartArt.DOTS) +
        (if (t.start.picture.isNotEmpty()) listOf("Your picture" to StartArt.PICTURE) else emptyList()) +
        // Basic can't draw these, but keeps them.
        (if (t.start.shapes.isNotEmpty()) listOf("Set in code" to StartArt.SHAPES) else emptyList())
    Picks(drawings, t.start.art) { draft.set(t.withArt(it)) }

    Label("Clock")
    Picks(listOf("One line" to ClockStyle.LINE, "Stacked" to ClockStyle.STACKED, "Window" to ClockStyle.WINDOW, "Wide" to ClockStyle.WIDE), t.start.clock) { draft.set(t.copy(start = t.start.copy(clock = it))) }

    Label("Your sites")
    Picks(listOf("Icons" to SitesStyle.TILES, "Big words" to SitesStyle.WORDS), t.start.sites) { draft.set(t.copy(start = t.start.copy(sites = it))) }

    if (t.start.sites == SitesStyle.TILES) {
        Label("Icons of your sites")
        IconPicks(draft)
    }

    Label("Menu")
    Picks(listOf("Card" to MenuStyle.CARD, "Sheet" to MenuStyle.SHEET, "Full screen" to MenuStyle.FULL, "Bubbles" to MenuStyle.BUBBLES), t.menu.style) { draft.set(t.copy(menu = t.menu.styled(it))) }

    Label("Tab list")
    Picks(listOf("Grid" to TabsStyle.GRID, "List" to TabsStyle.LIST, "Stack" to TabsStyle.STACK), t.tabs.style) { draft.set(t.copy(tabs = t.tabs.copy(style = it))) }

    Label("Settings")
    Picks(listOf("List" to SettingsStyle.LIST, "Tiles" to SettingsStyle.TILES, "Big words" to SettingsStyle.WORDS), t.settings.style) { draft.set(t.copy(settings = t.settings.copy(style = it))) }

    Label("Swipes and long presses")
    Group {
        Toggle("Swipe the bar up for your tabs", null, t.behavior.swipeUpTabs) { draft.set(t.copy(behavior = t.behavior.copy(swipeUpTabs = it))) }
        Toggle("Hold the address to copy it", null, t.behavior.holdToCopy) { draft.set(t.copy(behavior = t.behavior.copy(holdToCopy = it))) }
        Toggle("Bottom and top of the page in the menu", null, t.behavior.jumps) { draft.set(t.copy(behavior = t.behavior.copy(jumps = it))) }
    }
}

@Composable
internal fun Label(text: String) {
    Text(text, color = LocalPalette.current.mute, fontSize = 14.sp, modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 10.dp))
}

@Composable
internal fun Note(text: String) {
    Text(text, color = LocalPalette.current.faint, fontSize = 13.sp, lineHeight = 18.sp, modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 10.dp))
}

@Composable
private fun Step(icon: ImageVector, label: String, on: Boolean, onClick: () -> Unit) {
    Box(Modifier.size(44.dp).clip(CircleShape).clickable(enabled = on, onClick = onClick), contentAlignment = Alignment.Center) {
        Icon(icon, label, tint = LocalPalette.current.text, modifier = Modifier.size(22.dp).alpha(if (on) 1f else 0.35f))
    }
}

@Composable
private fun Wide(label: String, onClick: () -> Unit) {
    val p = LocalPalette.current
    Box(
        Modifier.fillMaxWidth().height(42.dp).clip(RoundedCornerShape(21.dp)).background(p.field).clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { Text(label, color = p.text, fontSize = 15.sp, fontWeight = FontWeight.Medium, maxLines = 1) }
}

@Composable
private fun ColorDot(color: Color, name: String, on: Boolean, onClick: () -> Unit) {
    val p = LocalPalette.current
    Column(
        Modifier.clip(RoundedCornerShape(16.dp)).clickable(onClick = onClick).padding(6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            Modifier
                .size(50.dp)
                .border(if (on) 3.dp else 1.5.dp, if (on) p.accent else p.line, CircleShape)
                .padding(if (on) 6.dp else 1.5.dp)
                .clip(CircleShape)
                .background(color),
        )
        Text(name, color = if (on) p.text else p.mute, fontSize = 13.sp, modifier = Modifier.padding(top = 6.dp))
    }
}

/** Any colour: which one, how strong, how light, or its code. The theme's picture follows at once.
 *  [key]: starts over from [color] when it changes. */
@Composable
internal fun ColorSliders(key: Any, color: Int, onLive: (Int) -> Unit, onDone: () -> Unit) {
    val p = LocalPalette.current
    val hsl = remember(key) { FloatArray(3).also { ColorUtils.colorToHSL(color, it) } }
    var hue by remember(key) { mutableStateOf(hsl[0]) }
    var strength by remember(key) { mutableStateOf(hsl[1]) }
    var light by remember(key) { mutableStateOf(hsl[2]) }
    var code by remember(key) { mutableStateOf("#%06X".format(color and 0xFFFFFF)) }
    fun put() {
        val c = ColorUtils.HSLToColor(floatArrayOf(hue, strength.coerceIn(0f, 1f), light.coerceIn(0f, 1f)))
        code = "#%06X".format(c and 0xFFFFFF)
        onLive(c)
    }
    fun at(s: Float, l: Float) = Color(ColorUtils.HSLToColor(floatArrayOf(hue, s, l)))
    Column(Modifier.padding(start = 18.dp, end = 18.dp, top = 12.dp).fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(p.card).padding(horizontal = 14.dp, vertical = 10.dp)) {
        Track("Colour", hue, 0f..360f, RAINBOW, Color(color), { hue = it; put() }, onDone)
        Track("Strength", strength, 0f..1f, listOf(at(0f, light), at(1f, light)), Color(color), { strength = it; put() }, onDone)
        Track("Lightness", light, 0f..1f, listOf(Color.Black, at(strength, 0.5f), Color.White), Color(color), { light = it; put() }, onDone)
        Spacer(Modifier.height(6.dp))
        SettingsField(code, "#RRGGBB") { v ->
            code = v.take(7)
            val hex = v.trim().removePrefix("#")
            if (hex.matches(Regex("[0-9a-fA-F]{6}"))) {
                val c = hex.toInt(16) or 0xFF000000.toInt()
                val to = FloatArray(3).also { ColorUtils.colorToHSL(c, it) }
                hue = to[0]
                strength = to[1]
                light = to[2]
                onLive(c)
                onDone()
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun Track(label: String, value: Float, range: ClosedFloatingPointRange<Float>, colors: List<Color>, thumb: Color, onChange: (Float) -> Unit, onDone: () -> Unit) {
    val p = LocalPalette.current
    Text(label, color = p.mute, fontSize = 13.sp, modifier = Modifier.padding(start = 6.dp, top = 4.dp))
    Box(contentAlignment = Alignment.Center) {
        Box(Modifier.fillMaxWidth().padding(horizontal = 10.dp).height(8.dp).clip(RoundedCornerShape(4.dp)).background(Brush.horizontalGradient(colors)).border(1.dp, p.line, RoundedCornerShape(4.dp)))
        Slider(
            value = value,
            onValueChange = onChange,
            onValueChangeFinished = onDone,
            valueRange = range,
            thumb = { Box(Modifier.size(26.dp).clip(CircleShape).background(thumb).border(3.dp, p.text, CircleShape)) },
            colors = SliderDefaults.colors(activeTrackColor = Color.Transparent, inactiveTrackColor = Color.Transparent),
        )
    }
}

@Composable
internal fun Amount(value: Int, range: IntRange, onLive: (Int) -> Unit, onDone: () -> Unit) {
    val p = LocalPalette.current
    Slider(
        value = value.coerceIn(range).toFloat(),
        onValueChange = { if (it.roundToInt() != value) onLive(it.roundToInt()) },
        onValueChangeFinished = onDone,
        valueRange = range.first.toFloat()..range.last.toFloat(),
        colors = SliderDefaults.colors(thumbColor = p.accent, activeTrackColor = p.accent, inactiveTrackColor = p.line),
        modifier = Modifier.padding(horizontal = 18.dp),
    )
}

/** A few choices beside each other, one of them on. They scroll when there's no room. */
@Composable
internal fun <T> Picks(options: List<Pair<String, T>>, value: T, onPick: (T) -> Unit) {
    val p = LocalPalette.current
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 18.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        options.forEach { (name, v) ->
            val on = v == value
            Box(
                Modifier.height(44.dp).clip(RoundedCornerShape(14.dp)).background(if (on) p.accent else p.field).clickable { onPick(v) }.padding(horizontal = 18.dp),
                contentAlignment = Alignment.Center,
            ) { Text(name, color = if (on) p.onAccent else p.text, fontSize = 15.sp, fontWeight = if (on) FontWeight.Medium else FontWeight.Normal, maxLines = 1) }
        }
    }
}

@Composable
private fun FontChip(theme: ThemeSpec, on: Boolean, onClick: () -> Unit) {
    val p = LocalPalette.current
    val shape = RoundedCornerShape(16.dp)
    Box(
        Modifier.size(54.dp).clip(shape).background(p.field).then(if (on) Modifier.border(2.5.dp, p.accent, shape) else Modifier).clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { Text("Aa", color = p.text, fontSize = 22.sp, fontFamily = fontOf(theme), fontWeight = FontWeight.Bold, maxLines = 1) }
}

@Composable
private fun NameDialog(start: String, words: String, done: String, onDismiss: () -> Unit, onDone: (String, String) -> Unit) {
    val p = LocalPalette.current
    var name by remember { mutableStateOf(start) }
    var about by remember { mutableStateOf(words) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = p.card,
        title = { Text("Name your theme", color = p.text) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                SettingsField(name, "Its name") { name = it.take(32) }
                SettingsField(about, "Description (optional)", lines = 4) { about = it.replace('\n', ' ').take(120) }
            }
        },
        confirmButton = {
            TextButton({ onDone(name.trim(), about.trim()) }, enabled = name.isNotBlank()) { Text(done, color = if (name.isNotBlank()) p.accent else p.faint) }
        },
        dismissButton = { TextButton(onDismiss) { Text("Cancel", color = p.text) } },
    )
}

/** Which theme to start from. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun StartSheet(ui: UiState, onDismiss: () -> Unit, onPick: (ThemeSpec) -> Unit) {
    val p = LocalPalette.current
    val state = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = state, containerColor = p.bg, contentColor = p.text, dragHandle = null) {
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(start = 16.dp, end = 16.dp, top = 24.dp, bottom = 20.dp)) {
            Text("Start from", color = p.text, fontSize = 22.sp, fontWeight = FontWeight.Medium, modifier = Modifier.padding(start = 4.dp, bottom = 16.dp))
            SonderThemes.starts.chunked(2).forEach { line ->
                Row(Modifier.fillMaxWidth().padding(bottom = 16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    line.forEach { t ->
                        ThemeCard(ui, t, Modifier.weight(1f)) { scope.launch { state.hide() }.invokeOnCompletion { onPick(t) } }
                    }
                    repeat(2 - line.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
}

@Composable
private fun ThemeCard(ui: UiState, t: ThemeSpec, modifier: Modifier, onClick: () -> Unit) {
    val p = LocalPalette.current
    val shape = RoundedCornerShape(18.dp)
    Column(modifier) {
        Box(Modifier.fillMaxWidth().clip(shape).border(1.dp, p.line, shape)) {
            ThemePicture(ui, t, Modifier.fillMaxWidth())
            Box(Modifier.matchParentSize().clickable(onClick = onClick))
        }
        Text(t.name, color = p.text, fontSize = 15.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(start = 4.dp, top = 8.dp))
    }
}

/** Settings › Appearance › Make your own: a new theme, the ones you made, and the browser's own options. */
@Composable
internal fun MyThemesPage(ui: UiState, onTheme: (Listed) -> Unit, onOptions: () -> Unit) {
    val p = LocalPalette.current
    var starting by remember { mutableStateOf(false) }
    var deleting by remember { mutableStateOf<ThemeSpec?>(null) }
    if (starting) StartSheet(ui, onDismiss = { starting = false }) {
        starting = false
        ui.draft = ThemeDraft(it.copy(id = MyThemes.newId(), name = "", author = "", credit = "", link = "", about = ""), it.name, isNew = true)
    }
    var sharing by remember { mutableStateOf<ThemeSpec?>(null) }
    sharing?.let { ShareTheme(ui, it) { sharing = null } }
    // One that wasn't finished when the app was closed.
    var unfinished by remember { mutableStateOf(ThemeDraft.read(Browser.prefs.themeDraft)) }
    unfinished?.let { d ->
        Row(
            Modifier.padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 8.dp).fillMaxWidth().settingsCard(18.dp).padding(start = 18.dp, end = 10.dp, top = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(d.spec.name.ifEmpty { "New theme" }, color = p.text, fontSize = 16.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text("Not finished", color = p.faint, fontSize = 13.sp)
            }
            Small("Delete", p.mute) {
                Browser.prefs.themeDraft = ""
                unfinished = null
            }
            Spacer(Modifier.width(6.dp))
            Small("Continue", p.accentInk) { ui.draft = d }
        }
    }

    val shape = RoundedCornerShape(20.dp)
    (listOf<ThemeSpec?>(null) + MyThemes.list).chunked(2).forEach { line ->
        Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 12.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            line.forEach { t ->
                if (t == null) {
                    Column(
                        Modifier.weight(1f).aspectRatio(392f / 780f).clip(shape).background(p.field).border(1.5.dp, p.line, shape).clickable { starting = true },
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Box(Modifier.size(60.dp).clip(CircleShape).background(p.accent), contentAlignment = Alignment.Center) {
                            Icon(Icons.Outlined.Add, null, tint = p.onAccent, modifier = Modifier.size(28.dp))
                        }
                        Text("New theme", color = p.text, fontSize = 17.sp, fontWeight = FontWeight.Medium, modifier = Modifier.padding(top = 14.dp))
                    }
                } else {
                    Column(Modifier.weight(1f)) {
                        ThemeCard(ui, t, Modifier.fillMaxWidth()) { onTheme(Listed(t)) }
                        Row(Modifier.padding(top = 2.dp)) {
                            Small("Edit", p.accentInk) { ui.draft = ThemeDraft(t, t.name, isNew = false) }
                            if (Community.open) Small("Share", p.accentInk) {
                                val (near, changes) = ThemeChanges.nearest(t, SonderThemes.all + SonderThemes.Plain)
                                when {
                                    // Stricter than for yourself: new colours alone don't make it another theme.
                                    changes < ThemeChanges.TO_SHARE -> Browser.host?.toast(
                                        "Too much like ${near.name}. Change ${ThemeChanges.TO_SHARE - changes} more to share it, like the font, bar or clock",
                                    )
                                    Community.isHere(t) -> Browser.host?.toast("This one is in Community themes already")
                                    else -> sharing = t
                                }
                            }
                            Small("Delete", p.mute) { deleting = t }
                        }
                    }
                }
            }
            if (line.size == 1) Spacer(Modifier.weight(1f))
        }
    }
    Spacer(Modifier.height(12.dp))
    Group {
        NavRow(Icons.Outlined.Settings, "Browser options", if (com.verisonder.sonderweb.data.AppTheme.of(com.verisonder.sonderweb.core.ThemePart.COLORS) == null) "App icon, accent colour, sizes, status bar" else "App icon, sizes, status bar", first = true, last = true, onClick = onOptions)
    }

    deleting?.let { t ->
        AlertDialog(
            onDismissRequest = { deleting = null },
            containerColor = p.card,
            title = { Text("Delete ${t.name}?", color = p.text) },
            text = { Text("If it's on, SonderWeb's own look comes back.", color = p.mute) },
            confirmButton = {
                TextButton({
                    deleting = null
                    val mine = MyThemes.list
                    val parts = AppTheme.parts
                    MyThemes.delete(t)
                    turnTo(ui, parts.filterValues { it.id != t.id })
                    Browser.host?.toast("${t.name} deleted", "Undo") {
                        MyThemes.keep(mine)
                        turnTo(ui, parts)
                    }
                }) { Text("Delete", color = p.danger) }
            },
            dismissButton = { TextButton({ deleting = null }) { Text("Cancel", color = p.text) } },
        )
    }
}

private fun turnTo(ui: UiState, parts: Map<ThemePart, ThemeSpec>) {
    if (parts != AppTheme.parts) use(ui, parts)
}

@Composable
private fun RowScope.Small(label: String, color: Color, onClick: () -> Unit) {
    Text(
        label,
        color = color,
        fontSize = 15.sp,
        fontWeight = FontWeight.Medium,
        modifier = Modifier.clip(RoundedCornerShape(10.dp)).clickable(onClick = onClick).padding(horizontal = 6.dp, vertical = 8.dp),
    )
}
