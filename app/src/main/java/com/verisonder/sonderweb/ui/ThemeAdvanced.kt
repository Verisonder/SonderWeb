package com.verisonder.sonderweb.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AspectRatio
import androidx.compose.material.icons.outlined.ContentCut
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.FilterNone
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.toSize
import com.verisonder.sonderweb.R
import com.verisonder.sonderweb.browser.Browser
import com.verisonder.sonderweb.core.BarItem
import com.verisonder.sonderweb.core.ClockStyle
import com.verisonder.sonderweb.core.Edge
import com.verisonder.sonderweb.core.MenuItem
import com.verisonder.sonderweb.core.MenuStyle
import com.verisonder.sonderweb.core.ResultStyle
import com.verisonder.sonderweb.core.SettingsStyle
import com.verisonder.sonderweb.core.SiteLook
import com.verisonder.sonderweb.core.SitesStyle
import com.verisonder.sonderweb.core.StartBlock
import com.verisonder.sonderweb.core.StripColor
import com.verisonder.sonderweb.core.StripSpec
import com.verisonder.sonderweb.core.TabsStyle
import com.verisonder.sonderweb.core.ThemeIcons
import com.verisonder.sonderweb.core.ThemeSpec
import com.verisonder.sonderweb.core.fits
import com.verisonder.sonderweb.core.moved
import com.verisonder.sonderweb.core.split
import com.verisonder.sonderweb.core.styled
import com.verisonder.sonderweb.core.turned
import com.verisonder.sonderweb.core.withStrip
import com.verisonder.sonderweb.core.without
import com.verisonder.sonderweb.core.withoutStrip
import kotlin.math.roundToInt

/** The parts Advanced takes apart, one at a time. */
private enum class Piece(val label: String) {
    BAR("Bar"), MENU("Menu"), START("Start page"), TABS("Tabs"), SEARCH("Search page"), SETTINGS("Settings"), WIDGET("Widget")
}

/** Buttons and blocks to drag, on the browser itself. */
@Composable
internal fun ColumnScope.AdvancedEditor(ui: UiState, draft: ThemeDraft, shown: ThemeSpec, dark: Boolean, onDark: () -> Unit) {
    val p = LocalPalette.current
    val work = remember(draft) { BarWork(draft) }
    var part by remember { mutableStateOf(Piece.BAR) }
    var origin by remember { mutableStateOf(Offset.Zero) }
    val haptics = LocalHapticFeedback.current
    val t = draft.spec
    Box(Modifier.weight(1f).fillMaxWidth().onGloballyPositioned { origin = it.positionInRoot() }) {
        Column(Modifier.fillMaxSize()) {
            Box(Modifier.weight(0.46f).fillMaxWidth()) {
                CompositionLocalProvider(LocalBarSpots provides work.spots, LocalCarried provides work.item) {
                    WidePicture(ui, shown, dark, Modifier.fillMaxSize().padding(horizontal = 22.dp)) {
                        when (part) {
                            Piece.MENU -> MenuPicture(shown.shown(dark))
                            Piece.TABS -> TabsPicture(ui, shown.shown(dark))
                            Piece.SEARCH -> SearchPicture(shown, dark)
                            Piece.SETTINGS -> SettingsPicture(shown.shown(dark))
                            Piece.WIDGET -> WidgetPicture(shown.shown(dark))
                            Piece.BAR, Piece.START -> Unit
                        }
                    }
                }
                if (part == Piece.BAR) BarHandles(work) { haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove) }
                if (t.other != null) DarkButton(dark, Modifier.fillMaxSize().padding(horizontal = 22.dp), onDark)
            }
            Spacer(Modifier.height(12.dp))
            Column(Modifier.weight(0.54f).fillMaxWidth().clip(RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp)).background(p.card)) {
                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 14.dp, vertical = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Piece.entries.forEach { x ->
                        val on = x == part
                        Box(
                            Modifier.height(38.dp).clip(RoundedCornerShape(19.dp)).background(if (on) p.accent else p.field).clickable { part = x }.padding(horizontal = 16.dp),
                            contentAlignment = Alignment.Center,
                        ) { Text(x.label, color = if (on) p.onAccent else p.text, fontSize = 15.sp, fontWeight = if (on) FontWeight.Medium else FontWeight.Normal, maxLines = 1) }
                    }
                }
                androidx.compose.runtime.key(part) {
                    Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).windowInsetsPadding(WindowInsets.navigationBars).padding(bottom = 20.dp)) {
                        when (part) {
                            Piece.BAR -> BarPanel(draft, work) { haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove) }
                            Piece.MENU -> MenuPanel(draft)
                            Piece.START -> StartPanel(draft)
                            Piece.TABS -> TabsPanel(draft)
                            Piece.SEARCH -> SearchPanel(draft)
                            Piece.SETTINGS -> SettingsPanel(draft)
                            Piece.WIDGET -> WidgetPanel(draft, dark)
                        }
                    }
                }
            }
        }
        // What's being carried, under the finger, over everything.
        work.item?.let { item ->
            Box(
                Modifier
                    .offset { IntOffset((work.at.x - origin.x - 27.dp.toPx()).roundToInt(), (work.at.y - origin.y - 34.dp.toPx()).roundToInt()) }
                    .rotate(8f)
                    .shadow(12.dp, RoundedCornerShape(17.dp))
                    .size(54.dp)
                    .background(p.accent),
                contentAlignment = Alignment.Center,
            ) { Icon(panelIcon(item, t.icons), null, tint = p.onAccent, modifier = Modifier.size(24.dp)) }
        }
    }
}

