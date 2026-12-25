package com.verisonder.sonderweb.core

/**
 * A theme: only values that say how the browser looks and how its parts are arranged. Never code,
 * never an address to load. Without a theme the app draws its own look, as before.
 *
 * A theme from someone else goes through [safe] before it's used, so it can't hide the address,
 * the menu or Settings, make the address unreadable, or ask for sizes that break the screen. The
 * site lock isn't in here at all: the app always draws it, next to the address.
 */
data class ThemeSpec(
    val id: String,
    val name: String,
    val author: String,
    /** Whose idea it is, and where to see it (shown on the theme's page). */
    val credit: String = "",
    val link: String = "",
    val about: String = "",
    val colors: ThemeColors,
    val surface: SurfaceSpec = SurfaceSpec(),
    val font: ThemeFont = ThemeFont.INTER,
    val fontFile: String = "",
    val icons: ThemeIcons = ThemeIcons.SONDER,
    val strips: List<StripSpec>,
    val menu: MenuSpec = MenuSpec(),
    val tabs: TabsSpec = TabsSpec(),
    val start: StartSpec = StartSpec(),
    val settings: SettingsSpec = SettingsSpec(),
    val search: SearchSpec = SearchSpec(),
    val behavior: BehaviorSpec = BehaviorSpec(),
    /** Its colours the other way round: light for a dark theme, dark for a light one (see [shown]). */
    val other: OtherColors? = null,
) {
    /** The buttons beside the address each stand alone, as round ones. */
    val apart: Boolean get() = mainStrip.floating && mainStrip.pieces.any { it.size == 1 && BarItem.ADDRESS !in it }

    /** The theme in its [dark] or light colours, if it has both; else as it is. */
    fun shown(dark: Boolean): ThemeSpec {
        val o = other
        if (o == null || colors.dark == dark || o.colors.dark != dark) return this
        return copy(colors = o.colors, start = start.copy(artColor = o.artColor), other = OtherColors(colors, start.artColor))
    }

    /** The strip with the address: the bar that typing and Find in page open from. */
    val mainStrip: StripSpec get() = strips.first { s -> s.pieces.any { BarItem.ADDRESS in it } }

    /** A dock and an address pill meeting in a corner: swiped away, they fold into one round button there. */
    val folds: Boolean
        get() = mainStrip.wrap && mainStrip.floating && mainStrip.edge == Edge.BOTTOM &&
            strips.any { it.edge == Edge.LEFT || it.edge == Edge.RIGHT }
}

/** What can be taken from a theme on its own. A bar, menu, tab list and start page each bring their
 *  own shapes and icons. */
enum class ThemePart { COLORS, FONT, BAR, MENU, TABS, START, ICONS, SETTINGS, BEHAVIOR, WIDGET, SEARCH }

/** Long presses and swipes the theme is made for; false leaves yours as they are. */
data class BehaviorSpec(
    /** Swipe the bar up for the tab list. */
    val swipeUpTabs: Boolean = false,
    /** Hold the address and let go to copy the link. */
    val holdToCopy: Boolean = false,
    /** Bottom and Top of the page in the menu. */
    val jumps: Boolean = false,
) {
    val any: Boolean get() = swipeUpTabs || holdToCopy || jumps
}

/** A second set of colours, with the colour of the start page's drawing ([StartSpec.artColor]). */
data class OtherColors(val colors: ThemeColors, val artColor: Int = 0)

/** Colours as 0xAARRGGBB. */
data class ThemeColors(
    val dark: Boolean,
    val bg: Int,
    val bar: Int,
    val field: Int,
    val card: Int,
    val line: Int,
    val text: Int,
    val mute: Int,
    val accent: Int,
    val onAccent: Int,
    /** The home screen widget's own colour (0: the bar's). */
    val widget: Int = 0,
)

/** DOTS: big text in dot letters, the rest in plain ones. OWN: the one in [ThemeSpec.fontFile]. */
enum class ThemeFont { INTER, PHONE, MANROPE, PIXEL, BRICOLAGE, DOTS, OWN }
enum class ThemeIcons { SONDER, LINE, PIXEL, BOLD }
enum class Shade { NONE, SOFT, HARD }
enum class Fill { SOLID, GLASS }

/** What cards, buttons and fields are made of. Sizes in dp. */
data class SurfaceSpec(
    val corner: Int = 20,
    val border: Int = 0,
    val shade: Shade = Shade.SOFT,
    val fill: Fill = Fill.SOLID,
)

enum class Edge { TOP, BOTTOM, LEFT, RIGHT }

