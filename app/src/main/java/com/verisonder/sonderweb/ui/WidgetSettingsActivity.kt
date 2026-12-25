package com.verisonder.sonderweb.ui

import android.app.Activity
import android.appwidget.AppWidgetManager
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.widget.FrameLayout
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.zIndex
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.verisonder.sonderweb.data.Prefs

/** The search widget's settings: opens when the widget is added, and when it is reconfigured. */
class WidgetSettingsActivity : ComponentActivity() {

    private var widgetId = AppWidgetManager.INVALID_APPWIDGET_ID

    // Opened from Settings: every search widget on the home screen takes the new look.
    private var allIds = IntArray(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        widgetId = intent?.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
            ?: AppWidgetManager.INVALID_APPWIDGET_ID
        if (widgetId == AppWidgetManager.INVALID_APPWIDGET_ID) {
            finish()
            return
        }
        allIds = intent?.getIntArrayExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS) ?: intArrayOf(widgetId)
        // Leaving without saving: nothing changes (a widget being added isn't added).
        setResult(Activity.RESULT_CANCELED, result())
        val start = WidgetLook.load(this, widgetId)
        val theme = Prefs(this).theme
        val pureBlack = Prefs(this).pureBlack
        setContent {
            SonderTheme(paletteFor(theme, pureBlack)) {
                WidgetSettings(start, onCancel = { finish() }, onSave = ::save)
            }
        }
    }

    private fun result() = Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId)

    private fun save(look: WidgetLook) {
        (allIds + widgetId).distinct().forEach {
            WidgetLook.save(this, it, look)
            SearchWidget.update(this, it)
        }
        // Icons you picked and then replaced or removed: thrown away.
        val used = (SearchWidget.placed(this).toList() + widgetId).distinct()
            .flatMap { WidgetLook.load(this, it).apps }.mapNotNull { it.icon }.toSet()
        WidgetIcons.cleanUp(this, used)
        setResult(Activity.RESULT_OK, result())
        finish()
    }
}

/** Which colour the colour dialog is choosing. */
private enum class ColorTarget(val title: String) { Background("Background colour"), Text("Text colour"), Icons("Icon colour") }

