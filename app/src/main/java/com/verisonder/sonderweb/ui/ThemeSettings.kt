package com.verisonder.sonderweb.ui

import androidx.annotation.DrawableRes
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Extension
import androidx.compose.material.icons.outlined.Gesture
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.ManageAccounts
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material.icons.outlined.Tab
import androidx.compose.material.icons.outlined.Widgets
import androidx.compose.material.icons.filled.Star
import androidx.compose.ui.graphics.Color
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.verisonder.sonderweb.R
import com.verisonder.sonderweb.core.BarItem
import com.verisonder.sonderweb.core.Fill
import com.verisonder.sonderweb.core.SettingsStyle
import com.verisonder.sonderweb.core.Shade
import com.verisonder.sonderweb.core.StartArt
import com.verisonder.sonderweb.core.ThemeFont
import com.verisonder.sonderweb.core.ThemeIcons
import com.verisonder.sonderweb.core.ThemeSpec

/** The theme Settings is drawn by; null = SonderWeb's own look. */
internal val LocalSettingsLook = staticCompositionLocalOf<ThemeSpec?> { null }

/** One line of the first page of Settings. [now]: something going on that takes its name's place.
 *  [about]: what's in it, for layouts that say so when there's no [sub]. */
internal class SettingsEntry(
    val icon: ImageVector,
    val title: String,
    val short: String,
    val sub: String? = null,
    val dot: Boolean = false,
    val lit: Boolean = false,
    val now: String? = null,
    val about: String? = null,
    /** Worth a look: not opened yet. */
    val star: Boolean = false,
    val onClick: () -> Unit,
)

/** On a page that has something new, until you've been there. */
@Composable
internal fun NewStar(modifier: Modifier = Modifier, color: Color = LocalPalette.current.accentInk) {
    Icon(Icons.Filled.Star, "New", tint = color, modifier = modifier.size(20.dp))
}

/** Room at the bottom for [ThemeSettingsBar]. */
internal fun ThemeSpec.settingsBarRoom(): Dp = (barHeight() + 24).dp

private fun ThemeSpec.barHeight() = mainStrip.height.coerceIn(52, 64)

private val ThemeSpec.hard get() = surface.shade == Shade.HARD

/** The theme's drawing behind Settings (waves only go behind the title, see [ThemeSettingsTitle]). */
@Composable
internal fun ThemeSettingsArt(look: ThemeSpec) {
    val art = look.start.art
    // Dots and your own shapes stay out: small text over them is hard to read.
    if (art == StartArt.WAVES || art == StartArt.DOTS || art == StartArt.SHAPES) return
    ThemeArt(look, Modifier.fillMaxSize(), sun = false)
}

/** A button of Settings' own bars, in the theme's icons. */
@Composable
private fun Key(look: ThemeSpec, item: BarItem, label: String, size: Dp = 46.dp, onClick: () -> Unit) {
    val p = LocalPalette.current
    Box(
        Modifier
            .size(size)
            .then(if (look.hard) Modifier.surface(look.surface, look.surface.corner.dp, p.field, p.line) else Modifier.clip(RoundedCornerShape(size / 2)))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        // (Close is the reload button's "stop".)
        Icon(stripIcon(item, look.icons, stop = item == BarItem.RELOAD), label, tint = p.text, modifier = Modifier.size(24.dp))
    }
}

/** The bar along the top: back, where you are, close. */
@Composable
internal fun ThemeSettingsTop(look: ThemeSpec, title: String, onBack: () -> Unit, onClose: () -> Unit) {
    val p = LocalPalette.current
    Column(Modifier.fillMaxWidth().background(p.bar)) {
        Row(
            Modifier.fillMaxWidth().height(70.dp).padding(start = 14.dp, end = 18.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Key(look, BarItem.BACK, "Back", onClick = onBack)
            Text(
                title,
                color = p.text,
                fontSize = 25.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f).padding(horizontal = 16.dp),
            )
            Key(look, BarItem.RELOAD, "Close", onClick = onClose)
        }
        if (look.surface.border > 0) Box(Modifier.fillMaxWidth().height(look.surface.border.dp).background(p.line))
    }
}

