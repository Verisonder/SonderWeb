package com.verisonder.sonderweb.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.verisonder.sonderweb.browser.Browser
import com.verisonder.sonderweb.core.SonderThemes
import com.verisonder.sonderweb.core.StartArt
import com.verisonder.sonderweb.core.ThemeFilter
import com.verisonder.sonderweb.core.ThemeFont
import com.verisonder.sonderweb.core.ThemeSearch
import com.verisonder.sonderweb.core.ThemeSpec
import com.verisonder.sonderweb.data.AppTheme
import com.verisonder.sonderweb.data.Community
import com.verisonder.sonderweb.data.SharedTheme
import java.util.Locale
import kotlinx.coroutines.delay

/** How many shared themes show at first, and with each "Show more". */
private const val PAGE = 12

/** One theme on the Community page: its picture, name, maker and stars. What it says about itself is on its sheet. */
@Composable
internal fun ThemeEntry(ui: UiState, t: ThemeSpec?, by: String, modifier: Modifier, shared: SharedTheme? = null, onMaker: (() -> Unit)? = null, onClick: () -> Unit) {
    val p = LocalPalette.current
    val on = if (t == null) AppTheme.parts.isEmpty() else AppTheme.themes.any { it.id == t.id && it.author == t.author }
    val shape = RoundedCornerShape(20.dp)
    if (shared != null) LaunchedEffect(shared.n) { Community.picture(shared.theme) }
    Column(modifier) {
        Box(Modifier.fillMaxWidth().clip(shape).border(if (on) 3.dp else 1.dp, if (on) p.accentInk else p.line, shape)) {
            ThemePicture(ui, t, Modifier.fillMaxWidth().padding(if (on) 3.dp else 1.dp).clip(RoundedCornerShape(18.dp)))
            if (on) {
                Box(
                    Modifier.align(Alignment.TopEnd).padding(12.dp).size(28.dp).clip(CircleShape).background(p.accent),
                    contentAlignment = Alignment.Center,
                ) { Icon(Icons.Outlined.Check, "In use", tint = p.onAccent, modifier = Modifier.size(18.dp)) }
            }
            Box(Modifier.matchParentSize().clickable(onClick = onClick))
        }
        Row(Modifier.padding(start = 4.dp, top = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(
                t?.name ?: "SonderWeb",
                color = p.text,
                fontSize = 16.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false),
            )
            if (shared == null && isOfficial(t)) Verified(16)
        }
        if (by.isNotEmpty()) Text(
            by,
            color = p.faint,
            fontSize = 13.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = if (onMaker == null) Modifier.padding(start = 4.dp, top = 1.dp) else Modifier.clip(RoundedCornerShape(8.dp)).clickable(onClick = onMaker).padding(horizontal = 4.dp, vertical = 5.dp),
        )
        if (shared != null) Average(shared, Modifier.padding(start = 3.dp, top = 4.dp))
    }
}

/** Whether [t] is one that comes with the app (null: its own look). A shared one never is, whatever
 *  it calls itself: only the app itself puts the badge there. */
internal fun isOfficial(t: ThemeSpec?): Boolean = t == null || SonderThemes.all.any { it.id == t.id && it.author == t.author }

/** The badge beside an official theme's name. */
@Composable
internal fun Verified(size: Int) {
    Icon(Icons.Filled.Verified, "Official", tint = LocalPalette.current.accentInk, modifier = Modifier.padding(start = 6.dp).size(size.dp))
}

/** A theme in the list: one people shared, or ours ([theme] null: SonderWeb's own look). */
internal class Listed(val theme: ThemeSpec?, val shared: SharedTheme? = null)

/** A star, the average and how many people it's from. */
@Composable
private fun Average(t: SharedTheme, modifier: Modifier = Modifier) {
    val p = LocalPalette.current
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Filled.Star, null, tint = if (t.votes > 0) p.accentInk else p.line, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(4.dp))
        Text(
            if (t.votes == 0) "No ratings yet" else String.format(Locale.US, "%.1f", t.stars) + " (${t.votes})",
            color = p.mute,
            fontSize = 13.sp,
            maxLines = 1,
        )
    }
}

