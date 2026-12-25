package com.verisonder.sonderweb.data

import android.content.Context
import android.content.Intent
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.FileProvider
import com.verisonder.sonderweb.BuildConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

/**
 * Updates from the GitHub releases (the same signed APK the release page has).
 * SonderWeb checks by itself when it opens (at most every few hours); a new version shows as
 * a small blue dot on the menu button and on Settings, and installs from Settings › About
 * in one tap (Android asks to confirm, as for any app update). With automatic updates on, it's
 * also downloaded by itself, and on Android 12 and newer put in by [UpdateJob] while you're away.
 */
object AppUpdate {

    data class Info(val version: String, val notes: String, val apkUrl: String, val size: Long)

    /** The newer version, when there is one (null = up to date or not checked yet). */
    var available by mutableStateOf<Info?>(null)
        private set

    /** Download progress 0..1 while an update downloads, else null. */
    var progress by mutableStateOf<Float?>(null)
        private set

    /** The version whose download already finished: tapping installs it straight away. */
    var ready by mutableStateOf<String?>(null)
        private set

    private const val API = "https://api.github.com/repos/Verisonder/SonderWeb/releases/latest"
    private const val PREFS = "app_update"
    private const val AUTO_EVERY_MS = 6 * 3_600_000L

    /**
     * On app open and each time you come back: the last known result straight away, then a fresh
     * check if it's been a while (even when an update was already found: a newer one replaces it).
     */
    suspend fun autoCheck(ctx: Context) {
        withContext(Dispatchers.IO) { cleanUp(ctx) }
        restore(ctx)
        val sp = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        if (System.currentTimeMillis() - sp.getLong("checkedAt", 0L) >= AUTO_EVERY_MS) runCatching { check(ctx) }
        fetch(ctx)
    }

    /** Android lets an app update itself without asking from version 12 on. */
    val CAN_ALONE = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

    /** Whether you've let SonderWeb install apps (it's what updating itself takes). */
    fun allowed(ctx: Context) = ctx.packageManager.canRequestPackageInstalls()

    fun askAllowed(ctx: Context) {
        runCatching {
            ctx.startActivity(
                Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:" + ctx.packageName))
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            )
        }
    }

