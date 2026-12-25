package com.verisonder.sonderweb.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ThemeSearchTest {
    private fun names(vararg f: ThemeFilter) =
        SonderThemes.all.filter { ThemeSearch.fits(f.toSet(), it, true, 0f) }.map { it.name }

    @Test
    fun wordsAnywhereInAnyOrder() {
        assertTrue(ThemeSearch.finds("", "Dunes", "SondeR", ""))
        assertTrue(ThemeSearch.finds("sonder dun", "Dunes", "SondeR", "the first theme"))
        assertTrue(ThemeSearch.finds("ete", "\u00c9t\u00e9", "ann", ""))
        assertTrue(ThemeSearch.finds("FIRST", "Dunes", "SondeR", "the first theme"))
        assertFalse(ThemeSearch.finds("dunes ann", "Dunes", "SondeR", "the first theme"))
    }

    @Test
    fun filters() {
        assertEquals(SonderThemes.all.map { it.name }, names())
        assertEquals(listOf("Sidecar"), names(ThemeFilter.DOCK))
        assertEquals(listOf("Cartridge"), names(ThemeFilter.TOP))
        assertEquals(listOf("Cartridge", "Sidecar"), names(ThemeFilter.TOP, ThemeFilter.DOCK))
        assertEquals(emptyList<String>(), names(ThemeFilter.DOCK, ThemeFilter.PICTURE))
        assertEquals(emptyList<String>(), names(ThemeFilter.LIKED))
        assertTrue(ThemeSearch.fits(setOf(ThemeFilter.OFFICIAL, ThemeFilter.DARK, ThemeFilter.LIGHT), null, true, 0f))
        assertFalse(ThemeSearch.fits(setOf(ThemeFilter.OFFICIAL), SonderThemes.Null, false, 5f))
        assertFalse(ThemeFilter.LIGHT.fits(SonderThemes.Null.copy(other = null, colors = SonderThemes.Null.colors.copy(dark = true)), true, 0f))
    }
}
