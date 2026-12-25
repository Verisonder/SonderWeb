package com.verisonder.sonderweb.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Build
import android.util.Base64
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.asImageBitmap
import com.verisonder.sonderweb.browser.Browser
import com.verisonder.sonderweb.core.SonderThemes
import com.verisonder.sonderweb.core.StartArt
import com.verisonder.sonderweb.core.ThemeFont
import com.verisonder.sonderweb.core.ThemeSpec
import com.verisonder.sonderweb.core.safe
import com.verisonder.sonderweb.sync.Secrets
import java.io.ByteArrayOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.security.MessageDigest
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

/** A theme somebody shared, as the list has it. [n] is its number there. */
data class SharedTheme(
    val n: Int,
    val theme: ThemeSpec,
    val by: String,
    val at: String,
    val stars: Float,
    val votes: Int,
    /** Reported by several people, waiting for the owner. */
    val hidden: Boolean,
) {
    /** For the order: a few high votes don't beat many good ones. */
    val rank: Float get() = (stars * votes + 3.5f * 4) / (votes + 4)
}

/**
 * Themes people share, kept in a GitHub repository: the list is a file there that anyone can read,
 * and sending, rating and reporting are messages to it under your own GitHub name. The repository
 * checks each theme by itself. What comes back is read like any theme file: never trusted.
 *
 * Nothing is fetched until the Community themes page is opened.
 */
object Community {
    private const val REPO = "Verisonder/SonderWeb-themes"
    private const val OWNER = "Verisonder"

    /** The GitHub app people sign in to; it may only write in the issues of [REPO]. Not a secret.
     *  Empty: sharing isn't open yet, and nothing of it shows. */
    private const val CLIENT = "Iv23li85A7gB0yCARF5s"

    private const val LIST = "https://raw.githubusercontent.com/$REPO/data/index.json"
    private const val PICTURES = "https://github.com/$REPO/releases/download/pictures/"
    private const val API = "https://api.github.com"
    private const val MAX_LIST = 8 * 1024 * 1024
    private const val MAX_PICTURE = 250_000
    private const val PART = 60_000
    const val MOST_WORDS = 120

    val open: Boolean get() = CLIENT.isNotEmpty()

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private val sp get() = Browser.app.getSharedPreferences("community", Context.MODE_PRIVATE)

    var themes by mutableStateOf<List<SharedTheme>>(emptyList())
        private set
    var banned by mutableStateOf<List<String>>(emptyList())
        private set

    /** The list couldn't be fetched; what was there before still shows. */
    var failed by mutableStateOf(false)
        private set
    var loading by mutableStateOf(false)
        private set

    /** Your GitHub name, once you've signed in. */
    var me by mutableStateOf<String?>(null)
        private set
    val isOwner: Boolean get() = me.equals(OWNER, ignoreCase = true)

    /** Your stars by theme number, and the themes you sent that aren't in the list yet. */
    var mine by mutableStateOf<Map<Int, Int>>(emptyMap())
        private set
    var sent by mutableStateOf<List<Sent>>(emptyList())
        private set

    /** Something of yours on its way to GitHub. */
    var busy by mutableStateOf(false)
        private set

    data class Sent(val n: Int, val name: String, val why: String? = null)

    private var known = false
    private var fetched = 0L

    /** What the phone remembers, then a fresh list. */
    fun load(force: Boolean = false) {
        if (!open) return
        if (!known) {
            known = true
            me = sp.getString("me", null)
            mine = pairs(sp.getString("stars", null)).mapNotNull { (k, v) -> v.toIntOrNull()?.let { k to it } }.toMap()
            sent = pairs(sp.getString("sent", null)).map { (n, name) -> Sent(n, name) }
        }
        if (loading || (!force && System.currentTimeMillis() - fetched < 60_000)) return
        loading = true
        scope.launch {
            val kept = java.io.File(Browser.app.filesDir, "community.json")
            if (themes.isEmpty()) {
                withContext(Dispatchers.IO) { runCatching { read(kept.readText()) }.getOrNull() }?.let(::show)
            }
            val fresh = withContext(Dispatchers.IO) {
                runCatching {
                    // While one of yours is being checked, not the copy GitHub keeps for five minutes.
                    val now = if (sent.any { it.why == null }) "?t=" + System.currentTimeMillis() / 20_000 else ""
                    val text = String(get(LIST + now, MAX_LIST), Charsets.UTF_8)
                    read(text).also { kept.writeText(text) }
                }.getOrNull()
            }
            failed = fresh == null
            if (fresh != null) {
                fetched = System.currentTimeMillis()
                show(fresh)
            }
            loading = false
        }
    }

