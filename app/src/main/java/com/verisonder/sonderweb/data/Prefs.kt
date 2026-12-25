package com.verisonder.sonderweb.data

import android.content.Context
import com.verisonder.sonderweb.core.SearchEngine
import com.verisonder.sonderweb.core.SearchEngines
import org.json.JSONArray
import org.json.JSONObject

class Prefs(context: Context) {
    private val sp = context.getSharedPreferences("sonderweb", Context.MODE_PRIVATE)

    /**
     * The profile whose open tabs and start page shortcuts are read and written ("" = the first
     * profile, which keeps the plain keys it always had). Set by [com.verisonder.sonderweb.data.Profiles].
     */
    var scope = ""

    /** A key of the profile in use, when that kind of thing is kept separate per profile. */
    private fun k(key: String, separate: Boolean) = if (scope.isEmpty() || !separate) key else "$key@$scope"
    private fun t(key: String) = k(key, splitTabs)

    // What each profile keeps to itself (the same for all profiles). Sign-ins always are.
    var splitTabs: Boolean
        get() = sp.getBoolean("split_tabs", true)
        set(v) = sp.edit().putBoolean("split_tabs", v).apply()
    var splitHistory: Boolean
        get() = sp.getBoolean("split_history", true)
        set(v) = sp.edit().putBoolean("split_history", v).apply()
    var splitBookmarks: Boolean
        get() = sp.getBoolean("split_bookmarks", true)
        set(v) = sp.edit().putBoolean("split_bookmarks", v).apply()
    var splitShortcuts: Boolean
        get() = sp.getBoolean("split_shortcuts", true)
        set(v) = sp.edit().putBoolean("split_shortcuts", v).apply()

    /** Which profile each saved tab belongs to (shared tabs keep their own profile), in the order of [savedTabs]. */
    var savedTabProfiles: List<String>
        get() {
            val raw = sp.getString(t("tab_profiles"), null) ?: return emptyList()
            return runCatching {
                val a = JSONArray(raw)
                List(a.length()) { a.optString(it) }
            }.getOrDefault(emptyList())
        }
        set(v) = sp.edit().putString(t("tab_profiles"), JSONArray(v).toString()).apply()

    /** The open tabs saved for another profile (to keep their pictures). */
    fun savedTabsOf(profile: String): List<String> {
        val raw = sp.getString(if (profile.isEmpty()) "tabs" else "tabs@$profile", null) ?: return emptyList()
        return runCatching {
            val a = JSONArray(raw)
            List(a.length()) { a.getString(it) }
        }.getOrDefault(emptyList())
    }

    /** A deleted profile's open tabs and shortcuts. */
    fun forgetProfile(profile: String) {
        if (profile.isEmpty()) return
        val e = sp.edit()
        listOf("tabs", "tab_titles", "tab_colors", "tab_used", "tab_index", "tab_profiles", "shortcuts", "collections").forEach { e.remove("$it@$profile") }
        e.apply()
    }

    /** Profiles are turned on (off: SonderWeb as it always was, one profile). */
    var profilesOn: Boolean
        get() = sp.getBoolean("profiles_on", false)
        set(v) = sp.edit().putBoolean("profiles_on", v).apply()

    /** A profile without a picture of its own shows its Google account's picture. */
    var profileGooglePictures: Boolean
        get() = sp.getBoolean("profile_google_pictures", true)
        set(v) = sp.edit().putBoolean("profile_google_pictures", v).apply()

    /** The profiles (JSON) and which one is in use. */
    var profiles: String?
        get() = sp.getString("profiles", null)
        set(v) = sp.edit().putString("profiles", v).apply()

    var profile: String
        get() = sp.getString("profile", "") ?: ""
        set(v) = sp.edit().putString("profile", v).apply()

    var searchEngineId: String
        get() = sp.getString("engine", SearchEngines.DEFAULT_ID) ?: SearchEngines.DEFAULT_ID
        set(v) = sp.edit().putString("engine", v).apply()

