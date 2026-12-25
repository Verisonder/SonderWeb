package com.verisonder.sonderweb.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ThemeSpecTest {
    private fun ThemeSpec.items() = strips.flatMap { it.pieces.flatten() }

    @Test
    fun officialThemesNeedNoFixing() {
        SonderThemes.all.forEach { assertEquals(it.name, it, it.safe()) }
        assertEquals(SonderThemes.all.size, SonderThemes.all.map { it.id }.toSet().size)
        assertTrue(SonderThemes.all.all { it.author == "SondeR" })
    }

    @Test
    fun addressTabsMenuAndSettingsAlwaysThere() {
        val t = SonderThemes.Thumbline.copy(strips = emptyList(), menu = MenuSpec(rows = emptyList())).safe()
        assertTrue(t.items().containsAll(listOf(BarItem.ADDRESS, BarItem.TABS, BarItem.MENU)))
        assertTrue(MenuItem.SETTINGS in t.menu.rows)
    }

    @Test
    fun addressCutOffWithItsPieceComesBack() {
        val pieces = listOf(listOf(BarItem.HOME), listOf(BarItem.BACK), listOf(BarItem.SHARE), listOf(BarItem.ADDRESS))
        val t = SonderThemes.Thumbline.copy(strips = listOf(StripSpec(Edge.BOTTOM, pieces))).safe()
        assertEquals(1, t.items().count { it == BarItem.ADDRESS })
    }

    @Test
    fun oneAddressNeverOnASide() {
        val both = listOf(BarItem.ADDRESS, BarItem.MENU, BarItem.TABS)
        val t = SonderThemes.Thumbline.copy(
            strips = listOf(StripSpec(Edge.LEFT, listOf(both)), StripSpec(Edge.TOP, listOf(both)), StripSpec(Edge.BOTTOM, listOf(both))),
        ).safe()
        assertEquals(1, t.items().count { it == BarItem.ADDRESS })
        assertTrue(t.strips.first { it.edge == Edge.TOP }.pieces.flatten().contains(BarItem.ADDRESS))
    }

    @Test
    fun unreadableAddressIsPutRight() {
        val c = SonderThemes.Sidecar.colors
        val t = SonderThemes.Sidecar.copy(colors = c.copy(text = c.field, field = c.field and 0xFFFFFF)).safe()
        assertTrue(contrast(t.colors.text, t.colors.field) >= 4.5)
        assertEquals(0xFF, t.colors.field ushr 24)
    }

    @Test
    fun sizesAndTextAreHeldIn() {
        val s = SonderThemes.Thumbline.strips.first().copy(height = 9000, margin = -50)
        val t = SonderThemes.Thumbline.copy(
            id = "../x Y", name = "a\u202Eb\n" + "z".repeat(90), link = "javascript:alert(1)", strips = listOf(s),
        ).safe()
        assertEquals("xy", t.id)
        assertEquals(32, t.name.length)
        assertTrue(t.name.startsWith("ab"))
        assertEquals("", t.link)
        assertEquals(88, t.strips.first().height)
        assertEquals(0, t.strips.first().margin)
    }

    @Test
    fun oneMenuInAll() {
        val t = SonderThemes.Sidecar.copy(
            strips = listOf(
                StripSpec(Edge.RIGHT, listOf(listOf(BarItem.MENU, BarItem.TABS))),
                StripSpec(Edge.BOTTOM, listOf(listOf(BarItem.ADDRESS, BarItem.MENU))),
            ),
        ).safe()
        assertEquals(1, t.items().count { it == BarItem.MENU })
        assertEquals(Edge.BOTTOM, t.mainStrip.edge)
    }

    @Test
    fun ourThemesFollowTheApp() {
        val old = SonderThemes.Sidecar.copy(about = "an older version")
        assertEquals(SonderThemes.Sidecar, SonderThemes.latest(old))
        val other = old.copy(author = "someone")
        assertEquals(other, SonderThemes.latest(other))
    }

    @Test
    fun onlyADockWithAnAddressPillFolds() {
        assertEquals(listOf("sidecar"), SonderThemes.all.filter { it.folds }.map { it.id })
    }

    @Test
    fun ourThemesComeInLightAndDark() {
        SonderThemes.all.forEach { t ->
            assertEquals(t.name, true, t.shown(true).colors.dark)
            assertEquals(t.name, false, t.shown(false).colors.dark)
            // There and back again.
            assertEquals(t.name, t, t.shown(!t.colors.dark).shown(t.colors.dark))
            assertEquals(t.name, t.shown(!t.colors.dark), t.shown(!t.colors.dark).safe())
        }
    }

    @Test
    fun otherColorsAreCheckedToo() {
        val t = SonderThemes.Sidecar
        val o = t.other!!
        val hidden = t.copy(other = o.copy(colors = o.colors.copy(text = o.colors.field))).safe().shown(true).colors
        assertTrue(contrast(hidden.text, hidden.field) >= 4.5)
        // A second light set isn't a dark one.
        assertEquals(null, t.copy(other = OtherColors(t.colors)).safe().other)
    }

    @Test
    fun textReadsOnTheWidgetsOwnColorToo() {
        val t = SonderThemes.Null
        val c = t.copy(colors = t.colors.copy(widget = t.colors.text)).safe().colors
        assertTrue(contrast(c.text, c.widget) >= 4.5 || c.text != t.colors.text)
        assertEquals(t, t.safe())
    }

    @Test
    fun settingsColumnsAreHeldIn() {
        assertEquals(4, SonderThemes.Cartridge.copy(settings = SettingsSpec(columns = 99)).safe().settings.columns)
    }

    @Test
    fun onlyFilesTheAppMadeAreFollowed() {
        val name = "0123456789abcdef0123456789abcdef01234567"
        assertTrue(isThemeFile("$name.jpg") && isThemeFile("$name.ttf"))
        listOf("", "a.jpg", "../$name.jpg", "$name.jpg/..", "$name.xml", "/data/$name.ttf", "$name.jpg\n").forEach { assertTrue(!isThemeFile(it)) }
        val t = SonderThemes.Null.copy(font = ThemeFont.OWN, fontFile = "../x.ttf")
        assertEquals(ThemeFont.INTER, t.safe().font)
        assertEquals("", t.safe().fontFile)
        val p = t.copy(start = t.start.copy(art = StartArt.PICTURE, picture = "/etc/hosts")).safe().start
        assertEquals(StartArt.NONE, p.art)
        assertEquals("", p.picture)
    }

    @Test
    fun aColorChangesOnlyItsOwnSet() {
        (SonderThemes.all + SonderThemes.Plain).forEach { t ->
            listOf(true, false).forEach { dark ->
                ThemeTint.entries.forEach { which ->
                    val n = t.with(dark, which, 0xFF3355AA.toInt())
                    assertEquals("${t.name} $which", 0xFF3355AA.toInt(), n.shown(dark).colors.of(which))
                    assertEquals("${t.name} $which", t.shown(!dark), n.shown(!dark).copy(other = t.shown(!dark).other))
                    assertEquals(t.colors.dark, n.colors.dark)
                    // Whatever is picked, the text can be read.
                    val c = n.safe().shown(dark).colors
                    listOf(c.bg, c.bar, c.field, c.card).forEach { on ->
                        assertTrue(contrast(c.text, on) >= 4.5 || c.text == 0xFF000000.toInt() || c.text == -1)
                    }
                }
            }
        }
    }

    @Test
    fun theBarMovesWithItsButtons() {
        (SonderThemes.all + SonderThemes.Plain).forEach { t ->
            BarPlace.entries.forEach { a ->
                BarPlace.entries.forEach { b ->
                    val n = t.placed(a).placed(b)
                    assertEquals("${t.name} $a $b", b, n.place)
                    assertEquals("${t.name} $a $b", b, n.safe().place)
                    val items = n.strips.flatMap { it.pieces.flatten() }
                    assertTrue(BarItem.ADDRESS in items && BarItem.TABS in items && BarItem.MENU in items)
                    assertEquals("${t.name} $a $b", n.strips, n.safe().strips)
                }
            }
        }
        assertEquals(SonderThemes.Cartridge, SonderThemes.Cartridge.placed(BarPlace.BOTTOM).placed(BarPlace.TOP))
    }

    @Test
    fun everyMenuStyleHasSettings() {
        (SonderThemes.all + SonderThemes.Plain).forEach { t ->
            MenuStyle.entries.forEach { s ->
                val m = t.menu.styled(s)
                assertEquals(s, m.style)
                assertTrue(MenuItem.SETTINGS in m.tiles + m.rows)
                assertTrue(m.tiles.isNotEmpty() || m.rows.isNotEmpty())
                assertEquals(t.copy(menu = m), t.copy(menu = m).safe())
            }
        }
    }
}