/** The title at the start of the page, when the bar is at the bottom. [first]: the first page. */
@Composable
internal fun ThemeSettingsTitle(look: ThemeSpec, title: String, first: Boolean) {
    val p = LocalPalette.current
    // Under big names a big title would be one more of them.
    val small = first && look.settings.style == SettingsStyle.WORDS
    val waves = first && look.start.art == StartArt.WAVES
    Box(if (waves) Modifier.fillMaxWidth().height(184.dp) else Modifier.fillMaxWidth()) {
        if (waves) {
            ThemeArt(look, Modifier.padding(top = 44.dp).fillMaxSize(), sun = false)
            // Its last wave runs out into the page.
            Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(36.dp).background(Brush.verticalGradient(listOf(p.bg.copy(alpha = 0f), p.bg))))
        }
        Text(
            title,
            color = if (small) p.mute else p.text,
            fontSize = if (small) 17.sp else 34.sp,
            lineHeight = if (small) 22.sp else 40.sp,
            fontWeight = if (small) FontWeight.Normal else FontWeight.Bold,
            modifier = Modifier.padding(start = 24.dp, end = 24.dp, top = if (small) 26.dp else 18.dp, bottom = 12.dp),
        )
    }
}

/** The search box in a theme that has its bar at the top. */
@Composable
internal fun ThemeSettingsSearch(look: ThemeSpec, query: String, onQuery: (String) -> Unit) {
    val p = LocalPalette.current
    Row(
        Modifier
            .padding(start = 20.dp, end = if (look.hard) 24.dp else 20.dp, top = 20.dp, bottom = 20.dp)
            .fillMaxWidth()
            .height(52.dp)
            .surface(look.surface.copy(fill = Fill.SOLID), look.surface.corner.coerceAtMost(26).dp, p.field, p.line)
            .padding(start = 14.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(stripIcon(BarItem.SEARCH, look.icons, stop = false), null, tint = p.mute, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(12.dp))
        SearchText(query, onQuery, Modifier.weight(1f))
        if (query.isNotEmpty()) Clear(look) { onQuery("") }
    }
}

@Composable
private fun SearchText(query: String, onQuery: (String) -> Unit, modifier: Modifier) {
    val p = LocalPalette.current
    BasicTextField(
        query,
        onQuery,
        singleLine = true,
        textStyle = TextStyle(fontFamily = Inter, color = p.text, fontSize = 16.sp),
        cursorBrush = SolidColor(p.accentInk),
        modifier = modifier,
        // The whole height takes the tap, not only the line of text.
        decorationBox = { field ->
            Box(Modifier.fillMaxWidth().heightIn(min = 44.dp), contentAlignment = Alignment.CenterStart) {
                if (query.isEmpty()) Text("Search settings", color = p.mute, fontSize = 16.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                field()
            }
        },
    )
}

@Composable
private fun Clear(look: ThemeSpec, onClick: () -> Unit) {
    val p = LocalPalette.current
    Box(Modifier.size(40.dp).clip(RoundedCornerShape(20.dp)).clickable(onClick = onClick), contentAlignment = Alignment.Center) {
        Icon(stripIcon(BarItem.RELOAD, look.icons, stop = true), "Clear", tint = p.text, modifier = Modifier.size(18.dp))
    }
}

/**
 * Settings' bar at the bottom, built like the theme's own bar: one piece, two, or a pill with round
 * buttons beside it. [title]: the page you're in; null = the first page, with the search.
 */
@Composable
internal fun BoxScope.ThemeSettingsBar(look: ThemeSpec, title: String?, query: String, onQuery: (String) -> Unit, onBack: () -> Unit, onClose: () -> Unit) {
    val s = look.mainStrip
    val whole = LocalPalette.current
    val h = look.barHeight().dp
    val corner = s.corner.dp
    val pill = s.wrap
    val split = !pill && s.pieces.size > 1
    val still = Modifier.clickable(interactionSource = null, indication = null) { }

    val middle: @Composable (Modifier) -> Unit = { m ->
        if (title == null) {
            SearchText(query, onQuery, m)
            if (query.isNotEmpty()) Clear(look) { onQuery("") }
        } else {
            Text(title, color = LocalPalette.current.text, fontSize = 16.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = m)
        }
    }

    Row(
        Modifier
            .align(Alignment.BottomCenter)
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.ime))
            .padding(horizontal = if (s.floating) s.margin.dp else 12.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (pill) {
            CompositionLocalProvider(LocalPalette provides whole.on(s.color)) {
                val p = LocalPalette.current
                Row(
                    Modifier
                        .weight(1f, fill = false)
                        .widthIn(max = 250.dp)
                        .height(h)
                        .surface(look.surface, corner, p.bar, p.line)
                        .then(still)
                        .padding(start = 18.dp, end = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (title == null) {
                        Icon(stripIcon(BarItem.SEARCH, look.icons, stop = false), null, tint = p.text, modifier = Modifier.size(22.dp))
                        Spacer(Modifier.width(12.dp))
                    }
                    middle(Modifier.weight(1f, fill = title == null).padding(end = if (title == null) 0.dp else 8.dp))
                }
            }
            if (title != null) {
                Box(Modifier.size(h).surface(look.surface, corner, whole.bar, whole.line)) { Key(look, BarItem.RELOAD, "Close", h, onClose) }
            }
            Box(Modifier.size(h).surface(look.surface, corner, whole.bar, whole.line)) { Key(look, BarItem.BACK, "Back", h, onBack) }
        } else if (look.apart) {
            // Round buttons on both sides of a pill, like the bar.
            CompositionLocalProvider(LocalPalette provides whole.on(s.color)) {
                val p = LocalPalette.current
                Box(Modifier.size(h).surface(look.surface, corner, p.bar, p.line)) { Key(look, BarItem.BACK, "Back", h, onBack) }
                Row(
                    Modifier.weight(1f).height(h).surface(look.surface, corner, p.bar, p.line).then(still).padding(start = 22.dp, end = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) { middle(Modifier.weight(1f)) }
                if (title != null) {
                    Box(Modifier.size(h).surface(look.surface, corner, p.bar, p.line)) { Key(look, BarItem.RELOAD, "Close", h, onClose) }
                }
            }
        } else {
            CompositionLocalProvider(LocalPalette provides whole.on(s.color)) {
                val p = LocalPalette.current
                Row(
                    Modifier.weight(1f).height(h).surface(look.surface, corner, p.bar, p.line).then(still).padding(horizontal = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Key(look, BarItem.BACK, "Back", onClick = onBack)
                    val field = if (split) {
                        Modifier.padding(start = 6.dp, end = 10.dp)
                    } else {
                        Modifier.padding(horizontal = 2.dp).clip(RoundedCornerShape((s.corner - 7).coerceAtLeast(0).dp)).background(p.field).padding(start = 14.dp, end = 4.dp)
                    }
                    Row(Modifier.weight(1f).height(h - 14.dp).then(field), verticalAlignment = Alignment.CenterVertically) {
                        middle(Modifier.weight(1f))
                    }
                    if (!split) Key(look, BarItem.RELOAD, "Close", onClick = onClose)
                }
                if (split) Box(Modifier.size(h).surface(look.surface, corner, p.bar, p.line)) { Key(look, BarItem.RELOAD, "Close", h, onClose) }
            }
        }
    }
}

/** The first page's entries as the theme lays them out. */
@Composable
internal fun ThemeSettingsList(look: ThemeSpec, groups: List<List<SettingsEntry>>) {
    if (look.settings.style == SettingsStyle.WORDS) Words(look, groups) else Tiles(look, groups.flatten())
}

@Composable
private fun Tiles(look: ThemeSpec, entries: List<SettingsEntry>) {
    val p = LocalPalette.current
    val columns = look.settings.columns
    val small = columns >= 3
    val gap = if (look.hard) 16.dp else 10.dp
    Column(
        Modifier.padding(start = if (look.hard) 20.dp else 16.dp, end = if (look.hard) 24.dp else 16.dp),
        verticalArrangement = Arrangement.spacedBy(gap),
    ) {
        entries.chunked(columns).forEach { line ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(gap)) {
                line.forEach { e ->
                    // On keys, the page that themes come from stands out.
                    val lit = look.hard && e.lit
                    val ink = if (lit) p.onAccent else p.text
                    Box(
                        Modifier
                            .weight(1f)
                            .height(if (small) 100.dp else 94.dp)
                            .surface(
                                look.surface.copy(fill = Fill.SOLID, shade = if (look.hard) Shade.HARD else Shade.NONE),
                                (look.surface.corner - 5).coerceAtLeast(0).dp,
                                if (lit) p.accent else p.field,
                                p.line,
                            )
                            .clickable(onClick = e.onClick),
                    ) {
                        val icon = settingsIcon(e.icon, look.icons)
                        if (small) {
                            Column(Modifier.fillMaxSize().padding(horizontal = 4.dp), Arrangement.Center, Alignment.CenterHorizontally) {
                                Icon(icon, null, tint = ink, modifier = Modifier.size(34.dp))
                                Spacer(Modifier.height(8.dp))
                                Text(e.now ?: e.short, color = ink, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        } else {
                            Column(Modifier.fillMaxSize().padding(horizontal = 15.dp, vertical = 12.dp), Arrangement.SpaceBetween) {
                                Icon(icon, null, tint = ink, modifier = Modifier.size(24.dp))
                                Column {
                                    Text(e.title, color = ink, fontSize = 15.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    (e.now ?: e.sub)?.let { Text(it, color = p.mute, fontSize = 12.sp, lineHeight = 16.sp, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                                }
                            }
                        }
                        if (e.dot) UpdateDot(Modifier.align(Alignment.TopEnd).padding(12.dp))
                        if (e.star) NewStar(Modifier.align(Alignment.TopEnd).padding(if (small) 7.dp else 12.dp), if (lit) ink else p.accentInk)
                    }
                }
                repeat(columns - line.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

/** Each page's name in big letters, with its icon on a round surface and what's in it underneath. */
@Composable
private fun Words(look: ThemeSpec, groups: List<List<SettingsEntry>>) {
    val p = LocalPalette.current
    val dots = look.font == ThemeFont.DOTS
    Column(Modifier.padding(start = 12.dp, end = 12.dp, top = 6.dp), verticalArrangement = Arrangement.spacedBy(20.dp)) {
        groups.forEach { entries ->
            Column {
                entries.forEach { e ->
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(look.surface.corner.coerceAtMost(24).dp))
                            .clickable(onClick = e.onClick)
                            .padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            Modifier
                                .size(46.dp)
                                .surface(
                                    look.surface.copy(fill = Fill.SOLID, shade = Shade.NONE),
                                    look.surface.corner.coerceAtMost(23).dp,
                                    if (e.lit) p.accent else p.field,
                                    if (e.lit) p.accent else p.line,
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(settingsIcon(e.icon, look.icons), null, tint = if (e.lit) p.onAccent else p.text, modifier = Modifier.size(23.dp))
                        }
                        Spacer(Modifier.width(16.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                e.title,
                                color = p.text,
                                fontSize = if (dots) 22.sp else 23.sp,
                                lineHeight = 27.sp,
                                letterSpacing = if (dots) 0.sp else (-0.3).sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            (e.sub ?: e.about)?.let {
                                Text(it, color = p.mute, fontSize = 14.sp, lineHeight = 18.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                        if (e.dot) UpdateDot(Modifier.padding(start = 10.dp))
                        if (e.star) NewStar(Modifier.padding(start = 10.dp), p.accentInk)
                    }
                }
            }
        }
    }
}

/** A card of Settings: the theme's surface, or the usual rounded [corner]. */
@Composable
internal fun Modifier.settingsCard(corner: Dp): Modifier {
    val p = LocalPalette.current
    val look = LocalSettingsLook.current ?: return clip(RoundedCornerShape(corner)).background(p.field)
    return (if (look.hard) padding(end = HardDrop, bottom = HardDrop) else this)
        .surface(look.surface.copy(fill = Fill.SOLID), look.surface.corner.coerceAtMost(28).dp, p.field, p.line)
}

/** An on/off switch, in the theme's shapes. */
@Composable
internal fun SettingsSwitch(on: Boolean, onChange: (Boolean) -> Unit) {
    val p = LocalPalette.current
    val look = LocalSettingsLook.current
    if (look == null) {
        Switch(on, onChange, colors = SwitchDefaults.colors(checkedTrackColor = p.accent, checkedThumbColor = p.onAccent))
        return
    }
    val square = look.surface.corner < 8
    val border = look.surface.border.coerceIn(1, 3)
    val x by animateDpAsState(if (on) 22.dp else 0.dp, spring(dampingRatio = 0.8f, stiffness = 700f), label = "switch")
    val track by animateColorAsState(if (on) p.accent else p.bg, label = "track")
    val outer = RoundedCornerShape(if (square) look.surface.corner.dp else 15.dp)
    Box(
        Modifier
            .size(width = 52.dp, height = 30.dp)
            .clip(outer)
            .background(track)
            .border(border.dp, p.line, outer)
            .toggleable(on, role = Role.Switch, onValueChange = onChange),
        contentAlignment = Alignment.CenterStart,
    ) {
        Box(
            Modifier
                .padding(start = 6.dp)
                .offset { IntOffset(x.roundToPx(), 0) }
                .size(18.dp)
                .clip(RoundedCornerShape(if (square) look.surface.corner.dp else 9.dp))
                .background(if (on) p.onAccent else p.mute),
        )
    }
}

/** A settings page's icon in the theme's set (the app's own when there's no theme). */
@Composable
internal fun settingsIcon(icon: ImageVector, set: ThemeIcons?): Painter {
    if (set != null && set != ThemeIcons.SONDER) {
        val id = drawnSettings(icon, set)
        if (id != 0) return painterResource(id)
    }
    return rememberVectorPainter(icon)
}

@DrawableRes
private fun drawnSettings(icon: ImageVector, set: ThemeIcons): Int {
    fun of(@DrawableRes line: Int, @DrawableRes bold: Int, @DrawableRes pixel: Int) = when (set) {
        ThemeIcons.PIXEL -> pixel
        ThemeIcons.BOLD -> bold
        else -> line
    }
    return when (icon) {
        Icons.Outlined.Security -> of(R.drawable.ti_line_shield, R.drawable.ti_bold_shield, R.drawable.ti_pixel_shield)
        Icons.Outlined.Extension -> of(R.drawable.ti_line_extensions, R.drawable.ti_bold_extensions, R.drawable.ti_pixel_extensions)
        Icons.Outlined.Dashboard -> of(R.drawable.ti_line_start_page, R.drawable.ti_bold_start_page, R.drawable.ti_pixel_start_page)
        Icons.Outlined.Gesture -> of(R.drawable.ti_line_circle, R.drawable.ti_bold_circle, R.drawable.ti_pixel_circle)
        Icons.Outlined.Search -> of(R.drawable.ti_line_search, R.drawable.ti_bold_search, R.drawable.ti_pixel_search)
        Icons.Outlined.Palette -> of(R.drawable.ti_line_look, R.drawable.ti_bold_look, R.drawable.ti_pixel_look)
        Icons.Outlined.Tab -> of(R.drawable.ti_line_tabs, R.drawable.ti_bold_tabs, R.drawable.ti_pixel_tabs)
        Icons.Outlined.ManageAccounts -> of(R.drawable.ti_line_profile, R.drawable.ti_bold_profile, R.drawable.ti_pixel_profile)
        Icons.AutoMirrored.Outlined.OpenInNew -> of(R.drawable.ti_line_open, R.drawable.ti_bold_open, R.drawable.ti_pixel_open)
        Icons.Outlined.Widgets -> of(R.drawable.ti_line_widget, R.drawable.ti_bold_widget, R.drawable.ti_pixel_widget)
        Icons.Outlined.Info -> of(R.drawable.ti_line_info, R.drawable.ti_bold_info, R.drawable.ti_pixel_info)
        Icons.Outlined.Sync -> of(R.drawable.ti_line_sync, R.drawable.ti_bold_sync, R.drawable.ti_pixel_sync)
        else -> 0
    }
}
