package com.verisonder.sonderweb.data

import com.verisonder.sonderweb.core.BarItem
import com.verisonder.sonderweb.core.BehaviorSpec
import com.verisonder.sonderweb.core.ClockStyle
import com.verisonder.sonderweb.core.Edge
import com.verisonder.sonderweb.core.Fill
import com.verisonder.sonderweb.core.MOST_SHAPES
import com.verisonder.sonderweb.core.MenuItem
import com.verisonder.sonderweb.core.MenuSpec
import com.verisonder.sonderweb.core.MenuStyle
import com.verisonder.sonderweb.core.OtherColors
import com.verisonder.sonderweb.core.ResultStyle
import com.verisonder.sonderweb.core.SearchSpec
import com.verisonder.sonderweb.core.SettingsSpec
import com.verisonder.sonderweb.core.SettingsStyle
import com.verisonder.sonderweb.core.Shade
import com.verisonder.sonderweb.core.ShapeSpec
import com.verisonder.sonderweb.core.SiteLook
import com.verisonder.sonderweb.core.SitesStyle
import com.verisonder.sonderweb.core.StartArt
import com.verisonder.sonderweb.core.StartBlock
import com.verisonder.sonderweb.core.StartSpec
import com.verisonder.sonderweb.core.StripColor
import com.verisonder.sonderweb.core.StripSpec
import com.verisonder.sonderweb.core.SurfaceSpec
import com.verisonder.sonderweb.core.TabsSpec
import com.verisonder.sonderweb.core.TabsStyle
import com.verisonder.sonderweb.core.ThemeCode
import com.verisonder.sonderweb.core.ThemeColors
import com.verisonder.sonderweb.core.ThemeFont
import com.verisonder.sonderweb.core.ThemeIcons
import com.verisonder.sonderweb.core.ThemeRole
import com.verisonder.sonderweb.core.ThemeSpec
import com.verisonder.sonderweb.core.safe
import org.json.JSONArray
import org.json.JSONObject

/**
 * A theme as a file to save and share (JSON). Reading never trusts the file: names this version
 * doesn't know are skipped, missing values get the usual ones, and the result goes through [safe].
 */
object ThemeFile {
    private const val FORMAT = 1
    private const val MAX_CHARS = 64 * 1024

    fun write(t: ThemeSpec): String = json(t).toString(2)

    internal fun json(t: ThemeSpec): JSONObject = JSONObject()
        .put("sonderweb_theme", FORMAT)
        .put("id", t.id)
        .put("name", t.name)
        .put("author", t.author)
        .put("credit", t.credit)
        .put("link", t.link)
        .put("about", t.about)
        .put("colors", colors(t.colors))
        .put("surface", with(t.surface) {
            JSONObject().put("corner", corner).put("border", border).put("shade", shade.name).put("fill", fill.name)
        })
        .put("font", t.font.name)
        .put("font_file", t.fontFile)
        .put("icons", t.icons.name)
        .put("strips", JSONArray().also { all ->
            t.strips.forEach { s ->
                all.put(
                    JSONObject().put("edge", s.edge.name)
                        .put("pieces", JSONArray().also { p -> s.pieces.forEach { p.put(names(it)) } })
                        .put("color", s.color.name).put("floating", s.floating).put("margin", s.margin).put("height", s.height).put("corner", s.corner)
                        .put("labels", s.labels).put("wrap", s.wrap).put("hide_on_scroll", s.hideOnScroll),
                )
            }
        })
        .put("menu", with(t.menu) {
            JSONObject().put("style", style.name).put("tiles", names(tiles)).put("rows", names(rows))
                .put("columns", columns).put("tile_labels", tileLabels)
        })
        .put("tabs", with(t.tabs) {
            JSONObject().put("style", style.name).put("columns", columns).put("from_bottom", fromBottom).put("buttons", names(buttons))
        })
        .put("start", with(t.start) {
            JSONObject().put("blocks", names(blocks)).put("clock", clock.name).put("sites", sites.name).put("art", art.name)
                .put("art_color", if (artColor == 0) "" else hex(artColor)).put("picture", picture).put("sites_low", sitesLow)
                .put("site_icons", icons.name)
                .also { o -> if (shapes.isNotEmpty()) o.put("shapes", JSONArray().also { a -> shapes.forEach { a.put(shape(it)) } }) }
        })
        .put("settings", with(t.settings) {
            JSONObject().put("style", style.name).put("columns", columns).put("low", low)
        })
        .put("search", with(t.search) {
            JSONObject().put("results", results.name).put("accent_titles", accentTitles)
        })
        .put("behavior", with(t.behavior) {
            JSONObject().put("swipe_up_tabs", swipeUpTabs).put("hold_to_copy", holdToCopy).put("jumps", jumps)
        })
        .also { o ->
            t.other?.let { o.put("other", colors(it.colors).put("art_color", if (it.artColor == 0) "" else hex(it.artColor))) }
        }

