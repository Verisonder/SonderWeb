package com.verisonder.sonderweb.core

import java.text.Normalizer

/** What the list of themes can be narrowed to. Of one [group], either will do; of two groups, both. */
enum class ThemeFilter(val label: String, val group: Int) {
    OFFICIAL("Official", 0),
    LIKED("4 stars and up", 1),
    DARK("Dark", 2),
    LIGHT("Light", 2),
    BOTTOM("Bar at the bottom", 3),
    TOP("Bar at the top", 3),
    DOCK("Dock", 3),
    PICTURE("With a picture", 4),
    ;

    /** Whether [t] is one (null: SonderWeb's own look). */
    fun fits(t: ThemeSpec?, official: Boolean, stars: Float): Boolean {
        val dock = t != null && t.strips.any { it.edge == Edge.LEFT || it.edge == Edge.RIGHT }
        return when (this) {
            OFFICIAL -> official
            LIKED -> stars >= 4f
            // Many themes are both: they follow the phone.
            DARK -> t == null || t.colors.dark || t.other?.colors?.dark == true
            LIGHT -> t == null || !t.colors.dark || t.other?.colors?.dark == false
            BOTTOM -> t == null || !dock && t.mainStrip.edge == Edge.BOTTOM
            TOP -> t != null && !dock && t.mainStrip.edge == Edge.TOP
            DOCK -> dock
            PICTURE -> t?.start?.art == StartArt.PICTURE
        }
    }
}

object ThemeSearch {
    /** Whether a theme called [name] by [by], saying [about], has every word of [query] in it. */
    fun finds(query: String, name: String, by: String, about: String): Boolean {
        val words = plain(query).split(' ').filter { it.isNotEmpty() }
        if (words.isEmpty()) return true
        val text = plain("$name $by $about")
        return words.all { it in text }
    }

    fun fits(filters: Set<ThemeFilter>, t: ThemeSpec?, official: Boolean, stars: Float): Boolean =
        filters.groupBy { it.group }.values.all { group -> group.any { it.fits(t, official, stars) } }

    /** Without capitals and accents: "eté" finds "Été". */
    private fun plain(s: String): String =
        Normalizer.normalize(s, Normalizer.Form.NFD).filter { Character.getType(it) != Character.NON_SPACING_MARK.toInt() }.lowercase()
}
