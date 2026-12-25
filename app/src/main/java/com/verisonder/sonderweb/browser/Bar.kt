package com.verisonder.sonderweb.browser

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/**
 * How the address bar gets out of the way (Settings › Appearance):
 *  0  always shown;
 *  1  slides away while you scroll down, back when you scroll up, reach the top, switch tabs
 *     or a page starts loading (the default). Swipe it down or sideways and it stays hidden
 *     until you tap its handle;
 *  2  shrinks into a small button while you scroll down; tap it, or scroll back to the top
 *     of the page, to bring the bar back.
 */
object Bar {
    const val ALWAYS = 0
    const val SLIDE = 1
    const val BUTTON = 2

    var hidden by mutableStateOf(false)
        private set

    /** You swiped the bar down (slide mode): it stays hidden at the bottom edge, whatever the page
     *  does (scrolling up, reaching the top, a new page), until you tap its handle. */
    var down by mutableStateOf(false)
        private set

    /** The small button tucked away at the bottom edge (long-press), until you tap its handle. Kept until then. */
    val tuckedState = mutableStateOf(false)

    var mode = SLIDE
        private set

    /** A theme's bar that folds into a round button when you swipe it away, whatever [mode] says. */
    var folds = false

    private val lastY = HashMap<Long, Int>()
    private var travel = 0

    /** Scroll distance (in page pixels) before the bar reacts, so small jitters don't flicker it. */
    private const val THRESHOLD = 24

    fun setMode(m: Int) {
        if (m == mode) return
        mode = m
        travel = 0
        down = false
        hidden = m == BUTTON
    }

    /**
     * Settings › Appearance › Show on scroll up: you scrolled up a little (or are at the top), so
     * the phone's status bar shows; scrolling down hides it again. Whatever the bar does.
     */
    var scrolledUp by mutableStateOf(true)
        private set
    private var upTravel = 0

    fun onScroll(tab: Tab, y: Int) {
        val prev = lastY.put(tab.id, y) ?: y
        if (tab === Browser.current) {
            val d = y - prev
            if (y <= 0) {
                upTravel = 0
                scrolledUp = true
            } else if (d != 0) {
                upTravel = if ((d > 0) == (upTravel > 0)) upTravel + d else d
                if (upTravel > THRESHOLD) scrolledUp = false
                if (upTravel < -THRESHOLD) scrolledUp = true
            }
        }
        if (tab !== Browser.current || mode == ALWAYS || down) return
        if (y <= 0) {
            // Back at the top of the page: the whole bar returns (in button mode only when you
            // scrolled there, not when a page simply opens at the top).
            if (mode == BUTTON && prev > 0) expand() else show()
            return
        }
        val dy = y - prev
        if (dy == 0) return
        // Count travel in one direction; reset when the direction flips.
        travel = if ((dy > 0) == (travel > 0)) travel + dy else dy
        if (travel > THRESHOLD) hidden = true
        if (travel < -THRESHOLD && mode == SLIDE) hidden = false
    }

    /** Automatic reasons to bring the bar back (top of page, new page, other tab): slide mode only. */
    fun show() {
        travel = 0
        upTravel = 0
        scrolledUp = true
        if (mode == SLIDE && !down) hidden = false
    }

    /** You tapped the small button (or the handle of the bar you swiped down). */
    fun expand() {
        travel = 0
        down = false
        hidden = false
    }

    /** You swiped the bar sideways: out of the way (into the button; in slide mode it stays
     *  hidden, like swiping it down, until you tap its handle). */
    fun compact() {
        if (mode == ALWAYS && !folds) return
        if (mode == SLIDE || folds) {
            putDown()
            return
        }
        travel = 0
        hidden = true
    }

    /** You swiped the bar down: hidden at the bottom edge until you tap its handle. */
    fun putDown() {
        if (mode != SLIDE && !folds) return
        travel = 0
        down = true
        hidden = true
    }

    /** Back into the button (button mode), e.g. after you searched. */
    fun collapse() {
        if (mode == BUTTON) hidden = true
    }

    fun forget(tab: Tab) {
        lastY.remove(tab.id)
    }
}