/** How the Community page is set; kept while you're on someone's page. */
internal object SharedView {
    var newest by mutableStateOf(false)
    var most by mutableIntStateOf(PAGE)
    var query by mutableStateOf("")
    var filters by mutableStateOf(emptySet<ThemeFilter>())
    var choosing by mutableStateOf(false)

    fun reset() {
        newest = false
        most = PAGE
        query = ""
        filters = emptySet()
        choosing = false
    }
}

/** At the top of the Community page: the way to your own page, or to signing in. */
@Composable
internal fun YourRow(ui: UiState, onMaker: (String) -> Unit) {
    if (!Community.open) return
    val p = LocalPalette.current
    // (Before the list is fetched: who you are is on the phone.)
    LaunchedEffect(Unit) { Community.load() }
    var signingIn by remember { mutableStateOf(false) }
    val me = Community.me
    Row(
        Modifier.padding(start = 16.dp, end = 16.dp, top = 8.dp).fillMaxWidth().settingsCard(18.dp)
            .clickable { if (me == null) signingIn = true else onMaker(Community.nameOf(me)) }
            .padding(horizontal = 18.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (me == null) {
            Text("Rate and share with GitHub", color = p.text, fontSize = 16.sp, modifier = Modifier.weight(1f).padding(vertical = 8.dp))
            Text("Sign in", color = p.accentInk, fontSize = 15.sp, fontWeight = FontWeight.Medium)
        } else {
            Face(Community.nameOf(me), 40)
            Spacer(Modifier.width(14.dp))
            Text("Your page", color = p.text, fontSize = 16.sp, modifier = Modifier.weight(1f))
            Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, null, tint = p.mute, modifier = Modifier.size(24.dp))
        }
    }
    if (signingIn) SignIn(ui, { signingIn = false }) { }
}

