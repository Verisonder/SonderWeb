package com.verisonder.sonderweb.core

/**
 * A theme written as text (Make your own › Code). It looks like code, but nothing in it ever runs:
 * it's a list of values, and each has to be one that [RULES] knows. Anything else, a script, an
 * address to load, a file, a name that isn't there, is an error with its line, and the theme stays
 * as it was.
 */
object ThemeCode {
    const val MAX_CHARS = 64 * 1024
    private const val MAX_DEPTH = 8
    private const val MAX_PARTS = 4000

    /** Something wrong between [from] and [to]; [fix] puts it right with one tap. */
    class Problem(val from: Int, val to: Int, val message: String, val fix: Fix? = null)

    /** Puts [text] in the place of what's between [from] and [to]. */
    class Fix(val label: String, val from: Int, val to: Int, val text: String)

    // ---- What a theme can hold ----

    sealed class Rule
    object Flag : Rule()
    object Shade6 : Rule()
    class Whole(val min: Int, val max: Int) : Rule()
    class Words(val max: Int) : Rule()
    object Link : Rule()
    class Pick(val names: List<String>, val what: String) : Rule()
    class Many(val of: Rule, val max: Int) : Rule()
    class Group(val fields: Map<String, Rule>, val needed: Set<String> = emptySet()) : Rule()
    class FileName(val ending: String) : Rule()
    object Path : Rule()
    object RoleOrColor : Rule()

    private inline fun <reified T : Enum<T>> pick(what: String) = Pick(enumValues<T>().map { it.name }, what)

    private fun colors(vararg more: Pair<String, Rule>): Group {
        val names = listOf("bg", "bar", "field", "card", "line", "text", "mute", "accent", "on_accent")
        return Group(mapOf<String, Rule>("dark" to Flag) + names.associateWith { Shade6 } + ("widget" to Shade6) + more, names.toSet() + "dark")
    }

    private val button = pick<BarItem>("button")
    private val option = pick<MenuItem>("menu option")

    val RULES = Group(
        mapOf(
            "sonderweb_theme" to Whole(1, 1),
            "id" to Words(40),
            "name" to Words(32),
            "author" to Words(32),
            "credit" to Words(60),
            "link" to Link,
            "about" to Words(300),
            "colors" to colors(),
            "other" to colors("art_color" to Shade6),
            "surface" to Group(mapOf("corner" to Whole(0, 40), "border" to Whole(0, 4), "shade" to pick<Shade>("shadow"), "fill" to pick<Fill>("fill"))),
            "font" to pick<ThemeFont>("font"),
            "font_file" to FileName("ttf"),
            "icons" to pick<ThemeIcons>("icon set"),
            "strips" to Many(
                Group(
                    mapOf(
                        "edge" to pick<Edge>("edge"),
                        "pieces" to Many(Many(button, 8), 3),
                        "color" to pick<StripColor>("bar colour"),
                        "floating" to Flag,
                        "margin" to Whole(0, 32),
                        "height" to Whole(44, 88),
                        "corner" to Whole(0, 44),
                        "labels" to Flag,
                        "wrap" to Flag,
                        "hide_on_scroll" to Flag,
                    ),
                    setOf("edge", "pieces"),
                ),
                4,
            ),
            "menu" to Group(
                mapOf("style" to pick<MenuStyle>("menu style"), "tiles" to Many(option, 20), "rows" to Many(option, 20), "columns" to Whole(2, 6), "tile_labels" to Flag),
            ),
            "tabs" to Group(mapOf("style" to pick<TabsStyle>("tab list style"), "columns" to Whole(1, 3), "from_bottom" to Flag, "buttons" to Many(button, 6))),
            "start" to Group(
                mapOf(
                    "blocks" to Many(pick<StartBlock>("part of the start page"), 5),
                    "clock" to pick<ClockStyle>("clock"),
                    "sites" to pick<SitesStyle>("way to show sites"),
                    "site_icons" to pick<SiteLook>("icon look"),
                    "sites_low" to Flag,
                    "art" to pick<StartArt>("drawing"),
                    "art_color" to Shade6,
                    "picture" to FileName("jpg"),
                    "shapes" to Many(
                        Group(mapOf("path" to Path, "color" to RoleOrColor, "alpha" to Whole(0, 100), "stroke" to Whole(0, 40)), setOf("path")),
                        MOST_SHAPES,
                    ),
                ),
            ),
            "settings" to Group(mapOf("style" to pick<SettingsStyle>("settings style"), "columns" to Whole(2, 4), "low" to Flag)),
            "search" to Group(mapOf("results" to pick<ResultStyle>("way to show results"), "accent_titles" to Flag)),
            "behavior" to Group(mapOf("swipe_up_tabs" to Flag, "hold_to_copy" to Flag, "jumps" to Flag)),
        ),
        setOf("colors", "strips"),
    )

