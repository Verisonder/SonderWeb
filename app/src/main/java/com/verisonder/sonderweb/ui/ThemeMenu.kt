package com.verisonder.sonderweb.ui

import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Collections
import androidx.compose.material.icons.outlined.Computer
import androidx.compose.material.icons.outlined.Devices
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Extension
import androidx.compose.material.icons.outlined.FindInPage
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material.icons.outlined.PictureInPictureAlt
import androidx.compose.material.icons.outlined.Print
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.outlined.VpnKey
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import com.verisonder.sonderweb.R
import com.verisonder.sonderweb.browser.Tab
import com.verisonder.sonderweb.core.BarItem
import com.verisonder.sonderweb.core.Edge
import com.verisonder.sonderweb.core.MenuItem
import com.verisonder.sonderweb.core.MenuStyle
import com.verisonder.sonderweb.core.Shade
import com.verisonder.sonderweb.core.ThemeIcons
import com.verisonder.sonderweb.core.ThemeSpec
import com.verisonder.sonderweb.core.UrlText
import com.verisonder.sonderweb.data.Profiles
import kotlinx.coroutines.launch

/**
 * The menu as a theme arranges it: square buttons, then a list. Whatever the theme leaves out is
 * behind "More" (one alone is just there), so nothing the browser can do goes missing. [bar]: the theme the bar is from.
 */
@Composable
internal fun ThemeMenu(ui: UiState, tab: Tab, look: ThemeSpec, bar: ThemeSpec?, top: Boolean, all: List<MenuOption>, close: () -> Unit) {
    var more by remember(ui.menu) { mutableStateOf(false) }
    val byId = all.filter { it.id != null }.associateBy { it.id }
    val tiles = look.menu.tiles.mapNotNull { byId[it] }
    val picked = look.menu.rows.mapNotNull { byId[it] }
    // (What's a button on the bar is in reach already.)
    val near = bar?.strips.orEmpty().flatMap { it.pieces.flatten() }.mapNotNull { onBar[it] }
    val rest = all.filter { it !in tiles && it !in picked && it.id !in near }
    // The profile picture lives in the Home button; without one, it's here.
    val homeless = Profiles.enabled && bar != null && bar.strips.none { s -> s.pieces.any { BarItem.HOME in it } }
    val rows = buildList {
        if (homeless) {
            add(MenuOption("Profile: " + Profiles.active.name, Icons.Outlined.AccountCircle) {
                close()
                ui.profiles = true
            })
        }
        addAll(picked)
        if (more || rest.size == 1) addAll(rest) else if (rest.isNotEmpty()) add(MenuOption("More", Icons.Outlined.MoreHoriz) { more = true })
    }
    when (look.menu.style) {
        MenuStyle.CARD -> MenuPopup(expanded = ui.menu, top = top, onDismiss = close, corner = look.surface.corner.dp, surface = look.surface) {
            Column(Modifier.padding(horizontal = 12.dp, vertical = 4.dp)) {
                Tiles(tiles, look)
                rows.forEach { MenuLine(it, look) }
            }
        }
        MenuStyle.SHEET -> Whole(ui.menu, close, Color.Black.copy(alpha = 0.45f)) { state, insets -> Sheet(ui, tab, look, state, insets, tiles, rows, close) }
        MenuStyle.FULL -> Whole(ui.menu, close, Color.Transparent) { state, insets -> Full(look, state, insets, tiles, rows, close) }
        MenuStyle.BUBBLES -> Whole(ui.menu, close, LocalPalette.current.bg.copy(alpha = 0.86f)) { state, insets -> Bubbles(look, bar, state, insets, tiles + rows, close) }
    }
}

/** The menu options that do the same as a button on the bar. */
private val onBar = mapOf(
    BarItem.NEW_TAB to MenuItem.NEW_TAB,
    BarItem.PRIVATE to MenuItem.NEW_PRIVATE,
    BarItem.FORWARD to MenuItem.FORWARD,
    BarItem.RELOAD to MenuItem.RELOAD,
    BarItem.BOOKMARKS to MenuItem.BOOKMARKS,
    BarItem.HISTORY to MenuItem.HISTORY,
    BarItem.SHARE to MenuItem.SHARE,
    BarItem.TRANSLATE to MenuItem.TRANSLATE,
)