@Composable
private fun WidgetSettings(start: WidgetLook, onCancel: () -> Unit, onSave: (WidgetLook) -> Unit) {
    val p = LocalPalette.current
    var look by remember { mutableStateOf(start) }
    var picking by remember { mutableStateOf<ColorTarget?>(null) }
    val ctx = LocalContext.current
    // Your apps: adding one, and choosing the icon of the one at an index (and from which pack).
    var addingApp by remember { mutableStateOf(false) }
    var iconFor by remember { mutableStateOf<Int?>(null) }
    var packFor by remember { mutableStateOf<Pair<Int, IconPack>?>(null) }
    var pictureFor by remember { mutableStateOf<Int?>(null) }
    var optionsFor by remember { mutableStateOf<Int?>(null) }
    // Dragging an app's row: which one, how far, and how tall a row is (with the gap between rows).
    var dragging by remember { mutableStateOf(-1) }
    var dragY by remember { mutableFloatStateOf(0f) }
    val gapPx = with(LocalDensity.current) { 2.dp.toPx() }
    var rowPx by remember { mutableFloatStateOf(200f) }
    fun setIcon(index: Int, path: String?) {
        look = look.copy(apps = look.apps.mapIndexed { i, a -> if (i == index) a.copy(icon = path, frames = 1, interval = 0, seq = null) else a })
    }
    val choosePicture = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        val i = pictureFor
        pictureFor = null
        if (uri != null && i != null) {
            // An animation (GIF, animated WebP or animated PNG) plays; anything else is a still icon.
            val anim = AnimatedIcons.read(ctx, uri)
            if (anim != null) {
                WidgetIcons.keep(ctx, anim.strip)?.let { path ->
                    look = look.copy(
                        apps = look.apps.mapIndexed { n, a ->
                            if (n == i) a.copy(icon = path, frames = anim.count, interval = anim.tick, seq = anim.seq) else a
                        },
                    )
                }
            } else {
                WidgetIcons.fromPicture(ctx, uri)?.let { WidgetIcons.keep(ctx, it) }?.let { setIcon(i, it) }
            }
        }
    }
    BackHandler(onBack = onCancel)

    Column(Modifier.fillMaxSize().background(p.bg).statusBarsPadding()) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButtonSmall(Icons.AutoMirrored.Outlined.ArrowBack, "Back", size = 48, onClick = onCancel)
            Spacer(Modifier.width(8.dp))
            Text("Search widget", color = p.text, fontSize = 22.sp, fontWeight = FontWeight.Medium)
        }

        // The widget itself, drawn exactly as the home screen will draw it.
        Box(
            Modifier
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(if (p.dark) Color(0xFF5A5A5A) else Color(0xFFB8BCC2))
                .padding(horizontal = 16.dp, vertical = 20.dp),
        ) {
            AndroidView(
                factory = { FrameLayout(it) },
                update = { frame ->
                    frame.removeAllViews()
                    frame.addView(SearchWidget.views(frame.context, look, clickable = false).apply(frame.context, frame))
                },
                modifier = Modifier.fillMaxWidth().height(64.dp),
            )
        }

        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(bottom = 16.dp)) {
            GroupTitle("Theme")
            Group {
                // The theme it has, or the one the browser has, first.
                val skin = remember { start.skin ?: com.verisonder.sonderweb.data.AppTheme.widget(ctx) }
                if (skin != null) Choice(skin.name, look.skin != null, "As the theme draws it") { look = look.copy(skin = skin) }
                fun on(theme: Int) = look.skin == null && look.theme == theme
                Choice("Dark", on(WidgetLook.DARK)) { look = look.copy(theme = WidgetLook.DARK, skin = null) }
                Choice("Light", on(WidgetLook.LIGHT)) { look = look.copy(theme = WidgetLook.LIGHT, skin = null) }
                Choice("Follow phone", on(WidgetLook.FOLLOW), "Light or dark with the phone") {
                    look = look.copy(theme = WidgetLook.FOLLOW, skin = null)
                }
                if (Build.VERSION.SDK_INT >= 31) {
                    Choice("Material adaptive", on(WidgetLook.ADAPTIVE), "Colours from your wallpaper") {
                        look = look.copy(theme = WidgetLook.ADAPTIVE, skin = null)
                    }
                }
            }

            GroupTitle("Icons")
            Group {
                if (look.skin == null) Toggle("Monochrome icons", "One colour, matching the theme (off: the blue logo)", look.mono) { look = look.copy(mono = it) }
                Toggle("Logo", "Show the SonderWeb logo", look.logo) { look = look.copy(logo = it) }
                if (look.logo) {
                    Choice("Full logo", !look.arcs, "The sphere with its three arcs") { look = look.copy(arcs = false) }
                    Choice("Arcs only", look.arcs, "Just the three arcs") { look = look.copy(arcs = true) }
                }
                // The buttons live in the Apps list (to place and order them); these show or hide them.
                for ((kind, title, sub) in listOf(
                    Triple(WidgetApp.VOICE, "Voice search", "Show the microphone"),
                    Triple(WidgetApp.IMAGE, "Search with a picture", "Show the picture button"),
                )) {
                    Toggle(title, sub, look.apps.any { it.pkg == kind }) { on ->
                        look = look.copy(
                            apps = if (on) look.apps + WidgetApp.button(kind) else look.apps.filter { it.pkg != kind },
                        )
                    }
                }
            }

            GroupTitle("Apps and buttons")
            Group {
                look.apps.forEachIndexed { i, app ->
                    key(app.pkg + "/" + app.cls) {
                        val index by rememberUpdatedState(i)
                        val dragged = dragging == i
                        WidgetAppRow(
                            app,
                            look.appSize,
                            handle = Modifier.pointerInput(Unit) {
                                detectDragGestures(
                                    onDragStart = {
                                        dragging = index
                                        dragY = 0f
                                    },
                                    onDragEnd = { dragging = -1 },
                                    onDragCancel = { dragging = -1 },
                                ) { change, amount ->
                                    change.consume()
                                    dragY += amount.y
                                    val at = dragging
                                    // Past half a row: it swaps places with its neighbour.
                                    if (dragY > rowPx / 2 && at in 0 until look.apps.size - 1) {
                                        look = look.copy(apps = look.apps.toMutableList().apply { add(at + 1, removeAt(at)) })
                                        dragging = at + 1
                                        dragY -= rowPx
                                    } else if (dragY < -rowPx / 2 && at > 0) {
                                        look = look.copy(apps = look.apps.toMutableList().apply { add(at - 1, removeAt(at)) })
                                        dragging = at - 1
                                        dragY += rowPx
                                    }
                                }
                            },
                            onClick = { optionsFor = i },
                            onRemove = { look = look.copy(apps = look.apps.filterIndexed { j, _ -> j != i }) },
                            modifier = Modifier
                                .onSizeChanged { rowPx = it.height + gapPx }
                                .zIndex(if (dragged) 1f else 0f)
                                .graphicsLayer {
                                    translationY = if (dragged) dragY else 0f
                                    shadowElevation = if (dragged) 8f else 0f
                                },
                        )
                    }
                }
                if (look.apps.count { !it.isButton } < WidgetApp.MAX) AddWidgetAppRow { addingApp = true }
                if (look.apps.any { !it.isButton }) WidgetAppSizeRow(look.appSize) { look = look.copy(appSize = it) }
            }
            Hint(
                "Up to ${WidgetApp.MAX} apps, with the microphone and picture button among them. Drag the handle " +
                    "to change the order; tap one for its side (and, for an app, its icon: an icon pack, a picture, " +
                    "a GIF, WebP or animated PNG, and its size).",
            )

            GroupTitle("Display")
            Group {
                Toggle("Search label", "Show \"Search\" in the widget", look.label) { look = look.copy(label = it) }
                if (look.skin == null) Toggle("Drop shadow", null, look.shadow) { look = look.copy(shadow = it) }
            }

            // A theme brings its own.
            if (look.skin == null) {
                GroupTitle("Colours")
                Group {
                    ColorRow("Background colour", look.bg) { picking = ColorTarget.Background }
                    ColorRow("Text colour", look.text) { picking = ColorTarget.Text }
                    ColorRow("Icon colour", look.tint) { picking = ColorTarget.Icons }
                }
                Hint("A colour you choose here is used whatever the theme. \"Theme\" goes back to the theme's own.")
            }
        }

        // Cancel and Save, kept above the gesture bar.
        Row(
            Modifier
                .fillMaxWidth()
                .background(p.bg)
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                Modifier
                    .weight(1f)
                    .height(52.dp)
                    .clip(CircleShape)
                    .border(1.dp, p.line, CircleShape)
                    .clickable(onClick = onCancel),
                contentAlignment = Alignment.Center,
            ) { Text("Cancel", color = p.text, fontSize = 16.sp, fontWeight = FontWeight.Medium) }
            Box(
                Modifier
                    .weight(1f)
                    .height(52.dp)
                    .clip(CircleShape)
                    .background(p.accent)
                    .clickable { onSave(look) },
                contentAlignment = Alignment.Center,
            ) { Text("Save widget", color = p.onAccent, fontSize = 16.sp, fontWeight = FontWeight.Medium) }
        }
    }

    if (addingApp) {
        AppPickerDialog(onDismiss = { addingApp = false }) { app ->
            addingApp = false
            val already = look.apps.any { it.pkg == app.pkg && it.cls == app.cls }
            if (look.apps.count { !it.isButton } < WidgetApp.MAX && !already) {
                // New apps go before the buttons on the right, where apps have always gone.
                val firstButton = look.apps.indexOfFirst { it.isButton && !it.left }
                val at = if (firstButton < 0) look.apps.size else firstButton
                look = look.copy(apps = look.apps.toMutableList().apply { add(at, WidgetApp(app.pkg, app.cls)) })
            }
        }
    }
    optionsFor?.let { i ->
        look.apps.getOrNull(i)?.let { app ->
            WidgetAppOptionsDialog(
                app,
                look.appSize,
                onDismiss = { optionsFor = null },
                onIcon = {
                    optionsFor = null
                    iconFor = i
                },
                onChange = { changed -> look = look.copy(apps = look.apps.mapIndexed { n, a -> if (n == i) changed else a }) },
            )
        }
    }
    iconFor?.let { i ->
        IconSourceDialog(
            onDismiss = { iconFor = null },
            onOwn = {
                iconFor = null
                setIcon(i, null)
            },
            onPack = { pack ->
                iconFor = null
                packFor = i to pack
            },
            onPicture = {
                iconFor = null
                pictureFor = i
                runCatching {
                    choosePicture.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                }.onFailure { pictureFor = null }
            },
        )
    }
    packFor?.let { (i, pack) ->
        look.apps.getOrNull(i)?.let { app ->
            PackIconsDialog(pack, app, onDismiss = { packFor = null }) { d ->
                packFor = null
                WidgetIcons.keep(ctx, WidgetIcons.toBitmap(d))?.let { setIcon(i, it) }
            }
        }
    }

    picking?.let { target ->
        val current = when (target) {
            ColorTarget.Background -> look.bg
            ColorTarget.Text -> look.text
            ColorTarget.Icons -> look.tint
        }
        ColorDialog(target.title, current, alpha = target == ColorTarget.Background, onDismiss = { picking = null }) { chosen ->
            look = when (target) {
                ColorTarget.Background -> look.copy(bg = chosen)
                ColorTarget.Text -> look.copy(text = chosen)
                ColorTarget.Icons -> look.copy(tint = chosen)
            }
            picking = null
        }
    }
}

