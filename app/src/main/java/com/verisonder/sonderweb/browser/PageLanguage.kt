package com.verisonder.sonderweb.browser

import org.json.JSONObject
import org.mozilla.geckoview.GeckoRuntime
import org.mozilla.geckoview.WebExtension

/**
 * A small extension inside the app, always there: finds the language a page is written in, from
 * its words, on the phone (Translate page › Detect language). It does nothing until it's asked.
 */
object PageLanguage {
    const val ID = "language@sonderweb"
    private const val LOCATION = "resource://android/assets/extensions/language/"

    /** A language on the page and how much of the page is in it, in percent. */
    class Found(val code: String, val part: Int)

    private var port: WebExtension.Port? = null
    private var asked = 0
    private val waiting = HashMap<Int, (List<Found>) -> Unit>()

    fun install(runtime: GeckoRuntime) {
        runtime.webExtensionController.ensureBuiltIn(LOCATION, ID).accept({ ext ->
            if (ext != null) {
                Browser.main.post {
                    runtime.webExtensionController.setAllowedInPrivateBrowsing(ext, true)
                    hook(ext)
                }
            }
        }, { _ -> })
    }

    private fun hook(ext: WebExtension) {
        ext.setMessageDelegate(
            object : WebExtension.MessageDelegate {
                override fun onConnect(p: WebExtension.Port) {
                    port = p
                    p.setDelegate(
                        object : WebExtension.PortDelegate {
                            override fun onPortMessage(message: Any, port: WebExtension.Port) {
                                val m = message as? JSONObject ?: return
                                val list = m.optJSONArray("languages")
                                val found = (0 until (list?.length() ?: 0)).mapNotNull { i ->
                                    list?.optJSONObject(i)?.let { Found(it.optString("code"), it.optInt("part")) }
                                }
                                Browser.main.post { waiting.remove(m.optInt("id"))?.invoke(found) }
                            }

                            override fun onDisconnect(p: WebExtension.Port) {
                                if (port === p) port = null
                            }
                        },
                    )
                }
            },
            "language",
        )
    }

    /** The languages on [tab]'s page, most used first; none when it can't tell. [then] always gets an answer. */
    fun of(tab: Tab, then: (List<Found>) -> Unit) {
        val p = port ?: return then(emptyList())
        val id = ++asked
        waiting[id] = then
        runCatching { p.postMessage(JSONObject().put("id", id).put("url", tab.url)) }
            .onFailure { waiting.remove(id)?.invoke(emptyList()) }
        // A page that's stuck doesn't answer.
        Browser.main.postDelayed({ waiting.remove(id)?.invoke(emptyList()) }, 5000)
    }
}
