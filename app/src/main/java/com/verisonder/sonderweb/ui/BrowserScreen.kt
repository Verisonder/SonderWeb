package com.verisonder.sonderweb.ui

import android.app.Activity
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import com.verisonder.sonderweb.browser.Bar
import com.verisonder.sonderweb.core.Edge
import com.verisonder.sonderweb.core.ThemePart
import com.verisonder.sonderweb.core.ThemeSpec
import kotlin.math.roundToInt
import kotlinx.coroutines.launch
import androidx.compose.material.icons.outlined.Refresh
import kotlinx.coroutines.flow.first
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.animation.core.VectorConverter
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.unit.IntOffset
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.statusBarsIgnoringVisibility
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import com.verisonder.sonderweb.browser.Browser
import com.verisonder.sonderweb.browser.ContextMenu
import com.verisonder.sonderweb.browser.Delegates
import com.verisonder.sonderweb.browser.Prompts
import com.verisonder.sonderweb.browser.Ublock

enum class Panel { None, Tabs, History, Bookmarks, Downloads, Settings, Extensions }

/** Screen state that isn't the browser's own. */
class UiState {
    var panel by mutableStateOf(Panel.None)

    /** The search sheet is on screen (opening, open or closing): the bar's size isn't the bar's then. */
    var sheetShown by mutableStateOf(false)
    var menu by mutableStateOf(false)

    /** The site panel (tap the lock in the address): connection, permissions, site data. */
    var siteInfo by mutableStateOf(false)

    /** "Shred site data" asked for this site, waiting for you to confirm. */
    var shred by mutableStateOf<String?>(null)

    /** "Send to device" (Firefox Sync): the page (title, address) waiting for a device to be picked. */
    var sendTab by mutableStateOf<Pair<String, String>?>(null)

    /** The page's picture going through the shredder, and its site. */
    var shredding by mutableStateOf<Pair<android.graphics.Bitmap, String>?>(null)
    var editing by mutableStateOf(false)
    var query by mutableStateOf(androidx.compose.ui.text.input.TextFieldValue(""))
    var finding by mutableStateOf(false)
    var findQuery by mutableStateOf("")
    var findResult by mutableStateOf("")
    var themeVersion by mutableStateOf(0)

    /** The tab switcher is showing the Private list. */
    var tabsPrivate by mutableStateOf(false)

    /** The profile list is open (from the profile picture). */
    var profiles by mutableStateOf(false)

    /** Where a theme's buttons are on the screen, for what opens from them. */
    val spots = HashMap<com.verisonder.sonderweb.core.BarItem, androidx.compose.ui.geometry.Rect>()

    /** The theme being made (Settings › Appearance › Make your own): kept until it's saved or dropped. */
    var draft by mutableStateOf<ThemeDraft?>(null)

    /** Whose page Settings › Community themes shows, when it shows someone's. */
    var maker by mutableStateOf("")

    /** Messages come this high while a page has buttons at the bottom. */
    var messageRoom by mutableStateOf<androidx.compose.ui.unit.Dp?>(null)

    /** Settings opens at this page (its name), once. */
    var settingsPage by mutableStateOf<String?>(null)
}

/** The theme's start page has no search field, so the + is the way to search there. */
internal fun startNeedsButton(): Boolean {
    val t = com.verisonder.sonderweb.data.AppTheme.of(ThemePart.START) ?: return false
    return com.verisonder.sonderweb.core.StartBlock.SEARCH !in t.start.blocks
}

/** This view, taken out of wherever it still is: when a screen is built anew, the new place can come
 *  before the old one has let go, and a view in two places stops the app. */
internal fun <T : android.view.View> T.loose(): T = also { (it.parent as? android.view.ViewGroup)?.removeView(it) }

