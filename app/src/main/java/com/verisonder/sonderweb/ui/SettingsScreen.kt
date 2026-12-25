package com.verisonder.sonderweb.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Gesture
import androidx.compose.material.icons.outlined.Extension
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.ManageAccounts
import androidx.compose.material.icons.outlined.Tab
import androidx.compose.material.icons.outlined.Widgets
import androidx.compose.material3.AlertDialog
import kotlinx.coroutines.launch
import com.verisonder.sonderweb.data.Backup
import androidx.compose.foundation.layout.offset
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Home
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.ui.draw.shadow
import kotlin.math.roundToInt
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.verisonder.sonderweb.BuildConfig
import com.verisonder.sonderweb.browser.Bar
import com.verisonder.sonderweb.browser.Browser
import com.verisonder.sonderweb.browser.Ublock
import com.verisonder.sonderweb.core.SearchEngines
import com.verisonder.sonderweb.core.Edge
import com.verisonder.sonderweb.core.StartBlock
import com.verisonder.sonderweb.core.StartArt
import com.verisonder.sonderweb.core.SitesStyle
import com.verisonder.sonderweb.core.SettingsStyle
import com.verisonder.sonderweb.core.ThemePart
import com.verisonder.sonderweb.data.ThemeFiles
import com.verisonder.sonderweb.data.AppTheme
import com.verisonder.sonderweb.data.Place
import com.verisonder.sonderweb.data.Weather
import kotlinx.coroutines.delay
import org.mozilla.geckoview.StorageController

/** Settings pages, Brave-style: a grouped list on the first page, details one tap away. */
private enum class Page(val title: String) {
    Privacy("Privacy & security"),
    Sync("Account and sync"),
    Shields("Extensions"),
    Start("Start page"),
    Search("Search engine"),
    Look("Appearance"),
    Themes("Community themes"),
    /** Someone's page: what they shared. Its title is their name. */
    Maker("Maker"),
    /** One theme: pictures of it, its stars, its maker. */
    Theme("Theme"),
    Make("Make your own"),
    Options("Browser options"),
    Tabs("Tabs"),
    Profiles("Profiles"),
    About("About SonderWeb"),
    ;

    /** The page this one opens from; null = the list. */
    val parent: Page? get() = when (this) {
        Themes, Make -> Look
        Options -> Make
        Maker, Theme -> Themes
        else -> null
    }
}

/** Where you are in Settings: also whose page or which theme, so the one you leave stays as it was
 *  while the next comes in. [depth]: how far in. */
private data class Spot(val page: Page?, val theme: Listed?, val maker: String, val depth: Int)

/** Every setting by name, so the search box can find it. */
/** On Settings › Start page only with SonderWeb's own start page. */
private val ownStartOnly = setOf("Your name", "Greeting", "Clock position", "Start page layout")

private val index: List<Pair<String, Page>> = (
    // Firefox Sync is in SonderWeb Sync only.
    if (BuildConfig.FIREFOX_SYNC) {
        listOf("Firefox Sync" to Page.Sync, "Mozilla account" to Page.Sync, "Saved passwords" to Page.Sync, "Sync bookmarks and history" to Page.Sync, "Saved addresses" to Page.Sync, "Saved cards" to Page.Sync, "Send tab to device" to Page.Sync)
    } else {
        emptyList()
    }
) + listOf(
    "Copy everything to " + com.verisonder.sonderweb.data.Transfer.otherName to Page.About,
    "Copy settings, history and bookmarks to the other version" to Page.About,
    "Strict tracking protection" to Page.Privacy,
    "HTTPS only" to Page.Privacy,
    "Fingerprinting" to Page.Privacy,
    "Shields" to Page.Privacy,
    "WebRTC IP protection" to Page.Privacy,
    "AMP pages" to Page.Privacy,
    "Tracking redirects" to Page.Privacy,
    "DuckDuckGo look" to Page.Search,
    "Secure DNS" to Page.Privacy,
    "DNS over HTTPS" to Page.Privacy,
    "Keep history" to Page.Privacy,
    "Private tabs" to Page.Privacy,
    "Lock private tabs" to Page.Privacy,
    "Screenshots" to Page.Privacy,
    "Clear browsing data" to Page.Privacy,
    "Cookies" to Page.Privacy,
    "uBlock Origin filters" to Page.Shields,
    "Ad blocker" to Page.Shields,
    "Extensions" to Page.Shields,
    "Add-ons" to Page.Shields,
    "Your name" to Page.Start,
    "Weather" to Page.Start,
    "City" to Page.Start,
    "Clock" to Page.Start,
    "Greeting" to Page.Start,
    "Shortcuts" to Page.Start,
    "Shortcut names" to Page.Start,
    "Add button" to Page.Start,
    "Search button" to Page.Start,
    "Search field" to Page.Start,
    "Exit button" to Page.Tabs,
    "Hold the address to copy" to Page.Tabs,
    "Jump to bottom or top" to Page.Tabs,
    "Scroll to top" to Page.Tabs,
    "Copy link" to Page.Tabs,
    "Tab list layout" to Page.Tabs,
    "List view" to Page.Tabs,
    "Tabs at the bottom" to Page.Tabs,
    "Swipe to close tabs" to Page.Tabs,
    "Close inactive tabs" to Page.Tabs,
    "Inactive tabs" to Page.Tabs,
    "Import bookmarks" to Page.About,
    "Export bookmarks" to Page.About,
    "Search suggestions" to Page.Search,
    "Recent sites" to Page.Search,
    "Picture-in-picture" to Page.Tabs,
    "Videos" to Page.Tabs,
    "Search engine" to Page.Search,
    "!bangs" to Page.Search,
    "Community themes" to Page.Themes,
    "Themes" to Page.Themes,
    "Make your own theme" to Page.Make,
    "My themes" to Page.Make,
    "Theme" to Page.Look,
    "Light mode" to Page.Look,
    "Follow the system" to Page.Look,
    "Accent colour" to Page.Options,
    "Font" to Page.Options,
    "App icon" to Page.Options,
    "Dark mode" to Page.Look,
    "Pure black" to Page.Options,
    "Address bar position" to Page.Options,
    "Floating address bar" to Page.Options,
    "Hide address bar" to Page.Options,
    "Address bar size" to Page.Options,
    "Button size" to Page.Options,
    "Button position" to Page.Options,
    "Update" to Page.About,
    "Update automatically" to Page.About,
    "Update on mobile data" to Page.About,
    "Version" to Page.About,
    "Status bar" to Page.Options,
    "Reopen tabs" to Page.Tabs,
    "Profiles" to Page.Profiles,
    "Accounts" to Page.Profiles,
    "Profile picture" to Page.Profiles,
    "Clock position" to Page.Start,
    "Start page layout" to Page.Start,
    "Start page background" to Page.Start,
    "Wallpaper" to Page.Start,
    "Open last site" to Page.Tabs,
    "Start page when opening the app" to Page.Tabs,
    "Version" to Page.About,
    "Licences" to Page.About,
)

@Composable
fun SettingsScreen(ui: UiState) {
    val p = LocalPalette.current
    // Opened at a page (the profile list's "Manage profiles"), or at the list.
    var page by remember {
        val start = ui.settingsPage?.let { name -> Page.entries.firstOrNull { it.name == name } }
        ui.settingsPage = null
        mutableStateOf(start)
    }
    var query by remember { mutableStateOf("") }
    var clearing by remember { mutableStateOf(false) }
    val close = { ui.panel = Panel.None }
    // The main list keeps its place while you're in a page, so back returns where you were.
    val mainScroll = rememberScrollState()
    // So does the list of themes, while you're on someone's page.
    val themesScroll = rememberScrollState()
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    var theme by remember { mutableStateOf<Listed?>(null) }
    // Makers and themes open from one another: back goes the way you came.
    val trail = remember { androidx.compose.runtime.mutableStateListOf<Triple<Page?, Listed?, String>>() }
    val openMaker: (String) -> Unit = {
        trail += Triple(page, theme, ui.maker)
        ui.maker = it
        page = Page.Maker
    }
    val openTheme: (Listed) -> Unit = {
        trail += Triple(page, theme, ui.maker)
        theme = it
        page = Page.Theme
    }
    val up = {
        val from = if (page == Page.Maker || page == Page.Theme) trail.removeLastOrNull() else null
        if (from != null) {
            // (Kept while its page goes away.)
            theme = from.second ?: theme
            ui.maker = from.third
            page = from.first
        } else {
            page = page?.parent
        }
    }
    val titleOf: (Page?) -> String = {
        when (it) {
            Page.Maker -> ui.maker
            Page.Theme -> theme?.theme?.name ?: "SonderWeb"
            else -> it?.title ?: "Settings"
        }
    }

    BackHandler(enabled = page != null) { up() }

    // Private tabs keep their own look, here too.
    val look = if (Browser.current?.isPrivate == true) null else AppTheme.of(ThemePart.SETTINGS)
    val low = look?.settings?.low == true
    val back = { if (page != null) up() else close() }
    // A theme's page has its name under its pictures.
    val topTitle = if (page == Page.Theme) "" else titleOf(page)

    CompositionLocalProvider(LocalSettingsLook provides look) {
    Box(Modifier.fillMaxSize().background(p.bg)) {
    if (look != null) ThemeSettingsArt(look)
    Column(Modifier.fillMaxSize()) {
        if (look != null && !low) {
            ThemeSettingsTop(look, topTitle, onBack = back, onClose = close)
        } else if (look == null) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButtonSmall(Icons.AutoMirrored.Outlined.ArrowBack, "Back", size = 48) {
                    back()
                }
                Spacer(Modifier.width(8.dp))
                Text(
                    topTitle,
                    color = p.text,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                IconButtonSmall(Icons.Outlined.Close, "Close", size = 48, onClick = close)
            }
        }

        AnimatedContent(
            targetState = Spot(
                page,
                theme.takeIf { page == Page.Theme },
                if (page == Page.Maker) ui.maker else "",
                trail.size * 10 + generateSequence(page) { it.parent }.count(),
            ),
            transitionSpec = {
                // Deeper: new page comes in from the right; back: the list returns from the left.
                val forward = targetState.depth > initialState.depth
                val dir = if (forward) 1 else -1
                (slideInHorizontally(spring(dampingRatio = 0.9f, stiffness = 500f)) { it * dir / 4 } + fadeIn(tween(180)))
                    .togetherWith(slideOutHorizontally(tween(200)) { -it * dir / 6 } + fadeOut(tween(120)))
            },
            label = "settings",
        ) { spot ->
        val shown = spot.page
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(if (shown == null) mainScroll else if (shown == Page.Themes) themesScroll else rememberScrollState())
                // The list runs on under the gesture bar and ends just above it.
                .then(if (low) Modifier.windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.ime)) else Modifier.navigationBarsPadding())
                .padding(bottom = if (look != null && low) look.settingsBarRoom() + 12.dp else 28.dp)
                // Clear of the buttons over it.
                .padding(bottom = if (shown == Page.Theme) 76.dp else 0.dp),
        ) {
            if (look != null && low && shown != Page.Theme) ThemeSettingsTitle(look, if (shown == Page.Maker) spot.maker else titleOf(shown), first = shown == null && query.isBlank())
            when (shown) {
                null -> MainPage(ui, query, { query = it }, onOpen = { page = it })
                Page.Privacy -> PrivacyPage { clearing = true }
                Page.Sync -> SyncPage(ui)
                Page.Shields -> ShieldsPage(ui)
                Page.Start -> StartSettings(ui)
                Page.Search -> SearchPage()
                Page.Look -> AppearancePage(ui, onThemes = {
                    SharedView.reset()
                    scope.launch { themesScroll.scrollTo(0) }
                    page = Page.Themes
                }, onMake = { page = Page.Make })
                Page.Themes -> ThemesPage(ui, onMaker = openMaker, onTheme = openTheme)
                Page.Maker -> MakerPage(ui, spot.maker, onTheme = openTheme, onBack = up)
                Page.Theme -> spot.theme?.let { ThemePage(ui, it, onTheme = openTheme, onMaker = openMaker, onBack = up) }
                Page.Make -> MyThemesPage(ui, onTheme = openTheme, onOptions = { page = Page.Options })
                Page.Options -> OptionsPage(ui)
                Page.Tabs -> TabsPage()
                Page.Profiles -> ProfilesPage()
                Page.About -> AboutPage(ui)
            }
        }
        }
    }
    AnimatedVisibility(page == Page.Theme, Modifier.align(Alignment.BottomCenter), enter = fadeIn(tween(200)), exit = fadeOut(tween(120))) {
        ThemeApply(ui, theme?.theme, if (look != null && low) look.settingsBarRoom() else 0.dp, Modifier)
    }
    if (look != null && low) ThemeSettingsBar(look, page?.let(titleOf), query, { query = it }, onBack = back, onClose = close)
    }
    }

    if (clearing) ClearDataDialog { clearing = false }
}

