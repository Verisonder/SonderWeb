package com.verisonder.sonderweb.core

/** Changes to a theme as Make your own makes them: each keeps what belongs together together. */

enum class ThemeTint { PAGE, BAR, CARDS, TEXT, ACCENT }

enum class BarPlace { BOTTOM, TOP, SIDE }

/** [a] with [t] (0 to 1) of the way to [b]. */
fun blend(a: Int, b: Int, t: Float): Int {
    fun part(shift: Int): Int {
        val x = (a shr shift) and 0xFF
        val y = (b shr shift) and 0xFF
        return Math.round(x + (y - x) * t) shl shift
    }
    return 0xFF000000.toInt() or part(16) or part(8) or part(0)
}

fun ThemeColors.of(which: ThemeTint): Int = when (which) {
    ThemeTint.PAGE -> bg
    ThemeTint.BAR -> bar
    ThemeTint.CARDS -> card
    ThemeTint.TEXT -> text
    ThemeTint.ACCENT -> accent
}

/** One colour changed, and the ones that follow from it: quieter text, lines, what's on the accent. */
fun ThemeColors.with(which: ThemeTint, color: Int): ThemeColors {
    // Some themes draw their lines in the text's own colour: then they still do.
    val inked = line == text
    val c = when (which) {
        ThemeTint.PAGE -> copy(bg = color)
        ThemeTint.BAR -> copy(bar = color, widget = 0)
        ThemeTint.CARDS -> copy(card = color, field = color)
        ThemeTint.TEXT -> copy(text = color)
        ThemeTint.ACCENT -> copy(
            accent = color,
            onAccent = if (contrast(color, 0xFF000000.toInt()) >= contrast(color, -1)) 0xFF000000.toInt() else -1,
        )
    }
    if (which != ThemeTint.PAGE && which != ThemeTint.TEXT) return c
    return c.copy(mute = blend(c.text, c.bg, 0.3f), line = if (inked) c.text else blend(c.bg, c.text, 0.2f))
}

/** The colour of the start page's drawing that goes with these colours. */
private fun ThemeColors.forArt(art: StartArt): Int =
    if (art == StartArt.WAVES) blend(bg, accent, 0.4f) else blend(bg, text, 0.12f)

/** The same, in its [dark] or light set (its only one, if it has one). */
fun ThemeSpec.with(dark: Boolean, which: ThemeTint, color: Int): ThemeSpec {
    val s = shown(dark)
    val c = s.colors.with(which, color)
    val drawn = which == ThemeTint.PAGE || which == ThemeTint.TEXT || which == ThemeTint.ACCENT
    return s.copy(colors = c, start = if (drawn) s.start.copy(artColor = c.forArt(s.start.art)) else s.start).shown(colors.dark)
}

/** Another drawing behind the start page, in colours that go with the theme's. */
fun ThemeSpec.withArt(art: StartArt): ThemeSpec = copy(
    start = start.copy(art = art, artColor = colors.forArt(art)),
    other = other?.let { it.copy(artColor = it.colors.forArt(art)) },
)

/** Everything rounder or squarer together. */
fun ThemeSpec.rounded(corner: Int): ThemeSpec = copy(
    surface = surface.copy(corner = corner.coerceIn(0, 40)),
    strips = strips.map { it.copy(corner = corner.coerceIn(0, 44)) },
)

val ThemeSpec.place: BarPlace
    get() = when {
        strips.any { it.edge == Edge.LEFT || it.edge == Edge.RIGHT } -> BarPlace.SIDE
        mainStrip.edge == Edge.TOP -> BarPlace.TOP
        else -> BarPlace.BOTTOM
    }

/** What stays when there isn't room for every button. */
private val KEEP = listOf(BarItem.MENU, BarItem.TABS, BarItem.NEW_TAB, BarItem.BACK, BarItem.HOME, BarItem.BOOKMARKS)