@Composable
fun BrowserScreen(activity: MainActivity) {
    val ui = remember { UiState() }
    // Leaving the app closes the ⋮ menu, so it isn't still open (and in the recents picture) on return.
    val owner = activity
    androidx.compose.runtime.DisposableEffect(owner) {
        val watch = androidx.lifecycle.LifecycleEventObserver { _, e ->
            if (e == androidx.lifecycle.Lifecycle.Event.ON_PAUSE) ui.menu = false
        }
        owner.lifecycle.addObserver(watch)
        onDispose { owner.lifecycle.removeObserver(watch) }
    }
    // A download notification was tapped: its page.
    LaunchedEffect(com.verisonder.sonderweb.browser.Downloads.showPage) {
        if (com.verisonder.sonderweb.browser.Downloads.showPage) {
            com.verisonder.sonderweb.browser.Downloads.showPage = false
            ui.panel = Panel.Downloads
        }
    }
    // The search widget was tapped: the search opens over the tab you were in.
    LaunchedEffect(activity.openSearch) {
        if (activity.openSearch) {
            activity.openSearch = false
            ui.panel = Panel.None
            ui.menu = false
            startEditing(ui, Browser.current)
        }
    }
    LaunchedEffect(activity.openHome) {
        if (activity.openHome) {
            activity.openHome = false
            ui.panel = Panel.None
            ui.menu = false
            ui.editing = false
        }
    }
    val tab = Browser.current
    // Reading themeVersion makes a theme change in Settings recompose this screen.
    val theme = ui.themeVersion.let { Browser.prefs.theme }
    // A theme draws the bar and its buttons itself. Private tabs keep their own look.
    val own = tab?.isPrivate == true
    val look = if (own) null else com.verisonder.sonderweb.data.AppTheme.of(ThemePart.BAR)
    val colors = if (own) null else com.verisonder.sonderweb.data.AppTheme.of(ThemePart.COLORS)
    val usual = paletteFor(theme, ui.themeVersion.let { Browser.prefs.pureBlack })
    val base = colors?.let { paletteOf(it) } ?: usual
    val palette = if (tab?.isPrivate == true) PrivatePalette else base

    // Navigation bar icons follow the bar colour (status bar icons: further down, by what's under them).
    val view = LocalView.current
    SideEffect {
        val window = (view.context as Activity).window
        WindowCompat.getInsetsController(window, view).isAppearanceLightNavigationBars = !palette.dark
    }

    // Private tabs never end up in screenshots, screen recordings or the recent-apps preview.
    val secure = !Browser.privateScreenshots &&
        (tab?.isPrivate == true || (ui.panel == Panel.Tabs && ui.tabsPrivate && Browser.privateTabsOpen()))
    LaunchedEffect(secure) { activity.setSecure(secure) }

    // Show the current tab in the engine view.
    LaunchedEffect(tab, tab?.ready) {
        val t = tab ?: return@LaunchedEffect
        val gv = activity.geckoView
        if (t.ready && gv.session !== t.session) {
            gv.session?.let { old -> Browser.tabs.firstOrNull { it.session === old }?.let { Delegates.capture(it) } }
            gv.releaseSession()
            gv.setSession(t.session)
        }
    }

    // ---- The bar: always there, sliding away, or shrunk into a small button ----
    val usualTop = remember(ui.themeVersion) { Browser.prefs.barOnTop }
    val usualHide = remember(ui.themeVersion) { Browser.prefs.barHide }
    val barTop = if (look != null) look.mainStrip.edge == Edge.TOP else usualTop
    // A theme's bar slides away or stays (it doesn't shrink into the small button).
    val hideMode = when {
        look == null -> usualHide
        usualHide == Bar.ALWAYS || !look.mainStrip.hideOnScroll -> Bar.ALWAYS
        else -> Bar.SLIDE
    }
    LaunchedEffect(hideMode) { Bar.setMode(hideMode) }
    // On the start page the bar starts as the small button (button mode).
    LaunchedEffect(tab, tab?.isBlank) { if (tab?.isBlank == true) Bar.collapse() }
    var barPx by remember { mutableIntStateOf(0) }
    // The bar's latest height. It only counts once typing is over: the search sheet makes the bar
    // much taller for a moment, and its last size change can land just before the sheet reports
    // being gone (then the page kept a stale height and a top bar covered the page's top).
    var barMeasured by remember { mutableIntStateOf(0) }
    LaunchedEffect(barMeasured, ui.editing, ui.sheetShown) {
        if (!ui.editing && !ui.sheetShown && barMeasured > 0) barPx = barMeasured
    }
    // A theme's second strip, along the opposite edge (0 without one).
    val hasOther = look != null && look.strips.any { it.edge == if (barTop) Edge.BOTTOM else Edge.TOP }
    var otherMeasured by remember { mutableIntStateOf(0) }
    val otherPx = if (hasOther) otherMeasured else 0
    // The start page shows no bar: only the tabs button and the menu (the bar comes back to type).
    // A theme's strips are there too.
    val startPage = look == null && tab?.isBlank == true && !ui.editing && !ui.finding
    // Settings › Start page › Phone's time and battery: hidden while the start page is on screen.
    LaunchedEffect(tab?.isBlank == true && ui.panel == Panel.None, ui.themeVersion) {
        activity.onStartPage = tab?.isBlank == true && ui.panel == Panel.None
        activity.applySystemBars()
    }
    // A theme whose dock and address fold into a round button in the corner (Sidecar): that works
    // everywhere, on the start page too, until you tap the button.
    val folds = look?.folds == true
    LaunchedEffect(folds) {
        Bar.folds = folds
        if (!folds && Bar.down && hideMode != Bar.SLIDE) Bar.expand()
    }
    val pinned = ui.editing || ui.menu || ui.finding || tab == null || activity.fullView ||
        (!(folds && Bar.down) && (hideMode == Bar.ALWAYS || (hideMode == Bar.SLIDE && tab.isBlank)))
    val collapsed = Bar.hidden && !pinned
    // Bar swiped down: the phone's gesture bar hides with it (not over the start page or a panel).
    val hideNavigation = Bar.down && collapsed && tab?.isBlank != true && ui.panel == Panel.None
    SideEffect { activity.hideNavigation = hideNavigation }
    // The animated values are read only while laying out and drawing (never while composing),
    // so each frame of the bar's movement just moves pixels instead of rebuilding the screen.
    val barOffsetState = animateFloatAsState(
        targetValue = if (collapsed) barPx.toFloat() else 0f,
        // Button mode: same pace as the morph so the page and the bar move as one, no bounce on the page.
        animationSpec = if (hideMode == Bar.BUTTON) spring(dampingRatio = 1f, stiffness = 380f) else spring(dampingRatio = 0.9f, stiffness = 500f),
        label = "bar",
    )
    // Folding: 0 = the dock and the address, 1 = the round button. Scrolling still slides them away.
    val foldState = animateFloatAsState(
        targetValue = if (folds && collapsed && Bar.down) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.8f, stiffness = 380f),
        label = "fold",
    )
    val slideState = animateFloatAsState(
        targetValue = if (collapsed && !(folds && Bar.down)) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.9f, stiffness = 500f),
        label = "slide",
    )
    val folded by remember { androidx.compose.runtime.derivedStateOf { foldState.value > 0.98f } }
    val folding by remember { androidx.compose.runtime.derivedStateOf { foldState.value > 0.02f } }
    // 0 = full bar, 1 = small button (button mode only).
    val morphState = animateFloatAsState(
        targetValue = if (collapsed && hideMode == Bar.BUTTON) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.78f, stiffness = 380f),
        label = "morph",
    )

    // Top: the page keeps clear of the camera hole; that thin strip takes the colour of the page's
    // top edge. Bottom: the page runs on under the gesture bar, one continuous surface, while the
    // engine is told that strip is covered, so buttons pinned to the bottom of a page sit above it.
    // Dynamic status bar: it sits over the page's top strip, which is as tall as the status bar
    // and glides away with it once you scroll, the same way the camera strip does.
    val dynamicStatus = remember(ui.themeVersion) { Browser.prefs.showStatusBar && Browser.prefs.statusBarDynamic }
    val showStatus = remember(ui.themeVersion) { Browser.prefs.showStatusBar } && !dynamicStatus
    val density = LocalDensity.current
    val statusTop = statusBarHeight()
    val safeTop = when {
        activity.fullView || showStatus -> 0
        dynamicStatus -> maxOf(WindowInsets.displayCutout.getTop(density), statusTop)
        else -> WindowInsets.displayCutout.getTop(density)
    }
    // Settings › Appearance › Show on scroll up: the status bar (and its strip) also come back
    // after a small scroll up anywhere on the page.
    val onScrollUp = dynamicStatus && remember(ui.themeVersion) { Browser.prefs.statusOnScrollUp }
    val pageAtTop = tab?.atTop != false || (dynamicStatus && tab?.isBlank == true) || (onScrollUp && Bar.scrolledUp)
    LaunchedEffect(dynamicStatus, onScrollUp, tab) {
        if (!dynamicStatus) return@LaunchedEffect
        androidx.compose.runtime.snapshotFlow { tab == null || tab.isBlank || tab.atTop || (onScrollUp && Bar.scrolledUp) }
            .collect { Browser.host?.applySystemBars() }
    }
    val safeBottom = if (activity.fullView) 0 else WindowInsets.navigationBars.getBottom(density)
    // The bar already covers the strip on its side: only the rest of it lies over the page.
    val overPage = (barPx - if (barTop) safeTop else safeBottom).coerceAtLeast(0)
    val overOffset = { barOffsetState.value.coerceIn(0f, overPage.toFloat()) }
    // The same for a theme's strip along the other edge, which slides away together with the bar.
    val otherOver = (otherPx - if (barTop) safeBottom else safeTop).coerceAtLeast(0)
    val topOver = if (barTop) overPage else otherOver
    val covered = overPage + otherOver
    // How far the strips are away: 0 all there, 1 gone.
    val away = { if (overPage > 0) overOffset() / overPage else 0f }
    // The strip by the camera hole shows only at the top of a page: once you scroll, the page
    // glides up and fills the screen to the very top.
    val stripState = animateFloatAsState(
        targetValue = when {
            // With the bar swiped away the status bar is gone too: the page goes to the very top.
            // Folded into the round button it stays that way from page to page, so at a page's own
            // top it still keeps clear of the camera hole.
            dynamicStatus && hideNavigation ->
                if (folds && tab?.atTop != false) WindowInsets.displayCutout.getTop(density).toFloat() else 0f
            pageAtTop -> safeTop.toFloat()
            else -> 0f
        },
        animationSpec = spring(dampingRatio = 1f, stiffness = 500f),
        label = "strip",
    )
    // How far below the screen's top the page starts (not counting a top bar). A top bar that is
    // showing still needs the strip under it, so it only goes as the bar slides away.
    val pageTop = {
        if (topOver > 0) {
            maxOf(stripState.value, safeTop * (1f - away()))
        } else {
            stripState.value
        }
    }
    val pageY = { (pageTop() + topOver * (1f - away())).roundToInt() }
    LaunchedEffect(overPage, otherOver, barTop, safeBottom, safeTop, activity.fullView) {
        // The page is as tall as the screen; whatever it is pushed down by runs off the bottom,
        // so the engine counts that as covered too (fixed bottom elements stay in sight).
        activity.geckoView.setDynamicToolbarMaxHeight(if (activity.fullView) 0 else covered + safeBottom + safeTop)
        com.verisonder.sonderweb.browser.Delegates.coveredBottom = if (activity.fullView) 0 else covered + safeBottom + safeTop
        // Follows the bar and the strip frame by frame without recomposing anything.
        androidx.compose.runtime.snapshotFlow {
            if (activity.fullView) 0 else -(covered * away() + safeTop - pageTop()).roundToInt()
        }.collect { activity.geckoView.setVerticalClipping(it) }
    }
    // While typing the bar is always fully shown, so suggestions sit right under (or over) it.
    val edgeTop by animateColorAsState(tab?.edgeTop?.let { Color(it) } ?: palette.bg, tween(220), label = "edgeTop")

    // Status bar icons: over a page (status bar not taking its own space), they follow the colour
    // of the page's top edge, so they stay readable on dark pages in a light theme and the other
    // way round. Everywhere else (start page, panels, typing) they follow the app's colours.
    val statusOverPage = !showStatus && !activity.fullView && tab != null && !tab.isBlank &&
        ui.panel == Panel.None && !ui.editing
    val pageTopColor = tab?.edgeTop
    val darkStatusIcons = if (statusOverPage && pageTopColor != null) {
        Color(pageTopColor).luminance() > 0.5f
    } else {
        !palette.dark
    }
    SideEffect {
        val window = (view.context as Activity).window
        WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = darkStatusIcons
    }

    // Something open over the page (menu, panel, typing…): back closes that first.
    val overlay = (Browser.privateLocked && tab?.isPrivate == true) || activity.fullView ||
        Ublock.popup != null || ContextMenu.request != null || ui.menu || ui.panel != Panel.None ||
        ui.editing || ui.finding
    val onSite = tab != null && !tab.isBlank
    // On the start page the phone itself handles back, with its own "back to home" peek
    // (the app goes to the background, as before). Older Android versions keep the old way.
    // Into the small picture-in-picture window: nothing but the video, so menus and panels close.
    LaunchedEffect(activity.inPip) {
        if (activity.inPip) {
            ui.menu = false
            ui.editing = false
            ui.panel = Panel.None
        }
    }
    BackHandler(enabled = overlay || onSite || android.os.Build.VERSION.SDK_INT < 33) {
        when {
            Browser.privateLocked && tab?.isPrivate == true -> leavePrivate(ui)
            activity.inFullscreen -> tab?.session?.exitFullScreen()
            Ublock.popup != null -> Ublock.closePopup()
            ContextMenu.request != null -> ContextMenu.dismiss()
            ui.menu -> ui.menu = false
            ui.panel != Panel.None -> ui.panel = Panel.None
            ui.editing -> ui.editing = false
            ui.finding -> {
                tab?.session?.finder?.clear()
                ui.finding = false
            }
            // On the start page, back leaves the app.
            tab == null || tab.isBlank -> activity.moveTaskToBack(true)
            tab.canGoBack -> tab.session.goBack()
            // Opened for another app's link: back from its first page goes back to that app.
            tab.fromApp -> {
                Browser.leaveToApp(tab)
                activity.moveTaskToBack(true)
            }
            // Nothing left to go back to in this tab: the site that opened it, if any, else the
            // start page (back again leaves the app).
            else -> Browser.backPastStart(tab)
        }
    }
    // On a site: back with a peek at the page behind (registered last, so it comes first).
    val backSwipe = remember { BackSwipe() }
    // (Not on the first page of a link from another app: back leaves for that app, no peek.)
    PageBackGesture(backSwipe, tab, enabled = !overlay && onSite && !(tab != null && tab.fromApp && !tab.canGoBack))

    // Top padding: the status bar when it's shown, else only the camera cut-out.
    val screenInsets = WindowInsets.statusBars.union(WindowInsets.displayCutout).only(WindowInsetsSides.Top)

    SonderTheme(palette) {
        Box(
            Modifier
                .fillMaxSize()
                .background(palette.bar),
        ) {
            Box(
                Modifier
                    .fillMaxSize()
                    // Pages run edge to edge: under the camera hole and the gesture bar. Only the
                    // status bar, when you choose to show it, takes space at the top.
                    .then(if (activity.fullView || !showStatus) Modifier else Modifier.statusBarsPadding())
                    .imePadding()
                    .clipToBounds(),
            ) {
                // The page fills everything; the bar floats over its edge and slides away while
                // you scroll down. The engine is told how much of the page the bar covers.
                // Top bar: the page sits just under the visible part of the bar (its bottom
                // runs off-screen by the same amount, which the engine accounts for).
                // Behind the page: its own background colour, so the space around the floating bar
                // (where the engine leaves room for it) looks like part of the page.
                val pageBg by animateColorAsState(
                    tab?.edgeBottom?.takeIf { tab.isBlank.not() }?.let { Color(it) } ?: palette.bg,
                    tween(220),
                    label = "pageBg",
                )
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(pageBg),
                ) {
                    Box(Modifier.fillMaxWidth().height(with(density) { safeTop.toDp() }).background(edgeTop).align(Alignment.TopCenter))
                    AndroidView(
                        factory = { activity.geckoView.loose() },
                        modifier = Modifier
                            .fillMaxSize()
                            .then(
                                if (activity.fullView) {
                                    Modifier
                                } else {
                                    Modifier.offset {
                                        IntOffset(0, pageY())
                                    }
                                },
                            ),
                    )
                    if (tab != null && !tab.isBlank && !activity.fullView) {
                        PullIndicator(tab) { pageY() }
                    }
                    // Opening the start page covers the engine view at once, so the previous page
                    // never shows through while the start page fades in.
                    if (tab != null && tab.isBlank) Box(Modifier.fillMaxSize().background(palette.bg))
                    // Until the page has drawn: its own colours and a small loading mark (no white flash).
                    LoadingCover(
                        tab = tab,
                        visible = tab != null && tab.covered && !tab.isBlank && !activity.fullView,
                        safeTop = safeTop,
                    )
                    AnimatedVisibility(
                        visible = tab != null && tab.isBlank,
                        enter = fadeIn(tween(180)),
                        exit = fadeOut(tween(140)),
                    ) {
                        Box(Modifier.fillMaxSize()) { StartPage(ui) }
                    }
                    BackSwipeLayer(backSwipe, ui) { pageY() }
                    AnimatedVisibility(
                        visible = ui.editing && tab != null,
                        enter = fadeIn(tween(160)),
                        exit = fadeOut(tween(120)),
                    ) {
                        // Typing: the page stays in view, dimmed, behind the search sheet; tapping it cancels.
                        // The start page goes almost black, so its own search field doesn't show through.
                        Box(
                            Modifier
                                .fillMaxSize()
                                .background(Color.Black.copy(alpha = if (tab?.isBlank == true) 0.85f else 0.55f))
                                .clickable(interactionSource = null, indication = null) { ui.editing = false },
                        )
                    }
                }
                // The (+) in the middle: search or type an address (can be turned off in Settings).
                AnimatedVisibility(
                    visible = startPage && !activity.fullView && remember(ui.themeVersion) { Browser.prefs.showSearchButton || startNeedsButton() },
                    enter = fadeIn(tween(180)) + scaleIn(spring(dampingRatio = 0.75f, stiffness = 500f), initialScale = 0.85f),
                    exit = fadeOut(tween(120)) + scaleOut(tween(140), targetScale = 0.9f),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .navigationBarsPadding()
                        .padding(2.dp),
                ) {
                    tab?.let { Scaled(remember(ui.themeVersion) { Browser.prefs.barSize / 100f }) { StartSearchButton(ui, it, Modifier.padding(12.dp)) } }
                }
                AnimatedVisibility(
                    visible = startPage && !activity.fullView,
                    enter = fadeIn(tween(180)) + scaleIn(spring(dampingRatio = 0.75f, stiffness = 500f), initialScale = 0.85f),
                    exit = fadeOut(tween(120)) + scaleOut(tween(140), targetScale = 0.9f),
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .navigationBarsPadding()
                        .padding(2.dp),
                ) {
                    // The margin sits inside the animated layer so the shadow is never cut off.
                    tab?.let { Scaled(remember(ui.themeVersion) { Browser.prefs.barSize / 100f }) { StartControls(ui, it, Modifier.padding(12.dp)) } }
                }
                // Bottom left: the profile picture (tap to switch profiles), when profiles are on.
                AnimatedVisibility(
                    visible = startPage && !activity.fullView && com.verisonder.sonderweb.data.Profiles.enabled,
                    enter = fadeIn(tween(180)) + scaleIn(spring(dampingRatio = 0.75f, stiffness = 500f), initialScale = 0.85f),
                    exit = fadeOut(tween(120)) + scaleOut(tween(140), targetScale = 0.9f),
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .navigationBarsPadding()
                        .padding(2.dp),
                ) {
                    Scaled(remember(ui.themeVersion) { Browser.prefs.barSize / 100f }) { StartProfileButton(ui, Modifier.padding(12.dp)) }
                }
                // A theme's other strips: along the opposite edge, or a dock on a side.
                if (look != null) {
                    AnimatedVisibility(
                        visible = !activity.fullView && !ui.editing && !ui.finding && !ui.sheetShown && !folded,
                        enter = fadeIn(tween(180)),
                        exit = fadeOut(tween(120)),
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        Box(Modifier.fillMaxSize()) {
                            Scaled(remember(ui.themeVersion) { Browser.prefs.barSize / 100f }) {
                                ThemeStrips(
                                    ui,
                                    tab,
                                    look,
                                    // A dock stands on whatever is at the bottom.
                                    bottomPx = if (barTop) maxOf(otherPx, safeBottom) else maxOf(barPx, safeBottom),
                                    away = if (folds) ({ slideState.value }) else away,
                                    fold = { foldState.value },
                                ) { otherMeasured = it }
                            }
                        }
                    }
                }
                AnimatedVisibility(
                    visible = !startPage && !activity.fullView,
                    enter = fadeIn(tween(180)),
                    exit = fadeOut(tween(120)),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    Box(Modifier.fillMaxSize()) { BarArea(
                            ui, tab, barTop, hideMode, look,
                            { morphState.value },
                            if (folds) ({ slideState.value * barPx }) else ({ barOffsetState.value }),
                            { foldState.value },
                            folded,
                        ) { barMeasured = it }
                        if (look != null && folds && folding) {
                            Scaled(remember(ui.themeVersion) { Browser.prefs.barSize / 100f }) {
                                FoldedButton(look, tab, { foldState.value }) { Bar.expand() }
                            }
                        }
                    }
                }
            }

            // Settings scrolls on under the gesture bar (nothing looks cut off at the bottom);
            // remembered so it doesn't jump while the panel closes.
            val lastPanel = remember { arrayOf(Panel.None) }
            if (ui.panel != Panel.None) lastPanel[0] = ui.panel
            val panelUnderGestureBar = lastPanel[0] == Panel.Settings
            // The theme editor has SonderWeb's own colours, whatever theme is on.
            val panelBack = if (lastPanel[0] == Panel.Settings && ui.draft != null) usual.bg else palette.bg
            AnimatedVisibility(
                visible = ui.panel != Panel.None,
                enter = fadeIn(tween(200)) + slideInVertically(spring(dampingRatio = 0.9f, stiffness = 600f)) { it / 14 },
                exit = fadeOut(tween(160)) + slideOutVertically(tween(180, easing = FastOutSlowInEasing)) { it / 14 },
            ) {
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(panelBack)
                        .windowInsetsPadding(screenInsets)
                        .then(if (panelUnderGestureBar) Modifier else Modifier.navigationBarsPadding()),
                ) {
                    when (ui.panel) {
                        Panel.Tabs -> TabsScreen(ui)
                        Panel.History -> HistoryScreen(ui)
                        Panel.Bookmarks -> BookmarksScreen(ui)
                        Panel.Downloads -> DownloadsScreen(ui)
                        Panel.Settings -> SettingsOrEditor(ui)
                        Panel.Extensions -> ExtensionsScreen(ui)
                        Panel.None -> Unit
                    }
                }
            }

            // Over the panels too, so messages from Settings and Undo in the tab list are seen.
            SnackbarHost(
                activity.snackbar,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(
                        bottom = when {
                            ui.panel != Panel.None -> ui.messageRoom ?: 72.dp
                            // Just above a theme's bottom strip.
                            look != null -> with(density) { (covered - topOver).toDp() } + 12.dp
                            barTop -> 16.dp
                            else -> 72.dp
                        },
                    ),
            ) { data ->
                // Swipe it sideways or down to put it away.
                SwipeAway(id = data, onGone = { data.dismiss() }) {
                    Snackbar(
                        data,
                        containerColor = palette.field,
                        contentColor = palette.text,
                        actionColor = palette.accent,
                        shape = androidx.compose.foundation.shape.RoundedCornerShape(14.dp),
                    )
                }
            }

            ContextMenu.request?.let { ContextSheet(it) }
            if (activity.askImage) ImageSourceSheet(activity)
            activity.askLink?.let { url ->
                OutsideLinkDialog(url, onCancel = { activity.answerLink(false, false) }) { activity.answerLink(true, it) }
            }
            Ublock.popup?.let { UblockSheet(it) }
            Prompts.queue.firstOrNull { it.tab === tab }?.let { PromptDialog(it) }
            com.verisonder.sonderweb.browser.Extensions.pending?.let { InstallDialog(it) }
            com.verisonder.sonderweb.browser.AppLinks.ask?.let { OpenAppDialog(it) }
            // SonderWeb Sync's first launch: sign in to Firefox Sync now?
            FirstSyncAsk(ui)
            com.verisonder.sonderweb.browser.Translate.ask?.let { TranslateDialog(it) }
            ui.sendTab?.let { (title, url) -> SendTabDialog(title, url) { ui.sendTab = null } }
            ProfileSwitcher(ui, barTop, look)
            ui.shred?.let { site ->
                ConfirmDialog(
                    "Shred $site?",
                    "Its tabs close and its cookies and site data are deleted. History and bookmarks stay.",
                    "Shred",
                    { ui.shred = null },
                ) {
                    ui.shred = null
                    // The keyboard goes away first, so only the page gets shredded.
                    ui.editing = false
                    androidx.core.view.WindowCompat.getInsetsController(activity.window, activity.window.decorView)
                        .hide(androidx.core.view.WindowInsetsCompat.Type.ime())
                    // A picture of the page gets clawed apart first (if it's the one on screen).
                    val t = Browser.current
                    val done = {
                        Browser.shred(site)
                        activity.toast("$site shredded")
                    }
                    if (t != null && !t.isPrivate && Browser.siteOf(t.url) == site) {
                        // A moment for the keyboard to go and the page to settle.
                        activity.geckoView.postDelayed({
                            runCatching {
                                activity.geckoView.capturePixels().accept({ bmp ->
                                    Browser.main.post { if (bmp != null) ui.shredding = bmp to site else done() }
                                }, { _ -> Browser.main.post { done() } })
                            }.onFailure { done() }
                        }, 280)
                    } else {
                        done()
                    }
                }
            }
            if (ui.siteInfo) {
                val t = tab
                if (t != null && !t.isBlank) SiteSheet(ui, t) else ui.siteInfo = false
            }
            ui.shredding?.let { (bmp, site) ->
                ShredAnimation(bmp) {
                    ui.shredding = null
                    Browser.shred(site)
                    activity.toast("$site shredded")
                }
            }

            // Not over a link you opened from another app: then it waits for the next time.
            val fromHome = remember { activity.intent?.action.let { it == null || it == android.content.Intent.ACTION_MAIN } }
            NewsCard(
                ui,
                free = fromHome && ui.panel == Panel.None && tab?.isPrivate != true && !ui.editing && !ui.menu &&
                    activity.askLink == null && !activity.fullView,
            )

            // Back from another app: the private tab stays hidden until you unlock it.
            AnimatedVisibility(
                visible = Browser.privateLocked && tab?.isPrivate == true,
                enter = fadeIn(tween(160)),
                exit = fadeOut(tween(220)),
            ) {
                PrivateLock(onLeave = { leavePrivate(ui) })
            }

            // A video keeps playing in a small floating window: from a tab you left, or from
            // this tab while Settings, the tab list or another page covers it. Over everything.
            val miniTab = Browser.mini ?: tab?.takeIf {
                ui.panel != Panel.None && Browser.keepsPlaying(it) && Browser.miniStopped !== it
            }
            LaunchedEffect(ui.panel) { if (ui.panel == Panel.None) Browser.miniStopped = null }
            // Whether swiping home opens the small window depends on the floating window too.
            LaunchedEffect(Browser.mini) { activity.updatePip() }
            if (miniTab != null && !activity.inPip && !activity.fullView) {
                MiniPlayer(
                    miniTab,
                    activity.geckoView,
                    bottomGap = when {
                        ui.panel != Panel.None -> 84.dp
                        look != null -> with(density) { (covered - topOver).toDp() } + 16.dp
                        barTop -> 16.dp
                        else -> 84.dp
                    },
                ) {
                    // Open: back to the video's own tab, full size.
                    ui.panel = Panel.None
                    if (Browser.current !== miniTab) Browser.select(miniTab)
                }
            }
        }
    }
}

