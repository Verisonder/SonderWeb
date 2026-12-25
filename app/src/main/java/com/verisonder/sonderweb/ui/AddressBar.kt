package com.verisonder.sonderweb.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.material.icons.outlined.Add
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.AwaitPointerEventScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.window.Popup
import androidx.compose.ui.composed
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInWindow
import kotlin.math.roundToInt
import androidx.compose.animation.core.tween
import androidx.compose.ui.window.PopupProperties
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import org.mozilla.geckoview.GeckoSession
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.VpnKey
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.verisonder.sonderweb.browser.Bar
import com.verisonder.sonderweb.browser.Browser
import com.verisonder.sonderweb.browser.Delegates
import com.verisonder.sonderweb.browser.Tab
import com.verisonder.sonderweb.browser.Ublock
import com.verisonder.sonderweb.browser.Vpn
import com.verisonder.sonderweb.core.ThemeSpec
import com.verisonder.sonderweb.core.UrlText

fun startEditing(ui: UiState, tab: Tab?) {
    val text = UrlText.editable(tab?.url)
    ui.query = TextFieldValue(text, TextRange(0, text.length))
    ui.editing = true
}

fun submit(ui: UiState, text: String) {
    if (text.isBlank()) return
    ui.editing = false
    Bar.collapse()
    Browser.go(text)
}

@Composable
fun AddressBar(ui: UiState, tab: Tab?, top: Boolean, look: ThemeSpec? = null) {
    // Typing: the bar becomes the search sheet. The sheet rises out of the bar (its own opening
    // motion) and sinks back into it when it closes, while the bar fades back in underneath.
    val sheet = remember { MutableTransitionState(false) }
    sheet.targetState = ui.editing
    val sheetShown = sheet.currentState || sheet.targetState
    LaunchedEffect(sheetShown) { ui.sheetShown = sheetShown }
    Box(contentAlignment = look?.let { it.stripSpot(it.mainStrip) } ?: if (top) Alignment.TopCenter else Alignment.BottomCenter) {
        AnimatedVisibility(
            visible = !ui.editing,
            enter = fadeIn(tween(200, delayMillis = 70)),
            exit = ExitTransition.None,
        ) { if (look != null) ThemeStrip(ui, tab, look, look.mainStrip) else BarBody(ui, tab, top) }
        AnimatedVisibility(
            visibleState = sheet,
            enter = EnterTransition.None,
            exit = fadeOut(tween(150)) +
                scaleOut(tween(190, easing = FastOutSlowInEasing), 0.94f, TransformOrigin(0.5f, if (top) 0f else 1f)) +
                slideOutVertically(tween(190, easing = FastOutSlowInEasing)) { if (top) -it / 10 else it / 10 },
        ) { androidx.compose.runtime.CompositionLocalProvider(LocalLook provides look) { SearchSheet(ui, tab, top) } }
    }
}

