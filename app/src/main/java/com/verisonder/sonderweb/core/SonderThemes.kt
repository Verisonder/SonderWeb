package com.verisonder.sonderweb.core

import com.verisonder.sonderweb.core.BarItem.ADDRESS
import com.verisonder.sonderweb.core.BarItem.BACK
import com.verisonder.sonderweb.core.BarItem.HOME
import com.verisonder.sonderweb.core.BarItem.MENU
import com.verisonder.sonderweb.core.BarItem.NEW_TAB
import com.verisonder.sonderweb.core.BarItem.RELOAD
import com.verisonder.sonderweb.core.BarItem.TABS

/** The official themes, by SondeR: always in the app, first on the themes page. */
object SonderThemes {
    const val AUTHOR = "SondeR"

    private fun rgb(v: Long) = (0xFF000000L or v).toInt()

    /** Everything at the thumb: one floating bar, a menu of square buttons that light up. */
    val Thumbline = ThemeSpec(
        id = "thumbline",
        name = "Thumbline",
        author = AUTHOR,
        about = "Everything within reach of your thumb.",
        colors = ThemeColors(
            dark = true, bg = rgb(0x0D1716), bar = rgb(0x16211F), field = rgb(0x0A1211), card = rgb(0x121D1B),
            line = rgb(0x33433F), text = rgb(0xE6EFEC), mute = rgb(0x8FA39D), accent = rgb(0xFFB980), onAccent = rgb(0x231508),
        ),
        surface = SurfaceSpec(corner = 24, border = 1, shade = Shade.NONE),
        font = ThemeFont.MANROPE,
        icons = ThemeIcons.LINE,
        strips = listOf(StripSpec(Edge.BOTTOM, listOf(listOf(ADDRESS, NEW_TAB, TABS, MENU)), floating = true, margin = 16, height = 62, corner = 24)),
        menu = MenuSpec(
            style = MenuStyle.SHEET,
            tiles = listOf(MenuItem.BOOKMARK, MenuItem.DESKTOP, MenuItem.START_PAGE, MenuItem.TRANSLATE, MenuItem.PRINT, MenuItem.FORWARD, MenuItem.RELOAD, MenuItem.SEND, MenuItem.SHRED, MenuItem.DOWNLOADS),
            rows = listOf(MenuItem.FIND, MenuItem.SHARE, MenuItem.PIP, MenuItem.PASSWORD, MenuItem.EXTENSIONS, MenuItem.SETTINGS),
        ),
        tabs = TabsSpec(TabsStyle.GRID, fromBottom = true, buttons = listOf(NEW_TAB, BarItem.HISTORY, BarItem.BOOKMARKS, BarItem.PRIVATE, TABS, MENU)),
        start = StartSpec(listOf(StartBlock.CLOCK, StartBlock.DATE, StartBlock.SITES), art = StartArt.WAVES, artColor = rgb(0x58A08A), sitesLow = true, icons = SiteLook.TINTED),
        settings = SettingsSpec(SettingsStyle.TILES, columns = 2, low = true),
        behavior = BehaviorSpec(swipeUpTabs = true, holdToCopy = true),
        other = OtherColors(
            ThemeColors(
                dark = false, bg = rgb(0xE9F1ED), bar = rgb(0xFAFDFB), field = rgb(0xDFEAE5), card = rgb(0xF3F8F5),
                line = rgb(0xB9CBC4), text = rgb(0x12211D), mute = rgb(0x4C6159), accent = rgb(0xB24F16), onAccent = rgb(0xFFFFFF),
            ),
            artColor = rgb(0x8FC4B2),
        ),
    )

    /** Thumbline with a see-through bar in two pieces. */
    val ThumblineGlass = Thumbline.copy(
        id = "thumbline-glass",
        name = "Thumbline Glass",
        about = "Thumbline with a glass bar in two pieces.",
        surface = SurfaceSpec(corner = 30, border = 1, shade = Shade.SOFT, fill = Fill.GLASS),
        icons = ThemeIcons.BOLD,
        start = Thumbline.start.copy(icons = SiteLook.MONO),
        strips = listOf(StripSpec(Edge.BOTTOM, listOf(listOf(BACK, ADDRESS, NEW_TAB), listOf(TABS, MENU)), floating = true, margin = 16, height = 60, corner = 30)),
    )