    var customSearch: String
        get() = sp.getString("engine_custom", "") ?: ""
        set(v) = sp.edit().putString("engine_custom", v).apply()

    fun engine(): SearchEngine = SearchEngines.resolve(searchEngineId, customSearch)

    /** Firefox tracking protection on top of uBlock Origin: false = standard (default; strict breaks Cloudflare checks), true = strict. */
    var strictTracking: Boolean
        get() = sp.getBoolean("strict", false)
        set(v) = sp.edit().putBoolean("strict", v).apply()

    /** Extensions already given the sites they asked for (done once, so your own later choice stands). */
    var extensionsSetUp: Set<String>
        get() = sp.getStringSet("ext_setup", emptySet()) ?: emptySet()
        set(v) = sp.edit().putStringSet("ext_setup", v).apply()

    /** DuckDuckGo restyled to look like the browser (a small built-in extension). */
    var cleanDdg: Boolean
        get() = sp.getBoolean("clean_ddg", true)
        set(v) = sp.edit().putBoolean("clean_ddg", v).apply()

    /** The engine may connect ahead right now (see SearchReady): put back if the app closed meanwhile. */
    var connectingAhead: Boolean
        get() = sp.getBoolean("connecting_ahead", false)
        set(v) = sp.edit().putBoolean("connecting_ahead", v).apply()

    var httpsOnly: Boolean
        get() = sp.getBoolean("https_only", true)
        set(v) = sp.edit().putBoolean("https_only", v).apply()

    /** Sites get slightly altered device details (screen, fonts, canvas...) so they can't recognise you. */
    var blockFingerprinting: Boolean
        get() = sp.getBoolean("fingerprinting", true)
        set(v) = sp.edit().putBoolean("fingerprinting", v).apply()

    /** Encrypted DNS: 0 off (the phone's own DNS, e.g. a VPN's blocker), 1 Quad9, 2 Mullvad, 3 Cloudflare.
     *  Quad9 unless you chose otherwise: some networks' DNS breaks sites (Cloudflare's checks). */
    var secureDns: Int
        get() = sp.getInt("secure_dns", 1)
        set(v) = sp.edit().putInt("secure_dns", v).apply()

    /** Private tabs: ask for your fingerprint / screen lock after you've left the app. */
    var privateLock: Boolean
        get() = sp.getBoolean("private_lock", true)
        set(v) = sp.edit().putBoolean("private_lock", v).apply()

    /** Private tabs: close them all as soon as you leave the app. */
    var privateCloseOnLeave: Boolean
        get() = sp.getBoolean("private_close", false)
        set(v) = sp.edit().putBoolean("private_close", v).apply()

    /** Private tabs: allow screenshots and the preview in recent apps. Off: blocked. */
    var privateScreenshots: Boolean
        get() = sp.getBoolean("private_screens", false)
        set(v) = sp.edit().putBoolean("private_screens", v).apply()

    var saveHistory: Boolean
        get() = sp.getBoolean("history", true)
        set(v) = sp.edit().putBoolean("history", v).apply()

    /** Shields: local IP addresses kept out of WebRTC, real pages instead of AMP copies, tracking redirects skipped. */
    var shieldWebrtc: Boolean
        get() = sp.getBoolean("shield_webrtc", true)
        set(v) = sp.edit().putBoolean("shield_webrtc", v).apply()

    var shieldAmp: Boolean
        get() = sp.getBoolean("shield_amp", true)
        set(v) = sp.edit().putBoolean("shield_amp", v).apply()

    var shieldDebounce: Boolean
        get() = sp.getBoolean("shield_debounce", true)
        set(v) = sp.edit().putBoolean("shield_debounce", v).apply()

    /** The language pages were last translated into (empty: the phone's). */
    var translateTo: String
        get() = sp.getString("translate_to", "") ?: ""
        set(v) = sp.edit().putString("translate_to", v).apply()