/** The address bar in its current form: full, sliding away, or shrunk into the small button. */
@Composable
private fun BoxScope.BarArea(
    ui: UiState,
    tab: com.verisonder.sonderweb.browser.Tab?,
    barTop: Boolean,
    hideMode: Int,
    look: ThemeSpec?,
    morph: () -> Float,
    barOffset: () -> Float,
    fold: () -> Float,
    folded: Boolean,
    onBarSize: (Int) -> Unit,
) {
    val barScale = remember(ui.themeVersion) { Browser.prefs.barSize / 100f }
    if (hideMode == Bar.BUTTON) {
        val saved = remember(ui.themeVersion) { Browser.prefs.buttonCorner }
        var corner by remember(saved, barTop) { mutableStateOf(if (saved in 0..3) saved else if (barTop) 1 else 3) }
        val free = remember(ui.themeVersion) { Browser.prefs.buttonFree }
        var spot by remember(ui.themeVersion) { mutableStateOf(androidx.compose.ui.geometry.Offset(Browser.prefs.buttonX, Browser.prefs.buttonY)) }
        val right = if (free) spot.x > 0.5f else corner == 1 || corner == 3
        // The bar shrinks towards the button's corner while the button grows out of it.
        // Only these two yes/no answers recompose; the in-between frames are drawn directly.
        val barShown by remember { androidx.compose.runtime.derivedStateOf { morph() < 1f } }
        val buttonShown by remember { androidx.compose.runtime.derivedStateOf { morph() > 0f } }
        if (barShown) {
            Box(
                Modifier
                    .align(if (barTop) Alignment.TopCenter else Alignment.BottomCenter)
                    .onSizeChanged { onBarSize(it.height) }
                    .graphicsLayer {
                        transformOrigin = TransformOrigin(if (right) 0.94f else 0.06f, if (barTop) 0f else 1f)
                        val m = morph()
                        // Fade each shape directly (no offscreen layer) so shadows aren't clipped mid-animation.
                        compositingStrategy = androidx.compose.ui.graphics.CompositingStrategy.ModulateAlpha
                        scaleX = 1f - 0.82f * m
                        scaleY = 1f - 0.3f * m
                        alpha = (1f - m * 1.6f).coerceIn(0f, 1f)
                    },
            ) {
                // Settings › Tabs › Swipe up for tabs works with this bar too (it has no swipe-away).
                val swipeTabs = !barTop && !ui.editing && !ui.finding && remember(ui.themeVersion, ui.panel) { Browser.prefs.swipeUpTabs }
                val lift = remember { androidx.compose.animation.core.Animatable(0f) }
                SwipeDownToHide(
                    enabled = false,
                    pull = lift,
                    onSwipeUp = if (swipeTabs) {
                        {
                            tab?.let { Delegates.capture(it) }
                            ui.panel = Panel.Tabs
                        }
                    } else {
                        null
                    },
                ) {
                    Box(Modifier.graphicsLayer { translationY = lift.value }) {
                        SwipeToCompact(!ui.editing && !ui.finding && hideMode != Bar.ALWAYS) { Scaled(barScale) { AddressBar(ui, tab, barTop) } }
                    }
                }
            }
        }
        if (buttonShown) {
            DraggableBarButton(
                tab,
                remember(ui.themeVersion) { Browser.prefs.buttonSize },
                if (free) FREE else corner,
                spot,
                morph,
                onCorner = { corner = it; Browser.prefs.buttonCorner = it },
                onSpot = {
                    spot = it
                    Browser.prefs.buttonX = it.x
                    Browser.prefs.buttonY = it.y
                },
            ) { Bar.expand() }
        }
    } else {
        // Bottom bar, slide mode: swipe it down and it stays down until you tap its handle.
        // Not on the start page, where the bar always stays (a theme's bar is there too).
        val onStart = tab?.isBlank == true
        val folds = look?.folds == true
        val canPutDown = !barTop && (folds || (hideMode == Bar.SLIDE && !onStart)) && !ui.editing && !ui.finding
        // Settings › Tabs › Swipe up for tabs: up opens the tab list (down still puts it away).
        val swipeTabs = !barTop && !ui.editing && !ui.finding && remember(ui.themeVersion, ui.panel) { Browser.prefs.swipeUpTabs }
        val pull = remember { androidx.compose.animation.core.Animatable(0f) }
        // A theme's address pill sits beside its dock, and only takes the touches on itself.
        val spot = if (look != null) look.stripSpot(look.mainStrip) else if (barTop) Alignment.TopCenter else Alignment.BottomCenter
        val foldLeft = look != null && folds && look.strips.any { it.edge == Edge.LEFT }
        // Folded, it's gone altogether, so it doesn't take the page's touches.
        if (!folded) Box(
            Modifier
                .align(spot)
                .onSizeChanged { onBarSize(it.height) }
                .graphicsLayer {
                    translationY = if (barTop) -barOffset() else barOffset() + pull.value
                    if (folds) foldInto(fold(), foldLeft, wide = true)
                },
        ) {
            SwipeDownToHide(
                canPutDown,
                pull,
                downOnly = folds,
                onSwipeUp = if (swipeTabs) {
                    {
                        tab?.let { Delegates.capture(it) }
                        ui.panel = Panel.Tabs
                    }
                } else {
                    null
                },
            ) {
                SwipeToCompact(
                    !ui.editing && !ui.finding && (folds || (hideMode != Bar.ALWAYS && !onStart)),
                    // Folding: only towards its own side of the screen.
                    only = if (!folds) 0 else if (foldLeft) -1 else 1,
                ) { Scaled(barScale) { AddressBar(ui, tab, barTop, look) } }
            }
        }
        DownHandle(barTop, tab, shown = Bar.down && !onStart && !folds)
    }
}