/** A colour setting: its name, and the colour (or "Theme" when it follows the theme). */
@Composable
private fun ColorRow(title: String, color: Int?, onClick: () -> Unit) {
    val p = LocalPalette.current
    Row(
        Modifier
            .fillMaxWidth()
            .background(p.field)
            .clickable(onClick = onClick)
            .heightIn(min = 56.dp)
            .padding(horizontal = 20.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, color = p.text, fontSize = 16.sp)
            Text(color?.let { hex(it) } ?: "Theme", color = p.faint, fontSize = 13.sp)
        }
        if (color != null) {
            Box(
                Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .border(1.dp, p.line, CircleShape)
                    .background(Color(color)),
            )
        }
    }
}

private fun hex(c: Int): String =
    if (c ushr 24 == 0xFF) "#%06X".format(c and 0xFFFFFF) else "#%08X".format(c)

private fun parseHex(text: String): Int? {
    val t = text.trim().removePrefix("#")
    if (!t.matches(Regex("[0-9a-fA-F]{6}|[0-9a-fA-F]{8}"))) return null
    val v = t.toLong(16).toInt()
    return if (t.length == 6) v or 0xFF000000.toInt() else v
}

private val SWATCHES = listOf(
    0xFF1C1C1C, 0xFF000000, 0xFF303134, 0xFF5F6368, 0xFFDEDEDE, 0xFFF1F3F4, 0xFFFFFFFF,
    0xFFCB1A21, 0xFFE8710A, 0xFFF9AB00, 0xFF1E8E3E, 0xFF12B5CB, 0xFF1A73E8, 0xFF8AB4F8,
    0xFF9334E6, 0xFFD01884,
).map { it.toInt() }

