package com.verisonder.sonderweb.ui

import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Collections
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.toSize
import com.verisonder.sonderweb.R
import com.verisonder.sonderweb.browser.Bar
import com.verisonder.sonderweb.browser.Browser
import com.verisonder.sonderweb.browser.Delegates
import com.verisonder.sonderweb.browser.Tab
import com.verisonder.sonderweb.browser.Translate
import com.verisonder.sonderweb.core.BarItem
import com.verisonder.sonderweb.core.Edge
import com.verisonder.sonderweb.core.Fill
import com.verisonder.sonderweb.core.Shade
import com.verisonder.sonderweb.core.StripColor
import com.verisonder.sonderweb.core.StripSpec
import com.verisonder.sonderweb.core.SurfaceSpec
import com.verisonder.sonderweb.core.ThemeFont
import com.verisonder.sonderweb.core.ThemeIcons
import com.verisonder.sonderweb.core.ThemeSpec
import com.verisonder.sonderweb.core.UrlText
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

/** The colours around the strips, for what opens from them. */
internal val LocalWhole = androidx.compose.runtime.staticCompositionLocalOf<Palette?> { null }

/** Where each button is on the screen, for Make your own: they're dragged on the bar itself. */
internal class BarSpots {
    private val places = HashMap<Pair<Edge, BarItem>, androidx.compose.ui.geometry.Rect>()

    /** Counts changes, so what's drawn around the buttons follows. */
    var changes by mutableIntStateOf(0)
        private set

    /** How near counts as on the bar, in px. */
    var near = 0f

    fun at(edge: Edge, item: BarItem) = places[edge to item]

    fun put(edge: Edge, item: BarItem, place: androidx.compose.ui.geometry.Rect) {
        if (places.put(edge to item, place) != place) changes++
    }
}

internal val LocalBarSpots = androidx.compose.runtime.staticCompositionLocalOf<BarSpots?> { null }

/** The button being dragged: its place on the bar shows as an empty slot. */
internal val LocalCarried = androidx.compose.runtime.compositionLocalOf<BarItem?> { null }

@Composable
private fun Modifier.spot(edge: Edge, item: BarItem): Modifier {
    val spots = LocalBarSpots.current ?: return this
    spots.near = with(LocalDensity.current) { 60.dp.toPx() }
    return onGloballyPositioned { spots.put(edge, item, androidx.compose.ui.geometry.Rect(it.positionInRoot(), it.size.toSize())) }
}

/** Room under a hard shadow, and how far it falls. */
internal val HardDrop = 4.dp

/** Where a strip sits. A pill only as wide as its address goes to the side the dock is on. */
fun ThemeSpec.stripSpot(s: StripSpec): Alignment {
    val top = s.edge == Edge.TOP
    val pill = s.wrap && s.floating
    return when {
        pill && strips.any { it.edge == Edge.RIGHT } -> if (top) Alignment.TopEnd else Alignment.BottomEnd
        pill && strips.any { it.edge == Edge.LEFT } -> if (top) Alignment.TopStart else Alignment.BottomStart
        else -> if (top) Alignment.TopCenter else Alignment.BottomCenter
    }
}

/** The palette on a strip: [StripColor.INK] turns text and background round. */
internal fun Palette.on(c: StripColor): Palette = when (c) {
    StripColor.INK -> copy(bar = text, field = text, text = bg, mute = bg, faint = bg)
    StripColor.BAR -> this
    StripColor.BG -> copy(bar = bg)
    StripColor.CARD -> copy(bar = card)
}