/**
 * Swipe the bar down (or up) to put it away at the bottom edge: it follows your finger and springs
 * back if you don't go far. Once down it stays there until you tap its handle.
 */
@Composable
private fun SwipeDownToHide(
    enabled: Boolean,
    pull: androidx.compose.animation.core.Animatable<Float, androidx.compose.animation.core.AnimationVector1D>,
    onSwipeUp: (() -> Unit)? = null,
    downOnly: Boolean = false,
    content: @Composable () -> Unit,
) {
    val swipeUp by androidx.compose.runtime.rememberUpdatedState(onSwipeUp)
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    val haptics = androidx.compose.ui.platform.LocalHapticFeedback.current
    val threshold = with(LocalDensity.current) { 40.dp.toPx() }
    val back = spring<Float>(dampingRatio = 0.8f, stiffness = 420f)
    Box(
        Modifier.pointerInput(enabled, onSwipeUp != null, downOnly) {
            if (!enabled && onSwipeUp == null) return@pointerInput
            detectVerticalDragGestures(
                onDragEnd = {
                    val up = swipeUp
                    if (up != null && pull.value < -threshold) {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        up()
                    } else if (enabled && (pull.value > threshold || (!downOnly && pull.value < -threshold))) {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        Bar.putDown()
                    }
                    // The bar's own slide takes over from where your finger left it.
                    scope.launch { pull.animateTo(0f, back) }
                },
                onDragCancel = { scope.launch { pull.animateTo(0f, back) } },
            ) { change, amount ->
                change.consume()
                // Down follows the finger; up a little more stiffly, then it drops away the same.
                val next = pull.value + if (pull.value + amount > 0f) amount else amount * 0.6f
                // Without putting it away, only up moves it (for the tab list).
                val most = if (enabled) Float.MAX_VALUE else 0f
                scope.launch { pull.snapTo(next.coerceIn(-threshold * 2.5f, most)) }
            }
        },
    ) { content() }
}

