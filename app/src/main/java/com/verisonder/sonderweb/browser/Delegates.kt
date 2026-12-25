package com.verisonder.sonderweb.browser

import android.graphics.Bitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.verisonder.sonderweb.core.UrlText
import org.mozilla.geckoview.AllowOrDeny
import org.mozilla.geckoview.GeckoResult
import org.mozilla.geckoview.GeckoSession
import org.mozilla.geckoview.GeckoSession.ContentDelegate
import org.mozilla.geckoview.GeckoSession.NavigationDelegate
import org.mozilla.geckoview.GeckoSession.PermissionDelegate
import org.mozilla.geckoview.GeckoSession.ProgressDelegate
import org.mozilla.geckoview.WebRequestError
import org.mozilla.geckoview.WebResponse

/** Wires a tab's engine session to its Compose state. */
object Delegates {

    fun attach(tab: Tab) {
        val s = tab.session
        s.setNavigationDelegate(navigation(tab))
        s.setProgressDelegate(progress(tab))
        s.setContentDelegate(content(tab))
        s.setPermissionDelegate(Permissions.delegate(tab))
        s.setPromptDelegate(Prompts.delegate(tab))
        s.setScrollDelegate(object : GeckoSession.ScrollDelegate {
            override fun onScrollChanged(session: GeckoSession, scrollX: Int, scrollY: Int) {
                Bar.onScroll(tab, scrollY)
                // At its top until it has really left it: one pixel more or less, with a finger
                // resting near the top, would make the status bar come and go.
                val top = scrollY <= 0 || (tab.atTop && scrollY <= Bar.THRESHOLD)
                if (tab.atTop != top) tab.atTop = top
                // Once scrolling settles, pick up the colours now at the page's edges.
                // Again a moment later: sites often slide their own header back in after you stop.
                Browser.main.removeCallbacks(resample)
                Browser.main.removeCallbacks(resampleLate)
                Browser.main.postDelayed(resample, 220)
                Browser.main.postDelayed(resampleLate, 900)
            }
        })
        Translate.attach(tab)
        Printing.attach(tab)
        BackPeek.attach(tab)
        Pip.attach(tab)
        GoogleAccount.attach(tab)
        FxaChannel.attach(tab)
        Extensions.attach(tab)
    }