/** Room for the camera hole and the gesture bar (a popup's window doesn't know them itself). */
private class Insets(val top: Dp, val bottom: Dp)

/** Empty room above a tall menu, so its first option can be pulled down to the thumb. */
@Composable
private fun reach(): Dp = (LocalConfiguration.current.screenHeightDp * 0.55f).dp

/** Scrolls from the bottom: 0 is the end of the list, near the thumb, and that's where new options show ([count] grew). */
@Composable
private fun rememberFromBottom(state: MutableTransitionState<Boolean>, count: Int): ScrollState {
    val scroll = rememberScrollState()
    LaunchedEffect(count) { if (state.targetState && scroll.value != 0) scroll.animateScrollTo(0) }
    return scroll
}

/** A layer over the whole window, with what's behind it covered by [dim]; tap that to close. */
@Composable
private fun Whole(
    expanded: Boolean,
    onDismiss: () -> Unit,
    dim: Color,
    content: @Composable BoxScope.(MutableTransitionState<Boolean>, Insets) -> Unit,
) {
    val state = remember { MutableTransitionState(false) }
    state.targetState = expanded
    if (!state.currentState && !state.targetState && state.isIdle) return
    val d = LocalDensity.current
    val insets = with(d) { Insets(WindowInsets.displayCutout.getTop(this).toDp(), WindowInsets.navigationBars.getBottom(this).toDp()) }
    val place = remember {
        object : PopupPositionProvider {
            override fun calculatePosition(anchorBounds: IntRect, windowSize: IntSize, layoutDirection: LayoutDirection, popupContentSize: IntSize) =
                IntOffset(0, (windowSize.height - popupContentSize.height).coerceAtLeast(0))
        }
    }
    Popup(popupPositionProvider = place, onDismissRequest = onDismiss, properties = PopupProperties(focusable = true, clippingEnabled = false)) {
        Box(Modifier.fillMaxSize()) {
            AnimatedVisibility(visibleState = state, enter = fadeIn(tween(180)), exit = fadeOut(tween(160))) {
                Box(Modifier.fillMaxSize().background(dim).clickable(interactionSource = null, indication = null) { onDismiss() })
            }
            content(state, insets)
        }
    }
}

/** A card at the bottom, near the thumb. Drag its top down to close it. */
@Composable
private fun BoxScope.Sheet(
    ui: UiState,
    tab: Tab,
    look: ThemeSpec,
    state: MutableTransitionState<Boolean>,
    insets: Insets,
    tiles: List<MenuOption>,
    rows: List<MenuOption>,
    close: () -> Unit,
) {
    val p = LocalPalette.current
    val drag = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    LaunchedEffect(ui.menu) { if (ui.menu) drag.snapTo(0f) }
    val maxH = LocalConfiguration.current.screenHeightDp.dp - 48.dp
    AnimatedVisibility(
        visibleState = state,
        modifier = Modifier.align(Alignment.BottomCenter),
        enter = slideInVertically(spring(dampingRatio = 0.88f, stiffness = 520f)) { it },
        exit = slideOutVertically(tween(200)) { it },
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .graphicsLayer { translationY = drag.value }
                .padding(start = 10.dp, end = 10.dp, top = 24.dp, bottom = insets.bottom + 10.dp)
                .heightIn(max = maxH)
                .surface(look.surface.copy(fill = com.verisonder.sonderweb.core.Fill.SOLID), (look.surface.corner + 8).dp, p.card, p.line)
                .clickable(interactionSource = null, indication = null) { }
                .padding(horizontal = 16.dp),
        ) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .pointerInput(Unit) {
                        detectVerticalDragGestures(
                            onDragEnd = { if (drag.value > 100.dp.toPx()) close() else scope.launch { drag.animateTo(0f) } },
                        ) { change, amount ->
                            change.consume()
                            scope.launch { drag.snapTo((drag.value + amount).coerceAtLeast(0f)) }
                        }
                    }
                    .padding(top = 10.dp, bottom = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(Modifier.size(width = 36.dp, height = 4.dp).clip(RoundedCornerShape(2.dp)).background(p.line))
                val host = UrlText.host(tab.url)
                if (!tab.isBlank && host.isNotEmpty()) {
                    // Which site this is about; tap it for the site panel, like the lock in the address.
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .padding(top = 6.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                close()
                                ui.siteInfo = true
                            }
                            .padding(horizontal = 6.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(if (tab.secure) Icons.Outlined.Lock else Icons.Outlined.Info, "Site information", tint = p.mute, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(9.dp))
                        Text(
                            host,
                            color = p.mute,
                            fontSize = 15.sp,
                            fontFamily = addressFont(look),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
            Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()).padding(bottom = 12.dp)) {
                Tiles(tiles, look)
                rows.forEach { MenuLine(it, look) }
            }
        }
    }
}

