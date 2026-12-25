package com.verisonder.sonderweb.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.verisonder.sonderweb.browser.Browser
import com.verisonder.sonderweb.browser.Tab
import com.verisonder.sonderweb.core.BarItem
import com.verisonder.sonderweb.core.Shade
import com.verisonder.sonderweb.core.TabsStyle
import com.verisonder.sonderweb.core.ThemeSpec
import com.verisonder.sonderweb.core.UrlText

/** The tab list as a theme lays it out. [before]: the rows for inactive tabs and other devices. */
@Composable
internal fun ThemeTabs(
    ui: UiState,
    look: ThemeSpec,
    list: List<Tab>,
    grid: LazyGridState,
    accent: Color,
    privateMode: Boolean,
    onPrivate: (Boolean) -> Unit,
    before: LazyGridScope.() -> Unit,
) {
    val p = LocalPalette.current
    val t = look.tabs
    val hard = look.surface.shade == Shade.HARD
    val gap = if (hard) 16.dp else 12.dp
    val bar = t.buttons.filter { it in TabButtons }
    Column(Modifier.fillMaxSize()) {
        // Without its own buttons for it, the theme gets the usual Tabs · Private and Done.
        if (BarItem.PRIVATE !in bar) {
            Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Segmented(
                    listOf(
                        "Tabs · " + Browser.tabs.count { !it.isPrivate && !it.isBlank },
                        "Private · " + Browser.tabs.count { it.isPrivate && !it.isBlank },
                    ),
                    if (privateMode) 1 else 0,
                    accent,
                ) { onPrivate(it == 1) }
                Spacer(Modifier.weight(1f))
                Text(
                    "Done",
                    color = p.text,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    modifier = Modifier.clip(RoundedCornerShape(12.dp)).clickable { leaveTabs(ui, privateMode) }.padding(horizontal = 14.dp, vertical = 10.dp),
                )
            }
        }
        Box(Modifier.weight(1f)) {
            if (list.isEmpty()) {
                Text(if (privateMode) "No private tabs" else "No tabs", color = p.mute, fontSize = 15.sp, modifier = Modifier.align(Alignment.Center))
            }
            LazyVerticalGrid(
                state = grid,
                columns = GridCells.Fixed(if (t.style == TabsStyle.GRID) t.columns else 1),
                contentPadding = PaddingValues(16.dp),
                horizontalArrangement = Arrangement.spacedBy(gap),
                verticalArrangement = Arrangement.spacedBy(if (t.style == TabsStyle.STACK) 0.dp else gap, if (t.fromBottom) Alignment.Bottom else Alignment.Top),
                modifier = Modifier.fillMaxSize(),
            ) {
                before()
                itemsIndexed(list, key = { _, tab -> tab.id }) { i, tab ->
                    val open = {
                        Browser.select(tab)
                        ui.panel = Panel.None
                    }
                    val on = tab === Browser.current
                    SwipeToClose(tab, Modifier.animateItem(), overflows = t.style == TabsStyle.STACK || hard) {
                        when (t.style) {
                            TabsStyle.GRID -> Card(tab, look, on, accent, open)
                            TabsStyle.LIST -> Line(tab, look, on, accent, open)
                            TabsStyle.STACK -> Stacked(tab, look, on, accent, last = i == list.lastIndex, first = i == 0, open)
                        }
                    }
                }
            }
            // Locked: the private tabs' titles stay hidden too.
            if (privateMode && Browser.privateLocked && list.isNotEmpty()) PrivateLock(onLeave = null)
        }
        if (bar.isEmpty()) Foot(ui, look, list, accent, privateMode) else Buttons(ui, look, bar, accent, privateMode, onPrivate)
    }
}

/** The buttons that mean something under the tab list. */
internal val TabButtons = setOf(BarItem.NEW_TAB, BarItem.HISTORY, BarItem.BOOKMARKS, BarItem.PRIVATE, BarItem.TABS, BarItem.MENU, BarItem.BACK)

private fun titleOf(tab: Tab): String = tab.title.ifBlank { UrlText.host(tab.pendingUrl ?: tab.url).ifEmpty { tab.displayTitle } }

/** What's on [c], dark or light, whichever reads better. */
private fun inkOn(c: Color): Color = if (c.luminance() > 0.35f) Color(0xFF15171A) else Color.White

