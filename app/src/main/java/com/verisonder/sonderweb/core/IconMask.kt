package com.verisonder.sonderweb.core

import kotlin.math.abs

/** Makes a site's icon fit a theme: its shape alone, to draw in one colour, or in big square pixels. */
object IconMask {
    /**
     * How much of each pixel belongs to what's drawn in the icon (0 to 255), from its colours
     * ([px], 0xAARRGGBB). An icon that fills its square loses its background; a logo that stands
     * free ([free]) keeps its whole shape, with holes where it's a different colour (the triangle
     * of a play button). What's drawn in several colours stays in several tones.
     */
    fun of(px: IntArray, w: Int, h: Int, free: Boolean): IntArray {
        val n = w * h
        val light = IntArray(n)
        val low = IntArray(n)
        val high = IntArray(n)
        for (i in 0 until n) {
            val r = px[i] shr 16 and 0xFF
            val g = px[i] shr 8 and 0xFF
            val b = px[i] and 0xFF
            light[i] = (r * 54 + g * 183 + b * 19) shr 8
            low[i] = minOf(r, g, b)
            high[i] = maxOf(r, g, b)
        }
        // The one of the three that tells the drawing from its background best.
        val (v, cut, apart) = listOf(light, low, high).map { split(it, px) }.maxBy { it.third }
        val ring = maxOf(1, minOf(w, h) / 9)
        var bright = 0
        var dark = 0
        for (y in 0 until h) for (x in 0 until w) {
            val i = y * w + x
            if ((px[i] ushr 24) < 200) continue
            val edge = x < ring || y < ring || x >= w - ring || y >= h - ring
            // Free: what there's most of is the logo. Else: what's along the edge is the background.
            if (free || edge) if (v[i] > cut) bright++ else dark++
        }
        val drawnIsBright = if (free) bright >= dark else bright < dark
        val soft = 26f
        val out = IntArray(n)
        // One plain colour: all of it is the drawing.
        val plain = apart < 700.0
        for (i in 0 until n) {
            val on = if (plain) 1f else ((if (drawnIsBright) v[i] - cut else cut - v[i]) / soft + 0.5f).coerceIn(0f, 1f)
            // Free logos in nearby colours are all logo: only something clearly else is a hole.
            out[i] = ((px[i] ushr 24) * on).toInt()
        }
        var sum = 0L
        var solid = 0L
        for (i in 0 until n) {
            sum += out[i]
            solid += px[i] ushr 24
        }
        if (solid == 0L) return out
        // Hardly anything left, or a logo that would lose half of itself: its whole shape.
        val share = sum.toDouble() / solid
        if (share < 0.02 || free && share < 0.72) for (i in 0 until n) out[i] = px[i] ushr 24
        tones(out, light)
        return out
    }

    /** Otsu: the value that splits [v] best in two, and how far apart the two are. */
    private fun split(v: IntArray, px: IntArray): Triple<IntArray, Int, Double> {
        val count = IntArray(256)
        var all = 0
        var sum = 0.0
        for (i in v.indices) if ((px[i] ushr 24) >= 200) {
            count[v[i]]++
            all++
            sum += v[i]
        }
        var below = 0
        var sumBelow = 0.0
        var best = 0.0
        var from = 0
        var to = 0
        for (t in 0 until 255) {
            below += count[t]
            sumBelow += t * count[t].toDouble()
            if (below == 0) continue
            val above = all - below
            if (above == 0) break
            val d = sumBelow / below - (sum - sumBelow) / above
            val s = below.toDouble() / all * above / all * d * d
            if (s > best + 1e-9) {
                best = s
                from = t
                to = t
            } else if (abs(s - best) <= 1e-9) {
                // Nothing in between: the cut goes to the middle of the gap.
                to = t
            }
        }
        return Triple(v, (from + to) / 2, best)
    }

    /** Several colours in the drawing: the darker, the fainter, so it isn't one blot. */
    private fun tones(out: IntArray, light: IntArray) {
        val count = IntArray(256)
        var all = 0
        for (i in out.indices) if (out[i] > 230) {
            count[light[i]]++
            all++
        }
        if (all == 0) return
        fun at(part: Double): Int {
            var seen = 0
            for (l in 0..255) {
                seen += count[l]
                if (seen >= all * part) return l
            }
            return 255
        }
        val dark = at(0.06)
        val bright = at(0.94)
        if (bright - dark < 34) return
        for (i in out.indices) {
            val t = ((light[i] - dark).toFloat() / (bright - dark)).coerceIn(0f, 1f)
            out[i] = (out[i] * (0.54f + 0.46f * t)).toInt()
        }
    }

    /** The smallest box around what's in [mask]: left, top, right, bottom (the last two not in it). */
    fun box(mask: IntArray, w: Int, h: Int): IntArray {
        var l = w
        var t = h
        var r = 0
        var b = 0
        for (y in 0 until h) for (x in 0 until w) if (mask[y * w + x] > 40) {
            if (x < l) l = x
            if (x >= r) r = x + 1
            if (y < t) t = y
            if (y >= b) b = y + 1
        }
        return if (r <= l || b <= t) intArrayOf(0, 0, w, h) else intArrayOf(l, t, r, b)
    }

    /** The icon in [side] × [side] squares of few colours; half-empty ones are left out. */
    fun pixels(px: IntArray, w: Int, h: Int, side: Int): IntArray {
        val out = IntArray(side * side)
        val big = maxOf(w, h)
        val dx = (big - w) / 2
        val dy = (big - h) / 2
        for (sy in 0 until side) for (sx in 0 until side) {
            var a = 0L
            var r = 0L
            var g = 0L
            var b = 0L
            var n = 0
            // Only the middle of each square counts: crisper than an average of all of it.
            for (y in (sy * big + big / 4) / side..((sy + 1) * big - 1 - big / 4) / side) for (x in (sx * big + big / 4) / side..((sx + 1) * big - 1 - big / 4) / side) {
                n++
                if (x - dx !in 0 until w || y - dy !in 0 until h) continue
                val c = px[(y - dy) * w + x - dx]
                val ca = c ushr 24
                a += ca
                r += (c shr 16 and 0xFF) * ca
                g += (c shr 8 and 0xFF) * ca
                b += (c and 0xFF) * ca
            }
            if (n == 0 || a < 128L * n) continue
            fun few(v: Long) = ((v / a).toInt() + 25) / 51 * 51
            out[sy * side + sx] = 0xFF000000.toInt() or (few(r).coerceAtMost(255) shl 16) or (few(g).coerceAtMost(255) shl 8) or few(b).coerceAtMost(255)
        }
        return out
    }
}
