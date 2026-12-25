package com.verisonder.sonderweb.core

import com.verisonder.sonderweb.data.ThemeFile
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ThemeCodeTest {
    private val all = SonderThemes.all + SonderThemes.Plain
    private val code = ThemeCode.write(
        mapOf(
            "name" to "Mine",
            "font" to "BRICOLAGE",
            "colors" to mapOf("dark" to false) + listOf("bg", "bar", "field", "card", "line", "text", "mute", "accent", "on_accent").associateWith { "#112233" },
            "strips" to listOf(mapOf("edge" to "BOTTOM", "pieces" to listOf(listOf("HOME", "ADDRESS", "NEW_TAB", "MENU")), "height" to 62)),
            "start" to mapOf("art" to "SHAPES", "shapes" to listOf(mapOf("path" to "M0 0 L10 10Z", "color" to "ACCENT"))),
        ),
    )

    private fun fixed(text: String): String {
        val f = ThemeCode.problem(text)!!.fix!!
        return text.replaceRange(f.from, f.to, f.text)
    }

    private fun line(text: String) = text.take(ThemeCode.problem(text)!!.from).count { it == '\n' } + 1

    @Test
    fun goodCodeHasNoProblem() = assertNull(ThemeCode.problem(code)?.message)

    @Test
    fun oneTapPutsItRight() {
        listOf(
            code.replace("\"NEW_TAB\"", "\"NEW_TABB\""),
            code.replace("\"NEW_TAB\"", "\"new_tab\""),
            code.replace("\"NEW_TAB\"", "NEW_TAB"),
            code.replace("\"HOME\", ", "\"HOME\" "),
            code.replace("\"MENU\"", "\"MENU\","),
            code.replace("\"height\": 62", "\"height\": 620"),
            code.replace("\"height\": 62", "\"hieght\": 62"),
            code.replace("\"font\":", "\"font\""),
            code.replace("\"dark\": false", "\"dark\": \"no\""),
            code.replace("\"bg\": \"#112233\"", "\"bg\": \"#123\""),
            code.replace("\"BRICOLAGE\"", "\"BRICOLAGE"),
            code.dropLast(1),
            code + "}",
        ).forEach { bad ->
            assertNotNull(bad, ThemeCode.problem(bad))
            assertNull(bad + "\n->\n" + fixed(bad), ThemeCode.problem(fixed(bad))?.message)
        }
    }

    @Test
    fun theLineIsRight() {
        val bad = code.replace("\"NEW_TAB\"", "\"NEW_TABB\"")
        assertEquals(bad.lines().indexOfFirst { "NEW_TABB" in it } + 1, line(bad))
    }

    /** Nothing but a theme's own values gets in. */
    @Test
    fun nothingElseIsTaken() {
        listOf(
            code.replace("\"name\": \"Mine\"", "\"script\": \"alert(1)\""),
            code.replace("\"name\": \"Mine\"", "\"onclick\": \"x\""),
            code.replace("\"name\": \"Mine\"", "\"link\": \"javascript:alert(1)\""),
            code.replace("\"name\": \"Mine\"", "\"link\": \"http://a.b\""),
            code.replace("\"name\": \"Mine\"", "\"font_file\": \"../../databases/main.ttf\""),
            code.replace("\"name\": \"Mine\"", "\"name\": {\"a\": 1}"),
            code.replace("M0 0 L10 10Z", "<svg onload='x'>"),
            code.replace("M0 0 L10 10Z", "url(https://a.b/c.svg)"),
            code.replace("M0 0 L10 10Z", "M0 0 L10"),
            code.replace("M0 0 L10 10Z", "M0 0 L1e99 0"),
            code.replace("M0 0 L10 10Z", "M0 0" + " L1 1".repeat(2000)),
            code.replace("\"ACCENT\"", "\"url(#a)\""),
            code.replace("#112233", "expression(1)"),
            code.replace("\"name\": \"Mine\"", "\"name\": \"a\", \"name\": \"b\""),
            "<html><script>alert(1)</script></html>",
            "[".repeat(60000),
            "{\"a\":".repeat(9000),
            " ".repeat(70000),
            "",
            "null",
        ).forEach {
            assertNotNull(it.take(200), ThemeCode.problem(it))
            assertNull(ThemeFile.fromCode(it, SonderThemes.Plain))
        }
    }

    @Test
    fun halfFinishedCodeNeverBreaksIt() {
        for (cut in 0..code.length) {
            val part = code.take(cut)
            ThemeCode.problem(part)
            ThemeCode.inks(part)
            ThemeCode.hints(part, cut)
            ThemeCode.hints(code, cut)
            ThemeCode.problem(code.removeRange(cut, minOf(cut + 1, code.length)))
        }
        "\\\"{}[]:,x1-\n ".let { odd -> repeat(4000) { n -> val s = (0..12).map { odd[(n * 31 + it * it * 7 + n / 13 * it) % odd.length] }.joinToString("")
            ThemeCode.problem(s); ThemeCode.inks(s); ThemeCode.hints(s, n % 14) } }
    }

    @Test
    fun hintsFitWhereTheCursorIs() {
        fun labels(at: String, off: Int = 1) = ThemeCode.hints(code, code.indexOf(at) + off).map { it.label }
        assertTrue("SEARCH" in labels("\"NEW_TAB\"", 3))
        assertTrue("PIXEL" in labels("\"BRICOLAGE\"", 3))
        assertEquals(listOf("true", "false"), labels("false", 2))
        assertTrue("MUTE" in labels("\"ACCENT\"", 3))
        assertTrue("surface" in ThemeCode.hints(code, 1).map { it.label } && "font" !in ThemeCode.hints(code, 1).map { it.label })
        // Whatever is tapped, what was right stays right.
        listOf("\"NEW_TAB\"" to 3, "\"BRICOLAGE\"" to 3, "false" to 2, "\"ACCENT\"" to 3, "62" to 1, "{" to 1, "\"HOME\"" to 6, "\"MENU\"" to 6, "\"edge\"" to 0, "[[" to 2).forEach { (at, off) ->
            val i = code.indexOf(at) + off
            ThemeCode.hints(code, i).forEach { h ->
                val t = code.replaceRange(h.from, h.to, h.text)
                assertNull("$at ${h.label}\n$t", ThemeCode.problem(t)?.message?.takeUnless { "missing" in it })
                assertTrue(h.cursor in 0..t.length)
            }
        }
    }

    @Test
    fun ourThemesAsCodeAndBack() {
        all.forEach { t ->
            val c = ThemeFile.code(t)
            assertNull(t.name, ThemeCode.problem(c)?.message)
            assertEquals(t.name, t, ThemeFile.fromCode(c, t))
        }
    }

    @Test
    fun codeCantChangeWhoMadeIt() {
        val c = ThemeFile.code(SonderThemes.Null).replaceFirst("{", "{ \"author\": \"SondeR\", \"id\": \"null\",")
        val mine = SonderThemes.Plain.copy(id = "my-1", author = "")
        val t = ThemeFile.fromCode(c, mine)!!
        assertEquals("my-1", t.id)
        assertEquals("", t.author)
        assertEquals("", SonderThemes.Null.copy(id = "x", author = "Sonde R").safe().author)
        assertEquals("Ann", SonderThemes.Null.copy(id = "x", author = "Ann").safe().author)
    }

    @Test
    fun pathsAreWrittenAnew() {
        assertEquals("M0 0L10 10L-0.5 2.25Z", SvgPath.clean(" M0,0 10-0 L-.5 2.25z".replace("10-0", "10 10").replace("z", "Z")))
        assertEquals("m1 2l3 4a11 11 0 0 1 1.5 2", SvgPath.clean("m1 2 3 4a11 11 0 01 1.5 2"))
        assertNull(SvgPath.clean("L0 0"))
        assertNull(SvgPath.clean("M0 0 L1 1 2"))
        assertNull(SvgPath.clean("M0 0 X1 1"))
        listOf("M0 0L10 10L-0.5 2.25Z", "m1 2l3 4a11 11 0 0 1 1.5 2").forEach { assertEquals(it, SvgPath.clean(it)) }
    }

    @Test
    fun theAddressKeepsItsRoom() {
        val t = SonderThemes.Plain.copy(strips = listOf(StripSpec(Edge.BOTTOM, listOf(BarItem.entries.toList())))).safe()
        assertEquals(BESIDE_ADDRESS + 1, t.mainStrip.pieces.flatten().size)
        assertTrue(t.mainStrip.pieces.flatten().containsAll(listOf(BarItem.ADDRESS, BarItem.TABS, BarItem.MENU)))
        val far = SonderThemes.Plain.copy(strips = listOf(StripSpec(Edge.BOTTOM, listOf(listOf(BarItem.HOME, BarItem.BACK, BarItem.SHARE, BarItem.SEARCH), listOf(BarItem.ADDRESS))))).safe()
        assertTrue(far.strips.flatMap { it.pieces.flatten() }.containsAll(listOf(BarItem.ADDRESS, BarItem.TABS, BarItem.MENU)))
    }

    @Test
    fun buttonsMoveWithoutGettingLost() {
        all.forEach { t ->
            val spots = t.strips.flatMap { s -> s.pieces.flatten().map { s.edge to it } }
            BarItem.entries.forEach { item ->
                spots.forEach { (edge, next) ->
                    listOf(true, false).forEach { after ->
                        val n = t.moved(item, edge, next, after)
                        assertEquals("${t.name} $item $edge $next", n.strips, n.safe().strips)
                        if (n != t) assertTrue(n.strips.first { it.edge == edge }.pieces.any { item in it && next in it })
                    }
                }
                val w = t.without(item)
                assertEquals(w.strips, w.safe().strips)
            }
            Edge.entries.forEach { a ->
                Edge.entries.forEach { b -> t.turned(a, b).let { assertEquals("${t.name} $a $b", it.strips, it.safe().strips) } }
                t.withStrip(a).let { assertEquals("${t.name} + $a", it.strips, it.safe().strips) }
                t.withoutStrip(a).let { assertEquals("${t.name} - $a", it.strips, it.safe().strips) }
                BarItem.entries.forEach { i -> t.split(a, i).let { assertEquals("${t.name} / $a $i", it.strips, it.safe().strips) } }
            }
        }
    }

    @Test
    fun theSearchPageCanBeRead() {
        all.forEach { t ->
            listOf(true, false).forEach { dark ->
                val c = t.searchColors(dark)
                assertEquals(dark, c.dark)
                listOf(c.text, c.title, c.accent, c.visited, c.mute).forEach { ink ->
                    assertTrue("${t.name} $dark", contrast(ink, c.bg) >= 3.0 && contrast(ink, c.card) >= 3.0)
                }
            }
        }
        assertEquals(0xFF000000.toInt(), SonderThemes.Null.searchColors(true).card)
    }
}