    // ---- Reading ----

    private sealed class Part { abstract val from: Int; abstract val to: Int }
    private class Entry(val key: Text, val value: Part)
    private class Obj(override val from: Int, override val to: Int, val entries: List<Entry>) : Part()
    private class Arr(override val from: Int, override val to: Int, val items: List<Part>) : Part()
    private class Text(override val from: Int, override val to: Int, val value: String) : Part()
    private class Num(override val from: Int, override val to: Int, val value: Double) : Part()
    private class Bool(override val from: Int, override val to: Int) : Part()

    private class Stop(val problem: Problem) : Exception() {
        // Only carries the problem: no need to collect where it came from.
        override fun fillInStackTrace(): Throwable = this
    }

    private class Reader(val s: String) {
        var i = 0
        var parts = 0

        /** The end of what was read last, to put a missing comma right behind it. */
        var last = 0

        fun fail(from: Int, to: Int, message: String, fix: Fix? = null): Nothing = throw Stop(Problem(from, maxOf(to, from + 1).coerceAtMost(maxOf(s.length, from)), message, fix))

        fun space() {
            while (i < s.length && (s[i] == ' ' || s[i] == '\n' || s[i] == '\t' || s[i] == '\r')) i++
        }

        fun whole(): Part {
            space()
            if (i >= s.length || s[i] != '{') fail(i, i + 1, "A theme starts with {")
            val v = value(0)
            space()
            if (i < s.length) fail(i, s.length, "The theme ends before this", Fix("Remove the rest", i, s.length, ""))
            return v
        }

        private fun value(depth: Int): Part {
            if (++parts > MAX_PARTS) fail(i, i + 1, "This is too much for a theme")
            if (depth > MAX_DEPTH) fail(i, i + 1, "Too many brackets inside each other")
            space()
            if (i >= s.length) fail(last, last, "Something is missing at the end")
            val v = when (val c = s[i]) {
                '{' -> obj(depth)
                '[' -> arr(depth)
                '"' -> text()
                else -> if (c == '-' || c in '0'..'9') number() else word()
            }
            last = v.to
            return v
        }

        private fun obj(depth: Int): Obj {
            val from = i++
            val all = ArrayList<Entry>()
            val seen = HashSet<String>()
            while (true) {
                space()
                if (i >= s.length) fail(from, from + 1, "This { is never closed", Fix("Add }", s.length, s.length, "\n}"))
                if (s[i] == '}') {
                    if (all.isNotEmpty() && comma(last) >= 0) extra()
                    i++
                    return Obj(from, i, all)
                }
                if (all.isNotEmpty()) between('}')
                if (s[i] != '"') {
                    val end = wordEnd(i)
                    if (end > i) fail(i, end, "${show(s.substring(i, end))} needs quotes", Fix("Add quotes", i, end, "\"${s.substring(i, end)}\""))
                    fail(i, i + 1, "A name in quotes should be here")
                }
                val key = text()
                last = key.to
                if (!seen.add(key.value)) fail(key.from, key.to, "${show(key.value)} is here twice")
                space()
                if (i >= s.length || s[i] != ':') fail(key.from, key.to, "A : is missing after ${show(key.value)}", Fix("Add :", key.to, key.to, ":"))
                i++
                last = i
                all += Entry(key, value(depth + 1))
            }
        }