/** The slim handle at the bar's edge while the bar is put away. Tap it, or slide it any way
 *  (sideways, or out from the edge), to bring the bar back. */
@Composable
private fun BoxScope.DownHandle(barTop: Boolean, tab: com.verisonder.sonderweb.browser.Tab?, shown: Boolean) {
    val there by animateFloatAsState(if (shown) 1f else 0f, spring(dampingRatio = 0.8f, stiffness = 420f), label = "downHandle")
    if (there < 0.01f) return
    val haptics = androidx.compose.ui.platform.LocalHapticFeedback.current
    val slide = with(LocalDensity.current) { 20.dp.toPx() }
    Box(
        Modifier
            .align(if (barTop) Alignment.TopCenter else Alignment.BottomCenter)
            .then(
                if (barTop) {
                    Modifier.windowInsetsPadding(WindowInsets.statusBars.union(WindowInsets.displayCutout).only(WindowInsetsSides.Top))
                } else {
                    Modifier.navigationBarsPadding()
                },
            )
            .size(width = 140.dp, height = 30.dp)
            .graphicsLayer {
                alpha = there
                scaleX = 0.4f + 0.6f * there
            }
            .pointerInput(Unit) {
                var moved = androidx.compose.ui.geometry.Offset.Zero
                var done = false
                detectDragGestures(
                    onDragStart = {
                        moved = androidx.compose.ui.geometry.Offset.Zero
                        done = false
                    },
                ) { change, amount ->
                    change.consume()
                    moved += amount
                    if (!done && Bar.down && moved.getDistance() > slide) {
                        done = true
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        Bar.expand()
                    }
                }
            }
            .clickable(
                interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                indication = null,
                enabled = shown,
            ) {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                Bar.expand()
            },
        contentAlignment = Alignment.Center,
    ) {
        // Like the phone's own gesture line: dark on light pages, light on dark ones (it follows
        // the colour of the page's edge it sits on), with a thin opposite edge for busy pages.
        val p = LocalPalette.current
        val edge = (if (barTop) tab?.edgeTop else tab?.edgeBottom)?.let { Color(it) } ?: p.bg
        val onLight = edge.luminance() > 0.5f
        val ink by animateColorAsState(if (onLight) Color(0xE6202124) else Color(0xF2FFFFFF), tween(220), label = "handleInk")
        val rim by animateColorAsState(if (onLight) Color(0x66FFFFFF) else Color(0x59000000), tween(220), label = "handleRim")
        Box(
            Modifier
                .size(width = 48.dp, height = 6.dp)
                .shadow(3.dp, RoundedCornerShape(3.dp))
                .clip(RoundedCornerShape(3.dp))
                .background(ink)
                .border(0.5.dp, rim, RoundedCornerShape(3.dp)),
        )
    }
}

