package com.verisonder.sonderweb.ui

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.os.Build
import android.util.TypedValue
import android.view.View
import android.widget.RemoteViews
import androidx.core.content.res.ResourcesCompat
import com.verisonder.sonderweb.R
import com.verisonder.sonderweb.core.Fill
import com.verisonder.sonderweb.core.Shade
import com.verisonder.sonderweb.core.StripColor
import com.verisonder.sonderweb.core.ThemeColors
import com.verisonder.sonderweb.core.ThemeFont
import com.verisonder.sonderweb.core.ThemeIcons
import com.verisonder.sonderweb.core.ThemeSpec
import com.verisonder.sonderweb.core.contrast
import com.verisonder.sonderweb.data.AppTheme
import com.verisonder.sonderweb.data.Prefs
import com.verisonder.sonderweb.data.ThemeFiles
import kotlin.math.ceil
import kotlin.math.roundToInt

/**
 * The search widget as [t] draws it, built like the theme's own bar: its shapes, shadows, icons and
 * font. Your apps, their order and the logo stay as you set them.
 */
internal class WidgetSkin(private val t: ThemeSpec, context: Context) {
    private enum class Shape { ONE, TWO, KEYS, ROUND }

    private val bar = t.mainStrip
    private val build = when {
        // Every button a key of its own, with a hard shadow.
        t.surface.shade == Shade.HARD -> Shape.KEYS
        // A pill for the address: the buttons are round, beside it.
        bar.wrap || t.apart -> Shape.ROUND
        bar.pieces.size > 1 -> Shape.TWO
        else -> Shape.ONE
    }
    private val inked = bar.color == StripColor.INK
    private val glass = t.surface.fill == Fill.GLASS

    /** What the widget is painted with, in one set of the theme's colours. */
    private inner class Tones(val c: ThemeColors) {
        /** The bar, the pieces and the buttons. */
        val bar = if (c.widget != 0) c.widget else c.bar

        /** What "Search" is written on, and in what colour. */
        val back = when {
            inked -> c.text
            build == Shape.ONE || build == Shape.KEYS -> c.field
            else -> bar
        }
        val ink = if (inked) c.bg else c.text
        val logo = if (build == Shape.ONE && contrast(c.accent, back) >= 3.0) c.accent else ink
    }

    private val now = Tones(t.shown(AppTheme.isDark(context, Prefs(context).theme)).colors)

    // With the phone's dark mode deciding, the home screen gets both and switches by itself.
    private val both = Build.VERSION.SDK_INT >= 31 && Prefs(context).theme == 0
    private val day = if (both) Tones(t.shown(false).colors) else now
    private val night = if (both) Tones(t.shown(true).colors) else now

    val back: Int get() = now.back
    val ink: Int get() = now.ink

    private fun RemoteViews.tint(view: Int, tone: (Tones) -> Int) {
        if (Build.VERSION.SDK_INT >= 31) setColorInt(view, "setColorFilter", tone(day), tone(night)) else setInt(view, "setColorFilter", tone(now))
    }