/** The theme's picture as wide as there's room for: the phone in it is only as high as fits. */
@Composable
internal fun WidePicture(ui: UiState, theme: ThemeSpec, dark: Boolean, modifier: Modifier, over: @Composable BoxScope.() -> Unit = {}) {
    val p = LocalPalette.current
    BoxWithConstraints(modifier, contentAlignment = Alignment.Center) {
        val high = pictureHigh(maxWidth.value, maxHeight.value)
        val shape = RoundedCornerShape(18.dp)
        val wide = pictureWide(maxWidth.value, maxHeight.value).dp
        Box(Modifier.width(wide).clip(shape).border(1.dp, p.line, shape)) {
            ThemePicture(ui, theme, Modifier.fillMaxWidth(), dark = dark, high = high, over = over)
            // Nothing in the picture itself reacts.
            Box(Modifier.matchParentSize().clickable(interactionSource = null, indication = null) { })
        }
    }
}

/** How high the phone in a [WidePicture] is with [w] by [h] of room. */
private fun pictureHigh(w: Float, h: Float) = (PHONE_W * h / w).coerceIn(150f, PHONE_H)

/** And how wide the picture gets: higher than a phone it gets narrower instead. */
private fun pictureWide(w: Float, h: Float) = minOf(w, h * PHONE_W / pictureHigh(w, h))

/** Light or dark, in the top right corner of a [WidePicture] with the same [modifier], as far from its
 *  top as from its side. (On its own, so it can lie over what's laid over the picture.) */
@Composable
internal fun DarkButton(dark: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val p = LocalPalette.current
    BoxWithConstraints(modifier, contentAlignment = Alignment.Center) {
        val wide = pictureWide(maxWidth.value, maxHeight.value)
        Box(Modifier.size(wide.dp, (wide * pictureHigh(maxWidth.value, maxHeight.value) / PHONE_W).dp)) {
            Box(
                Modifier.align(Alignment.TopEnd).padding(8.dp).size(40.dp).shadow(4.dp, CircleShape).background(p.field).clickable(onClick = onClick),
                contentAlignment = Alignment.Center,
            ) { Icon(if (dark) Icons.Outlined.LightMode else Icons.Outlined.DarkMode, if (dark) "See it light" else "See it dark", tint = p.text, modifier = Modifier.size(20.dp)) }
        }
    }
}

// ---- Dragging ----

/** Picks up what [hit] finds under the finger: at once, or after [hold] ms where a list scrolls. */
private suspend fun <T : Any> PointerInputScope.carry(
    hold: Long,
    hit: (Offset) -> T?,
    onTap: (T) -> Unit,
    onPick: (T, Offset) -> Unit,
    onMove: (Offset) -> Unit,
    onDrop: () -> Unit,
) = awaitEachGesture {
    val down = awaitFirstDown(requireUnconsumed = false)
    val what = hit(down.position) ?: return@awaitEachGesture
    val slop = viewConfiguration.touchSlop
    var at = down.position
    // 1: let go, 2: moved, 0: held still.
    var then = 0
    val end = System.currentTimeMillis() + hold
    while (then == 0) {
        val left = end - System.currentTimeMillis()
        val event = if (hold == 0L) awaitPointerEvent() else if (left <= 0) break else withTimeoutOrNull(left) { awaitPointerEvent() } ?: break
        val c = event.changes.firstOrNull { it.id == down.id }
        if (c == null || !c.pressed) {
            then = 1
        } else {
            at = c.position
            if ((at - down.position).getDistance() > slop) then = 2
        }
    }
    if (then == 1) {
        onTap(what)
        return@awaitEachGesture
    }
    // Moved before it was picked up: that's scrolling.
    if (then == 2 && hold > 0L) return@awaitEachGesture
    onPick(what, at)
    try {
        while (true) {
            val c = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: break
            c.consume()
            if (!c.pressed) break
            onMove(c.position)
        }
    } finally {
        onDrop()
    }
}