/**
 * The small bar button. Drag it anywhere: let go and it glides to the nearest corner
 * (top or bottom, left or right) and stays there.
 */
@Composable
private fun BoxScope.DraggableBarButton(
    tab: com.verisonder.sonderweb.browser.Tab?,
    buttonDp: Int,
    corner: Int,
    spot: androidx.compose.ui.geometry.Offset,
    morph: () -> Float,
    onCorner: (Int) -> Unit,
    onSpot: (androidx.compose.ui.geometry.Offset) -> Unit,
    onClick: () -> Unit,
) {
    val density = LocalDensity.current
    val haptics = androidx.compose.ui.platform.LocalHapticFeedback.current
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    var area by remember { mutableStateOf(androidx.compose.ui.unit.IntSize.Zero) }
    val topInset = WindowInsets.displayCutout.getTop(density)
    val bottomInset = WindowInsets.navigationBars.getBottom(density)
    val margin = with(density) { 14.dp.roundToPx() }
    val size = with(density) { buttonDp.dp.roundToPx() }
    // The free area the button can sit in (inside the margins, clear of the hole and gesture bar).
    val left = margin.toFloat()
    val top = (topInset + margin).toFloat()
    fun spanX() = (area.width - 2 * margin - size).coerceAtLeast(1).toFloat()
    fun spanY() = (area.height - topInset - bottomInset - 2 * margin - size).coerceAtLeast(1).toFloat()
    var free by remember { mutableStateOf(spot) }
    LaunchedEffect(spot) { free = spot }
    fun base(c: Int) = if (c == FREE) {
        androidx.compose.ui.geometry.Offset(left + free.x * spanX(), top + free.y * spanY())
    } else {
        androidx.compose.ui.geometry.Offset(
            if (c == 1 || c == 3) left + spanX() else left,
            if (c >= 2) top + spanY() else top,
        )
    }
    val drag = remember { androidx.compose.animation.core.Animatable(androidx.compose.ui.geometry.Offset.Zero, androidx.compose.ui.geometry.Offset.VectorConverter) }
    var held by remember { mutableStateOf(false) }
    // Long-press tucks the button away at the bottom edge until you tap its handle.
    var tucked by Bar.tuckedState
    val tuck by animateFloatAsState(if (tucked) 1f else 0f, spring(dampingRatio = 0.8f, stiffness = 420f), label = "tuck")
    val lift by animateFloatAsState(if (held) 1.1f else 1f, spring(dampingRatio = 0.6f, stiffness = 600f), label = "lift")
    // Read while laying out, together with the drag, so a change of corner never shows a jump.
    var at by remember { mutableStateOf(corner) }
    LaunchedEffect(corner) { at = corner }

    Box(Modifier.matchParentSize().onSizeChanged { area = it })
    if (area.width == 0) return
    BarButton(
        tab,
        buttonDp,
        Modifier
            .offset {
                val b = base(at)
                IntOffset((b.x + drag.value.x).roundToInt(), (b.y + drag.value.y).roundToInt())
            }
            .pointerInput(size, margin, topInset, bottomInset) {
                detectDragGestures(
                    onDragStart = {
                        held = true
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    },
                    onDragEnd = {
                        held = false
                        val c = at
                        val pos = base(c) + drag.value
                        if (c == FREE) {
                            // Custom position (set in Settings): dragging doesn't move it, it glides back.
                            scope.launch { drag.animateTo(androidx.compose.ui.geometry.Offset.Zero, spring(dampingRatio = 0.72f, stiffness = 420f)) }
                        } else {
                            val right = pos.x + size / 2f > area.width / 2f
                            val bottom = pos.y + size / 2f > area.height / 2f
                            val next = (if (bottom) 2 else 0) + (if (right) 1 else 0)
                            scope.launch {
                                // Keep it where your finger left it, then glide into the corner.
                                drag.snapTo(pos - base(next))
                                at = next
                                if (next != c) onCorner(next)
                                drag.animateTo(androidx.compose.ui.geometry.Offset.Zero, spring(dampingRatio = 0.72f, stiffness = 420f))
                            }
                        }
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    },
                    onDragCancel = {
                        held = false
                        scope.launch { drag.animateTo(androidx.compose.ui.geometry.Offset.Zero, spring(dampingRatio = 0.72f, stiffness = 420f)) }
                    },
                ) { change, amount ->
                    change.consume()
                    scope.launch { drag.snapTo(drag.value + amount) }
                }
            }
            .graphicsLayer {
                val m = morph()
                val t = tuck
                compositingStrategy = androidx.compose.ui.graphics.CompositingStrategy.ModulateAlpha
                val k = (0.6f + 0.4f * m) * lift * (1f - 0.4f * t)
                scaleX = k
                scaleY = k
                // Tucked away: it drops down past the bottom edge.
                translationY = t * (area.height - base(at).y + size * 0.4f)
                alpha = ((m - 0.3f) / 0.7f).coerceIn(0f, 1f) * (1f - t)
            },
        onLongClick = {
            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
            tucked = true
        },
        onClick = onClick,
    )

    // While tucked: a slim handle at the bottom edge, under where the button was. Tap it to bring the button back.
    if (tuck > 0.01f) {
        val handleW = with(density) { 44.dp.roundToPx() }
        val touchH = with(density) { 30.dp.roundToPx() }
        Box(
            Modifier
                .offset {
                    val b = base(at)
                    IntOffset(
                        (b.x + size / 2f - handleW / 2f).roundToInt(),
                        area.height - bottomInset - touchH,
                    )
                }
                .size(width = 44.dp, height = 30.dp)
                .graphicsLayer {
                    alpha = tuck
                    scaleX = 0.4f + 0.6f * tuck
                }
                .clickable(
                    interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                    indication = null,
                    enabled = tucked,
                ) {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    tucked = false
                },
            contentAlignment = Alignment.Center,
        ) {
            Box(
                Modifier
                    .size(width = 40.dp, height = 5.dp)
                    .shadow(3.dp, RoundedCornerShape(3.dp))
                    .clip(RoundedCornerShape(3.dp))
                    .background(LocalPalette.current.text.copy(alpha = 0.7f)),
            )
        }
    }
}

