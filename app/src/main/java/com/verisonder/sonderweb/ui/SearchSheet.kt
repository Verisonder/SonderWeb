package com.verisonder.sonderweb.ui

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.speech.RecognizerIntent
import androidx.activity.BackEventCompat
import androidx.activity.compose.PredictiveBackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Bookmark
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.verisonder.sonderweb.R
import com.verisonder.sonderweb.browser.Browser
import com.verisonder.sonderweb.browser.SearchReady
import com.verisonder.sonderweb.browser.Tab
import com.verisonder.sonderweb.core.AddressInput
import com.verisonder.sonderweb.core.Bangs
import com.verisonder.sonderweb.core.Resolved
import com.verisonder.sonderweb.core.Fill
import com.verisonder.sonderweb.core.Shade
import com.verisonder.sonderweb.core.ThemeFont
import com.verisonder.sonderweb.core.ThemeIcons
import com.verisonder.sonderweb.core.ThemeSpec
import com.verisonder.sonderweb.core.UrlText
import com.verisonder.sonderweb.data.Db
import com.verisonder.sonderweb.data.SiteIcons
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlin.coroutines.cancellation.CancellationException

/** The theme the search is drawn in; null = the app's own look. */
internal val LocalLook = androidx.compose.runtime.staticCompositionLocalOf<ThemeSpec?> { null }

/** Addresses in a pixel theme: a plain font, so a 5 isn't taken for an S. */
@Composable
private fun addressFont() = if (LocalLook.current?.font == ThemeFont.PIXEL) InterFonts else null

/**
 * Typing an address or a search: a sheet that sits on the keyboard (or under the top edge),
 * a big round search field, and under it what you might want: the search itself, !bangs,
 * then bookmarks and history, each with its site's icon. Nothing typed yet: your latest sites.
 */
@Composable
fun SearchSheet(ui: UiState, tab: Tab?, top: Boolean) {
    val p = LocalPalette.current
    // Swiping back (once the keyboard is down): the sheet shrinks towards its edge and follows
    // the finger, like the phone's own sheets. Let go to close it, swipe back the other way to stay.
    val back = remember { Animatable(0f) }
    val gone = remember { Animatable(0f) }
    var fromLeft by remember { mutableStateOf(true) }
    PredictiveBackHandler { events ->
        try {
            events.collect { e ->
                fromLeft = e.swipeEdge == BackEventCompat.EDGE_LEFT
                back.snapTo(e.progress)
            }
        } catch (e: CancellationException) {
            withContext(NonCancellable) { back.animateTo(0f, spring(dampingRatio = 0.9f, stiffness = 600f)) }
            throw e
        }
        gone.animateTo(1f, tween(140))
        ui.editing = false
    }
    // Opening: the sheet rises out of the bar and settles, then its rows follow one after another.
    val enter = remember { Animatable(0f) }
    LaunchedEffect(Unit) { enter.animateTo(1f, spring(dampingRatio = 0.82f, stiffness = 300f)) }
    // While you type, the connection to the search engine is already being made.
    LaunchedEffect(Unit) { if (tab != null) SearchReady.connect(tab) }
    // In a theme it carries on from the theme's bar: its corners, colours and borders.
    val look = LocalLook.current
    val docked = look != null && !look.mainStrip.floating
    val radius = if (look == null) 32.dp else if (docked) 0.dp else (look.mainStrip.corner + 8).dp
    val edge = if (docked) look!!.surface.border.dp else 0.dp
    val inset = if (top) {
        Modifier.windowInsetsPadding(WindowInsets.displayCutout.only(WindowInsetsSides.Top))
    } else {
        Modifier.navigationBarsPadding()
    }
    Column(
        Modifier
            .fillMaxWidth()
            // Animated values are only read here, frame by frame, never in composition.
            .graphicsLayer {
                val g = back.value
                val e = enter.value
                val s = (1f - 0.1f * g) * (0.9f + 0.1f * e)
                scaleX = s
                scaleY = s
                transformOrigin = TransformOrigin(0.5f, if (top) 0f else 1f)
                translationX = (if (fromLeft) 1f else -1f) * size.width * 0.04f * g
                translationY = (1f - e) * 48.dp.toPx() * (if (top) -1f else 1f)
                alpha = e.coerceIn(0f, 1f) * (1f - gone.value)
                // The edge on the keyboard side rounds off as the sheet lifts away from it.
                val full = radius.toPx()
                val far = CornerSize(full * g)
                val near = CornerSize(full)
                shape = if (top) {
                    RoundedCornerShape(far, far, near, near)
                } else {
                    RoundedCornerShape(near, near, far, far)
                }
                clip = true
                shadowElevation = 16.dp.toPx()
            }
            .background(if (look == null) p.card else p.bg)
            // Keyboard down: keep clear of the camera hole (top) or the gesture bar (bottom).
            // (A docked theme's bar colour runs on under the hole, so there the field keeps clear.)
            .then(if (docked && top) Modifier else inset)
            // Taps on the sheet itself don't fall through to the page behind it.
            .clickable(interactionSource = null, indication = null) { }
            .padding(top = if (docked) 0.dp else 20.dp, bottom = if (docked) 0.dp else 12.dp),
    ) {
        if (docked) {
            if (!top) Box(Modifier.fillMaxWidth().height(edge).background(p.line))
            Box(Modifier.fillMaxWidth().background(p.bar).then(if (top) inset else Modifier).padding(vertical = 10.dp)) { SearchField(ui, tab) }
            Box(Modifier.fillMaxWidth().height(edge).background(p.line))
        } else {
            SearchField(ui, tab)
        }
        Spacer(Modifier.height(8.dp))
        Column(
            Modifier
                // Rows coming and going while you type: the sheet grows and shrinks smoothly.
                .animateContentSize(spring(dampingRatio = 0.9f, stiffness = 500f))
                .heightIn(max = 360.dp)
                .verticalScroll(rememberScrollState()),
        ) {
            if (tab != null) SheetSuggestions(ui, tab) { enter.value }
        }
        if (docked) {
            Spacer(Modifier.height(8.dp))
            if (top) Box(Modifier.fillMaxWidth().height(edge).background(p.line))
        }
    }
}

