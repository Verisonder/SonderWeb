package com.verisonder.sonderweb.browser

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import com.verisonder.sonderweb.core.UrlText
import org.mozilla.geckoview.GeckoSession
import org.mozilla.geckoview.WebRequestError

/**
 * Pages that failed to load only because the network wasn't there: the app was away (the phone
 * cuts a background app's network) or had just come back (the connection or VPN still waking up).
 * They load again by themselves once you're in the app and online, instead of staying on the
 * error page until you refresh. A search or address you just typed also gets one more try when
 * the network drops it, and words that only looked like an address are searched for.
 */
object Retry {
    /** How long after coming back a failed load still counts as "the network waking up". */
    private const val GRACE = 15_000L

    /** Waits before each new try, in ms. */
    private val waits = longArrayOf(700, 2000, 4000, 7000)

    @Volatile
    private var inFront = true

    @Volatile
    private var backAt = 0L

    private val network = setOf(
        WebRequestError.ERROR_UNKNOWN_HOST,
        WebRequestError.ERROR_OFFLINE,
        WebRequestError.ERROR_NET_RESET,
        WebRequestError.ERROR_NET_INTERRUPT,
        WebRequestError.ERROR_NET_TIMEOUT,
    )

    /** A page failed to load. */
    fun failed(tab: Tab, uri: String?, code: Int) {
        tab.loadFailed = true
        if (uri == null || !UrlText.isWeb(uri) || code !in network) return
        val now = System.currentTimeMillis()
        val waking = !inFront || now - backAt <= GRACE
        // While you're using the app: only what you just searched for or typed, once.
        if (!waking && !worthAnother(tab, uri, code)) return
        tab.retryOnce = !waking
        if (tab.retryUrl != uri) {
            tab.retryUrl = uri
            tab.retries = 0
        }
        if (inFront) schedule(tab)
    }

    /**
     * Whether a search or address you just opened failed because of a hiccup. An address that
     * doesn't exist is answered quickly; a lookup that took seconds was lost on the way.
     */
    private fun worthAnother(tab: Tab, uri: String, code: Int): Boolean {
        val asked = tab.askedUrl ?: return false
        if (UrlText.host(uri) != UrlText.host(asked) || !online()) return false
        val took = android.os.SystemClock.elapsedRealtime() - tab.askedAt
        return code != WebRequestError.ERROR_UNKNOWN_HOST || took > 3000
    }

    /**
     * You typed words with a dot between them ("node.js"), and there is no site by that name: they
     * are searched for, in place of the error page. Not while the network itself is the problem: a
     * lookup that got lost, or one just after coming back to the app, is tried again first.
     */
    fun searchInstead(tab: Tab, uri: String?, code: Int): Boolean {
        val words = tab.askedWords ?: return false
        if (code != WebRequestError.ERROR_UNKNOWN_HOST || uri == null || !inFront || !online()) return false
        if (UrlText.host(uri) != UrlText.host(tab.askedUrl)) return false
        val triedAgain = tab.retryUrl == uri && tab.retries > 0
        val took = android.os.SystemClock.elapsedRealtime() - tab.askedAt
        val waking = System.currentTimeMillis() - backAt <= GRACE
        if (!triedAgain && (waking || took > 3000)) return false
        tab.retryUrl = null
        tab.retries = 0
        tab.askedWords = null
        tab.loadFailed = true
        tab.searchNext = Browser.prefs.engine().urlFor(words)
        // Normally as soon as the empty page is there (see [stopped]); this is in case it never says so.
        Browser.main.postDelayed({ search(tab) }, 600)
        return true
    }

    /** The search takes the place of the site that wasn't there: back goes to the page before it. */
    private fun search(tab: Tab) {
        val url = tab.searchNext ?: return
        tab.searchNext = null
        if (tab !in Browser.tabs || !tab.session.isOpen) return
        tab.asked(url)
        tab.url = url
        tab.loading = true
        tab.session.load(GeckoSession.Loader().uri(url).flags(GeckoSession.LOAD_FLAGS_REPLACE_HISTORY))
    }

    /** A load finished. After a failure this is the error page finishing: keep trying. */
    fun stopped(tab: Tab, success: Boolean) {
        if (tab.loadFailed) {
            tab.loadFailed = false
            if (tab.searchNext != null) Browser.main.post { search(tab) }
            return
        }
        if (success) {
            tab.retryUrl = null
            tab.retries = 0
            tab.askedUrl = null
            tab.askedWords = null
        }
    }

    /** Back in the app: the pages that failed while you were away load again. */
    fun back() {
        inFront = true
        backAt = System.currentTimeMillis()
        Browser.tabs.filter { it.retryUrl != null }.forEach { schedule(it) }
    }

    fun away() {
        inFront = false
    }

    private fun schedule(tab: Tab) {
        val n = tab.retries
        if (n >= (if (tab.retryOnce) 1 else waits.size)) {
            tab.retryUrl = null
            return
        }
        tab.retries = n + 1
        Browser.main.postDelayed({ attempt(tab) }, waits[n])
    }

    private fun attempt(tab: Tab) {
        val url = tab.retryUrl ?: return
        if (!inFront) return
        // You've gone somewhere else meanwhile, or closed the tab.
        if (UrlText.host(tab.url) != UrlText.host(url) || tab !in Browser.tabs || !tab.session.isOpen) {
            tab.retryUrl = null
            return
        }
        // Still no connection: wait for the next try without loading the error page again.
        if (!online()) {
            schedule(tab)
            return
        }
        tab.session.reload()
    }

    private fun online(): Boolean = runCatching {
        val cm = Browser.app.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val caps = cm.getNetworkCapabilities(cm.activeNetwork) ?: return false
        caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }.getOrDefault(true)
}