/** The whole screen: big buttons, and the rest as a list over them. */
@Composable
private fun BoxScope.Full(
    look: ThemeSpec,
    state: MutableTransitionState<Boolean>,
    insets: Insets,
    tiles: List<MenuOption>,
    rows: List<MenuOption>,
    close: () -> Unit,
) {
    val p = LocalPalette.current
    AnimatedVisibility(
        visibleState = state,
        modifier = Modifier.align(Alignment.BottomCenter),
        enter = fadeIn(tween(140)) + slideInVertically(spring(dampingRatio = 0.9f, stiffness = 600f)) { it / 10 },
        exit = fadeOut(tween(140)) + slideOutVertically(tween(160)) { it / 12 },
    ) {
        val finger = rememberFinger(look)?.takeIf { com.verisonder.sonderweb.browser.Browser.prefs.themeMoves }
        Box(Modifier.fillMaxSize().background(p.bg).watched(finger).clickable(interactionSource = null, indication = null) { }) {
            ThemeArt(look, Modifier.fillMaxSize(), sun = false, finger = finger)
            val scroll = rememberFromBottom(state, rows.size)
            Column(Modifier.fillMaxSize().padding(top = insets.top, bottom = insets.bottom + 12.dp)) {
                // Everything near the thumb: the buttons at the bottom, its name and × under them.
                Column(
                    Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        // What's pulled down fades out above the name, instead of being cut off.
                        .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                        .drawWithContent {
                            drawContent()
                            val h = 28.dp.toPx().coerceAtMost(size.height)
                            val shown = (scroll.value / h).coerceIn(0f, 1f)
                            if (shown > 0f) {
                                drawRect(
                                    Brush.verticalGradient(listOf(Color.Black, Color.Black.copy(alpha = 1f - shown)), startY = size.height - h, endY = size.height),
                                    topLeft = Offset(0f, size.height - h),
                                    size = Size(size.width, h),
                                    blendMode = BlendMode.DstIn,
                                )
                            }
                        }
                        .verticalScroll(scroll, reverseScrolling = true)
                        .padding(start = 20.dp, end = 20.dp, top = reach(), bottom = 8.dp),
                    verticalArrangement = Arrangement.Bottom,
                ) {
                    rows.forEach { MenuLine(it, look, card = true) }
                    Tiles(tiles, look)
                }
                Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("Menu", color = p.text, fontSize = 30.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                    Box(
                        Modifier
                            .size(48.dp)
                            .surface(look.surface, look.surface.corner.dp, p.field, p.line)
                            .clickable(onClick = close),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(stripIcon(BarItem.RELOAD, look.icons, stop = true), "Close", tint = p.text, modifier = Modifier.size(24.dp))
                    }
                }
            }
        }
    }
}