@Composable
private fun SearchField(ui: UiState, tab: Tab?) {
    val p = LocalPalette.current
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }
    // Voice search: the phone's own speech input; what it hears is searched right away.
    val voice = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        val heard = result.data
            ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
            ?.firstOrNull()
        if (result.resultCode == Activity.RESULT_OK && !heard.isNullOrBlank()) submit(ui, heard)
    }
    val fieldColor = if (p.dark) p.line else p.field
    val look = LocalLook.current
    val box = if (look == null) {
        Modifier.padding(horizontal = 20.dp).height(64.dp).clip(RoundedCornerShape(32.dp)).background(fieldColor)
    } else {
        val corner = if (look.mainStrip.floating) look.mainStrip.corner else look.surface.corner
        Modifier
            .padding(horizontal = 16.dp)
            .height(60.dp)
            .surface(look.surface.copy(fill = Fill.SOLID, shade = if (look.surface.shade == Shade.HARD) Shade.HARD else Shade.NONE), corner.coerceAtMost(30).dp, p.field, p.line)
    }
    Row(
        Modifier
            .fillMaxWidth()
            .then(box)
            .padding(start = 24.dp, end = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
            if (ui.query.text.isEmpty()) Text("Search…", color = p.faint, fontSize = 17.sp, maxLines = 1)
            IncognitoKeyboard(tab?.isPrivate == true) {
                BasicTextField(
                    value = ui.query,
                    onValueChange = { ui.query = it },
                    singleLine = true,
                    textStyle = TextStyle(fontFamily = addressFont() ?: Inter, color = p.text, fontSize = 17.sp),
                    cursorBrush = SolidColor(if (look == null) p.accent else p.accentInk),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Uri,
                        imeAction = ImeAction.Go,
                        autoCorrectEnabled = false,
                    ),
                    keyboardActions = KeyboardActions(onGo = { submit(ui, ui.query.text) }),
                    modifier = Modifier.fillMaxWidth().focusRequester(focus),
                )
            }
        }
        if (ui.query.text.isNotEmpty()) {
            SheetButton(Icons.Outlined.Close, "Clear") { ui.query = TextFieldValue("") }
        }
        SheetButton(Icons.Outlined.Mic, "Voice search") {
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
                .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_WEB_SEARCH)
                .putExtra(RecognizerIntent.EXTRA_PROMPT, "Search")
            try {
                voice.launch(intent)
            } catch (e: ActivityNotFoundException) {
                Browser.host?.toast("No voice input on this phone")
            }
        }
    }
}