// ---- First page ----

@Composable
private fun MainPage(
    ui: UiState,
    query: String,
    onQuery: (String) -> Unit,
    onOpen: (Page) -> Unit,
) {
    val p = LocalPalette.current
    val ctx = LocalContext.current
    val look = LocalSettingsLook.current
    if (look != null) {
        if (!look.settings.low) ThemeSettingsSearch(look, query, onQuery)
    } else {
        Row(
            Modifier
                .padding(horizontal = 16.dp, vertical = 6.dp)
                .fillMaxWidth()
                .height(52.dp)
                .clip(RoundedCornerShape(26.dp))
                .background(p.field)
                .padding(horizontal = 18.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Outlined.Search, null, tint = p.mute, modifier = Modifier.size(22.dp))
            Spacer(Modifier.width(14.dp))
            Box(Modifier.weight(1f)) {
                if (query.isEmpty()) Text("Search settings", color = p.faint, fontSize = 16.sp)
                BasicTextField(
                    query,
                    onQuery,
                    singleLine = true,
                    textStyle = TextStyle(fontFamily = Inter, color = p.text, fontSize = 16.sp),
                    cursorBrush = SolidColor(p.accent),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            if (query.isNotEmpty()) IconButtonSmall(Icons.Outlined.Close, "Clear", size = 32) { onQuery("") }
        }
    }

    if (query.isNotBlank()) {
        val q = query.trim().lowercase()
        // What a theme doesn't have, or has its own of, isn't in Settings while it's on.
        val gone = buildSet<String> {
            AppTheme.of(ThemePart.START)?.start?.let {
                addAll(ownStartOnly)
                if (StartBlock.SEARCH !in it.blocks) addAll(listOf("Search field", "Search button"))
                if (StartBlock.SITES !in it.blocks) addAll(listOf("Shortcuts", "Shortcut names", "Add button"))
                if (StartBlock.DATE !in it.blocks) addAll(listOf("Weather", "City"))
                if (StartBlock.CLOCK !in it.blocks && StartBlock.DATE !in it.blocks) add("Clock")
            }
            if (AppTheme.of(ThemePart.ICONS)?.start?.sites == SitesStyle.WORDS) add("Shortcut names")
            if (AppTheme.of(ThemePart.COLORS) != null) addAll(listOf("Accent colour", "Pure black"))
            if (AppTheme.of(ThemePart.FONT) != null) add("Font")
            if (AppTheme.of(ThemePart.TABS) != null) addAll(listOf("Tab list layout", "List view", "Tabs at the bottom"))
            if (AppTheme.of(ThemePart.MENU) != null) add("Grouped menu")
            AppTheme.of(ThemePart.BAR)?.let {
                addAll(listOf("Address bar position", "Floating address bar", "Button size", "Button position", "Search button"))
                if (!it.mainStrip.hideOnScroll) add("Hide address bar")
            }
            if (Browser.prefs.barHide != Bar.BUTTON) addAll(listOf("Button size", "Button position"))
        }
        val hits = index.filter { (name, pg) -> name !in gone && (name.lowercase().contains(q) || pg.title.lowercase().contains(q)) }
        GroupTitle("Results")
        if (hits.isEmpty()) {
            Hint("Nothing matches.")
        } else {
            Group {
                hits.forEachIndexed { i, (name, pg) ->
                    NavRow(iconFor(pg), name, pg.title, first = i == 0, last = i == hits.lastIndex) { onOpen(pg) }
                }
            }
        }
        return
    }

    // SonderWeb Sync: your Mozilla account at the top (sign in, or your picture, name and email).
    if (BuildConfig.FIREFOX_SYNC) AccountCard(ui) { onOpen(Page.Sync) }

    // SonderCircle: its own small app (circle to search), installed from here.
    val circleScope = androidx.compose.runtime.rememberCoroutineScope()
    val circleBusy = com.verisonder.sonderweb.data.CircleApp.progress
    val circleVersion = remember(circleBusy, ui.themeVersion) { com.verisonder.sonderweb.data.CircleApp.installedVersion(ctx) }
    val circleOld = circleVersion != null && com.verisonder.sonderweb.data.AppUpdate.newer(BuildConfig.VERSION_NAME, circleVersion)
    val isDefault = (ctx as? MainActivity)?.defaultBrowser() == true
    val widgets = remember { SearchWidget.placed(ctx).size }
    val update = com.verisonder.sonderweb.data.AppUpdate.available

    val groups = listOf(
        "Features" to listOf(
            SettingsEntry(Icons.Outlined.Security, "Privacy & security", "Privacy", about = "Trackers, private tabs, clear data") { onOpen(Page.Privacy) },
            SettingsEntry(Icons.Outlined.Extension, "Extensions", "Extensions", ublockStatus()) { onOpen(Page.Shields) },
            SettingsEntry(Icons.Outlined.Dashboard, "Start page", "Start", about = "Clock, shortcuts, weather") { onOpen(Page.Start) },
            SettingsEntry(
                Icons.Outlined.Gesture,
                "SonderCircle",
                "Circle",
                when {
                    circleBusy != null -> "Downloading… ${(circleBusy * 100).toInt()}%"
                    circleVersion == null -> "Circle anything on screen to search it. Tap to install"
                    circleOld -> "Tap to update to ${BuildConfig.VERSION_NAME}"
                    else -> "Circle to search · installed"
                },
                now = circleBusy?.let { "${(it * 100).toInt()}%" },
            ) {
                if (circleVersion != null && !circleOld) {
                    runCatching { com.verisonder.sonderweb.data.CircleApp.open(ctx) }
                } else if (circleBusy == null) {
                    circleScope.launch {
                        runCatching { com.verisonder.sonderweb.data.CircleApp.install(ctx) }
                            .onFailure { Browser.host?.toast(it.message ?: "Couldn't download SonderCircle") }
                    }
                }
            },
        ),
        "General" to listOf(
            SettingsEntry(Icons.Outlined.Search, "Search engine", "Search", Browser.prefs.engine().name) { onOpen(Page.Search) },
            SettingsEntry(Icons.Outlined.Palette, "Appearance", "Look", lit = true, about = "Themes, colours, app icon", star = !Browser.prefs.sawAppearance) { onOpen(Page.Look) },
            SettingsEntry(Icons.Outlined.Tab, "Tabs", "Tabs", about = "Tab list, swipes, videos") { onOpen(Page.Tabs) },
            SettingsEntry(
                Icons.Outlined.ManageAccounts,
                "Profiles",
                "Profiles",
                if (com.verisonder.sonderweb.data.Profiles.enabled) com.verisonder.sonderweb.data.Profiles.active.name else "Off",
            ) { onOpen(Page.Profiles) },
            SettingsEntry(
                Icons.AutoMirrored.Outlined.OpenInNew,
                "Default browser",
                "Default",
                if (isDefault) "Thank you for using SonderWeb" else "Open links from other apps here",
            ) { Browser.host?.askDefaultBrowser() },
        ),
        "Widget" to listOf(
            SettingsEntry(Icons.Outlined.Widgets, "Search widget", "Widget", if (widgets > 0) "On your home screen" else "Add it to your home screen") {
                SearchWidget.openSettings(ctx)
            },
        ),
        "About" to listOf(
            SettingsEntry(
                Icons.Outlined.Info,
                "About SonderWeb",
                "About",
                update?.let { "Version ${it.version} is ready to install" } ?: ("Version " + BuildConfig.VERSION_NAME),
                dot = update != null,
            ) { onOpen(Page.About) },
        ),
    )
    if (look != null && look.settings.style != SettingsStyle.LIST) {
        if (BuildConfig.FIREFOX_SYNC) Spacer(Modifier.height(16.dp))
        ThemeSettingsList(look, groups.map { it.second })
        return
    }
    groups.forEach { (title, entries) ->
        GroupTitle(title)
        Group {
            entries.forEachIndexed { i, e ->
                NavRow(e.icon, e.title, e.sub, first = i == 0, last = i == entries.lastIndex, dot = e.dot, star = e.star, onClick = e.onClick)
            }
        }
    }
}

private fun ublockStatus(): String = when {
    Ublock.extension != null -> com.verisonder.sonderweb.browser.Extensions.list.size.let { n ->
        if (n > 1) "uBlock Origin and ${n - 1} more" else "uBlock Origin " + BuildConfig.UBLOCK_VERSION
    }
    Ublock.error != null -> "Couldn't start: " + Ublock.error
    else -> "Starting…"
}

private fun iconFor(page: Page): ImageVector = when (page) {
    Page.Privacy -> Icons.Outlined.Security
    Page.Sync -> Icons.Outlined.Sync
    Page.Shields -> Icons.Outlined.Extension
    Page.Start -> Icons.Outlined.Dashboard
    Page.Search -> Icons.Outlined.Search
    Page.Look, Page.Themes, Page.Maker, Page.Theme, Page.Make, Page.Options -> Icons.Outlined.Palette
    Page.Tabs -> Icons.Outlined.Tab
    Page.Profiles -> Icons.Outlined.ManageAccounts
    Page.About -> Icons.Outlined.Info
}

// ---- Pages ----

@Composable
private fun PrivacyPage(onClear: () -> Unit) {
    val prefs = Browser.prefs
    var strict by remember { mutableStateOf(prefs.strictTracking) }
    var httpsOnly by remember { mutableStateOf(prefs.httpsOnly) }
    var history by remember { mutableStateOf(prefs.saveHistory) }
    var fingerprinting by remember { mutableStateOf(prefs.blockFingerprinting) }
    var dns by remember { mutableStateOf(prefs.secureDns) }
    var lock by remember { mutableStateOf(prefs.privateLock) }
    var closeOnLeave by remember { mutableStateOf(prefs.privateCloseOnLeave) }
    var screenshots by remember { mutableStateOf(prefs.privateScreenshots) }
    Spacer(Modifier.height(8.dp))
    Group {
        Toggle("Strict tracking protection", "Firefox's own blocking on top of uBlock Origin. Turn off if a site breaks.", strict) {
            strict = it
            prefs.strictTracking = it
            Browser.applySettings()
        }
        Toggle("Block fingerprinting", "Sites get slightly randomised device details, so they can't recognise you without cookies.", fingerprinting) {
            fingerprinting = it
            prefs.blockFingerprinting = it
            Browser.applySettings()
        }
        Toggle("HTTPS only", "Never load a site over an unencrypted connection. You're asked before any exception.", httpsOnly) {
            httpsOnly = it
            prefs.httpsOnly = it
            Browser.applySettings()
        }
        Toggle("Keep history", "Off: pages you visit aren't remembered. Private tabs never are.", history) {
            history = it
            prefs.saveHistory = it
        }
    }
    GroupTitle("Shields")
    var webrtc by remember { mutableStateOf(prefs.shieldWebrtc) }
    var amp by remember { mutableStateOf(prefs.shieldAmp) }
    var debounce by remember { mutableStateOf(prefs.shieldDebounce) }
    Group {
        Toggle("WebRTC IP protection", "Calls and video chats only see the address your traffic already uses (your VPN's), never your local network.", webrtc) {
            webrtc = it
            prefs.shieldWebrtc = it
            com.verisonder.sonderweb.browser.Shields.apply()
        }
        Toggle("Skip AMP pages", "Opens the real page instead of Google's AMP copy of it.", amp) {
            amp = it
            prefs.shieldAmp = it
            com.verisonder.sonderweb.browser.Shields.apply()
        }
        Toggle("Skip tracking redirects", "Links that only pass through a tracker (Google, Facebook, YouTube…) go straight to the real page.", debounce) {
            debounce = it
            prefs.shieldDebounce = it
            com.verisonder.sonderweb.browser.Shields.apply()
        }
    }
    GroupTitle("Secure DNS")
    Group {
        Browser.dnsProviders.forEachIndexed { i, (name, _) ->
            Choice(
                name,
                dns == i,
                if (i == 0) "Use the phone's DNS (keeps a VPN or DNS ad blocker working). Private tabs still use Quad9." else "Encrypted: your network can't see which sites you look up",
            ) {
                dns = i
                prefs.secureDns = i
                Browser.applySettings()
            }
        }
    }
    GroupTitle("Private tabs")
    Group {
        Toggle("Lock private tabs", "Ask for your fingerprint or screen lock every time you open private tabs or come back to the app.", lock) {
            lock = it
            prefs.privateLock = it
            if (!it) Browser.privateLocked = false
        }
        Toggle("Close private tabs when you leave", "Everything from them is gone the moment you switch apps or lock the phone.", closeOnLeave) {
            closeOnLeave = it
            prefs.privateCloseOnLeave = it
        }
        Toggle("Allow screenshots", "Off: no screenshots, screen recording or recent-apps preview of private tabs.", screenshots) {
            screenshots = it
            prefs.privateScreenshots = it
            Browser.privateScreenshots = it
        }
    }
    Hint("Always on in private tabs: nothing saved to history, no cookies or site data kept once they close, HTTPS only, the keyboard doesn't learn what you type, and no tab previews.")
    Spacer(Modifier.height(12.dp))
    Group { Action("Clear browsing data", "History, cookies, site data, cache", onClick = onClear) }
    Hint("Always on: ads, trackers and malware blocked by uBlock Origin; cookies kept apart per site and trackers' cookies purged; bounce trackers cleared; tracking parameters removed from links; sites can't probe your home network; logins never saved; sites told not to sell your data (Global Privacy Control). Nothing is ever sent to us: no telemetry, no accounts.")
}

@Composable
private fun ShieldsPage(ui: UiState) {
    Spacer(Modifier.height(8.dp))
    Group {
        Action("Manage extensions", ublockStatus()) { ui.panel = Panel.Extensions }
        Action("Get more extensions", "From addons.mozilla.org") {
            ui.panel = Panel.None
            Browser.newTab(com.verisonder.sonderweb.browser.Extensions.GET_MORE, isPrivate = false)
        }
    }
    Hint("Tap the shield in the address bar to see what uBlock Origin blocked on a page, or to turn it off for that site.")
}

@Composable
private fun SearchPage() {
    val p = LocalPalette.current
    val prefs = Browser.prefs
    var engine by remember { mutableStateOf(prefs.searchEngineId) }
    var custom by remember { mutableStateOf(prefs.customSearch) }
    Spacer(Modifier.height(8.dp))
    Group {
        SearchEngines.builtIn.forEach { e ->
            Choice(e.name, engine == e.id) {
                engine = e.id
                prefs.searchEngineId = e.id
            }
        }
        Choice("Custom", engine == SearchEngines.CUSTOM_ID) {
            engine = SearchEngines.CUSTOM_ID
            prefs.searchEngineId = SearchEngines.CUSTOM_ID
        }
    }
    if (engine == SearchEngines.CUSTOM_ID) {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
            SettingsField(custom, "https://example.com/search?q={q}") {
                custom = it
                prefs.customSearch = it
            }
            Text(
                if (SearchEngines.isValidTemplate(custom)) "Your search goes where {q} is." else "Needs to start with https:// and contain {q}. Until then DuckDuckGo is used.",
                color = if (SearchEngines.isValidTemplate(custom)) p.faint else p.danger,
                fontSize = 12.sp,
                modifier = Modifier.padding(top = 6.dp, start = 4.dp),
            )
        }
    }
    Hint("Type !w, !yt, !gh … before or after your words to search a site directly. Unknown bangs go through DuckDuckGo.")
    var recent by remember { mutableStateOf(prefs.suggestRecent) }
    var fromHistory by remember { mutableStateOf(prefs.suggestHistory) }
    var fromBookmarks by remember { mutableStateOf(prefs.suggestBookmarks) }
    GroupTitle("Suggestions")
    Group {
        Toggle("Recent sites", "Your latest sites, before you type anything", recent) {
            recent = it
            prefs.suggestRecent = it
        }
        Toggle("History", "Pages you visited that match what you type", fromHistory) {
            fromHistory = it
            prefs.suggestHistory = it
        }
        Toggle("Bookmarks", "Bookmarks that match what you type", fromBookmarks) {
            fromBookmarks = it
            prefs.suggestBookmarks = it
        }
    }
    var clean by remember { mutableStateOf(prefs.cleanDdg) }
    Spacer(Modifier.height(12.dp))
    Group {
        Toggle("Clean DuckDuckGo look", "DuckDuckGo in the browser's own colours and font, without ads, logo, menus or extra buttons.", clean) {
            clean = it
            prefs.cleanDdg = it
            com.verisonder.sonderweb.browser.Look.apply(it)
        }
    }
}

/** Settings › Appearance › Make your own: SonderWeb's own look, set the way you like. What the
 *  theme in use has its own of isn't here; it's back when the theme is off. */
@Composable
private fun OptionsPage(ui: UiState) {
    val p = LocalPalette.current
    val ownColors = AppTheme.of(ThemePart.COLORS) == null
    val ownFont = AppTheme.of(ThemePart.FONT) == null
    val bar = AppTheme.of(ThemePart.BAR)
    val prefs = Browser.prefs
    val theme = prefs.theme
    var pureBlack by remember { mutableStateOf(prefs.pureBlack) }
    var barTop by remember { mutableStateOf(prefs.barOnTop) }
    var barHide by remember { mutableStateOf(prefs.barHide) }
    var floating by remember { mutableStateOf(prefs.barFloating) }
    var status by remember { mutableStateOf(prefs.showStatusBar) }
    var statusDynamic by remember { mutableStateOf(prefs.statusBarDynamic) }
    var statusScrollUp by remember { mutableStateOf(prefs.statusOnScrollUp) }
    val changed = {
        Browser.applySettings()
        ui.themeVersion++
    }

    // (Light or dark itself is on the Appearance page.) Not for always light: there's nothing dark to make black.
    if (ownColors && theme != 1) GroupTitle("Dark")
    if (ownColors && theme != 1) Group {
        Toggle(
            "Pure black",
            "Whenever SonderWeb is dark (also by the phone's dark mode): black instead of grey, black pixels stay off (OLED).",
            pureBlack,
        ) {
            pureBlack = it
            prefs.pureBlack = it
            changed()
        }
    }

    if (ownColors) AccentSettings()

    if (ownFont) GroupTitle("Font")
    if (ownFont) Group {
        var phoneFont by remember { mutableStateOf(prefs.phoneFont) }
        Choice("Inter", !phoneFont, "SonderWeb's own font, the same on every phone") {
            phoneFont = false
            prefs.phoneFont = false
            com.verisonder.sonderweb.ui.AppFont.phone = false
            com.verisonder.sonderweb.data.AppTheme.dress()
        }
        Choice("Phone's font", phoneFont, "The font your phone uses, like Firefox") {
            phoneFont = true
            prefs.phoneFont = true
            com.verisonder.sonderweb.ui.AppFont.phone = true
            com.verisonder.sonderweb.data.AppTheme.dress()
        }
    }

    GroupTitle("App icon")
    Group {
        val ctx = LocalContext.current
        var squircle by remember { mutableStateOf(com.verisonder.sonderweb.data.AppIcon.isSquircle(ctx)) }
        Choice("Round", !squircle, "The blue sphere on its own") {
            squircle = false
            com.verisonder.sonderweb.data.AppIcon.set(ctx, false)
        }
        Choice("Squircle", squircle, "The blue glass in your home screen's icon shape") {
            squircle = true
            com.verisonder.sonderweb.data.AppIcon.set(ctx, true)
        }
    }
    Hint("Your home screen may take a moment to show the new icon.")

    // A theme's bar that never hides leaves nothing to choose here.
    val hides = bar == null || bar.mainStrip.hideOnScroll
    if (hides) GroupTitle("Address bar")
    if (bar == null) Group {
        Row(
            Modifier.fillMaxWidth().background(p.field).heightIn(min = 56.dp).padding(horizontal = 18.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("Position", color = p.text, fontSize = 16.sp, modifier = Modifier.weight(1f))
            Segmented(listOf("Top", "Bottom"), if (barTop) 0 else 1, p.accent) {
                barTop = it == 0
                prefs.barOnTop = barTop
                changed()
            }
        }
        Row(
            Modifier.fillMaxWidth().background(p.field).heightIn(min = 56.dp).padding(horizontal = 18.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("Style", color = p.text, fontSize = 16.sp, modifier = Modifier.weight(1f))
            Segmented(listOf("Floating", "Docked"), if (floating) 0 else 1, p.accent) {
                floating = it == 0
                prefs.barFloating = floating
                changed()
            }
        }
    }
    if (bar == null) Spacer(Modifier.height(12.dp))
    if (hides) Group {
        // (A theme's bar slides away instead.)
        if (bar == null) Choice("Shrink to a small button", barHide == 2, "Tap it, or scroll to the top of the page, to bring the bar back") {
            barHide = 2; prefs.barHide = 2; changed()
        }
        Choice("Slide away while scrolling", if (bar == null) barHide == 1 else barHide != 0,
            when {
                bar?.folds == true -> "Scroll up to bring it back"
                (bar?.let { it.mainStrip.edge == Edge.TOP } ?: barTop) -> "Scroll up to bring it back. Swipe it sideways to keep it hidden until you tap it"
                else -> "Scroll up to bring it back. Swipe it down or sideways to keep it hidden until you tap it"
            },
        ) {
            barHide = 1; prefs.barHide = 1; changed()
        }
        Choice("Always shown", barHide == 0) { barHide = 0; prefs.barHide = 0; changed() }
    }

    GroupTitle("Size")
    Group { BarSizes(ui, small = bar == null && barHide == Bar.BUTTON) }

    // (The small button is only there when the bar shrinks into it.)
    if (bar == null && barHide == Bar.BUTTON) {
        GroupTitle("Advanced")
        Group { ButtonPlace(ui) }
    }

    GroupTitle("Screen")
    Group {
        Toggle("Phone status bar", "Time and battery at the top. Off: pages use the whole screen; swipe down to peek.", status) {
            status = it
            prefs.showStatusBar = it
            Browser.host?.applySystemBars()
            changed()
        }
        if (status) {
            Toggle("Hide while scrolling", "Shows at the top of a page and on the start page.", statusDynamic) {
                statusDynamic = it
                prefs.statusBarDynamic = it
                Browser.host?.applySystemBars()
                changed()
            }
            if (statusDynamic) {
                Toggle("Show on scroll up", "Also comes back when you scroll up a little anywhere on a page, to glance at the time; scrolling down hides it again.", statusScrollUp) {
                    statusScrollUp = it
                    prefs.statusOnScrollUp = it
                    Browser.host?.applySystemBars()
                    changed()
                }
            }
        }
    }
}

/** Bar and button size, each with a live preview that resizes as you slide. */
@Composable
private fun BarSizes(ui: UiState, small: Boolean) {
    val p = LocalPalette.current
    val prefs = Browser.prefs
    var bar by remember { mutableStateOf(prefs.barSize.toFloat()) }
    var button by remember { mutableStateOf(prefs.buttonSize.toFloat()) }
    val colors = SliderDefaults.colors(thumbColor = p.accent, activeTrackColor = p.accent, inactiveTrackColor = p.line)

    Column(Modifier.fillMaxWidth().background(p.field).padding(horizontal = 18.dp, vertical = 14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Address bar", color = p.text, fontSize = 16.sp, modifier = Modifier.weight(1f))
            Text("${bar.roundToInt()}%", color = p.faint, fontSize = 14.sp)
        }
        val look = AppTheme.of(ThemePart.BAR)
        if (look == null) {
            Box(Modifier.fillMaxWidth().height(84.dp), contentAlignment = Alignment.Center) {
                Scaled(bar / 100f) { BarPreview() }
            }
        } else {
            val colors = AppTheme.of(ThemePart.COLORS)
            Box(Modifier.fillMaxWidth().heightIn(min = 84.dp).consumeWindowInsets(WindowInsets.safeDrawing), contentAlignment = Alignment.Center) {
                CompositionLocalProvider(LocalPalette provides (if (colors != null) paletteOf(colors) else p)) {
                    Scaled(bar / 100f) { ThemeStrip(ui, null, look, look.mainStrip) }
                }
                // Nothing in the picture reacts.
                Box(Modifier.matchParentSize().clickable(interactionSource = null, indication = null) { })
            }
        }
        Slider(
            value = bar,
            onValueChange = { bar = it },
            valueRange = 80f..130f,
            steps = 9,
            onValueChangeFinished = {
                prefs.barSize = bar.roundToInt()
                ui.themeVersion++
            },
            colors = colors,
        )
    }
    if (small) Column(Modifier.fillMaxWidth().background(p.field).padding(horizontal = 18.dp, vertical = 14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Small button", color = p.text, fontSize = 16.sp, modifier = Modifier.weight(1f))
            Text("${button.roundToInt()} dp", color = p.faint, fontSize = 14.sp)
        }
        Box(Modifier.fillMaxWidth().height(84.dp), contentAlignment = Alignment.Center) {
            BarButton(null, button.roundToInt(), Modifier) {}
        }
        Slider(
            value = button,
            onValueChange = { button = it },
            valueRange = 36f..64f,
            steps = 13,
            onValueChangeFinished = {
                prefs.buttonSize = button.roundToInt()
                ui.themeVersion++
            },
            colors = colors,
        )
    }
}

/** Advanced: put the small button anywhere, with a little phone showing where. */
@Composable
private fun ButtonPlace(ui: UiState) {
    val p = LocalPalette.current
    val prefs = Browser.prefs
    var on by remember { mutableStateOf(prefs.buttonFree) }
    var x by remember { mutableStateOf(prefs.buttonX) }
    var y by remember { mutableStateOf(prefs.buttonY) }
    val colors = SliderDefaults.colors(thumbColor = p.accent, activeTrackColor = p.accent, inactiveTrackColor = p.line)
    val save: () -> Unit = {
        prefs.buttonX = x
        prefs.buttonY = y
        ui.themeVersion++
    }

    Toggle("Custom button position", "Place the small button anywhere on the screen instead of a corner, with the sliders below.", on) {
        on = it
        prefs.buttonFree = it
        ui.themeVersion++
    }
    AnimatedVisibility(on) {
        Row(
            Modifier.fillMaxWidth().background(p.field).padding(start = 18.dp, end = 18.dp, top = 6.dp, bottom = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text("Left – right  ${(x * 100).roundToInt()}%", color = p.mute, fontSize = 14.sp)
                Slider(x, { x = it }, onValueChangeFinished = save, colors = colors)
                Spacer(Modifier.height(4.dp))
                Text("Top – bottom  ${(y * 100).roundToInt()}%", color = p.mute, fontSize = 14.sp)
                Slider(y, { y = it }, onValueChangeFinished = save, colors = colors)
            }
            Spacer(Modifier.width(18.dp))
            // The phone, with the button where it will be.
            Box(
                Modifier
                    .size(width = 64.dp, height = 132.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .border(2.dp, p.line, RoundedCornerShape(14.dp))
                    .background(p.bg)
                    .padding(7.dp),
            ) {
                androidx.compose.foundation.layout.BoxWithConstraints(Modifier.fillMaxSize()) {
                    val dot = 14.dp
                    Box(
                        Modifier
                            .offset((maxWidth - dot) * x, (maxHeight - dot) * y)
                            .size(dot)
                            .clip(androidx.compose.foundation.shape.CircleShape)
                            .background(p.accent),
                    )
                }
            }
        }
    }
}

/** A stand-in for the floating address bar, drawn with the same sizes. */
@Composable
private fun BarPreview() {
    val p = LocalPalette.current
    val shape = RoundedCornerShape(28.dp)
    Row(
        Modifier
            .fillMaxWidth()
            .shadow(8.dp, shape)
            .clip(shape)
            .background(p.card)
            .height(56.dp)
            .padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(44.dp), contentAlignment = Alignment.Center) {
            Icon(Icons.Outlined.Home, null, tint = p.mute, modifier = Modifier.size(22.dp))
        }
        Row(
            Modifier.weight(1f).height(40.dp).clip(RoundedCornerShape(20.dp)).background(p.field).padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Outlined.Lock, null, tint = p.faint, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(10.dp))
            Text("example.com", color = p.text, fontSize = 15.sp, maxLines = 1)
        }
        Box(Modifier.size(44.dp), contentAlignment = Alignment.Center) {
            Box(
                Modifier.size(20.dp).border(2.dp, p.mute, RoundedCornerShape(5.dp)),
                contentAlignment = Alignment.Center,
            ) { Text("3", color = p.mute, fontSize = 12.sp, fontWeight = FontWeight.SemiBold) }
        }
        Box(Modifier.size(44.dp), contentAlignment = Alignment.Center) {
            Icon(Icons.Outlined.MoreVert, null, tint = p.mute, modifier = Modifier.size(22.dp))
        }
    }
}

@Composable
private fun TabsPage() {
    val prefs = Browser.prefs
    var restore by remember { mutableStateOf(prefs.restoreTabs) }
    Spacer(Modifier.height(8.dp))
    Group {
        Toggle("Reopen tabs", "Bring back your normal tabs when the app starts. Private tabs never come back.", restore) {
            restore = it
            prefs.restoreTabs = it
        }
        var askLinks by remember { mutableStateOf(prefs.askOutsideLinks) }
        Toggle("Ask before opening links from apps", "See the link first, then open it in a normal or a private tab, or not at all.", askLinks) {
            askLinks = it
            prefs.askOutsideLinks = it
        }
    }
    GroupTitle("Tab list")
    val p = LocalPalette.current
    var asList by remember { mutableStateOf(prefs.tabsAsList) }
    var atBottom by remember { mutableStateOf(prefs.tabsAtBottom) }
    var layoutSwitch by remember { mutableStateOf(prefs.tabsLayoutSwitch) }
    var closeX by remember { mutableStateOf(prefs.tabsCloseX) }
    // (A theme's tab list has its own layout and buttons.)
    if (AppTheme.of(ThemePart.TABS) == null) Group {
        Row(
            Modifier.fillMaxWidth().background(p.field).heightIn(min = 56.dp).padding(horizontal = 18.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("Layout", color = p.text, fontSize = 16.sp, modifier = Modifier.weight(1f))
            Segmented(listOf("Grid", "List"), if (asList) 1 else 0, p.accent) {
                asList = it == 1
                prefs.tabsAsList = asList
            }
        }
        Toggle("Tabs at the bottom", "With only a few tabs, they sit at the bottom, near your thumb", atBottom) {
            atBottom = it
            prefs.tabsAtBottom = it
        }
        Toggle("Layout switch", "Grid and list icons at the top of the tab list, beside Tabs · Private", layoutSwitch) {
            layoutSwitch = it
            prefs.tabsLayoutSwitch = it
        }
        Toggle("Close with ×", "An × at the top right of the tab list instead of Done", closeX) {
            closeX = it
            prefs.tabsCloseX = it
        }
    }
    Hint("Swipe a tab sideways to close it.")
    GroupTitle("Inactive tabs")
    var closeDays by remember { mutableStateOf(prefs.inactiveCloseDays) }
    Group {
        Toggle("Close inactive tabs", "Tabs not used for ${Browser.INACTIVE_DAYS} days, or older copies of a page open in another tab", closeDays > 0) {
            closeDays = if (it) 3 else 0
            prefs.inactiveCloseDays = closeDays
        }
        if (closeDays > 0) {
            Row(
                Modifier.fillMaxWidth().background(p.field).heightIn(min = 56.dp).padding(start = 20.dp, end = 8.dp, top = 6.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("After", color = p.text, fontSize = 16.sp, modifier = Modifier.weight(1f))
                IconButtonSmall(Icons.Outlined.Remove, "Fewer days") {
                    closeDays = (closeDays - 1).coerceAtLeast(1)
                    prefs.inactiveCloseDays = closeDays
                }
                Text(
                    if (closeDays == 1) "1 day" else "$closeDays days",
                    color = p.text,
                    fontSize = 15.sp,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                    modifier = Modifier.width(64.dp),
                )
                IconButtonSmall(Icons.Outlined.Add, "More days") {
                    closeDays = (closeDays + 1).coerceAtMost(90)
                    prefs.inactiveCloseDays = closeDays
                }
            }
        }
    }
    Hint("Counted from when a tab became inactive. Inactive tabs aren't in the tab count.")
    Spacer(Modifier.height(16.dp))
    var exit by remember { mutableStateOf(prefs.menuExit) }
    var grid by remember { mutableStateOf(prefs.menuGrid) }
    var swipeTabs by remember { mutableStateOf(prefs.swipeUpTabs) }
    var holdCopy by remember { mutableStateOf(prefs.holdToCopy) }
    var jump by remember { mutableStateOf(prefs.menuJump) }
    Group {
        Toggle("Hold the address to copy", "Hold the address and let go to copy the page's link. Slide onto the + that pops out for a new tab, as before.", holdCopy) {
            holdCopy = it
            prefs.holdToCopy = it
        }
        if (!(AppTheme.of(ThemePart.BAR)?.let { it.mainStrip.edge == Edge.TOP } ?: prefs.barOnTop)) Toggle("Swipe up for tabs", "Swipe the address bar up to open the tab list.", swipeTabs) {
            swipeTabs = it
            prefs.swipeUpTabs = it
        }
        // (A theme's menu is arranged its own way.)
        if (AppTheme.of(ThemePart.MENU) == null) Toggle("Grouped menu", "The ⋮ menu in rounded groups, like Firefox's: History, Downloads, Bookmarks and Extensions side by side.", grid) {
            grid = it
            prefs.menuGrid = it
        }
        Toggle("Jump to bottom or top", "Bottom and Top under Settings in the ⋮ menu take you to the end or the start of the page.", jump) {
            jump = it
            prefs.menuJump = it
        }
        Toggle("Exit button", "Exit at the end of the ⋮ menu closes the app. Your tabs are kept.", exit) {
            exit = it
            prefs.menuExit = it
        }
    }
    Spacer(Modifier.height(16.dp))
    var pip by remember { mutableStateOf(prefs.pip) }
    Group {
        Toggle("Picture-in-picture", "Leave the app while a video plays and it keeps playing in a small window.", pip) {
            pip = it
            prefs.pip = it
            Browser.host?.updatePip()
            com.verisonder.sonderweb.browser.Pip.turn(it)
        }
    }
    OpenOnLaunch()
}

/** Moves part of the start page up or down (5 dp steps); saved when you let go. */
@Composable
private fun LiftSlider(title: String, saved: Float, onDone: (Float) -> Unit) {
    val p = LocalPalette.current
    var v by remember(saved) { mutableStateOf(saved) }
    Column(Modifier.fillMaxWidth().background(p.field).padding(horizontal = 18.dp, vertical = 12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(title, color = p.text, fontSize = 16.sp, modifier = Modifier.weight(1f))
            val n = v.roundToInt()
            Text(
                when {
                    n > 0 -> "$n dp higher"
                    n < 0 -> "${-n} dp lower"
                    else -> "Usual place"
                },
                color = p.faint,
                fontSize = 14.sp,
            )
        }
        Slider(
            value = v,
            onValueChange = { v = it },
            valueRange = -120f..200f,
            steps = 63,
            onValueChangeFinished = { onDone(v) },
            colors = SliderDefaults.colors(thumbColor = p.accent, activeTrackColor = p.accent, inactiveTrackColor = p.line),
        )
    }
}

/** Colours to pick from for the start page (dark ones first, then light ones). */
private val startColors = listOf(
    0xFF000000, 0xFF0F172A, 0xFF1E293B, 0xFF14281D, 0xFF0B2545, 0xFF2A1736, 0xFF3B0D1A,
    0xFFF3EBDD, 0xFFE8EEF4, 0xFFE3F2EA, 0xFFF8E5E8, 0xFFFFFFFF,
).map { it.toInt() }

/** Start page › Background: the theme's colour, a colour of your choice, or a wallpaper. */
@Composable
private fun StartBackgroundSettings(ui: UiState) {
    val p = LocalPalette.current
    val ctx = LocalContext.current
    val prefs = Browser.prefs
    var color by remember { mutableStateOf(prefs.startBgColor) }
    var wallpaper by remember { mutableStateOf(prefs.startWallpaper) }
    var dim by remember { mutableStateOf(prefs.startDim.toFloat()) }
    var busy by remember { mutableStateOf(false) }

    fun pickColor(c: Int) {
        color = c
        prefs.startBgColor = c
        wallpaper = false
        prefs.startWallpaper = false
        ui.themeVersion++
    }

    GroupTitle("Background")
    Group {
        Row(
            Modifier
                .fillMaxWidth()
                .background(p.field)
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // The theme's own colour first.
            Swatch(p.bg, selected = color == 0 && !wallpaper, label = "Theme") { pickColor(0) }
            startColors.forEach { c ->
                Swatch(Color(c), selected = color == c && !wallpaper, label = null) { pickColor(c) }
            }
        }
        Action(
            if (wallpaper) "Change wallpaper" else "Choose a wallpaper",
            if (busy) "Adding the picture…" else "A picture from your phone",
        ) {
            Browser.host?.pickFiles(arrayOf("image/*"), multiple = false) { uris ->
                val uri = uris.firstOrNull() ?: return@pickFiles
                busy = true
                com.verisonder.sonderweb.data.StartBackground.set(ctx, uri) { ok ->
                    busy = false
                    if (ok) {
                        wallpaper = true
                        prefs.startWallpaper = true
                        ui.themeVersion++
                    } else {
                        Browser.host?.toast("Couldn't use that picture")
                    }
                }
            }
        }
        if (wallpaper) {
            Column(Modifier.fillMaxWidth().background(p.field).padding(horizontal = 18.dp, vertical = 10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Darken", color = p.text, fontSize = 16.sp, modifier = Modifier.weight(1f))
                    Text("${dim.roundToInt()}%", color = p.faint, fontSize = 14.sp)
                }
                Slider(
                    value = dim,
                    onValueChange = { dim = it },
                    valueRange = 0f..80f,
                    steps = 15,
                    onValueChangeFinished = {
                        prefs.startDim = dim.roundToInt()
                        ui.themeVersion++
                    },
                    colors = SliderDefaults.colors(thumbColor = p.accent, activeTrackColor = p.accent, inactiveTrackColor = p.line),
                )
            }
            Action("Remove wallpaper", "Back to a plain colour") {
                com.verisonder.sonderweb.data.StartBackground.clear(ctx)
                wallpaper = false
                prefs.startWallpaper = false
                ui.themeVersion++
            }
        }
    }
}

/** Start page › Background with a theme on: the theme's own, or a wallpaper of yours ([mine]). */
@Composable
private fun ThemeBackgroundSettings(ui: UiState, mine: String?, onPick: (String?) -> Unit) {
    val p = LocalPalette.current
    val prefs = Browser.prefs
    var veil by remember { mutableStateOf(prefs.themeVeil.toFloat()) }
    var busy by remember { mutableStateOf(false) }
    GroupTitle("Background")
    Group {
        Choice("From the theme", mine == null) { onPick(null) }
        Choice("Your wallpaper", mine != null, if (busy) "Adding the picture\u2026" else if (mine != null) "Tap to change it" else "A picture from your phone") {
            Browser.host?.pickFiles(arrayOf("image/*"), multiple = false) { uris ->
                val uri = uris.firstOrNull() ?: return@pickFiles
                busy = true
                ThemeFiles.addPicture(Browser.app, uri) { name ->
                    busy = false
                    if (name != null) onPick(name) else Browser.host?.toast("Couldn't use that picture")
                }
            }
        }
        if (mine != null) {
            Column(Modifier.fillMaxWidth().background(p.field).padding(horizontal = 18.dp, vertical = 10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(if (p.dark) "Darken" else "Lighten", color = p.text, fontSize = 16.sp, modifier = Modifier.weight(1f))
                    Text("${veil.roundToInt()}%", color = p.faint, fontSize = 14.sp)
                }
                Slider(
                    value = veil,
                    onValueChange = { veil = it },
                    valueRange = 0f..80f,
                    steps = 15,
                    onValueChangeFinished = {
                        prefs.themeVeil = veil.roundToInt()
                        ui.themeVersion++
                    },
                    colors = SliderDefaults.colors(thumbColor = p.accent, activeTrackColor = p.accent, inactiveTrackColor = p.line),
                )
            }
        }
    }
}

/** A round colour to tap; the chosen one has a ring. */
@Composable
internal fun Swatch(c: Color, selected: Boolean, label: String?, onClick: () -> Unit) {
    val p = LocalPalette.current
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            Modifier
                .size(40.dp)
                .clip(CircleShape)
                .border(if (selected) 2.5.dp else 1.dp, if (selected) p.accent else p.line, CircleShape)
                .padding(if (selected) 4.dp else 0.dp)
                .clip(CircleShape)
                .background(c)
                .clickable(onClick = onClick),
        )
        if (label != null) {
            Spacer(Modifier.height(4.dp))
            Text(label, color = p.faint, fontSize = 11.sp)
        }
    }
}

/** Minutes the timer can be set to, from a minute to a day. */
private val awaySteps = listOf(1, 5, 15, 30, 60, 120, 240, 480, 720, 1440)

private fun awayLabel(minutes: Int): String = when {
    minutes < 60 -> "$minutes min"
    minutes < 1440 -> "${minutes / 60} h"
    else -> "1 day"
}

/** What opening the app shows: the last site, the start page, or the start page after a while away. */
@Composable
private fun OpenOnLaunch() {
    val p = LocalPalette.current
    val prefs = Browser.prefs
    var mode by remember { mutableStateOf(prefs.openOnLaunch) }
    var step by remember {
        mutableStateOf(awaySteps.indexOfFirst { it >= prefs.startPageAfter }.let { if (it < 0) awaySteps.lastIndex else it }.toFloat())
    }
    val minutes = awaySteps[step.roundToInt().coerceIn(0, awaySteps.lastIndex)]
    fun pick(m: Int) {
        mode = m
        prefs.openOnLaunch = m
    }
    GroupTitle("When you open the app")
    Group {
        Choice("Last site", mode == 0, "Carry on where you left off") { pick(0) }
        Choice("Start page", mode == 1, "When you open the app after closing it") { pick(1) }
        Choice("Start page after a while", mode == 2, "Also when you come back after ${awayLabel(minutes)} away") { pick(2) }
        if (mode == 2) {
            Column(Modifier.fillMaxWidth().background(p.field).padding(horizontal = 18.dp, vertical = 10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Away for", color = p.text, fontSize = 16.sp, modifier = Modifier.weight(1f))
                    Text(awayLabel(minutes), color = p.faint, fontSize = 14.sp)
                }
                Slider(
                    value = step,
                    onValueChange = { step = it },
                    valueRange = 0f..awaySteps.lastIndex.toFloat(),
                    steps = awaySteps.size - 2,
                    onValueChangeFinished = { prefs.startPageAfter = minutes },
                    colors = SliderDefaults.colors(thumbColor = p.accent, activeTrackColor = p.accent, inactiveTrackColor = p.line),
                )
            }
        }
    }
    Hint("Your tabs stay open either way.")
}

@Composable
private fun AboutPage(ui: UiState) {
    val p = LocalPalette.current
    val ctx = LocalContext.current
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    val transfer = com.verisonder.sonderweb.data.Transfer
    var copying by remember { mutableStateOf(false) }
    Spacer(Modifier.height(8.dp))
    Group {
        UpdateRow()
        AutoUpdateRows()
    }
    Spacer(Modifier.height(12.dp))
    // Everything to the other app (SonderWeb ↔ SonderWeb Sync); it asks before copying it in.
    Group {
        Action(
            if (copying) "Packing everything…" else "Copy everything to ${transfer.otherName}",
            "Settings, start page, history, bookmarks and open tabs. ${transfer.otherName} asks first; " +
                "its history, bookmarks and tabs are kept, its settings are replaced.",
        ) {
            if (copying) return@Action
            val activity = ctx as? android.app.Activity ?: return@Action
            when {
                !transfer.otherInstalled(ctx) -> Browser.host?.toast(
                    "Install ${transfer.otherName} first (it's on the same GitHub releases page)",
                )
                !transfer.sameSigner(ctx) -> Browser.host?.toast(
                    "That ${transfer.otherName} wasn't installed from SonderWeb's releases, so it can't take the copy",
                )
                else -> {
                    copying = true
                    Browser.saveTabs()
                    scope.launch {
                        val uri = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                            runCatching { transfer.pack(ctx) }.getOrNull()
                        }
                        copying = false
                        if (uri == null) {
                            Browser.host?.toast("Couldn't pack everything up")
                        } else {
                            runCatching { transfer.send(activity, uri) }
                                .onFailure { Browser.host?.toast("Couldn't open ${transfer.otherName}") }
                        }
                    }
                }
            }
        }
    }
    Spacer(Modifier.height(12.dp))
    // Settings, start page and bookmarks to and from a file (bookmarks alone: the HTML file other
    // browsers use). History and open tabs are never in it.
    var backupBusy by remember { mutableStateOf(false) }
    var backupAsk by remember { mutableStateOf(false) }
    var parts by remember { mutableStateOf(Backup.Part.entries.toSet()) }
    val backupJob: (String, suspend () -> Backup.Result) -> Unit = { failed, job ->
        backupBusy = true
        scope.launch {
            val r = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                runCatching { job() }.getOrElse { Backup.Result("$failed: " + (it.message ?: "something went wrong"), false) }
            }
            backupBusy = false
            if (r.restart) {
                // Settings and the start page are read as the app starts: start it again.
                Browser.host?.toast(r.message + " · restarting")
                Browser.saveTabs()
                kotlinx.coroutines.delay(1400)
                (ctx as? android.app.Activity)?.let { com.verisonder.sonderweb.data.Transfer.restart(it) }
            } else {
                Browser.host?.toast(r.message)
            }
        }
    }
    val importPick = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.OpenDocument(),
    ) { uri ->
        val chosen = parts
        if (uri != null) backupJob("Import failed") { Backup.import(ctx, uri, chosen, Browser.marks) }
    }
    val exportDone: (android.net.Uri?) -> Unit = { uri ->
        val chosen = parts
        if (uri != null) backupJob("Export failed") { Backup.Result(Backup.export(ctx, uri, chosen, Browser.marks), false) }
    }
    val exportZip = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.CreateDocument("application/zip"),
        exportDone,
    )
    val exportHtml = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.CreateDocument("text/html"),
        exportDone,
    )
    Group {
        Action("Import / Export", "Settings, start page and bookmarks, to a file or from one. Bookmarks also from other browsers.") {
            if (!backupBusy) backupAsk = true
        }
    }
    if (backupAsk) {
        AlertDialog(
            onDismissRequest = { backupAsk = false },
            containerColor = p.card,
            title = { Text("Import / Export", color = p.text) },
            text = {
                Column {
                    Backup.Part.entries.forEach { part ->
                        Check(part.label, part in parts) { on -> parts = if (on) parts + part else parts - part }
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "Importing replaces your settings and start page with the file's, and adds its bookmarks to yours. History and open tabs aren't included.",
                        color = p.faint,
                        fontSize = 13.sp,
                    )
                }
            },
            confirmButton = {
                TextButton(
                    {
                        backupAsk = false
                        val name = Backup.fileName(parts)
                        if (name.endsWith(".html")) exportHtml.launch(name) else exportZip.launch(name)
                    },
                    enabled = parts.isNotEmpty(),
                ) { Text("Export", color = if (parts.isNotEmpty()) p.accent else p.faint) }
            },
            dismissButton = {
                TextButton(
                    {
                        backupAsk = false
                        importPick.launch(arrayOf("application/zip", "text/html", "application/xhtml+xml", "application/octet-stream", "text/plain"))
                    },
                    enabled = parts.isNotEmpty(),
                ) { Text("Import", color = if (parts.isNotEmpty()) p.accent else p.faint) }
            },
        )
    }
    Spacer(Modifier.height(12.dp))
    Group {
        Action("SonderWeb " + BuildConfig.VERSION_NAME, "by Verisonder · Apache License 2.0") {}
        Action("Source code", "github.com/Verisonder/SonderWeb") {
            ui.panel = Panel.None
            Browser.newTab("https://github.com/Verisonder/SonderWeb", isPrivate = false)
        }
    }
    Hint(
        "Engine: GeckoView by Mozilla (Mozilla Public License 2.0)\n" +
            "uBlock Origin by Raymond Hill (GPL-3.0), included unmodified\n" +
            "Inter typeface (SIL Open Font License 1.1)\n" +
            "Clock fonts: Unbounded, Philosopher, Doto, Space Grotesk, Fraunces, Cinzel, Michroma, Major Mono Display, Zen Dots, Bungee, Silkscreen (SIL Open Font License 1.1)\n" +
            "Themes: the fonts Manrope, Pixelify Sans, Bricolage Grotesque, Doto and Space Grotesk (SIL Open Font License 1.1), Phosphor Icons and Pixelarticons (MIT)\n" +
            "No accounts, no telemetry, no tracking.",
    )
}

