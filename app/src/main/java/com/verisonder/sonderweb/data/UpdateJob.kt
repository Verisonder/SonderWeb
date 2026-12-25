package com.verisonder.sonderweb.data

import android.annotation.TargetApi
import android.app.PendingIntent
import android.app.job.JobInfo
import android.app.job.JobParameters
import android.app.job.JobScheduler
import android.app.job.JobService
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.os.Build
import com.verisonder.sonderweb.browser.Browser
import com.verisonder.sonderweb.browser.Downloads
import com.verisonder.sonderweb.browser.MediaPlayback
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Puts a new version in while you're away. Installing closes the app, so it waits until you've been
 * gone a while, and never does it with something playing or downloading, or with private tabs open
 * (they aren't kept). Open tabs are saved as you leave and come back with the new version.
 */
class UpdateJob : JobService() {
    private var scope: CoroutineScope? = null

    override fun onStartJob(params: JobParameters): Boolean {
        if (!AppUpdate.CAN_ALONE || !Prefs(this).autoUpdate || !AppUpdate.allowed(this)) return false
        val work = CoroutineScope(SupervisorJob() + Dispatchers.Main)
        scope = work
        work.launch {
            val again = runCatching { update() }.getOrDefault(true)
            jobFinished(params, again)
        }
        return true
    }

    /** True: not now, try again later. */
    private suspend fun update(): Boolean {
        if (busy()) return true
        // (Nothing newer any more: put in by hand meanwhile.)
        val (version, file) = AppUpdate.finished(this) ?: return AppUpdate.available != null
        if (AppUpdate.stuck(this) == version) return false
        // The download took a while: you may be back.
        if (busy()) return true
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) install(version, file)
        return false
    }

    private fun busy(): Boolean = inUse || MediaPlayback.playing || Downloads.live.isNotEmpty() || Browser.tabs.any { it.isPrivate }

    @TargetApi(Build.VERSION_CODES.S)
    private suspend fun install(version: String, file: File) {
        val installer = packageManager.packageInstaller
        val params = PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL).apply {
            // Nothing but SonderWeb itself, and Android only takes it signed with the same key.
            setAppPackageName(packageName)
            setSize(file.length())
            setRequireUserAction(PackageInstaller.SessionParams.USER_ACTION_NOT_REQUIRED)
        }
        var id = -1
        try {
            withContext(Dispatchers.IO) {
                // Ones that were cut off before.
                installer.mySessions.forEach { runCatching { installer.abandonSession(it.sessionId) } }
                id = installer.createSession(params)
                installer.openSession(id).use { s ->
                    s.openWrite("base.apk", 0, file.length()).use { out ->
                        file.inputStream().use { it.copyTo(out, 256 * 1024) }
                        s.fsync(out)
                    }
                }
            }
            // The last look, right before the app closes.
            if (busy()) {
                installer.abandonSession(id)
                return
            }
            val answer = PendingIntent.getBroadcast(
                this,
                id,
                Intent(this, UpdateAnswer::class.java).putExtra(UpdateAnswer.VERSION, version),
                // Android writes its answer into it.
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE,
            )
            installer.openSession(id).use { it.commit(answer.intentSender) }
        } catch (e: Exception) {
            if (id != -1) runCatching { installer.abandonSession(id) }
            throw e
        }
    }

    override fun onStopJob(params: JobParameters): Boolean {
        scope?.cancel()
        return true
    }

    override fun onDestroy() {
        scope?.cancel()
        super.onDestroy()
    }

    companion object {
        private const val ID = 7300
        private const val WAIT_MS = 20 * 60_000L

        /** SonderWeb is on screen. */
        @Volatile
        var inUse = false

        fun plan(ctx: Context) {
            val job = JobInfo.Builder(ID, ComponentName(ctx, UpdateJob::class.java))
                .setMinimumLatency(WAIT_MS)
                .setBackoffCriteria(WAIT_MS, JobInfo.BACKOFF_POLICY_LINEAR)
                .build()
            runCatching { ctx.getSystemService(JobScheduler::class.java)?.schedule(job) }
        }

        fun cancel(ctx: Context) {
            runCatching { ctx.getSystemService(JobScheduler::class.java)?.cancel(ID) }
        }
    }
}

/** What Android says about an install [UpdateJob] started. (When it worked, the app is a new one.) */
class UpdateAnswer : BroadcastReceiver() {
    override fun onReceive(ctx: Context, intent: Intent) {
        val version = intent.getStringExtra(VERSION) ?: return
        val status = intent.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE)
        if (status == PackageInstaller.STATUS_SUCCESS) return
        // This phone wants to ask, or it failed: no trying over and over, it waits for your tap.
        AppUpdate.setStuck(ctx, version)
        if (status == PackageInstaller.STATUS_FAILURE_INVALID) AppUpdate.discard(ctx, version)
        val id = intent.getIntExtra(PackageInstaller.EXTRA_SESSION_ID, -1)
        if (status == PackageInstaller.STATUS_PENDING_USER_ACTION && id != -1) {
            runCatching { ctx.packageManager.packageInstaller.abandonSession(id) }
        }
    }

    companion object {
        const val VERSION = "version"
    }
}