/** A theme's surface: its shadow, colour and border, clipped to [corner]. */
internal fun Modifier.surface(s: SurfaceSpec, corner: Dp, color: Color, line: Color): Modifier {
    val shape = RoundedCornerShape(corner)
    val glass = s.fill == Fill.GLASS
    return this
        .then(
            when {
                // A soft shadow would show through see-through surfaces.
                s.shade == Shade.SOFT && !glass -> Modifier.shadow(12.dp, shape)
                s.shade == Shade.HARD -> Modifier.drawBehind {
                    val d = HardDrop.toPx()
                    // (Its size has to be said: left out, it stops at the surface's own edge.)
                    drawRoundRect(line, topLeft = Offset(d, d), size = size, cornerRadius = CornerRadius(corner.toPx()))
                }
                else -> Modifier
            },
        )
        .clip(shape)
        .background(if (glass) color.copy(alpha = 0.78f) else color)
        .then(if (s.border > 0) Modifier.border(s.border.dp, line, shape) else Modifier)
}

/** Every strip of [look] but the one with the address (that one is the bar itself). [away]: 0 all
 *  there … 1 slid off. [fold]: 1 folded into the corner (see [ThemeSpec.folds]). [onOther]: the height of the strip along the opposite edge. */
@Composable
fun BoxScope.ThemeStrips(
    ui: UiState,
    tab: Tab?,
    look: ThemeSpec,
    bottomPx: Int,
    away: () -> Float,
    fold: () -> Float = { 0f },
    onOther: (Int) -> Unit,
) {
    val main = look.mainStrip
    look.strips.forEach { s ->
        when {
            s === main -> Unit
            s.edge == Edge.TOP || s.edge == Edge.BOTTOM -> Box(
                Modifier
                    .align(look.stripSpot(s))
                    .onSizeChanged { onOther(it.height) }
                    .graphicsLayer { translationY = (if (s.edge == Edge.TOP) -1f else 1f) * maxOf(away(), fold()).coerceIn(0f, 1f) * size.height },
            ) { ThemeStrip(ui, tab, look, s) }
            else -> Dock(ui, tab, look, s, bottomPx, away, fold)
        }
    }
}