/** Updates that come by themselves: on Wi-Fi, and on mobile data if you say so. */
@Composable
private fun AutoUpdateRows() {
    val ctx = LocalContext.current
    val up = com.verisonder.sonderweb.data.AppUpdate
    val prefs = Browser.prefs
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    var auto by remember { mutableStateOf(prefs.autoUpdate) }
    var mobile by remember { mutableStateOf(prefs.autoUpdateMobile) }
    // Looked at again when you come back from Android's settings.
    var allowed by remember { mutableStateOf(up.allowed(ctx)) }
    androidx.compose.runtime.DisposableEffect(Unit) {
        val life = (ctx as? androidx.activity.ComponentActivity)?.lifecycle
        val watch = androidx.lifecycle.LifecycleEventObserver { _, e ->
            if (e == androidx.lifecycle.Lifecycle.Event.ON_RESUME) allowed = up.allowed(ctx)
        }
        life?.addObserver(watch)
        onDispose { life?.removeObserver(watch) }
    }
    val fetch = { scope.launch { up.autoCheck(ctx) } }
    Toggle(
        "Update automatically",
        if (up.CAN_ALONE && allowed) "On Wi-Fi, while you're not using SonderWeb" else "Downloads on Wi-Fi, then you tap Install",
        auto,
    ) {
        auto = it
        prefs.autoUpdate = it
        if (it) fetch()
    }
    if (auto) {
        Toggle("Also on mobile data", "An update is about 100 MB", mobile) {
            mobile = it
            prefs.autoUpdateMobile = it
            if (it) fetch()
        }
        if (up.CAN_ALONE && !allowed) {
            Action("Install without asking", "Allow SonderWeb in Android's settings") { up.askAllowed(ctx) }
        }
    }
}