/** A button in the search field, with the theme's icon when there's a theme. */
@Composable
private fun SheetButton(icon: ImageVector, label: String, onClick: () -> Unit) {
    val p = LocalPalette.current
    if (LocalLook.current == null) {
        IconButtonSmall(icon, label, size = 44, tint = p.mute, onClick = onClick)
    } else {
        Box(Modifier.size(44.dp).clip(CircleShape).clickable(onClick = onClick), contentAlignment = Alignment.Center) {
            Icon(sheetIcon(icon), label, tint = p.text, modifier = Modifier.size(22.dp))
        }
    }
}

/** [icon] as the theme's icon set draws it. */
@Composable
private fun sheetIcon(icon: ImageVector): androidx.compose.ui.graphics.painter.Painter {
    val set = LocalLook.current?.icons
    fun of(line: Int, bold: Int, pixel: Int) = when (set) {
        ThemeIcons.LINE -> line
        ThemeIcons.BOLD -> bold
        ThemeIcons.PIXEL -> pixel
        else -> 0
    }
    val id = when (icon) {
        Icons.Outlined.Search -> of(R.drawable.ti_line_search, R.drawable.ti_bold_search, R.drawable.ti_pixel_search)
        Icons.Outlined.History -> of(R.drawable.ti_line_history, R.drawable.ti_bold_history, R.drawable.ti_pixel_history)
        Icons.Outlined.Bookmark -> of(R.drawable.ti_line_bookmark, R.drawable.ti_bold_bookmark, R.drawable.ti_pixel_bookmark)
        Icons.Outlined.Close -> of(R.drawable.ti_line_stop, R.drawable.ti_bold_stop, R.drawable.ti_pixel_stop)
        Icons.Outlined.Mic -> of(R.drawable.ti_line_mic, R.drawable.ti_bold_mic, R.drawable.ti_pixel_mic)
        else -> 0
    }
    return if (id != 0) androidx.compose.ui.res.painterResource(id) else androidx.compose.ui.graphics.vector.rememberVectorPainter(icon)
}

@Composable
private fun SheetSuggestions(ui: UiState, tab: Tab, enter: () -> Float) {
    var row = 0
    val p = LocalPalette.current
    val text = ui.query.text
    val resolved = remember(text) { AddressInput.resolve(text, Browser.prefs.engine()) }
    // Private tabs are kept apart from your normal history and bookmarks.
    // The first ones are there as the sheet opens; while you type they're looked up in the
    // background, so a long history never holds up the keyboard.
    val shownFor = remember(tab.isPrivate) { arrayOf(text) }
    var rows by remember(tab.isPrivate) {
        mutableStateOf<List<Suggestion>>(if (tab.isPrivate) emptyList() else suggestions(text, Browser.db, Browser.marks))
    }
    LaunchedEffect(text, tab.isPrivate) {
        if (tab.isPrivate || shownFor[0] == text) return@LaunchedEffect
        val history = Browser.db
        val saved = Browser.marks
        val found = withContext(Dispatchers.IO) { runCatching { suggestions(text, history, saved) }.getOrDefault(emptyList()) }
        shownFor[0] = text
        rows = found
    }
    val bangHints = remember(text) {
        val first = text.trimStart()
        if (first.startsWith("!") && !first.contains(' ')) {
            val t = first.drop(1).lowercase()
            Bangs.all.filter { it.trigger.startsWith(t) }.distinctBy { it.trigger }.take(6)
        } else {
            emptyList()
        }
    }

    if (resolved != null) {
        val (title, icon) = when (resolved) {
            is Resolved.Address -> UrlText.editable(resolved.url) to Icons.Outlined.Language
            is Resolved.BangSearch -> {
                val name = Bangs.find(resolved.bang)?.name ?: "!" + resolved.bang
                (if (resolved.query.isEmpty()) name else resolved.query + " · " + name) to Icons.Outlined.Search
            }
            is Resolved.Search -> resolved.query to Icons.Outlined.Search
        }
        // An address shows that site's own icon once it's known; the globe until then.
        val glyph: @Composable () -> Unit = if (resolved is Resolved.Address) {
            { SiteGlyph(resolved.url, icon, typing = true) }
        } else {
            { Glyph(icon, tint = if (LocalLook.current == null) p.accent else p.accentInk) }
        }
        SheetRow(title, row++, enter, glyph, plain = resolved is Resolved.Address) { submit(ui, text) }
    }
    bangHints.forEach { b ->
        SheetRow("!" + b.trigger + " · " + b.name, row++, enter, { Glyph(Icons.Outlined.Search) }) {
            val t = "!" + b.trigger + " "
            ui.query = TextFieldValue(t, TextRange(t.length))
        }
    }
    rows.forEach { (url, title, bookmarked) ->
        SheetRow(
            title.ifBlank { UrlText.host(url) },
            row++,
            enter,
            { SiteGlyph(url, if (bookmarked) Icons.Outlined.Bookmark else Icons.Outlined.History) },
            // The address under the name, so pages with names of your own are easy to tell apart.
            sub = UrlText.editable(url).takeIf { title.isNotBlank() },
            plain = title.isBlank(),
        ) {
            ui.editing = false
            Browser.load(tab, url)
        }
    }
}

