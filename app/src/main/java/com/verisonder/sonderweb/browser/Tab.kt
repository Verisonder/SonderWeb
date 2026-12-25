package com.verisonder.sonderweb.browser

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.ImageBitmap
import org.mozilla.geckoview.GeckoSession
import org.mozilla.geckoview.GeckoSessionSettings

/** One tab. Its fields are Compose state, so the UI follows the page as it loads. */
class Tab(val id: Long, val isPrivate: Boolean, val profile: String = "") {
    val session: GeckoSession = GeckoSession(
        GeckoSessionSettings.Builder()
            .usePrivateMode(isPrivate)
            // Its profile's own sign-ins and site data (none for the first profile).
            .contextId(if (isPrivate) null else com.verisonder.sonderweb.data.Profiles.contextId(profile))
            .useTrackingProtection(true)
            .userAgentMode(GeckoSessionSettings.USER_AGENT_MODE_MOBILE)
            .viewportMode(GeckoSessionSettings.VIEWPORT_MODE_MOBILE)
            .suspendMediaWhenInactive(false)
            .build(),
    )

    var url by mutableStateOf("")

    /** The page that's really in it ("" = none, or the start page): [url] is already the next one
     *  while that loads, and a file being downloaded never becomes a page. */
    var pageUrl = ""

    /** Opened for an address, and nothing has been shown in it yet. */
    var opening = false

    /** The tab's back/forward pages and where it was, from the engine: brought back by Undo. */
    var state: GeckoSession.SessionState? = null
    var title by mutableStateOf("")
    var progress by mutableIntStateOf(0)
    var loading by mutableStateOf(false)
    var canGoBack by mutableStateOf(false)
    var canGoForward by mutableStateOf(false)
    var secure by mutableStateOf(false)

    /** Who vouches for the site's certificate (its issuer's organisation), for the site panel. */
    var certIssuer: String? = null
    var desktop by mutableStateOf(false)
    var thumbnail by mutableStateOf<ImageBitmap?>(null)

    /** The address its picture is saved under on the phone (pages like Gmail change address
     *  without reloading, so it's saved again under the new one). */
    var thumbUrl: String? = null

    /** The page's colour along its top and bottom edge (ARGB), to fill the strips by the camera
     *  hole and the gesture bar so the page looks edge to edge without anything hidden. */
    var edgeTop by mutableStateOf<Int?>(null)
    var edgeBottom by mutableStateOf<Int?>(null)

    /** Whether the page looked like one flat colour the last time it was looked at (null: not yet). */
    var lastFlat: Boolean? = null

    /** [lastFlat] when you left the app: whether the page had something on it before. Pictures
     *  taken after coming back can't tell (a broken surface looks like a plain page). */
    var flatWhenLeft: Boolean? = null

    /** Counts the times the page's process died and the session was opened again; a view showing
     *  the page must be handed it again, or it stays empty. */
    var reopened by mutableIntStateOf(0)

    /** You refreshed: once the page has loaded, make sure it really shows on screen. */
    var checkAfterReload = false

    /** The engine has drawn the page on screen since its drawing was last thrown away (see
     *  [Delegates.repairSurface]). */
    var drawn = true

    /** When its screen surface was last repaired, so that happens at most every few seconds. */
    var repairedAt = 0L

    /** You cancelled the saved-logins list on this site: it isn't offered again until you leave it. */
    var loginDeclined: String? = null

    /** A page that failed only for want of a network, loaded again by itself (see [Retry]). */
    var retryUrl: String? = null
    var retries = 0

    /** The search or address you just opened here, and when (elapsed ms), until it has loaded: if
     *  the network drops it, it's tried once more by itself. */
    var askedUrl: String? = null
    var askedAt = 0L

    /** What you typed, when [askedUrl] is only a guess that it's a site ("node.js"), and the search
     *  for it that takes over once there turned out to be no such site (see [Retry.searchInstead]). */
    var askedWords: String? = null
    var searchNext: String? = null

    /** You just asked for [url] here. */
    fun asked(url: String, words: String? = null) {
        askedUrl = url
        askedAt = android.os.SystemClock.elapsedRealtime()
        askedWords = words
        searchNext = null
    }

    /** [retryUrl] gets one more try, not several. */
    var retryOnce = false

    /** The last load failed (its error page is what finishes loading next). */
    var loadFailed = false

    /** Watching a load that may be stuck (see [Unstick]): which check, which stage, after a refresh. */
    var watchToken = 0
    var watchStage = 0
    var watchRefresh = false
    var watchMoved = false

    /** True until the page has drawn: meanwhile a cover in the page's colours hides the engine's
     *  empty view, so nothing flashes white. */
    var covered by mutableStateOf(true)

    /** A real page (not the session's empty first page) has started loading since the start page. */
    var startedPage = false

    /** The page is scrolled all the way up (the strip by the camera hole shows only then). */
    var atTop by mutableStateOf(true)

    /** True once the engine session is open and can be shown. */
    var ready by mutableStateOf(false)

    /** uBlock Origin's count of blocked requests on this page (its badge text). */
    var blockedBadge by mutableStateOf("")

    /** Address to load the first time this tab is shown (restored tabs load lazily). */
    var pendingUrl: String? = null

    /** Its engine session isn't open yet (a tab from last time) or any more (the phone ended its page
     *  while you were elsewhere): it opens when you go to the tab. */
    var asleep = false

    /** With [pendingUrl]: its back/forward pages and scroll position, brought back with it. */
    var pendingState: GeckoSession.SessionState? = null

    /** When its page crashed lately (elapsed ms), so one that keeps crashing isn't loaded forever. */
    var crashes: List<Long> = emptyList()

    /** Times its surface was renewed because the page looked all black, with nothing else seen since:
     *  after two the page really is black. */
    var blackTries = 0

    /** Translation: the page's language, the phone's, and what the page is translated to (null = original). */
    var pageLang: String? = null
    var userLang: String? = null
    var translatedTo by mutableStateOf<String?>(null)
    var translating by mutableStateOf(false)

    /** A video is playing in this tab, and its width / height (for picture-in-picture). */
    var videoPlaying = false

    /** The page's media controls, from the engine (to pause when picture-in-picture closes). */
    var media: org.mozilla.geckoview.MediaSession? = null

    /** The engine says media is playing here (sound or video). */
    var mediaPlaying = false
    var videoRatio = 16f / 9f

    /** The site's address before desktop mode was turned on (to go back to its mobile address). */
    var hostBeforeDesktop: String? = null

    /** The address back would go to (null: back leads to the start page). */
    var backUrl: String? = null

    /** The tab that opened this one; closing returns to it. */
    var openerId: Long? = null

    /** Opened for a link from another app: back past its first page closes it and that app comes back. */
    var fromApp by mutableStateOf(false)

    /** The tab you were on when the link from another app came (selected again when this one closes). */
    var returnTo: Long? = null

    /** When this tab was last the current one. Tabs left alone long enough go under "inactive". */
    var lastUsed: Long = System.currentTimeMillis()

    /** True while nothing has been loaded yet: the start page is shown instead of the engine. */
    /** A video or sound is playing in this tab. */
    val playing: Boolean get() = videoPlaying || mediaPlaying

    val isBlank: Boolean get() = url.isEmpty() && pendingUrl == null && !loading

    val displayTitle: String get() = title.ifBlank { url.ifBlank { "New tab" } }
}