/** Swipe the bar left or right to put it away; it follows your finger and springs back if you don't go far. */
@Composable
private fun SwipeToCompact(enabled: Boolean, only: Int = 0, content: @Composable () -> Unit) {
    val dx = remember { androidx.compose.animation.core.Animatable(0f) }
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    val haptics = androidx.compose.ui.platform.LocalHapticFeedback.current
    val threshold = with(LocalDensity.current) { 64.dp.toPx() }
    val back = spring<Float>(dampingRatio = 0.75f, stiffness = 420f)
    Box(
        Modifier
            .graphicsLayer {
                compositingStrategy = androidx.compose.ui.graphics.CompositingStrategy.ModulateAlpha
                translationX = dx.value
                alpha = 1f - (kotlin.math.abs(dx.value) / (threshold * 4f)).coerceIn(0f, 0.35f)
            }
            .pointerInput(enabled, only) {
                if (!enabled) return@pointerInput
                detectHorizontalDragGestures(
                    onDragEnd = {
                        if (if (only == 0) kotlin.math.abs(dx.value) > threshold else dx.value * only > threshold * 0.6f) {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            Bar.compact()
                        }
                        scope.launch { dx.animateTo(0f, back) }
                    },
                    onDragCancel = { scope.launch { dx.animateTo(0f, back) } },
                ) { change, amount ->
                    change.consume()
                    // A little resistance, so it feels attached to the screen.
                    scope.launch { dx.snapTo(dx.value + amount * 0.7f) }
                }
            },
    ) { content() }
}