private const val HOLD = 170L

/** What moves on the bar: which button is carried, where, and what the theme looks like with it there. */
private class BarWork(val draft: ThemeDraft) {
    val spots = BarSpots()

    /** The button under the finger. */
    var item by mutableStateOf<BarItem?>(null)
        private set
    var at by mutableStateOf(Offset.Zero)
        private set

    /** The button and the strip that were tapped last. */
    var picked by mutableStateOf<BarItem?>(null)
    var edge by mutableStateOf(draft.spec.mainStrip.edge)

    /** The handle or knob under the finger, instead of a button. */
    var held: Any? = null

    /** There's no room where the finger is. */
    var full by mutableStateOf(false)
        private set
    private var base = draft.spec

    /** The strip being worked on. */
    val strip: StripSpec get() = draft.spec.strips.firstOrNull { it.edge == edge } ?: draft.spec.mainStrip

    fun pick(what: BarItem, root: Offset) {
        base = draft.spec
        item = what
        move(root)
    }

    /** True when it went to another place. */
    fun move(root: Offset): Boolean {
        val what = item ?: return false
        at = root
        val spot = target(root, what)
        full = spot != null && !base.fits(what, spot.first)
        val next = when {
            spot == null || full -> base.without(what)
            else -> base.moved(what, spot.first, spot.second, spot.third)
        }
        if (spot != null) edge = spot.first
        if (next == draft.spec) return false
        draft.live(next)
        return true
    }

    fun drop() {
        val what = item ?: return
        item = null
        full = false
        draft.settle()
        picked = what.takeIf { w -> draft.spec.strips.any { s -> s.pieces.any { w in it } } }
    }

    /** The strip under [root], and the button there it goes before or after. */
    private fun target(root: Offset, what: BarItem): Triple<Edge, BarItem, Boolean>? {
        val s = draft.spec.strips.filter { s -> around(s)?.inflate(spots.near)?.contains(root) == true }
            .minByOrNull { s -> (around(s)!!.center - root).getDistance() } ?: return null
        val next = (s.pieces.flatten() - what).mapNotNull { i -> spots.at(s.edge, i)?.let { i to it } }
            .minByOrNull { (_, r) -> (Offset(root.x.coerceIn(r.left, r.right), root.y.coerceIn(r.top, r.bottom)) - root).getDistance() } ?: return null
        val side = s.edge == Edge.LEFT || s.edge == Edge.RIGHT
        return Triple(s.edge, next.first, if (side) root.y > next.second.center.y else root.x > next.second.center.x)
    }

    /** The place a strip takes, on the screen. */
    fun around(s: StripSpec): Rect? = s.pieces.flatten().mapNotNull { spots.at(s.edge, it) }
        .reduceOrNull { a, b -> Rect(minOf(a.left, b.left), minOf(a.top, b.top), maxOf(a.right, b.right), maxOf(a.bottom, b.bottom)) }

    fun hit(root: Offset): BarItem? = draft.spec.strips.firstNotNullOfOrNull { s ->
        s.pieces.flatten().firstOrNull { spots.at(s.edge, it)?.contains(root) == true }?.also { edge = s.edge }
    }
}

