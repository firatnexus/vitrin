package com.firatnexus.vitrin.ui.theme

import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

/** WCAG 2.x contrast helpers on plain ARGB ints (unit-tested on the JVM). */
object Contrast {
    private fun ch(c: Int): Double {
        val s = c / 255.0
        return if (s <= 0.03928) s / 12.92 else ((s + 0.055) / 1.055).pow(2.4)
    }

    fun luminance(argb: Int): Double =
        0.2126 * ch((argb shr 16) and 0xFF) + 0.7152 * ch((argb shr 8) and 0xFF) + 0.0722 * ch(argb and 0xFF)

    fun ratio(a: Int, b: Int): Double {
        val la = luminance(a)
        val lb = luminance(b)
        return (max(la, lb) + 0.05) / (min(la, lb) + 0.05)
    }

    private fun mix(a: Int, b: Int, t: Double): Int {
        fun m(s: Int) = (((a shr s) and 0xFF) * (1 - t) + ((b shr s) and 0xFF) * t).toInt().coerceIn(0, 255)
        return (0xFF shl 24) or (m(16) shl 16) or (m(8) shl 8) or m(0)
    }

    /**
     * Moves [fg] towards black or white (whichever direction gains contrast against [bg]) in small
     * steps until the ratio reaches [target]. Keeps the hue as long as possible.
     */
    fun ensure(fg: Int, bg: Int, target: Double = 4.5): Int {
        if (ratio(fg, bg) >= target) return fg or (0xFF shl 24)
        val towards = if (luminance(bg) > 0.18) 0xFF000000.toInt() else 0xFFFFFFFF.toInt()
        var t = 0.0
        var c = fg
        while (t < 1.0 && ratio(c, bg) < target) {
            t += 0.04
            c = mix(fg, towards, t)
        }
        return c
    }

    /** Scales HSL saturation by [factor] (clamped), keeping hue and lightness. */
    fun saturate(argb: Int, factor: Float): Int {
        if (factor == 1f) return argb
        val r = ((argb shr 16) and 0xFF) / 255f
        val g = ((argb shr 8) and 0xFF) / 255f
        val b = (argb and 0xFF) / 255f
        val mx = maxOf(r, g, b)
        val mn = minOf(r, g, b)
        val l = (mx + mn) / 2f
        val d = mx - mn
        if (d == 0f) return argb
        var s = if (l > 0.5f) d / (2f - mx - mn) else d / (mx + mn)
        var h = when (mx) {
            r -> (g - b) / d + (if (g < b) 6f else 0f)
            g -> (b - r) / d + 2f
            else -> (r - g) / d + 4f
        } / 6f
        s = (s * factor).coerceIn(0f, 1f)
        fun hue(p: Float, q: Float, t0: Float): Float {
            var t = t0
            if (t < 0f) t += 1f
            if (t > 1f) t -= 1f
            return when {
                t < 1f / 6f -> p + (q - p) * 6f * t
                t < 1f / 2f -> q
                t < 2f / 3f -> p + (q - p) * (2f / 3f - t) * 6f
                else -> p
            }
        }
        val q = if (l < 0.5f) l * (1f + s) else l + s - l * s
        val p = 2f * l - q
        fun ch(v: Float) = (v * 255f + 0.5f).toInt().coerceIn(0, 255)
        return (0xFF shl 24) or (ch(hue(p, q, h + 1f / 3f)) shl 16) or (ch(hue(p, q, h)) shl 8) or ch(hue(p, q, h - 1f / 3f))
    }

    const val DARK_ON = 0xFF120C0A.toInt()
    const val LIGHT_ON = 0xFFFFFFFF.toInt()

    /**
     * Fill + label pair for buttons/tags on an app accent: picks the better label colour, then
     * shifts the fill (not the label) until the label reaches AA 4.5:1.
     */
    fun fillPair(accent: Int): Pair<Int, Int> {
        val dark = ratio(DARK_ON, accent)
        val light = ratio(LIGHT_ON, accent)
        val label = if (dark >= light) DARK_ON else LIGHT_ON
        val away = if (label == DARK_ON) 0xFFFFFFFF.toInt() else 0xFF000000.toInt()
        var t = 0.0
        var fill = accent or (0xFF shl 24)
        while (t < 1.0 && ratio(label, fill) < 4.5) {
            t += 0.03
            fill = mix(accent, away, t)
        }
        return fill to label
    }
}