    private fun navigation(tab: Tab) = object : NavigationDelegate {
        override fun onLocationChange(
            session: GeckoSession,
            url: String?,
            perms: MutableList<PermissionDelegate.ContentPermission>,
            hasUserGesture: Boolean,
        ) {
            // about:blank is the start page, not a site.
            // A restored tab that hasn't loaded yet keeps showing the address it will open.
            // A new session reports its empty first page after the real one was asked for:
            // while that loads it isn't the start page (it used to flash in on launch).
            // Moving on to another page: the picture of the one you're leaving stays at hand for
            // the back gesture.
            if (url != null && url != "about:blank" && url != tab.url && tab.url.isNotEmpty()) BackPeek.leaving(tab, tab.url)
            if (url == null || url == "about:blank") {
                if (!tab.loading || tab.startedPage) tab.url = tab.pendingUrl ?: ""
                tab.pageUrl = ""
            } else {
                tab.url = url
                tab.pageUrl = url
                tab.opening = false
            }
            tab.blockedBadge = ""
            Browser.saveSoon()
            noteState(tab)
        }

        override fun onCanGoBack(session: GeckoSession, canGoBack: Boolean) {
            tab.canGoBack = canGoBack
        }

        override fun onCanGoForward(session: GeckoSession, canGoForward: Boolean) {
            tab.canGoForward = canGoForward
        }

        override fun onLoadRequest(
            session: GeckoSession,
            request: NavigationDelegate.LoadRequest,
        ): GeckoResult<AllowOrDeny>? {
            val uri = request.uri
            // Leaving this page for another: a last picture of it as you see it now (scrolled
            // where you were), for the back gesture's peek when you come back.
            if (tab === Browser.current && request.target == NavigationDelegate.TARGET_WINDOW_CURRENT &&
                !request.isRedirect && UrlText.isWeb(uri) && UrlText.isWeb(tab.url) && uri != tab.url
            ) {
                capture(tab, thumbnail = false)
            }
            if (UrlText.isInternal(uri)) {
                // A link to another site tapped while this tab plays a video: it opens in a new tab
                // and the video keeps going in the floating window.
                if (UrlText.isWeb(uri) && request.hasUserGesture && !request.isDirectNavigation &&
                    !request.isRedirect && request.target == NavigationDelegate.TARGET_WINDOW_CURRENT &&
                    Browser.keepsPlaying(tab) && Browser.siteOf(uri) != Browser.siteOf(tab.url)
                ) {
                    Browser.main.post { Browser.newTab(uri, isPrivate = tab.isPrivate, opener = tab) }
                    return GeckoResult.deny()
                }
                // A link you tapped that an installed app can also open: you're asked first,
                // and the page waits for your answer.
                if (UrlText.isWeb(uri) && request.hasUserGesture && !request.isDirectNavigation &&
                    request.target == NavigationDelegate.TARGET_WINDOW_CURRENT &&
                    AppLinks.askForWebLink(tab, uri)
                ) {
                    return GeckoResult.deny()
                }
                return GeckoResult.allow()
            }
            // tel:, mailto:, intent:, market: … belong to other apps, and open only after you say so.
            // A page trying it on its own (you didn't tap anything) is named, so you know who asks.
            val byPage = !request.hasUserGesture && !request.isDirectNavigation
            if (!AppLinks.askForAppLink(tab, uri, byPage) && !byPage) Browser.host?.toast("No app can open this link")
            return GeckoResult.deny()
        }

        // A frame inside the page (an ad, an embedded widget) trying to open an app: asked the same way.
        override fun onSubframeLoadRequest(
            session: GeckoSession,
            request: NavigationDelegate.LoadRequest,
        ): GeckoResult<AllowOrDeny>? {
            val uri = request.uri
            if (UrlText.isInternal(uri)) return GeckoResult.allow()
            AppLinks.askForAppLink(tab, uri, byPage = !request.hasUserGesture)
            return GeckoResult.deny()
        }

        override fun onNewSession(session: GeckoSession, uri: String): GeckoResult<GeckoSession>? {
            val t = Browser.newTab(uri, isPrivate = tab.isPrivate, select = true, opener = tab, open = false)
            t.url = uri
            t.opening = true
            return GeckoResult.fromValue(t.session)
        }

        override fun onLoadError(
            session: GeckoSession,
            uri: String?,
            error: WebRequestError,
        ): GeckoResult<String>? {
            // Something typed with a dot in it that turned out not to be a site: searched for instead.
            if (Retry.searchInstead(tab, uri, error.code)) return GeckoResult.fromValue(ErrorPage.empty)
            tab.loading = false
            Retry.failed(tab, uri, error.code)
            return GeckoResult.fromValue(ErrorPage.html(uri, error))
        }
    }

    /**
     * The engine tells which pages are behind and ahead only now and then: asked for just after
     * you've moved on, so that back still works should the page have to be opened again.
     */
    private fun noteState(tab: Tab) {
        Browser.main.postDelayed({
            if (tab === Browser.current && tab.session.isOpen && UrlText.isWeb(tab.url)) runCatching { tab.session.flushSessionState() }
        }, 300)
    }

    private fun progress(tab: Tab) = object : ProgressDelegate {
        override fun onPageStart(session: GeckoSession, url: String) {
            if (url == "about:blank") return
            if (tab === Browser.current) Bar.show()
            tab.loading = true
            tab.startedPage = true
            tab.atTop = true
            tab.progress = 5
            tab.url = url
            if (tab.loginDeclined != null && tab.loginDeclined != UrlText.host(url)) tab.loginDeclined = null
            Prompts.lent?.let { if (it.tab === tab && it.host != UrlText.host(url)) Prompts.lent = null }
            Unstick.started(tab)
        }

        override fun onPageStop(session: GeckoSession, success: Boolean) {
            tab.loading = false
            if (tab.startedPage) tab.covered = false
            tab.progress = 100
            Retry.stopped(tab, success)
            Unstick.stopped(tab, success)
            if (tab.checkAfterReload) {
                tab.checkAfterReload = false
                // Refreshed and still empty: the screen surface is broken, not the page. A fresh
                // surface, never another reload.
                Browser.main.postDelayed({
                    if (Browser.current === tab) checkPainted(tab, attempt = 1, lastAttempt = 1, afterReload = true)
                }, 600)
            }
            if (success && !tab.isPrivate && Browser.prefs.saveHistory && UrlText.isWeb(tab.url)) {
                Browser.historyOf(tab).visit(tab.url, tab.title)
            }
            noteState(tab)
            capture(tab)
            // Pages often finish drawing their header just after loading. Loaded, yet nothing on
            // screen: the surface it draws into is stuck, which this look finds too.
            Browser.main.postDelayed({ if (Browser.current === tab) capture(tab, thumbnail = false, checkBlack = true) }, 750)
        }

        override fun onProgressChange(session: GeckoSession, progress: Int) {
            tab.progress = progress
            Unstick.progressed(tab, progress)
        }

        override fun onSecurityChange(session: GeckoSession, securityInfo: ProgressDelegate.SecurityInformation) {
            tab.secure = securityInfo.isSecure
            tab.certIssuer = runCatching {
                val name = securityInfo.certificate?.issuerX500Principal?.name.orEmpty()
                (Regex("(?:^|,)O=(\"[^\"]*\"|[^,]*)").find(name) ?: Regex("(?:^|,)CN=([^,]*)").find(name))
                    ?.groupValues?.get(1)?.trim('"', ' ')?.takeIf { it.isNotEmpty() }
            }.getOrNull()
        }

        override fun onSessionStateChange(session: GeckoSession, sessionState: GeckoSession.SessionState) {
            tab.state = sessionState
        }
    }

