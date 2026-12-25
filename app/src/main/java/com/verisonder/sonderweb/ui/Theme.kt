package com.verisonder.sonderweb.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import com.verisonder.sonderweb.R
import com.verisonder.sonderweb.core.ThemeFont
import com.verisonder.sonderweb.core.ThemePart
import com.verisonder.sonderweb.core.ThemeSpec
import com.verisonder.sonderweb.data.AppTheme

/**
 * Plain browser colours, close to Chromium's: grey toolbar, a rounded grey address field, one blue.
 * The app ships its own font (Inter) so it looks the same whatever font the phone uses; Settings ›
 * Appearance › Font can switch its screens to the phone's font instead.
 */
@Immutable
data class Palette(
    val dark: Boolean,
    val bg: Color,
    val bar: Color,
    val field: Color,
    val card: Color,
    val line: Color,
    val text: Color,
    val mute: Color,
    val faint: Color,
    val accent: Color,
    val privateAccent: Color,
    val danger: Color,
)

val DarkPalette = Palette(
    dark = true,
    bg = Color(0xFF202124),
    bar = Color(0xFF202124),
    field = Color(0xFF303134),
    card = Color(0xFF292A2D),
    line = Color(0xFF3C4043),
    text = Color(0xFFE8EAED),
    mute = Color(0xFFBDC1C6),
    faint = Color(0xFF9AA0A6),
    accent = Color(0xFF8AB4F8),
    privateAccent = Color(0xFFC58AF9),
    danger = Color(0xFFF28B82),
)

val LightPalette = Palette(
    dark = false,
    bg = Color(0xFFFFFFFF),
    bar = Color(0xFFFFFFFF),
    field = Color(0xFFF1F3F4),
    card = Color(0xFFF8F9FA),
    line = Color(0xFFDADCE0),
    text = Color(0xFF202124),
    mute = Color(0xFF5F6368),
    faint = Color(0xFF80868B),
    accent = Color(0xFF1A73E8),
    privateAccent = Color(0xFF9334E6),
    danger = Color(0xFFD93025),
)

/** OLED: the dark look on pure black (pixels off), with slightly darker fields and cards. */
val OledPalette = DarkPalette.copy(
    bg = Color(0xFF000000),
    bar = Color(0xFF000000),
    field = Color(0xFF1C1C1E),
    card = Color(0xFF121214),
    line = Color(0xFF2C2C2E),
)

/** Private tabs: pure black, nothing shared with the normal look. */
val PrivatePalette = DarkPalette.copy(
    bg = Color(0xFF000000),
    bar = Color(0xFF000000),
    field = Color(0xFF1C1C1E),
    card = Color(0xFF111113),
    line = Color(0xFF2C2C2E),
    accent = Color(0xFFC58AF9),
)

/** Inter itself, whatever Settings › Appearance › Font says (the start page clock's own font). */
val InterFonts = FontFamily(
    Font(R.font.inter_extralight, FontWeight.ExtraLight),
    Font(R.font.inter_light, FontWeight.Light),
    Font(R.font.inter_regular, FontWeight.Normal),
    Font(R.font.inter_medium, FontWeight.Medium),
    Font(R.font.inter_semibold, FontWeight.SemiBold),
    Font(R.font.inter_semibold, FontWeight.Bold),
)

/** Settings › Appearance › Font: the phone's own font in the app's screens instead of Inter. */
object AppFont {
    var phone by mutableStateOf(runCatching { com.verisonder.sonderweb.browser.Browser.prefs.phoneFont }.getOrDefault(false))
}

private val Manrope = FontFamily(
    Font(R.font.theme_manrope_regular, FontWeight.Normal),
    Font(R.font.theme_manrope_bold, FontWeight.Bold),
)
private val Pixelify = FontFamily(
    Font(R.font.theme_pixelify_regular, FontWeight.Normal),
    Font(R.font.theme_pixelify_bold, FontWeight.Bold),
)
private val Bricolage = FontFamily(
    Font(R.font.theme_bricolage_regular, FontWeight.Normal),
    Font(R.font.theme_bricolage_bold, FontWeight.Bold),
)