@Composable
private fun BarBody(ui: UiState, tab: Tab?, top: Boolean) {
    val p = LocalPalette.current
    val floating = remember(ui.themeVersion) { Browser.prefs.barFloating }
    val insets = if (top) {
        Modifier.windowInsetsPadding(WindowInsets.displayCutout.only(WindowInsetsSides.Top))
    } else {
        Modifier.navigationBarsPadding()
    }
    val shape = RoundedCornerShape(28.dp)
    // Docked: the bar's colour reaches the screen edge and its contents keep clear of the camera
    // hole (top) or the gesture bar (bottom). Floating: a rounded pill with the page around it.
    Column(
        if (floating) {
            Modifier
                .fillMaxWidth()
                .then(insets)
                .padding(horizontal = 12.dp, vertical = 8.dp)
                .shadow(14.dp, shape)
                .clip(shape)
                .background(p.card)
        } else {
            Modifier
                .fillMaxWidth()
                .background(p.bar)
                .then(insets)
        },
    ) {
        val showLoad = tab != null && tab.loading && !tab.isBlank && !ui.editing
        // Floating: keep the line off the rounded ends so it never shows as a stray corner.
        val lineInset = if (floating) Modifier.padding(horizontal = 24.dp) else Modifier
        if (!top) {
            if (showLoad) Box(lineInset) { LoadLine(tab!!, p.accent) } else Spacer(Modifier.height(2.dp))
        }
        // Find in page slides in over the bar's usual buttons, and back out.
        AnimatedContent(
            targetState = ui.finding && tab != null,
            transitionSpec = {
                (fadeIn(tween(200, delayMillis = 40)) + slideInVertically(spring(dampingRatio = 0.85f, stiffness = 500f)) { it / 3 })
                    .togetherWith(fadeOut(tween(110)))
                    .using(SizeTransform(clip = false))
            },
            label = "find",
        ) { finding ->
        Row(
            Modifier
                .fillMaxWidth()
                .height(56.dp)
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (finding && tab != null) {
                FindBar(ui, tab)            } else {
                if (tab == null || tab.isBlank) {
                    // The start page has its own search box: here only tabs and the menu.
                    Spacer(Modifier.weight(1f))
                } else {
                    if (com.verisonder.sonderweb.data.Profiles.enabled) {
                        // Your profile's picture: tap to switch profiles; hold, slide onto the
                        // Home that pops out and let go for the start page.
                        ProfileHomeButton(ui, tab, top)
                    } else {
                        IconButtonSmall(Icons.Outlined.Home, "Home", size = 44, tint = p.mute) { Browser.goHome(tab) }
                    }
                    val pop = remember { NewTabPop() }
                    // 12 dp on both sides of the field: the profile ring reaches 2 dp from it (Home's
                    // icon 12 dp), and the narrower tabs button's square sits 8 dp past its 4 dp margin.
                    val gap = if (com.verisonder.sonderweb.data.Profiles.enabled) 10.dp else 0.dp
                    Box(Modifier.weight(1f).padding(start = gap, end = 4.dp)) {
                        Omnibox(ui, tab, Modifier.fillMaxWidth(), pop, top)
                        NewTabBubble(pop, top)
                    }
                }
                // The tabs square and the ⋮ sit closer together, with even room around them.
                TabCountButton(
                    Browser.countFor(tab?.isPrivate ?: false),
                    top = top,
                    width = if (tab == null || tab.isBlank) 44.dp else 36.dp,
                ) {
                    tab?.let { Delegates.capture(it) }
                    ui.panel = Panel.Tabs
                }
                Box {
                    IconButtonSmall(Icons.Outlined.MoreVert, "Menu", size = if (tab == null || tab.isBlank) 44 else 40, tint = p.mute) { ui.menu = true }
                    if (com.verisonder.sonderweb.data.AppUpdate.available != null) UpdateDot(Modifier.align(Alignment.TopEnd).padding(top = 10.dp, end = 10.dp))
                    if (tab != null) BrowserMenu(ui, tab, top)
                }
            }
        }
        }
        if (top) {
            if (showLoad) Box(lineInset) { LoadLine(tab!!, p.accent) } else Spacer(Modifier.height(2.dp))
        }
    }
}