    /** Leave the app while a video plays: it keeps playing in a small window. */
    var pip: Boolean
        get() = sp.getBoolean("pip", true)
        set(v) = sp.edit().putBoolean("pip", v).apply()

    var restoreTabs: Boolean
        get() = sp.getBoolean("restore_tabs", true)
        set(v) = sp.edit().putBoolean("restore_tabs", v).apply()

    /** What opening the app shows: 0 = the last site, 1 = the start page, 2 = the start page
     *  once you've been away longer than [startPageAfter]. */
    var openOnLaunch: Int
        get() = sp.getInt("open_on_launch", 0)
        set(v) = sp.edit().putInt("open_on_launch", v).apply()

    /** Minutes away before the start page shows (with [openOnLaunch] = 2). */
    var startPageAfter: Int
        get() = sp.getInt("start_page_after", 60)
        set(v) = sp.edit().putInt("start_page_after", v).apply()

    /** Android 13+ asked once (on the first download) whether notifications may show. */
    var askedNotifications: Boolean
        get() = sp.getBoolean("asked_notifications", false)
        set(v) = sp.edit().putBoolean("asked_notifications", v).apply()

    /** When you last left the app (milliseconds since 1970). */
    var leftAt: Long
        get() = sp.getLong("left_at", 0L)
        set(v) = sp.edit().putLong("left_at", v).apply()

    /** Address bar at the top (like Chromium) or at the bottom (the default). */
    var barOnTop: Boolean
        get() = sp.getBoolean("bar_top", false)
        set(v) = sp.edit().putBoolean("bar_top", v).apply()

    /** Floating rounded bar (true) or docked to the screen edge (false). */
    var barFloating: Boolean
        get() = sp.getBoolean("bar_floating", true)
        set(v) = sp.edit().putBoolean("bar_floating", v).apply()

    /** How the address bar gets out of the way: 0 = always shown, 1 = slides away while
     *  scrolling, 2 = shrinks into a small button you tap to bring it back. */
    var barHide: Int
        get() = sp.getInt("bar_hide", 1)
        set(v) = sp.edit().putInt("bar_hide", v).apply()

    /** Where the small bar button sits: 0 top left, 1 top right, 2 bottom left, 3 bottom right.
     *  -1 = the right corner on the bar's side (until you drag it somewhere). */
    var buttonCorner: Int
        get() = sp.getInt("button_corner", -1)
        set(v) = sp.edit().putInt("button_corner", v).apply()

    /** Advanced: the small button sits at a free spot ([buttonX], [buttonY]) instead of a corner. */
    var buttonFree: Boolean
        get() = sp.getBoolean("button_free", false)
        set(v) = sp.edit().putBoolean("button_free", v).apply()

    /** Free spot of the small button, 0 = left / top edge, 1 = right / bottom edge. */
    var buttonX: Float
        get() = sp.getFloat("button_x", 1f)
        set(v) = sp.edit().putFloat("button_x", v.coerceIn(0f, 1f)).apply()
    var buttonY: Float
        get() = sp.getFloat("button_y", 1f)
        set(v) = sp.edit().putFloat("button_y", v.coerceIn(0f, 1f)).apply()

    /** Size of the address bar, in percent of normal (everything in it grows or shrinks together). */
    var barSize: Int
        get() = sp.getInt("bar_size", 100)
        set(v) = sp.edit().putInt("bar_size", v).apply()

    /** Diameter of the small bar button, in dp. */
    var buttonSize: Int
        get() = sp.getInt("button_size", 46)
        set(v) = sp.edit().putInt("button_size", v).apply()

    /** The phone's status bar (time, battery) at the top. On by default, hidden while scrolling. */
    var showStatusBar: Boolean
        get() = sp.getBoolean("status_bar", true)
        set(v) = sp.edit().putBoolean("status_bar", v).apply()

    /** With the status bar on: show it only at the top of a page (and on the start page). */
    var statusBarDynamic: Boolean
        get() = sp.getBoolean("status_bar_dynamic", true)
        set(v) = sp.edit().putBoolean("status_bar_dynamic", v).apply()