    /** The widget without its icons on the right (see [button]). */
    fun views(context: Context, look: WidgetLook): RemoteViews {
        val v = RemoteViews(context.packageName, R.layout.widget_search_theme)
        fun dp(x: Float) = (x * context.resources.displayMetrics.density).roundToInt()

        box(v, WHOLE, if (build == Shape.ONE) ({ it.bar }) else null, ::dp)
        box(v, MAIN, if (build == Shape.ONE) null else ({ it.back }), ::dp)
        val side = look.apps.any { !it.left && WidgetIcons.installed(context, it) }
        v.setViewVisibility(R.id.wt_side, if (side) View.VISIBLE else View.GONE)
        box(v, SIDE, if (build == Shape.TWO) ({ it.bar }) else null, ::dp)

        v.setViewVisibility(R.id.wt_field, if (build == Shape.ONE) View.VISIBLE else View.GONE)
        if (build == Shape.ONE) {
            v.setImageViewResource(R.id.wt_field, shape((bar.corner - 6).coerceAtLeast(0)))
            v.tint(R.id.wt_field) { it.c.field }
        }
        // Inside the field, or inside the box itself; clear of the edges either way.
        v.setViewPadding(R.id.widget_pill, dp(if (build == Shape.ONE) 21f else 16f), 0, dp(10f), 0)
        when (build) {
            Shape.ONE -> v.setViewPadding(R.id.wt_side_row, 0, 0, dp(8f), 0)
            Shape.TWO -> v.setViewPadding(R.id.wt_side_row, dp(9f), 0, dp(11f), 0)
            else -> v.setViewPadding(R.id.wt_side_row, 0, 0, 0, 0)
        }

        v.setViewVisibility(R.id.widget_logo, if (look.logo) View.VISIBLE else View.GONE)
        v.setImageViewResource(R.id.widget_logo_disc, if (look.arcs) R.drawable.widget_logo_arcs else R.drawable.widget_logo_disc)
        v.tint(R.id.widget_logo_disc) { it.logo }
        v.setViewVisibility(R.id.widget_logo_marks, if (look.arcs) View.GONE else View.VISIBLE)
        v.tint(R.id.widget_logo_marks) { it.back }

        // (Not gone when it's off: it keeps the buttons at the end.)
        v.setViewVisibility(R.id.wt_label, if (look.label) View.VISIBLE else View.INVISIBLE)
        v.setImageViewBitmap(R.id.wt_label, label(context, context.getString(R.string.widget_search)))
        v.tint(R.id.wt_label) { it.ink }
        return v
    }

    /** The microphone ([voice]) or the picture button. [first]: the first of the two. */
    fun button(context: Context, voice: Boolean, first: Boolean, left: Boolean): RemoteViews {
        fun dp(x: Float) = (x * context.resources.displayMetrics.density).roundToInt()
        // On the left it sits inside the search part, as a plain icon.
        val own = !left && (build == Shape.KEYS || build == Shape.ROUND)
        val v = RemoteViews(context.packageName, if (own) R.layout.widget_theme_key else R.layout.widget_theme_icon)
        val lit = own && first && (build == Shape.KEYS || t.apart)
        if (own) box(v, KEY, { if (lit) it.c.accent else it.bar }, ::dp)
        v.setImageViewResource(R.id.widget_app_frame, icon(voice))
        v.tint(R.id.widget_app_frame) { if (left) it.ink else if (lit) it.c.onAccent else it.c.text }
        return v
    }

    /** One picture of an app's icon, [size] dp big, in its own colours. */
    fun app(context: Context, picture: Bitmap, size: Int): RemoteViews {
        val v = RemoteViews(context.packageName, R.layout.widget_theme_icon)
        v.setImageViewBitmap(R.id.widget_app_frame, picture)
        val density = context.resources.displayMetrics.density
        // Up to 44 dp big; before Android 12 a view's width can't be set from here.
        val wide = if (Build.VERSION.SDK_INT >= 31) size + 12 else 44
        if (Build.VERSION.SDK_INT >= 31) v.setViewLayoutWidth(R.id.widget_app_frame, wide.toFloat(), TypedValue.COMPLEX_UNIT_DIP)
        val x = ((wide - size) / 2f).coerceAtLeast(0f) * density
        val y = ((50 - size) / 2f).coerceAtLeast(0f)
        v.setViewPadding(R.id.widget_app_frame, x.roundToInt(), ((y + 1) * density).roundToInt(), x.roundToInt(), ((y + 5) * density).roundToInt())
        return v
    }

    /** The views of a box: soft shadow, hard shadow, line, what's inside the line, its colour. */
    private class Box(val soft: Int, val hard: Int, val line: Int, val inside: Int, val fill: Int)