// Dots only for what's big (all bold text in themes is): small, they can't be read.
private val Dots = FontFamily(
    Font(R.font.theme_grotesk_regular, FontWeight.Normal),
    Font(R.font.theme_grotesk_medium, FontWeight.Medium),
    Font(R.font.theme_grotesk_medium, FontWeight.SemiBold),
    Font(R.font.theme_dots, FontWeight.Bold),
)

/** The font of the app's own screens: the theme's, else Inter or the phone's font (see [AppFont]). */
val Inter: FontFamily get() = fontOf(AppTheme.of(ThemePart.FONT))

/** The font of [theme] (null: the app's own look). */
fun fontOf(theme: ThemeSpec?): FontFamily = when (theme?.font) {
    ThemeFont.INTER -> InterFonts
    ThemeFont.PHONE -> FontFamily.Default
    ThemeFont.MANROPE -> Manrope
    ThemeFont.PIXEL -> Pixelify
    ThemeFont.BRICOLAGE -> Bricolage
    ThemeFont.DOTS -> Dots
    ThemeFont.OWN -> com.verisonder.sonderweb.data.ThemeFiles.font(theme?.fontFile.orEmpty()) ?: InterFonts
    null -> if (AppFont.phone) FontFamily.Default else InterFonts
}

/** A theme's colours as the app's palette. */
fun paletteOf(t: ThemeSpec): Palette {
    val c = t.colors
    val usual = if (c.dark) DarkPalette else LightPalette
    return Palette(
        dark = c.dark,
        bg = Color(c.bg),
        bar = Color(c.bar),
        field = Color(c.field),
        card = Color(c.card),
        line = Color(c.line),
        text = Color(c.text),
        mute = Color(c.mute),
        faint = Color(c.mute),
        accent = Color(c.accent),
        privateAccent = usual.privateAccent,
        danger = usual.danger,
    )
}

/** Text centred in its line box, so short labels sit in the middle of what holds them. */
val Centered = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.Both)

val LocalPalette = staticCompositionLocalOf { DarkPalette }

/** The normal density, kept while the address bar is drawn bigger or smaller. */
val LocalBaseDensity = staticCompositionLocalOf<androidx.compose.ui.unit.Density?> { null }

/** Draws [content] at [scale] times its normal size: text, icons and spacing together. */
@Composable
fun Scaled(scale: Float, content: @Composable () -> Unit) {
    val d = androidx.compose.ui.platform.LocalDensity.current
    CompositionLocalProvider(
        LocalBaseDensity provides (LocalBaseDensity.current ?: d),
        androidx.compose.ui.platform.LocalDensity provides androidx.compose.ui.unit.Density(d.density * scale, d.fontScale),
        content = content,
    )
}

/** Back to the normal size inside something [Scaled] (menus keep their usual size). */
@Composable
fun Unscaled(content: @Composable () -> Unit) {
    val base = LocalBaseDensity.current
    if (base == null) {
        content()
    } else {
        CompositionLocalProvider(androidx.compose.ui.platform.LocalDensity provides base, LocalBaseDensity provides null, content = content)
    }
}

@Composable
fun isDark(theme: Int): Boolean = when (theme) {
    1 -> false
    2, 3 -> true
    else -> isSystemInDarkTheme()
}

/** The look for Settings › Appearance › Theme (0 system, 1 light, 2 dark); dark on pure black
 *  with Pure black on, also when dark comes from the phone's dark mode. Settings › Appearance ›
 *  Accent colour tints it. */
@Composable
fun paletteFor(theme: Int, pureBlack: Boolean): Palette {
    val base = when {
        theme == 3 -> OledPalette
        isDark(theme) -> if (pureBlack) OledPalette else DarkPalette
        else -> LightPalette
    }
    val seed = AppAccent.color
    return if (seed == 0) base else base.copy(accent = accentTone(seed, base.dark))
}