    /** Pixels at the bottom of the page view that the bar covers (set by the screen). */
    @Volatile
    var coveredBottom = 0

    // The first only reads the colours: the picture for the back gesture comes with the second.
    private val resample = Runnable { Browser.current?.let { capture(it, thumbnail = false, peek = false) } }
    private val resampleLate = Runnable { Browser.current?.let { capture(it, thumbnail = false) } }

    private fun content(tab: Tab) = object : ContentDelegate {
        override fun onFirstContentfulPaint(session: GeckoSession) {
            if (tab.covered) reveal(tab) else capture(tab, thumbnail = false)
        }

        override fun onTitleChange(session: GeckoSession, title: String?) {
            tab.title = title ?: ""
            if (!tab.isPrivate && Browser.prefs.saveHistory && UrlText.isWeb(tab.url) && !title.isNullOrBlank()) {
                Browser.historyOf(tab).setTitle(tab.url, title)
            }
        }

        override fun onShowDynamicToolbar(session: GeckoSession) {
            if (tab === Browser.current) Bar.show()
        }

        override fun onFullScreen(session: GeckoSession, fullScreen: Boolean) {
            Browser.host?.setFullscreen(fullScreen)
        }

        override fun onCloseRequest(session: GeckoSession) {
            Browser.close(tab)
        }

        override fun onExternalResponse(session: GeckoSession, response: WebResponse) {
            val type = response.headers.entries.firstOrNull { it.key.equals("Content-Type", true) }?.value.orEmpty()
            if (type.startsWith("application/x-xpinstall") || response.uri.substringBefore('?').endsWith(".xpi")) {
                // An extension: add it instead of downloading the file.
                runCatching { response.body?.close() }
                Extensions.installFrom(response.uri)
                Browser.main.post { Browser.wasDownload(tab) }
                return
            }
            Downloads.save(response, tab.isPrivate)
            Browser.main.post { Browser.wasDownload(tab) }
        }

        override fun onContextMenu(
            session: GeckoSession,
            screenX: Int,
            screenY: Int,
            element: ContentDelegate.ContextElement,
        ) {
            ContextMenu.show(tab, element)
        }

        override fun onFirstComposite(session: GeckoSession) {
            tab.drawn = true
        }

        override fun onPaintStatusReset(session: GeckoSession) {
            tab.drawn = false
            watchDrawn(tab)
        }

        override fun onCrash(session: GeckoSession) {
            val now = android.os.SystemClock.elapsedRealtime()
            tab.crashes = tab.crashes.filter { now - it < 60_000 } + now
            if (tab.crashes.size < 3) {
                recover(tab)
                return
            }
            // Crashed three times within a minute: loading it again would only go on like that.
            silence(tab)
            Browser.putToSleep(tab)
            if (Browser.current === tab) {
                Browser.host?.toast("This page keeps crashing", "Try again") {
                    tab.crashes = emptyList()
                    Browser.wakeTab(tab)
                }
            }
        }

        override fun onKill(session: GeckoSession) {
            recover(tab)
        }
    }