/** The start page has its own search box: only the tabs button and the menu, bottom right. */
@Composable
fun StartControls(ui: UiState, tab: Tab, modifier: Modifier) {
    val p = LocalPalette.current
    val shape = RoundedCornerShape(26.dp)
    Row(
        modifier
            .shadow(6.dp, shape)
            .clip(shape)
            .background(p.field)
            .padding(horizontal = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        TabCountButton(
            Browser.countFor(tab.isPrivate),
            top = false,
        ) { ui.panel = Panel.Tabs }
        Box {
            IconButtonSmall(Icons.Outlined.MoreVert, "Menu", size = 44, tint = p.mute) { ui.menu = true }
                    if (com.verisonder.sonderweb.data.AppUpdate.available != null) UpdateDot(Modifier.align(Alignment.TopEnd).padding(top = 10.dp, end = 10.dp))
            BrowserMenu(ui, tab, top = false)
        }
    }
}

/** The start page's (+) at the bottom centre, in the same style as the tabs and menu pill:
 *  tap it to search or type an address. */
@Composable
fun StartSearchButton(ui: UiState, tab: Tab, modifier: Modifier) {
    val p = LocalPalette.current
    val shape = RoundedCornerShape(26.dp)
    Box(
        modifier
            .shadow(6.dp, shape)
            .clip(shape)
            .background(p.field)
            .clickable { startEditing(ui, tab) }
            .size(width = 68.dp, height = 44.dp),
        contentAlignment = Alignment.Center,
    ) {
        Icon(androidx.compose.material.icons.Icons.Outlined.Add, "Search", tint = p.text, modifier = Modifier.size(26.dp))
    }
}

/** Find in page: type, see "3/12", step up and down. */
@Composable
internal fun RowScope.FindBar(ui: UiState, tab: Tab) {
    val p = LocalPalette.current
    val finder = tab.session.finder
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }
    fun seek(backwards: Boolean, fresh: Boolean) {
        val q = if (fresh) ui.findQuery.ifEmpty { null } else null
        if (fresh && q == null) {
            finder.clear()
            ui.findResult = ""
            return
        }
        finder.find(q, if (backwards) GeckoSession.FINDER_FIND_BACKWARDS else 0).accept({ r ->
            Browser.main.post {
                ui.findResult = when {
                    r == null || !r.found -> if (ui.findQuery.isEmpty()) "" else "0/0"
                    else -> "${r.current}/${r.total}"
                }
            }
        }, { _ -> })
    }
    LaunchedEffect(ui.findQuery) { seek(backwards = false, fresh = true) }

    Row(
        Modifier
            .weight(1f)
            .height(40.dp)
            .padding(start = 8.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(p.field)
            .padding(start = 16.dp, end = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
            if (ui.findQuery.isEmpty()) Text("Find in page", color = p.faint, fontSize = 15.sp)
            IncognitoKeyboard(Browser.current?.isPrivate == true) {
                BasicTextField(
                    value = ui.findQuery,
                    onValueChange = { ui.findQuery = it },
                    singleLine = true,
                    textStyle = TextStyle(fontFamily = Inter, color = p.text, fontSize = 15.sp),
                    cursorBrush = SolidColor(p.accent),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { seek(backwards = false, fresh = false) }),
                    modifier = Modifier.fillMaxWidth().focusRequester(focus),
                )
            }
        }
        if (ui.findResult.isNotEmpty()) Text(ui.findResult, color = p.faint, fontSize = 13.sp)
    }
    IconButtonSmall(Icons.Outlined.KeyboardArrowUp, "Previous", size = 40, tint = p.mute) { seek(backwards = true, fresh = false) }
    IconButtonSmall(Icons.Outlined.KeyboardArrowDown, "Next", size = 40, tint = p.mute) { seek(backwards = false, fresh = false) }
    IconButtonSmall(Icons.Outlined.Close, "Close", size = 40, tint = p.mute) {
        finder.clear()
        ui.finding = false
    }
}