/** What a strip can hold. ADDRESS is the address field, with the site lock in it. */
enum class BarItem { ADDRESS, BACK, FORWARD, HOME, RELOAD, SEARCH, NEW_TAB, TABS, BOOKMARKS, HISTORY, PRIVATE, SHARE, TRANSLATE, MENU }

/** What a strip is painted with: the bar's colour, the background's, a card's, or the text's (with
 *  what's on it in the background's colour). */
enum class StripColor { BAR, BG, CARD, INK }

/** Buttons along one edge of the screen, in one or more pieces. */
data class StripSpec(
    val edge: Edge,
    val pieces: List<List<BarItem>>,
    val color: StripColor = StripColor.BAR,
    /** Touching the screen's edge, or floating [margin] dp away from it. */
    val floating: Boolean = false,
    val margin: Int = 12,
    val height: Int = 56,
    val corner: Int = 28,
    /** The name under each button. */
    val labels: Boolean = false,
    /** Only as wide as what's in it, instead of the whole edge. */
    val wrap: Boolean = false,
    val hideOnScroll: Boolean = true,
)

enum class MenuItem {
    FIND, SHARE, TRANSLATE, PRINT, BOOKMARK, BOOKMARKS, HISTORY, DOWNLOADS, DESKTOP, SHRED,
    EXTENSIONS, START_PAGE, PASSWORD, SEND, PIP, NEW_TAB, NEW_PRIVATE, FORWARD, RELOAD, SETTINGS,
}

enum class MenuStyle { CARD, SHEET, FULL, BUBBLES }

/** Square buttons first ([tiles], [columns] to a row), then a list ([rows]). */
data class MenuSpec(
    val style: MenuStyle = MenuStyle.CARD,
    val tiles: List<MenuItem> = emptyList(),
    val rows: List<MenuItem> = listOf(MenuItem.HISTORY, MenuItem.DOWNLOADS, MenuItem.BOOKMARKS, MenuItem.FIND, MenuItem.EXTENSIONS, MenuItem.SETTINGS),
    val columns: Int = 5,
    val tileLabels: Boolean = false,
)

enum class TabsStyle { GRID, LIST, STACK }

data class TabsSpec(
    val style: TabsStyle = TabsStyle.GRID,
    val columns: Int = 2,
    val fromBottom: Boolean = false,
    /** Buttons under the tabs; empty = the app's own row. */
    val buttons: List<BarItem> = emptyList(),
)

enum class StartBlock { CLOCK, DATE, SITES, SEARCH, RECENT }
/** WIDE: as wide as the screen, its colon in the accent colour. */
enum class ClockStyle { LINE, STACKED, WINDOW, WIDE }
enum class SitesStyle { TILES, WORDS }
/** PICTURE: the one in [StartSpec.picture]. SHAPES: the ones in [StartSpec.shapes]. */
enum class StartArt { NONE, WAVES, CHECKS, DISC, DOTS, PICTURE, SHAPES }

/** The icons of your sites. OWN: as each site has them. MONO: one colour, the text's, on the
 *  field's. TINTED: in the accent. PIXEL: as big square pixels. */
enum class SiteLook { OWN, MONO, TINTED, PIXEL }

/** A colour of the theme, by name: it follows from light to dark. */
enum class ThemeRole { PAGE, BAR, FIELD, CARD, LINE, TEXT, MUTE, ACCENT }

/**
 * A shape drawn behind the start page: the d of an SVG path (see [SvgPath]) on a screen of
 * [SvgPath.WIDE] by [SvgPath.HIGH]. Only lines and curves: an SVG file, with all that can be in
 * one, is never read.
 */
data class ShapeSpec(
    val path: String,
    val role: ThemeRole = ThemeRole.LINE,
    /** Instead of [role], one colour for light and dark (0: none). */
    val color: Int = 0,
    /** In percent. */
    val alpha: Int = 100,
    /** Only its outline, this wide in dp (0: filled). */
    val stroke: Int = 0,
)

/** Results on the search page. CARDS: each in a filled box. OUTLINES: in a drawn one. LINES: no
 *  boxes, only a thin line between them. */
enum class ResultStyle { CARDS, OUTLINES, LINES }

/** The search page (DuckDuckGo with SonderWeb's own look), in the theme's colours. */
data class SearchSpec(
    val results: ResultStyle = ResultStyle.CARDS,
    /** The names of the results in the accent colour, or as the rest of the text. */
    val accentTitles: Boolean = true,
)