/** Each option in a bubble of its own, in a soft curve beside the dock. */
@Composable
private fun BoxScope.Bubbles(look: ThemeSpec, bar: ThemeSpec?, state: MutableTransitionState<Boolean>, insets: Insets, options: List<MenuOption>, close: () -> Unit) {
    val p = LocalPalette.current
    val left = bar != null && bar.strips.any { it.edge == Edge.LEFT }
    val dock = bar?.strips?.firstOrNull { it.edge == Edge.LEFT || it.edge == Edge.RIGHT }
    val side = if (dock == null) 12.dp else (dock.height + dock.margin).dp + 8.dp
    AnimatedVisibility(
        visibleState = state,
        modifier = Modifier.align(if (left) Alignment.BottomStart else Alignment.BottomEnd),
        enter = fadeIn(tween(140)) + scaleIn(spring(dampingRatio = 0.75f, stiffness = 480f), initialScale = 0.8f, transformOrigin = TransformOrigin(if (left) 0f else 1f, 0.9f)),
        exit = fadeOut(tween(110)) + scaleOut(tween(130), targetScale = 0.92f, transformOrigin = TransformOrigin(if (left) 0f else 1f, 0.9f)),
    ) {
        Column(
            Modifier
                .fillMaxSize()
                // It covers what's behind it, so a tap beside the bubbles closes the menu here.
                .clickable(interactionSource = null, indication = null) { close() }
                .verticalScroll(rememberFromBottom(state, options.size), reverseScrolling = true)
                // The shadows' room is inside what scrolls, so they are never cut off.
                .padding(start = if (left) side else 40.dp, end = if (left) 40.dp else side, top = insets.top + reach(), bottom = insets.bottom + 96.dp),
            horizontalAlignment = if (left) Alignment.Start else Alignment.End,
            verticalArrangement = Arrangement.spacedBy(9.dp, Alignment.Bottom),
        ) {
            options.forEachIndexed { i, o ->
                val at = if (options.size > 1) i / (options.size - 1f) else 0.5f
                // At the very end the sine comes out a hair under 0, and a padding below 0 crashes.
                val bend = (36f * kotlin.math.sin(at * Math.PI.toFloat())).coerceAtLeast(0f).dp
                Row(
                    Modifier
                        .padding(start = if (left) bend else 0.dp, end = if (left) 0.dp else bend)
                        .height(52.dp)
                        .surface(look.surface, 26.dp, if (o.on) p.accent else p.card, p.line)
                        .clickable(onClick = o.onClick)
                        .padding(start = 18.dp, end = 22.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val ink = if (o.on) p.onAccent else p.text
                    Icon(menuIcon(o, look.icons), null, tint = ink, modifier = Modifier.size(22.dp))
                    Spacer(Modifier.width(12.dp))
                    Text(o.label, color = ink, fontSize = 17.sp, maxLines = 1)
                    if (o.dot) UpdateDot(Modifier.padding(start = 8.dp))
                }
            }
        }
    }
}

/** The menu open, in a picture of a theme. */
@Composable
internal fun BoxScope.MenuPicture(look: ThemeSpec) {
    val p = LocalPalette.current
    val tiles = look.menu.tiles.map { sampleOption(it) }
    val hidden = MenuItem.entries.size > look.menu.tiles.size + look.menu.rows.size
    val rows = look.menu.rows.map { sampleOption(it) } + if (hidden) listOf(MenuOption("More", Icons.Outlined.MoreHoriz) { }) else emptyList()
    val low = look.mainStrip.edge != Edge.TOP || look.menu.style == MenuStyle.FULL || look.menu.style == MenuStyle.SHEET
    val side = if (low) Alignment.Bottom else Alignment.Top
    if (look.menu.style != MenuStyle.CARD) Box(Modifier.matchParentSize().background(if (look.menu.style == MenuStyle.SHEET) Color.Black.copy(alpha = 0.45f) else if (look.menu.style == MenuStyle.FULL) p.bg else p.bg.copy(alpha = 0.86f)))
    if (look.menu.style == MenuStyle.FULL) ThemeArt(look, Modifier.matchParentSize(), sun = false)
    // More than fits runs off the far end, not the near one.
    Box(Modifier.matchParentSize().wrapContentHeight(side, unbounded = true)) {
        when (look.menu.style) {
            MenuStyle.CARD -> Column(
                Modifier.align(Alignment.CenterEnd).padding(start = 20.dp, end = 20.dp, top = if (low) 20.dp else 84.dp, bottom = if (low) 84.dp else 20.dp).width(290.dp)
                    .surface(look.surface.copy(fill = com.verisonder.sonderweb.core.Fill.SOLID), look.surface.corner.dp, p.card, p.line).padding(horizontal = 12.dp, vertical = 12.dp),
            ) {
                Tiles(tiles, look)
                rows.forEach { MenuLine(it, look) }
            }
            MenuStyle.SHEET -> Column(
                Modifier.fillMaxWidth().padding(10.dp).surface(look.surface.copy(fill = com.verisonder.sonderweb.core.Fill.SOLID), (look.surface.corner + 8).dp, p.card, p.line).padding(16.dp),
            ) {
                Tiles(tiles, look)
                rows.forEach { MenuLine(it, look) }
            }
            MenuStyle.FULL -> Column(Modifier.fillMaxWidth().padding(20.dp)) {
                rows.forEach { MenuLine(it, look, card = true) }
                Tiles(tiles, look)
                Text("Menu", color = p.text, fontSize = 30.sp, fontWeight = FontWeight.Bold)
            }
            MenuStyle.BUBBLES -> Column(Modifier.align(Alignment.CenterEnd).padding(end = 24.dp, bottom = 90.dp, top = 20.dp), horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(9.dp)) {
                (tiles + rows).forEach { o ->
                    Row(Modifier.height(52.dp).surface(look.surface, 26.dp, p.card, p.line).padding(start = 18.dp, end = 22.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(menuIcon(o, look.icons), null, tint = p.text, modifier = Modifier.size(22.dp))
                        Spacer(Modifier.width(12.dp))
                        Text(o.label, color = p.text, fontSize = 17.sp, maxLines = 1)
                    }
                }
            }
        }
    }
}

/** What an option is called and looks like, where there's no page for it. */
internal fun sampleOption(id: MenuItem): MenuOption {
    val (label, icon) = when (id) {
        MenuItem.FIND -> "Find in page" to Icons.Outlined.FindInPage
        MenuItem.SHARE -> "Share" to Icons.Outlined.Share
        MenuItem.TRANSLATE -> "Translate page" to Icons.Outlined.Translate
        MenuItem.PRINT -> "Print" to Icons.Outlined.Print
        MenuItem.BOOKMARK -> "Add bookmark" to Icons.Outlined.BookmarkBorder
        MenuItem.BOOKMARKS -> "Bookmarks" to Icons.Outlined.Collections
        MenuItem.HISTORY -> "History" to Icons.Outlined.History
        MenuItem.DOWNLOADS -> "Downloads" to Icons.Outlined.Download
        MenuItem.DESKTOP -> "Desktop site" to Icons.Outlined.Computer
        MenuItem.SHRED -> "Shred site data" to ShredIcon
        MenuItem.EXTENSIONS -> "Extensions" to Icons.Outlined.Extension
        MenuItem.START_PAGE -> "Pin to start page" to Icons.Outlined.PushPin
        MenuItem.PASSWORD -> "Fill a password" to Icons.Outlined.VpnKey
        MenuItem.SEND -> "Send to device" to Icons.Outlined.Devices
        MenuItem.PIP -> "Picture-in-picture" to Icons.Outlined.PictureInPictureAlt
        MenuItem.NEW_TAB -> "New tab" to Icons.Outlined.Add
        MenuItem.NEW_PRIVATE -> "Private tab" to Icons.Outlined.VisibilityOff
        MenuItem.FORWARD -> "Forward" to Icons.AutoMirrored.Outlined.ArrowForward
        MenuItem.RELOAD -> "Reload" to Icons.Outlined.Refresh
        MenuItem.SETTINGS -> "Settings" to Icons.Outlined.Settings
    }
    return MenuOption(label, icon, id = id) { }
}

/** The square buttons; the ones that are on are lit. */
@Composable
private fun Tiles(tiles: List<MenuOption>, look: ThemeSpec) {
    if (tiles.isEmpty()) return
    val p = LocalPalette.current
    val named = look.menu.tileLabels
    val hard = look.surface.shade == Shade.HARD
    val columns = look.menu.columns
    // Two to a row: icon and name side by side, the icon in a circle.
    val wide = named && columns == 2 && !hard
    val gap = if (hard) 16.dp else 10.dp
    Column(Modifier.padding(bottom = 14.dp), verticalArrangement = Arrangement.spacedBy(gap)) {
        tiles.chunked(columns).forEach { line ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(gap)) {
                line.forEach { o ->
                    val ink = if (o.on) p.onAccent else p.text
                    if (wide) {
                        Row(
                            Modifier
                                .weight(1f)
                                .height(80.dp)
                                .surface(look.surface.copy(shade = Shade.NONE), if (look.surface.corner >= 28) 40.dp else look.surface.corner.dp, if (o.on) p.accent else p.field, p.line)
                                .clickable(onClick = o.onClick)
                                .padding(start = 15.dp, end = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                Modifier.size(50.dp).clip(RoundedCornerShape(25.dp)).background(if (o.on) p.onAccent.copy(alpha = 0.18f) else p.bg),
                                contentAlignment = Alignment.Center,
                            ) { Icon(menuIcon(o, look.icons), null, tint = ink, modifier = Modifier.size(24.dp)) }
                            Spacer(Modifier.width(10.dp))
                            Text(short(o), color = ink, fontSize = if (short(o).length > 8) 14.sp else 16.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        return@forEach
                    }
                    Column(
                        Modifier
                            .weight(1f)
                            .height(if (named) 100.dp else 56.dp)
                            .surface(
                                look.surface.copy(shade = if (hard) Shade.HARD else Shade.NONE),
                                (look.surface.corner - 5).coerceAtLeast(0).dp,
                                if (o.on) p.accent else p.field,
                                p.line,
                            )
                            .clickable(onClick = o.onClick),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Icon(menuIcon(o, look.icons), if (named) null else o.label, tint = ink, modifier = Modifier.size(if (named) 34.dp else 24.dp))
                        if (named) {
                            Spacer(Modifier.height(8.dp))
                            Text(short(o), color = ink, fontSize = 15.sp, maxLines = 1, softWrap = false)
                        }
                    }
                }
                // A short last row keeps the same size.
                repeat(columns - line.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

/** An option as a line: icon and name, and On or Off. [card]: on a surface of its own. */
@Composable
private fun MenuLine(o: MenuOption, look: ThemeSpec, card: Boolean = false) {
    val p = LocalPalette.current
    Row(
        (if (card) Modifier.padding(bottom = 12.dp).fillMaxWidth().surface(look.surface, look.surface.corner.dp, p.field, p.line) else Modifier.fillMaxWidth().clip(RoundedCornerShape(look.surface.corner.coerceAtMost(16).dp)))
            .clickable(onClick = o.onClick)
            .height(54.dp)
            .padding(horizontal = if (card) 16.dp else 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(menuIcon(o, look.icons), null, tint = p.text, modifier = Modifier.size(24.dp))
        Spacer(Modifier.width(18.dp))
        Text(o.label, color = p.text, fontSize = 16.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
        if (o.dot) UpdateDot(Modifier.padding(end = 8.dp))
        o.toggle?.let { Text(if (it) "On" else "Off", color = if (it) p.text else p.mute, fontSize = 14.sp, modifier = Modifier.padding(end = 4.dp)) }
    }
}

/** The name under a square button. */
private fun short(o: MenuOption): String = when (o.id) {
    MenuItem.FIND -> "Find"
    MenuItem.TRANSLATE -> "Translate"
    MenuItem.BOOKMARK -> "Bookmark"
    MenuItem.DESKTOP -> "Desktop"
    MenuItem.SHRED -> "Shred"
    MenuItem.START_PAGE -> "Pin"
    MenuItem.PASSWORD -> "Password"
    MenuItem.SEND -> "Send"
    MenuItem.PIP -> "Video"
    MenuItem.NEW_TAB -> "New"
    MenuItem.NEW_PRIVATE -> "Private"
    MenuItem.SHARE, MenuItem.PRINT, MenuItem.BOOKMARKS, MenuItem.DOWNLOADS, MenuItem.EXTENSIONS, MenuItem.HISTORY, MenuItem.FORWARD, MenuItem.RELOAD, MenuItem.SETTINGS, null -> o.label
}

@Composable
internal fun menuIcon(o: MenuOption, set: ThemeIcons): Painter {
    if (set != ThemeIcons.SONDER) {
        val id = drawnMenu(o, set)
        if (id != 0) return painterResource(id)
    }
    return rememberVectorPainter(o.icon)
}

/** The option's icon in a drawn set; 0 when it has none there (then the app's own is used). */
@DrawableRes
private fun drawnMenu(o: MenuOption, set: ThemeIcons): Int {
    fun of(@DrawableRes line: Int, @DrawableRes bold: Int, @DrawableRes pixel: Int) = when (set) {
        ThemeIcons.PIXEL -> pixel
        ThemeIcons.BOLD -> bold
        else -> line
    }
    return when (o.id) {
        MenuItem.FIND -> of(R.drawable.ti_line_search, R.drawable.ti_bold_search, R.drawable.ti_pixel_search)
        MenuItem.SHARE -> of(R.drawable.ti_line_share, R.drawable.ti_bold_share, R.drawable.ti_pixel_share)
        MenuItem.TRANSLATE -> of(R.drawable.ti_line_translate, R.drawable.ti_bold_translate, R.drawable.ti_pixel_translate)
        MenuItem.PRINT -> of(R.drawable.ti_line_print, R.drawable.ti_bold_print, R.drawable.ti_pixel_print)
        MenuItem.BOOKMARK -> of(R.drawable.ti_line_bookmark, R.drawable.ti_bold_bookmark, R.drawable.ti_pixel_bookmark)
        MenuItem.BOOKMARKS -> of(R.drawable.ti_line_bookmarks, R.drawable.ti_bold_bookmarks, R.drawable.ti_pixel_bookmarks)
        MenuItem.HISTORY -> of(R.drawable.ti_line_history, R.drawable.ti_bold_history, R.drawable.ti_pixel_history)
        MenuItem.DOWNLOADS -> of(R.drawable.ti_line_downloads, R.drawable.ti_bold_downloads, R.drawable.ti_pixel_downloads)
        MenuItem.DESKTOP -> of(R.drawable.ti_line_desktop, R.drawable.ti_bold_desktop, R.drawable.ti_pixel_desktop)
        MenuItem.SHRED -> of(R.drawable.ti_line_shred, R.drawable.ti_bold_shred, R.drawable.ti_pixel_shred)
        MenuItem.EXTENSIONS -> of(R.drawable.ti_line_extensions, R.drawable.ti_bold_extensions, R.drawable.ti_pixel_extensions)
        MenuItem.START_PAGE -> of(R.drawable.ti_line_start_page, R.drawable.ti_bold_start_page, R.drawable.ti_pixel_start_page)
        MenuItem.PASSWORD -> of(R.drawable.ti_line_password, R.drawable.ti_bold_password, R.drawable.ti_pixel_password)
        MenuItem.SEND -> of(R.drawable.ti_line_send, R.drawable.ti_bold_send, R.drawable.ti_pixel_send)
        MenuItem.PIP -> of(R.drawable.ti_line_pip, R.drawable.ti_bold_pip, R.drawable.ti_pixel_pip)
        MenuItem.NEW_TAB -> of(R.drawable.ti_line_new_tab, R.drawable.ti_bold_new_tab, R.drawable.ti_pixel_new_tab)
        MenuItem.NEW_PRIVATE -> of(R.drawable.ti_line_private, R.drawable.ti_bold_private, R.drawable.ti_pixel_private)
        MenuItem.FORWARD -> of(R.drawable.ti_line_forward, R.drawable.ti_bold_forward, R.drawable.ti_pixel_forward)
        MenuItem.RELOAD -> if (o.label == "Stop") {
            of(R.drawable.ti_line_stop, R.drawable.ti_bold_stop, R.drawable.ti_pixel_stop)
        } else {
            of(R.drawable.ti_line_reload, R.drawable.ti_bold_reload, R.drawable.ti_pixel_reload)
        }
        MenuItem.SETTINGS -> of(R.drawable.ti_line_settings, R.drawable.ti_bold_settings, R.drawable.ti_pixel_settings)
        null -> when (o.icon) {
            Icons.Outlined.MoreHoriz -> of(R.drawable.ti_line_more, R.drawable.ti_bold_more, R.drawable.ti_pixel_more)
            Icons.Outlined.AccountCircle -> of(R.drawable.ti_line_profile, R.drawable.ti_bold_profile, R.drawable.ti_pixel_profile)
            else -> 0
        }
    }
}
