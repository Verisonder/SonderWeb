package com.verisonder.sonderweb.data

import android.content.Context
import android.graphics.BitmapFactory
import android.graphics.Typeface
import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import com.verisonder.sonderweb.browser.Browser
import com.verisonder.sonderweb.core.isThemeFile
import java.io.File
import java.security.MessageDigest
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * The pictures and fonts people put in their own themes: copied into the app, each named after its
 * contents. A theme only holds that name, so it can't point at any other file.
 */
object ThemeFiles {
    private const val MAX_FONT = 12 * 1024 * 1024

    /** A shared picture has no more dots than this: a small file can hold a huge one, to fill the memory. */
    const val MAX_DOTS = 8_000_000
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    private fun folder(context: Context) = File(context.filesDir, "theme_files")

    private fun file(context: Context, name: String): File? =
        if (isThemeFile(name)) File(folder(context), name).takeIf { it.isFile } else null

    /** The file called [name], if it's there. */
    internal fun path(context: Context, name: String): File? = file(context, name)

    /** Goes up when a shared theme's picture has arrived, so what shows it looks again. */
    var arrived by mutableIntStateOf(0)

    /** Keeps a fetched picture, if [bytes] are what [name] says and make a picture of a sensible size. */
    internal fun keep(context: Context, name: String, bytes: ByteArray): Boolean {
        if (!isThemeFile(name) || !name.endsWith(".jpg")) return false
        if (MessageDigest.getInstance("SHA-1").digest(bytes).joinToString("") { "%02x".format(it) } + ".jpg" != name) return false
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        if (bounds.outMimeType != "image/jpeg" || bounds.outWidth !in 1..4096 || bounds.outHeight !in 1..4096 || bounds.outWidth * bounds.outHeight > MAX_DOTS) return false
        return runCatching {
            folder(context).mkdirs()
            val tmp = File.createTempFile("new", ".tmp", folder(context))
            tmp.writeBytes(bytes)
            tmp.renameTo(File(folder(context), name)).also { if (!it) tmp.delete() }
        }.getOrDefault(false)
    }

    /** Whether the picture or font called [name] is still there. */
    fun has(context: Context, name: String): Boolean = file(context, name) != null

    /** Copies the picture at [uri] in, sized for the screen; [done] gets its name (null: it didn't work). */
    fun addPicture(context: Context, uri: Uri, done: (String?) -> Unit) = add(context, done) { app, tmp ->
        if (StartBackground.copyTo(app, uri, tmp)) "jpg" else null
    }

    /** Copies the font at [uri] in, if Android can use it. */
    fun addFont(context: Context, uri: Uri, done: (String?) -> Unit) = add(context, done) { app, tmp ->
        val input = app.contentResolver.openInputStream(uri) ?: return@add null
        input.use { from ->
            tmp.outputStream().use { to ->
                val buffer = ByteArray(64 * 1024)
                var size = 0
                while (true) {
                    val n = from.read(buffer)
                    if (n < 0) break
                    size += n
                    if (size > MAX_FONT) return@add null
                    to.write(buffer, 0, n)
                }
            }
        }
        if (load(tmp) != null) "ttf" else null
    }

    private fun add(context: Context, done: (String?) -> Unit, copy: (Context, File) -> String?) {
        val app = context.applicationContext
        scope.launch {
            val name = withContext(Dispatchers.IO) {
                runCatching {
                    folder(app).mkdirs()
                    val tmp = File.createTempFile("new", ".tmp", folder(app))
                    try {
                        copy(app, tmp)?.let { ending ->
                            val name = sha1(tmp) + "." + ending
                            val to = File(folder(app), name)
                            if (to.isFile || tmp.renameTo(to)) name else null
                        }
                    } finally {
                        tmp.delete()
                    }
                }.getOrNull()
            }
            done(name)
        }
    }

    private fun sha1(f: File): String {
        val d = MessageDigest.getInstance("SHA-1")
        f.inputStream().use { s ->
            val buffer = ByteArray(64 * 1024)
            while (true) {
                val n = s.read(buffer)
                if (n < 0) break
                d.update(buffer, 0, n)
            }
        }
        return d.digest().joinToString("") { "%02x".format(it) }
    }