    /** Start page background colour (ARGB); 0 = the theme's own. */
    var startBgColor: Int
        get() = sp.getInt("start_bg_color", 0)
        set(v) = sp.edit().putInt("start_bg_color", v).apply()

    /** A wallpaper you chose is shown on the start page. */
    var startWallpaper: Boolean
        get() = sp.getBoolean("start_wallpaper", false)
        set(v) = sp.edit().putBoolean("start_wallpaper", v).apply()

    /** How much the wallpaper is darkened (percent), so the text on it stays readable. */
    var startDim: Int
        get() = sp.getInt("start_dim", 30)
        set(v) = sp.edit().putInt("start_dim", v).apply()

    /** How far above their usual place the greeting, weather, search box and shortcuts sit (dp; negative = lower). */
    var restLift: Int
        get() = sp.getInt("rest_lift", 50)
        set(v) = sp.edit().putInt("rest_lift", v).apply()

    /** How far above its usual place the time and date sit on the start page (dp; negative = lower). */
    var clockLift: Int
        get() = sp.getInt("clock_lift", 45)
        set(v) = sp.edit().putInt("clock_lift", v).apply()

    var showClock: Boolean
        get() = sp.getBoolean("show_clock", true)
        set(v) = sp.edit().putBoolean("show_clock", v).apply()

    /** The + after the start page shortcuts, to add one. */
    var showAddShortcut: Boolean
        get() = sp.getBoolean("shortcut_add", true)
        set(v) = sp.edit().putBoolean("shortcut_add", v).apply()

    /** Names under the start page shortcuts. */
    var showShortcutNames: Boolean
        get() = sp.getBoolean("shortcut_names", true)
        set(v) = sp.edit().putBoolean("shortcut_names", v).apply()

    var showGreeting: Boolean
        get() = sp.getBoolean("show_greeting", true)
        set(v) = sp.edit().putBoolean("show_greeting", v).apply()

    /** The start page shortcuts (and their +). */
    var showShortcuts: Boolean
        get() = sp.getBoolean("shortcuts_on", true)
        set(v) = sp.edit().putBoolean("shortcuts_on", v).apply()

    /** The (+) at the bottom of the start page that opens the search. */
    var showSearchButton: Boolean
        get() = sp.getBoolean("search_button", true)
        set(v) = sp.edit().putBoolean("search_button", v).apply()

    /** The search field on the start page (under the clock). */
    /** Your own picture behind a theme's start page: the theme's id to the picture's name in
     *  [ThemeFiles]. A theme that isn't in here shows its own. */
    var themeWallpapers: Map<String, String>
        get() = runCatching {
            val o = org.json.JSONObject(sp.getString("theme_wallpapers", "") ?: "")
            o.keys().asSequence().associateWith { o.getString(it) }
        }.getOrDefault(emptyMap())
        set(v) = sp.edit().putString("theme_wallpapers", org.json.JSONObject(v).toString()).apply()

    /** How much of the theme's page colour lies over that picture, in percent. */
    var themeVeil: Int
        get() = sp.getInt("theme_veil", 32)
        set(v) = sp.edit().putInt("theme_veil", v).apply()

    /** With a theme: the page you were on last, on the start page (for themes that have it). */
    var themeRecent: Boolean
        get() = sp.getBoolean("theme_recent", true)
        set(v) = sp.edit().putBoolean("theme_recent", v).apply()

    /** With a theme: what's drawn behind the start page may move (dots, the circle). */
    var themeMoves: Boolean
        get() = sp.getBoolean("theme_moves", true)
        set(v) = sp.edit().putBoolean("theme_moves", v).apply()

    /** The round button a theme's bar folds into: its corner, numbered like [buttonCorner].
     *  -1 = the corner the theme gives it (until you drag it somewhere). */
    var foldCorner: Int
        get() = sp.getInt("fold_corner", -1)
        set(v) = sp.edit().putInt("fold_corner", v).apply()