/** Settings › Appearance › Accent colour (0 = the default blue). */
object AppAccent {
    var color by mutableStateOf(runCatching { com.verisonder.sonderweb.browser.Browser.prefs.accent }.getOrDefault(0))
}

/** Accent colours to pick from (as they look in the light theme). */
val AccentChoices = listOf(
    0xFF1E8E3E, 0xFF00897B, 0xFF12B5CB, 0xFF3F51B5, 0xFF9334E6, 0xFFD01884,
    0xFFD93025, 0xFFE8710A, 0xFFF9AB00, 0xFF795548, 0xFF5F6368,
).map { it.toInt() }

/**
 * A picked colour as the accent of a theme: lighter on dark backgrounds, deeper on light ones, so
 * it stays easy to read either way. The hue is kept.
 */
fun accentTone(seed: Int, dark: Boolean): Color {
    val hsl = FloatArray(3)
    androidx.core.graphics.ColorUtils.colorToHSL(seed, hsl)
    if (dark) {
        hsl[1] = hsl[1].coerceAtMost(0.9f)
        hsl[2] = hsl[2].coerceIn(0.66f, 0.82f)
    } else {
        hsl[2] = hsl[2].coerceIn(0.28f, 0.48f)
    }
    return Color(androidx.core.graphics.ColorUtils.HSLToColor(hsl))
}

private fun typography(): Typography {
    val base = Typography()
    fun TextStyle.inter() = copy(fontFamily = Inter)
    return Typography(
        displayLarge = base.displayLarge.inter(),
        displayMedium = base.displayMedium.inter(),
        displaySmall = base.displaySmall.inter(),
        headlineLarge = base.headlineLarge.inter(),
        headlineMedium = base.headlineMedium.inter(),
        headlineSmall = base.headlineSmall.inter(),
        titleLarge = base.titleLarge.inter(),
        titleMedium = base.titleMedium.inter(),
        titleSmall = base.titleSmall.inter(),
        bodyLarge = base.bodyLarge.inter(),
        bodyMedium = base.bodyMedium.inter(),
        bodySmall = base.bodySmall.inter(),
        labelLarge = base.labelLarge.inter(),
        labelMedium = base.labelMedium.inter(),
        labelSmall = base.labelSmall.inter(),
    )
}

@Composable
fun SonderTheme(palette: Palette, content: @Composable () -> Unit) {
    val scheme = if (palette.dark) {
        darkColorScheme(
            primary = palette.accent,
            onPrimary = palette.onAccent,
            background = palette.bg,
            surface = palette.card,
            surfaceContainer = palette.card,
            surfaceContainerLow = palette.card,
            surfaceContainerHigh = palette.field,
            surfaceContainerHighest = palette.field,
            onBackground = palette.text,
            onSurface = palette.text,
            onSurfaceVariant = palette.mute,
            outline = palette.line,
            outlineVariant = palette.line,
            error = palette.danger,
        )
    } else {
        lightColorScheme(
            primary = palette.accent,
            onPrimary = palette.onAccent,
            background = palette.bg,
            surface = palette.bg,
            surfaceContainer = palette.bg,
            surfaceContainerLow = palette.bg,
            surfaceContainerHigh = palette.card,
            surfaceContainerHighest = palette.field,
            onBackground = palette.text,
            onSurface = palette.text,
            onSurfaceVariant = palette.mute,
            outline = palette.line,
            outlineVariant = palette.line,
            error = palette.danger,
        )
    }
    CompositionLocalProvider(LocalPalette provides palette) {
        MaterialTheme(colorScheme = scheme, typography = typography(), content = content)
    }
}

/** Text and icons on an accent-coloured fill: dark on light accents, white on deep ones. */
val Palette.onAccent: Color get() = if (accent.luminance() > 0.35f) Color(0xFF202124) else Color.White