data class StartSpec(
    val blocks: List<StartBlock> = listOf(StartBlock.CLOCK, StartBlock.DATE, StartBlock.SEARCH, StartBlock.SITES),
    val clock: ClockStyle = ClockStyle.LINE,
    val sites: SitesStyle = SitesStyle.TILES,
    val art: StartArt = StartArt.NONE,
    /** The colour the [art] is drawn in (0 = the theme's line colour). */
    val artColor: Int = 0,
    val picture: String = "",
    /** Your sites at the bottom, near the thumb, instead of under the clock. */
    val sitesLow: Boolean = false,
    val icons: SiteLook = SiteLook.OWN,
    val shapes: List<ShapeSpec> = emptyList(),
)

/** LIST: rows in cards, as the app has them. TILES: a square for each page. WORDS: their names, big. */
enum class SettingsStyle { LIST, TILES, WORDS }

data class SettingsSpec(
    val style: SettingsStyle = SettingsStyle.LIST,
    /** Tiles to a row; from three on they have short names. */
    val columns: Int = 2,
    /** Back and the search at the bottom, near the thumb. */
    val low: Boolean = false,
)

/** The WCAG contrast of two colours, 1 (the same) to 21 (black on white). */
fun contrast(a: Int, b: Int): Double {
    fun channel(c: Int): Double {
        val v = (c and 0xFF) / 255.0
        return if (v <= 0.03928) v / 12.92 else Math.pow((v + 0.055) / 1.055, 2.4)
    }
    fun light(c: Int) = 0.2126 * channel(c shr 16) + 0.7152 * channel(c shr 8) + 0.0722 * channel(c)
    val x = light(a)
    val y = light(b)
    return (maxOf(x, y) + 0.05) / (minOf(x, y) + 0.05)
}

private const val BLACK = 0xFF000000.toInt()
private const val WHITE = 0xFFFFFFFF.toInt()

/** [color] if it can be read on all of [on]; else black or white, whichever reads better. */
private fun readable(color: Int, on: List<Int>, least: Double): Int {
    fun worst(c: Int) = on.minOf { contrast(c, it) }
    if (worst(color) >= least) return color
    return if (worst(BLACK) >= worst(WHITE)) BLACK else WHITE
}

private fun solid(c: Int) = c or BLACK

/** Whether [name] can be a picture or font kept with a theme: only ever a name made by the app,
 *  never a way to another file. */
fun isThemeFile(name: String): Boolean = Regex("[0-9a-f]{40}\\.(jpg|ttf)").matches(name)

/** One line of plain text: no control or direction-changing characters. */
private fun plain(s: String, max: Int): String =
    s.filter { !it.isISOControl() && Character.getType(it) != Character.FORMAT.toInt() }.trim().take(max).trim()

private fun ThemeColors.safe(): ThemeColors {
    val c = this
    val bar = solid(c.bar)
    val field = solid(c.field)
    val card = solid(c.card)
    val bg = solid(c.bg)
    val widget = if (c.widget == 0) 0 else solid(c.widget)
    // What gets written on.
    val under = listOfNotNull(field, card, bg, bar, widget.takeIf { it != 0 })
    return c.copy(
        bg = bg,
        bar = bar,
        field = field,
        card = card,
        line = solid(c.line),
        // The address is written in this on the field: it has to stay readable.
        text = readable(solid(c.text), under, 4.5),
        mute = readable(solid(c.mute), under, 3.0),
        accent = solid(c.accent),
        onAccent = readable(solid(c.onAccent), listOf(solid(c.accent)), 4.5),
        widget = widget,
    )
}

/** Buttons there's room for beside the address, and on a strip without it. */
const val BESIDE_ADDRESS = 4
const val MOST_BUTTONS = 7
const val MOST_SHAPES = 24

/** What stays first when there are too many. */
private val NEEDED = listOf(BarItem.ADDRESS, BarItem.MENU, BarItem.TABS)

/** "SondeR" is for our own themes only, however it's spelled. */
private fun claimsToBeOurs(author: String): Boolean =
    author.lowercase().filter { it.isLetterOrDigit() }.let { it.startsWith("sonder") || it.startsWith("verisonder") }