    var showSearchField: Boolean
        get() = sp.getBoolean("search_field", true)
        set(v) = sp.edit().putBoolean("search_field", v).apply()

    /** The start page time's font ("" SonderWeb's own; see ClockFonts). */
    var clockFont: String
        get() = sp.getString("clock_font", "") ?: ""
        set(v) = sp.edit().putString("clock_font", v).apply()

    /** The floating video window's width (dp), as you last pinched it. */
    var miniWidth: Float
        get() = sp.getFloat("mini_width", 200f)
        set(v) = sp.edit().putFloat("mini_width", v).apply()

    /** The phone's time and battery (status bar) over the start page. Off by default: hidden there only. */
    var startStatusBar: Boolean
        get() = sp.getBoolean("start_status", false)
        set(v) = sp.edit().putBoolean("start_status", v).apply()

    /** The ⋮ menu grouped like Firefox's (rounded groups, History · Downloads · Bookmarks · Extensions side by side). */
    var menuGrid: Boolean
        get() = sp.getBoolean("menu_grid", false)
        set(v) = sp.edit().putBoolean("menu_grid", v).apply()

    /** Bottom | Top in the ⋮ menu, under Settings: jump to the page's bottom or top. */
    var menuJump: Boolean
        get() = sp.getBoolean("menu_jump", false)
        set(v) = sp.edit().putBoolean("menu_jump", v).apply()

    /** Hold the address and let go without sliding onto the "+": the page's link is copied. */
    var holdToCopy: Boolean
        get() = sp.getBoolean("hold_copy", false)
        set(v) = sp.edit().putBoolean("hold_copy", v).apply()

    /** Swipe the bottom bar up to open the tab list (instead of putting the bar away). */
    var swipeUpTabs: Boolean
        get() = sp.getBoolean("swipe_tabs", false)
        set(v) = sp.edit().putBoolean("swipe_tabs", v).apply()

    /** Hide while scrolling: the status bar comes back on a small scroll up, not only at the top. */
    var statusOnScrollUp: Boolean
        get() = sp.getBoolean("status_scroll_up", false)
        set(v) = sp.edit().putBoolean("status_scroll_up", v).apply()

    /** The tab list as a list of rows instead of the grid of cards. */
    var tabsAsList: Boolean
        get() = sp.getBoolean("tabs_list", false)
        set(v) = sp.edit().putBoolean("tabs_list", v).apply()

    /** With only a few tabs, they sit at the bottom of the tab list (near the thumb). */
    var tabsAtBottom: Boolean
        get() = sp.getBoolean("tabs_bottom", false)
        set(v) = sp.edit().putBoolean("tabs_bottom", v).apply()

    /** A grid / list switch at the top of the tab list, beside Tabs · Private. */
    var tabsLayoutSwitch: Boolean
        get() = sp.getBoolean("tabs_switch", false)
        set(v) = sp.edit().putBoolean("tabs_switch", v).apply()

    /** The tab list closes with an × instead of Done. */
    var tabsCloseX: Boolean
        get() = sp.getBoolean("tabs_close_x", false)
        set(v) = sp.edit().putBoolean("tabs_close_x", v).apply()

    // Settings › Start page › Advanced: more rows on the start page, under the shortcuts.
    var sectionCollections: Boolean
        get() = sp.getBoolean("start_collections", false)
        set(v) = sp.edit().putBoolean("start_collections", v).apply()

    var sectionBookmarks: Boolean
        get() = sp.getBoolean("start_bookmarks", false)
        set(v) = sp.edit().putBoolean("start_bookmarks", v).apply()

    var sectionMostVisited: Boolean
        get() = sp.getBoolean("start_most", false)
        set(v) = sp.edit().putBoolean("start_most", v).apply()

    var sectionRecent: Boolean
        get() = sp.getBoolean("start_recent", false)
        set(v) = sp.edit().putBoolean("start_recent", v).apply()