    private fun shape(s: ShapeSpec) = JSONObject().put("path", s.path)
        .put("color", if (s.color == 0) s.role.name else hex(s.color)).put("alpha", s.alpha).put("stroke", s.stroke)

    private fun shape(o: JSONObject): ShapeSpec {
        val c = o.optString("color")
        return ShapeSpec(
            path = o.optString("path"),
            role = pick(c, ThemeRole.LINE),
            color = if (c.startsWith("#")) color(o, "color") else 0,
            alpha = o.optInt("alpha", 100),
            stroke = o.optInt("stroke", 0),
        )
    }

    /** The theme as text to edit (see [ThemeCode]), without what the app fills in itself. */
    fun code(t: ThemeSpec): String {
        val o = json(t)
        FILLED_IN.forEach { o.remove(it) }
        if (t.fontFile.isEmpty()) o.remove("font_file")
        if (t.start.picture.isEmpty()) o.getJSONObject("start").remove("picture")
        return ThemeCode.write(tree(o))
    }

    /** [text] as a theme that stays [t] by name of file and maker; null when [ThemeCode] finds
     *  something wrong with it. */
    fun fromCode(text: String, t: ThemeSpec): ThemeSpec? {
        if (ThemeCode.problem(text) != null) return null
        return runCatching {
            parse(JSONObject(text).put("sonderweb_theme", FORMAT).put("id", t.id).put("author", t.author).put("credit", t.credit).put("link", t.link).put("about", t.about))
        }.getOrNull()?.copy(id = t.id)
    }

    private val FILLED_IN = listOf("sonderweb_theme", "id", "author", "credit", "link", "about")

    private fun tree(v: Any?): Any? = when (v) {
        is JSONObject -> LinkedHashMap<String, Any?>().also { m -> v.keys().forEach { m[it] = tree(v.get(it)) } }
        is JSONArray -> (0 until v.length()).map { tree(v.get(it)) }
        else -> v
    }

    private fun colors(c: ThemeColors): JSONObject = with(c) {
        JSONObject().put("dark", dark).put("bg", hex(bg)).put("bar", hex(bar)).put("field", hex(field))
            .put("card", hex(card)).put("line", hex(line)).put("text", hex(text)).put("mute", hex(mute))
            .put("accent", hex(accent)).put("on_accent", hex(onAccent))
            .also { if (widget != 0) it.put("widget", hex(widget)) }
    }

    private fun colors(c: JSONObject) = ThemeColors(
        dark = c.optBoolean("dark"),
        bg = color(c, "bg"), bar = color(c, "bar"), field = color(c, "field"), card = color(c, "card"),
        line = color(c, "line"), text = color(c, "text"), mute = color(c, "mute"),
        accent = color(c, "accent"), onAccent = color(c, "on_accent"),
        widget = if (c.has("widget")) color(c, "widget") else 0,
    )

    /** The theme in [text], or null when it isn't one (or needs a newer SonderWeb). */
    fun read(text: String): ThemeSpec? {
        if (text.length > MAX_CHARS) return null
        return runCatching { parse(JSONObject(text)) }.getOrNull()
    }