/** The Community page's list: ours and everyone's together. */
@Composable
internal fun AllThemes(ui: UiState, onMaker: (String) -> Unit, onPick: (Listed) -> Unit) {
    val p = LocalPalette.current
    // One of yours is being checked: it shows up by itself once it's through.
    val waiting = Community.sent.any { it.why == null }
    LaunchedEffect(waiting) {
        while (waiting) {
            Community.load(force = true)
            delay(25_000)
        }
    }
    val newest = SharedView.newest
    val most = SharedView.most
    val all = Community.themes
    val list = remember(all, newest) {
        val ours = SonderThemes.all.map { Listed(it) }
        val seen = all.filter { !it.hidden }
        // SonderWeb's own look is always first: it's the way back.
        listOf(Listed(null)) + if (newest) {
            seen.sortedByDescending { it.n }.map { Listed(it.theme, it) } + ours
        } else {
            // Ours have no stars, so well liked ones go before them and the rest after.
            val (liked, rest) = seen.sortedWith(compareByDescending<SharedTheme> { it.rank }.thenByDescending { it.n }).partition { it.rank > 3.5f }
            liked.map { Listed(it.theme, it) } + ours + rest.map { Listed(it.theme, it) }
        }
    }
    val query = SharedView.query
    val filters = SharedView.filters
    val found = remember(list, query, filters) {
        list.filter { t ->
            val by = t.shared?.let { Community.nameOf(it.by) } ?: SonderThemes.AUTHOR
            ThemeSearch.fits(filters, t.theme, t.shared == null, t.rated) &&
                ThemeSearch.finds(query, t.theme?.name ?: "SonderWeb", by, t.theme?.about ?: "")
        }
    }

    Community.sent.forEach { s ->
        Row(
            Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp).fillMaxWidth().settingsCard(18.dp).padding(start = 18.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f).padding(vertical = 6.dp)) {
                Text(s.name, color = p.text, fontSize = 16.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(s.why?.let { "Not published. $it." } ?: "Being checked, a few minutes", color = p.faint, fontSize = 13.sp, lineHeight = 18.sp)
            }
            if (s.why != null) Word("OK", p.accentInk) { Community.forget(s) }
        }
    }
    if (Community.isOwner) {
        val reported = all.filter { it.hidden }
        if (reported.isNotEmpty()) {
            Text("Reported", color = p.danger, fontSize = 15.sp, modifier = Modifier.padding(start = 32.dp, top = 16.dp, bottom = 12.dp))
            Grid(ui, reported.map { Listed(it.theme, it) }, onMaker, onPick)
        }
    }
    FindThemes(list)
    if (all.isEmpty()) {
        Spacer(Modifier.height(16.dp))
    } else {
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp), horizontalArrangement = Arrangement.End) {
            Segmented(listOf("Top", "New"), if (newest) 1 else 0, p.accent) { SharedView.newest = it == 1 }
        }
    }
    Grid(ui, found.take(most), onMaker, onPick)
    if (found.isEmpty()) Hint("Nothing matches.")
    if (found.size > most) {
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { Word("Show more", p.accentInk) { SharedView.most += PAGE } }
    }
    when {
        !Community.open -> Unit
        all.isEmpty() && Community.loading -> Hint("Loading…")
        Community.failed -> Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.weight(1f)) { Hint("The latest themes couldn't be loaded.") }
            Word("Try again", p.accentInk) { Community.load(force = true) }
            Spacer(Modifier.width(12.dp))
        }
    }
    if (Community.isOwner && Community.banned.isNotEmpty()) {
        GroupTitle("Banned")
        Community.banned.forEach { name ->
            Row(Modifier.fillMaxWidth().padding(start = 32.dp, end = 20.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(name, color = p.text, fontSize = 16.sp, modifier = Modifier.weight(1f))
                Word("Unban", p.accentInk) { Community.unban(name) }
            }
        }
    }
}

private val Listed.rated: Float get() = shared?.takeIf { it.votes > 0 }?.stars ?: 0f

