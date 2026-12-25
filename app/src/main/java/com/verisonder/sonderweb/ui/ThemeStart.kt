package com.verisonder.sonderweb.ui

import android.text.format.DateFormat
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Fill as GeometryFill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.verisonder.sonderweb.R
import com.verisonder.sonderweb.browser.Browser
import com.verisonder.sonderweb.browser.Tab
import com.verisonder.sonderweb.core.BarItem
import com.verisonder.sonderweb.core.ClockStyle
import com.verisonder.sonderweb.core.Edge
import com.verisonder.sonderweb.core.SitesStyle
import com.verisonder.sonderweb.core.StartArt
import com.verisonder.sonderweb.core.StartBlock
import com.verisonder.sonderweb.core.SvgPath
import com.verisonder.sonderweb.core.ThemeFont
import com.verisonder.sonderweb.core.ThemeRole
import com.verisonder.sonderweb.core.ThemeSpec
import com.verisonder.sonderweb.core.UrlText
import com.verisonder.sonderweb.data.Profiles
import com.verisonder.sonderweb.data.Shortcut
import com.verisonder.sonderweb.data.SiteIcons
import com.verisonder.sonderweb.data.ThemeFiles
import com.verisonder.sonderweb.data.Weather
import java.util.Date
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** The pixel theme's digits: in its letters a 5 looks like an S. */
private val PixelDigits = FontFamily(Font(R.font.clock_silkscreen))

/** The dot theme's clock: its colon is two plain dots. */
private val DotDigits = FontFamily(Font(R.font.clock_dot))

/** [text] with its numbers in digits that can be told apart (see [PixelDigits]). */
private fun clearDigits(text: String, look: ThemeSpec): AnnotatedString = buildAnnotatedString {
    text.forEach { c ->
        if (look.font == ThemeFont.PIXEL && c in '0'..'9') {
            withStyle(SpanStyle(fontFamily = PixelDigits, fontSize = 14.sp)) { append(c) }
        } else {
            append(c)
        }
    }
}

/** The space a theme's strip takes on [edge], with its margins. */
internal fun ThemeSpec.room(edge: Edge): Dp {
    val s = strips.firstOrNull { it.edge == edge } ?: return 0.dp
    return (s.height + if (s.floating) 2 * minOf(s.margin, 12) else 0).dp
}

/** The start page as a theme lays it out. What you switched off in Settings › Start page (clock,
 *  shortcuts) stays off. [bar]: the theme the bar comes from (null: SonderWeb's own, whose buttons
 *  sit in the bottom corners here). [small]: drawn on a card, without the extra rows. [icons]: the
 *  theme your sites are drawn like (null: as SonderWeb has them). */