        private fun arr(depth: Int): Arr {
            val from = i++
            val all = ArrayList<Part>()
            while (true) {
                space()
                if (i >= s.length) fail(from, from + 1, "This [ is never closed", Fix("Add ]", last.coerceAtLeast(from + 1), last.coerceAtLeast(from + 1), "]"))
                if (s[i] == ']') {
                    if (all.isNotEmpty() && comma(last) >= 0) extra()
                    i++
                    return Arr(from, i, all)
                }
                if (all.isNotEmpty()) between(']')
                all += value(depth + 1)
            }
        }

        /** Where the comma behind [at] is, or -1. */
        private fun comma(at: Int): Int {
            var k = at
            while (k < s.length && s[k].isWhitespace()) k++
            return if (k < s.length && s[k] == ',') k else -1
        }

        private fun extra() {
            val c = comma(last)
            fail(c, c + 1, "There\u2019s a comma too many", Fix("Remove it", c, c + 1, ""))
        }

        /** The comma between two things; leaves [i] at the second. */
        private fun between(close: Char) {
            if (s[i] != ',') {
                val wrong = if (close == '}') ']' else '}'
                if (s[i] == wrong) fail(i, i + 1, "This should be $close", Fix("Use $close", i, i + 1, "$close"))
                fail(i, i + 1, "A comma is missing before this", Fix("Add it", last, last, ","))
            }
            val c = i++
            space()
            if (i < s.length && s[i] == ',') fail(i, i + 1, "There\u2019s a comma too many", Fix("Remove it", i, i + 1, ""))
            if (i < s.length && s[i] == close) fail(c, c + 1, "There\u2019s a comma too many", Fix("Remove it", c, c + 1, ""))
            if (i >= s.length) fail(c, c + 1, "Something is missing after this comma")
        }

        private fun text(): Text {
            val from = i++
            val out = StringBuilder()
            while (true) {
                if (i >= s.length || s[i] == '\n') {
                    var end = i
                    while (end > from + 1 && s[end - 1] in " \r,]}") end--
                    fail(from, i, "This text has no closing quote", Fix("Add it", end, end, "\""))
                }
                val c = s[i++]
                when {
                    c == '"' -> return Text(from, i, out.toString())
                    c != '\\' -> out.append(c)
                    i >= s.length -> Unit
                    else -> when (val e = s[i++]) {
                        '"', '\\', '/' -> out.append(e)
                        'n' -> out.append('\n')
                        't' -> out.append('\t')
                        'r' -> out.append('\r')
                        'b', 'f' -> Unit
                        'u' -> {
                            val hex = s.substring(i, minOf(i + 4, s.length))
                            if (!hex.matches(Regex("[0-9a-fA-F]{4}"))) fail(i - 2, i, "\\u needs four digits after it")
                            out.append(hex.toInt(16).toChar())
                            i += 4
                        }
                        else -> fail(i - 2, i, "\\$e means nothing here", Fix("Remove \\", i - 2, i - 1, ""))
                    }
                }
            }
        }

        private fun number(): Num {
            val from = i
            if (s[i] == '-') i++
            while (i < s.length && (s[i] in '0'..'9' || s[i] == '.' || s[i] == 'e' || s[i] == 'E')) i++
            val raw = s.substring(from, i)
            if (!raw.matches(Regex("-?(0|[1-9][0-9]{0,8})(\\.[0-9]{1,8})?"))) fail(from, i, "${show(raw)} isn\u2019t a number")
            return Num(from, i, raw.toDouble())
        }

