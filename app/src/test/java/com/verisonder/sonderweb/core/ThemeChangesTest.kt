package com.verisonder.sonderweb.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ThemeChangesTest {
    private val base = SonderThemes.Thumbline
    private val ours = SonderThemes.all + SonderThemes.Plain
    private fun far(t: ThemeSpec) = ThemeChanges.nearest(t, ours).also { assertEquals(base.id, it.first.id) }.second

    @Test
    fun aCopyIsNoChange() {
        ours.forEach { assertEquals(it.name, 0, ThemeChanges.nearest(it.copy(name = "Mine", about = "x"), ours).second) }
    }

    @Test
    fun allColoursAreOneThing() {
        fun red(c: ThemeColors) = c.copy(bg = 0xFF400000.toInt(), bar = 0xFF500000.toInt(), field = 0xFF600000.toInt(), accent = 0xFFFF0000.toInt())
        val t = base.copy(colors = red(base.colors), other = base.other?.let { it.copy(colors = red(it.colors)) })
        assertEquals(1, far(t))
        assertEquals(2, far(t.copy(font = ThemeFont.PIXEL)))
        assertTrue(far(t.copy(font = ThemeFont.PIXEL, start = t.start.copy(clock = ClockStyle.WIDE))) >= ThemeChanges.TO_SHARE)
    }

    @Test
    fun hardlyAnyChangeIsNone() {
        assertEquals(0, far(base.copy(colors = base.colors.copy(accent = base.colors.accent xor 0x030303))))
        assertEquals(0, far(base.copy(surface = base.surface.copy(corner = base.surface.corner + 1))))
        assertEquals(1, far(base.rounded(2)))
        assertEquals(0, far(base.copy(font = ThemeFont.OWN, fontFile = "a".repeat(40) + ".ttf")))
    }
}
