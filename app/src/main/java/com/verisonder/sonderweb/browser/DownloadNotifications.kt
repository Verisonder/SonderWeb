package com.verisonder.sonderweb.browser

import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.verisonder.sonderweb.R
import com.verisonder.sonderweb.ui.MainActivity

/**
 * A notification for each download: its progress with a Cancel button while it runs, then
 * "Download complete" (tap to open the file) or "Download failed" (tap for your downloads).
 * Files from private tabs never show their name.
 */
object DownloadNotifications {
    private const val CHANNEL = "downloads"

    /** Done or failed: its own channel, with the phone's notification sound (mute it in Android's settings). */
    private const val CHANNEL_DONE = "downloads_done"
    const val ACTION_CANCEL = "com.verisonder.sonderweb.action.CANCEL_DOWNLOAD"
    const val EXTRA_KEY = "key"

    /** On the intent that opens the app from a notification: show the Downloads page. */
    const val EXTRA_SHOW_DOWNLOADS = "com.verisonder.sonderweb.extra.SHOW_DOWNLOADS"

    private val app get() = Browser.app
    private var channelMade = false

    private fun id(key: Long) = 4000 + (key % 100_000).toInt()

    /** The quiet "SonderWeb is downloading" notification that keeps downloads going in the background. */
    const val WORKING_ID = 3990

    /**
     * Running downloads and the notification that keeps them going are one group, so Android shows
     * a single notification (the download's own, with its progress) instead of two.
     */
    private const val GROUP = "com.verisonder.sonderweb.downloads.running"

    fun working(context: Context, count: Int): android.app.Notification {
        makeChannel()
        val text = if (count <= 1) "Downloading a file" else "Downloading $count files"
        return NotificationCompat.Builder(context, CHANNEL)
            .setSmallIcon(R.drawable.ic_notify_download)
            .setContentTitle("SonderWeb")
            .setContentText(text)
            .setSilent(true)
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_MIN)
            .setGroup(GROUP)
            .setGroupSummary(true)
            .setContentIntent(showDownloads())
            .build()
    }

    private fun makeChannel() {
        if (!channelMade && Build.VERSION.SDK_INT >= 26) {
            val ch = NotificationChannel(CHANNEL, "Downloads", NotificationManager.IMPORTANCE_LOW)
            ch.description = "Progress of your downloads, and when they're done"
            ch.setShowBadge(false)
            val done = NotificationChannel(CHANNEL_DONE, "Finished downloads", NotificationManager.IMPORTANCE_DEFAULT)
            done.description = "When a download is complete, or fails"
            done.setShowBadge(false)
            val nm = app.getSystemService(NotificationManager::class.java)
            nm.createNotificationChannel(ch)
            nm.createNotificationChannel(done)
            channelMade = true
        }
    }

    private fun allowed(): Boolean {
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(app, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            return false
        }
        makeChannel()
        return NotificationManagerCompat.from(app).areNotificationsEnabled()
    }

    /** First download: Android 13+ asks once whether SonderWeb may show notifications. */
    fun askOnce() {
        if (Build.VERSION.SDK_INT < 33 || Browser.prefs.askedNotifications) return
        if (ContextCompat.checkSelfPermission(app, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED) return
        Browser.prefs.askedNotifications = true
        Browser.host?.requestAndroidPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS)) { }
    }

    private fun title(name: String, isPrivate: Boolean) = if (isPrivate) "File from a private tab" else name

    private fun showDownloads(): PendingIntent = PendingIntent.getActivity(
        app,
        1,
        Intent(app, MainActivity::class.java)
            .putExtra(EXTRA_SHOW_DOWNLOADS, true)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )

    private fun base(key: Long, icon: Int) = NotificationCompat.Builder(app, CHANNEL)
        .setSmallIcon(icon)
        .setSilent(true)
        .setOnlyAlertOnce(true)

    /** Done or failed: one sound (the phone's own), in place of the silent progress notification. */
    private fun finished(icon: Int): NotificationCompat.Builder {
        val b = NotificationCompat.Builder(app, CHANNEL_DONE)
            .setSmallIcon(icon)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
        if (Build.VERSION.SDK_INT < 26) b.setDefaults(NotificationCompat.DEFAULT_SOUND)
        return b
    }

    /** The progress notification goes first, so the finished one is new (and makes its sound). */
    @SuppressLint("MissingPermission")
    private fun postFinished(key: Long, b: NotificationCompat.Builder) {
        runCatching {
            val nm = NotificationManagerCompat.from(app)
            nm.cancel(id(key))
            nm.notify(id(key), b.build())
        }
    }

    @SuppressLint("MissingPermission")
    private fun post(key: Long, b: NotificationCompat.Builder) {
        runCatching { NotificationManagerCompat.from(app).notify(id(key), b.build()) }
    }

    /** While it runs. [total] -1 = size unknown. */
    fun progress(key: Long, name: String, isPrivate: Boolean, received: Long, total: Long, speed: Long) {
        if (!allowed()) return
        val cancel = PendingIntent.getBroadcast(
            app,
            id(key),
            Intent(app, DownloadActions::class.java).setAction(ACTION_CANCEL).putExtra(EXTRA_KEY, key),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val pct = if (total > 0) (received * 100 / total).toInt().coerceIn(0, 100) else 0
        val b = base(key, R.drawable.ic_notify_download)
            .setContentTitle(title(name, isPrivate))
            .setContentText(Downloads.progressText(app, received, total, speed))
            .setProgress(100, pct, total <= 0)
            .setOngoing(true)
            .setCategory(NotificationCompat.CATEGORY_PROGRESS)
            .setGroup(GROUP)
            .setContentIntent(showDownloads())
            .addAction(0, "Cancel", cancel)
        post(key, b)
    }

    /** Done: tap to open the file. */
    fun done(key: Long, name: String, isPrivate: Boolean, uri: Uri, mime: String) {
        if (!allowed()) return
        val open = PendingIntent.getActivity(
            app,
            id(key),
            Intent(Intent.ACTION_VIEW)
                .setDataAndType(uri, mime)
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val b = finished(R.drawable.ic_notify_done)
            .setContentTitle(title(name, isPrivate))
            .setContentText("Download complete · tap to open")
            .setAutoCancel(true)
            .setContentIntent(open)
        postFinished(key, b)
    }

    fun failed(key: Long, name: String, isPrivate: Boolean) {
        if (!allowed()) return
        val b = finished(R.drawable.ic_notify_download)
            .setContentTitle(title(name, isPrivate))
            .setContentText("Download failed")
            .setAutoCancel(true)
            .setContentIntent(showDownloads())
        postFinished(key, b)
    }

    fun remove(key: Long) {
        runCatching { NotificationManagerCompat.from(app).cancel(id(key)) }
    }
}

/** The Cancel button on a download's notification. */
class DownloadActions : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != DownloadNotifications.ACTION_CANCEL) return
        val key = intent.getLongExtra(DownloadNotifications.EXTRA_KEY, Long.MIN_VALUE)
        if (key != Long.MIN_VALUE) Downloads.cancel(key)
    }
}