    /**
     * The page's process died: reopen the session on the same address. Closing the session took
     * its drawing surface away for good, so the view showing it is handed the session again;
     * otherwise the page loads but never shows (and a refresh doesn't help).
     * A page you aren't looking at waits until you go to it: loading it at once, just after the
     * phone ended it for want of memory, would only get it (or another) ended again.
     */
    fun recover(tab: Tab) {
        val url = tab.url
        val view = Browser.host?.geckoViewFor(tab)
        if (tab.session.isOpen) tab.session.close()
        silence(tab)
        if ((Browser.current !== tab && Browser.mini !== tab) || !onScreen()) {
            Browser.putToSleep(tab)
            return
        }
        tab.session.open(Browser.runtime)
        tab.ready = true
        if (view != null && view.session === tab.session) {
            runCatching {
                view.releaseSession()
                view.setSession(tab.session)
            }
        }
        tab.reopened++
        tab.loading = false
        tab.asleep = false
        tab.pendingUrl = null
        tab.pendingState = null
        if (UrlText.isWeb(url)) {
            // The new session's own empty first page isn't the start page.
            tab.loading = true
            tab.startedPage = false
            // In the page's own colours until it's there again, not an empty screen.
            tab.covered = true
            // With its back and forward pages, and where you were on it.
            val state = Browser.stateOf(tab)
            if (state != null) {
                tab.session.restoreState(state)
            } else {
                // Known only up to the page before this one: that one goes back in place, and this
                // one is opened after it.
                val before = tab.state?.takeIf { s -> runCatching { UrlText.isWeb(s[s.currentIndex].uri) }.getOrDefault(false) }
                if (before != null) tab.session.restoreState(before)
                tab.session.loadUri(url)
            }
        }
    }

    /** The page is gone, and with it whatever it was playing. */
    private fun silence(tab: Tab) {
        tab.videoPlaying = false
        tab.mediaPlaying = false
        tab.media = null
        Pip.forget(tab)
        Browser.host?.updatePip()
    }

    /**
     * The page has drawn something: lift the cover once it looks like the page we expect.
     * Sites often paint a plain white page first and their real colours a moment later, so with
     * remembered colours we wait (up to ~0.75 s) until the page shows them.
     */
    private fun reveal(tab: Tab, tries: Int = 0) {
        if (!tab.covered) return
        val wantTop = tab.edgeTop
        val wantBottom = tab.edgeBottom
        val view = Browser.host?.geckoViewFor(tab)
        if (view == null || (wantTop == null && wantBottom == null) || tries >= 5) {
            tab.covered = false
            capture(tab, thumbnail = false)
            return
        }
        runCatching {
            view.capturePixels().accept({ bmp: Bitmap? ->
                var top: Int? = null
                var bottom: Int? = null
                if (bmp != null && bmp.width >= 2 && bmp.height >= 4) {
                    val bottomY = (bmp.height - coveredBottom - 3).coerceIn(1, bmp.height - 2)
                    top = runCatching { edgeColor(bmp, 1) }.getOrNull()
                    bottom = runCatching { edgeColor(bmp, bottomY) }.getOrNull()
                }
                bmp?.recycle()
                Browser.main.post {
                    if (!tab.covered) return@post
                    if (near(top, wantTop) || near(bottom, wantBottom)) {
                        tab.covered = false
                        capture(tab, thumbnail = false)
                    } else {
                        Browser.main.postDelayed({ reveal(tab, tries + 1) }, 150)
                    }
                }
            }, { Browser.main.post { tab.covered = false } })
        }.onFailure { tab.covered = false }
    }

    private fun near(a: Int?, b: Int?): Boolean {
        if (a == null || b == null) return false
        return (0..2).all { i ->
            val shift = i * 8
            kotlin.math.abs(((a shr shift) and 0xFF) - ((b shr shift) and 0xFF)) <= 28
        }
    }

    /** Page pictures are worked on here: they're as big as the screen, too slow for the main thread. */
    private val shots = java.util.concurrent.Executors.newSingleThreadExecutor()

