package com.firatnexus.vitrin.ui.theme

import androidx.compose.ui.graphics.toArgb
import com.firatnexus.vitrin.ui.components.SwitchColors
import org.junit.Assert.assertTrue
import org.junit.Test

/** Guards docs/DESIGN.md for all 5 palettes × dark/light (10 variants). */
class ContrastTest {
    private fun r(a: androidx.compose.ui.graphics.Color, b: androidx.compose.ui.graphics.Color) =
        Contrast.ratio(a.toArgb(), b.toArgb())

    @Test fun everyTextPairPassesAA() {
        for ((name, p) in Palettes.all) {
            for ((bn, bg) in listOf("canvas" to p.canvas, "surface" to p.surface, "alt" to p.surfaceAlt)) {
                for ((fn, fg) in listOf("ink" to p.ink, "ink2" to p.ink2, "ink3" to p.ink3, "brand" to p.brand, "positive" to p.positive, "danger" to p.danger)) {
                    val v = r(fg, bg)
                    assertTrue("$name: $fn on $bn = $v", v >= 4.5)
                }
            }
            assertTrue("$name: onBrand", r(p.onBrand, p.brand) >= 4.5)
            assertTrue("$name: onFresh", r(p.onFresh, p.fresh) >= 4.5)
        }
    }

    /** Item 3: switch states stay ≥ 3:1 (WCAG 1.4.11) against the card they sit on. */
    @Test fun switchIsDistinguishable() {
        for ((name, p) in Palettes.all) {
            assertTrue("$name: on track vs card", r(SwitchColors.onTrack(p), p.surface) >= 3.0)
            assertTrue("$name: on thumb vs track", r(SwitchColors.onThumb(p), SwitchColors.onTrack(p)) >= 3.0)
            assertTrue("$name: off outline vs card", r(SwitchColors.offOutline(p), p.surface) >= 3.0)
            assertTrue("$name: off outline vs off track", r(SwitchColors.offOutline(p), SwitchColors.offTrack(p)) >= 3.0)
        }
    }

    /** Cards separate from the canvas: either by luminance or by the outline. */
    @Test fun cardsSeparate() {
        for ((name, p) in Palettes.all) {
            val lum = r(p.surface, p.canvas)
            val outline = r(p.cardStroke, p.canvas)
            assertTrue("$name: surface/canvas=$lum stroke/canvas=$outline", lum >= 1.25 || outline >= 1.3)
        }
    }

    @Test fun oledIsTrueBlack() {
        assertTrue(Palettes.of(com.firatnexus.vitrin.data.PaletteId.Oled, true).canvas.toArgb() == 0xFF000000.toInt())
    }

    @Test fun anyAccentGetsAnAccessibleButton() {
        var c = 0
        while (c <= 0xFFFFFF) {
            val (fill, label) = Contrast.fillPair(c or (0xFF shl 24))
            assertTrue("accent ${c.toString(16)}", Contrast.ratio(fill, label) >= 4.5)
            c += 0x0F0F0F
        }
    }

    @Test fun ensureLiftsAccentText() {
        for ((_, p) in Palettes.all) for (bg in listOf(p.canvas, p.surface)) for (accent in listOf(0xFF3355C2, 0xFFD9932F, 0xFF7D8A35, 0xFFE0482B, 0xFF5845B6)) {
            val fg = Contrast.ensure(Contrast.saturate(accent.toInt(), p.accentSaturation), bg.toArgb())
            assertTrue(Contrast.ratio(fg, bg.toArgb()) >= 4.5)
        }
    }

    @Test fun saturateKeepsGreyAndBoostsColour() {
        assertTrue(Contrast.saturate(0xFF808080.toInt(), 1.3f) == 0xFF808080.toInt())
        assertTrue(Contrast.saturate(0xFF3355C2.toInt(), 1f) == 0xFF3355C2.toInt())
        val boosted = Contrast.saturate(0xFF6A7FB0.toInt(), 1.25f)
        val spread = { c: Int -> maxOf(c shr 16 and 255, c shr 8 and 255, c and 255) - minOf(c shr 16 and 255, c shr 8 and 255, c and 255) }
        assertTrue(spread(boosted) > spread(0xFF6A7FB0.toInt()))
    }
}