/** The bar moved to [to], with its buttons. */
fun ThemeSpec.placed(to: BarPlace): ThemeSpec {
    val from = place
    if (from == to) return this
    if (from != BarPlace.SIDE && to != BarPlace.SIDE) {
        // Top and bottom change places.
        return copy(
            strips = strips.map {
                it.copy(edge = if (it.edge == Edge.TOP) Edge.BOTTOM else if (it.edge == Edge.BOTTOM) Edge.TOP else it.edge)
            },
        )
    }
    val all = strips.flatMap { it.pieces.flatten() }.distinct().filter { it != BarItem.ADDRESS }
    fun fit(max: Int): List<BarItem> {
        val stay = all.sortedBy { i -> KEEP.indexOf(i).let { if (it < 0) KEEP.size else it } }.take(max)
        return all.filter { it in stay }
    }
    val corner = mainStrip.corner
    if (to == BarPlace.SIDE) {
        return copy(
            strips = listOf(
                StripSpec(Edge.RIGHT, listOf(fit(5)), floating = true, margin = 10, height = 64, corner = corner, wrap = true),
                StripSpec(Edge.BOTTOM, listOf(listOf(BarItem.ADDRESS)), color = StripColor.INK, floating = true, margin = 10, height = 58, corner = corner, wrap = true),
            ),
        )
    }
    return copy(
        strips = listOf(
            StripSpec(if (to == BarPlace.TOP) Edge.TOP else Edge.BOTTOM, listOf(listOf(BarItem.ADDRESS) + fit(3)), floating = true, margin = 14, height = 60, corner = corner),
        ),
    )
}

/** The same menu in another style: what's in it is spread the way that style needs. */
fun MenuSpec.styled(to: MenuStyle): MenuSpec {
    if (style == to) return this
    val all = (tiles + rows + listOf(
        MenuItem.BOOKMARKS, MenuItem.HISTORY, MenuItem.DOWNLOADS, MenuItem.FIND, MenuItem.SHARE, MenuItem.TRANSLATE,
        MenuItem.DESKTOP, MenuItem.EXTENSIONS, MenuItem.SETTINGS,
    )).distinct()
    // Settings is always among what's shown first.
    fun first(n: Int) = (all - MenuItem.SETTINGS).take(n - 1) + MenuItem.SETTINGS
    return when (to) {
        MenuStyle.CARD -> copy(style = to, tiles = emptyList(), rows = first(9))
        MenuStyle.BUBBLES -> copy(style = to, tiles = emptyList(), rows = first(9))
        MenuStyle.FULL -> copy(style = to, tiles = first(12), rows = emptyList(), columns = 3, tileLabels = true)
        MenuStyle.SHEET -> copy(style = to, tiles = (all - MenuItem.SETTINGS).take(5), rows = (all - MenuItem.SETTINGS).drop(5).take(5) + MenuItem.SETTINGS, columns = 5, tileLabels = false)
    }
}

/** Whether there's room for [item] on the strip along [edge] (it may be there already). */
fun ThemeSpec.fits(item: BarItem, edge: Edge): Boolean {
    val s = strips.firstOrNull { it.edge == edge } ?: return false
    if (item == BarItem.ADDRESS && (edge == Edge.LEFT || edge == Edge.RIGHT)) return false
    val there = s.pieces.flatten() - item
    val beside = BarItem.ADDRESS in there || item == BarItem.ADDRESS
    return there.size < if (beside) BESIDE_ADDRESS + 1 else MOST_BUTTONS
}

/** [item] taken from wherever it is and put before or [after] [next] on the strip along [edge]. */
fun ThemeSpec.moved(item: BarItem, edge: Edge, next: BarItem, after: Boolean): ThemeSpec {
    if (item == next || !fits(item, edge)) return this
    if (strips.none { s -> s.edge == edge && s.pieces.any { next in it } }) return this
    return copy(
        strips = strips.map { s ->
            s.copy(
                pieces = s.pieces.map { piece ->
                    val rest = piece - item
                    val at = if (s.edge == edge) rest.indexOf(next) else -1
                    if (at < 0) rest else rest.toMutableList().apply { add(if (after) at + 1 else at, item) }
                }.filter { it.isNotEmpty() },
            )
        }.filter { it.pieces.isNotEmpty() },
    )
}