        private fun wordEnd(at: Int): Int {
            var k = at
            while (k < s.length && (s[k].isLetterOrDigit() || s[k] in "_#-.")) k++
            return k
        }

        private fun word(): Part {
            val end = wordEnd(i)
            val w = s.substring(i, end)
            val from = i
            if (w == "true" || w == "false") {
                i = end
                return Bool(from, end)
            }
            if (w.isEmpty()) fail(i, i + 1, "${show(s[i].toString())} can\u2019t be here")
            val low = w.lowercase()
            if (low == "true" || low == "false") fail(i, end, "This is written small", Fix("Use $low", i, end, low))
            fail(i, end, "${show(w)} needs quotes", Fix("Add quotes", i, end, "\"$w\""))
        }
    }

    private fun show(s: String) = "\u201C" + (if (s.length > 24) s.take(23) + "\u2026" else s) + "\u201D"

    /** The first thing wrong in [text]; null when it's a theme. */
    fun problem(text: String): Problem? {
        if (text.length > MAX_CHARS) return Problem(0, 1, "This is too long for a theme")
        return try {
            check(Reader(text).whole(), RULES, "theme")
        } catch (e: Stop) {
            e.problem
        }
    }

    private fun check(p: Part, rule: Rule, name: String): Problem? {
        fun wrong(message: String, fix: Fix? = null) = Problem(p.from, p.to, message, fix)
        fun use(value: String) = Fix("Use $value", p.from, p.to, value)
        return when (rule) {
            Flag -> if (p is Bool) null else wrong("${show(name)} is true or false", use("true"))
            Shade6 -> when {
                p is Text && (isColor(p.value) || p.value.isEmpty() && name == "art_color") -> null
                else -> wrong("${show(name)} is a colour like \"#1A73E8\"", (p as? Text)?.let { longer(it.value) }?.let { Fix("Use $it", p.from, p.to, "\"$it\"") })
            }
            is Whole -> when {
                p !is Num -> wrong("${show(name)} is a number, ${rule.min} to ${rule.max}", use("${rule.min}"))
                p.value != Math.rint(p.value) -> wrong("${show(name)} is a whole number", use("${Math.rint(p.value).toInt().coerceIn(rule.min, rule.max)}"))
                p.value < rule.min || p.value > rule.max -> wrong("${show(name)} goes from ${rule.min} to ${rule.max}", use("${p.value.toInt().coerceIn(rule.min, rule.max)}"))
                else -> null
            }
            is Words -> if (p !is Text) wrong("${show(name)} is text, in quotes") else if (p.value.length > rule.max) wrong("${show(name)} can have ${rule.max} letters at most") else null
            Link -> if (p is Text && (p.value.isEmpty() || p.value.startsWith("https://") && p.value.length <= 300 && p.value.none { it.isWhitespace() || it == '"' || it == '<' })) null else wrong("${show(name)} is an address that starts with https://", Fix("Leave it empty", p.from, p.to, "\"\""))
            is Pick -> named(p, rule)
            is FileName -> if (p is Text && (p.value.isEmpty() || isThemeFile(p.value) && p.value.endsWith("." + rule.ending))) null else wrong("Add your own ${if (rule.ending == "ttf") "font" else "picture"} in Basic: its name comes here by itself", Fix("Leave it empty", p.from, p.to, "\"\""))
            Path -> if (p !is Text) wrong("${show(name)} is the d of an SVG path, in quotes") else SvgPath.problem(p.value)?.let { wrong(it) }
            RoleOrColor -> if (p is Text && isColor(p.value)) null else named(p, Pick(ThemeRole.entries.map { it.name }, "colour of the theme"))
            is Many -> when {
                p !is Arr -> wrong("${show(name)} is a list, in [ ]")
                p.items.size > rule.max -> Problem(p.items[rule.max].from, p.items[rule.max].to, "${show(name)} can have ${rule.max} at most")
                else -> p.items.firstNotNullOfOrNull { check(it, rule.of, name) }
            }
            is Group -> {
                if (p !is Obj) return wrong("${show(name)} is a group, in { }")
                p.entries.forEach { e ->
                    val known = rule.fields[e.key.value]
                    if (known == null) {
                        val near = nearest(e.key.value, rule.fields.keys)
                        return Problem(
                            e.key.from, e.key.to,
                            "A theme has no ${show(e.key.value)}" + if (name == "theme") "" else " in ${show(name)}",
                            near?.let { Fix("Use $it", e.key.from, e.key.to, "\"$it\"") },
                        )
                    }
                    check(e.value, known, e.key.value)?.let { return it }
                }
                val missing = rule.needed.firstOrNull { n -> p.entries.none { it.key.value == n } } ?: return null
                Problem(p.from, p.from + 1, "${show(missing)} is missing here", Fix("Add it", p.from + 1, p.from + 1, "\"$missing\": ${sample(rule.fields.getValue(missing))}" + if (p.entries.isEmpty()) "" else ", "))
            }
        }
    }

