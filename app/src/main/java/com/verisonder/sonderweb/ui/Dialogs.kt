package com.verisonder.sonderweb.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import kotlinx.coroutines.launch
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.Icon
import androidx.compose.animation.animateContentSize
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.verisonder.sonderweb.browser.Browser
import com.verisonder.sonderweb.browser.ContextMenu
import com.verisonder.sonderweb.browser.Downloads
import com.verisonder.sonderweb.browser.PromptUi
import com.verisonder.sonderweb.browser.Prompts
import com.verisonder.sonderweb.browser.Ublock
import org.mozilla.geckoview.GeckoSession
import org.mozilla.geckoview.GeckoView

/** Shows one waiting page dialog. Every way out answers the page exactly once. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PromptDialog(prompt: PromptUi) {
    val p = LocalPalette.current
    var answered by remember(prompt) { mutableStateOf(false) }
    fun finish(block: () -> Unit) {
        if (answered) return
        answered = true
        Prompts.remove(prompt)
        block()
    }

    when (prompt) {
        is PromptUi.Ask -> AlertDialog(
            onDismissRequest = { finish { prompt.onResult(false) } },
            containerColor = p.card,
            title = { Text(prompt.title, color = p.text, fontSize = 18.sp) },
            text = prompt.message?.let { { Text(it, color = p.mute) } },
            confirmButton = {
                TextButton({ finish { prompt.onResult(true) } }) {
                    Text(prompt.positive, color = p.accent, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = prompt.negative?.let { neg ->
                { TextButton({ finish { prompt.onResult(false) } }) { Text(neg, color = p.text) } }
            },
        )

        is PromptUi.TextInput -> {
            var value by remember(prompt) { mutableStateOf(prompt.initial) }
            AlertDialog(
                onDismissRequest = { finish { prompt.onResult(null) } },
                containerColor = p.card,
                title = { Text(prompt.title, color = p.text, fontSize = 18.sp) },
                text = {
                    Column {
                        prompt.message?.let { Text(it, color = p.mute, modifier = Modifier.padding(bottom = 10.dp)) }
                        OutlinedTextField(value, { value = it }, singleLine = true, colors = fieldColors())
                    }
                },
                confirmButton = { TextButton({ finish { prompt.onResult(value) } }) { Text("OK", color = p.accent) } },
                dismissButton = { TextButton({ finish { prompt.onResult(null) } }) { Text("Cancel", color = p.text) } },
            )
        }

        is PromptUi.Login -> {
            var user by remember(prompt) { mutableStateOf(prompt.initialUser) }
            var pass by remember(prompt) { mutableStateOf("") }
            AlertDialog(
                onDismissRequest = { finish { prompt.onResult(null) } },
                containerColor = p.card,
                title = { Text(prompt.title, color = p.text, fontSize = 18.sp) },
                text = {
                    Column {
                        prompt.message?.let { Text(it, color = p.mute, modifier = Modifier.padding(bottom = 10.dp)) }
                        if (!prompt.passwordOnly) {
                            OutlinedTextField(
                                user,
                                { user = it },
                                label = { Text("Username") },
                                singleLine = true,
                                colors = fieldColors(),
                            )
                            Spacer(Modifier.size(8.dp))
                        }
                        OutlinedTextField(
                            pass,
                            { pass = it },
                            label = { Text("Password") },
                            singleLine = true,
                            visualTransformation = PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                            colors = fieldColors(),
                        )
                    }
                },
                confirmButton = {
                    TextButton({ finish { prompt.onResult(user to pass) } }) { Text("Sign in", color = p.accent) }
                },
                dismissButton = { TextButton({ finish { prompt.onResult(null) } }) { Text("Cancel", color = p.text) } },
            )
        }

        is PromptUi.Choose -> ChooseDialog(prompt) { picked -> finish { prompt.onResult(picked) } }

        is PromptUi.PickLogin -> AlertDialog(
            onDismissRequest = { finish { prompt.onResult(null) } },
            containerColor = p.card,
            title = { Text(prompt.title, color = p.text, fontSize = 18.sp) },
            text = {
                LazyColumn(Modifier.heightIn(max = 420.dp)) {
                    itemsIndexed(prompt.rows) { i, row ->
                        Column(
                            Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { finish { prompt.onResult(i) } }
                                .padding(horizontal = 8.dp, vertical = 10.dp),
                        ) {
                            Text(row.first, color = p.text, fontSize = 16.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(row.second, color = p.faint, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            },
            confirmButton = {
                // Not answered yet: the search below answers the page instead.
                prompt.more?.let { more ->
                    TextButton({ finish { more() } }) { Text("Other passwords", color = p.accent) }
                }
            },
            dismissButton = { TextButton({ finish { prompt.onResult(null) } }) { Text("Cancel", color = p.text) } },
        )

        is PromptUi.SearchLogin -> {
            var all by remember(prompt) { mutableStateOf<List<com.verisonder.sonderweb.sync.SavedPassword>?>(null) }
            var query by remember(prompt) { mutableStateOf("") }
            LaunchedEffect(prompt) { com.verisonder.sonderweb.sync.FxSync.listPasswords { all = it } }
            val shown = remember(all, query) {
                val q = query.trim()
                all.orEmpty().filter { q.isEmpty() || it.site.contains(q, true) || it.username.contains(q, true) }
            }
            AlertDialog(
                onDismissRequest = { finish { prompt.onResult(null) } },
                containerColor = p.card,
                title = { Text("Use a saved password", color = p.text, fontSize = 18.sp) },
                text = {
                    Column {
                        Text(
                            "It will be filled in on ${prompt.host}. Only pick one made for this site.",
                            color = p.mute,
                            fontSize = 13.sp,
                        )
                        if ((all?.size ?: 0) > 1) {
                            OutlinedTextField(
                                value = query,
                                onValueChange = { query = it },
                                placeholder = { Text("Search by site or username", color = p.faint) },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                colors = fieldColors(),
                                modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
                            )
                        }
                        when {
                            all == null -> Text("Loading…", color = p.faint, modifier = Modifier.padding(top = 14.dp))
                            shown.isEmpty() -> Text(
                                if (all.isNullOrEmpty()) "No saved passwords yet." else "Nothing matches.",
                                color = p.faint,
                                modifier = Modifier.padding(top = 14.dp),
                            )
                            else -> LazyColumn(Modifier.heightIn(max = 360.dp).padding(top = 6.dp)) {
                                itemsIndexed(shown) { _, saved ->
                                    Column(
                                        Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(10.dp))
                                            .clickable { finish { prompt.onResult(saved) } }
                                            .padding(horizontal = 8.dp, vertical = 10.dp),
                                    ) {
                                        Text(saved.site, color = p.text, fontSize = 16.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(
                                            saved.username.ifBlank { "(no username)" },
                                            color = p.faint,
                                            fontSize = 13.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            }
                        }
                    }
                },
                confirmButton = {},
                dismissButton = { TextButton({ finish { prompt.onResult(null) } }) { Text("Cancel", color = p.text) } },
            )
        }

        is PromptUi.PickColor -> {
            val colors = remember(prompt) {
                (prompt.presets + listOf(
                    "#000000", "#FFFFFF", "#9CA3AF", "#EF4444", "#F97316", "#EAB308", "#22C55E",
                    "#14B8A6", "#3B82F6", "#6366F1", "#A855F7", "#EC4899", "#78350F", "#1E3A8A",
                )).map { it.uppercase() }.distinct()
            }
            var picked by remember(prompt) { mutableStateOf(prompt.initial.uppercase()) }
            AlertDialog(
                onDismissRequest = { finish { prompt.onResult(null) } },
                containerColor = p.card,
                title = { Text("Pick a colour", color = p.text, fontSize = 18.sp) },
                text = {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        colors.forEach { hex ->
                            val c = runCatching { Color(android.graphics.Color.parseColor(hex)) }.getOrNull() ?: return@forEach
                            Box(
                                Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(c)
                                    .border(if (hex == picked) 3.dp else 1.dp, if (hex == picked) p.accent else p.line, CircleShape)
                                    .clickable { picked = hex },
                            )
                        }
                    }
                },
                confirmButton = { TextButton({ finish { prompt.onResult(picked.lowercase()) } }) { Text("OK", color = p.accent) } },
                dismissButton = { TextButton({ finish { prompt.onResult(null) } }) { Text("Cancel", color = p.text) } },
            )
        }
    }
}

@Composable
private fun fieldColors() = LocalPalette.current.let { p ->
    OutlinedTextFieldDefaults.colors(
        focusedTextColor = p.text,
        unfocusedTextColor = p.text,
        focusedBorderColor = p.accent,
        unfocusedBorderColor = p.line,
        cursorColor = p.accent,
        focusedLabelColor = p.accent,
        unfocusedLabelColor = p.mute,
    )
}

@Composable
private fun ChooseDialog(prompt: PromptUi.Choose, done: (List<org.mozilla.geckoview.GeckoSession.PromptDelegate.ChoicePrompt.Choice>?) -> Unit) {
    val p = LocalPalette.current
    val selected = remember(prompt) {
        mutableStateListOf<String>().apply { prompt.rows.forEach { r -> r.choice?.takeIf { it.selected }?.let { add(it.id) } } }
    }
    AlertDialog(
        onDismissRequest = { done(null) },
        containerColor = p.card,
        title = prompt.title?.takeIf { it.isNotBlank() }?.let { { Text(it, color = p.text, fontSize = 18.sp) } },
        text = {
            LazyColumn(Modifier.heightIn(max = 420.dp)) {
                itemsIndexed(prompt.rows) { _, row ->
                    val c = row.choice
                    if (row.header || c == null) {
                        Text(
                            row.label,
                            color = p.faint,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(top = 10.dp, bottom = 4.dp),
                        )
                    } else {
                        val on = c.id in selected
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable(enabled = !c.disabled) {
                                    if (prompt.multiple) {
                                        if (on) selected.remove(c.id) else selected.add(c.id)
                                    } else {
                                        done(listOf(c))
                                    }
                                }
                                .padding(start = if (row.indent) 12.dp else 0.dp, top = 2.dp, bottom = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            if (prompt.multiple) {
                                Checkbox(on, null, enabled = !c.disabled, colors = CheckboxDefaults.colors(checkedColor = p.accent))
                            } else {
                                RadioButton(on, null, enabled = !c.disabled, colors = RadioButtonDefaults.colors(selectedColor = p.accent))
                            }
                            Text(
                                row.label,
                                color = if (c.disabled) p.faint else p.text,
                                fontSize = 15.sp,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (prompt.multiple) {
                TextButton({
                    done(prompt.rows.mapNotNull { it.choice }.filter { it.id in selected })
                }) { Text("OK", color = p.accent) }
            }
        },
        dismissButton = { TextButton({ done(null) }) { Text("Cancel", color = p.text) } },
    )
}

/** Long-press on a link or image. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ContextSheet(req: ContextMenu.Request) {
    val p = LocalPalette.current
    val ctx = LocalContext.current
    val state = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    // Picking an item: the sheet slides away first instead of vanishing.
    val close: () -> Unit = {
        scope.launch { state.hide() }.invokeOnCompletion { ContextMenu.dismiss() }
    }
    fun copy(text: String) {
        val cm = ctx.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        cm.setPrimaryClip(ClipData.newPlainText("link", text))
    }

    ModalBottomSheet(
        onDismissRequest = close,
        sheetState = state,
        containerColor = p.bar,
        contentColor = p.text,
        dragHandle = null,
    ) {
        Column(Modifier.navigationBarsPadding().padding(vertical = 8.dp)) {
            Text(
                req.link ?: req.src ?: "",
                color = p.faint,
                fontSize = 12.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp),
            )
            req.link?.let { link ->
                MenuRow(Icons.Outlined.OpenInNew, "Open in new tab") {
                    Browser.newTab(link, isPrivate = req.tab.isPrivate, select = false, opener = req.tab)
                    Browser.host?.toast("Opened in a new tab", "Switch") {
                        Browser.tabs.lastOrNull { it.url == link }?.let { Browser.select(it) }
                    }
                    close()
                }
                if (!req.tab.isPrivate) {
                    MenuRow(Icons.Outlined.VisibilityOff, "Open in private tab") {
                        Browser.newTab(link, isPrivate = true)
                        close()
                    }
                }
                MenuRow(Icons.Outlined.ContentCopy, "Copy link") {
                    copy(link)
                    close()
                }
                MenuRow(Icons.Outlined.Share, "Share link") {
                    Browser.host?.share(link, req.linkText)
                    close()
                }
                if (!ContextMenu.isMedia(req)) {
                    MenuRow(Icons.Outlined.Download, "Download link") {
                        Downloads.fetch(link, req.tab.isPrivate, req.tab.url)
                        close()
                    }
                }
            }
            req.src?.takeIf { ContextMenu.isMedia(req) }?.let { src ->
                MenuRow(Icons.Outlined.Image, if (req.type == GeckoSession.ContentDelegate.ContextElement.TYPE_IMAGE) "Open image in new tab" else "Open media in new tab") {
                    Browser.newTab(src, isPrivate = req.tab.isPrivate, opener = req.tab)
                    close()
                }
                MenuRow(Icons.Outlined.Download, if (req.type == GeckoSession.ContentDelegate.ContextElement.TYPE_IMAGE) "Save image" else "Save media") {
                    Downloads.fetch(src, req.tab.isPrivate, req.tab.url)
                    close()
                }
                MenuRow(Icons.Outlined.ContentCopy, "Copy image address") {
                    copy(src)
                    close()
                }
            }
        }
    }
}

/** uBlock Origin's own panel (what's blocked, the power button for this site). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UblockSheet(session: GeckoSession) {
    val p = LocalPalette.current
    val ctx = LocalContext.current
    // The panel is drawn on the theme's page colour, and the sheet around it too.
    val themed = Browser.current?.isPrivate != true && com.verisonder.sonderweb.data.AppTheme.of(com.verisonder.sonderweb.core.ThemePart.COLORS) != null
    val back = if (themed) p.bg else p.bar
    val state = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val height = LocalConfiguration.current.screenHeightDp * 0.72f
    // Fits the panel when it says how tall it is (uBlock's does), up to most of the screen.
    val said = com.verisonder.sonderweb.browser.Extensions.popupHeight
    val fit by androidx.compose.animation.core.animateDpAsState(
        if (said > 0) said.toFloat().coerceAtMost(height).dp else 420.dp,
        androidx.compose.animation.core.spring(dampingRatio = 1f, stiffness = 500f),
        label = "panel",
    )
    // The panel's own colour until it has drawn (no white flash while it opens).
    val view = remember(session) { GeckoView(ctx).apply { coverUntilFirstPaint(back.toArgb()) } }
    DisposableEffect(session) {
        view.setSession(session)
        onDispose { view.releaseSession() }
    }
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    val density = androidx.compose.ui.platform.LocalDensity.current.density
    // Pulling the handle up gives the panel more room (up to nearly the whole screen), down gives
    // it less; pulled well below its smallest size, it closes. Null: the panel's own size.
    var manual by remember(session) { mutableStateOf<Float?>(null) }
    val tallest = LocalConfiguration.current.screenHeightDp * 0.9f
    val smallest = 160f
    ModalBottomSheet(
        onDismissRequest = { Ublock.closePopup() },
        sheetState = state,
        // The sheet itself doesn't follow the finger: swipes inside belong to the panel, so
        // a tall one (NopeCHA's) scrolls. The handle resizes it, and closes it with a swipe down.
        sheetGesturesEnabled = false,
        containerColor = back,
        dragHandle = {
            // The height the finger asks for, before it's held between the smallest and tallest.
            var wanted by remember { mutableStateOf(0f) }
            Box(
                Modifier
                    .fillMaxWidth()
                    .pointerInput(Unit) {
                        detectVerticalDragGestures(
                            onDragStart = { wanted = manual ?: fit.value },
                            onDragEnd = {
                                if (wanted < smallest - 60f) {
                                    scope.launch { state.hide() }.invokeOnCompletion { Ublock.closePopup() }
                                }
                            },
                        ) { change, dy ->
                            change.consume()
                            wanted -= dy / density
                            manual = wanted.coerceIn(smallest, tallest)
                        }
                    }
                    .padding(vertical = 10.dp),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    Modifier
                        .size(width = 36.dp, height = 4.dp)
                        .clip(CircleShape)
                        .background(p.line),
                )
            }
        },
    ) {
        // No light band behind the gesture bar: the sheet's own colour runs to the edge.
        val own = androidx.compose.ui.platform.LocalView.current
        androidx.compose.runtime.SideEffect {
            val window = generateSequence(own as? android.view.ViewParent) { it.parent }
                .filterIsInstance<androidx.compose.ui.window.DialogWindowProvider>().firstOrNull()?.window
            if (window != null) {
                if (android.os.Build.VERSION.SDK_INT >= 29) window.isNavigationBarContrastEnforced = false
                @Suppress("DEPRECATION")
                window.navigationBarColor = android.graphics.Color.TRANSPARENT
                androidx.core.view.WindowCompat.getInsetsController(window, own).isAppearanceLightNavigationBars = !p.dark
            }
        }
        Box(
            Modifier
                .fillMaxWidth()
                .height(manual?.dp ?: fit)
                .navigationBarsPadding(),
        ) {
            AndroidView(factory = { view.loose() }, modifier = Modifier.fillMaxWidth().fillMaxHeight())
            // A cover in the sheet's colour until the panel has really drawn: it says so by
            // reporting its height (uBlock's does); others get a moment. No white flash.
            var shown by remember(session) { mutableStateOf(false) }
            LaunchedEffect(session, said > 0) {
                kotlinx.coroutines.delay(if (said > 0) 150 else 1200)
                shown = true
            }
            val cover by androidx.compose.animation.core.animateFloatAsState(
                if (shown) 0f else 1f,
                androidx.compose.animation.core.tween(180),
                label = "panelCover",
            )
            if (cover > 0.01f) {
                Box(Modifier.fillMaxSize().graphicsLayer { alpha = cover }.background(back))
            }
        }
    }
}

/** "Open in <app>?": the app, or stay in the browser. Nothing opens until you choose. */
@Composable
fun OpenAppDialog(ask: com.verisonder.sonderweb.browser.AppLinks.Ask) {
    val p = LocalPalette.current
    val links = com.verisonder.sonderweb.browser.AppLinks
    AlertDialog(
        onDismissRequest = { links.stayInBrowser() },
        containerColor = p.card,
        icon = ask.icon?.let { bmp ->
            {
                androidx.compose.foundation.Image(
                    bmp.asImageBitmap(),
                    null,
                    modifier = Modifier.size(48.dp).clip(RoundedCornerShape(12.dp)),
                )
            }
        },
        title = { Text(if (ask.site != null) "Open ${ask.app}?" else "Open in ${ask.app}?", color = p.text, fontSize = 18.sp) },
        text = {
            Text(
                when {
                    ask.site != null -> "${ask.site} is trying to open ${ask.app} on its own. Nothing opens unless you say so."
                    ask.stay != null -> "This link can open in the app, or stay here in SonderWeb."
                    else -> "This link wants to open another app."
                },
                color = p.mute,
            )
        },
        confirmButton = {
            TextButton({ links.openApp() }) { Text("Open app", color = p.accent, fontWeight = FontWeight.SemiBold) }
        },
        dismissButton = {
            TextButton({ links.stayInBrowser() }) {
                Text(
                    when {
                        ask.site != null -> "Don't open"
                        ask.stay != null -> "Stay in browser"
                        else -> "Cancel"
                    },
                    color = p.text,
                )
            }
        },
    )
}