/** Without [item]; the address, tabs and menu can't go. */
fun ThemeSpec.without(item: BarItem): ThemeSpec {
    if (item == BarItem.ADDRESS || item == BarItem.TABS || item == BarItem.MENU) return this
    val left = strips.map { s -> s.copy(pieces = s.pieces.map { it - item }.filter { it.isNotEmpty() }) }.filter { it.pieces.isNotEmpty() }
    return copy(strips = left)
}

/** The strip along [edge] cut before [item], or put together again there. Three pieces at most. */
fun ThemeSpec.split(edge: Edge, item: BarItem): ThemeSpec = copy(
    strips = strips.map { s ->
        if (s.edge != edge) return@map s
        val i = s.pieces.indexOfFirst { item in it }
        if (i < 0) return@map s
        val at = s.pieces[i].indexOf(item)
        val before = s.pieces.take(i)
        val rest = s.pieces.drop(i + 1)
        when {
            at > 0 && s.pieces.size < 3 -> s.copy(pieces = before + listOf(s.pieces[i].take(at), s.pieces[i].drop(at)) + rest, floating = true)
            at == 0 && i > 0 -> s.copy(pieces = before.dropLast(1) + listOf(before.last() + s.pieces[i]) + rest)
            else -> s
        }
    },
)

/** The strip along [from] moved to [to]; one that's there already takes its place. */
fun ThemeSpec.turned(from: Edge, to: Edge): ThemeSpec {
    if (from == to || strips.none { it.edge == from }) return this
    val side = to == Edge.LEFT || to == Edge.RIGHT
    if (side && mainStrip.edge == from) {
        // The address can't stand on its side: it gets a pill of its own, its buttons a dock.
        val docked = if (place == BarPlace.SIDE) return this else placed(BarPlace.SIDE)
        return docked.turned(Edge.RIGHT, to)
    }
    return copy(
        strips = strips.map { s ->
            when (s.edge) {
                from -> s.turnedTo(to)
                // The address stays where it is rather than on a side.
                to -> if (s.pieces.any { BarItem.ADDRESS in it } && (from == Edge.LEFT || from == Edge.RIGHT)) return this else s.turnedTo(from)
                else -> s
            }
        },
    )
}

private fun StripSpec.turnedTo(to: Edge): StripSpec {
    val was = edge == Edge.LEFT || edge == Edge.RIGHT
    val side = to == Edge.LEFT || to == Edge.RIGHT
    return when {
        was == side -> copy(edge = to)
        side -> copy(edge = to, floating = true, margin = 10, height = 64, wrap = true, labels = false)
        else -> copy(edge = to, wrap = false, height = 58)
    }
}

/** A second strip along [edge], with a few buttons that aren't on the first. */
fun ThemeSpec.withStrip(edge: Edge): ThemeSpec {
    if (strips.any { it.edge == edge }) return this
    val used = strips.flatMap { it.pieces.flatten() }
    val more = listOf(BarItem.BACK, BarItem.FORWARD, BarItem.HOME, BarItem.NEW_TAB, BarItem.BOOKMARKS, BarItem.HISTORY, BarItem.SHARE).filter { it !in used }.take(3)
    if (more.isEmpty()) return this
    val new = StripSpec(Edge.BOTTOM, listOf(more), color = mainStrip.color, floating = mainStrip.floating, margin = mainStrip.margin, corner = mainStrip.corner)
    return copy(strips = strips + new.turnedTo(edge))
}

/** Without the strip along [edge] (not the address's); its tabs and menu go to the address. */
fun ThemeSpec.withoutStrip(edge: Edge): ThemeSpec {
    val gone = strips.firstOrNull { it.edge == edge } ?: return this
    if (gone == mainStrip) return this
    val stay = gone.pieces.flatten().filter { it == BarItem.TABS || it == BarItem.MENU }
    val home = mainStrip.edge
    return copy(
        strips = strips.filter { it.edge != edge }.map { s ->
            if (s.edge != home || stay.isEmpty()) return@map s
            // Without its dock a pill grows into a bar again.
            s.copy(pieces = s.pieces.dropLast(1) + listOf(s.pieces.last() + stay), wrap = false)
        },
    )
}