@Composable
private fun Picture(tab: Tab, modifier: Modifier) {
    val p = LocalPalette.current
    val shot = tab.thumbnail
    if (shot != null) {
        Image(shot, null, contentScale = ContentScale.Crop, alignment = Alignment.TopCenter, modifier = modifier)
    } else {
        Box(modifier.background(p.bg), contentAlignment = Alignment.Center) {
            Text(UrlText.host(tab.url).firstOrNull()?.uppercase() ?: "•", color = p.mute, fontSize = 28.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun Cross(tab: Tab, look: ThemeSpec, tint: Color, modifier: Modifier) {
    Box(modifier.clickable { Browser.closeByUser(listOf(tab)) }, contentAlignment = Alignment.Center) {
        Icon(stripIcon(BarItem.RELOAD, look.icons, stop = true), "Close tab", tint = tint, modifier = Modifier.size(18.dp))
    }
}

/** A card: the page's picture with its name under it; the tab you're on is lit. */
@Composable
private fun Card(tab: Tab, look: ThemeSpec, on: Boolean, accent: Color, onClick: () -> Unit) {
    val p = LocalPalette.current
    val back = if (on) accent else p.card
    Column(
        Modifier
            .fillMaxWidth()
            .surface(look.surface.copy(border = maxOf(look.surface.border, 1)), look.surface.corner.dp, back, if (on) accent else p.line)
            .clickable(onClick = onClick),
    ) {
        Box(Modifier.fillMaxWidth().height(if (look.tabs.columns == 3) 130.dp else 184.dp).padding(2.dp).clip(RoundedCornerShape((look.surface.corner - 2).coerceAtLeast(0).dp))) {
            Picture(tab, Modifier.fillMaxSize())
            // As far from the side as from the top of the corner it's in.
            Cross(tab, look, Color.White, Modifier.align(Alignment.TopEnd).padding((look.surface.corner - 18).coerceIn(8, 14).dp).size(32.dp).clip(RoundedCornerShape(16.dp)).background(Color(0xB3101214)))
        }
        Text(
            titleOf(tab),
            color = if (on) inkOn(accent) else p.text,
            fontSize = 14.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
        )
    }
}

/** A long row: picture, name and site, and its × in a box of its own. */
@Composable
private fun Line(tab: Tab, look: ThemeSpec, on: Boolean, accent: Color, onClick: () -> Unit) {
    val p = LocalPalette.current
    val side = look.surface.border.dp
    val back = if (on) accent else p.card
    val ink = if (on) inkOn(accent) else p.text
    Row(
        Modifier
            .fillMaxWidth()
            .height(88.dp)
            .surface(look.surface, look.surface.corner.dp, back, p.line)
            .clickable(onClick = onClick),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Picture(tab, Modifier.width(84.dp).fillMaxHeight().padding(start = side, top = side, bottom = side))
        if (side > 0.dp) Box(Modifier.width(side).fillMaxHeight().background(p.line))
        Column(Modifier.weight(1f).padding(horizontal = 14.dp)) {
            Text(titleOf(tab), color = ink, fontSize = 17.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(UrlText.host(tab.pendingUrl ?: tab.url), color = ink, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        if (side > 0.dp) Box(Modifier.width(side).fillMaxHeight().background(p.line))
        Cross(tab, look, if (side > 0.dp) p.text else ink, Modifier.width(52.dp).fillMaxHeight().padding(end = side, top = side, bottom = side).then(if (side > 0.dp) Modifier.background(p.bar) else Modifier))
    }
}

/** Cards laid over each other, each in the colour of its page; the last one shows its page. */
@Composable
private fun Stacked(tab: Tab, look: ThemeSpec, on: Boolean, accent: Color, last: Boolean, first: Boolean, onClick: () -> Unit) {
    // The page's own colour; plain white and black pages get one from their name, to tell them apart.
    val page = tab.edgeTop?.let { Color(it) }
    val back = remember(page, tab.url) {
        val l = page?.luminance() ?: 1f
        if (page == null || l > 0.8f || l < 0.03f) {
            val h = UrlText.host(tab.url).hashCode()
            Color.hsl((((h % 360) + 360) % 360).toFloat(), 0.55f, 0.48f)
        } else {
            page
        }
    }
    val ink = inkOn(back)
    val shape = RoundedCornerShape(look.surface.corner.dp)
    val full = 320.dp
    // Its place is only the part you see; the card itself runs on under the next one.
    Box(Modifier.fillMaxWidth().height(if (last) full else 92.dp).padding(top = if (first) 0.dp else 2.dp), contentAlignment = Alignment.TopCenter) {
        Column(
            Modifier
                .align(Alignment.TopCenter)
                .then(if (last) Modifier.fillMaxSize() else Modifier.wrapContentHeight(Alignment.Top, unbounded = true).height(150.dp).fillMaxWidth())
                .surface(look.surface, look.surface.corner.dp, back, back)
                .then(if (on) Modifier.border(3.dp, accent, shape) else Modifier)
                .clickable(onClick = onClick),
        ) {
            Row(Modifier.fillMaxWidth().height(68.dp).padding(start = 20.dp, end = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(titleOf(tab), color = ink, fontSize = 21.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                Cross(tab, look, ink, Modifier.size(44.dp).clip(RoundedCornerShape(22.dp)))
            }
            if (last) Picture(tab, Modifier.fillMaxWidth().weight(1f))
        }
    }
}

/** The tab list in a picture of a theme: made-up pages, the theme's own buttons. */
@Composable
internal fun BoxScope.TabsPicture(ui: UiState, look: ThemeSpec, full: Boolean = false) {
    val p = LocalPalette.current
    val t = look.tabs
    val names = listOf("News", "Weather", "Recipes", "Music", "Maps", "Travel")
    val columns = if (t.style == TabsStyle.GRID) t.columns else 1
    val gap = if (look.surface.shade == Shade.HARD) 16.dp else 12.dp
    Column(Modifier.matchParentSize().background(p.bg)) {
        Column(
            Modifier.weight(1f).fillMaxWidth().clipToBounds().wrapContentHeight(if (t.fromBottom) Alignment.Bottom else Alignment.Top, unbounded = true).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(if (t.style == TabsStyle.STACK) (-18).dp else gap),
        ) {
            names.take(if (full) 6 else if (columns == 1) 4 else columns * 2).chunked(columns).forEachIndexed { r, row ->
                Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
                    row.forEachIndexed { i, n ->
                        val on = r == 0 && i == 0
                        val back = if (t.style == TabsStyle.STACK) Color.hsl((r * 95 + 12) % 360f, 0.5f, 0.46f) else if (on) p.accent else p.card
                        val ink = if (on || t.style == TabsStyle.STACK) inkOn(back) else p.text
                        Column(
                            Modifier.weight(1f).height(if (t.style == TabsStyle.GRID) (if (columns == 3) 110.dp else 130.dp) else 76.dp)
                                .surface(look.surface.copy(border = maxOf(look.surface.border, if (t.style == TabsStyle.GRID) 1 else 0)), look.surface.corner.dp, back, p.line),
                        ) {
                            if (t.style == TabsStyle.GRID) Box(Modifier.weight(1f).fillMaxWidth().padding(2.dp).clip(RoundedCornerShape((look.surface.corner - 2).coerceAtLeast(0).dp)).background(p.bg))
                            Text(n, color = ink, fontSize = if (t.style == TabsStyle.GRID) 14.sp else 18.sp, fontWeight = if (t.style == TabsStyle.GRID) null else FontWeight.Bold, maxLines = 1, modifier = Modifier.padding(horizontal = 16.dp, vertical = if (t.style == TabsStyle.GRID) 8.dp else 16.dp))
                        }
                    }
                    repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
        val bar = t.buttons.filter { it in TabButtons }
        if (bar.isEmpty()) Foot(ui, look, emptyList(), p.accent, false) else Buttons(ui, look, bar, p.accent, false) { }
    }
}

/** Close all and New tab, in the theme's shapes. */
@Composable
private fun Foot(ui: UiState, look: ThemeSpec, list: List<Tab>, accent: Color, privateMode: Boolean) {
    val p = LocalPalette.current
    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(
            "Close all",
            color = if (list.isEmpty()) p.mute else p.text,
            fontSize = 16.sp,
            modifier = Modifier
                .clip(RoundedCornerShape(12.dp))
                .clickable(enabled = list.isNotEmpty()) { closeAll(privateMode) }
                .padding(horizontal = 10.dp, vertical = 10.dp),
        )
        Spacer(Modifier.weight(1f))
        Row(
            Modifier
                .height(50.dp)
                .surface(look.surface, look.surface.corner.coerceAtMost(25).dp, accent, p.line)
                .clickable { newTab(ui, privateMode) }
                .padding(horizontal = 20.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(stripIcon(BarItem.NEW_TAB, look.icons, stop = false), null, tint = inkOn(accent), modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
            Text(if (privateMode) "Private tab" else "New tab", color = inkOn(accent), fontSize = 16.sp, fontWeight = FontWeight.Bold)
        }
    }
}

private fun closeAll(privateMode: Boolean) = Browser.closeByUser(Browser.tabs.filter { it.isPrivate == privateMode })

private fun newTab(ui: UiState, privateMode: Boolean) {
    Browser.newTab(null, isPrivate = privateMode)
    ui.panel = Panel.None
}

/** The theme's own row under the tabs. New tab stands apart when it comes first. */
@Composable
private fun Buttons(ui: UiState, look: ThemeSpec, bar: List<BarItem>, accent: Color, privateMode: Boolean, onPrivate: (Boolean) -> Unit) {
    val p = LocalPalette.current
    val s = look.mainStrip
    val apart = bar.first() == BarItem.NEW_TAB && bar.size > 1
    Row(
        Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (apart) {
            Box(
                Modifier.size(s.height.dp).surface(look.surface, s.corner.dp, p.bar, p.line).clickable { newTab(ui, privateMode) },
                contentAlignment = Alignment.Center,
            ) {
                Icon(stripIcon(BarItem.NEW_TAB, look.icons, stop = false), "New tab", tint = p.text, modifier = Modifier.size(24.dp))
            }
        }
        Row(
            Modifier.weight(1f).height(s.height.dp).surface(look.surface, s.corner.dp, p.bar, p.line).padding(horizontal = ((s.height - KEY) / 2).dp),
            // The first and last as far from the ends as from the top: a lit one sits evenly in its corner.
            horizontalArrangement = if (bar.size > 2) Arrangement.SpaceBetween else Arrangement.SpaceAround,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            (if (apart) bar.drop(1) else bar).forEach { TabsButton(it, ui, look, (s.corner - (s.height - KEY) / 2).coerceIn(0, KEY / 2), accent, privateMode, onPrivate) }
        }
    }
}

/** How big a button under the tab list is, in dp. */
private const val KEY = 44

@Composable
private fun TabsButton(item: BarItem, ui: UiState, look: ThemeSpec, corner: Int, accent: Color, privateMode: Boolean, onPrivate: (Boolean) -> Unit) {
    val p = LocalPalette.current
    var menu by remember { mutableStateOf(false) }
    // Which list you're looking at is lit.
    val lit = (item == BarItem.TABS && !privateMode) || (item == BarItem.PRIVATE && privateMode)
    val ink = if (lit) inkOn(accent) else p.text
    Box(contentAlignment = Alignment.Center) {
        Box(
            Modifier
                .size(KEY.dp)
                .clip(RoundedCornerShape(corner.dp))
                .background(if (lit) accent else Color.Transparent)
                .clickable {
                    when (item) {
                        BarItem.NEW_TAB -> newTab(ui, privateMode)
                        BarItem.HISTORY -> ui.panel = Panel.History
                        BarItem.BOOKMARKS -> ui.panel = Panel.Bookmarks
                        BarItem.PRIVATE -> onPrivate(true)
                        // From the private list: your tabs. On them already: back to the page.
                        BarItem.TABS -> if (privateMode) onPrivate(false) else leaveTabs(ui, privateMode = false)
                        BarItem.MENU -> menu = true
                        else -> ui.panel = Panel.None
                    }
                },
            contentAlignment = Alignment.Center,
        ) {
            if (item == BarItem.TABS) {
                val n = Browser.tabs.count { !it.isPrivate && !it.isBlank }
                Text(if (n > 99) ":D" else "$n", color = ink, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            } else {
                Icon(stripIcon(item, look.icons, stop = false), item.name.lowercase(), tint = ink, modifier = Modifier.size(24.dp))
            }
        }
        if (item == BarItem.MENU) {
            DropdownMenu(menu, { menu = false }, shape = RoundedCornerShape(look.surface.corner.coerceAtMost(24).dp), containerColor = p.card) {
                DropdownMenuItem(
                    text = { Text(if (privateMode) "Close all private tabs" else "Close all tabs", color = p.text, fontSize = 16.sp) },
                    onClick = {
                        menu = false
                        closeAll(privateMode)
                    },
                )
                DropdownMenuItem(
                    text = { Text("Settings", color = p.text, fontSize = 16.sp) },
                    onClick = {
                        menu = false
                        ui.panel = Panel.Settings
                    },
                )
            }
        }
    }
}