/** Translate page: From (what the page is in) and To, each opening its list of languages. */
@Composable
fun TranslateDialog(ask: com.verisonder.sonderweb.browser.Translate.Ask) {
    val p = LocalPalette.current
    val t = com.verisonder.sonderweb.browser.Translate
    var from by remember(ask) { mutableStateOf(ask.from) }
    var to by remember(ask) { mutableStateOf(ask.to) }
    // Which list is open: 0 none, 1 From, 2 To.
    var open by remember(ask) { mutableStateOf(if (ask.from == null) 1 else 0) }
    AlertDialog(
        onDismissRequest = { t.answer(null, null) },
        containerColor = p.card,
        title = { Text("Translate page", color = p.text, fontSize = 18.sp) },
        text = {
            Column(Modifier.animateContentSize(androidx.compose.animation.core.spring(dampingRatio = 0.9f, stiffness = 600f))) {
                LanguageRow("From", from?.let { t.label(it) } ?: "Choose", open == 1) { open = if (open == 1) 0 else 1 }
                if (open == 1) {
                    LanguageList(ask.froms, from, detect = true) {
                        from = it
                        open = 0
                    }
                }
                Spacer(Modifier.height(6.dp))
                LanguageRow("To", t.label(to), open == 2) { open = if (open == 2) 0 else 2 }
                if (open == 2) {
                    LanguageList(ask.tos, to) {
                        to = it
                        open = 0
                    }
                }
            }
        },
        confirmButton = {
            TextButton({ t.answer(from, to) }, enabled = from != null && from != to) {
                Text("Translate", color = if (from != null && from != to) p.accent else p.faint, fontWeight = FontWeight.SemiBold)
            }
        },
        dismissButton = {
            TextButton({ t.answer(null, null) }) { Text("Cancel", color = p.text) }
        },
    )
}