    /** A box in [color], or none (null). */
    private fun box(v: RemoteViews, b: Box, color: ((Tones) -> Int)?, dp: (Float) -> Int) {
        fun show(id: Int, on: Boolean) = v.setViewVisibility(id, if (on) View.VISIBLE else View.GONE)
        // Keys and round buttons are as round as the bar they go with.
        val corner = if (build == Shape.KEYS) t.surface.corner else bar.corner
        val round = shape(corner)
        val border = t.surface.border
        show(b.inside, color != null)
        show(b.line, color != null && border > 0 && !glass)
        // (The soft shadow is drawn for round ends only, and would show through glass.)
        show(b.soft, color != null && t.surface.shade == Shade.SOFT && !glass && corner >= 25)
        show(b.hard, color != null && t.surface.shade == Shade.HARD)
        if (color == null) return
        v.setImageViewResource(b.hard, round)
        v.tint(b.hard) { it.c.line }
        v.setImageViewResource(b.line, round)
        v.tint(b.line) { it.c.line }
        val inset = if (glass) 0 else dp(border.toFloat())
        v.setViewPadding(b.inside, inset, inset, inset, inset)
        v.setImageViewResource(b.fill, round)
        v.tint(b.fill, color)
        v.setInt(b.fill, "setImageAlpha", if (glass) 200 else 255)
    }

    /** The nearest box there is to [corner] dp (a widget can't be given one of any size). */
    private fun shape(corner: Int): Int = when {
        corner >= 25 -> R.drawable.widget_pill
        corner >= 20 -> R.drawable.widget_box_24
        corner >= 12 -> R.drawable.widget_box_16
        corner >= 4 -> R.drawable.widget_box_8
        else -> R.drawable.widget_box_0
    }

    private fun icon(voice: Boolean): Int = when (t.icons) {
        ThemeIcons.SONDER -> if (voice) R.drawable.widget_mic else R.drawable.widget_image_search
        ThemeIcons.LINE -> if (voice) R.drawable.ti_line_mic else R.drawable.ti_line_image
        ThemeIcons.BOLD -> if (voice) R.drawable.ti_bold_mic else R.drawable.ti_bold_image
        ThemeIcons.PIXEL -> if (voice) R.drawable.ti_pixel_mic else R.drawable.ti_pixel_image
    }

    /** [text] in the theme's font, white (tinted by the caller). */
    private fun label(context: Context, text: String): Bitmap {
        val font = when (t.font) {
            ThemeFont.INTER -> R.font.inter_semibold
            ThemeFont.MANROPE -> R.font.theme_manrope_bold
            ThemeFont.PIXEL -> R.font.theme_pixelify_regular
            ThemeFont.BRICOLAGE -> R.font.theme_bricolage_bold
            ThemeFont.DOTS -> R.font.theme_dots
            ThemeFont.PHONE, ThemeFont.OWN -> 0
        }
        val metrics = context.resources.displayMetrics
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            // As the phone's text size has it, up to what the box has room for.
            textSize = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, if (t.font == ThemeFont.DOTS) 21f else 17f, metrics).coerceAtMost(26 * metrics.density)
            typeface = (if (t.font == ThemeFont.OWN) ThemeFiles.typeface(context, t.fontFile) else if (font == 0) null else runCatching { ResourcesCompat.getFont(context, font) }.getOrNull()) ?: Typeface.DEFAULT_BOLD
        }
        val f = paint.fontMetrics
        val picture = Bitmap.createBitmap(
            ceil(paint.measureText(text)).toInt().coerceAtLeast(1) + 2,
            ceil(f.descent - f.ascent).toInt().coerceAtLeast(1),
            Bitmap.Config.ARGB_8888,
        )
        picture.density = metrics.densityDpi
        Canvas(picture).drawText(text, 1f, -f.ascent, paint)
        return picture
    }

    private companion object {
        val WHOLE = Box(R.id.wt_whole_soft, R.id.wt_whole_hard, R.id.wt_whole_line, R.id.wt_whole_in, R.id.wt_whole_fill)
        val MAIN = Box(R.id.wt_main_soft, R.id.wt_main_hard, R.id.wt_main_line, R.id.wt_main_in, R.id.wt_main_fill)
        val SIDE = Box(R.id.wt_side_soft, R.id.wt_side_hard, R.id.wt_side_line, R.id.wt_side_in, R.id.wt_side_fill)
        val KEY = Box(R.id.wt_key_soft, R.id.wt_key_hard, R.id.wt_key_line, R.id.wt_key_in, R.id.wt_key_fill)
    }
}
