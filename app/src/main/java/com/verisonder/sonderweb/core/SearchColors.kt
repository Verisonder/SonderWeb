package com.verisonder.sonderweb.core

/** The search page's colours in one set (light or dark) of a theme, all of them readable. */
data class SearchColors(
    val dark: Boolean,
    val bg: Int,
    val card: Int,
    val field: Int,
    val line: Int,
    val text: Int,
    val mute: Int,
    val accent: Int,
    val title: Int,
    val visited: Int,
)

/** The [dark] or light set for the search page. (A theme with only one set has that one twice.) */
fun ThemeSpec.searchColors(dark: Boolean): SearchColors {
    val c = shown(dark).colors
    // Without filled boxes the results are on the page itself.
    val card = if (search.results == ResultStyle.LINES) c.bg else c.card
    fun reads(color: Int) = minOf(contrast(color, c.bg), contrast(color, card)) >= 3.0
    // An accent made for buttons can be too pale to write with.
    val accent = if (reads(c.accent)) c.accent else c.text
    val title = if (search.accentTitles) accent else c.text
    val visited = blend(title, c.mute, 0.6f)
    return SearchColors(
        dark = c.dark, bg = c.bg, card = card, field = c.field, line = c.line, text = c.text, mute = c.mute,
        accent = accent, title = title, visited = if (reads(visited)) visited else c.mute,
    )
}