/** The rounded address field when not typing: site lock, the site's name, uBlock Origin's count. */
@Composable
internal fun Omnibox(
    ui: UiState,
    tab: Tab?,
    modifier: Modifier,
    pop: NewTabPop? = null,
    top: Boolean = false,
    height: androidx.compose.ui.unit.Dp = 40.dp,
    shape: androidx.compose.ui.graphics.Shape = RoundedCornerShape(20.dp),
    color: androidx.compose.ui.graphics.Color = LocalPalette.current.field,
    // Only as wide as the address, and the uBlock count (a theme's narrow field leaves it out).
    wrap: Boolean = false,
    shield: Boolean = true,
    font: androidx.compose.ui.text.font.FontFamily? = null,
) {
    val p = LocalPalette.current
    Row(
        modifier
            .height(height)
            .clip(shape)
            .background(color)
            .then(if (pop != null) Modifier.holdForNewTab(pop, top, tab?.isPrivate ?: false, onNewTab = { startEditing(ui, it) }) { startEditing(ui, tab) } else Modifier.clickable { startEditing(ui, tab) })
            .padding(start = 14.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val icon = when {
            tab == null || tab.isBlank -> if (tab?.isPrivate == true) Icons.Outlined.VisibilityOff else Icons.Outlined.Search
            tab.isPrivate -> Icons.Outlined.VisibilityOff
            tab.secure -> Icons.Outlined.Lock
            else -> Icons.Outlined.Info
        }
        if (tab != null && !tab.isBlank) {
            // Tap the lock (or the i): the site panel. Its own tap, so the address doesn't open for
            // typing. It keeps the icon's place; only the touch area around it is bigger.
            Box(Modifier.size(16.dp), contentAlignment = Alignment.Center) {
                Box(
                    Modifier
                        .requiredSize(36.dp)
                        .clip(CircleShape)
                        .clickable { ui.siteInfo = true },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(icon, "Site information", tint = p.faint, modifier = Modifier.size(16.dp))
                }
            }
        } else {
            Icon(icon, null, tint = p.faint, modifier = Modifier.size(16.dp))
        }
        // SonderWeb Sync's VPN, while it's on (if you keep the mark).
        if (Vpn.on && Vpn.showInBar) {
            Spacer(Modifier.width(8.dp))
            Icon(Icons.Outlined.VpnKey, "VPN on", tint = p.accent, modifier = Modifier.size(16.dp))
        }
        Spacer(Modifier.width(10.dp))
        val host = UrlText.host(tab?.url)
        Text(
            host.ifEmpty { "Search" },
            color = if (host.isEmpty()) p.faint else p.text,
            fontSize = 15.sp,
            fontFamily = font,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = !wrap),
        )
        if (shield && tab != null && !tab.isBlank && Ublock.extension != null) ShieldButton(tab) else if (wrap) Spacer(Modifier.width(12.dp))
    }
}

/** With a theme on, its font for the small numbers too (they have a text style of their own). */
private fun themeFont() = com.verisonder.sonderweb.data.AppTheme.of(com.verisonder.sonderweb.core.ThemePart.FONT)?.let { fontOf(it) }

/** uBlock Origin's button: a small shield and the number it blocked on this page. */
@Composable
private fun ShieldButton(tab: Tab) {
    val p = LocalPalette.current
    Row(
        Modifier
            .height(32.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable { Ublock.showPopup(tab) }
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Outlined.Shield, "uBlock Origin", tint = p.mute, modifier = Modifier.size(16.dp))
        if (tab.blockedBadge.isNotEmpty()) {
            Spacer(Modifier.width(4.dp))
            Text(
                tab.blockedBadge,
                color = p.mute,
                fontSize = 12.sp,
                fontFamily = themeFont(),
                fontWeight = FontWeight.Medium,
                style = TextStyle(lineHeight = 12.sp, lineHeightStyle = Centered),
            )
        }
    }
}

/**
 * Chromium's tab button: a rounded square with the number of tabs.
 * Tap: the tab switcher. Hold: a list of your open tabs pops out; slide onto one and let go to
 * switch to it, all in one movement.
 */