    private fun named(p: Part, rule: Pick): Problem? {
        if (p is Text && p.value in rule.names) return null
        if (p !is Text) return Problem(p.from, p.to, "The name of a ${rule.what} should be here, in quotes")
        val near = nearest(p.value, rule.names)
        return Problem(p.from, p.to, "No ${rule.what} is called ${show(p.value)}", near?.let { Fix("Use $it", p.from, p.to, "\"$it\"") })
    }

    private fun isColor(s: String) = s.length == 7 && s[0] == '#' && s.drop(1).all { it in '0'..'9' || it in 'a'..'f' || it in 'A'..'F' }

    /** The full form of a colour written short or without its #. */
    private fun longer(s: String): String? {
        val h = s.trim().removePrefix("#")
        val full = if (h.length == 3) h.map { "$it$it" }.joinToString("") else h.take(6)
        return ("#" + full.uppercase()).takeIf { isColor(it) }
    }

    /** The one of [names] that was probably meant. */
    private fun nearest(word: String, names: Collection<String>): String? {
        val w = word.take(40).lowercase().replace('-', '_').replace(' ', '_')
        if (w.isEmpty()) return null
        val best = names.minByOrNull { distance(w, it.lowercase()) } ?: return null
        return best.takeIf { distance(w, it.lowercase()) <= maxOf(1, w.length / 3) }
    }

    private fun distance(a: String, b: String): Int {
        var row = IntArray(b.length + 1) { it }
        for (i in 1..a.length) {
            val next = IntArray(b.length + 1)
            next[0] = i
            for (j in 1..b.length) next[j] = minOf(row[j] + 1, next[j - 1] + 1, row[j - 1] + if (a[i - 1] == b[j - 1]) 0 else 1)
            row = next
        }
        return row[b.length]
    }

    /** Something that's allowed, to start from. */
    private fun sample(r: Rule): String = when (r) {
        Flag -> "true"
        Shade6 -> "\"#888888\""
        is Whole -> "${r.min}"
        is Words, Link, is FileName -> "\"\""
        is Pick -> "\"${r.names.first()}\""
        is Many -> "[]"
        is Group -> "{" + r.needed.joinToString(", ") { "\"$it\": " + sample(r.fields.getValue(it)) } + "}"
        Path -> "\"M0 600 C120 520 270 680 392 600 V780 H0 Z\""
        RoleOrColor -> "\"ACCENT\""
    }

    // ---- What could come at the cursor ----

    /** Put in with one tap: [text] in the place of [from] to [to]; the cursor goes to [cursor]. */
    class Hint(val label: String, val from: Int, val to: Int, val text: String, val cursor: Int)

    private class Frame(val rule: Rule?, val list: Boolean) {
        var key: String? = null
        val used = ArrayList<String>()
    }