    /** A pixel console: the address on top, five big keys below. */
    val Cartridge = ThemeSpec(
        id = "cartridge",
        name = "Cartridge",
        author = AUTHOR,
        about = "Five big keys and a menu that fills the screen.",
        colors = ThemeColors(
            dark = false, bg = rgb(0xC7B6FF), bar = rgb(0xFF6F9F), field = rgb(0xFBF7FF), card = rgb(0xFBF7FF),
            line = rgb(0x1C1633), text = rgb(0x1C1633), mute = rgb(0x1C1633), accent = rgb(0x7FE8BD), onAccent = rgb(0x1C1633),
        ),
        surface = SurfaceSpec(corner = 0, border = 3, shade = Shade.HARD),
        font = ThemeFont.PIXEL,
        icons = ThemeIcons.PIXEL,
        strips = listOf(
            StripSpec(Edge.TOP, listOf(listOf(ADDRESS, RELOAD)), height = 58, corner = 0),
            StripSpec(Edge.BOTTOM, listOf(listOf(BACK, HOME, NEW_TAB, TABS, MENU)), color = StripColor.BG, height = 88, corner = 0, labels = true),
        ),
        menu = MenuSpec(
            style = MenuStyle.FULL,
            tiles = listOf(MenuItem.BOOKMARKS, MenuItem.HISTORY, MenuItem.DOWNLOADS, MenuItem.FIND, MenuItem.DESKTOP, MenuItem.PRINT, MenuItem.SHARE, MenuItem.NEW_PRIVATE, MenuItem.SHRED, MenuItem.TRANSLATE, MenuItem.EXTENSIONS, MenuItem.SETTINGS),
            rows = emptyList(),
            columns = 3,
            tileLabels = true,
        ),
        tabs = TabsSpec(TabsStyle.LIST),
        start = StartSpec(listOf(StartBlock.CLOCK, StartBlock.DATE, StartBlock.SITES, StartBlock.RECENT), clock = ClockStyle.WINDOW, art = StartArt.CHECKS, artColor = rgb(0xB9A5FB), icons = SiteLook.PIXEL),
        settings = SettingsSpec(SettingsStyle.TILES, columns = 3),
        search = SearchSpec(ResultStyle.OUTLINES, accentTitles = false),
        behavior = BehaviorSpec(holdToCopy = true, jumps = true),
        other = OtherColors(
            ThemeColors(
                dark = true, bg = rgb(0x1D1633), bar = rgb(0xA92A60), field = rgb(0x30264F), card = rgb(0x30264F),
                line = rgb(0xE6DCFF), text = rgb(0xF1EBFF), mute = rgb(0xF1EBFF), accent = rgb(0x7FE8BD), onAccent = rgb(0x1C1633),
            ),
            artColor = rgb(0x261D42),
        ),
    )

    /** No bar: a dock on the side, the address in a small pill, tabs stacked like cards. */
    val Sidecar = ThemeSpec(
        id = "sidecar",
        name = "Sidecar",
        author = AUTHOR,
        about = "A dock on the side instead of a bar.",
        colors = ThemeColors(
            dark = false, bg = rgb(0xDFEEFA), bar = rgb(0xFFFFFF), field = rgb(0xFFFFFF), card = rgb(0xFFFFFF),
            line = rgb(0xC3D6E6), text = rgb(0x10233A), mute = rgb(0x4A6078), accent = rgb(0xD93A22), onAccent = rgb(0xFFFFFF),
        ),
        surface = SurfaceSpec(corner = 34, border = 0, shade = Shade.SOFT),
        font = ThemeFont.BRICOLAGE,
        icons = ThemeIcons.BOLD,
        strips = listOf(
            StripSpec(Edge.RIGHT, listOf(listOf(NEW_TAB, TABS, BarItem.BOOKMARKS, MENU)), floating = true, margin = 10, height = 58, corner = 29, wrap = true),
            StripSpec(Edge.BOTTOM, listOf(listOf(ADDRESS)), color = StripColor.INK, floating = true, margin = 10, height = 52, corner = 26, wrap = true),
        ),
        menu = MenuSpec(
            style = MenuStyle.BUBBLES,
            rows = listOf(MenuItem.SETTINGS, MenuItem.EXTENSIONS, MenuItem.DOWNLOADS, MenuItem.HISTORY, MenuItem.PRINT, MenuItem.TRANSLATE, MenuItem.DESKTOP, MenuItem.FIND, MenuItem.SHARE),
        ),
        tabs = TabsSpec(TabsStyle.STACK),
        start = StartSpec(listOf(StartBlock.CLOCK, StartBlock.DATE, StartBlock.SITES), clock = ClockStyle.STACKED, sites = SitesStyle.WORDS, art = StartArt.DISC, artColor = rgb(0xFFFFFF), sitesLow = true, icons = SiteLook.TINTED),
        settings = SettingsSpec(SettingsStyle.WORDS, low = true),
        behavior = BehaviorSpec(swipeUpTabs = true, holdToCopy = true),
        other = OtherColors(
            ThemeColors(
                dark = true, bg = rgb(0x0D1A29), bar = rgb(0x1C3047), field = rgb(0x1C3047), card = rgb(0x1C3047),
                line = rgb(0x34506B), text = rgb(0xE4F0FB), mute = rgb(0x9BB2C8), accent = rgb(0xFF7D61), onAccent = rgb(0x2A0D05),
            ),
            artColor = rgb(0x16283B),
        ),
    )

