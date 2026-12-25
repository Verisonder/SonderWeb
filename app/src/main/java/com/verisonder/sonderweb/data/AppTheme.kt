package com.verisonder.sonderweb.data

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.verisonder.sonderweb.browser.Browser
import com.verisonder.sonderweb.core.SonderThemes
import com.verisonder.sonderweb.core.ThemeSpec
import com.verisonder.sonderweb.core.safe

/** The theme in use; null = SonderWeb's own look. Private tabs always keep their own. */
object AppTheme {
    var current: ThemeSpec? by mutableStateOf(null)
        private set

    /** The theme from last time, once the settings are there. */
    fun load() {
        current = Browser.prefs.look.takeIf { it.isNotEmpty() }?.let { ThemeFile.read(it) }?.let { SonderThemes.latest(it) }
    }

    /** Uses [theme] from now on (null: SonderWeb's own look again). */
    fun use(theme: ThemeSpec?) {
        val t = theme?.safe()
        Browser.prefs.look = t?.let { ThemeFile.write(it) }.orEmpty()
        current = t
    }
}