/** Updates: check, see what's new, install in one tap. */
@Composable
private fun UpdateRow() {
    val p = LocalPalette.current
    val ctx = LocalContext.current
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    val up = com.verisonder.sonderweb.data.AppUpdate
    val info = up.available
    val progress = up.progress
    // Already downloaded (even before the app was closed): one tap installs it.
    LaunchedEffect(info) { up.markReady(ctx) }
    val downloaded = info != null && up.ready == info.version
    var checking by remember { mutableStateOf(false) }
    var note by remember { mutableStateOf<String?>(null) }
    Column(Modifier.fillMaxWidth().background(p.field).padding(horizontal = 20.dp, vertical = 16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(
                    if (info != null) "Version ${info.version} is ready" else "Updates",
                    color = p.text,
                    fontSize = 16.sp,
                )
                Text(
                    when {
                        progress != null -> "Downloading… ${(progress * 100).roundToInt()}%"
                        checking -> "Looking for a new version…"
                        downloaded -> "Downloaded · You have " + BuildConfig.VERSION_NAME
                        info != null -> "You have " + BuildConfig.VERSION_NAME + (if (info.size > 0) " · ${info.size / 1_000_000} MB" else "")
                        else -> note ?: ("You have " + BuildConfig.VERSION_NAME)
                    },
                    color = p.faint,
                    fontSize = 13.sp,
                )
            }
            Spacer(Modifier.width(12.dp))
            // The button keeps its size while checking (a small spinner instead of its label),
            // so the text beside it never jumps to a second line.
            if (progress == null) {
                Box(
                    Modifier
                        .widthIn(min = 92.dp)
                        .height(38.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(if (info != null) p.accent else p.line)
                        .clickable(enabled = !checking) {
                            scope.launch {
                                if (info != null) {
                                    runCatching { up.install(ctx, info) }
                                        .onFailure { note = "Couldn't download: " + (it.message ?: "network error") }
                                } else {
                                    checking = true
                                    note = runCatching { up.check(ctx) }.fold(
                                        { if (it == null) "You're on the latest version" else null },
                                        { "Couldn't check: " + (it.message ?: "network error") },
                                    )
                                    checking = false
                                }
                            }
                        }
                        .padding(horizontal = 18.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    if (checking && info == null) {
                        androidx.compose.material3.CircularProgressIndicator(
                            color = p.text,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(16.dp),
                        )
                    } else {
                        Text(
                            when {
                                downloaded -> "Install"
                                info != null -> "Update"
                                else -> "Check"
                            },
                            color = if (info != null) p.onAccent else p.text,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
        if (progress != null) {
            Spacer(Modifier.height(12.dp))
            androidx.compose.material3.LinearProgressIndicator(
                progress = { progress },
                color = p.accent,
                trackColor = p.line,
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(2.dp)),
            )
        }
        if (info != null && info.notes.isNotBlank() && progress == null) {
            Spacer(Modifier.height(10.dp))
            Text(remember(info.notes) { notesText(info.notes.trim().take(900)) }, color = p.mute, fontSize = 13.sp, lineHeight = 18.sp)
        }
        // An update was found: you can still look for an even newer one.
        if (info != null && progress == null) {
            Spacer(Modifier.height(6.dp))
            Row(
                Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(enabled = !checking) {
                        scope.launch {
                            checking = true
                            val shown = info.version
                            note = runCatching { up.check(ctx) }.fold(
                                { found -> if (found == null || found.version == shown) "No newer version than $shown" else null },
                                { "Couldn't check: " + (it.message ?: "network error") },
                            )
                            checking = false
                        }
                    }
                    .padding(vertical = 8.dp, horizontal = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (checking) {
                    androidx.compose.material3.CircularProgressIndicator(
                        color = p.accent,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(14.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                }
                Text(if (checking) "Checking…" else "Check again", color = p.accent, fontSize = 14.sp, fontWeight = FontWeight.Medium)
            }
            note?.let { Text(it, color = p.faint, fontSize = 13.sp) }
        }
    }
}

/** Start page settings (also reachable from the start page itself). */
@Composable
private fun StartSettings(ui: UiState) {
    val p = LocalPalette.current
    val prefs = Browser.prefs
    var name by remember { mutableStateOf(prefs.userName) }
    var clock by remember { mutableStateOf(prefs.showClock) }
    var lift by remember { mutableStateOf(prefs.clockLift.toFloat()) }
    var rest by remember { mutableStateOf(prefs.restLift.toFloat()) }
    var greeting by remember { mutableStateOf(prefs.showGreeting) }
    var startStatus by remember { mutableStateOf(prefs.startStatusBar) }
    var names by remember { mutableStateOf(prefs.showShortcutNames) }
    var addTile by remember { mutableStateOf(prefs.showAddShortcut) }
    var shortcutsOn by remember { mutableStateOf(prefs.showShortcuts) }
    var searchButton by remember { mutableStateOf(prefs.showSearchButton) }
    var searchField by remember { mutableStateOf(prefs.showSearchField) }
    var weatherOn by remember { mutableStateOf(prefs.weatherOn) }
    var fahrenheit by remember { mutableStateOf(prefs.fahrenheit) }
    var place by remember { mutableStateOf(prefs.place) }
    var query by remember { mutableStateOf("") }
    var results by remember { mutableStateOf<List<Place>>(emptyList()) }
    var searching by remember { mutableStateOf(false) }

    // A theme draws its own start page: only what's on it is here.
    val theme = AppTheme.of(ThemePart.START)
    val start = theme?.start
    fun has(b: StartBlock) = start == null || b in start.blocks
    val field = has(StartBlock.SEARCH)
    // SonderWeb's own + is only there without a theme's bar.
    val button = AppTheme.of(ThemePart.BAR) == null && field
    var recent by remember { mutableStateOf(prefs.themeRecent) }
    var moves by remember { mutableStateOf(prefs.themeMoves) }
    // Your own wallpaper on this theme's start page; null: the theme's.
    var mine by remember(theme?.id) { mutableStateOf(theme?.let { prefs.themeWallpapers[it.id] }?.takeIf { ThemeFiles.has(Browser.app, it) }) }

    GroupTitle(if (theme == null) "Show" else "Show in " + theme.name.ifBlank { "your theme" })
    Group {
        val date = has(StartBlock.DATE)
        if (has(StartBlock.CLOCK) || date) Toggle(if (!date) "Clock" else if (has(StartBlock.CLOCK)) "Clock and date" else "Date", null, clock) {
            clock = it
            prefs.showClock = it
            ui.themeVersion++
        }
        if (theme == null) Toggle("Greeting", null, greeting) {
            greeting = it
            prefs.showGreeting = it
            ui.themeVersion++
        }
        if (has(StartBlock.SITES)) Toggle("Shortcuts", if (theme == null) "Your sites under the search field, with their +" else "Your sites", shortcutsOn) {
            shortcutsOn = it
            prefs.showShortcuts = it
            ui.themeVersion++
        }
        if (shortcutsOn && has(StartBlock.SITES)) {
            // (Big words are the names already.)
            if (AppTheme.of(ThemePart.ICONS)?.start?.sites != SitesStyle.WORDS) Toggle("Shortcut names", "The site's name under each shortcut", names) {
                names = it
                prefs.showShortcutNames = it
                ui.themeVersion++
            }
            val words = AppTheme.of(ThemePart.ICONS)?.start?.sites == SitesStyle.WORDS
            Toggle("Add button", (if (words) "Add a site, after your sites." else "The + after the shortcuts.") + " Always shown while there are none", addTile) {
                addTile = it
                prefs.showAddShortcut = it
                ui.themeVersion++
            }
        }
        // One way to search always stays: the field and the + can't both be off.
        if (field) Toggle("Search field", if (searchButton || !button) "The search box under the clock" else "The search box under the clock. Turn on the Search button to hide it", searchField) {
            if (!it && !searchButton && button) return@Toggle
            searchField = it
            prefs.showSearchField = it
            ui.themeVersion++
        }
        if (button) Toggle("Search button", if (searchField) "The + at the bottom that opens the search" else "The + at the bottom that opens the search. Turn on the Search field to hide it", searchButton) {
            if (!it && !searchField) return@Toggle
            searchButton = it
            prefs.showSearchButton = it
            ui.themeVersion++
        }
        if (start != null && StartBlock.RECENT in start.blocks) Toggle("Carry on", "The page you were on last", recent) {
            recent = it
            prefs.themeRecent = it
            ui.themeVersion++
        }
        if (mine == null && (start?.art == StartArt.DOTS || start?.art == StartArt.DISC)) {
            val dots = start?.art == StartArt.DOTS
            Toggle(if (dots) "Moving dots" else "Moving circle", if (dots) "They make room for your finger" else "It drifts slowly behind the page", moves) {
                moves = it
                prefs.themeMoves = it
                ui.themeVersion++
            }
        }
        if (date && (theme == null || clock)) Toggle("Weather", "From Open-Meteo. Only the city you pick is sent.", weatherOn) {
            weatherOn = it
            prefs.weatherOn = it
            if (!it) Weather.forget()
            ui.themeVersion++
        }
        // (Without the phone's status bar at all, there's nothing to show here either.)
        if (prefs.showStatusBar) Toggle("Phone's time and battery", "The status bar at the top, over the start page. Off: hidden there; swipe down to peek.", startStatus) {
            startStatus = it
            prefs.startStatusBar = it
            ui.themeVersion++
        }
    }

    if (theme == null) {
        StartBackgroundSettings(ui)
    } else {
        ThemeBackgroundSettings(ui, mine) { name ->
            mine = name
            prefs.themeWallpapers = if (name == null) prefs.themeWallpapers - theme.id else prefs.themeWallpapers + (theme.id to name)
            ui.themeVersion++
        }
    }

    if (theme == null) GroupTitle("Layout")
    if (theme == null) Group {
        if (clock) {
            LiftSlider("Time and date", lift) { v ->
                lift = v
                prefs.clockLift = v.roundToInt()
                ui.themeVersion++
            }
        }
        LiftSlider("Greeting, weather, search and shortcuts", rest) { v ->
            rest = v
            prefs.restLift = v.roundToInt()
            ui.themeVersion++
        }
    }

    if (greeting && theme == null) {
        GroupTitle("Your name")
        Column(Modifier.padding(horizontal = 16.dp)) {
            SettingsField(name, "Shown in the greeting") {
                name = it
                prefs.userName = it
                ui.themeVersion++
            }
        }
    }

    if (weatherOn && has(StartBlock.DATE) && (theme == null || clock)) {
        GroupTitle("Weather")
        Column(Modifier.padding(horizontal = 16.dp)) {
            Text(
                place?.name ?: "No city yet",
                color = if (place == null) p.faint else p.text,
                fontSize = 15.sp,
                modifier = Modifier.padding(start = 4.dp, bottom = 8.dp),
            )
            SettingsField(query, "Search a city") { query = it }
            LaunchedEffect(query) {
                if (query.trim().length < 2) {
                    results = emptyList()
                    return@LaunchedEffect
                }
                delay(350)
                searching = true
                results = Weather.search(query)
                searching = false
            }
            if (searching) Text("Searching…", color = p.faint, fontSize = 12.sp, modifier = Modifier.padding(top = 6.dp, start = 4.dp))
            results.forEach { r ->
                Text(
                    r.name,
                    color = p.text,
                    fontSize = 15.sp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable {
                            place = r
                            prefs.place = r
                            query = ""
                            results = emptyList()
                            Weather.refresh(prefs, force = true)
                            ui.themeVersion++
                        }
                        .padding(horizontal = 4.dp, vertical = 12.dp),
                )
            }
            Spacer(Modifier.height(12.dp))
            Segmented(listOf("°C", "°F"), if (fahrenheit) 1 else 0, p.accent) {
                fahrenheit = it == 1
                prefs.fahrenheit = fahrenheit
                Weather.refresh(prefs, force = true)
                ui.themeVersion++
            }
        }
    }
    if (has(StartBlock.SITES)) Hint(if (AppTheme.of(ThemePart.ICONS)?.start?.sites == SitesStyle.WORDS) "Hold a site on the start page to edit or remove it." else "Add shortcuts with the + on the start page. Long-press one to edit or remove it.")
    AdvancedStart(ui)
}

/** Start page › Advanced customization: more rows under the shortcuts, all off by default. */
@Composable
private fun AdvancedStart(ui: UiState) {
    val p = LocalPalette.current
    val prefs = Browser.prefs
    var collectionsOn by remember { mutableStateOf(prefs.sectionCollections) }
    var bookmarks by remember { mutableStateOf(prefs.sectionBookmarks) }
    var most by remember { mutableStateOf(prefs.sectionMostVisited) }
    var recent by remember { mutableStateOf(prefs.sectionRecent) }
    var closed by remember { mutableStateOf(prefs.sectionClosed) }
    GroupTitle("Advanced customization")
    Group {
        Toggle("Collections", "Your own sets of sites, each in its own row", collectionsOn) {
            collectionsOn = it
            prefs.sectionCollections = it
            ui.themeVersion++
        }
        Toggle("Bookmarks", "Your latest bookmarks", bookmarks) {
            bookmarks = it
            prefs.sectionBookmarks = it
            ui.themeVersion++
        }
        Toggle("Most visited", "The sites you open most", most) {
            most = it
            prefs.sectionMostVisited = it
            ui.themeVersion++
        }
        Toggle("Recently visited", "The sites you were on last", recent) {
            recent = it
            prefs.sectionRecent = it
            ui.themeVersion++
        }
        Toggle("Recently closed", "Tabs you closed; tap one to open it again", closed) {
            closed = it
            prefs.sectionClosed = it
            ui.themeVersion++
        }
    }
    if (!collectionsOn) return

    GroupTitle("Collections")
    var list by remember { mutableStateOf(prefs.collections) }
    // Naming: -1 a new collection, else the one being renamed.
    var naming by remember { mutableStateOf<Int?>(null) }
    var deleting by remember { mutableStateOf<Int?>(null) }
    val save = { v: List<com.verisonder.sonderweb.data.SiteCollection> ->
        list = v
        prefs.collections = v
        ui.themeVersion++
    }
    Group {
        list.forEachIndexed { i, c ->
            Row(
                Modifier
                    .fillMaxWidth()
                    .background(p.field)
                    .clickable { naming = i }
                    .heightIn(min = 56.dp)
                    .padding(start = 20.dp, end = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f).padding(vertical = 10.dp)) {
                    Text(c.name, color = p.text, fontSize = 16.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        if (c.sites.size == 1) "1 site" else "${c.sites.size} sites",
                        color = p.faint,
                        fontSize = 13.sp,
                    )
                }
                IconButtonSmall(Icons.Outlined.Close, "Delete " + c.name, size = 44) { deleting = i }
            }
        }
        Action("New collection", "A named row of sites on the start page") { naming = -1 }
    }
    Hint("Tap a collection to rename it. On the start page, + adds a site to it; hold a site to edit or remove it.")

    naming?.let { i ->
        var name by remember(i) { mutableStateOf(list.getOrNull(i)?.name ?: "") }
        AlertDialog(
            onDismissRequest = { naming = null },
            containerColor = p.card,
            title = { Text(if (i < 0) "New collection" else "Rename collection", color = p.text) },
            text = { SettingsField(name, "Name") { name = it } },
            confirmButton = {
                TextButton(
                    {
                        val n = name.trim()
                        if (n.isNotEmpty()) {
                            save(
                                if (i < 0) {
                                    list + com.verisonder.sonderweb.data.SiteCollection(n, emptyList())
                                } else {
                                    list.mapIndexed { j, c -> if (j == i) c.copy(name = n) else c }
                                },
                            )
                            naming = null
                        }
                    },
                    enabled = name.isNotBlank(),
                ) { Text(if (i < 0) "Add" else "Save", color = if (name.isNotBlank()) p.accent else p.faint) }
            },
            dismissButton = { TextButton({ naming = null }) { Text("Cancel", color = p.text) } },
        )
    }
    deleting?.let { i ->
        val c = list.getOrNull(i)
        if (c == null) {
            deleting = null
        } else {
            ConfirmDialog("Delete ${c.name}?", "Its row leaves the start page. Your bookmarks and history stay.", "Delete", { deleting = null }) {
                save(list.filterIndexed { j, _ -> j != i })
                deleting = null
            }
        }
    }
}

// ---- Building blocks ----

@Composable
internal fun GroupTitle(title: String) {
    val p = LocalPalette.current
    Text(
        title,
        color = p.mute,
        fontSize = 15.sp,
        modifier = Modifier.padding(start = 32.dp, end = 20.dp, top = 24.dp, bottom = 10.dp),
    )
}

/** A rounded card holding a few rows, separated by thin gaps like Brave's settings. */
@Composable
internal fun Group(content: @Composable ColumnScope.() -> Unit) {
    val look = LocalSettingsLook.current
    Column(
        Modifier
            .padding(horizontal = 16.dp)
            .fillMaxWidth()
            // (With a theme the card itself has a colour, so its rows close up.)
            .then(if (look == null) Modifier.clip(RoundedCornerShape(18.dp)) else Modifier.settingsCard(18.dp)),
        verticalArrangement = Arrangement.spacedBy(if (look == null) 2.dp else 0.dp),
        content = content,
    )
}

@Composable
internal fun NavRow(
    icon: ImageVector,
    title: String,
    sub: String?,
    first: Boolean = false,
    last: Boolean = false,
    dot: Boolean = false,
    star: Boolean = false,
    onClick: () -> Unit,
) {
    val p = LocalPalette.current
    val look = LocalSettingsLook.current
    Row(
        Modifier
            .fillMaxWidth()
            .clip(if (look != null) RectangleShape else RoundedCornerShape(if (first) 18.dp else 4.dp, if (first) 18.dp else 4.dp, if (last) 18.dp else 4.dp, if (last) 18.dp else 4.dp))
            .background(p.field)
            .clickable(onClick = onClick)
            .heightIn(min = 68.dp)
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(settingsIcon(icon, look?.icons), null, tint = p.text, modifier = Modifier.size(24.dp))
        Spacer(Modifier.width(22.dp))
        Column(Modifier.weight(1f)) {
            Text(title, color = p.text, fontSize = 17.sp)
            if (!sub.isNullOrBlank()) Text(sub, color = if (dot) p.accent else p.faint, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        if (dot) UpdateDot()
        if (star) NewStar(Modifier.padding(start = 10.dp))
    }
}

@Composable
internal fun Hint(text: String) {
    val p = LocalPalette.current
    Text(text, color = p.faint, fontSize = 13.sp, lineHeight = 18.sp, modifier = Modifier.padding(start = 32.dp, end = 24.dp, top = 12.dp))
}

@Composable
internal fun Choice(label: String, on: Boolean, sub: String? = null, onClick: () -> Unit) {
    val p = LocalPalette.current
    val dot = if ((LocalSettingsLook.current?.surface?.corner ?: 20) < 8) RectangleShape else CircleShape
    Row(
        Modifier
            .fillMaxWidth()
            .background(p.field)
            .clickable(onClick = onClick)
            .heightIn(min = 56.dp)
            .padding(horizontal = 20.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(label, color = p.text, fontSize = 16.sp)
            if (sub != null) Text(sub, color = p.faint, fontSize = 13.sp)
        }
        Box(
            Modifier
                .size(22.dp)
                .clip(dot)
                .background(if (on) p.accent else p.line),
            contentAlignment = Alignment.Center,
        ) {
            if (on) Box(Modifier.size(9.dp).clip(dot).background(p.onAccent))
        }
    }
}

@Composable
internal fun Toggle(title: String, sub: String?, on: Boolean, onChange: (Boolean) -> Unit) {
    val p = LocalPalette.current
    Row(
        Modifier
            .fillMaxWidth()
            .background(p.field)
            .clickable { onChange(!on) }
            .heightIn(min = 56.dp)
            .padding(horizontal = 20.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, color = p.text, fontSize = 16.sp)
            if (sub != null) {
                Spacer(Modifier.height(2.dp))
                Text(sub, color = p.faint, fontSize = 13.sp, lineHeight = 17.sp)
            }
        }
        Spacer(Modifier.width(12.dp))
        SettingsSwitch(on, onChange)
    }
}

@Composable
private fun Action(title: String, sub: String, onClick: () -> Unit) {
    val p = LocalPalette.current
    Column(
        Modifier
            .fillMaxWidth()
            .background(p.field)
            .clickable(onClick = onClick)
            .heightIn(min = 56.dp)
            .padding(horizontal = 20.dp, vertical = 12.dp),
    ) {
        Text(title, color = p.text, fontSize = 16.sp)
        Spacer(Modifier.height(2.dp))
        Text(sub, color = p.faint, fontSize = 13.sp)
    }
}

@Composable
internal fun SettingsField(
    value: String,
    placeholder: String,
    focus: androidx.compose.ui.focus.FocusRequester? = null,
    onDone: (() -> Unit)? = null,
    lines: Int = 1,
    onChange: (String) -> Unit,
) {
    val p = LocalPalette.current
    Box(
        Modifier
            .fillMaxWidth()
            .settingsCard(16.dp)
            .padding(horizontal = 18.dp, vertical = 16.dp),
    ) {
        if (value.isEmpty()) Text(placeholder, color = p.faint, fontSize = 15.sp)
        BasicTextField(
            value,
            onChange,
            singleLine = lines == 1,
            maxLines = lines,
            textStyle = TextStyle(fontFamily = Inter, color = p.text, fontSize = 15.sp),
            cursorBrush = SolidColor(p.accent),
            keyboardOptions = if (onDone == null) androidx.compose.foundation.text.KeyboardOptions.Default else androidx.compose.foundation.text.KeyboardOptions(imeAction = androidx.compose.ui.text.input.ImeAction.Done),
            keyboardActions = if (onDone == null) androidx.compose.foundation.text.KeyboardActions.Default else androidx.compose.foundation.text.KeyboardActions(onDone = { onDone() }),
            modifier = Modifier.fillMaxWidth().then(if (focus == null) Modifier else Modifier.focusRequester(focus)),
        )
    }
}

@Composable
private fun ClearDataDialog(onDone: () -> Unit) {
    val p = LocalPalette.current
    var hist by remember { mutableStateOf(true) }
    var cookies by remember { mutableStateOf(true) }
    var cache by remember { mutableStateOf(true) }
    var downloads by remember { mutableStateOf(false) }
    // Clear asks once more before anything is deleted.
    var sure by remember { mutableStateOf(false) }
    val clear = {
        if (hist) {
            Browser.db.clearHistory()
            Browser.forgetClosed()
        }
        if (downloads) Browser.mainDb.clearDownloads()
        var flags = 0L
        if (cookies) {
            flags = flags or StorageController.ClearFlags.COOKIES or StorageController.ClearFlags.DOM_STORAGES or
                StorageController.ClearFlags.AUTH_SESSIONS
        }
        if (cache) flags = flags or StorageController.ClearFlags.ALL_CACHES
        if (flags != 0L) {
            Browser.clearData(flags) { Browser.host?.toast("Cleared") }
        } else {
            Browser.host?.toast("Cleared")
        }
        onDone()
    }
    if (sure) {
        val what = buildList {
            if (hist) add("history")
            if (cookies) add("cookies and site data")
            if (cache) add("cached images and files")
            if (downloads) add("the downloads list")
        }
        val list = when (what.size) {
            1 -> what[0]
            else -> what.dropLast(1).joinToString(", ") + " and " + what.last()
        }
        // Only the word itself clears: no tap by mistake can.
        var typed by remember { mutableStateOf("") }
        val right = typed.trim().equals("clear", ignoreCase = true)
        val focus = remember { androidx.compose.ui.focus.FocusRequester() }
        LaunchedEffect(Unit) { runCatching { focus.requestFocus() } }
        AlertDialog(
            onDismissRequest = { sure = false },
            containerColor = p.card,
            title = { Text("Type \u201Cclear\u201D to confirm", color = p.text) },
            text = {
                Column {
                    Text("Your $list will be deleted. This can't be undone." + if (cookies) " You'll be signed out of sites." else "", color = p.mute)
                    Spacer(Modifier.height(16.dp))
                    SettingsField(typed, "clear", focus, onDone = { if (right) clear() }) { typed = it.take(20) }
                }
            },
            confirmButton = {
                TextButton(onClick = { clear() }, enabled = right) { Text("Clear", color = if (right) p.danger else p.faint) }
            },
            dismissButton = { TextButton({ sure = false }) { Text("Cancel", color = p.text) } },
        )
        return
    }
    AlertDialog(
        onDismissRequest = onDone,
        containerColor = p.card,
        title = { Text("Clear browsing data", color = p.text) },
        text = {
            Column {
                Check("History", hist) { hist = it }
                Check("Cookies and site data (signs you out)", cookies) { cookies = it }
                Check("Cached images and files", cache) { cache = it }
                Check("Downloads list (files stay)", downloads) { downloads = it }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { sure = true },
                enabled = hist || cookies || cache || downloads,
            ) { Text("Clear", color = if (hist || cookies || cache || downloads) p.danger else p.faint) }
        },
        dismissButton = { TextButton(onDone) { Text("Cancel", color = p.text) } },
    )
}

@Composable
private fun Check(label: String, on: Boolean, onChange: (Boolean) -> Unit) {
    val p = LocalPalette.current
    Row(
        Modifier.fillMaxWidth().clickable { onChange(!on) }.padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Checkbox(on, onChange, colors = CheckboxDefaults.colors(checkedColor = p.accent))
        Text(label, color = p.text, fontSize = 14.sp)
    }
}

/**
 * Release notes are Markdown: shown here without its marks. **Bold** turns bold, "- " lines get
 * a bullet, `code` loses its backticks and [links](…) keep only their text.
 */
private fun notesText(md: String): androidx.compose.ui.text.AnnotatedString =
    androidx.compose.ui.text.buildAnnotatedString {
        val lines = md.lines().dropWhile { it.isBlank() }
        lines.forEachIndexed { i, raw ->
            var line = raw.trimEnd()
            if (line.startsWith("#")) line = "**" + line.trimStart('#').trim() + "**"
            if (line.startsWith("- ") || line.startsWith("* ")) line = "•  " + line.drop(2)
            line = line.replace(Regex("\\[([^\\]]+)]\\([^)]*\\)"), "$1").replace("`", "")
            // Bold between pairs of **.
            val parts = line.split("**")
            parts.forEachIndexed { j, part ->
                if (j % 2 == 1 && j < parts.size - 1) {
                    withStyle(androidx.compose.ui.text.SpanStyle(fontWeight = FontWeight.SemiBold)) { append(part) }
                } else {
                    append(if (j % 2 == 1) "**$part" else part)
                }
            }
            if (i < lines.size - 1) append('\n')
        }
    }

/** Settings › Appearance › Accent colour: the default blue, one of a few colours, or any colour. */
@Composable
private fun AccentSettings() {
    val p = LocalPalette.current
    var accent by remember { mutableStateOf(Browser.prefs.accent) }
    var custom by remember { mutableStateOf(false) }
    fun pick(c: Int) {
        accent = c
        Browser.prefs.accent = c
        AppAccent.color = c
    }
    GroupTitle("Accent colour")
    Group {
        Row(
            Modifier
                .fillMaxWidth()
                .background(p.field)
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.Top,
        ) {
            val defaultBlue = if (p.dark) DarkPalette.accent else LightPalette.accent
            Swatch(defaultBlue, selected = accent == 0, label = "Default") { pick(0) }
            AccentChoices.forEach { c ->
                Swatch(accentTone(c, p.dark), selected = accent == c, label = null) { pick(c) }
            }
            val own = accent != 0 && accent !in AccentChoices
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .border(if (own) 2.5.dp else 1.dp, if (own) p.accent else p.line, CircleShape)
                        .padding(if (own) 4.dp else 0.dp)
                        .clip(CircleShape)
                        .background(
                            if (own) {
                                androidx.compose.ui.graphics.SolidColor(p.accent)
                            } else {
                                androidx.compose.ui.graphics.Brush.sweepGradient(RAINBOW)
                            },
                        )
                        .clickable { custom = true },
                )
                Spacer(Modifier.height(4.dp))
                Text("Custom", color = p.faint, fontSize = 11.sp)
            }
        }
    }
    Hint("Buttons, switches and links in SonderWeb's own screens. Private tabs keep their purple.")
    if (custom) {
        AccentDialog(if (accent == 0) LightPalette.accent.toArgbInt() else accent, onDismiss = { custom = false }) {
            custom = false
            pick(it)
        }
    }
}

internal val RAINBOW = listOf(0xFFFF0000, 0xFFFFFF00, 0xFF00FF00, 0xFF00FFFF, 0xFF0000FF, 0xFFFF00FF, 0xFFFF0000)
    .map { Color(it.toInt()) }

private fun Color.toArgbInt(): Int = android.graphics.Color.argb(
    (alpha * 255).roundToInt(),
    (red * 255).roundToInt(),
    (green * 255).roundToInt(),
    (blue * 255).roundToInt(),
)

/** Any colour: a hue slider, a strength slider and a hex field, with the colour shown as it will look. */
@Composable
private fun AccentDialog(start: Int, onDismiss: () -> Unit, onChosen: (Int) -> Unit) {
    val p = LocalPalette.current
    val startHsl = remember {
        FloatArray(3).also { androidx.core.graphics.ColorUtils.colorToHSL(start, it) }
    }
    var hue by remember { mutableStateOf(startHsl[0]) }
    var strength by remember { mutableStateOf(startHsl[1].coerceIn(0f, 1f)) }
    var light by remember { mutableStateOf(startHsl[2].coerceIn(0.15f, 0.85f)) }
    fun current(): Int = androidx.core.graphics.ColorUtils.HSLToColor(floatArrayOf(hue, strength, light))
    var text by remember { mutableStateOf("#%06X".format(start and 0xFFFFFF)) }
    val seed = current()
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = p.card,
        title = { Text("Accent colour", color = p.text) },
        text = {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(44.dp).clip(CircleShape).background(accentTone(seed, p.dark)))
                    Spacer(Modifier.width(14.dp))
                    Box(
                        Modifier
                            .clip(RoundedCornerShape(50))
                            .background(accentTone(seed, p.dark))
                            .padding(horizontal = 18.dp, vertical = 8.dp),
                    ) {
                        Text("Button", color = p.copy(accent = accentTone(seed, p.dark)).onAccent, fontSize = 14.sp)
                    }
                }
                Spacer(Modifier.height(16.dp))
                Text("Colour", color = p.mute, fontSize = 13.sp)
                Box(contentAlignment = Alignment.Center) {
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp)
                            .height(6.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(androidx.compose.ui.graphics.Brush.horizontalGradient(RAINBOW)),
                    )
                    Slider(
                        value = hue,
                        onValueChange = {
                            hue = it
                            text = "#%06X".format(current() and 0xFFFFFF)
                        },
                        valueRange = 0f..360f,
                        colors = SliderDefaults.colors(
                            thumbColor = Color(seed),
                            activeTrackColor = Color.Transparent,
                            inactiveTrackColor = Color.Transparent,
                        ),
                    )
                }
                Text("Strength", color = p.mute, fontSize = 13.sp)
                Slider(
                    value = strength,
                    onValueChange = {
                        strength = it
                        text = "#%06X".format(current() and 0xFFFFFF)
                    },
                    valueRange = 0f..1f,
                    colors = SliderDefaults.colors(thumbColor = Color(seed), activeTrackColor = Color(seed), inactiveTrackColor = p.line),
                )
                Spacer(Modifier.height(4.dp))
                SettingsField(text, "#RRGGBB") { v ->
                    text = v
                    val t = v.trim().removePrefix("#")
                    if (t.matches(Regex("[0-9a-fA-F]{6}"))) {
                        val hsl = FloatArray(3)
                        androidx.core.graphics.ColorUtils.colorToHSL(t.toInt(16) or 0xFF000000.toInt(), hsl)
                        hue = hsl[0]
                        strength = hsl[1]
                        light = hsl[2].coerceIn(0.15f, 0.85f)
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text("Made a little lighter in the dark theme and deeper in the light one, so it stays easy to read.", color = p.faint, fontSize = 12.sp)
            }
        },
        confirmButton = { TextButton({ onChosen(current()) }) { Text("Use", color = p.accent) } },
        dismissButton = { TextButton(onDismiss) { Text("Cancel", color = p.text) } },
    )
}