/**
 * The pull-to-refresh badge: drops in from the page's top edge as you pull, the arrow turning
 * with it; past the line it fills with the accent colour, and on release it spins until the page
 * has reloaded.
 */
@Composable
private fun BoxScope.PullIndicator(tab: com.verisonder.sonderweb.browser.Tab, pageTop: () -> Int) {
    val p = LocalPalette.current
    val density = LocalDensity.current
    val pull = com.verisonder.sonderweb.browser.PullToRefresh
    val threshold = with(density) { 72.dp.toPx() }
    LaunchedEffect(threshold) { pull.threshold = threshold }
    val haptics = androidx.compose.ui.platform.LocalHapticFeedback.current
    val armed = pull.pull >= threshold
    LaunchedEffect(armed) { if (armed) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove) }
    // While reloading the badge rests just below the top; otherwise it follows the finger.
    val shown by animateFloatAsState(
        targetValue = if (pull.refreshing) threshold * 0.9f else pull.pull,
        animationSpec = if (pull.pull > 0f) spring(stiffness = 4000f) else spring(dampingRatio = 0.8f, stiffness = 380f),
        label = "pull",
    )
    // The reload is done when the page stops loading (or after a few seconds at most).
    LaunchedEffect(pull.refreshing) {
        if (!pull.refreshing) return@LaunchedEffect
        kotlinx.coroutines.delay(400)
        kotlinx.coroutines.withTimeoutOrNull(8000) {
            androidx.compose.runtime.snapshotFlow { tab.loading }.first { !it }
        }
        pull.refreshing = false
    }
    if (shown < 1f && !pull.refreshing) return
    val size = 40.dp
    Box(
        Modifier
            .align(Alignment.TopCenter)
            .offset { IntOffset(0, pageTop() + (shown - with(density) { size.toPx() }).roundToInt()) }
            .graphicsLayer {
                compositingStrategy = androidx.compose.ui.graphics.CompositingStrategy.ModulateAlpha
                alpha = (shown / (threshold * 0.6f)).coerceIn(0f, 1f)
                val k = 0.6f + 0.4f * (shown / threshold).coerceIn(0f, 1f)
                scaleX = k
                scaleY = k
            }
            .size(size)
            .shadow(6.dp, CircleShape)
            .clip(CircleShape)
            .background(if (armed || pull.refreshing) p.accent else p.field),
        contentAlignment = Alignment.Center,
    ) {
        if (pull.refreshing) {
            CircularProgressIndicator(
                modifier = Modifier.size(22.dp),
                color = p.onAccent,
                strokeWidth = 2.5.dp,
            )
        } else {
            androidx.compose.material3.Icon(
                androidx.compose.material.icons.Icons.Outlined.Refresh,
                "Reload",
                tint = if (armed) p.onAccent else p.text,
                modifier = Modifier
                    .size(22.dp)
                    .graphicsLayer { rotationZ = 300f * (shown / threshold).coerceIn(0f, 1.2f) },
            )
        }
    }
}

/** [DraggableBarButton]'s corner value for the free (advanced) position. */
private const val FREE = 4

/** From a locked private tab to your normal tabs. */
fun leavePrivate(ui: UiState) {
    ui.panel = Panel.None
    ui.editing = false
    val normal = Browser.tabs.lastOrNull { !it.isPrivate }
    if (normal != null) Browser.select(normal) else Browser.newTab(null, isPrivate = false)
}

/** The small round button the bar shrinks into. Tap it to bring the bar back. */
@Composable
fun BarButton(
    tab: com.verisonder.sonderweb.browser.Tab?,
    sizeDp: Int,
    modifier: Modifier,
    onLongClick: (() -> Unit)? = null,
    onClick: () -> Unit,
) {
    val p = LocalPalette.current
    Box(
        modifier
            .size(sizeDp.dp)
            .shadow(6.dp, CircleShape)
            .clip(CircleShape)
            .background(p.field)
            .combinedClickable(onLongClick = onLongClick, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        MarkLines((sizeDp * 0.67f).roundToInt(), p.text)
        if (tab != null && tab.loading) {
            CircularProgressIndicator(
                progress = { tab.progress / 100f },
                modifier = Modifier.size(sizeDp.dp),
                color = p.accent,
                strokeWidth = 2.dp,
                trackColor = androidx.compose.ui.graphics.Color.Transparent,
            )
        }
    }
}

/** A thin progress line at the top of the bar while a page loads. */
@Composable
fun LoadLine(tab: com.verisonder.sonderweb.browser.Tab, color: androidx.compose.ui.graphics.Color) {
    val w = loaded(tab)
    Box(
        Modifier
            .fillMaxWidth()
            .height(2.dp)
            .drawBehind { drawRect(color, size = androidx.compose.ui.geometry.Size(size.width * w.value, size.height)) },
    )
}

/** How much of the page is there, 0 to 1. */
@Composable
internal fun loaded(tab: com.verisonder.sonderweb.browser.Tab): androidx.compose.animation.core.Animatable<Float, androidx.compose.animation.core.AnimationVector1D> {
    // Read here, so each step of the loading redraws this line and not the whole bar.
    val progress = tab.progress
    // Glides to each new value instead of jumping; a fresh load starts again from the left.
    val w = remember { androidx.compose.animation.core.Animatable(0.05f) }
    LaunchedEffect(progress) {
        val t = progress.coerceIn(5, 100) / 100f
        if (t < w.value) {
            w.snapTo(t)
        } else {
            w.animateTo(t, androidx.compose.animation.core.tween(320, easing = androidx.compose.animation.core.FastOutSlowInEasing))
        }
    }
    return w
}

/** The status bar's height, also while it is hidden. */
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
private fun statusBarHeight(): Int =
    WindowInsets.statusBarsIgnoringVisibility.getTop(LocalDensity.current)
