package com.verisonder.sonderweb.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.FilterNone
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.verisonder.sonderweb.browser.Browser
import com.verisonder.sonderweb.core.SonderThemes
import com.verisonder.sonderweb.core.ThemeSpec
import com.verisonder.sonderweb.data.AppTheme

/** The size, in dp, of the phone a small picture of a theme shows. */
private const val PHONE_W = 392f
private const val PHONE_H = 780f

/** Uses [theme] (null: SonderWeb's own look) everywhere at once. */
private fun use(ui: UiState, theme: ThemeSpec?) {
    AppTheme.use(theme)
    Browser.applySettings()
    Browser.host?.applySystemBars()
    ui.themeVersion++
}

/** The same, saying so, with a way back. */
private fun pick(ui: UiState, theme: ThemeSpec?) {
    val before = AppTheme.current
    if (before == theme) return
    use(ui, theme)
    val note = if (theme != null && Browser.current?.isPrivate == true) ". Private tabs keep their own look" else ""
    Browser.host?.toast((theme?.name ?: "SonderWeb") + " is on" + note, "Undo") { use(ui, before) }
}

/** Settings › Appearance: the look in use, themes to pick from, and your own. */
@Composable
internal fun AppearancePage(ui: UiState, onThemes: () -> Unit, onMake: () -> Unit) {
    val p = LocalPalette.current
    val now = AppTheme.current
    Row(
        Modifier
            .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 18.dp)
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(p.field)
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box {
            ThemePicture(ui, now, Modifier.width(44.dp).clip(RoundedCornerShape(8.dp)))
            // Nothing in the little picture itself reacts.
            Box(Modifier.matchParentSize().clickable(onClick = onThemes))
        }
        Spacer(Modifier.width(16.dp))
        Column(Modifier.weight(1f)) {
            Text("In use", color = p.faint, fontSize = 14.sp)
            Text(now?.name ?: "SonderWeb", color = p.text, fontSize = 17.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (now != null && now.author.isNotEmpty()) Text("by " + now.author, color = p.faint, fontSize = 13.sp, maxLines = 1)
        }
        if (now != null) {
            Text(
                "Turn off",
                color = p.accentInk,
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.clip(RoundedCornerShape(12.dp)).clickable { pick(ui, null) }.padding(horizontal = 12.dp, vertical = 10.dp),
            )
        }
    }

    BigCard("Community themes", "Change how the whole browser looks with one tap", onThemes) {
        // Three of them, fanned out.
        val fan = listOf(SonderThemes.Thumbline, SonderThemes.Sidecar, SonderThemes.Cartridge)
        val w = 116.dp
        listOf(-88.dp to -7f, 88.dp to 7f, 0.dp to 0f).forEachIndexed { i, (x, turn) ->
            ThemePicture(
                ui,
                fan[i],
                Modifier
                    .align(Alignment.TopCenter)
                    .offset(x = x, y = if (turn == 0f) 18.dp else 30.dp)
                    .rotate(turn)
                    .width(w)
                    .clip(RoundedCornerShape(16.dp))
                    .border(1.dp, p.line, RoundedCornerShape(16.dp)),
            )
        }
    }
    Spacer(Modifier.height(14.dp))
    BigCard("Make your own", "Colours, font, address bar, icon and more", onMake) {
        val line = p.accentInk
        Box(
            Modifier
                .align(Alignment.TopCenter)
                .padding(start = 26.dp, end = 26.dp, top = 30.dp)
                .fillMaxWidth()
                .height(58.dp)
                .drawBehind {
                    drawRoundRect(
                        line,
                        cornerRadius = CornerRadius(size.height / 2),
                        style = Stroke(2.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(7.dp.toPx(), 5.dp.toPx()))),
                    )
                },
        ) {
            Row(
                Modifier.padding(start = 9.dp, top = 9.dp).width(210.dp).height(40.dp).clip(RoundedCornerShape(20.dp)).background(p.line).padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Outlined.Lock, null, tint = p.text, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(9.dp))
                Text("Address", color = p.text, fontSize = 15.sp)
            }
            Box(
                Modifier.align(Alignment.CenterEnd).offset(x = (-10).dp, y = 8.dp).rotate(9f).size(50.dp).clip(RoundedCornerShape(16.dp)).background(p.accent),
                contentAlignment = Alignment.Center,
            ) { Icon(Icons.Outlined.FilterNone, null, tint = p.onAccent, modifier = Modifier.size(22.dp)) }
        }
        Row(Modifier.align(Alignment.TopCenter).padding(top = 110.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            listOf(Icons.Outlined.Add, Icons.Outlined.BookmarkBorder, Icons.Outlined.Translate, Icons.Outlined.MoreHoriz).forEach {
                Box(Modifier.size(50.dp).clip(RoundedCornerShape(16.dp)).background(p.line), contentAlignment = Alignment.Center) {
                    Icon(it, null, tint = p.text, modifier = Modifier.size(22.dp))
                }
            }
        }
    }
}

