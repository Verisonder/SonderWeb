package com.verisonder.sonderweb.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.verisonder.sonderweb.core.BarItem
import com.verisonder.sonderweb.core.Fill
import com.verisonder.sonderweb.core.ResultStyle
import com.verisonder.sonderweb.core.SettingsStyle
import com.verisonder.sonderweb.core.Shade
import com.verisonder.sonderweb.core.ThemeSpec
import com.verisonder.sonderweb.core.searchColors

/** Parts of a theme that can't be shown for real in a picture, sketched in its colours and shapes.
 *  Full ones are for a picture as high as a phone. */

@Composable
internal fun BoxScope.SearchPicture(theme: ThemeSpec, dark: Boolean, full: Boolean = false) {
    val c = theme.searchColors(dark)
    val s = theme.surface
    val line = Color(c.line)
    val look = theme.search.results
    val round = RoundedCornerShape(s.corner.coerceAtMost(24).dp)
    Column(Modifier.matchParentSize().background(Color(c.bg)).padding(horizontal = 16.dp, vertical = 14.dp)) {
        Box(
            Modifier.fillMaxWidth().height(46.dp).surface(s.copy(shade = Shade.NONE, fill = Fill.SOLID, border = if (look == ResultStyle.CARDS) 0 else maxOf(1, s.border)), s.corner.coerceAtMost(23).dp, Color(c.field), line).padding(horizontal = 18.dp),
            contentAlignment = Alignment.CenterStart,
        ) { Text("sonder", color = Color(c.text), fontSize = 16.sp) }
        Row(Modifier.padding(vertical = 12.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            listOf("All", "Images", "Videos", "News").forEachIndexed { i, t -> Text(t, color = Color(if (i == 0) c.accent else c.mute), fontSize = 14.sp, fontWeight = FontWeight.Medium) }
        }
        val found = listOf("Sonder", "The meaning of sonder", "Everyone has a story", "Words like sonder", "Where the word comes from", "Sonder in a sentence")
        found.take(if (full) 6 else 3).forEachIndexed { i, t ->
            Column(
                Modifier
                    .padding(bottom = if (look == ResultStyle.LINES) 0.dp else 12.dp)
                    .fillMaxWidth()
                    .then(
                        when (look) {
                            ResultStyle.LINES -> Modifier
                            ResultStyle.CARDS -> Modifier.clip(round).background(Color(c.card))
                            ResultStyle.OUTLINES -> Modifier.padding(end = if (s.shade == Shade.HARD) HardDrop else 0.dp).surface(s.copy(border = maxOf(1, s.border), shade = if (s.shade == Shade.HARD) Shade.HARD else Shade.NONE, fill = Fill.SOLID), s.corner.dp, Color(c.card), line)
                        },
                    )
                    .padding(horizontal = if (look == ResultStyle.LINES) 0.dp else 16.dp, vertical = 12.dp),
            ) {
                Text("example.org", color = Color(c.mute), fontSize = 12.sp)
                Text(t, color = Color(if (i == 1) c.visited else c.title), fontSize = 17.sp, fontWeight = FontWeight.Medium)
                Text("A few words about what\u2019s on the page.", color = Color(c.text), fontSize = 14.sp)
            }
            if (look == ResultStyle.LINES) Box(Modifier.fillMaxWidth().height(1.dp).background(line))
        }
    }
}

@Composable
internal fun BoxScope.SettingsPicture(look: ThemeSpec, full: Boolean = false) {
    val p = LocalPalette.current
    val names = listOf("Appearance", "Start page", "Search", "Privacy", "Tabs", "Profiles", "Extensions", "Widget", "Default browser", "About").take(if (full) 10 else 6)
    val low = look.settings.low
    val corner = look.surface.corner.coerceAtMost(28).dp
    val flat = look.surface.copy(fill = Fill.SOLID)
    Column(Modifier.matchParentSize().background(p.bg).padding(16.dp)) {
        if (!low) Text("Settings", color = p.text, fontSize = 28.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(bottom = 12.dp))
        Column(Modifier.weight(1f).wrapContentHeight(if (low) Alignment.Bottom else Alignment.Top, unbounded = true)) {
            when (look.settings.style) {
                SettingsStyle.LIST -> Column(Modifier.fillMaxWidth().surface(flat, corner, p.field, p.line)) {
                    names.take(if (full) 10 else 5).forEach { Text(it, color = p.text, fontSize = 16.sp, modifier = Modifier.padding(horizontal = 18.dp, vertical = 13.dp)) }
                }
                SettingsStyle.TILES -> Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    names.chunked(look.settings.columns).forEach { row ->
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            row.forEach { Box(Modifier.weight(1f).height(80.dp).surface(flat, corner, p.field, p.line).padding(12.dp), contentAlignment = Alignment.BottomStart) { Text(it, color = p.text, fontSize = 13.sp, maxLines = 1) } }
                            repeat(look.settings.columns - row.size) { Spacer(Modifier.weight(1f)) }
                        }
                    }
                }
                SettingsStyle.WORDS -> names.take(if (full) 10 else 5).forEach { Text(it, color = p.text, fontSize = 25.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(vertical = 6.dp)) }
            }
        }
        if (low) {
            Row(Modifier.fillMaxWidth().padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(Modifier.size(54.dp).surface(flat, look.mainStrip.corner.dp, p.bar, p.line), contentAlignment = Alignment.Center) { Icon(stripIcon(BarItem.BACK, look.icons, stop = false), null, tint = p.text, modifier = Modifier.size(22.dp)) }
                Box(Modifier.weight(1f).height(54.dp).surface(flat, look.mainStrip.corner.dp, p.bar, p.line).padding(horizontal = 20.dp), contentAlignment = Alignment.CenterStart) { Text("Settings", color = p.text, fontSize = 16.sp) }
            }
        }
    }
}

@Composable
internal fun BoxScope.WidgetPicture(look: ThemeSpec) {
    val p = LocalPalette.current
    val c = look.colors
    val back = Color(if (c.widget != 0) c.widget else c.bar)
    // On a home screen in the middle of the greys, so any colour can be seen.
    Box(Modifier.matchParentSize().background(Color(0xFF6E7278)), contentAlignment = Alignment.Center) {
        Row(Modifier.padding(horizontal = 24.dp).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            Row(
                Modifier.weight(1f).height(56.dp).surface(look.surface.copy(fill = Fill.SOLID), look.mainStrip.corner.dp, back, p.line).padding(horizontal = 18.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                MarkLines(26, p.text)
                Spacer(Modifier.width(12.dp))
                Text("Search", color = p.text, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            }
            Box(Modifier.size(56.dp).surface(look.surface.copy(fill = Fill.SOLID), look.mainStrip.corner.dp, back, p.line), contentAlignment = Alignment.Center) {
                Icon(stripIcon(BarItem.SEARCH, look.icons, stop = false), null, tint = p.text, modifier = Modifier.size(22.dp))
            }
        }
    }
}