@Composable
fun TabCountButton(count: Int, top: Boolean, width: androidx.compose.ui.unit.Dp = 44.dp, corner: androidx.compose.ui.unit.Dp = 5.dp, look: com.verisonder.sonderweb.core.ThemeSpec? = null, onClick: () -> Unit) {
    val p = LocalPalette.current
    val haptics = LocalHapticFeedback.current
    val tap by rememberUpdatedState(onClick)
    val picker = rememberTabPicker(null, top)
    picker.dock = LocalDock.current

    Box(
        Modifier
            .size(width = width, height = 44.dp)
            .clip(CircleShape)
            .onSizeChanged { picker.anchorH = it.height.toFloat() }
            .onGloballyPositioned { picker.at = it.positionInWindow() }
            .pointerInput(picker) {
                val slop = viewConfiguration.touchSlop
                awaitEachGesture {
                    val down = awaitFirstDown()
                    var moved = false
                    // Tap or hold?
                    var released = false
                    withTimeoutOrNull(viewConfiguration.longPressTimeoutMillis) {
                        while (true) {
                            val c = awaitPointerEvent().changes.first()
                            if ((c.position - down.position).getDistance() > slop) moved = true
                            if (!c.pressed) {
                                released = true
                                break
                            }
                        }
                    }
                    if (released) {
                        if (!moved) tap()
                        return@awaitEachGesture
                    }
                    if (moved) return@awaitEachGesture
                    pickTab(picker, haptics)
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier
                .size(20.dp)
                .border(1.8.dp, p.mute, RoundedCornerShape(corner)),
            contentAlignment = Alignment.Center,
        ) {
            // The number rolls: up when a tab opens, down when one closes.
            AnimatedContent(
                targetState = count,
                transitionSpec = {
                    val up = targetState > initialState
                    (slideInVertically(spring(dampingRatio = 0.8f, stiffness = 700f)) { if (up) it else -it } + fadeIn(tween(140)))
                        .togetherWith(slideOutVertically(tween(160)) { if (up) -it else it } + fadeOut(tween(100)))
                },
                label = "tabCount",
            ) { n ->
                Text(
                    if (n > 99) ":D" else n.toString(),
                    color = p.mute,
                    fontSize = if (n > 9) 9.sp else 11.sp,
                    fontFamily = themeFont(),
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    style = TextStyle(lineHeight = 11.sp, lineHeightStyle = Centered),
                )
            }
        }
        TabPickerPopup(picker, look)
    }
}

/** Holding the address: a "+" pops out; slide onto it and let go for a new tab. */
class NewTabPop {
    var holding by mutableStateOf(false)
    var armed by mutableStateOf(false)
}

/** The held part of the gesture: slide up (down when the bar is on top) onto the "+"; elsewhere cancels. */
internal suspend fun AwaitPointerEventScope.slideToNewTab(
    pop: NewTabPop,
    top: Boolean,
    reach: Float,
    startY: Float,
    haptics: HapticFeedback,
    startX: Float = 0f,
    onStay: (() -> Unit)? = null,
    onNewTab: () -> Unit,
) {
    pop.holding = true
    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
    // Let go where you held (not on the "+", and not slid away to cancel): onStay, if given.
    var stayed = true
    while (true) {
        val c = awaitPointerEvent().changes.first()
        val dy = c.position.y - startY
        if (kotlin.math.abs(dy) > reach * 0.4f || kotlin.math.abs(c.position.x - startX) > reach * 0.6f) stayed = false
        val over = if (top) dy > reach * 0.6f else dy < -reach * 0.6f
        if (over != pop.armed) {
            pop.armed = over
            if (over) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
        c.consume()
        if (!c.pressed) break
    }
    if (pop.armed) {
        onNewTab()
    } else if (stayed && onStay != null) {
        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        onStay()
    }
    pop.armed = false
    pop.holding = false
}

/** The "+" that pops out above the address (below it when the bar is on top); the profile
 *  picture's Home uses the same bubble. */
@Composable
fun NewTabBubble(pop: NewTabPop, top: Boolean, icon: ImageVector = Icons.Outlined.Add, label: String = "New tab") {
    val p = LocalPalette.current
    val density = LocalDensity.current
    val shown by animateFloatAsState(if (pop.holding) 1f else 0f, spring(dampingRatio = 0.6f, stiffness = 500f), label = "pop")
    val lit by animateFloatAsState(if (pop.armed) 1f else 0f, spring(dampingRatio = 0.7f, stiffness = 700f), label = "lit")
    if (shown < 0.01f) return
    val offset = with(density) { (if (top) 60.dp else (-60).dp).roundToPx() }
    Popup(
        alignment = Alignment.Center,
        offset = IntOffset(0, offset),
        properties = PopupProperties(focusable = false, clippingEnabled = false),
    ) {
        Box(
            Modifier
                .graphicsLayer {
                    val k = (0.4f + 0.6f * shown) * (1f + 0.15f * lit)
                    scaleX = k
                    scaleY = k
                    alpha = shown.coerceIn(0f, 1f)
                }
                .size(48.dp)
                .shadow(10.dp, CircleShape)
                .clip(CircleShape)
                .background(lerp(p.field, p.accent, lit)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, label, tint = lerp(p.text, p.onAccent, lit), modifier = Modifier.size(24.dp))
        }
    }
}

@Composable
fun IconButtonSmall(icon: ImageVector, label: String, size: Int = 36, tint: androidx.compose.ui.graphics.Color? = null, onClick: () -> Unit) {
    val p = LocalPalette.current
    Box(
        Modifier
            .size(size.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, label, tint = tint ?: p.text, modifier = Modifier.size(20.dp))
    }
}

/** Where a theme's dock is in the window: what opens from its buttons goes beside it. */
class DockPlace(val left: Boolean) {
    var at = androidx.compose.ui.geometry.Offset.Zero
    var size = androidx.compose.ui.unit.IntSize.Zero
}

internal val LocalDock = androidx.compose.runtime.staticCompositionLocalOf<DockPlace?> { null }

/**
 * Hold the address and a list of your open tabs pops out; slide onto one and let go to switch
 * to it, all in one movement (like holding the tabs button for a new tab).
 */
class TabPicker(val top: Boolean, val rowPx: Float, val gapPx: Float, val padPx: Float) {
    var open by mutableStateOf(false)
    var tabs by mutableStateOf<List<Tab>>(emptyList())
    var hover by mutableStateOf(-1)
    var anchorH by mutableStateOf(0f)
    val listH get() = tabs.size * rowPx + 2 * padPx

    /** The dock the button is on, if it's on one, and where the button is in the window. */
    var dock: DockPlace? = null
    var at = androidx.compose.ui.geometry.Offset.Zero

    /** The list's top, from the button's: over it, or beside a dock and ending where the dock ends. */
    val listTop: Float
        get() {
            val d = dock ?: return if (top) anchorH + gapPx else -(gapPx + listH)
            return (d.at.y + d.size.height - listH).coerceAtLeast(gapPx * 3) - at.y
        }

    /** Which row is under the finger ([x], [y] from the button's corner), or -1. */
    fun rowAt(x: Float, y: Float): Int {
        // Still on the dock: nothing picked yet, so letting go there changes nothing.
        dock?.let { d -> if (if (d.left) at.x + x < d.at.x + d.size.width else at.x + x > d.at.x) return -1 }
        val i = kotlin.math.floor((y - listTop - padPx) / rowPx).toInt()
        return if (i in tabs.indices) i else -1
    }
}

private const val PICKER_MAX = 7

@Composable
fun rememberTabPicker(tab: Tab?, top: Boolean): TabPicker {
    val d = LocalDensity.current
    return remember(top, d) { with(d) { TabPicker(top, 52.dp.toPx(), 10.dp.toPx(), 6.dp.toPx()) } }
}

/** The address: tap to type; hold, slide onto the "+" that pops out and let go for a new tab. */
private fun Modifier.holdForNewTab(
    pop: NewTabPop,
    top: Boolean,
    isPrivate: Boolean,
    onNewTab: (Tab) -> Unit,
    onTap: () -> Unit,
): Modifier = composed {
    val haptics = LocalHapticFeedback.current
    val tap by rememberUpdatedState(onTap)
    val opened by rememberUpdatedState(onNewTab)
    val reach = with(LocalDensity.current) { 44.dp.toPx() }
    this
        .pointerInput(pop, top, isPrivate) {
            val slop = viewConfiguration.touchSlop
            awaitEachGesture {
                val down = awaitFirstDown()
                var moved = false
                var released = false
                var consumedUp = false
                withTimeoutOrNull(viewConfiguration.longPressTimeoutMillis) {
                    while (true) {
                        val c = awaitPointerEvent().changes.first()
                        if ((c.position - down.position).getDistance() > slop) moved = true
                        if (!c.pressed) {
                            released = true
                            consumedUp = c.isConsumed
                            break
                        }
                    }
                }
                if (released) {
                    // A tap (not one the uBlock shield inside already took) opens the address for typing.
                    if (!moved && !consumedUp) tap()
                    return@awaitEachGesture
                }
                if (moved) return@awaitEachGesture
                // Settings › Tabs › Hold the address to copy: let go without sliding and the link is copied.
                val copy: (() -> Unit)? = if (Browser.prefs.holdToCopy) {
                    { copyAddress() }
                } else {
                    null
                }
                slideToNewTab(pop, top, reach, down.position.y, haptics, down.position.x, copy) {
                    // Straight into typing: the home button already gives a plain start page.
                    opened(Browser.newTab(null, isPrivate = isPrivate))
                }
            }
        }
}

/** The current page's address on the clipboard. */
private fun copyAddress() {
    val url = Browser.current?.url?.takeIf { it.isNotBlank() } ?: return
    val cm = Browser.app.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
    cm.setPrimaryClip(android.content.ClipData.newPlainText("Link", url))
    Browser.host?.toast("Link copied")
}

/** The held part of the gesture: the list pops out, slide onto a tab and let go to switch to it. */
private suspend fun AwaitPointerEventScope.pickTab(picker: TabPicker, haptics: HapticFeedback) {
    val cur = Browser.current
    // Your latest tabs, like the tab list shows them: only tabs with a site in them (no empty new
    // tabs), not inactive ones (unused for weeks, older copies), and not the one you're on.
    val inactive = Browser.inactiveTabs().toSet()
    val recent = Browser.tabs
        .filter { it.isPrivate == (cur?.isPrivate ?: false) && !it.isBlank && it !== cur && it !in inactive }
        .sortedByDescending { it.lastUsed }
        .take(PICKER_MAX)
    // The most recent one nearest your finger: at the bottom when the list opens upwards.
    picker.tabs = if (picker.top) recent else recent.reversed()
    picker.hover = -1
    picker.open = true
    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
    while (true) {
        val c = awaitPointerEvent().changes.first()
        val i = picker.rowAt(c.position.x, c.position.y)
        if (i != picker.hover) {
            picker.hover = i
            if (i >= 0) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
        c.consume()
        if (!c.pressed) break
    }
    picker.tabs.getOrNull(picker.hover)?.let { if (it !== Browser.current) Browser.select(it) }
    picker.open = false
    picker.hover = -1
}

@Composable
fun TabPickerPopup(picker: TabPicker, look: com.verisonder.sonderweb.core.ThemeSpec? = null) {
    // In a theme: its own colours, not those of the strip the button is on.
    val p = if (look != null) LocalWhole.current ?: LocalPalette.current else LocalPalette.current
    val show by animateFloatAsState(if (picker.open) 1f else 0f, spring(dampingRatio = 0.75f, stiffness = 520f), label = "picker")
    if (show < 0.01f || picker.tabs.isEmpty()) return
    val y = picker.listTop
    val dock = picker.dock
    val edge = with(LocalDensity.current) { 12.dp.roundToPx() }
    // Room around the list inside its popup window, so the shadow is never cut off.
    val room = with(LocalDensity.current) { 24.dp.roundToPx() }
    // The list sits over the tabs button, under your thumb, and never closer to the screen's
    // sides than [edge]: a button at the right has it at the right edge, one at the left at the left.
    var origin by remember { mutableStateOf(0.85f) }
    val place = remember(y, edge, room, dock) {
        object : androidx.compose.ui.window.PopupPositionProvider {
            override fun calculatePosition(
                anchorBounds: androidx.compose.ui.unit.IntRect,
                windowSize: androidx.compose.ui.unit.IntSize,
                layoutDirection: androidx.compose.ui.unit.LayoutDirection,
                popupContentSize: androidx.compose.ui.unit.IntSize,
            ): IntOffset {
                if (dock != null) {
                    // Beside the dock, so neither it nor your thumb is over the list.
                    val from = (dock.at.x - picker.at.x).roundToInt() + anchorBounds.left
                    val gap = picker.gapPx.roundToInt()
                    val x = if (dock.left) from + dock.size.width + gap - room else from - gap - popupContentSize.width + room
                    origin = if (dock.left) 0f else 1f
                    return IntOffset(x, anchorBounds.top + y.roundToInt() - room)
                }
                val most = (windowSize.width - popupContentSize.width - edge + room).coerceAtLeast(edge - room)
                val x = (anchorBounds.center.x - popupContentSize.width / 2).coerceIn(edge - room, most)
                origin = if (x == most) 0.85f else if (x == edge - room) 0.15f else 0.5f
                return IntOffset(x, anchorBounds.top + y.roundToInt() - room)
            }
        }
    }
    Popup(
        popupPositionProvider = place,
        properties = PopupProperties(focusable = false, clippingEnabled = false),
    ) {
        val shape = RoundedCornerShape(22.dp)
        val round = look?.surface?.corner?.coerceAtMost(22) ?: 22
        // Beside a dock there can be less room than the list is wide.
        val wide = if (dock == null) {
            300.dp
        } else {
            with(LocalDensity.current) {
                val screen = androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp.dp.toPx()
                val free = if (dock.left) screen - dock.at.x - dock.size.width else dock.at.x
                (free - picker.gapPx - edge).toDp().coerceIn(180.dp, 300.dp)
            }
        }
        Column(
            Modifier
                .padding(with(LocalDensity.current) { room.toDp() })
                .graphicsLayer {
                    compositingStrategy = androidx.compose.ui.graphics.CompositingStrategy.ModulateAlpha
                    transformOrigin = androidx.compose.ui.graphics.TransformOrigin(origin, if (picker.top) 0f else 1f)
                    val k = 0.85f + 0.15f * show
                    scaleX = k
                    scaleY = k
                    alpha = show.coerceIn(0f, 1f)
                }
                .width(wide)
                .then(
                    if (look != null) {
                        Modifier.surface(look.surface.copy(fill = com.verisonder.sonderweb.core.Fill.SOLID), round.dp, p.card, p.line)
                    } else {
                        Modifier.shadow(14.dp, shape).clip(shape).background(p.card)
                    },
                )
                .padding(vertical = 6.dp),
        ) {
            picker.tabs.forEachIndexed { i, t ->
                val lit = i == picker.hover
                val bg by androidx.compose.animation.animateColorAsState(if (lit) p.accent.copy(alpha = 0.22f) else androidx.compose.ui.graphics.Color.Transparent, tween(90), label = "row")
                Row(
                    Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .padding(horizontal = 6.dp)
                        .clip(RoundedCornerShape((round - 6).coerceAtLeast(0).dp))
                        .background(bg)
                        .padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val host = UrlText.host(t.url)
                    PickerIcon(t, host)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            if (t.isBlank) "New tab" else t.displayTitle,
                            color = if (lit) p.accent else p.text,
                            fontSize = 15.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (!t.isBlank) Text(host, color = p.faint, fontSize = 12.sp, maxLines = 1)
                    }
                    if (t === Browser.current) {
                        Box(Modifier.size(8.dp).clip(CircleShape).background(p.accent))
                    }
                }
            }
        }
    }
}

/** A tab's icon in the picker: the site's own icon, or a plain one for new and private tabs. */
@Composable
private fun PickerIcon(t: Tab, host: String) {
    val p = LocalPalette.current
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val showSite = !t.isBlank && !t.isPrivate && host.isNotEmpty()
    if (showSite) LaunchedEffect(host) { com.verisonder.sonderweb.data.SiteIcons.load(ctx, host) }
    val bmp = if (showSite) com.verisonder.sonderweb.data.SiteIcons.icons[host] else null
    Box(Modifier.size(28.dp), contentAlignment = Alignment.Center) {
        if (bmp != null) {
            androidx.compose.foundation.Image(
                remember(bmp) { bmp.asImageBitmap() },
                null,
                filterQuality = androidx.compose.ui.graphics.FilterQuality.High,
                modifier = Modifier.size(26.dp).iconCorners(bmp, 7.dp),
            )
        } else {
            Box(
                Modifier.fillMaxSize().clip(CircleShape).background(p.field),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    if (t.isBlank) Icons.Outlined.Add else Icons.Outlined.Public,
                    null,
                    tint = p.mute,
                    modifier = Modifier.size(16.dp),
                )
            }
        }
    }
}

/**
 * Rounds a site icon's corners only when the picture is square: a wide logo (Gmail's M) fills
 * the width of its spot, so rounded corners would cut off its ends.
 */
fun Modifier.iconCorners(bmp: android.graphics.Bitmap, radius: androidx.compose.ui.unit.Dp): Modifier {
    val ratio = bmp.width.toFloat() / bmp.height.coerceAtLeast(1)
    return if (ratio in 0.9f..1.1f) clip(RoundedCornerShape(radius)) else this
}