/** The bar's outline, its handle to move it and its knob for the space around it. */
@Composable
private fun BarHandles(work: BarWork, tick: () -> Unit) {
    val p = LocalPalette.current
    var origin by remember { mutableStateOf(Offset.Zero) }
    var size by remember { mutableStateOf(Size.Zero) }
    val d = LocalDensity.current
    val moved by rememberUpdatedState(tick)

    fun frame(): Rect? = work.around(work.strip)?.translate(-origin.x, -origin.y)?.inflate(with(d) { 9.dp.toPx() })
    fun grip(r: Rect): Offset = if (work.strip.edge == Edge.TOP) Offset(r.center.x, r.bottom) else Offset(r.center.x, r.top)
    fun knob(r: Rect): Offset? = Offset(r.right, r.center.y).takeIf { work.strip.floating && !work.strip.wrap && work.strip.edge != Edge.LEFT && work.strip.edge != Edge.RIGHT }

    Box(
        Modifier
            .fillMaxSize()
            .onGloballyPositioned {
                origin = it.positionInRoot()
                size = it.size.toSize()
            }
            .pointerInput(work) {
                var from: ThemeSpec = work.draft.spec
                var edge = work.edge
                var start = Offset.Zero
                carry<Any>(
                    hold = 0,
                    hit = { at ->
                        val r = frame()
                        val reach = 24.dp.toPx()
                        when {
                            r != null && (grip(r) - at).getDistance() < reach -> GRIP
                            r != null && knob(r)?.let { (it - at).getDistance() < reach } == true -> KNOB
                            else -> work.hit(at + origin)
                        }
                    },
                    onTap = { if (it is BarItem) work.picked = if (work.picked == it) null else it },
                    onPick = { what, at ->
                        from = work.draft.spec
                        edge = work.strip.edge
                        start = at
                        if (what is BarItem) work.pick(what, at + origin) else work.held = what
                        moved()
                    },
                    onMove = { at ->
                        when (work.held) {
                            GRIP -> {
                                val to = when {
                                    at.x < size.width * 0.17f -> Edge.LEFT
                                    at.x > size.width * 0.83f -> Edge.RIGHT
                                    at.y < size.height / 2 -> Edge.TOP
                                    else -> Edge.BOTTOM
                                }
                                val next = from.turned(edge, to)
                                if (next != work.draft.spec) {
                                    work.draft.live(next)
                                    work.edge = if (next == from) edge else to
                                    moved()
                                }
                            }
                            KNOB -> {
                                val margin = from.strips.firstOrNull { it.edge == edge }?.margin ?: 0
                                val m = (margin - ((at.x - start.x) / density)).roundToInt().coerceIn(0, 32)
                                work.draft.live(from.copy(strips = from.strips.map { if (it.edge == edge) it.copy(margin = m) else it }))
                            }
                            else -> if (work.move(at + origin)) moved()
                        }
                    },
                    onDrop = {
                        if (work.held == null) {
                            work.drop()
                        } else {
                            work.held = null
                            work.draft.settle()
                        }
                    },
                )
            }
            .drawBehind {
                work.spots.changes
                val r = frame() ?: return@drawBehind
                drawRoundRect(p.accent, r.topLeft, r.size, CornerRadius(14.dp.toPx()), style = Stroke(1.6.dp.toPx()))
                work.picked?.let { i ->
                    work.spots.at(work.strip.edge, i)?.takeIf { work.strip.pieces.any { i in it } }?.translate(-origin.x, -origin.y)?.let {
                        drawRoundRect(p.accent.copy(alpha = 0.3f), it.topLeft, it.size, CornerRadius(10.dp.toPx()))
                    }
                }
                val g = grip(r)
                val w = Size(36.dp.toPx(), 18.dp.toPx())
                drawRoundRect(p.accent, Offset(g.x - w.width / 2, g.y - w.height / 2), w, CornerRadius(9.dp.toPx()))
                for (x in -1..1) for (y in 0..1) drawCircle(p.onAccent, 1.4.dp.toPx(), Offset(g.x + x * 5.dp.toPx(), g.y - 2.5.dp.toPx() + y * 5.dp.toPx()))
                knob(r)?.let {
                    drawCircle(Color.White, 8.dp.toPx(), it)
                    drawCircle(p.accent, 5.5.dp.toPx(), it)
                }
            },
    )
}

private const val GRIP = "grip"
private const val KNOB = "knob"

/** A dashed place where what's carried would land. */
internal fun Modifier.slot(color: Color): Modifier = drawBehind {
    drawRoundRect(
        color,
        topLeft = Offset(3.dp.toPx(), 3.dp.toPx()),
        size = Size(size.width - 6.dp.toPx(), size.height - 6.dp.toPx()),
        cornerRadius = CornerRadius(10.dp.toPx()),
        style = Stroke(1.6.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(5.dp.toPx(), 4.dp.toPx()))),
    )
}

@Composable
private fun panelIcon(item: BarItem, set: ThemeIcons): Painter = when {
    item != BarItem.TABS -> stripIcon(item, set, stop = false)
    set == ThemeIcons.LINE -> painterResource(R.drawable.ti_line_tabs)
    set == ThemeIcons.BOLD -> painterResource(R.drawable.ti_bold_tabs)
    set == ThemeIcons.PIXEL -> painterResource(R.drawable.ti_pixel_tabs)
    else -> rememberVectorPainter(Icons.Outlined.FilterNone)
}

// ---- The bar ----

private enum class Tool { SIZE, LOOK }