/** The search field, with the filters behind its button. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FindThemes(list: List<Listed>) {
    val p = LocalPalette.current
    val keys = LocalSoftwareKeyboardController.current
    val query = SharedView.query
    val on = SharedView.filters
    Row(
        Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp).fillMaxWidth().settingsCard(26.dp).height(52.dp).padding(start = 18.dp, end = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Outlined.Search, null, tint = p.mute, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(14.dp))
        Box(Modifier.weight(1f)) {
            if (query.isEmpty()) Text("Search themes and makers", color = p.faint, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            BasicTextField(
                query,
                {
                    SharedView.query = it.take(60)
                    SharedView.most = PAGE
                },
                singleLine = true,
                textStyle = TextStyle(fontFamily = Inter, color = p.text, fontSize = 15.sp),
                cursorBrush = SolidColor(p.accentInk),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { keys?.hide() }),
                modifier = Modifier.fillMaxWidth(),
            )
        }
        if (query.isNotEmpty()) {
            Box(Modifier.size(40.dp).clip(CircleShape).clickable { SharedView.query = "" }, contentAlignment = Alignment.Center) {
                Icon(Icons.Outlined.Close, "Clear", tint = p.mute, modifier = Modifier.size(20.dp))
            }
        }
        // Lit while something is filtered out, also with the choices folded away.
        Box(
            Modifier.size(40.dp).clip(CircleShape).background(if (on.isEmpty()) Color.Transparent else p.accent).clickable { SharedView.choosing = !SharedView.choosing },
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Outlined.Tune, "Filters", tint = if (on.isEmpty()) p.text else p.onAccent, modifier = Modifier.size(22.dp))
        }
    }
    AnimatedVisibility(SharedView.choosing) {
        // Only what there is something of.
        val some = remember(list, on) { ThemeFilter.entries.filter { f -> f in on || list.any { it.theme != null && f.fits(it.theme, it.shared == null, it.rated) } } }
        FlowRow(
            Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            some.forEach { f ->
                val lit = f in on
                Text(
                    f.label,
                    color = if (lit) p.onAccent else p.text,
                    fontSize = 14.sp,
                    maxLines = 1,
                    modifier = Modifier
                        .clip(RoundedCornerShape(20.dp))
                        .background(if (lit) p.accent else p.field)
                        .clickable {
                            SharedView.filters = if (lit) on - f else on + f
                            SharedView.most = PAGE
                        }
                        .padding(horizontal = 14.dp, vertical = 9.dp),
                )
            }
        }
    }
}

@Composable
private fun Grid(ui: UiState, list: List<Listed>, onMaker: ((String) -> Unit)?, onPick: (Listed) -> Unit) {
    list.chunked(2).forEach { line ->
        Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, bottom = 20.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            line.forEach { t ->
                val name = t.shared?.let { Community.nameOf(it.by) } ?: SonderThemes.AUTHOR
                // (When the order changes, a picture goes along with its theme.)
                key(t.shared?.n ?: t.theme?.id ?: "own") {
                    // On someone's page every theme is theirs.
                    ThemeEntry(ui, t.theme, if (onMaker == null) "" else "by $name", Modifier.weight(1f), t.shared, if (onMaker == null) null else ({ onMaker(name) })) { onPick(t) }
                }
            }
            if (line.size == 1) Spacer(Modifier.weight(1f))
        }
    }
}

/** A maker's GitHub picture; until it's here, or without one, the first letter of the name. */
@Composable
private fun Face(name: String, size: Int) {
    val p = LocalPalette.current
    val shape = LocalSettingsLook.current?.let { faceOf(it) } ?: CircleShape
    LaunchedEffect(name) { Community.loadFace(name) }
    val face = Community.face(name)
    Box(Modifier.size(size.dp).clip(shape).background(p.field), contentAlignment = Alignment.Center) {
        if (face != null) {
            Image(face, null, contentScale = ContentScale.Crop, modifier = Modifier.matchParentSize())
        } else {
            Text(name.take(1).uppercase(), color = p.text, fontSize = (size * 0.42f).sp, fontWeight = FontWeight.Medium)
        }
    }
}

/** Someone's page: their picture, how their themes are liked, and all of them. */
@Composable
internal fun MakerPage(ui: UiState, name: String, onBack: () -> Unit) {
    val p = LocalPalette.current
    LaunchedEffect(Unit) { Community.load() }
    val ours = name == SonderThemes.AUTHOR
    val you = Community.me?.let { Community.nameOf(it) == name } == true
    val shared = Community.of(name)
    val official = if (ours) SonderThemes.all else emptyList()
    val votes = shared.sumOf { it.votes }
    var picked by remember { mutableStateOf<SharedTheme?>(null) }
    var asking by remember { mutableStateOf<ThemeSpec?>(null) }
    var banning by remember { mutableStateOf(false) }
    picked?.let { s -> ThemeSheet(ui, s.theme, Community.themes.firstOrNull { it.n == s.n } ?: s) { picked = null } }
    asking?.let { ThemeSheet(ui, it) { asking = null } }

    Row(Modifier.fillMaxWidth().padding(start = 24.dp, end = 20.dp, top = 12.dp, bottom = 20.dp), verticalAlignment = Alignment.CenterVertically) {
        Face(name, 76)
        Spacer(Modifier.width(18.dp))
        Column(Modifier.weight(1f)) {
            val n = official.size + shared.size
            Text(if (n == 1) "1 theme" else "$n themes", color = p.text, fontSize = 18.sp, fontWeight = FontWeight.Medium)
            Row(Modifier.padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Star, null, tint = if (votes > 0) p.accentInk else p.line, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(5.dp))
                Text(
                    if (votes == 0) "No ratings yet" else String.format(Locale.US, "%.1f", shared.sumOf { it.stars.toDouble() * it.votes } / votes) + if (votes == 1) " from 1 rating" else " from $votes ratings",
                    color = p.mute,
                    fontSize = 14.sp,
                )
            }
        }
        if (you) {
            Word("Sign out", p.mute) {
                Community.signOut()
                onBack()
            }
        } else if (Community.isOwner && !ours) {
            Word("Ban", p.danger) { banning = true }
        }
    }

    Grid(ui, official.map { Listed(it) } + shared.map { Listed(it.theme, it) }, null) { if (it.shared != null) picked = it.shared else asking = it.theme }
    if (shared.isEmpty() && official.isEmpty()) Hint(if (you) "Nothing here yet. Share one from Make your own." else "Nothing shared yet.")

    if (banning) {
        AlertDialog(
            onDismissRequest = { banning = false },
            containerColor = p.card,
            title = { Text("Ban $name? All their themes and ratings go too.", color = p.text, fontSize = 20.sp, lineHeight = 26.sp) },
            confirmButton = {
                TextButton({
                    banning = false
                    Community.ban(name)
                    onBack()
                }) { Text("Ban", color = p.danger) }
            },
            dismissButton = { TextButton({ banning = false }) { Text("Cancel", color = p.text) } },
        )
    }
}