@Composable
internal fun ThemeStart(ui: UiState, tab: Tab?, look: ThemeSpec, bar: ThemeSpec?, small: Boolean, icons: ThemeSpec? = look) {
    val p = LocalPalette.current
    val ctx = LocalContext.current
    val prefs = Browser.prefs
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            now = System.currentTimeMillis()
            delay(60_000L - now % 60_000L + 50)
        }
    }
    LaunchedEffect(ui.themeVersion) { Weather.refresh(prefs) }
    val time = DateFormat.format(if (DateFormat.is24HourFormat(ctx)) "HH:mm" else "h:mm", Date(now)).toString()
    val day = DateFormat.format("EEEE d MMMM", Date(now)).toString()
    val weather = Weather.now.takeIf { prefs.weatherOn }
    val date = if (weather != null) "$day  ·  ${weather.temp}°${weather.unit}" else day

    var version by remember { mutableIntStateOf(0) }
    val shortcuts = remember(version, ui.themeVersion, Profiles.current, Profiles.changes) { prefs.shortcuts }
    var editing by remember { mutableStateOf<Int?>(null) } // index, or -1 for a new one

    val d = LocalDensity.current
    // Drawn small it has no camera hole or gesture bar to keep clear of.
    val hole = with(d) { WindowInsets.displayCutout.getTop(this).toDp() }
    val gesture = with(d) { WindowInsets.navigationBars.getBottom(this).toDp() }
    val top = (if (small) 0.dp else hole) + (bar?.room(Edge.TOP) ?: 0.dp)
    val bottom = (if (small) 0.dp else gesture) + (bar?.room(Edge.BOTTOM) ?: 72.dp)
    // A dock leaves its side free for itself.
    val right = bar?.room(Edge.RIGHT) ?: 0.dp
    val left = bar?.room(Edge.LEFT) ?: 0.dp

    val sites: @Composable ColumnScope.() -> Unit = {
        if (prefs.showShortcuts) {
            Sites(
                icons,
                shortcuts,
                onOpen = { s -> tab?.let { Browser.load(it, s.url) } },
                onEdit = { editing = it },
                onRemove = { i ->
                    prefs.shortcuts = shortcuts.filterIndexed { j, _ -> j != i }
                    version++
                },
                onAdd = { editing = -1 },
                onReorder = { list ->
                    prefs.shortcuts = list
                    version++
                },
            )
        }
    }

    val still = small || !prefs.themeMoves
    // Your own wallpaper instead of the theme's drawing (Settings › Start page). Not in the small
    // pictures that show what a theme is like: those have no tab.
    val wallpaper = remember(look.id, ui.themeVersion, tab == null) {
        if (tab == null) null else prefs.themeWallpapers[look.id]?.takeIf { ThemeFiles.has(ctx, it) }
    }
    val finger = rememberFinger(look)?.takeIf { !still && wallpaper == null }
    BoxWithConstraints(Modifier.fillMaxSize().background(p.bg).watched(finger)) {
        // Still in small pictures of it, and while a panel covers it.
        if (wallpaper != null) {
            ThemeFiles.picture(wallpaper)?.let { w ->
                Image(w, null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                // The page's colour over it, so the clock and names can be read.
                Box(Modifier.fillMaxSize().background(p.bg.copy(alpha = prefs.themeVeil.coerceIn(0, 80) / 100f)))
            }
        } else ThemeArt(look, Modifier.fillMaxSize(), sun = true, moves = !still && ui.panel == Panel.None, finger = finger, small = small)
        val room = (maxHeight - top - bottom).coerceAtLeast(0.dp)
        Column(
            Modifier
                .fillMaxSize()
                .padding(top = top, bottom = bottom)
                .verticalScroll(rememberScrollState())
                .heightIn(min = room)
                .padding(start = 24.dp + left, end = 24.dp + right, top = 40.dp, bottom = 20.dp),
        ) {
            val low = look.start.sitesLow
            val window = look.start.clock == ClockStyle.WINDOW
            val wide = look.start.clock == ClockStyle.WIDE
            look.start.blocks.forEach { block ->
                when (block) {
                    StartBlock.CLOCK -> if (prefs.showClock) {
                        Clock(time, date.takeIf { window && StartBlock.DATE in look.start.blocks }, look)
                        Spacer(Modifier.height(if (window) 30.dp else if (wide) 6.dp else 10.dp))
                    }
                    // In the clock's window already.
                    StartBlock.DATE -> if (prefs.showClock && !window) {
                        if (wide) {
                            Text(date.uppercase(), color = p.mute, fontSize = 14.sp, letterSpacing = 1.5.sp)
                        } else {
                            Text(clearDigits(date, look), color = p.text, fontSize = 17.sp)
                        }
                        Spacer(Modifier.height(30.dp))
                    }
                    StartBlock.SEARCH -> if (prefs.showSearchField) {
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .surface(look.surface, look.surface.corner.coerceAtMost(27).dp, p.field, p.line)
                                .clickable { startEditing(ui, tab) }
                                .padding(horizontal = 18.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(stripIcon(BarItem.SEARCH, look.icons, stop = false), "Search", tint = p.mute, modifier = Modifier.size(22.dp))
                        }
                        Spacer(Modifier.height(26.dp))
                    }
                    StartBlock.RECENT -> if (!small && prefs.themeRecent) {
                        Recent(tab, look)
                        Spacer(Modifier.height(26.dp))
                    }
                    StartBlock.SITES -> if (!low) {
                        sites()
                        Spacer(Modifier.height(26.dp))
                    }
                }
            }
            // Your extra rows (Settings › Start page › Advanced) stay, whatever the theme.
            if (!small && tab != null) StartSections(ui, tab)
            if (low && StartBlock.SITES in look.start.blocks) {
                Spacer(Modifier.height(24.dp))
                Spacer(Modifier.weight(1f))
                sites()
            }
        }
    }

    editing?.let { i ->
        ShortcutDialog(
            existing = shortcuts.getOrNull(i),
            onDismiss = { editing = null },
            onSave = { s ->
                val list = shortcuts.toMutableList()
                if (i in list.indices) list[i] = s else list += s
                prefs.shortcuts = list
                SiteIcons.forget(UrlText.host(s.url))
                version++
                editing = null
            },
            onRemove = if (i in shortcuts.indices) {
                {
                    prefs.shortcuts = shortcuts.filterIndexed { j, _ -> j != i }
                    version++
                    editing = null
                }
            } else {
                null
            },
        )
    }
}