/** Swatches and a hex field. [alpha]: see-through colours too (#AARRGGBB, and a half-clear swatch). */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ColorDialog(title: String, current: Int?, alpha: Boolean, onDismiss: () -> Unit, onChosen: (Int?) -> Unit) {
    val p = LocalPalette.current
    var text by remember { mutableStateOf(current?.let { hex(it) } ?: "") }
    val parsed = parseHex(text)
    val swatches = if (alpha) SWATCHES + listOf(0x991C1C1C.toInt(), 0x99FFFFFF.toInt(), 0x00000000) else SWATCHES
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = p.card,
        title = { Text(title, color = p.text) },
        text = {
            Column {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    swatches.forEach { c -> Swatch(Color(c), parsed == c, null) { text = hex(c) } }
                }
                Spacer(Modifier.height(16.dp))
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it.take(9) },
                    singleLine = true,
                    placeholder = { Text(if (alpha) "#RRGGBB or #AARRGGBB" else "#RRGGBB", color = p.faint) },
                    isError = text.isNotBlank() && parsed == null,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = p.text,
                        unfocusedTextColor = p.text,
                        focusedBorderColor = p.accent,
                        unfocusedBorderColor = p.line,
                        cursorColor = p.accent,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            TextButton(enabled = parsed != null, onClick = {
                onChosen(parsed?.let { if (alpha) it else it or 0xFF000000.toInt() })
            }) { Text("Done", color = if (parsed != null) p.accent else p.faint) }
        },
        dismissButton = {
            Row {
                TextButton(onClick = { onChosen(null) }) { Text("Theme", color = p.accent) }
                TextButton(onClick = onDismiss) { Text("Cancel", color = p.mute) }
            }
        },
    )
}