@Composable
private fun Word(label: String, color: Color, onClick: () -> Unit) {
    Text(
        label,
        color = color,
        fontSize = 15.sp,
        fontWeight = FontWeight.Medium,
        modifier = Modifier.clip(RoundedCornerShape(12.dp)).clickable(onClick = onClick).padding(horizontal = 12.dp, vertical = 10.dp),
    )
}

/** On a shared theme's sheet: its stars, yours to give, and what else you can do with it. */
@Composable
internal fun SharedActions(ui: UiState, t: SharedTheme, onDone: () -> Unit) {
    val p = LocalPalette.current
    val yours = t.by.equals(Community.me, ignoreCase = true)
    // What waits for you to sign in, and what asks once more: its question, button and action.
    var after by remember { mutableStateOf<(() -> Unit)?>(null) }
    var sure by remember { mutableStateOf<Triple<String, String, () -> Unit>?>(null) }
    val signed: (() -> Unit) -> Unit = { if (Community.me != null) it() else after = it }

    Average(t, Modifier.padding(top = 10.dp))
    if (!yours) {
        val given = Community.mine[t.n] ?: 0
        Row(Modifier.padding(top = 6.dp).offset(x = (-8).dp)) {
            (1..5).forEach { i ->
                Box(Modifier.size(46.dp).clip(CircleShape).clickable { signed { Community.rate(t, i) } }, contentAlignment = Alignment.Center) {
                    Icon(Icons.Filled.Star, if (i == 1) "1 star" else "$i stars", tint = if (i <= given) p.accentInk else p.line, modifier = Modifier.size(32.dp))
                }
            }
        }
    }
    Row(Modifier.padding(top = 2.dp).offset(x = (-12).dp)) {
        if (!yours && !Community.isOwner) {
            Word("Report", p.mute) { sure = Triple("Report ${t.theme.name}?", "Report") { signed { Community.report(t) } } }
        }
        if (yours || Community.isOwner) {
            val word = if (yours) "Delete" else "Remove"
            Word(word, p.danger) { sure = Triple("$word ${t.theme.name} for everyone?", word) { Community.remove(t); onDone() } }
        }
        if (Community.isOwner) {
            if (!yours) Word("Ban ${t.by}", p.danger) { sure = Triple("Ban ${t.by}? All their themes and ratings go too.", "Ban") { Community.ban(t); onDone() } }
            if (t.hidden) Word("Keep", p.accentInk) { Community.keep(t); onDone() }
        }
    }

    sure?.let { (question, button, action) ->
        AlertDialog(
            onDismissRequest = { sure = null },
            containerColor = p.card,
            title = { Text(question, color = p.text, fontSize = 20.sp, lineHeight = 26.sp) },
            confirmButton = { TextButton({ sure = null; action() }) { Text(button, color = p.danger) } },
            dismissButton = { TextButton({ sure = null }) { Text("Cancel", color = p.text) } },
        )
    }
    after?.let { then -> SignIn(ui, { after = null }, then) }
}