@Composable
private fun Clock(time: String, date: String?, look: ThemeSpec) {
    val p = LocalPalette.current
    val digits = if (look.font == ThemeFont.PIXEL) PixelDigits else null
    when (look.start.clock) {
        ClockStyle.LINE -> Text(time, color = p.text, fontSize = 64.sp, lineHeight = 68.sp, fontFamily = digits, fontWeight = FontWeight.Bold, letterSpacing = (-2).sp, maxLines = 1)
        // Hours over minutes, close together: one text, as a line height only counts between lines.
        ClockStyle.STACKED -> Text(
            // Always two digits over two: one alone on top looks unfinished.
            time.padStart(5, '0').replace(':', '\n'),
            color = p.accent,
            fontSize = 118.sp,
            lineHeight = 96.sp,
            fontFamily = digits,
            fontWeight = FontWeight.Bold,
            letterSpacing = (-6).sp,
            maxLines = 2,
        )
        ClockStyle.WIDE -> BoxWithConstraints(Modifier.fillMaxWidth()) {
            val font = if (look.font == ThemeFont.DOTS) DotDigits else null
            // As big as fits: how wide the time is, in letter heights (the dot font's colon is half a digit).
            val wide = if (font != null) (time.length - 0.4f) * 0.56f else time.length * 0.6f
            val size = with(LocalDensity.current) { (maxWidth / wide).coerceAtMost(150.dp).toSp() }
            Text(
                buildAnnotatedString {
                    time.forEach { c -> if (c == ':') withStyle(SpanStyle(color = p.accent)) { append(c) } else append(c) }
                },
                color = p.text,
                fontSize = size,
                lineHeight = size,
                fontFamily = font,
                fontWeight = if (font == null) FontWeight.Bold else null,
                letterSpacing = size * -0.045f,
                maxLines = 1,
                softWrap = false,
            )
        }
        ClockStyle.WINDOW -> Column(Modifier.fillMaxWidth().surface(look.surface, look.surface.corner.dp, p.card, p.line)) {
            Text("Clock", color = p.bg, fontSize = 15.sp, modifier = Modifier.fillMaxWidth().background(p.line).padding(horizontal = 14.dp, vertical = 7.dp))
            Column(Modifier.fillMaxWidth().padding(vertical = 18.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(time, color = p.text, fontSize = 72.sp, lineHeight = 78.sp, fontFamily = digits, letterSpacing = (-4).sp, maxLines = 1)
                if (date != null) Text(clearDigits(date, look), color = p.text, fontSize = 16.sp)
            }
        }
    }
}

/** Your sites on the start page, drawn as [look] has them; null: SonderWeb's own icons. */
@Composable
internal fun Sites(
    look: ThemeSpec?,
    shortcuts: List<Shortcut>,
    onOpen: (Shortcut) -> Unit,
    onEdit: (Int) -> Unit,
    onRemove: (Int) -> Unit,
    onAdd: () -> Unit,
    onReorder: (List<Shortcut>) -> Unit,
) {
    when (look?.start?.sites) {
        null -> ShortcutGrid(shortcuts, onOpen, onEdit, onRemove, onAdd, onReorder)
        SitesStyle.WORDS -> Words(shortcuts, onOpen, onEdit, onAdd)
        SitesStyle.TILES -> CompositionLocalProvider(LocalTileCorner provides look.surface.corner.coerceAtMost(26).dp, LocalSiteLook provides look) {
            ShortcutGrid(shortcuts, onOpen, onEdit, onRemove, onAdd, onReorder)
        }
    }
}

/** Your sites as big words: tap to open, hold to edit. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun Words(shortcuts: List<Shortcut>, onOpen: (Shortcut) -> Unit, onEdit: (Int) -> Unit, onAdd: () -> Unit) {
    val p = LocalPalette.current
    val size = if (shortcuts.size > 6) 28 else 40
    shortcuts.forEachIndexed { i, s ->
        Text(
            s.title.ifBlank { UrlText.host(s.url) },
            color = p.text,
            fontSize = size.sp,
            lineHeight = (size + 6).sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .clip(RoundedCornerShape(12.dp))
                .combinedClickable(onLongClick = { onEdit(i) }) { onOpen(s) }
                .padding(vertical = 4.dp),
        )
    }
    if ((shortcuts.isEmpty() || Browser.prefs.showAddShortcut) && shortcuts.size < 24) {
        Text(
            "Add a site",
            color = p.mute,
            fontSize = 17.sp,
            modifier = Modifier.clip(RoundedCornerShape(12.dp)).clickable(onClick = onAdd).padding(vertical = 10.dp),
        )
    }
}

/** The page you were on last, to carry on with. */
@Composable
private fun Recent(tab: Tab?, look: ThemeSpec) {
    val p = LocalPalette.current
    val last = Browser.tabs.filter { !it.isPrivate && !it.isBlank && it !== tab }.maxByOrNull { it.lastUsed } ?: return
    Column(
        Modifier
            .fillMaxWidth()
            .surface(look.surface, look.surface.corner.dp, p.accent, p.line)
            .clickable { Browser.select(last) }
            .padding(horizontal = 16.dp, vertical = 14.dp),
    ) {
        Text("Carry on", color = p.onAccent, fontSize = 14.sp)
        Row(Modifier.padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(last.displayTitle, color = p.onAccent, fontSize = 18.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
            Spacer(Modifier.width(8.dp))
            Icon(stripIcon(BarItem.FORWARD, look.icons, stop = false), null, tint = p.onAccent, modifier = Modifier.size(20.dp))
        }
    }
}

/** The disc wanders slowly round its place: two unhurried swings that never quite line up. */
@Composable
private fun Modifier.drift(): Modifier {
    val turn = rememberInfiniteTransition(label = "drift")
    val full = 2f * Math.PI.toFloat()
    val a = turn.animateFloat(0f, full, infiniteRepeatable(tween(13_000, easing = LinearEasing)), label = "driftX")
    val b = turn.animateFloat(0f, full, infiniteRepeatable(tween(17_000, easing = LinearEasing)), label = "driftY")
    // Read only here: each frame just moves the finished drawing.
    return graphicsLayer {
        translationX = 16.dp.toPx() * kotlin.math.sin(a.value)
        translationY = 12.dp.toPx() * kotlin.math.sin(b.value)
    }
}

private fun Palette.role(r: ThemeRole): Color = when (r) {
    ThemeRole.PAGE -> bg
    ThemeRole.BAR -> bar
    ThemeRole.FIELD -> field
    ThemeRole.CARD -> card
    ThemeRole.LINE -> line
    ThemeRole.TEXT -> text
    ThemeRole.MUTE -> mute
    ThemeRole.ACCENT -> accent
}

/** A finger on the screen, for what makes room for it. */
internal class Finger(private val scope: CoroutineScope) {
    val at = Animatable(Offset.Zero, Offset.VectorConverter)

    /** 0 away … 1 on the screen. */
    val here = Animatable(0f)
    private var down = false

    fun move(to: Offset) {
        val first = !down
        down = true
        scope.launch {
            // A new touch starts where it is; then it follows with a little weight.
            if (first && here.value < 0.05f) at.snapTo(to) else at.animateTo(to, spring(dampingRatio = 0.8f, stiffness = 900f))
        }
        if (first) scope.launch { here.animateTo(1f, spring(dampingRatio = 0.7f, stiffness = 380f)) }
    }

    fun leave() {
        if (!down) return
        down = false
        scope.launch { here.animateTo(0f, spring(dampingRatio = 0.42f, stiffness = 170f)) }
    }
}

/** The finger over [look]'s dots; null when it has none. */
@Composable
internal fun rememberFinger(look: ThemeSpec): Finger? {
    val scope = rememberCoroutineScope()
    val finger = remember { Finger(scope) }
    return finger.takeIf { look.start.art == StartArt.DOTS }
}

/** Only watches: taps, scrolling and swipes go on as always. */
internal fun Modifier.watched(finger: Finger?): Modifier = if (finger == null) this else pointerInput(finger) {
    awaitPointerEventScope {
        while (true) {
            val c = awaitPointerEvent(PointerEventPass.Initial).changes.firstOrNull { it.pressed }
            if (c != null) finger.move(c.position) else finger.leave()
        }
    }
}

/** A grid of faint dots. Near a finger they move aside, grow and light up. */
@Composable
private fun Dots(color: Color, lit: Color, finger: Finger?, modifier: Modifier) {
    val paint = remember { android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply { strokeCap = android.graphics.Paint.Cap.ROUND } }
    // One array for all of them, used again for every frame.
    val all = remember { arrayOf(FloatArray(0)) }
    Canvas(modifier) {
        val gap = 14.dp.toPx()
        val dot = 2.6.dp.toPx()
        val columns = (size.width / gap + 0.5f).toInt()
        val rows = (size.height / gap + 0.5f).toInt()
        val n = columns * rows * 2
        if (n <= 0) return@Canvas
        if (all[0].size < n) all[0] = FloatArray(n)
        val xy = all[0]
        val on = (finger?.here?.value ?: 0f).coerceAtLeast(-0.15f)
        val at = finger?.at?.value ?: Offset.Zero
        val reach = 104.dp.toPx()
        val push = 26.dp.toPx()
        var i = 0
        for (r in 0 until rows) for (k in 0 until columns) {
            var x = gap / 2 + k * gap
            var y = gap / 2 + r * gap
            if (on != 0f) {
                val dx = x - at.x
                val dy = y - at.y
                val far = dx * dx + dy * dy
                if (far < reach * reach) {
                    val d = kotlin.math.sqrt(far).coerceAtLeast(0.01f)
                    val f = 1f - d / reach
                    // Right under the finger there's nowhere to go yet: it eases in from the middle.
                    val m = on * push * f * f * minOf(1f, d / (gap * 0.6f)) * 1.6f
                    x += dx / d * m
                    y += dy / d * m
                }
            }
            xy[i++] = x
            xy[i++] = y
        }
        paint.color = color.toArgb()
        paint.strokeWidth = dot
        drawContext.canvas.nativeCanvas.drawPoints(xy, 0, n, paint)
        if (on > 0.01f) {
            // The near ones once more, bigger and brighter.
            val glow = on.coerceIn(0f, 1f)
            var j = 0
            while (j < n) {
                val x = xy[j]
                val y = xy[j + 1]
                j += 2
                val dx = x - at.x
                val dy = y - at.y
                val far = dx * dx + dy * dy
                if (far >= reach * reach) continue
                val f = (1f - kotlin.math.sqrt(far) / reach) * glow
                drawCircle(lerp(color, lit, f), radius = dot / 2 * (1f + 0.9f * f), center = Offset(x, y))
            }
        }
    }
}

/** The theme's drawing behind the start page. [sun]: with the disc over the waves. [moves]: the
 *  big disc drifts a little. */
@Composable
internal fun ThemeArt(look: ThemeSpec, modifier: Modifier, sun: Boolean, moves: Boolean = false, finger: Finger? = null, small: Boolean = false) {
    val art = look.start.art
    if (art == StartArt.NONE) return
    val p = LocalPalette.current
    if (art == StartArt.PICTURE) {
        // Only on the start page: the menu and Settings are all text.
        if (!sun) return
        val picture = (if (small) ThemeFiles.smallPicture(look.start.picture) else ThemeFiles.picture(look.start.picture)) ?: return
        Box(modifier) {
            Image(picture, null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
            // A little of the page's colour over it, so the clock and names can be read.
            Box(Modifier.fillMaxSize().background(p.bg.copy(alpha = 0.32f)))
        }
        return
    }
    if (art == StartArt.SHAPES) {
        val shapes = remember(look.start.shapes) {
            look.start.shapes.mapNotNull { s -> runCatching { PathParser().parsePathString(s.path).toPath() }.getOrNull()?.let { s to it } }
        }
        Canvas(modifier.clipToBounds()) {
            // They fill the screen, whatever its shape, from the bottom up.
            val k = maxOf(size.width / SvgPath.WIDE, size.height / SvgPath.HIGH)
            withTransform({
                translate((size.width - SvgPath.WIDE * k) / 2, size.height - SvgPath.HIGH * k)
                scale(k, k, Offset.Zero)
            }) {
                shapes.forEach { (s, path) ->
                    val color = if (s.color != 0) Color(s.color) else p.role(s.role)
                    drawPath(path, color, alpha = s.alpha / 100f, style = if (s.stroke > 0) Stroke(s.stroke.toFloat(), cap = StrokeCap.Round, join = StrokeJoin.Round) else GeometryFill)
                }
            }
        }
        return
    }
    // With colours from somewhere else, the drawing takes those: its own could swallow the text.
    val own = p.bg == Color(look.colors.bg)
    val c = when {
        !own -> if (art == StartArt.WAVES) lerp(p.bg, p.accent, 0.3f) else p.field
        look.start.artColor == 0 -> p.line
        else -> Color(look.start.artColor)
    }
    if (art == StartArt.DOTS) {
        Dots(c, lerp(c, p.text, 0.75f), finger, modifier)
        return
    }
    Canvas(if (moves && art == StartArt.DISC) modifier.drift() else modifier) {
        val w = size.width
        val h = size.height
        when (art) {
            StartArt.NONE, StartArt.PICTURE, StartArt.SHAPES -> Unit
            StartArt.CHECKS -> {
                val cell = 28.dp.toPx()
                var y = 0
                while (y * cell < h) {
                    var x = y % 2
                    while (x * cell < w) {
                        drawRect(c, topLeft = Offset(x * cell, y * cell), size = Size(cell, cell))
                        x += 2
                    }
                    y++
                }
            }
            // Drawn by themselves (see [Dots]).
            StartArt.DOTS -> Unit
            StartArt.DISC -> drawCircle(c, radius = 215.dp.toPx(), center = Offset(65.dp.toPx(), 85.dp.toPx()))
            StartArt.WAVES -> {
                if (sun) drawCircle(p.accent, radius = 58.dp.toPx(), center = Offset(w * 0.72f, h * 0.22f))
                val layers = 6
                for (i in 0 until layers) {
                    val y = h * (0.32f + 0.105f * i)
                    val a = if (i % 2 == 0) 1f else -1f
                    val wave = Path().apply {
                        moveTo(0f, y)
                        cubicTo(w * 0.28f, y - h * 0.072f * a, w * 0.56f, y + h * 0.086f * a, w, y - h * 0.03f * a)
                        lineTo(w, h)
                        lineTo(0f, h)
                        close()
                    }
                    // Lighter at the back, down to nearly the background at the front.
                    drawPath(wave, lerp(c, p.bg, i / (layers - 0.6f)))
                }
            }
        }
    }
}