    /** The network may be used for an update by itself: Wi-Fi that isn't counted, or mobile data if you said so. */
    private fun mayFetch(ctx: Context): Boolean {
        val prefs = Prefs(ctx)
        if (!prefs.autoUpdate) return false
        val cm = ctx.getSystemService(ConnectivityManager::class.java) ?: return false
        val net = cm.getNetworkCapabilities(cm.activeNetwork ?: return false) ?: return false
        if (!net.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)) return false
        if (!cm.isActiveNetworkMetered) return true
        return prefs.autoUpdateMobile && (Build.VERSION.SDK_INT < 28 || net.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_ROAMING))
    }

    /** Downloads the new version by itself, if that's allowed now. A cut-off one carries on next time. */
    suspend fun fetch(ctx: Context): Unit = withContext<Unit>(Dispatchers.Main) {
        val info = available ?: return@withContext
        if (progress != null || ready == info.version || !mayFetch(ctx)) return@withContext
        progress = 0f
        try {
            withContext(Dispatchers.IO) { download(ctx, info) { mayFetch(ctx) } }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            // Next time.
        } finally {
            progress = null
        }
    }

    /** Leaving the app with a new version out: it's put in later, if you're still away by then. */
    fun left(ctx: Context) {
        val info = available ?: return
        if (!CAN_ALONE || !Prefs(ctx).autoUpdate || !allowed(ctx) || stuck(ctx) == info.version) return
        UpdateJob.plan(ctx)
    }

    /** The version that couldn't be put in without you: it waits for your tap. */
    fun stuck(ctx: Context): String? = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString("stuck", null)

    fun setStuck(ctx: Context, version: String) =
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString("stuck", version).apply()

    /** From the job, maybe with the app not running: finishes the download and gives the file. */
    suspend fun finished(ctx: Context): Pair<String, File>? {
        withContext(Dispatchers.Main) { restore(ctx) }
        fetch(ctx)
        return withContext(Dispatchers.Main) { ready?.let { it to apk(ctx, it) } }
    }

    /** A download that turned out to be broken. */
    fun discard(ctx: Context, version: String) {
        apk(ctx, version).delete()
    }

    private fun restore(ctx: Context) {
        if (available != null) return markReady(ctx)
        val sp = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val v = sp.getString("version", null) ?: return
        if (newer(v, BuildConfig.VERSION_NAME)) {
            available = Info(v, sp.getString("notes", "") ?: "", sp.getString("url", "") ?: "", sp.getLong("size", 0L))
        }
        markReady(ctx)
    }

    /** Once an update is installed its download isn't needed: delete it (it's about 100 MB). */
    private fun cleanUp(ctx: Context) {
        updatesDir(ctx).listFiles()?.forEach { f ->
            val v = f.name.removePrefix(BuildConfig.APK_NAME + "-").removeSuffix(".part").removeSuffix(".apk")
            if (!newer(v, BuildConfig.VERSION_NAME)) f.delete()
        }
    }

    private fun updatesDir(ctx: Context) = File(ctx.cacheDir, "updates").apply { mkdirs() }

    private fun apk(ctx: Context, version: String) = File(updatesDir(ctx), apkName(version))

    /** This edition's APK on the release page: SonderWeb-X.Y.Z.apk, or SonderWeb-Sync-X.Y.Z.apk. */
    private fun apkName(version: String) = BuildConfig.APK_NAME + "-" + version + ".apk"

    /** A finished download of the available version is kept, so it isn't fetched again. */
    fun markReady(ctx: Context) {
        val v = available?.version
        ready = v?.takeIf { apk(ctx, it).let { f -> f.exists() && f.length() > 0 } }
    }

    private const val REPO = "https://github.com/Verisonder/SonderWeb"
    private const val RAW = "https://raw.githubusercontent.com/Verisonder/SonderWeb"

    /**
     * Asks GitHub for the latest release. Returns the newer version, or null when up to date.
     * Reads the release page's address first: GitHub's API allows only a few dozen questions an
     * hour from one network (phones on mobile data share theirs) and then answers 403.
     */
    suspend fun check(ctx: Context): Info? = withContext(Dispatchers.IO) {
        val found = runCatching { fromReleasePage() }.getOrNull() ?: fromApi()
        val info = found?.takeIf { it.apkUrl.isNotEmpty() && newer(it.version, BuildConfig.VERSION_NAME) }
        remember(ctx, info)
        info
    }

    /** github.com/…/releases/latest redirects to the latest release's tag; the APK and its notes
     *  are at fixed addresses from there. */
    private fun fromReleasePage(): Info? {
        val c = URL("$REPO/releases/latest").openConnection() as HttpURLConnection
        c.instanceFollowRedirects = false
        c.connectTimeout = 15_000
        c.readTimeout = 15_000
        c.setRequestProperty("User-Agent", "SonderWeb")
        val location = try {
            if (c.responseCode !in 300..399) throw IllegalStateException("GitHub answered ${c.responseCode}")
            c.getHeaderField("Location") ?: throw IllegalStateException("No release")
        } finally {
            c.disconnect()
        }
        val tag = location.substringAfter("/releases/tag/", "").substringBefore('?').trim('/')
        if (tag.isEmpty()) return null
        val version = tag.removePrefix("v")
        val notes = Net.text("$RAW/$tag/docs/releasenote/release_notes_$tag.md")
            ?.lines()?.dropWhile { it.isBlank() || it.startsWith("## ") }?.joinToString("\n")?.trim() ?: ""
        return Info(version, notes, "$REPO/releases/download/$tag/" + apkName(version), 0L)
    }

    /** The same through GitHub's API (also gives the download's size). */
    private fun fromApi(): Info? {
        val c = URL(API).openConnection() as HttpURLConnection
        c.connectTimeout = 15_000
        c.readTimeout = 15_000
        c.setRequestProperty("Accept", "application/vnd.github+json")
        c.setRequestProperty("User-Agent", "SonderWeb")
        try {
            if (c.responseCode == 404) return null
            if (c.responseCode != 200) throw IllegalStateException("GitHub answered ${c.responseCode}")
            val j = JSONObject(c.inputStream.bufferedReader().readText())
            val version = j.optString("tag_name").removePrefix("v")
            var url = ""
            var size = 0L
            val assets = j.optJSONArray("assets")
            for (i in 0 until (assets?.length() ?: 0)) {
                val a = assets!!.getJSONObject(i)
                val name = a.optString("name")
                if (name == apkName(version)) {
                    url = a.optString("browser_download_url")
                    size = a.optLong("size")
                }
            }
            return Info(version, j.optString("body"), url, size)
        } finally {
            c.disconnect()
        }
    }

    private suspend fun remember(ctx: Context, info: Info?) {
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putLong("checkedAt", System.currentTimeMillis())
            .putString("version", info?.version).putString("notes", info?.notes)
            .putString("url", info?.apkUrl).putLong("size", info?.size ?: 0L).apply()
        withContext(Dispatchers.Main) {
            available = info
            markReady(ctx)
        }
    }

    /** Downloads the APK (progress in [progress]) and opens Android's installer. */
    suspend fun install(ctx: Context, info: Info) {
        if (!allowed(ctx)) {
            // One-time switch in Android's settings: "Allow from this source".
            askAllowed(ctx)
            return
        }
        if (progress != null) return
        progress = 0f
        val file = try {
            withContext(Dispatchers.IO) { download(ctx, info) }
        } finally {
            progress = null
        }
        val uri = FileProvider.getUriForFile(ctx, ctx.packageName + ".files", file)
        ctx.startActivity(
            Intent(Intent.ACTION_VIEW).setDataAndType(uri, "application/vnd.android.package-archive")
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK),
        )
    }

    /**
     * Downloads the APK once: a finished file is reused, and a download that was cut off (app
     * closed, network gone) carries on from where it stopped instead of starting over. It stops when
     * [may] says no (asked every few seconds: Wi-Fi gone, mobile data now).
     */
    private suspend fun download(ctx: Context, info: Info, may: () -> Boolean = { true }): File {
        val dir = updatesDir(ctx)
        val out = apk(ctx, info.version)
        if (out.exists() && out.length() > 0) return out
        val part = File(dir, out.name + ".part")
        // Older versions' files aren't needed any more.
        dir.listFiles()?.forEach { if (it != part) it.delete() }
        try {
            fun open(u: URL) = (u.openConnection() as HttpURLConnection).apply {
                instanceFollowRedirects = false
                connectTimeout = 20_000
                readTimeout = 30_000
                setRequestProperty("User-Agent", "SonderWeb")
            }
            // GitHub answers with a redirect to its file host (sometimes two).
            val have = if (part.exists()) part.length() else 0L
            fun ranged(u: URL) = open(u).apply { if (have > 0) setRequestProperty("Range", "bytes=$have-") }
            var c = ranged(URL(info.apkUrl))
            var hops = 0
            while (c.responseCode in 300..399 && hops++ < 5) {
                val next = URL(c.url, c.getHeaderField("Location"))
                c.disconnect()
                c = ranged(next)
            }
            // 206: the rest of the file; 200: the server started over, so the file does too.
            val resumed = c.responseCode == 206
            if (c.responseCode != 200 && !resumed) throw IllegalStateException("Download failed (${c.responseCode})")
            val start = if (resumed) have else 0L
            val total = (c.contentLengthLong.takeIf { it > 0 }?.plus(start)) ?: info.size
            c.inputStream.use { input ->
                java.io.FileOutputStream(part, resumed).use { o ->
                    val buf = ByteArray(64 * 1024)
                    var done = start
                    var shown = 0f
                    var asked = System.currentTimeMillis()
                    while (true) {
                        val now = System.currentTimeMillis()
                        if (now - asked > 3_000) {
                            asked = now
                            if (!may()) throw IllegalStateException("Not on this network")
                        }
                        val n = input.read(buf)
                        if (n < 0) break
                        o.write(buf, 0, n)
                        done += n
                        if (total > 0) {
                            val f = (done.toFloat() / total).coerceIn(0f, 1f)
                            if (f - shown >= 0.01f) {
                                shown = f
                                withContext(Dispatchers.Main) { progress = f }
                            }
                        }
                    }
                }
            }
            c.disconnect()
            if (!part.renameTo(out)) throw IllegalStateException("Couldn't save the update")
            withContext(Dispatchers.Main) { ready = info.version }
            return out
        } catch (e: Exception) {
            // The part already downloaded is kept, to carry on next time.
            throw e
        }
    }

    /** a > b, comparing dotted numbers ("1.2.0" > "1.1.9"). */
    fun newer(a: String, b: String): Boolean {
        fun parts(v: String) = v.split('.', '-').map { p -> p.takeWhile { it.isDigit() }.toIntOrNull() ?: 0 }
        val x = parts(a)
        val y = parts(b)
        for (i in 0 until maxOf(x.size, y.size, 3)) {
            val p = x.getOrElse(i) { 0 }
            val q = y.getOrElse(i) { 0 }
            if (p != q) return p > q
        }
        return false
    }
}