/** A suggestion: its address, name, and whether it's bookmarked. */
private data class Suggestion(val url: String, val title: String, val bookmarked: Boolean)

private fun suggestions(text: String, history: Db, saved: Db): List<Suggestion> = when {
    // Each site once: its latest (or best-matching) page, not every page of it.
    text.isBlank() && !Browser.prefs.suggestRecent -> emptyList()
    text.isBlank() -> history.history("", 200).distinctBy { UrlText.host(it.url) }.take(5)
        .map { Suggestion(it.url, it.title, saved.isBookmarked(it.url)) }
    // Bookmarks each stay (you named them; several can be on one site); history: each site once.
    else -> {
        val hosts = HashSet<String>()
        Browser.suggest(text, 30, history, saved)
            .map { (url, title) -> Suggestion(url, title, saved.isBookmarked(url)) }
            .filter { it.bookmarked || hosts.add(UrlText.host(it.url)) }
            .take(6)
    }
}

@Composable
private fun SheetRow(
    title: String,
    index: Int,
    enter: () -> Float,
    icon: @Composable () -> Unit,
    sub: String? = null,
    // [title] is an address itself.
    plain: Boolean = false,
    onClick: () -> Unit,
) {
    val p = LocalPalette.current
    Row(
        Modifier
            .fillMaxWidth()
            // Each row comes in a beat after the one before it.
            .graphicsLayer {
                val t = ((enter() - 0.2f - 0.07f * index) / 0.5f).coerceIn(0f, 1f)
                alpha = t
                translationY = (1f - t) * 14.dp.toPx()
            }
            .clickable(onClick = onClick)
            .padding(horizontal = 24.dp, vertical = if (sub != null) 9.dp else 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(28.dp), contentAlignment = Alignment.Center) { icon() }
        Spacer(Modifier.width(18.dp))
        if (sub == null) {
            Text(title, color = p.text, fontSize = 17.sp, fontFamily = if (plain) addressFont() else null, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
        } else {
            androidx.compose.foundation.layout.Column(Modifier.weight(1f)) {
                Text(title, color = p.text, fontSize = 17.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(sub, color = p.faint, fontSize = 13.sp, fontFamily = addressFont(), maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
private fun Glyph(icon: ImageVector, tint: androidx.compose.ui.graphics.Color? = null) {
    Icon(sheetIcon(icon), null, tint = tint ?: LocalPalette.current.mute, modifier = Modifier.size(22.dp))
}

/** The site's own icon in a small white circle (like the launcher's search), else a plain glyph. */
@Composable
private fun SiteGlyph(url: String, fallback: ImageVector, typing: Boolean = false) {
    val ctx = LocalContext.current
    val host = UrlText.host(url)
    LaunchedEffect(host) {
        // Still typing the address: only once you pause, not for every half-typed name.
        if (typing) delay(350)
        SiteIcons.load(ctx, host)
    }
    val bmp = SiteIcons.icons[host]
    if (bmp == null) {
        Glyph(fallback)
        return
    }
    val image = remember(bmp) { bmp.asImageBitmap() }
    Box(
        Modifier
            .size(28.dp)
            .clip(LocalLook.current?.let { RoundedCornerShape(it.surface.corner.coerceAtMost(14).dp) } ?: CircleShape)
            .background(androidx.compose.ui.graphics.Color.White),
        contentAlignment = Alignment.Center,
    ) {
        Image(image, null, modifier = Modifier.size(18.dp))
    }
}