/** The theme with everything that could mislead, lock you out or break the screen put right. */
fun ThemeSpec.safe(): ThemeSpec {
    // One strip to an edge, each button once in a strip, the address and the menu once in all.
    var address = false
    var menuSeen = false
    val fixedStrips = strips.distinctBy { it.edge }.mapNotNull { s ->
        val seen = mutableSetOf<BarItem>()
        val side = s.edge == Edge.LEFT || s.edge == Edge.RIGHT
        val pieces = s.pieces.map { piece ->
            piece.filter { item ->
                when {
                    item == BarItem.ADDRESS && (address || side) -> false
                    item == BarItem.MENU && menuSeen -> false
                    !seen.add(item) -> false
                    else -> {
                        if (item == BarItem.ADDRESS) address = true
                        if (item == BarItem.MENU) menuSeen = true
                        true
                    }
                }
            }
        }.filter { it.isNotEmpty() }.take(3)
        if (pieces.isEmpty()) return@mapNotNull null
        s.copy(
            pieces = pieces,
            margin = s.margin.coerceIn(0, 32),
            height = s.height.coerceIn(44, 88),
            corner = s.corner.coerceIn(0, 44),
        )
    }.toMutableList()
    // take(3) above can cut the address off with its piece: look at what's really left.
    fun has(item: BarItem) = fixedStrips.any { s -> s.pieces.any { item in it } }
    fun add(item: BarItem, first: Boolean) {
        val i = fixedStrips.indexOfFirst { it.edge == Edge.BOTTOM }.takeIf { it >= 0 }
            ?: fixedStrips.indexOfFirst { it.edge == Edge.TOP }
        if (i < 0) {
            fixedStrips += StripSpec(Edge.BOTTOM, listOf(listOf(item)))
        } else {
            val s = fixedStrips[i]
            fixedStrips[i] = s.copy(
                pieces = if (first) listOf(listOf(item) + s.pieces.first()) + s.pieces.drop(1)
                else s.pieces.dropLast(1) + listOf(s.pieces.last() + item),
            )
        }
    }
    if (!has(BarItem.ADDRESS)) add(BarItem.ADDRESS, first = true)
    if (!has(BarItem.TABS)) add(BarItem.TABS, first = false)
    if (!has(BarItem.MENU)) add(BarItem.MENU, first = false)
    // Beside too many buttons nothing would be left of the address.
    for (i in fixedStrips.indices) {
        val s = fixedStrips[i]
        val items = s.pieces.flatten()
        val most = if (BarItem.ADDRESS in items) BESIDE_ADDRESS + 1 else MOST_BUTTONS
        if (items.size <= most) continue
        val stay = items.sortedBy { item -> NEEDED.indexOf(item).let { if (it < 0) NEEDED.size else it } }.take(most)
        fixedStrips[i] = s.copy(pieces = s.pieces.map { p -> p.filter { it in stay } }.filter { it.isNotEmpty() })
    }

    val shapes = start.shapes.take(MOST_SHAPES).mapNotNull { s ->
        val path = SvgPath.clean(s.path) ?: return@mapNotNull null
        s.copy(path = path, color = if (s.color == 0) 0 else solid(s.color), alpha = s.alpha.coerceIn(0, 100), stroke = s.stroke.coerceIn(0, 40))
    }

    val tiles = menu.tiles.distinct()
    val rows = menu.rows.distinct().filter { it !in tiles }
    val fixedMenu = menu.copy(
        tiles = tiles,
        rows = if (MenuItem.SETTINGS in tiles || MenuItem.SETTINGS in rows) rows else rows + MenuItem.SETTINGS,
        columns = menu.columns.coerceIn(2, 6),
    )

    return copy(
        id = id.lowercase().filter { it in 'a'..'z' || it in '0'..'9' || it == '-' }.take(40).ifEmpty { "theme" },
        name = plain(name, 32).ifEmpty { "Theme" },
        author = plain(author, 32).takeUnless { claimsToBeOurs(it) && (SonderThemes.all + SonderThemes.Plain).none { t -> t.id == id } }.orEmpty(),
        credit = plain(credit, 60),
        link = plain(link, 300).takeIf { it.startsWith("https://") && ' ' !in it }.orEmpty(),
        about = plain(about, 300),
        colors = colors.safe(),
        // Only if it really is the other way round.
        other = other?.takeIf { it.colors.dark != colors.dark }?.let { it.copy(colors = it.colors.safe()) },
        surface = surface.copy(corner = surface.corner.coerceIn(0, 40), border = surface.border.coerceIn(0, 4)),
        strips = fixedStrips,
        menu = fixedMenu,
        tabs = tabs.copy(
            columns = tabs.columns.coerceIn(1, 3),
            buttons = tabs.buttons.distinct().filter { it != BarItem.ADDRESS }.take(6),
        ),
        font = if (font == ThemeFont.OWN && !isThemeFile(fontFile)) ThemeFont.INTER else font,
        fontFile = fontFile.takeIf { font == ThemeFont.OWN && isThemeFile(it) }.orEmpty(),
        start = start.copy(
            blocks = start.blocks.distinct(),
            art = if (start.art == StartArt.PICTURE && !isThemeFile(start.picture) || start.art == StartArt.SHAPES && shapes.isEmpty()) StartArt.NONE else start.art,
            picture = start.picture.takeIf { isThemeFile(it) }.orEmpty(),
            shapes = shapes,
        ),
        settings = settings.copy(columns = settings.columns.coerceIn(2, 4)),
    )
}
