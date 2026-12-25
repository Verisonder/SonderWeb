package com.verisonder.sonderweb.data

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.verisonder.sonderweb.browser.Browser
import com.verisonder.sonderweb.core.ThemeSpec
import com.verisonder.sonderweb.core.safe
import java.util.UUID
import org.json.JSONArray

/** The themes you made (Settings › Appearance › Make your own), newest first. */
object MyThemes {
    var list: List<ThemeSpec> by mutableStateOf(emptyList())
        private set

    fun load() {
        list = runCatching {
            val a = JSONArray(Browser.prefs.myThemes.ifEmpty { "[]" })
            (0 until a.length()).mapNotNull { ThemeFile.read(a.getJSONObject(it).toString()) }
        }.getOrDefault(emptyList())
    }

    fun newId() = "my-" + UUID.randomUUID().toString().take(13)

    /** Adds [t], or puts it in the place of the one it was made from. Returns it as it was saved. */
    fun save(t: ThemeSpec): ThemeSpec {
        val s = t.safe()
        keep(if (list.any { it.id == s.id }) list.map { if (it.id == s.id) s else it } else listOf(s) + list)
        return s
    }

    fun delete(t: ThemeSpec) = keep(list.filter { it.id != t.id })

    /** Back to exactly [themes] (Undo). */
    fun keep(themes: List<ThemeSpec>) {
        list = themes
        Browser.prefs.myThemes = JSONArray().also { a -> themes.forEach { a.put(ThemeFile.json(it)) } }.toString()
    }
}