/** Signing in to GitHub: a code to type on its own page, so no password ever comes by here. */
@Composable
internal fun SignIn(ui: UiState, onDone: () -> Unit, then: () -> Unit) {
    val p = LocalPalette.current
    LaunchedEffect(Unit) { Community.signIn(then) }
    val code = Community.code
    // It worked, or it's over.
    var had by remember { mutableStateOf(false) }
    val waiting = Community.waiting
    LaunchedEffect(waiting) { if (waiting) had = true else if (had) onDone() }
    AlertDialog(
        onDismissRequest = {
            Community.stopSigningIn()
            onDone()
        },
        containerColor = p.card,
        title = { Text("Sign in to GitHub", color = p.text) },
        text = {
            Column {
                Text("Type this code on GitHub's page. SonderWeb can only write on the themes page there.", color = p.mute, fontSize = 15.sp, lineHeight = 21.sp)
                Text(
                    code ?: "…",
                    color = p.text,
                    fontSize = 30.sp,
                    fontWeight = FontWeight.Medium,
                    letterSpacing = 2.sp,
                    fontFamily = InterFonts,
                    maxLines = 1,
                    modifier = Modifier.padding(top = 16.dp).align(Alignment.CenterHorizontally),
                )
            }
        },
        confirmButton = {
            TextButton({
                code?.let {
                    val cm = Browser.app.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    cm.setPrimaryClip(ClipData.newPlainText("Code", it))
                    // (It goes on waiting for GitHub's answer after this is closed.)
                    onDone()
                    ui.panel = Panel.None
                    Browser.newTab("https://github.com/login/device", isPrivate = false)
                }
            }, enabled = code != null) { Text("Copy and open", color = if (code != null) p.accent else p.faint) }
        },
        dismissButton = {
            TextButton({
                Community.stopSigningIn()
                onDone()
            }) { Text("Cancel", color = p.text) }
        },
    )
}

/** Asked before a theme of yours goes to everyone. */
@Composable
internal fun ShareTheme(ui: UiState, t: ThemeSpec, onDone: () -> Unit) {
    val p = LocalPalette.current
    var about by remember { mutableStateOf(t.about.take(Community.MOST_WORDS)) }
    var signingIn by remember { mutableStateOf(false) }
    val send = { Community.send(t.copy(about = about.trim())) { Browser.host?.toast("Sent. It's in Community themes in a few minutes") } }
    if (signingIn) {
        SignIn(ui, onDone, send)
        return
    }
    AlertDialog(
        onDismissRequest = onDone,
        containerColor = p.card,
        title = { Text("Share ${t.name}?", color = p.text) },
        text = {
            Column {
                Text(
                    listOfNotNull(
                        "Everyone can see and use it, with your GitHub name on it.",
                        "Your picture goes with it.".takeIf { t.start.art == StartArt.PICTURE },
                        "Your font doesn't: others see Inter.".takeIf { t.font == ThemeFont.OWN },
                    ).joinToString(" "),
                    color = p.mute,
                    fontSize = 15.sp,
                    lineHeight = 21.sp,
                )
                Spacer(Modifier.height(14.dp))
                SettingsField(about, "Description (optional)", lines = 4) { about = it.replace('\n', ' ').take(Community.MOST_WORDS) }
            }
        },
        confirmButton = {
            TextButton({
                if (Community.me == null) {
                    signingIn = true
                } else {
                    send()
                    onDone()
                }
            }) { Text("Share", color = p.accent) }
        },
        dismissButton = { TextButton(onDone) { Text("Cancel", color = p.text) } },
    )
}