    /** What fits where the cursor is, in a text that may well be half finished. */
    fun hints(text: String, cursor: Int): List<Hint> {
        val at = cursor.coerceIn(0, text.length)
        if (text.length > MAX_CHARS) return emptyList()
        val stack = ArrayList<Frame>()
        var i = 0
        var word: IntRange? = null
        var before = ' '
        // (Not deeper than a theme goes: a wall of brackets doesn't matter here.)
        while (i < at && stack.size < 40) {
            val c = text[i]
            if (c == '"') {
                val from = i++
                while (i < text.length && text[i] != '"' && text[i] != '\n') i += if (text[i] == '\\') 2 else 1
                val end = minOf(if (i < text.length && text[i] == '"') i + 1 else i, text.length)
                if (at < end || at == end && text[end - 1] != '"') {
                    word = from until end
                    break
                }
                if (at == end) word = from until end
                val top = stack.lastOrNull()
                if (top != null && !top.list && before != ':') {
                    top.key = text.substring(from + 1, maxOf(from + 1, end - 1))
                    if (word == null) top.used += top.key!!
                }
                i = end
                if (word == null) before = '"'
                continue
            }
            when (c) {
                '{', '[' -> {
                    val up = stack.lastOrNull()
                    val r = if (up == null) RULES else if (up.list) (up.rule as? Many)?.of else (up.rule as? Group)?.fields?.get(up.key)
                    stack += Frame(r, c == '[')
                }
                '}', ']' -> stack.removeLastOrNull()
                ',' -> stack.lastOrNull()?.key = null
            }
            if (!c.isWhitespace()) before = c
            i++
        }
        val top = stack.lastOrNull() ?: return emptyList()
        val w = word
        val from = w?.first ?: wordStart(text, at)
        val to = w?.let { it.last + 1 } ?: wordStop(text, at)
        val prior = text.substring(0, from).trimEnd().lastOrNull() ?: ' '
        val after = text.substring(to).trimStart().firstOrNull() ?: ' '
        val fresh = from == to
        val lead = if (fresh && prior !in "{[,:") ", " else ""
        val tail = if (fresh && after !in "}],") ", " else ""
        fun hint(label: String, value: String) = Hint(label, from, to, lead + value + tail, from + lead.length + value.length)

        if (!top.list && prior != ':') {
            val fields = (top.rule as? Group)?.fields ?: return emptyList()
            // A name that's there already gets another one; a new one brings a value along.
            val named = !fresh && after == ':'
            val all = usedAround(text, top, at)
            return fields.filter { (k, _) -> k !in all && k !in HIDDEN }.map { (k, r) ->
                if (named) hint(k, "\"$k\"") else hint(k, "\"$k\": ${sample(r)}")
            }
        }
        val rule = if (top.list) (top.rule as? Many)?.of else (top.rule as? Group)?.fields?.get(top.key)
        return when (rule) {
            Flag -> listOf("true", "false").map { hint(it, it) }
            is Pick -> rule.names.map { hint(it, "\"$it\"") }
            RoleOrColor -> ThemeRole.entries.map { hint(it.name, "\"${it.name}\"") }
            is Whole -> listOf(rule.min, (rule.min + rule.max) / 2, rule.max).distinct().map { hint("$it", "$it") }
            is Group -> if (fresh) listOf(hint("{ }", sample(rule))) else emptyList()
            is Many -> if (fresh) listOf(hint("[ ]", "[]")) else emptyList()
            else -> emptyList()
        }
    }

    /** For files only; the app fills these in. */
    private val HIDDEN = setOf("sonderweb_theme", "id", "author", "credit", "link", "about", "font_file", "picture")