@Composable
private fun LanguageRow(label: String, value: String, open: Boolean, onClick: () -> Unit) {
    val p = LocalPalette.current
    val turn by androidx.compose.animation.core.animateFloatAsState(if (open) 180f else 0f, label = "arrow")
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(p.field)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(label, color = p.faint, fontSize = 12.sp)
            Text(value, color = p.text, fontSize = 16.sp)
        }
        Icon(
            androidx.compose.material.icons.Icons.Outlined.KeyboardArrowDown,
            null,
            tint = p.mute,
            modifier = Modifier.graphicsLayer { rotationZ = turn },
        )
    }
}

@Composable
private fun LanguageList(
    langs: List<org.mozilla.geckoview.TranslationsController.Language>,
    picked: String?,
    detect: Boolean = false,
    onPick: (String) -> Unit,
) {
    val p = LocalPalette.current
    val t = com.verisonder.sonderweb.browser.Translate
    val all = (if (detect) listOf(t.DETECT to t.label(t.DETECT)) else emptyList()) + langs.map { it.code to t.label(it) }
    androidx.compose.foundation.lazy.LazyColumn(Modifier.heightIn(max = 260.dp).padding(top = 4.dp)) {
        items(all.size) { i ->
            val (code, name) = all[i]
            val on = code == picked
            Text(
                name,
                color = if (on) p.accent else p.text,
                fontSize = 16.sp,
                fontWeight = if (on) FontWeight.SemiBold else FontWeight.Normal,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { onPick(code) }
                    .padding(horizontal = 16.dp, vertical = 12.dp),
            )
        }
    }
}

/**
 * Settings › Tabs › Ask before opening links from apps: a link from another app shows here first,
 * to open in a normal tab, in a private one, or not at all (back to that app).
 */
@Composable
fun OutsideLinkDialog(url: String, onCancel: () -> Unit, onOpen: (isPrivate: Boolean) -> Unit) {
    val p = LocalPalette.current
    val host = com.verisonder.sonderweb.core.UrlText.host(url)
    AlertDialog(
        onDismissRequest = onCancel,
        containerColor = p.card,
        title = { Text("Open this link?", color = p.text, fontSize = 18.sp) },
        text = {
            Column {
                if (host.isNotBlank()) {
                    Text(host, color = p.text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Spacer(Modifier.height(4.dp))
                }
                Text(url, color = p.mute, fontSize = 13.sp, maxLines = 4, overflow = TextOverflow.Ellipsis)
            }
        },
        confirmButton = {
            TextButton({ onOpen(false) }) { Text("Open", color = p.accent, fontWeight = FontWeight.SemiBold) }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                TextButton(onCancel) { Text("Cancel", color = p.text) }
                TextButton({ onOpen(true) }) { Text("Private tab", color = p.privateAccent) }
            }
        },
    )
}