    private fun parse(o: JSONObject): ThemeSpec? {
        if (o.optInt("sonderweb_theme", 0) !in 1..FORMAT) return null
        val surface = o.optJSONObject("surface") ?: JSONObject()
        val menu = o.optJSONObject("menu")
        val tabs = o.optJSONObject("tabs") ?: JSONObject()
        val start = o.optJSONObject("start")
        val strips = o.optJSONArray("strips") ?: JSONArray()
        return ThemeSpec(
            id = o.optString("id"),
            name = o.optString("name"),
            author = o.optString("author"),
            credit = o.optString("credit"),
            link = o.optString("link"),
            about = o.optString("about"),
            colors = colors(o.getJSONObject("colors")),
            surface = SurfaceSpec(
                corner = surface.optInt("corner", 20),
                border = surface.optInt("border", 0),
                shade = pick(surface.optString("shade"), Shade.SOFT),
                fill = pick(surface.optString("fill"), Fill.SOLID),
            ),
            font = pick(o.optString("font"), ThemeFont.INTER),
            fontFile = o.optString("font_file"),
            icons = pick(o.optString("icons"), ThemeIcons.SONDER),
            strips = (0 until minOf(strips.length(), 8)).mapNotNull { strips.optJSONObject(it) }.mapNotNull(::strip),
            menu = if (menu == null) MenuSpec() else MenuSpec(
                style = pick(menu.optString("style"), MenuStyle.CARD),
                tiles = list<MenuItem>(menu.optJSONArray("tiles")),
                rows = list<MenuItem>(menu.optJSONArray("rows")),
                columns = menu.optInt("columns", 5),
                tileLabels = menu.optBoolean("tile_labels"),
            ),
            tabs = TabsSpec(
                style = pick(tabs.optString("style"), TabsStyle.GRID),
                columns = tabs.optInt("columns", 2),
                fromBottom = tabs.optBoolean("from_bottom"),
                buttons = list<BarItem>(tabs.optJSONArray("buttons")),
            ),
            start = if (start == null) StartSpec() else StartSpec(
                blocks = list<StartBlock>(start.optJSONArray("blocks")),
                clock = pick(start.optString("clock"), ClockStyle.LINE),
                sites = pick(start.optString("sites"), SitesStyle.TILES),
                art = pick(start.optString("art"), StartArt.NONE),
                artColor = if (start.optString("art_color").isEmpty()) 0 else color(start, "art_color"),
                picture = start.optString("picture"),
                sitesLow = start.optBoolean("sites_low"),
                icons = pick(start.optString("site_icons"), SiteLook.OWN),
                shapes = (start.optJSONArray("shapes") ?: JSONArray()).let { a -> (0 until minOf(a.length(), MOST_SHAPES)).mapNotNull { a.optJSONObject(it) }.map(::shape) },
            ),
            settings = (o.optJSONObject("settings") ?: JSONObject()).let {
                SettingsSpec(pick(it.optString("style"), SettingsStyle.LIST), it.optInt("columns", 2), it.optBoolean("low"))
            },
            search = (o.optJSONObject("search") ?: JSONObject()).let {
                SearchSpec(pick(it.optString("results"), ResultStyle.CARDS), it.optBoolean("accent_titles", true))
            },
            behavior = (o.optJSONObject("behavior") ?: JSONObject()).let {
                BehaviorSpec(it.optBoolean("swipe_up_tabs"), it.optBoolean("hold_to_copy"), it.optBoolean("jumps"))
            },
            other = o.optJSONObject("other")?.let { OtherColors(colors(it), if (it.optString("art_color").isEmpty()) 0 else color(it, "art_color")) },
        ).safe()
    }

    private fun strip(s: JSONObject): StripSpec? {
        val edge = Edge.entries.firstOrNull { it.name == s.optString("edge") } ?: return null
        val pieces = s.optJSONArray("pieces") ?: return null
        return StripSpec(
            edge = edge,
            pieces = (0 until minOf(pieces.length(), 8)).map { list<BarItem>(pieces.optJSONArray(it)) },
            color = pick(s.optString("color"), StripColor.BAR),
            floating = s.optBoolean("floating"),
            margin = s.optInt("margin", 12),
            height = s.optInt("height", 56),
            corner = s.optInt("corner", 28),
            labels = s.optBoolean("labels"),
            wrap = s.optBoolean("wrap"),
            hideOnScroll = s.optBoolean("hide_on_scroll", true),
        )
    }

    private fun hex(c: Int) = "#%06X".format(c and 0xFFFFFF)

    private fun color(o: JSONObject, key: String): Int {
        val v = o.getString(key)
        require(v.length == 7 && v[0] == '#') { "Not a colour: $key" }
        return 0xFF000000.toInt() or v.substring(1).toInt(16)
    }

    private fun names(items: List<Enum<*>>) = JSONArray().also { a -> items.forEach { a.put(it.name) } }

    private inline fun <reified T : Enum<T>> pick(name: String, usual: T): T =
        enumValues<T>().firstOrNull { it.name == name } ?: usual

    private inline fun <reified T : Enum<T>> list(a: JSONArray?): List<T> {
        if (a == null) return emptyList()
        return (0 until minOf(a.length(), 40)).mapNotNull { i -> enumValues<T>().firstOrNull { it.name == a.optString(i) } }
    }
}