    /** The font in [f], or null when it isn't one: anything else would crash what's written in it. */
    private fun load(f: File): Typeface? {
        val start = ByteArray(4)
        val n = f.inputStream().use { it.read(start) }
        if (n < 4) return null
        val kind = String(start, Charsets.ISO_8859_1)
        if (kind != "OTTO" && kind != "true" && kind != "\u0000\u0001\u0000\u0000") return null
        return runCatching { Typeface.Builder(f).build() }.getOrNull()
    }

    private val typefaces = HashMap<String, Typeface?>()
    private val fonts = HashMap<String, FontFamily?>()

    @Synchronized
    fun typeface(context: Context, name: String): Typeface? =
        typefaces.getOrPut(name) { runCatching { file(context, name)?.let { load(it) } }.getOrNull() }

    /** Your own font for the app's screens; null when it's gone (then the app's font is used). */
    @Synchronized
    fun font(name: String): FontFamily? = fonts.getOrPut(name) {
        runCatching {
            val f = file(Browser.app, name)
            if (f != null && typeface(Browser.app, name) != null) FontFamily(Font(f)) else null
        }.getOrNull()
    }

    // The last few pictures: the start page and the small pictures of it share them.
    private val pictures = object : LinkedHashMap<String, ImageBitmap>(8, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, ImageBitmap>) = size > 3
    }

    @Composable
    fun picture(name: String): ImageBitmap? {
        val image by produceState(pictures[name], name, arrived) {
            if (value == null || pictures[name] == null) {
                value = withContext(Dispatchers.IO) {
                    runCatching { file(Browser.app, name)?.let { BitmapFactory.decodeFile(it.path) }?.asImageBitmap() }.getOrNull()
                }?.also { pictures[name] = it }
            } else {
                value = pictures[name]
            }
        }
        return image
    }

    /** The same for a small picture of a theme: a page full of them mustn't fill the memory. */
    @Composable
    fun smallPicture(name: String): ImageBitmap? {
        val image by produceState<ImageBitmap?>(null, name, arrived) {
            value = withContext(Dispatchers.IO) {
                runCatching {
                    val f = file(Browser.app, name) ?: return@runCatching null
                    BitmapFactory.decodeFile(f.path, BitmapFactory.Options().apply { inSampleSize = 4 })?.asImageBitmap()
                }.getOrNull()
            }
        }
        return image
    }

    private fun named(context: Context): String {
        val prefs = Prefs(context)
        return prefs.look + prefs.myThemes + prefs.themeWallpapers.values.joinToString()
    }

    /** The pictures and fonts your settings mention, for a backup. */
    internal fun forBackup(context: Context): List<File> {
        val used = named(context)
        return folder(context).listFiles().orEmpty().filter { isThemeFile(it.name) && it.name in used }
    }

    /** One of them back from a backup: only if [from] really holds what [name] says. */
    internal fun fromBackup(context: Context, name: String, from: java.io.InputStream): Boolean {
        if (!isThemeFile(name)) return false
        folder(context).mkdirs()
        val to = File(folder(context), name)
        if (to.isFile) return true
        val tmp = File.createTempFile("new", ".tmp", folder(context))
        try {
            tmp.outputStream().use { out ->
                val buffer = ByteArray(64 * 1024)
                var size = 0
                while (true) {
                    val n = from.read(buffer)
                    if (n < 0) break
                    size += n
                    if (size > MAX_FONT) return false
                    out.write(buffer, 0, n)
                }
            }
            return sha1(tmp) == name.substringBefore('.') && tmp.renameTo(to)
        } finally {
            tmp.delete()
        }
    }

    /** Throws away what no theme, saved, in use or on a widget, mentions any more. */
    fun clean(context: Context) {
        val app = context.applicationContext
        scope.launch(Dispatchers.IO) {
            runCatching {
                val all = folder(app).listFiles() ?: return@runCatching
                val used = named(app) + Prefs(app).themeDraft +
                    app.getSharedPreferences("widgets", Context.MODE_PRIVATE).all.values.joinToString { it.toString() }
                all.filter { it.name !in used }.forEach { it.delete() }
            }
        }
    }
}