    var sectionClosed: Boolean
        get() = sp.getBoolean("start_closed", false)
        set(v) = sp.edit().putBoolean("start_closed", v).apply()

    /** Inactive tabs are closed after this many days of being inactive (0: never). */
    var inactiveCloseDays: Int
        get() = sp.getInt("inactive_close", 3)
        set(v) = sp.edit().putInt("inactive_close", v).apply()

    /** Exit at the end of the menu (closes the app; tabs are kept). */
    var menuExit: Boolean
        get() = sp.getBoolean("menu_exit", false)
        set(v) = sp.edit().putBoolean("menu_exit", v).apply()

    /** Search suggestions: your latest sites before you type, then history and bookmarks. */
    var suggestRecent: Boolean
        get() = sp.getBoolean("suggest_recent", true)
        set(v) = sp.edit().putBoolean("suggest_recent", v).apply()

    var suggestHistory: Boolean
        get() = sp.getBoolean("suggest_history", true)
        set(v) = sp.edit().putBoolean("suggest_history", v).apply()

    var suggestBookmarks: Boolean
        get() = sp.getBoolean("suggest_bookmarks", true)
        set(v) = sp.edit().putBoolean("suggest_bookmarks", v).apply()

    /** You've been on Settings › Appearance since it has themes: no star on its button any more. */
    var sawAppearance: Boolean
        get() = sp.getBoolean("saw_appearance", false)
        set(v) = sp.edit().putBoolean("saw_appearance", v).apply()

    /** The version you had when you were last shown what's new ("" = never). */
    var newsSeen: String
        get() = sp.getString("news_seen", "") ?: ""
        set(v) = sp.edit().putString("news_seen", v).apply()

    /** Settings › About: new versions are fetched and put in by themselves (on Wi-Fi). */
    var autoUpdate: Boolean
        get() = sp.getBoolean("auto_update", true)
        set(v) = sp.edit().putBoolean("auto_update", v).apply()

    /** The same on mobile data. */
    var autoUpdateMobile: Boolean
        get() = sp.getBoolean("auto_update_mobile", false)
        set(v) = sp.edit().putBoolean("auto_update_mobile", v).apply()

    /** 0 = follow the system, 1 = light, 2 = dark. (3, OLED in 5.6.2, now reads as dark + [pureBlack].) */
    var theme: Int
        get() = sp.getInt("theme", 0).let { if (it == 3) 2 else it }
        set(v) = sp.edit().putInt("theme", v).apply()

    /** Whenever SonderWeb is dark (chosen, or the phone's dark mode): pure black (OLED). */
    var pureBlack: Boolean
        get() = sp.getBoolean("pure_black", sp.getInt("theme", 0) == 3)
        set(v) = sp.edit().putBoolean("pure_black", v).apply()

    /** Settings › Appearance › Font: the phone's own font in the app's screens instead of Inter. */
    var phoneFont: Boolean
        get() = sp.getBoolean("phone_font", false)
        set(v) = sp.edit().putBoolean("phone_font", v).apply()

    /** Settings › Appearance › Accent colour: 0 = the default blue, else the colour picked (ARGB). */
    var accent: Int
        get() = sp.getInt("accent", 0)
        set(v) = sp.edit().putInt("accent", v).apply()

    /** Swipes and long presses a theme switched on (they go off again with it). */
    var lookSwitched: Set<String>
        get() = sp.getStringSet("look_switched", emptySet())?.toSet() ?: emptySet()
        set(v) = sp.edit().putStringSet("look_switched", v).apply()

    /** Settings › Appearance: the themes in use and their parts; empty = SonderWeb's own look. */
    var look: String
        get() = sp.getString("look", "") ?: ""
        set(v) = sp.edit().putString("look", v).apply()

    /** The themes you made, as a JSON list. */
    /** The theme being made, until it's saved or dropped: Android may close the app in between. */
    var themeDraft: String
        get() = sp.getString("theme_draft", "") ?: ""
        set(v) = sp.edit().putString("theme_draft", v).apply()