@Composable
private fun BigCard(title: String, sub: String, onClick: () -> Unit, picture: @Composable androidx.compose.foundation.layout.BoxScope.() -> Unit) {
    val p = LocalPalette.current
    Box(Modifier.padding(horizontal = 16.dp).fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(p.field)) {
        Column {
            Box(Modifier.fillMaxWidth().height(186.dp).clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)).background(p.card), content = picture)
            Row(Modifier.padding(horizontal = 20.dp, vertical = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(title, color = p.text, fontSize = 18.sp, fontWeight = FontWeight.Medium)
                    Spacer(Modifier.height(3.dp))
                    Text(sub, color = p.faint, fontSize = 14.sp, lineHeight = 19.sp)
                }
                Spacer(Modifier.width(12.dp))
                Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, null, tint = p.mute, modifier = Modifier.size(24.dp))
            }
        }
        // The whole card is one button; nothing in the pictures reacts.
        Box(Modifier.matchParentSize().clickable(onClick = onClick))
    }
}

/** Settings › Appearance › Community themes: tap one and the whole browser changes. */
@Composable
internal fun ThemesPage(ui: UiState) {
    val p = LocalPalette.current
    val now = AppTheme.current
    GroupTitle("Official")
    (listOf<ThemeSpec?>(null) + SonderThemes.all).chunked(2).forEach { line ->
        Row(
            Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, bottom = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            line.forEach { t ->
                val on = if (t == null) now == null else now?.id == t.id
                val shape = RoundedCornerShape(20.dp)
                Column(Modifier.weight(1f)) {
                    Box(Modifier.fillMaxWidth().clip(shape).border(if (on) 3.dp else 1.dp, if (on) p.accentInk else p.line, shape)) {
                        ThemePicture(ui, t, Modifier.fillMaxWidth().padding(if (on) 3.dp else 1.dp).clip(RoundedCornerShape(18.dp)))
                        if (on) {
                            Box(
                                Modifier.align(Alignment.TopEnd).padding(12.dp).size(28.dp).clip(CircleShape).background(p.accent),
                                contentAlignment = Alignment.Center,
                            ) { Icon(Icons.Outlined.Check, "In use", tint = p.onAccent, modifier = Modifier.size(18.dp)) }
                        }
                        Box(Modifier.matchParentSize().clickable { pick(ui, t) })
                    }
                    Text(
                        t?.name ?: "SonderWeb",
                        color = p.text,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(start = 4.dp, top = 10.dp),
                    )
                    Text(
                        "by " + (t?.author ?: SonderThemes.AUTHOR),
                        color = p.faint,
                        fontSize = 13.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(start = 4.dp, top = 1.dp),
                    )
                }
            }
            if (line.size == 1) Spacer(Modifier.weight(1f))
        }
    }
    Hint("Private tabs always keep their own look.")
}

/** On Make your own while a theme is on: why some choices don't show, and the way back. */
@Composable
internal fun ThemeInTheWay(ui: UiState) {
    val now = AppTheme.current ?: return
    val p = LocalPalette.current
    Row(
        Modifier
            .padding(start = 16.dp, end = 16.dp, top = 8.dp)
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(p.field)
            .padding(start = 20.dp, end = 8.dp, top = 12.dp, bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            "${now.name} is on. Its own colours, font and address bar are used instead of the ones here.",
            color = p.text,
            fontSize = 14.sp,
            lineHeight = 19.sp,
            modifier = Modifier.weight(1f),
        )
        Text(
            "Turn off",
            color = p.accentInk,
            fontSize = 15.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.clip(RoundedCornerShape(12.dp)).clickable { pick(ui, null) }.padding(horizontal = 12.dp, vertical = 10.dp),
        )
    }
}

/** The accent for text and thin lines on [Palette.bg] and [Palette.field]: a theme's accent can be
 *  too close to them to read, then it's the text's own colour. */
internal val Palette.accentInk: androidx.compose.ui.graphics.Color
    get() = if (com.verisonder.sonderweb.core.contrast(accent.argb(), field.argb()) >= 3.0) accent else text

private fun androidx.compose.ui.graphics.Color.argb(): Int =
    android.graphics.Color.argb(255, (red * 255).toInt(), (green * 255).toInt(), (blue * 255).toInt())

/**
 * The theme's real start page and bar, drawn small (null: SonderWeb's own look, as you've set it).
 * [modifier] gives it a width; the height follows.
 */
@Composable
private fun ThemePicture(ui: UiState, theme: ThemeSpec?, modifier: Modifier) {
    val prefs = Browser.prefs
    val palette = theme?.let { paletteOf(it) } ?: paletteFor(prefs.theme, prefs.pureBlack)
    BoxWithConstraints(modifier.aspectRatio(PHONE_W / PHONE_H)) {
        val scale = maxWidth.value / PHONE_W
        CompositionLocalProvider(
            LocalPalette provides palette,
            LocalTextStyle provides LocalTextStyle.current.copy(fontFamily = fontOf(theme)),
        ) {
            Scaled(scale) {
                Box(Modifier.fillMaxSize().background(palette.bg)) {
                    if (theme != null) {
                        ThemeStart(ui, null, theme, small = true)
                        var barPx by remember(theme.id) { mutableIntStateOf(0) }
                        val main = theme.mainStrip
                        Box(Modifier.align(theme.stripSpot(main)).onSizeChanged { barPx = it.height }) { ThemeStrip(ui, null, theme, main) }
                        ThemeStrips(ui, null, theme, bottomPx = if (main.edge == com.verisonder.sonderweb.core.Edge.BOTTOM) barPx else 0, away = { 0f }) { }
                    } else {
                        val tab = Browser.tabs.firstOrNull { !it.isPrivate }
                        if (tab != null) {
                            StartPage(ui, preview = tab, theme = null)
                            StartControls(ui, tab, Modifier.align(Alignment.BottomEnd).padding(14.dp))
                        }
                    }
                }
            }
        }
    }
}
