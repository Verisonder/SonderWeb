package com.verisonder.sonderweb.browser

import android.app.Activity
import android.content.Context
import android.print.PrintManager
import java.io.InputStream
import org.mozilla.geckoview.GeckoResult
import org.mozilla.geckoview.GeckoSession
import org.mozilla.geckoview.GeckoViewPrintDocumentAdapter

/**
 * Printing and "Save as PDF": a page's own print button (window.print, e.g. an invoice's
 * "Save as PDF") and ⋮ › Print. The engine turns the page into a PDF; Android's print screen
 * then offers Save as PDF and any printer set up on the phone.
 */
object Printing {

    fun attach(tab: Tab) {
        tab.session.setPrintDelegate(object : GeckoSession.PrintDelegate {
            // ⋮ › Print: the whole page as it is now.
            override fun onPrint(session: GeckoSession) {
                session.saveAsPdf().accept(
                    { pdf -> if (pdf != null) Browser.main.post { show(tab, pdf, null) } },
                    { failed() },
                )
            }

            override fun onPrint(pdfInputStream: InputStream) {
                Browser.main.post { show(tab, pdfInputStream, null) }
            }

            // The page asked to print: the engine already made the PDF.
            override fun onPrintWithStatus(pdfInputStream: InputStream): GeckoResult<Boolean> {
                val finished = GeckoResult<Boolean>()
                Browser.main.post { show(tab, pdfInputStream, finished) }
                return finished
            }
        })
    }

    /** ⋮ › Print. */
    fun print(tab: Tab) {
        runCatching { tab.session.printPageContent() }.onFailure { failed() }
    }

    private fun show(tab: Tab, pdf: InputStream, finished: GeckoResult<Boolean>?) {
        val activity = Browser.host as? Activity
        if (activity == null || activity.isFinishing) {
            finished?.completeExceptionally(IllegalStateException("No screen to print from"))
            return
        }
        runCatching {
            val manager = activity.getSystemService(Context.PRINT_SERVICE) as PrintManager
            val adapter = GeckoViewPrintDocumentAdapter(pdf, activity, finished)
            // The job's name is the file name Save as PDF suggests.
            manager.print(jobName(tab), adapter, null)
        }.onFailure {
            finished?.completeExceptionally(it)
            failed()
        }
    }

    private fun jobName(tab: Tab): String =
        tab.title.replace(Regex("[\\\\/:*?\"<>|\\n\\r\\t]+"), " ").trim().take(80).ifBlank { "SonderWeb" }

    private fun failed() {
        Browser.main.post { Browser.host?.toast("Couldn't print this page") }
    }
}