    var myThemes: String
        get() = sp.getString("my_themes", "") ?: ""
        set(v) = sp.edit().putString("my_themes", v).apply()

    /** Links from other apps ask first: open in a normal or a private tab, or not at all. */
    var askOutsideLinks: Boolean
        get() = sp.getBoolean("ask_links", false)
        set(v) = sp.edit().putBoolean("ask_links", v).apply()

    /** Everything about the open tabs in one go (one write to the phone's storage instead of six). */
    fun saveOpenTabs(
        urls: List<String>,
        titles: List<String>,
        used: List<Long>,
        profiles: List<String>,
        colors: List<Pair<Int?, Int?>>,
        index: Int,
    ) {
        sp.edit()
            .putString(t("tabs"), JSONArray(urls).toString())
            .putString(t("tab_titles"), JSONArray(titles).toString())
            .putString(t("tab_used"), JSONArray(used).toString())
            .putString(t("tab_profiles"), JSONArray(profiles).toString())
            .putString(t("tab_colors"), colorsJson(colors))
            .putInt(t("tab_index"), index)
            .apply()
    }

    private fun colorsJson(v: List<Pair<Int?, Int?>>): String {
        val a = JSONArray()
        v.forEach { (top, bottom) ->
            a.put(JSONArray().put(top ?: JSONObject.NULL).put(bottom ?: JSONObject.NULL))
        }
        return a.toString()
    }

    /** Addresses of the normal (not private) tabs, to reopen next launch. */
    var savedTabs: List<String>
        get() {
            val raw = sp.getString(t("tabs"), null) ?: return emptyList()
            return runCatching {
                val a = JSONArray(raw)
                List(a.length()) { a.getString(it) }
            }.getOrDefault(emptyList())
        }
        set(v) = sp.edit().putString(t("tabs"), JSONArray(v).toString()).apply()

    /** Each saved tab's page title, in the order of [savedTabs]. */
    var savedTabTitles: List<String>
        get() {
            val raw = sp.getString(t("tab_titles"), null) ?: return emptyList()
            return runCatching {
                val a = JSONArray(raw)
                List(a.length()) { a.optString(it) }
            }.getOrDefault(emptyList())
        }
        set(v) = sp.edit().putString(t("tab_titles"), JSONArray(v).toString()).apply()

    /** Each saved tab's page colours (top, bottom; null = unknown), in the order of [savedTabs]. */
    var savedTabColors: List<Pair<Int?, Int?>>
        get() {
            val raw = sp.getString(t("tab_colors"), null) ?: return emptyList()
            return runCatching {
                val a = JSONArray(raw)
                List(a.length()) { i ->
                    val c = a.getJSONArray(i)
                    val top: Int? = if (c.isNull(0)) null else c.getInt(0)
                    val bottom: Int? = if (c.isNull(1)) null else c.getInt(1)
                    top to bottom
                }
            }.getOrDefault(emptyList())
        }
        set(v) = sp.edit().putString(t("tab_colors"), colorsJson(v)).apply()

    /** When each saved tab was last used (ms), in the order of [savedTabs]. */
    var savedTabUsed: List<Long>
        get() {
            val raw = sp.getString(t("tab_used"), null) ?: return emptyList()
            return runCatching {
                val a = JSONArray(raw)
                List(a.length()) { a.optLong(it) }
            }.getOrDefault(emptyList())
        }
        set(v) = sp.edit().putString(t("tab_used"), JSONArray(v).toString()).apply()

    var savedTabIndex: Int
        get() = sp.getInt(t("tab_index"), 0)
        set(v) = sp.edit().putInt(t("tab_index"), v).apply()

    // ---- Start page ----

    /** Shown in the greeting ("Good afternoon, <name>"). Empty = no name. */
    var userName: String
        get() = sp.getString("name", "") ?: ""
        set(v) = sp.edit().putString("name", v.trim()).apply()