    private class Read(val themes: List<SharedTheme>, val refused: Map<Int, String>, val banned: List<String>)

    private fun read(text: String): Read {
        val o = JSONObject(text)
        val list = o.getJSONArray("themes")
        val refused = o.optJSONObject("refused") ?: JSONObject()
        val out = o.optJSONArray("banned") ?: JSONArray()
        return Read(
            (0 until list.length()).mapNotNull { i -> runCatching { shared(list.getJSONObject(i)) }.getOrNull() },
            refused.keys().asSequence().mapNotNull { k -> k.toIntOrNull()?.let { it to refused.optString(k).take(200) } }.toMap(),
            (0 until out.length()).map { out.optString(it).take(40) },
        )
    }

    private fun shared(o: JSONObject): SharedTheme? {
        val n = o.getInt("n")
        val by = o.getString("by").filter { it.isLetterOrDigit() || it == '-' }.take(40)
        val text = o.getJSONObject("theme").put("sonderweb_theme", 1).put("id", ID + n).put("name", o.getString("name"))
            .put("about", o.optString("about").take(MOST_WORDS)).put("author", by).toString()
        val theme = ThemeFile.read(text) ?: return null
        return SharedTheme(n, theme, by, o.optString("at"), o.optDouble("stars", 0.0).toFloat().coerceIn(0f, 5f), o.optInt("votes").coerceAtLeast(0), o.optBoolean("hidden"))
    }

    private const val ID = "c-"

    /** How [by] is shown: the owner's name is the one on our own themes. Someone else who is called
     *  that on GitHub gets an @, so nobody takes them for us. */
    fun nameOf(by: String): String = when {
        by.equals(OWNER, ignoreCase = true) -> SonderThemes.AUTHOR
        by.equals(SonderThemes.AUTHOR, ignoreCase = true) -> "@$by"
        else -> by
    }

    /** What the maker called [name] shared, best first; reported ones only for the owner. */
    fun of(name: String): List<SharedTheme> =
        themes.filter { nameOf(it.by) == name && (isOwner || !it.hidden) }
            .sortedWith(compareByDescending<SharedTheme> { it.rank }.thenByDescending { it.n })

    // ---- Faces ----

    private val faces = androidx.compose.runtime.mutableStateMapOf<String, androidx.compose.ui.graphics.ImageBitmap>()

    /** The GitHub picture of the maker called [name], once it's here. */
    fun face(name: String): androidx.compose.ui.graphics.ImageBitmap? = faces[name]