    /** Black, white and one red: dot letters, round buttons, a grid of faint dots. */
    val Null = ThemeSpec(
        id = "null",
        name = "Null",
        author = AUTHOR,
        about = "Black, white, one red, and everything big in dots.",
        colors = ThemeColors(
            dark = true, bg = rgb(0x000000), bar = rgb(0x111111), field = rgb(0x1B1B1B), card = rgb(0x131313),
            line = rgb(0x333333), text = rgb(0xFFFFFF), mute = rgb(0xA0A0A0), accent = rgb(0xDE2A31), onAccent = rgb(0xFFFFFF),
            widget = rgb(0x1B1B1D),
        ),
        surface = SurfaceSpec(corner = 30, border = 1, shade = Shade.NONE),
        font = ThemeFont.DOTS,
        icons = ThemeIcons.LINE,
        strips = listOf(StripSpec(Edge.BOTTOM, listOf(listOf(TABS), listOf(ADDRESS), listOf(MENU)), floating = true, margin = 14, height = 58, corner = 29)),
        menu = MenuSpec(
            style = MenuStyle.FULL,
            tiles = listOf(MenuItem.NEW_TAB, MenuItem.NEW_PRIVATE, MenuItem.BOOKMARKS, MenuItem.HISTORY, MenuItem.DOWNLOADS, MenuItem.FIND, MenuItem.DESKTOP, MenuItem.TRANSLATE, MenuItem.SHARE, MenuItem.RELOAD, MenuItem.EXTENSIONS, MenuItem.SETTINGS),
            rows = emptyList(),
            columns = 2,
            tileLabels = true,
        ),
        tabs = TabsSpec(TabsStyle.GRID, buttons = listOf(NEW_TAB, TABS, BarItem.PRIVATE, BarItem.BOOKMARKS, BarItem.HISTORY)),
        start = StartSpec(listOf(StartBlock.CLOCK, StartBlock.DATE, StartBlock.SITES), clock = ClockStyle.WIDE, art = StartArt.DOTS, artColor = rgb(0x262626), sitesLow = true, icons = SiteLook.MONO),
        settings = SettingsSpec(SettingsStyle.WORDS, low = true),
        search = SearchSpec(ResultStyle.LINES, accentTitles = false),
        behavior = BehaviorSpec(swipeUpTabs = true, holdToCopy = true),
        other = OtherColors(
            ThemeColors(
                dark = false, bg = rgb(0xF1F1EF), bar = rgb(0xFFFFFF), field = rgb(0xE4E4E1), card = rgb(0xFFFFFF),
                line = rgb(0xCFCFCB), text = rgb(0x0B0B0B), mute = rgb(0x575757), accent = rgb(0xD81E26), onAccent = rgb(0xFFFFFF),
            ),
            artColor = rgb(0xD6D6D2),
        ),
    )

    /** Not one of the themes to pick: a plain one to start your own from. */
    val Plain = ThemeSpec(
        id = "plain",
        name = "Plain",
        author = AUTHOR,
        colors = ThemeColors(
            dark = false, bg = rgb(0xFFFFFF), bar = rgb(0xFFFFFF), field = rgb(0xF1F3F4), card = rgb(0xF1F3F4),
            line = rgb(0xDADCE0), text = rgb(0x202124), mute = rgb(0x5F6368), accent = rgb(0x1A73E8), onAccent = rgb(0xFFFFFF),
        ),
        surface = SurfaceSpec(corner = 24, border = 0, shade = Shade.SOFT),
        strips = listOf(StripSpec(Edge.BOTTOM, listOf(listOf(HOME, ADDRESS, TABS, MENU)), floating = true, margin = 14, height = 58, corner = 24)),
        menu = MenuSpec(rows = listOf(MenuItem.HISTORY, MenuItem.DOWNLOADS, MenuItem.BOOKMARKS, MenuItem.FIND, MenuItem.SHARE, MenuItem.TRANSLATE, MenuItem.EXTENSIONS, MenuItem.SETTINGS)),
        start = StartSpec(listOf(StartBlock.CLOCK, StartBlock.DATE, StartBlock.SITES), sitesLow = true),
        other = OtherColors(
            ThemeColors(
                dark = true, bg = rgb(0x202124), bar = rgb(0x292A2D), field = rgb(0x303134), card = rgb(0x303134),
                line = rgb(0x3C4043), text = rgb(0xE8EAED), mute = rgb(0xBDC1C6), accent = rgb(0x8AB4F8), onAccent = rgb(0x202124),
            ),
        ),
    )

    /** What a new theme can start from: a few that show what's possible, not all of them. */
    val starts = listOf(Plain, Thumbline, Sidecar, Cartridge)

    val all = listOf(Thumbline, ThumblineGlass, Cartridge, Sidecar, Null)

    /** [t] as this version of the app has it, if it's one of ours: updates change our themes too. */
    fun latest(t: ThemeSpec): ThemeSpec = all.firstOrNull { it.id == t.id && it.author == t.author } ?: t
}
