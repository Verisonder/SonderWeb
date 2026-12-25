package com.verisonder.sonderweb.core

/**
 * The d of an SVG path, read strictly: letters for lines and curves with their numbers, nothing
 * else. What comes out is written anew from those numbers, so nothing of the original text is used.
 */
object SvgPath {
    /** The screen shapes are drawn on; it's scaled to the real one. */
    const val WIDE = 392
    const val HIGH = 780

    const val MAX_CHARS = 6000
    private const val MAX_STEPS = 600
    private const val FAR = 10_000.0

    /** How many numbers each letter takes. */
    private fun takes(letter: Char): Int = when (letter.lowercaseChar()) {
        'm', 'l', 't' -> 2
        'h', 'v' -> 1
        's', 'q' -> 4
        'c' -> 6
        'a' -> 7
        'z' -> 0
        else -> -1
    }

    /** [d] tidied up, or null when it isn't a path. */
    fun clean(d: String): String? = if (problem(d) == null) build(d) else null

    /** What's wrong with [d]; null when it can be drawn. */
    fun problem(d: String): String? {
        if (d.length > MAX_CHARS) return "This shape is too long ($MAX_CHARS characters at most)"
        val odd = d.firstOrNull { takes(it) < 0 && !it.isDigit0() && it !in " ,.-+eE\n\t\r" }
        if (odd != null) return "\u201C$odd\u201D can\u2019t be in a shape: only the letters M L H V C S Q T A Z and numbers"
        if (d.trim().firstOrNull()?.lowercaseChar() != 'm') return "A shape starts with M and two numbers"
        return if (build(d) == null) "This shape doesn\u2019t add up: a letter has too few or too many numbers" else null
    }

    private fun Char.isDigit0() = this in '0'..'9'

    private fun build(d: String): String? {
        val out = StringBuilder()
        var i = 0
        var steps = 0
        fun skip() {
            while (i < d.length && (d[i] == ',' || d[i].isWhitespace())) i++
        }
        // A 0 or 1 of an arc can stand against the next number: a11 0 01.5 2.
        fun flag(): Double? {
            skip()
            if (i >= d.length || d[i] != '0' && d[i] != '1') return null
            return (d[i++] - '0').toDouble()
        }
        fun number(): Double? {
            skip()
            val from = i
            if (i < d.length && (d[i] == '-' || d[i] == '+')) i++
            var digits = 0
            while (i < d.length && d[i].isDigit0()) { i++; digits++ }
            if (i < d.length && d[i] == '.') {
                i++
                while (i < d.length && d[i].isDigit0()) { i++; digits++ }
            }
            if (digits == 0) return null
            if (i < d.length && (d[i] == 'e' || d[i] == 'E')) {
                i++
                if (i < d.length && (d[i] == '-' || d[i] == '+')) i++
                val at = i
                while (i < d.length && d[i].isDigit0()) i++
                if (i == at) return null
            }
            val v = d.substring(from, i).toDoubleOrNull() ?: return null
            return v.takeIf { it > -FAR && it < FAR }
        }
        while (true) {
            skip()
            if (i >= d.length) break
            val letter = d[i++]
            val n = takes(letter)
            if (n < 0) return null
            if (steps == 0 && letter.lowercaseChar() != 'm') return null
            if (n == 0) {
                if (++steps > MAX_STEPS) return null
                out.append(letter)
                continue
            }
            var first = true
            while (true) {
                skip()
                val more = i < d.length && (d[i].isDigit0() || d[i] in ".-+")
                if (!more) {
                    if (first) return null
                    break
                }
                if (++steps > MAX_STEPS) return null
                // After a first M, more pairs are lines.
                out.append(if (first) letter else if (letter == 'M') 'L' else if (letter == 'm') 'l' else letter)
                for (k in 0 until n) {
                    val v = (if (n == 7 && (k == 3 || k == 4)) flag() else number()) ?: return null
                    val whole = Math.round(v * 100)
                    if (k > 0) out.append(' ')
                    if (whole < 0) out.append('-')
                    out.append(Math.abs(whole) / 100)
                    val rest = (Math.abs(whole) % 100).toInt()
                    if (rest != 0) out.append('.').append(if (rest < 10) "0$rest" else if (rest % 10 == 0) "${rest / 10}" else "$rest")
                }
                first = false
            }
        }
        return out.toString().ifEmpty { null }
    }
}