    var weatherOn: Boolean
        get() = sp.getBoolean("weather", true)
        set(v) = sp.edit().putBoolean("weather", v).apply()

    /** The last weather reading, shown straight away on the next start until a new one comes in. */
    var lastWeather: String
        get() = sp.getString("last_weather", "") ?: ""
        set(v) = sp.edit().putString("last_weather", v).apply()

    var fahrenheit: Boolean
        get() = sp.getBoolean("fahrenheit", false)
        set(v) = sp.edit().putBoolean("fahrenheit", v).apply()

    /** The weather's place, picked in Settings. Null until one is chosen. */
    var place: Place?
        get() {
            val name = sp.getString("place_name", null) ?: return null
            return Place(name, sp.getFloat("place_lat", 0f).toDouble(), sp.getFloat("place_lon", 0f).toDouble())
        }
        set(v) {
            val e = sp.edit()
            if (v == null) {
                e.remove("place_name").remove("place_lat").remove("place_lon")
            } else {
                e.putString("place_name", v.name).putFloat("place_lat", v.lat.toFloat()).putFloat("place_lon", v.lon.toFloat())
            }
            e.apply()
        }

    /** Start page shortcuts. None until you add some. */
    var shortcuts: List<Shortcut>
        get() {
            val raw = sp.getString(k("shortcuts", splitShortcuts), null) ?: return defaultShortcuts
            return runCatching {
                val a = JSONArray(raw)
                List(a.length()) { i ->
                    val o = a.getJSONObject(i)
                    Shortcut(o.getString("u"), o.optString("t"))
                }
            }.getOrDefault(defaultShortcuts)
        }
        set(v) {
            val a = JSONArray()
            v.forEach { a.put(JSONObject().put("u", it.url).put("t", it.title)) }
            sp.edit().putString(k("shortcuts", splitShortcuts), a.toString()).apply()
        }

    /** Start page collections: your own named sets of sites (kept like the shortcuts). */
    var collections: List<SiteCollection>
        get() {
            val raw = sp.getString(k("collections", splitShortcuts), null) ?: return emptyList()
            return runCatching {
                val a = JSONArray(raw)
                List(a.length()) { i ->
                    val o = a.getJSONObject(i)
                    val sites = o.optJSONArray("s") ?: JSONArray()
                    SiteCollection(
                        o.getString("n"),
                        List(sites.length()) { j -> sites.getJSONObject(j).let { Shortcut(it.getString("u"), it.optString("t")) } },
                    )
                }
            }.getOrDefault(emptyList())
        }
        set(v) {
            val a = JSONArray()
            v.forEach { c ->
                val sites = JSONArray()
                c.sites.forEach { sites.put(JSONObject().put("u", it.url).put("t", it.title)) }
                a.put(JSONObject().put("n", c.name).put("s", sites))
            }
            sp.edit().putString(k("collections", splitShortcuts), a.toString()).apply()
        }

    /** Recently closed normal tabs (newest first), for the start page. */
    var closedTabs: List<ClosedTab>
        get() {
            val raw = sp.getString("closed_tabs", null) ?: return emptyList()
            return runCatching {
                val a = JSONArray(raw)
                List(a.length()) { i ->
                    val o = a.getJSONObject(i)
                    ClosedTab(o.getString("u"), o.optString("t"), o.optString("p"))
                }
            }.getOrDefault(emptyList())
        }
        set(v) {
            val a = JSONArray()
            v.forEach { a.put(JSONObject().put("u", it.url).put("t", it.title).put("p", it.profile)) }
            sp.edit().putString("closed_tabs", a.toString()).apply()
        }

    companion object {
        val defaultShortcuts = emptyList<Shortcut>()
    }
}

data class Place(val name: String, val lat: Double, val lon: Double)

data class Shortcut(val url: String, val title: String)

data class SiteCollection(val name: String, val sites: List<Shortcut>)

/** A closed normal tab kept for the start page: its address, title and profile. */
data class ClosedTab(val url: String, val title: String, val profile: String)