/** A dock on a side of the screen, near the bottom where the thumb is. */
@Composable
private fun BoxScope.Dock(ui: UiState, tab: Tab?, look: ThemeSpec, s: StripSpec, bottomPx: Int, away: () -> Float, fold: () -> Float) {
    val left = s.edge == Edge.LEFT
    // On its side the phone can be lower than the dock is tall: only then it scrolls, as scrolling
    // would take the swipe that folds it.
    val tall = s.pieces.sumOf { it.size * 56 + 22 } + 150 > LocalConfiguration.current.screenHeightDp
    val pull = remember { Animatable(Offset.Zero, Offset.VectorConverter) }
    val scope = rememberCoroutineScope()
    val haptics = LocalHapticFeedback.current
    val p = LocalPalette.current.on(s.color)
    val margin = if (s.floating) s.margin.dp else 0.dp
    val bottom = with(LocalDensity.current) { bottomPx.toDp() }
    CompositionLocalProvider(LocalWhole provides LocalPalette.current, LocalPalette provides p) {
        Column(
            Modifier
                .align(if (left) Alignment.BottomStart else Alignment.BottomEnd)
                .graphicsLayer {
                    translationX = pull.value.x + if (s.hideOnScroll) (if (left) -1f else 1f) * away() * size.width else 0f
                    translationY = pull.value.y
                    if (look.folds) foldInto(fold(), left, wide = false)
                }
                .windowInsetsPadding(WindowInsets.displayCutout)
                .padding(start = if (left) margin else 0.dp, end = if (left) 0.dp else margin, top = 24.dp, bottom = bottom + 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            s.pieces.forEach { piece ->
                val place = remember(left) { DockPlace(left) }
                Column(
                    Modifier
                        .width(s.height.dp)
                        .onGloballyPositioned {
                            place.at = it.positionInWindow()
                            place.size = it.size
                        }
                        .surface(look.surface, s.corner.dp, p.bar, p.line)
                        .then(
                            // Swipe it down, or off its side: it folds into the corner.
                            if (!look.folds || tall) {
                                Modifier
                            } else {
                                Modifier.pointerInput(left) {
                                    val enough = 40.dp.toPx()
                                    detectDragGestures(
                                        onDragEnd = {
                                            if (pull.value.y > enough || (if (left) -pull.value.x else pull.value.x) > enough) {
                                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                Bar.putDown()
                                            }
                                            scope.launch { pull.animateTo(Offset.Zero, spring(dampingRatio = 0.8f, stiffness = 420f)) }
                                        },
                                        onDragCancel = { scope.launch { pull.animateTo(Offset.Zero) } },
                                    ) { change, by ->
                                        change.consume()
                                        // It follows down and outwards, and hardly gives the other way.
                                        val to = pull.value + by * 0.8f
                                        val give = 6.dp.toPx()
                                        val x = if (left) to.x.coerceAtMost(give) else to.x.coerceAtLeast(-give)
                                        scope.launch { pull.snapTo(Offset(x, to.y.coerceAtLeast(-give))) }
                                    }
                                }
                            },
                        )
                        .then(if (tall) Modifier.verticalScroll(rememberScrollState()) else Modifier)
                        .padding(vertical = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    CompositionLocalProvider(LocalDock provides place) {
                        piece.forEach { StripButton(it, ui, tab, look, s, Modifier.size((s.height - 10).coerceIn(44, 52).dp)) }
                    }
                }
            }
        }
    }
}

/** Draws a strip [f] of the way folded into its corner: [wide] ones shorten sideways, a dock downwards. */
internal fun GraphicsLayerScope.foldInto(f: Float, left: Boolean, wide: Boolean) {
    val m = f.coerceIn(0f, 1f)
    if (m == 0f) return
    transformOrigin = TransformOrigin(if (left) 0f else 1f, 1f)
    // Faded shape by shape, so the shadow isn't cut off on the way.
    compositingStrategy = CompositingStrategy.ModulateAlpha
    scaleX = if (wide) 1f - 0.75f * m else 1f - 0.1f * m
    scaleY = if (wide) 1f - 0.1f * m else 1f - 0.8f * m
    if (!wide) translationY += 40.dp.toPx() * m
    alpha = (1f - m * 1.4f).coerceIn(0f, 1f)
}

/** What the dock and the address fold into: a round button in the corner they met in. Tap it and
 *  they're back. Drag it anywhere: let go and it glides to the nearest corner, and stays there. */
@Composable
fun BoxScope.FoldedButton(look: ThemeSpec, tab: Tab?, fold: () -> Float, onOpen: () -> Unit) {
    // Clear of the camera hole and the gesture bar.
    var area by remember { mutableStateOf(IntSize.Zero) }
    Box(
        Modifier
            .matchParentSize()
            .windowInsetsPadding(WindowInsets.displayCutout)
            .navigationBarsPadding()
            .onSizeChanged { area = it },
    ) { if (area.width > 0) FoldedCircle(look, tab, area, fold, onOpen) }
}

@Composable
private fun BoxScope.FoldedCircle(look: ThemeSpec, tab: Tab?, area: IntSize, fold: () -> Float, onOpen: () -> Unit) {
    val s = look.mainStrip
    val p = LocalPalette.current.on(s.color)
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val size = with(density) { s.height.dp.toPx() }
    val sideGap = with(density) { s.margin.dp.toPx() }
    val edgeGap = with(density) { minOf(s.margin, 12).dp.toPx() }
    // Corners: 0 top left, 1 top right, 2 bottom left, 3 bottom right.
    fun nearest(x: Float, y: Float) = (if (y + size / 2 > area.height / 2f) 2 else 0) + (if (x + size / 2 > area.width / 2f) 1 else 0)
    fun base(c: Int) = Offset(
        if (c % 2 == 1) area.width - sideGap - size else sideGap,
        if (c >= 2) area.height - edgeGap - size else edgeGap,
    )
    val direction = LocalLayoutDirection.current
    var at by remember {
        mutableIntStateOf(
            Browser.prefs.foldCorner.takeIf { it in 0..3 } ?: look.stripSpot(s)
                .align(IntSize(size.toInt(), size.toInt()), area, direction)
                .let { nearest(it.x.toFloat(), it.y.toFloat()) },
        )
    }
    val drag = remember { Animatable(Offset.Zero, Offset.VectorConverter) }
    var held by remember { mutableStateOf(false) }
    val lift by animateFloatAsState(if (held) 1.1f else 1f, spring(dampingRatio = 0.6f, stiffness = 600f), label = "lift")
    val glide = spring<Offset>(dampingRatio = 0.72f, stiffness = 420f)
    Box(
        Modifier
            .align(AbsoluteAlignment.TopLeft)
            .absoluteOffset {
                val to = base(at) + drag.value
                IntOffset(to.x.roundToInt(), to.y.roundToInt())
            }
            .graphicsLayer {
                val m = fold().coerceAtLeast(0f)
                compositingStrategy = CompositingStrategy.ModulateAlpha
                scaleX = (0.4f + 0.6f * m) * lift
                scaleY = (0.4f + 0.6f * m) * lift
                alpha = (m * 1.6f - 0.4f).coerceIn(0f, 1f)
            }
            .size(s.height.dp)
            .surface(look.surface, (s.height / 2).dp, p.bar, p.line)
            .pointerInput(area, size, sideGap, edgeGap) {
                detectDragGestures(
                    onDragStart = {
                        held = true
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    },
                    onDragEnd = {
                        held = false
                        val pos = base(at) + drag.value
                        val next = nearest(pos.x, pos.y)
                        scope.launch {
                            // From where your finger left it, into the corner.
                            drag.snapTo(pos - base(next))
                            if (next != at) {
                                at = next
                                Browser.prefs.foldCorner = next
                            }
                            drag.animateTo(Offset.Zero, glide)
                        }
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    },
                    onDragCancel = {
                        held = false
                        scope.launch { drag.animateTo(Offset.Zero, glide) }
                    },
                ) { change, by ->
                    change.consume()
                    scope.launch { drag.snapTo(drag.value + by) }
                }
            }
            .clickable {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onOpen()
            },
        contentAlignment = Alignment.Center,
    ) {
        MarkLines(28, p.text)
        if (tab != null && tab.loading && !tab.isBlank) {
            CircularProgressIndicator(
                progress = { tab.progress / 100f },
                modifier = Modifier.size(s.height.dp),
                color = LocalPalette.current.accent,
                strokeWidth = 2.dp,
                trackColor = Color.Transparent,
            )
        }
    }
}

/** A strip along the top or the bottom. */
@Composable
fun ThemeStrip(ui: UiState, tab: Tab?, look: ThemeSpec, s: StripSpec) {
    val top = s.edge == Edge.TOP
    val p = LocalPalette.current.on(s.color)
    val insets = if (top) {
        Modifier.windowInsetsPadding(WindowInsets.displayCutout.only(WindowInsetsSides.Top))
    } else {
        Modifier.navigationBarsPadding()
    }
    val main = s === look.mainStrip
    val pill = s.wrap && s.floating
    val finding = main && ui.finding && tab != null
    CompositionLocalProvider(LocalWhole provides LocalPalette.current, LocalPalette provides p) {
        // Find in page slides in over the strip's usual buttons, and back out.
        AnimatedContent(
            targetState = finding,
            transitionSpec = {
                (fadeIn(tween(200, delayMillis = 40)) + slideInVertically(spring(dampingRatio = 0.85f, stiffness = 500f)) { it / 3 })
                    .togetherWith(fadeOut(tween(110)))
                    .using(SizeTransform(clip = false))
            },
            label = "themeFind",
        ) { find ->
            val pieces = if (find) listOf(listOf(BarItem.ADDRESS)) else s.pieces
            if (s.floating) {
                Row(
                    (if (pill && !find) Modifier else Modifier.fillMaxWidth())
                        .then(insets)
                        .padding(horizontal = s.margin.dp, vertical = minOf(s.margin, 12).dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val wide = pieces.any { BarItem.ADDRESS in it }
                    pieces.forEach { piece ->
                        val grows = if (wide) BarItem.ADDRESS in piece else !s.wrap
                        // A button on its own is as wide as it's high.
                        val alone = wide && piece.size == 1 && !grows
                        Box(
                            (if (grows && (find || !pill)) Modifier.weight(1f) else if (alone) Modifier.width(s.height.dp) else Modifier)
                                .height(s.height.dp)
                                .surface(look.surface, s.corner.dp, p.bar, p.line),
                        ) {
                            Row(
                                (if (alone || (grows && (find || !pill))) Modifier.fillMaxWidth() else Modifier)
                                    .height(s.height.dp)
                                    .padding(horizontal = if (alone) 0.dp else 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                if (find && tab != null) FindBar(ui, tab) else Items(piece, ui, tab, look, s, pill, even = alone || (grows && !wide))
                            }
                            if (main && BarItem.ADDRESS in piece) LoadRing(ui, tab, s.corner.dp, look.surface.border.dp, p.accent)
                        }
                    }
                }
            } else {
                Column(Modifier.fillMaxWidth().background(p.bar)) {
                    if (!top && look.surface.border > 0) Box(Modifier.fillMaxWidth().height(look.surface.border.dp).background(p.line))
                    Box(Modifier.fillMaxWidth().then(insets).height(s.height.dp)) {
                        Row(
                            Modifier.fillMaxWidth().height(s.height.dp).padding(horizontal = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            if (find && tab != null) {
                                FindBar(ui, tab)
                            } else {
                                val all = pieces.flatten()
                                Items(all, ui, tab, look, s, pill = false, even = BarItem.ADDRESS !in all)
                            }
                        }
                        if (main) StripLoad(ui, tab, top, p.accent)
                    }
                    if (top && look.surface.border > 0) Box(Modifier.fillMaxWidth().height(look.surface.border.dp).background(p.line))
                }
            }
        }
    }
}

/** The loading line, on the strip's side that faces the page. It never makes the strip wider. */
@Composable
private fun BoxScope.StripLoad(ui: UiState, tab: Tab?, top: Boolean, color: Color) {
    if (tab == null || !tab.loading || tab.isBlank || ui.editing) return
    Box(Modifier.matchParentSize()) {
        Box(Modifier.align(if (top) Alignment.BottomCenter else Alignment.TopCenter)) { LoadLine(tab, color) }
    }
}

/** On a floating bar the loading line runs all the way round it, over its border: from the top left
 *  corner, clockwise. */
@Composable
private fun BoxScope.LoadRing(ui: UiState, tab: Tab?, corner: Dp, border: Dp, color: Color) {
    if (tab == null || !tab.loading || tab.isBlank || ui.editing) return
    val w = loaded(tab)
    val path = remember { Path() }
    val part = remember { Path() }
    val measure = remember { PathMeasure() }
    Canvas(Modifier.matchParentSize()) {
        val line = maxOf(border, 2.dp).toPx()
        val half = line / 2
        val r = (corner.toPx() - half).coerceIn(0f, (minOf(size.width, size.height) - line) / 2)
        val right = size.width - half
        val bottom = size.height - half
        path.reset()
        path.moveTo(half + r, half)
        path.lineTo(right - r, half)
        path.arcTo(Rect(right - 2 * r, half, right, half + 2 * r), -90f, 90f, false)
        path.lineTo(right, bottom - r)
        path.arcTo(Rect(right - 2 * r, bottom - 2 * r, right, bottom), 0f, 90f, false)
        path.lineTo(half + r, bottom)
        path.arcTo(Rect(half, bottom - 2 * r, half + 2 * r, bottom), 90f, 90f, false)
        path.lineTo(half, half + r)
        path.arcTo(Rect(half, half, half + 2 * r, half + 2 * r), 180f, 90f, false)
        measure.setPath(path, false)
        part.reset()
        measure.getSegment(0f, measure.length * w.value, part, true)
        drawPath(part, color, style = Stroke(line, cap = StrokeCap.Round))
    }
}

/** The address and buttons of a piece, in order. [even]: the buttons share the width. */
@Composable
private fun RowScope.Items(piece: List<BarItem>, ui: UiState, tab: Tab?, look: ThemeSpec, s: StripSpec, pill: Boolean, even: Boolean) {
    val hard = look.surface.shade == Shade.HARD
    piece.forEach { item ->
        if (item == BarItem.ADDRESS) {
            StripAddress(ui, tab, look, s, pill, if (pill) Modifier else Modifier.weight(1f))
        } else {
            val size = if (even) Modifier.weight(1f) else Modifier.width(if (hard) 54.dp else if (s.pieces.size > 1) 42.dp else 46.dp)
            StripButton(
                item, ui, tab, look, s,
                size.height((if (s.labels) s.height - 20 else 44).coerceAtMost(s.height - 8).dp)
                    // Room for the hard shadow, inside the button's own place.
                    .then(if (hard) Modifier.padding(start = 2.dp, end = 2.dp + HardDrop) else Modifier),
            )
        }
    }
}

/** The address field in the theme's shape. The lock is always in it, drawn by the app. */
@Composable
private fun StripAddress(ui: UiState, tab: Tab?, look: ThemeSpec, s: StripSpec, pill: Boolean, modifier: Modifier) {
    val p = LocalPalette.current
    val top = s.edge == Edge.TOP
    val pop = remember { NewTabPop() }
    val hard = look.surface.shade == Shade.HARD
    // It follows the strip's corners, that little further in.
    val corner = if (s.floating) (s.corner - 7).coerceAtLeast(0).dp else look.surface.corner.dp
    val shape = RoundedCornerShape(corner)
    BoxWithConstraints(modifier.padding(horizontal = if (hard) 4.dp else 1.dp).spot(s.edge, BarItem.ADDRESS)) {
        Omnibox(
            ui,
            tab,
            (if (pill) Modifier.widthIn(max = 250.dp) else Modifier.fillMaxWidth())
                .then(if (hard && look.surface.border > 0) Modifier.border(look.surface.border.dp, p.line, shape) else Modifier),
            pop,
            top,
            height = (s.height - 14).coerceIn(38, 60).dp,
            shape = shape,
            // Glass, and an address in a pill of its own, need no field inside.
            color = if (s.floating && (look.surface.fill == Fill.GLASS || look.apart)) Color.Transparent else p.field,
            wrap = pill,
            shield = maxWidth >= 190.dp,
            font = addressFont(look),
        )
        NewTabBubble(pop, top)
    }
}

/** The font an address is written in; null: the theme's. In pixel letters a 5 looks like an S, and
 *  in a font from anywhere a letter could look like another one: an address has to be exact. */
internal fun addressFont(look: ThemeSpec): androidx.compose.ui.text.font.FontFamily? =
    if (look.font == ThemeFont.PIXEL || look.font == ThemeFont.OWN) InterFonts else null

/** One button of a strip. */
@Composable
private fun StripButton(item: BarItem, ui: UiState, tab: Tab?, look: ThemeSpec, s: StripSpec, modifier: Modifier) {
    val p = LocalPalette.current
    val top = s.edge == Edge.TOP
    val hard = look.surface.shade == Shade.HARD
    // With hard shadows each button is a key of its own; New tab stands out.
    val lit = hard && item == BarItem.NEW_TAB
    val ink = if (lit) p.onAccent else p.text
    // (No tab: a small picture of the theme, with everything lit.)
    val on = tab == null || when (item) {
        BarItem.BACK -> tab.canGoBack || !tab.isBlank
        BarItem.FORWARD -> tab.canGoForward
        BarItem.RELOAD -> !tab.isBlank
        BarItem.SHARE, BarItem.TRANSLATE -> UrlText.isWeb(tab.url)
        else -> true
    }
    val key = if (hard) modifier.surface(look.surface, look.surface.corner.dp, if (lit) p.accent else p.field, p.line) else modifier.clip(RoundedCornerShape(look.surface.corner.dp))
    // The tabs button and the profile picture bring their own touch handling.
    val own = item == BarItem.TABS || (item == BarItem.HOME && com.verisonder.sonderweb.data.Profiles.enabled)
    if (LocalCarried.current == item) {
        Box(modifier.spot(s.edge, item).slot(ink))
        return
    }
    val placed = if (tab != null && (item == BarItem.HOME || item == BarItem.MENU)) Modifier.onGloballyPositioned { ui.spots[item] = it.boundsInRoot() } else Modifier.spot(s.edge, item)
    Box(
        placed.then(if (own) key else key.clickable(enabled = on) { tab?.let { press(item, ui, it) } }),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            // With names under them, every icon gets the same height, so the names line up.
            Box(if (s.labels) Modifier.height(30.dp).wrapContentSize(unbounded = true) else Modifier, contentAlignment = Alignment.Center) { when {
                item == BarItem.TABS -> CompositionLocalProvider(LocalPalette provides p.copy(mute = p.text)) {
                    TabCountButton(Browser.countFor(tab?.isPrivate ?: false), top = top, width = 42.dp, corner = look.surface.corner.coerceAtMost(5).dp, look = look) {
                        tab?.let { Delegates.capture(it) }
                        ui.panel = Panel.Tabs
                    }
                }
                own && tab != null -> if (s.labels) Scaled(0.72f) { ProfileHomeButton(ui, tab, top, plain = true, shape = faceOf(look)) } else ProfileHomeButton(ui, tab, top, shape = faceOf(look))
                else -> Icon(
                    stripIcon(item, look.icons, stop = item == BarItem.RELOAD && tab?.loading == true),
                    if (s.labels) null else barName(item),
                    tint = ink,
                    modifier = Modifier.size(24.dp).alpha(if (on) 1f else 0.38f),
                )
            } }
            if (s.labels) {
                Text(
                    barName(item),
                    color = ink,
                    fontSize = 12.sp,
                    lineHeight = 14.sp,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.padding(top = 4.dp).alpha(if (on) 1f else 0.38f),
                )
            }
        }
        if (item == BarItem.MENU) {
            if (com.verisonder.sonderweb.data.AppUpdate.available != null) UpdateDot(Modifier.align(Alignment.TopEnd).padding(8.dp))
            // The menu has the usual colours, whatever the strip is painted with.
            if (tab != null) CompositionLocalProvider(LocalPalette provides (LocalWhole.current ?: p)) { BrowserMenu(ui, tab, top) }
        }
    }
}

private fun press(item: BarItem, ui: UiState, tab: Tab) {
    when (item) {
        BarItem.BACK -> if (tab.canGoBack) tab.session.goBack() else if (!tab.isBlank) Browser.backPastStart(tab)
        BarItem.FORWARD -> tab.session.goForward()
        BarItem.HOME -> Browser.goHome(tab)
        BarItem.RELOAD -> if (tab.loading) tab.session.stop() else Browser.refresh(tab)
        BarItem.SEARCH -> startEditing(ui, tab)
        // On an empty tab already: the search, not another empty tab.
        BarItem.NEW_TAB -> if (tab.isBlank) startEditing(ui, tab) else Browser.newTab(null, isPrivate = tab.isPrivate)
        BarItem.PRIVATE -> Browser.newTab(null, isPrivate = true)
        BarItem.BOOKMARKS -> ui.panel = Panel.Bookmarks
        BarItem.HISTORY -> ui.panel = Panel.History
        BarItem.SHARE -> Browser.host?.share(tab.url, tab.title)
        BarItem.TRANSLATE -> Translate.toggle(tab)
        BarItem.MENU -> ui.menu = true
        // Drawn by themselves, with their own taps.
        BarItem.ADDRESS, BarItem.TABS -> Unit
    }
}

internal fun barName(item: BarItem): String = when (item) {
    BarItem.ADDRESS -> "Address"
    BarItem.BACK -> "Back"
    BarItem.FORWARD -> "Forward"
    BarItem.HOME -> "Home"
    BarItem.RELOAD -> "Reload"
    BarItem.SEARCH -> "Search"
    BarItem.NEW_TAB -> "New"
    BarItem.TABS -> "Tabs"
    BarItem.BOOKMARKS -> "Bookmarks"
    BarItem.HISTORY -> "History"
    BarItem.PRIVATE -> "Private"
    BarItem.SHARE -> "Share"
    BarItem.TRANSLATE -> "Translate"
    BarItem.MENU -> "Menu"
}

@Composable
internal fun stripIcon(item: BarItem, set: ThemeIcons, stop: Boolean): Painter {
    if (set == ThemeIcons.SONDER) return rememberVectorPainter(if (stop) Icons.Outlined.Close else usualIcon(item))
    return painterResource(drawn(item, set, stop))
}

private fun usualIcon(item: BarItem): ImageVector = when (item) {
    BarItem.BACK -> Icons.AutoMirrored.Outlined.ArrowBack
    BarItem.FORWARD -> Icons.AutoMirrored.Outlined.ArrowForward
    BarItem.HOME -> Icons.Outlined.Home
    BarItem.RELOAD -> Icons.Outlined.Refresh
    BarItem.NEW_TAB -> Icons.Outlined.Add
    BarItem.BOOKMARKS -> Icons.Outlined.Collections
    BarItem.HISTORY -> Icons.Outlined.History
    BarItem.PRIVATE -> Icons.Outlined.VisibilityOff
    BarItem.SHARE -> Icons.Outlined.Share
    BarItem.TRANSLATE -> Icons.Outlined.Translate
    BarItem.MENU -> Icons.Outlined.MoreVert
    BarItem.SEARCH, BarItem.ADDRESS, BarItem.TABS -> Icons.Outlined.Search
}

/** The icon of [item] in one of the drawn sets (the tabs square is always drawn by the app). */
@DrawableRes
private fun drawn(item: BarItem, set: ThemeIcons, stop: Boolean): Int {
    fun of(@DrawableRes line: Int, @DrawableRes bold: Int, @DrawableRes pixel: Int) = when (set) {
        ThemeIcons.PIXEL -> pixel
        ThemeIcons.BOLD -> bold
        else -> line
    }
    if (stop) return of(R.drawable.ti_line_stop, R.drawable.ti_bold_stop, R.drawable.ti_pixel_stop)
    return when (item) {
        BarItem.BACK -> of(R.drawable.ti_line_back, R.drawable.ti_bold_back, R.drawable.ti_pixel_back)
        BarItem.FORWARD -> of(R.drawable.ti_line_forward, R.drawable.ti_bold_forward, R.drawable.ti_pixel_forward)
        BarItem.HOME -> of(R.drawable.ti_line_home, R.drawable.ti_bold_home, R.drawable.ti_pixel_home)
        BarItem.RELOAD -> of(R.drawable.ti_line_reload, R.drawable.ti_bold_reload, R.drawable.ti_pixel_reload)
        BarItem.NEW_TAB -> of(R.drawable.ti_line_new_tab, R.drawable.ti_bold_new_tab, R.drawable.ti_pixel_new_tab)
        BarItem.BOOKMARKS -> of(R.drawable.ti_line_bookmarks, R.drawable.ti_bold_bookmarks, R.drawable.ti_pixel_bookmarks)
        BarItem.HISTORY -> of(R.drawable.ti_line_history, R.drawable.ti_bold_history, R.drawable.ti_pixel_history)
        BarItem.PRIVATE -> of(R.drawable.ti_line_private, R.drawable.ti_bold_private, R.drawable.ti_pixel_private)
        BarItem.SHARE -> of(R.drawable.ti_line_share, R.drawable.ti_bold_share, R.drawable.ti_pixel_share)
        BarItem.TRANSLATE -> of(R.drawable.ti_line_translate, R.drawable.ti_bold_translate, R.drawable.ti_pixel_translate)
        BarItem.MENU -> of(R.drawable.ti_line_menu, R.drawable.ti_bold_menu, R.drawable.ti_pixel_menu)
        BarItem.SEARCH, BarItem.ADDRESS, BarItem.TABS -> of(R.drawable.ti_line_search, R.drawable.ti_bold_search, R.drawable.ti_pixel_search)
    }
}