@Composable
private fun BarPanel(draft: ThemeDraft, work: BarWork, tick: () -> Unit) {
    val p = LocalPalette.current
    val t = draft.spec
    val s = work.strip
    var tool by remember { mutableStateOf<Tool?>(null) }
    var origin by remember { mutableStateOf(Offset.Zero) }
    val places = remember { HashMap<BarItem, Rect>() }
    val moved by rememberUpdatedState(tick)
    Text(
        if (work.full) "No room left there" else "Drag a button into the bar, or out of it",
        color = if (work.full) p.text else p.mute, fontSize = 14.sp, modifier = Modifier.padding(start = 20.dp, bottom = 8.dp),
    )
    Column(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp)
            .onGloballyPositioned { origin = it.positionInRoot() }
            .pointerInput(work) {
                carry(
                    hold = HOLD,
                    hit = { at -> places.entries.firstOrNull { it.value.contains(at + origin) }?.key },
                    onTap = { item ->
                        // Without dragging: to the end of the bar, or out of it.
                        val now = work.draft.spec
                        val strip = work.strip
                        when {
                            strip.pieces.any { item in it } -> work.draft.set(now.without(item))
                            !now.fits(item, strip.edge) -> Browser.host?.toast("No room left in this bar")
                            else -> work.draft.set(now.moved(item, strip.edge, strip.pieces.last().last(), after = strip.pieces.last().last() != BarItem.MENU))
                        }
                        work.picked = null
                    },
                    onPick = { item, at ->
                        work.pick(item, at + origin)
                        moved()
                    },
                    onMove = { at -> if (work.move(at + origin)) moved() },
                    onDrop = { work.drop() },
                )
            },
    ) {
        BarItem.entries.filter { it != BarItem.ADDRESS }.chunked(4).forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { item ->
                    val used = t.strips.any { x -> x.pieces.any { item in it } }
                    Column(
                        Modifier.weight(1f).padding(vertical = 4.dp).onGloballyPositioned { places[item] = Rect(it.positionInRoot(), it.size.toSize()) },
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Box(Modifier.fillMaxWidth().height(46.dp).clip(RoundedCornerShape(15.dp)).background(p.field), contentAlignment = Alignment.Center) {
                            Icon(panelIcon(item, t.icons), null, tint = p.text, modifier = Modifier.size(22.dp).alpha(if (used) 0.35f else 1f))
                        }
                        Text(barName(item), color = if (used) p.faint else p.mute, fontSize = 12.sp, maxLines = 1, modifier = Modifier.padding(top = 4.dp))
                    }
                }
                repeat(4 - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
    Row(Modifier.fillMaxWidth().padding(start = 14.dp, end = 14.dp, top = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        ToolButton(Icons.Outlined.ContentCut, "Split", false) {
            val item = work.picked
            val next = if (item == null) t else t.split(s.edge, item)
            if (item == null) Browser.host?.toast("Tap a button in the bar first: it's split there")
            else if (next == t) Browser.host?.toast("It can't be split there")
            draft.set(next)
        }
        ToolButton(Icons.Outlined.AspectRatio, "Size", tool == Tool.SIZE) { tool = if (tool == Tool.SIZE) null else Tool.SIZE }
        ToolButton(Icons.Outlined.Palette, "Look", tool == Tool.LOOK) { tool = if (tool == Tool.LOOK) null else Tool.LOOK }
    }
    fun change(live: Boolean, f: (StripSpec) -> StripSpec) {
        val now = draft.spec
        val next = now.copy(strips = now.strips.map { if (it.edge == s.edge) f(it) else it })
        if (live) draft.live(next) else draft.set(next)
    }
    AnimatedVisibility(tool == Tool.SIZE) {
        Column {
            Label(if (s.edge == Edge.LEFT || s.edge == Edge.RIGHT) "Width" else "Height")
            Amount(s.height, 44..88, onLive = { v -> change(true) { it.copy(height = v) } }) { draft.settle() }
            Label("Roundness")
            Amount(s.corner, 0..44, onLive = { v -> change(true) { it.copy(corner = v) } }) { draft.settle() }
            if (s.floating) {
                Label("Space around it")
                Amount(s.margin, 0..32, onLive = { v -> change(true) { it.copy(margin = v) } }) { draft.settle() }
            }
        }
    }
    AnimatedVisibility(tool == Tool.LOOK) {
        Column {
            Label("Colour")
            Picks(listOf("Bar" to StripColor.BAR, "Page" to StripColor.BG, "Cards" to StripColor.CARD, "Text" to StripColor.INK), s.color) { v -> change(false) { it.copy(color = v) } }
            Spacer(Modifier.height(14.dp))
            Group {
                Toggle("Floating", null, s.floating) { v -> change(false) { it.copy(floating = v) } }
                Toggle("Names under the buttons", null, s.labels) { v -> change(false) { it.copy(labels = v, height = if (v) maxOf(it.height, 76) else minOf(it.height, 62)) } }
                Toggle("Slides away while you scroll", null, s.hideOnScroll) { v -> change(false) { it.copy(hideOnScroll = v) } }
            }
        }
    }
    val free = Edge.entries.filter { e -> t.strips.none { it.edge == e } }
    if (free.isNotEmpty() && t.strips.size < 3) {
        Label("Add another bar")
        Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            free.forEach { e ->
                Choice(e.name.lowercase().replaceFirstChar { it.uppercase() }) {
                    val next = t.withStrip(e)
                    if (next == t) Browser.host?.toast("Every button is on a bar already") else work.edge = e
                    draft.set(next)
                }
            }
        }
    }
    if (s != t.mainStrip) {
        Spacer(Modifier.height(12.dp))
        Row(Modifier.padding(horizontal = 14.dp)) {
            Choice("Remove this bar") {
                draft.set(t.withoutStrip(s.edge))
                work.edge = draft.spec.mainStrip.edge
                work.picked = null
            }
        }
    }
}

@Composable
private fun RowScope.ToolButton(icon: ImageVector, label: String, on: Boolean, onClick: () -> Unit) {
    val p = LocalPalette.current
    Row(
        Modifier.weight(1f).height(46.dp).clip(RoundedCornerShape(15.dp)).background(if (on) p.accent else p.field).clickable(onClick = onClick),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val ink = if (on) p.onAccent else p.text
        Icon(icon, null, tint = ink, modifier = Modifier.size(19.dp))
        Spacer(Modifier.width(8.dp))
        Text(label, color = ink, fontSize = 15.sp, maxLines = 1)
    }
}

@Composable
private fun RowScope.Choice(label: String, onClick: () -> Unit) {
    val p = LocalPalette.current
    Box(
        Modifier.weight(1f).height(44.dp).clip(RoundedCornerShape(14.dp)).background(p.field).clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { Text(label, color = p.text, fontSize = 15.sp, maxLines = 1) }
}

// ---- Boards: things to drag between groups ----

private class Zone<T>(val name: String, val items: List<T>)

/**
 * Groups of things to drag around, within a group or into another. A tap moves one to the last group
 * (left out), or from there to the first. [onChange] gets every group's things.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun <T : Any> Board(zones: List<Zone<T>>, name: (T) -> String, icon: (@Composable (T) -> Painter)?, onChange: (List<List<T>>) -> Unit, onDone: () -> Unit) {
    val p = LocalPalette.current
    val haptics = LocalHapticFeedback.current
    var origin by remember { mutableStateOf(Offset.Zero) }
    val chips = remember { HashMap<T, Rect>() }
    val boxes = remember { HashMap<Int, Rect>() }
    var carried by remember { mutableStateOf<T?>(null) }
    var at by remember { mutableStateOf(Offset.Zero) }
    val now by rememberUpdatedState(zones)
    val change by rememberUpdatedState(onChange)
    val done by rememberUpdatedState(onDone)
    Box(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp)
            .onGloballyPositioned { origin = it.positionInRoot() }
            .pointerInput(Unit) {
                fun move(root: Offset) {
                    val what = carried ?: return
                    at = root
                    val z = boxes.entries.filter { it.key < now.size }.minByOrNull { (_, r) -> (root.y.coerceIn(r.top, r.bottom) - root.y).let { it * it } }?.key ?: return
                    val rest = now.map { it.items - what }
                    val near = rest[z].mapNotNull { i -> chips[i]?.let { i to it } }
                        .minByOrNull { (_, r) -> (Offset(root.x.coerceIn(r.left, r.right), root.y.coerceIn(r.top, r.bottom)) - root).getDistance() }
                    val index = if (near == null) 0 else rest[z].indexOf(near.first) + if (root.x > near.second.center.x) 1 else 0
                    val next = rest.mapIndexed { i, l -> if (i == z) l.toMutableList().apply { add(index, what) } else l }
                    if (next != now.map { it.items }) {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        change(next)
                    }
                }
                carry(
                    hold = HOLD,
                    hit = { pos -> now.flatMap { it.items }.firstOrNull { chips[it]?.contains(pos + origin) == true } },
                    onTap = { what ->
                        val rest = now.map { it.items - what }
                        val to = if (what in now.last().items) 0 else now.lastIndex
                        change(rest.mapIndexed { i, l -> if (i == to) l + what else l })
                        done()
                    },
                    onPick = { what, pos ->
                        carried = what
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        move(pos + origin)
                    },
                    onMove = { pos -> move(pos + origin) },
                    onDrop = {
                        carried = null
                        done()
                    },
                )
            },
    ) {
        Column {
            zones.forEachIndexed { z, zone ->
                Text(zone.name, color = p.mute, fontSize = 14.sp, modifier = Modifier.padding(start = 6.dp, top = 14.dp, bottom = 8.dp))
                FlowRow(
                    Modifier
                        .fillMaxWidth()
                        .onGloballyPositioned { boxes[z] = Rect(it.positionInRoot(), it.size.toSize()) }
                        .clip(RoundedCornerShape(16.dp))
                        .background(p.bg)
                        .heightIn(min = 56.dp)
                        .padding(7.dp),
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                    verticalArrangement = Arrangement.spacedBy(7.dp),
                ) {
                    zone.items.forEach { i ->
                        androidx.compose.runtime.key(i) {
                            Chip(name(i), icon?.invoke(i), Modifier.onGloballyPositioned { chips[i] = Rect(it.positionInRoot(), it.size.toSize()) }, slot = carried == i)
                        }
                    }
                }
            }
        }
        carried?.let { i ->
            Box(Modifier.offset { IntOffset((at.x - origin.x - 40.dp.toPx()).roundToInt(), (at.y - origin.y - 44.dp.toPx()).roundToInt()) }.rotate(4f)) {
                Chip(name(i), icon?.invoke(i), Modifier.shadow(10.dp, RoundedCornerShape(13.dp)), slot = false, lit = true)
            }
        }
    }
}

@Composable
private fun Chip(label: String, icon: Painter?, modifier: Modifier, slot: Boolean, lit: Boolean = false) {
    val p = LocalPalette.current
    val ink = if (lit) p.onAccent else p.text
    Row(
        modifier
            .height(42.dp)
            .then(if (slot) Modifier.slot(p.mute) else Modifier.clip(RoundedCornerShape(13.dp)).background(if (lit) p.accent else p.field))
            .padding(horizontal = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // (The empty slot is as wide as what goes there.)
        val see = Modifier.alpha(if (slot) 0f else 1f)
        if (icon != null) {
            Icon(icon, null, tint = ink, modifier = see.size(19.dp))
            Spacer(Modifier.width(8.dp))
        }
        Text(label, color = ink, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = see)
    }
}

// ---- The other parts ----

@Composable
private fun MenuPanel(draft: ThemeDraft) {
    val t = draft.spec
    val m = t.menu
    Label("Style")
    Picks(listOf("Card" to MenuStyle.CARD, "Sheet" to MenuStyle.SHEET, "Full screen" to MenuStyle.FULL, "Bubbles" to MenuStyle.BUBBLES), m.style) { draft.set(t.copy(menu = m.styled(it))) }
    val out = MenuItem.entries - m.tiles.toSet() - m.rows.toSet()
    Board(
        listOf(Zone("Buttons", m.tiles), Zone("List", m.rows), Zone("Behind More", out)),
        name = { sampleOption(it).label },
        icon = { menuIcon(sampleOption(it), t.icons) },
        onChange = { (tiles, rows, _) ->
            // Settings can't be hidden away.
            if (MenuItem.SETTINGS in tiles || MenuItem.SETTINGS in rows) draft.live(draft.spec.copy(menu = draft.spec.menu.copy(tiles = tiles, rows = rows)))
        },
        onDone = { draft.settle() },
    )
    if (m.tiles.isNotEmpty()) {
        Label("Buttons to a row")
        Amount(m.columns, 2..6, onLive = { draft.live(draft.spec.copy(menu = draft.spec.menu.copy(columns = it))) }) { draft.settle() }
        Group { Toggle("Names under the buttons", null, m.tileLabels) { draft.set(t.copy(menu = m.copy(tileLabels = it))) } }
    }
}

@Composable
private fun StartPanel(draft: ThemeDraft) {
    val t = draft.spec
    val s = t.start
    Board(
        listOf(Zone("On the page, top to bottom", s.blocks), Zone("Left out", StartBlock.entries - s.blocks.toSet())),
        name = {
            when (it) {
                StartBlock.CLOCK -> "Clock"
                StartBlock.DATE -> "Date"
                StartBlock.SITES -> "Your sites"
                StartBlock.SEARCH -> "Search"
                StartBlock.RECENT -> "Last page"
            }
        },
        icon = null,
        onChange = { (on, _) -> draft.live(draft.spec.copy(start = draft.spec.start.copy(blocks = on))) },
        onDone = { draft.settle() },
    )
    Label("Clock")
    Picks(listOf("One line" to ClockStyle.LINE, "Stacked" to ClockStyle.STACKED, "Window" to ClockStyle.WINDOW, "Wide" to ClockStyle.WIDE), s.clock) { draft.set(t.copy(start = s.copy(clock = it))) }
    Label("Your sites")
    Picks(listOf("Icons" to SitesStyle.TILES, "Big words" to SitesStyle.WORDS), s.sites) { draft.set(t.copy(start = s.copy(sites = it))) }
    if (s.sites == SitesStyle.TILES) {
        Label("Their icons")
        IconPicks(draft)
    }
    Spacer(Modifier.height(14.dp))
    Group { Toggle("Your sites at the bottom", null, s.sitesLow) { draft.set(t.copy(start = s.copy(sitesLow = it))) } }
}

@Composable
internal fun IconPicks(draft: ThemeDraft) {
    val t = draft.spec
    Picks(listOf("Their own" to SiteLook.OWN, "One colour" to SiteLook.MONO, "Accent" to SiteLook.TINTED, "Pixels" to SiteLook.PIXEL), t.start.icons) { draft.set(t.copy(start = t.start.copy(icons = it))) }
}

@Composable
private fun TabsPanel(draft: ThemeDraft) {
    val t = draft.spec
    val s = t.tabs
    Label("Style")
    Picks(listOf("Grid" to TabsStyle.GRID, "List" to TabsStyle.LIST, "Stack" to TabsStyle.STACK), s.style) { draft.set(t.copy(tabs = s.copy(style = it))) }
    if (s.style == TabsStyle.GRID) {
        Label("Beside each other")
        Picks(listOf("One" to 1, "Two" to 2, "Three" to 3), s.columns) { draft.set(t.copy(tabs = s.copy(columns = it))) }
    }
    Board(
        listOf(Zone("Buttons under your tabs", s.buttons.filter { it in TabButtons }), Zone("Left out", TabButtons.toList() - s.buttons.toSet())),
        name = { barName(it) },
        icon = { panelIcon(it, t.icons) },
        onChange = { (on, _) -> if (on.size <= 6) draft.live(draft.spec.copy(tabs = draft.spec.tabs.copy(buttons = on))) },
        onDone = { draft.settle() },
    )
    Spacer(Modifier.height(14.dp))
    Group { Toggle("Start at the bottom", "A few tabs sit near your thumb", s.fromBottom) { draft.set(t.copy(tabs = s.copy(fromBottom = it))) } }
}

@Composable
private fun SearchPanel(draft: ThemeDraft) {
    val t = draft.spec
    val s = t.search
    Label("Results")
    Picks(listOf("Filled boxes" to ResultStyle.CARDS, "Outlines" to ResultStyle.OUTLINES, "Only lines" to ResultStyle.LINES), s.results) { draft.set(t.copy(search = s.copy(results = it))) }
    Spacer(Modifier.height(14.dp))
    Group { Toggle("Names in the accent colour", null, s.accentTitles) { draft.set(t.copy(search = s.copy(accentTitles = it))) } }
    if (!Browser.prefs.cleanDdg) Note("Turn on \u201CClean DuckDuckGo look\u201D in Settings \u203A Search engine to see this.")
}

@Composable
private fun SettingsPanel(draft: ThemeDraft) {
    val t = draft.spec
    val s = t.settings
    Label("Style")
    Picks(listOf("List" to SettingsStyle.LIST, "Tiles" to SettingsStyle.TILES, "Big words" to SettingsStyle.WORDS), s.style) { draft.set(t.copy(settings = s.copy(style = it))) }
    if (s.style == SettingsStyle.TILES) {
        Label("Tiles to a row")
        Picks(listOf("Two" to 2, "Three" to 3, "Four" to 4), s.columns) { draft.set(t.copy(settings = s.copy(columns = it))) }
    }
    Spacer(Modifier.height(14.dp))
    Group { Toggle("Back and search at the bottom", null, s.low) { draft.set(t.copy(settings = s.copy(low = it))) } }
}

@Composable
private fun WidgetPanel(draft: ThemeDraft, dark: Boolean) {
    val t = draft.spec
    val c = t.shown(dark).colors
    fun paint(to: Int): ThemeSpec {
        val now = draft.spec
        val s = now.shown(dark)
        return s.copy(colors = s.colors.copy(widget = to)).shown(now.colors.dark)
    }
    Label("Colour of the search widget")
    Picks(listOf("Like the bar" to false, "Its own" to true), c.widget != 0) { own -> draft.set(paint(if (own) c.bar else 0)) }
    AnimatedVisibility(c.widget != 0) {
        ColorSliders(key = listOf(dark, draft.jumps), color = if (c.widget != 0) c.widget else c.bar, onLive = { draft.live(paint(it)) }, onDone = { draft.settle() })
    }
}
