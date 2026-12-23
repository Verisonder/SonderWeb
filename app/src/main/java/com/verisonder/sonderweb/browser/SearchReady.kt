package com.verisonder.sonderweb.browser

import android.annotation.SuppressLint
import android.net.Uri
import android.os.SystemClock
import com.verisonder.sonderweb.data.Profiles
import org.mozilla.gecko.GeckoThread
import org.mozilla.gecko.util.ThreadUtils
import org.mozilla.geckoview.GeckoPreferenceController

/**
 * Searches that start at once and don't hang: the connection to your search engine is made while
 * you type, and a lost DNS lookup is given up after a few seconds instead of half a minute.
 */
@SuppressLint("UnsafeOptInUsageError")
object SearchReady {
    /** How many connections the engine may open ahead of need. uBlock Origin sets it to 0, so that
     *  pages can't make any; that stays so, except for the moment our own one is made. */
    private const val AHEAD = "network.http.speculative-parallel-limit"

    /** How long one encrypted DNS lookup may take (ms) before it counts as failed. */
    private const val DNS_WAIT = "network.trr.request_timeout_mode_trronly_ms"

    /** A connection made this recently is still open. */
    private const val FRESH = 20_000L

    private var lastSite = ""
    private var lastAt = 0L

    /** As the app starts. */
    fun start() {
        // The engine waits 30 s for a lookup when only encrypted DNS is allowed: one lost on a weak
        // or changing network looked like a search that never loads. Firefox itself uses 6 s where
        // it's strict about DNS.
        runCatching {
            GeckoPreferenceController.setGeckoPref(DNS_WAIT, 6000, GeckoPreferenceController.PREF_BRANCH_DEFAULT)
                .accept({ }, { })
        }
        // The app was closed in the middle of [connect]: uBlock Origin's choice is put back.
        if (Browser.prefs.connectingAhead) putBack()
    }

    /**
     * You're about to search: connects to your search engine (nothing is sent to it yet). Not in
     * private tabs, nor in added profiles, which don't share connections with the first one.
     */
    fun connect(tab: Tab) {
        if (tab.isPrivate || Profiles.contextId(tab.profile) != null) return
        val engine = Uri.parse(Browser.prefs.engine().template)
        if (engine.scheme != "https" || engine.authority.isNullOrEmpty()) return
        val site = "https://" + engine.authority + "/"
        val now = SystemClock.elapsedRealtime()
        if (site == lastSite && now - lastAt < FRESH) return
        lastSite = site
        lastAt = now
        runCatching {
            GeckoPreferenceController.getGeckoPref(AHEAD).accept({ pref ->
                val limit = pref?.value as? Int ?: return@accept
                if (limit > 0) {
                    open(site)
                    return@accept
                }
                Browser.prefs.connectingAhead = true
                GeckoPreferenceController.setGeckoPref(AHEAD, 6, GeckoPreferenceController.PREF_BRANCH_USER).accept({
                    open(site)
                    Browser.main.postDelayed({ putBack() }, 1500)
                }, { putBack() })
            }, { })
        }
    }

    private fun open(site: String) {
        // Once the engine is running it only listens to this on its own thread (asked from any
        // other, as GeckoWebExecutor does, nothing happens).
        val engine = ThreadUtils.sGeckoHandler ?: return
        engine.post { runCatching { GeckoThread.speculativeConnect(site) } }
        // An idle engine looks at what was posted when something wakes it: any question does.
        runCatching { GeckoPreferenceController.getGeckoPref(AHEAD).accept({ }, { }) }
    }

    private fun putBack() {
        runCatching {
            GeckoPreferenceController.setGeckoPref(AHEAD, 0, GeckoPreferenceController.PREF_BRANCH_USER)
                .accept({ Browser.prefs.connectingAhead = false }, { })
        }
    }
}