    suspend fun loadFace(name: String) {
        if (!open || name in faces) return
        val login = if (name == SonderThemes.AUTHOR) OWNER else name.filter { it.isLetterOrDigit() || it == '-' }
        val bmp = withContext(Dispatchers.IO) {
            runCatching {
                val bytes = get("https://github.com/$login.png?size=200", 1024 * 1024)
                val o = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size, o)
                check(o.outWidth in 1..1024 && o.outHeight in 1..1024)
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
            }.getOrNull()
        } ?: return
        faces[name] = bmp.asImageBitmap()
    }

    /** Who shared [t], when it's from here (a name like ours isn't kept in the theme itself). */
    fun maker(t: ThemeSpec): String? =
        if (t.id.startsWith(ID)) t.author.ifEmpty { themes.firstOrNull { it.theme.id == t.id }?.by?.let(::nameOf) ?: "the community" } else null

    private fun show(r: Read) {
        themes = r.themes
        banned = r.banned
        val there = r.themes.map { it.n }.toSet()
        sent.filter { it.n in there }.forEach { Browser.host?.toast("${it.name} is in Community themes now") }
        sent = sent.filter { it.n !in there }.map { it.copy(why = r.refused[it.n]) }
        keepSent()
    }

    fun forget(s: Sent) {
        sent = sent - s
        keepSent()
    }

    private fun keepSent() = keep("sent", sent.associate { it.n to it.name })

    private fun pairs(text: String?): List<Pair<Int, String>> = runCatching {
        val o = JSONObject(text ?: "{}")
        o.keys().asSequence().mapNotNull { k -> k.toIntOrNull()?.let { it to o.getString(k) } }.toList()
    }.getOrDefault(emptyList())

    private fun keep(name: String, map: Map<Int, Any>) =
        sp.edit().putString(name, JSONObject().also { o -> map.forEach { (k, v) -> o.put(k.toString(), v.toString()) } }.toString()).apply()

    // ---- Pictures ----

    private val fetching = HashMap<String, Job>()

    /** Gets the picture [t] uses, if the phone doesn't have it. It only counts when it's exactly the
     *  one the theme names (its name is made from what's in it). */
    fun picture(t: ThemeSpec) {
        val name = t.start.picture
        if (!open || t.start.art != StartArt.PICTURE || name.isEmpty() || ThemeFiles.has(Browser.app, name) || fetching[name]?.isActive == true) return
        fetching[name] = scope.launch { fetchPicture(name) }
    }

    /** The same, and waits for it. */
    suspend fun withPicture(t: ThemeSpec) {
        picture(t)
        fetching[t.start.picture]?.join()
    }

    private suspend fun fetchPicture(name: String) {
        val bytes = withContext(Dispatchers.IO) { runCatching { get(PICTURES + name, MAX_PICTURE + 20_000) }.getOrNull() } ?: return
        withContext(Dispatchers.IO) { ThemeFiles.keep(Browser.app, name, bytes) }
        ThemeFiles.arrived++
    }

    /** [name]'s picture small enough to send, and as new: nothing of the photo it came from but the picture. */
    private fun shrink(name: String): ByteArray? {
        val f = ThemeFiles.path(Browser.app, name) ?: return null
        var bmp = BitmapFactory.decodeFile(f.path) ?: return null
        if (Build.VERSION.SDK_INT >= 34) runCatching { bmp.gainmap = null }
        var quality = 88
        repeat(14) {
            val out = ByteArrayOutputStream()
            bmp.compress(Bitmap.CompressFormat.JPEG, quality, out)
            if (out.size() <= MAX_PICTURE && maxOf(bmp.width, bmp.height) <= 4096 && bmp.width * bmp.height <= ThemeFiles.MAX_DOTS) return out.toByteArray()
            if (quality > 60 && bmp.width * bmp.height <= ThemeFiles.MAX_DOTS) {
                quality -= 8
            } else {
                bmp = Bitmap.createScaledBitmap(bmp, (bmp.width * 0.8f).toInt().coerceAtLeast(1), (bmp.height * 0.8f).toInt().coerceAtLeast(1), true)
            }
        }
        return null
    }

    // ---- Signing in ----

    /** While you sign in: the code to type on GitHub's page. */
    var code by mutableStateOf<String?>(null)
        private set
    private var signing: Job? = null

    /** From asking for a code until it worked or didn't. */
    var waiting by mutableStateOf(false)
        private set

    /** Gets a code from GitHub and waits until you've typed it there; then does [then]. */
    fun signIn(then: () -> Unit) {
        signing?.cancel()
        code = null
        waiting = true
        signing = scope.launch {
            val ok = runCatching {
                val o = JSONObject(withContext(Dispatchers.IO) { form("https://github.com/login/device/code", mapOf("client_id" to CLIENT)) })
                val device = o.getString("device_code")
                code = o.getString("user_code")
                var every = o.optInt("interval", 5).coerceIn(5, 60)
                val until = System.currentTimeMillis() + o.optInt("expires_in", 900) * 1000L
                var token: String? = null
                while (token == null && System.currentTimeMillis() < until) {
                    delay(every * 1000L)
                    // (Offline for a moment, or the app in the background: it just asks again.)
                    val r = withContext(Dispatchers.IO) {
                        runCatching {
                            JSONObject(form("https://github.com/login/oauth/access_token", mapOf("client_id" to CLIENT, "device_code" to device, "grant_type" to "urn:ietf:params:oauth:grant-type:device_code")))
                        }.getOrNull()
                    } ?: continue
                    when (r.optString("error")) {
                        "" -> token = r.getString("access_token")
                        "authorization_pending" -> Unit
                        "slow_down" -> every += 5
                        else -> error("not allowed")
                    }
                }
                val t = token ?: error("too late")
                val name = JSONObject(withContext(Dispatchers.IO) { api("GET", "/user", null, t) }).getString("login")
                Secrets(Browser.app).put(TOKEN, t)
                sp.edit().putString("me", name).apply()
                me = name
            }
            if (ok.exceptionOrNull() is kotlinx.coroutines.CancellationException) return@launch
            code = null
            waiting = false
            if (ok.isSuccess) {
                Browser.host?.toast("Signed in as $me")
                then()
            } else {
                Browser.host?.toast("Signing in to GitHub didn't work")
            }
        }
    }

    fun stopSigningIn() {
        signing?.cancel()
        code = null
        waiting = false
    }

    fun signOut() {
        Secrets(Browser.app).put(TOKEN, null)
        sp.edit().remove("me").remove("stars").apply()
        me = null
        mine = emptyMap()
    }

    private const val TOKEN = "community_github"

    // ---- What you do ----

    /** Sends [t]; [done] says whether it's on its way. */
    fun send(t: ThemeSpec, done: () -> Unit) = act("Sharing didn't work") {
        var theme = t.copy(author = "", credit = "", link = "", about = t.about.take(MOST_WORDS))
        if (theme.font == ThemeFont.OWN) theme = theme.copy(font = ThemeFont.INTER, fontFile = "")
        var parts = emptyList<String>()
        if (theme.start.art == StartArt.PICTURE) {
            val bytes = shrink(theme.start.picture) ?: throw Say("The picture can't be shared")
            theme = theme.copy(start = theme.start.copy(picture = sha1(bytes) + ".jpg"))
            parts = Base64.encodeToString(bytes, Base64.NO_WRAP).chunked(PART)
        }
        val body = "```json\n" + JSONObject(ThemeFile.write(theme)).toString() + "\n```"
        val n = JSONObject(api("POST", "/repos/$REPO/issues", JSONObject().put("title", theme.name).put("body", body))).getInt("number")
        parts.forEachIndexed { i, part ->
            // (GitHub asks for a moment between messages.)
            Thread.sleep(1000)
            comment(n, "part ${i + 1}/${parts.size}\n$part")
        }
        scope.launch {
            sent = sent + Sent(n, theme.name)
            keepSent()
            done()
        }
    }

    fun rate(t: SharedTheme, stars: Int) {
        val before = mine
        mine = mine + (t.n to stars)
        act("Your rating wasn't sent", { mine = before }) {
            comment(t.n, "/rate $stars")
            scope.launch { keep("stars", mine) }
        }
    }

    fun report(t: SharedTheme) = act("The report wasn't sent") {
        comment(t.n, "/report")
        say("Reported. Thank you")
    }

    /** Takes [t] down: yours, or anyone's for the owner. */
    fun remove(t: SharedTheme) = act("It wasn't removed") {
        comment(t.n, "/remove")
        scope.launch { themes = themes - t }
        say("${t.theme.name} is gone for everyone in a few minutes")
    }

    fun keep(t: SharedTheme) = act("That didn't work") {
        comment(t.n, "/keep")
        scope.launch { themes = themes.map { if (it.n == t.n) it.copy(hidden = false) else it } }
        say("${t.theme.name} stays")
    }

    /** Bans who made [t]: all their themes and stars go, and they can't send more. */
    fun ban(t: SharedTheme) = act("That didn't work") {
        comment(t.n, "/ban")
        scope.launch {
            themes = themes.filter { it.by != t.by }
            banned = banned + t.by
        }
        say("${t.by} is banned")
    }

    /** Any theme's number, for what isn't about one theme. */
    private fun anywhere() = JSONArray(api("GET", "/repos/$REPO/issues?state=all&per_page=1", null)).getJSONObject(0).getInt("number")

    /** The same by name, also for someone without a theme. */
    fun ban(name: String) = act("That didn't work") {
        val login = name.removePrefix("@")
        comment(anywhere(), "/ban $login")
        scope.launch {
            themes = themes.filter { !it.by.equals(login, ignoreCase = true) }
            banned = banned + login
        }
        say("$name is banned")
    }

    fun unban(name: String) = act("That didn't work") {
        comment(anywhere(), "/unban $name")
        scope.launch { banned = banned - name }
        say("$name can share again")
    }

    private fun say(text: String) {
        scope.launch { Browser.host?.toast(text) }
    }

    private fun comment(n: Int, text: String) = api("POST", "/repos/$REPO/issues/$n/comments", JSONObject().put("body", text))

    /** Something the person should read as it is. */
    private class Say(message: String) : Exception(message)
    private class SignedOut : Exception()

    private fun act(sorry: String, undo: () -> Unit = {}, what: () -> Unit) {
        busy = true
        scope.launch {
            val e = withContext(Dispatchers.IO) { runCatching(what).exceptionOrNull() }
            busy = false
            if (e == null) return@launch
            undo()
            if (e is SignedOut) signOut()
            Browser.host?.toast(if (e is SignedOut) "Sign in to GitHub again" else (e as? Say)?.message ?: if (e is IllegalStateException) "$sorry. ${e.message}" else "$sorry. Are you online?")
        }
    }

    // ---- GitHub ----

    private fun api(method: String, path: String, body: JSONObject?, token: String? = null): String {
        val key = token ?: Secrets(Browser.app).get(TOKEN) ?: throw SignedOut()
        val c = connect(API + path)
        try {
            c.requestMethod = method
            // The key goes to GitHub's own address and nowhere it might point to.
            c.instanceFollowRedirects = false
            c.setRequestProperty("Accept", "application/vnd.github+json")
            c.setRequestProperty("Authorization", "Bearer $key")
            if (body != null) write(c, "application/json", body.toString())
            if (c.responseCode == 401) throw SignedOut()
            check(c.responseCode in 200..299) { "GitHub said ${c.responseCode}" }
            return String(c.inputStream.use { limited(it, 2 * 1024 * 1024) }, Charsets.UTF_8)
        } finally {
            c.disconnect()
        }
    }

    private fun form(url: String, values: Map<String, String>): String {
        val c = connect(url)
        try {
            c.requestMethod = "POST"
            c.instanceFollowRedirects = false
            c.setRequestProperty("Accept", "application/json")
            write(c, "application/x-www-form-urlencoded", values.entries.joinToString("&") { it.key + "=" + URLEncoder.encode(it.value, "UTF-8") })
            check(c.responseCode == 200) { "GitHub said ${c.responseCode}" }
            return String(c.inputStream.use { limited(it, 64 * 1024) }, Charsets.UTF_8)
        } finally {
            c.disconnect()
        }
    }

    private fun get(url: String, most: Int): ByteArray {
        val c = connect(url)
        try {
            check(c.responseCode == 200) { "GitHub said ${c.responseCode}" }
            return c.inputStream.use { limited(it, most) }
        } finally {
            c.disconnect()
        }
    }

    private fun connect(url: String): HttpURLConnection = (URL(url).openConnection() as HttpURLConnection).apply {
        connectTimeout = 15_000
        readTimeout = 20_000
        setRequestProperty("User-Agent", "SonderWeb")
    }

    private fun write(c: HttpURLConnection, type: String, text: String) {
        c.doOutput = true
        c.setRequestProperty("Content-Type", type)
        c.outputStream.use { it.write(text.toByteArray(Charsets.UTF_8)) }
    }

    private fun limited(s: java.io.InputStream, most: Int): ByteArray {
        val out = ByteArrayOutputStream()
        val buffer = ByteArray(32 * 1024)
        while (true) {
            val n = s.read(buffer)
            if (n < 0) return out.toByteArray()
            check(out.size() + n <= most) { "Too big" }
            out.write(buffer, 0, n)
        }
    }

    private fun sha1(b: ByteArray) = MessageDigest.getInstance("SHA-1").digest(b).joinToString("") { "%02x".format(it) }

    /** All that can be seen of [x]: the same for the same look, whatever it's called. (Shared, a
     *  font of your own becomes Inter.) */
    private fun bare(x: ThemeSpec): ThemeSpec {
        val t = x.safe().copy(id = "", name = "", author = "", credit = "", link = "", about = "")
        return if (t.font == ThemeFont.OWN) t.copy(font = ThemeFont.INTER, fontFile = "") else t.copy(fontFile = "")
    }

    /** One of ours with nothing changed but its name isn't a new theme. */
    fun isOurs(t: ThemeSpec): Boolean = bare(t).let { b -> (SonderThemes.all + SonderThemes.Plain).any { bare(it) == b } }

    /** Nor is one that's shared already. */
    fun isHere(t: ThemeSpec): Boolean = bare(t).let { b -> themes.any { bare(it.theme) == b } }
}