    /**
     * Reads the page's edge colours and, for normal tabs, keeps a small picture for the tab
     * switcher ([thumbnail]) and one for the back gesture ([peek]). [checkBlack]: the page just
     * loaded; if it's all black, or no picture can be taken, the surface it draws into is stuck
     * and gets renewed.
     */
    fun capture(tab: Tab, thumbnail: Boolean = true, peek: Boolean = true, checkBlack: Boolean = false) {
        // Still covered: the page hasn't really drawn yet, keep the remembered colours.
        if (tab.covered) return
        val look = checkBlack && Browser.current === tab && onScreen() && UrlText.isWeb(tab.url)
        if (look && !tab.drawn) {
            repairSurface(tab)
            return
        }
        val view = Browser.host?.geckoViewFor(tab) ?: return
        // The page the picture is of: the address now, not when the picture comes back (you may
        // have moved on by then).
        val url = tab.url
        val stuck = { if (look && Browser.current === tab) repairSurface(tab, force = true) }
        runCatching {
            view.capturePixels().accept({ bmp: Bitmap? ->
                if (bmp == null || bmp.width < 2 || bmp.height < 4) {
                    bmp?.recycle()
                    stuck()
                    return@accept
                }
                // Not kept for the back gesture if the tab moved on meanwhile: the picture may
                // already show the next page.
                val keep = peek && tab.url == url
                shots.execute {
                    runCatching { read(tab, url, bmp, thumbnail, keep, look) }
                    // Screen-sized: given back at once instead of piling up.
                    bmp.recycle()
                }
            }, { stuck() })
        }.onFailure { stuck() }
    }

    /** The slow part of [capture], off the main thread. */
    private fun read(tab: Tab, url: String, bmp: Bitmap, thumbnail: Boolean, peek: Boolean, look: Boolean) {
        val top = runCatching { edgeColor(bmp, 1) }.getOrNull()
        // The page's own bottom, just above the part the bar covers (the engine leaves that unpainted).
        val bottomY = (bmp.height - coveredBottom - 3).coerceIn(1, bmp.height - 2)
        val bottom = runCatching { edgeColor(bmp, bottomY) }.getOrNull()
        val flat = runCatching { isFlat(bmp) }.getOrDefault(false)
        val black = flat && bmp.getPixel(bmp.width / 2, bmp.height / 3).let { c ->
            ((c shr 16) and 0xFF) + ((c shr 8) and 0xFF) + (c and 0xFF) <= 12
        }
        // For the back gesture's peek, when you come back here from the next page.
        if (peek) BackPeek.remember(tab, url, bmp)
        // No pictures of private pages, not even in memory: only the two colours.
        val small = if (thumbnail && !tab.isPrivate) {
            val w = 360
            val h = (bmp.height * w / bmp.width).coerceAtLeast(1)
            Bitmap.createScaledBitmap(bmp, w, h, true).let { if (it === bmp) bmp.copy(Bitmap.Config.ARGB_8888, false) else it }
        } else {
            null
        }
        Browser.main.post {
            // Gone to the start page meanwhile: these were the last page's colours.
            if (tab.isBlank) return@post
            tab.lastFlat = flat
            // A busy edge (a picture, not a header bar): plain page colour instead.
            tab.edgeTop = top
            if (bottom != null) tab.edgeBottom = bottom
            if (small != null) {
                tab.thumbnail = small.asImageBitmap()
                // Kept for next time the app opens (normal tabs only; private ones never get here).
                com.verisonder.sonderweb.data.Thumbs.save(Browser.app, tab.url, small)
                tab.thumbUrl = tab.url
            }
            if (!black) {
                tab.blackTries = 0
            } else if (look && Browser.current === tab && tab.blackTries < 2) {
                tab.blackTries++
                repairSurface(tab, force = true)
            }
        }
    }

    /**
     * Back in the app: if a page that had something on it now shows one flat colour, the engine
     * lost its drawing while you were away (it stays empty until a refresh), so it's reloaded.
     */
    fun checkPainted(tab: Tab, attempt: Int = 0, lastAttempt: Int = 2, afterReload: Boolean = false) {
        // A page that really is one plain colour is left alone.
        if (tab.covered || (!afterReload && tab.flatWhenLeft == true) || !UrlText.isWeb(tab.url)) return
        val view = Browser.host?.geckoViewFor(tab) ?: return
        // Still empty (or the engine can't even take a picture of it). The page itself is usually
        // fine (a refresh doesn't help): it's the screen surface it draws into that went blank.
        // 1: hand the page to the view again; 2: give the view a fresh surface and wake the page;
        // 3: as a last resort, reload.
        val empty = {
            Browser.main.post {
                if (Browser.current === tab && tab.session.isOpen && view.session === tab.session) {
                    when (attempt) {
                        0 -> {
                            view.releaseSession()
                            view.setSession(tab.session)
                        }
                        1 -> {
                            // The surface view itself must be hidden for a frame or two for Android
                            // to throw its surface away and make a new one (hiding the parent isn't enough).
                            val surface = (0 until view.childCount).map { view.getChildAt(it) }
                                .firstOrNull { it is android.view.SurfaceView } ?: view
                            tab.session.setActive(false)
                            surface.visibility = android.view.View.INVISIBLE
                            view.postDelayed({
                                surface.visibility = android.view.View.VISIBLE
                                tab.session.setActive(true)
                            }, 80)
                        }
                        else -> {
                            tab.lastFlat = null
                            Browser.refresh(tab)
                        }
                    }
                    if (attempt < lastAttempt) {
                        view.postDelayed({ if (Browser.current === tab) checkPainted(tab, attempt + 1, lastAttempt, afterReload) }, 900)
                    }
                }
            }
        }
        runCatching {
            view.capturePixels().accept({ bmp: Bitmap? ->
                if (bmp == null || bmp.width < 2 || bmp.height < 4) {
                    empty()
                    return@accept
                }
                val flat = runCatching { isFlat(bmp) }.getOrDefault(false)
                bmp.recycle()
                if (flat) empty()
            }, { empty() })
        }.onFailure { empty() }
    }

