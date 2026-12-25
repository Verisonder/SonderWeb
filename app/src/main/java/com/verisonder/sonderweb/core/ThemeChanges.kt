package com.verisonder.sonderweb.core

import kotlin.math.abs

/** How far a theme is from the one it was started from, for sharing: using it, any change will do. */
object ThemeChanges {
    /** What has to be different before a theme is shared. All its colours together are one thing. */
    const val TO_SHARE = 3

    /** The one of [from] that [t] is most like, and how many things are different. */
    fun nearest(t: ThemeSpec, from: List<ThemeSpec>): Pair<ThemeSpec, Int> =
        from.map { it to count(it, t) }.minBy { it.second }

    fun count(from: ThemeSpec, to: ThemeSpec): Int {
        // Both in the same light, whichever comes first in the file.
        val a = from.safe().shown(true)
        val b = to.safe().shown(true)
        val s = a.start
        val z = b.start
        return listOf(
            !alike(a.colors, b.colors),
            // (A font of your own isn't shared.)
            a.font != b.font && b.font != ThemeFont.OWN,
            abs(a.surface.corner - b.surface.corner) >= 4 || a.surface.copy(corner = 0) != b.surface.copy(corner = 0),
            a.icons != b.icons,
            // A few dp more or less, or rounder like the rest, isn't another bar.
            a.strips.map(::shape) != b.strips.map(::shape),
            a.menu != b.menu,
            a.tabs != b.tabs,
            s.clock != z.clock,
            s.art != z.art || s.picture != z.picture || s.shapes != z.shapes,
            s.blocks != z.blocks || s.sitesLow != z.sitesLow,
            s.sites != z.sites || s.icons != z.icons,
            a.settings != b.settings,
            a.search != b.search,
            a.behavior != b.behavior,
        ).count { it }
    }

    private fun shape(s: StripSpec) = s.copy(corner = 0, height = 0, margin = 0)

    /** Colours that look about the same: none of the big ones clearly another. */
    private fun alike(a: ThemeColors, b: ThemeColors): Boolean =
        listOf(a.bg to b.bg, a.bar to b.bar, a.field to b.field, a.card to b.card, a.accent to b.accent).all { (x, y) -> far(x, y) < 48 }

    private fun far(x: Int, y: Int): Int = listOf(16, 8, 0).sumOf { abs((x shr it and 0xFF) - (y shr it and 0xFF)) }
}