    /** The names [f] has before the cursor, and the ones that follow it in the same brackets. */
    private fun usedAround(text: String, f: Frame, at: Int): Set<String> {
        val all = f.used.toHashSet()
        var depth = 0
        var i = at
        while (i < text.length && depth >= 0) {
            when (text[i]) {
                '{', '[' -> depth++
                '}', ']' -> depth--
                '"' -> {
                    val from = ++i
                    while (i < text.length && text[i] != '"' && text[i] != '\n') i += if (text[i] == '\\') 2 else 1
                    if (i > text.length) return all
                    var k = i + 1
                    while (k < text.length && text[k] == ' ') k++
                    if (depth == 0 && k < text.length && text[k] == ':') all += text.substring(from, minOf(i, text.length))
                }
            }
            i++
        }
        return all
    }

    private fun wordStart(s: String, at: Int): Int {
        var k = at
        while (k > 0 && (s[k - 1].isLetterOrDigit() || s[k - 1] in "_.-")) k--
        return k
    }

    private fun wordStop(s: String, at: Int): Int {
        var k = at
        while (k < s.length && (s[k].isLetterOrDigit() || s[k] in "_.-")) k++
        return k
    }

    // ---- Writing ----

    /** [value] (maps, lists, text, numbers, true and false) as text to edit: short things stay on one line. */
    fun write(value: Any?, indent: String = ""): String {
        val line = flat(value)
        if (indent.isNotEmpty() && line.length + indent.length <= 44) return line
        val inner = "$indent  "
        return when (value) {
            is Map<*, *> -> value.entries.joinToString(",\n", "{\n", "\n$indent}") { (k, v) -> inner + quote("$k") + ": " + write(v, inner) }
            is List<*> -> if (value.all { it !is Map<*, *> && it !is List<*> }) {
                // Names: as many to a line as fit.
                val rows = ArrayList<StringBuilder>()
                value.forEachIndexed { n, v ->
                    val w = flat(v) + if (n < value.size - 1) "," else ""
                    val r = rows.lastOrNull()
                    if (r == null || r.length + w.length + 1 > 40) rows += StringBuilder(w) else r.append(' ').append(w)
                }
                rows.joinToString("\n", "[\n", "\n$indent]") { inner + it }
            } else {
                value.joinToString(",\n", "[\n", "\n$indent]") { inner + write(it, inner) }
            }
            else -> line
        }
    }

    private fun flat(value: Any?): String = when (value) {
        is Map<*, *> -> if (value.isEmpty()) "{}" else value.entries.joinToString(", ", "{ ", " }") { (k, v) -> quote("$k") + ": " + flat(v) }
        is List<*> -> value.joinToString(", ", "[", "]") { flat(it) }
        is String -> quote(value)
        else -> "$value"
    }

    private fun quote(s: String): String = buildString {
        append('"')
        s.forEach { c ->
            when {
                c == '"' || c == '\\' -> append('\\').append(c)
                c < ' ' -> append("\\u%04x".format(c.code))
                else -> append(c)
            }
        }
        append('"')
    }

    // ---- Colouring ----

    enum class Ink { NAME, TEXT, NUMBER, WORD }

    /** What to colour in [text], in order. */
    fun inks(text: String): List<Triple<Int, Int, Ink>> {
        val out = ArrayList<Triple<Int, Int, Ink>>()
        if (text.length > MAX_CHARS) return out
        var i = 0
        while (i < text.length) {
            val c = text[i]
            val from = i
            if (c == '"') {
                i++
                while (i < text.length && text[i] != '"' && text[i] != '\n') i += if (text[i] == '\\') 2 else 1
                i = minOf(if (i < text.length && text[i] == '"') i + 1 else i, text.length)
                var k = i
                while (k < text.length && text[k] == ' ') k++
                out += Triple(from, i, if (k < text.length && text[k] == ':') Ink.NAME else Ink.TEXT)
            } else if (c.isLetterOrDigit() || c == '-') {
                while (i < text.length && (text[i].isLetterOrDigit() || text[i] == '.' || text[i] == '-' || text[i] == '_')) i++
                out += Triple(from, i, if (c == '-' || c in '0'..'9') Ink.NUMBER else Ink.WORD)
            } else {
                i++
            }
        }
        return out
    }
}