    /** The app is on screen (not just alive in the back). */
    private fun onScreen(): Boolean =
        (Browser.host as? androidx.lifecycle.LifecycleOwner)?.lifecycle?.currentState
            ?.isAtLeast(androidx.lifecycle.Lifecycle.State.STARTED) == true

    /**
     * The engine threw the page's drawing away (its drawing process restarted, the view changed).
     * It normally draws again at once. Still nothing a moment later while you're in the app: the
     * surface is stuck black while the page keeps loading behind it, so it gets a fresh one.
     */
    private fun watchDrawn(tab: Tab) {
        Browser.main.postDelayed({
            if (!tab.drawn && Browser.current === tab && onScreen()) repairSurface(tab)
        }, 1500)
    }

    /**
     * A fresh screen surface for the page, without reloading it: first the page is handed to the
     * view again; still not drawn (or [force]) a moment later, the view gets a new surface and
     * the page is woken. At most once every 10 s.
     */
    fun repairSurface(tab: Tab, force: Boolean = false, step: Int = 0) {
        if (step == 0) {
            val now = System.currentTimeMillis()
            if (now - tab.repairedAt < 10_000) return
            tab.repairedAt = now
        }
        val view = Browser.host?.geckoViewFor(tab) ?: return
        if (!tab.session.isOpen || view.session !== tab.session) return
        runCatching {
            if (step == 0) {
                view.releaseSession()
                view.setSession(tab.session)
            } else {
                tab.session.setActive(false)
                view.requestNewSurface()
                view.postDelayed({ if (tab.session.isOpen && Browser.current === tab) tab.session.setActive(true) }, 80)
            }
        }
        if (step == 0) {
            view.postDelayed({
                if (Browser.current === tab && onScreen() && (force || !tab.drawn)) repairSurface(tab, force, step = 1)
            }, 1200)
        }
    }

    /** One colour everywhere (a grid of points over the page, leaving out the part the bar covers). */
    private fun isFlat(bmp: Bitmap): Boolean {
        val bottom = (bmp.height - coveredBottom - 4).coerceIn(2, bmp.height - 1)
        val first = bmp.getPixel(bmp.width / 2, bottom / 2)
        fun near(a: Int, b: Int): Boolean {
            val dr = ((a shr 16) and 0xFF) - ((b shr 16) and 0xFF)
            val dg = ((a shr 8) and 0xFF) - ((b shr 8) and 0xFF)
            val db = (a and 0xFF) - (b and 0xFF)
            return kotlin.math.abs(dr) + kotlin.math.abs(dg) + kotlin.math.abs(db) <= 12
        }
        for (gy in 1..11) {
            val y = (bottom * gy / 12).coerceIn(0, bmp.height - 1)
            for (gx in 1..7) {
                if (!near(bmp.getPixel((bmp.width - 1) * gx / 8, y), first)) return false
            }
        }
        return true
    }

    /** The colour most of a pixel row has (a few points across it), fully opaque. */
    private fun edgeColor(bmp: Bitmap, y: Int): Int? {
        val points = (1..15).map { i -> bmp.getPixel((bmp.width - 1) * i / 16, y) or 0xFF000000.toInt() }
        // Near-identical shades count as one; the colour must cover most of the row.
        val groups = points.groupBy { it and 0xFFF8F8F8.toInt() }
        val best = groups.maxByOrNull { it.value.size }!!.value
        return if (best.size * 10 >= points.size * 7) best.first() else null
    }
}
