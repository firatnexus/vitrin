package com.firatnexus.vitrin.ui.theme

import org.junit.Assert.assertTrue
import org.junit.Test

/** Guards docs/DESIGN.md: every text/background pair in both palettes must pass WCAG AA (4.5:1). */
class ContrastTest {
    private val light = mapOf("canvas" to 0xFFF5F0E6, "surface" to 0xFFFFFCF6, "alt" to 0xFFEBE4D7)
    private val lightText = mapOf("ink" to 0xFF17140F, "ink2" to 0xFF4A443B, "ink3" to 0xFF675F53, "brand" to 0xFFB53A1F)
    private val dark = mapOf("canvas" to 0xFF1C1210, "surface" to 0xFF271A16, "alt" to 0xFF35231E)
    private val darkText = mapOf("ink" to 0xFFFFF3EA, "ink2" to 0xFFEBD5C7, "ink3" to 0xFFBC9F90, "brand" to 0xFFFF6B47)

    private fun check(bgs: Map<String, Long>, fgs: Map<String, Long>) {
        for ((bn, bg) in bgs) for ((fn, fg) in fgs) {
            val r = Contrast.ratio(fg.toInt(), bg.toInt())
            assertTrue("$fn on $bn = $r", r >= 4.5)
        }
    }

    @Test fun lightPalette() = check(light, lightText)
    @Test fun darkPalette() = check(dark, darkText)

    @Test fun brandFills() {
        assertTrue(Contrast.ratio(0xFFFFFFFF.toInt(), 0xFFB53A1F.toInt()) >= 4.5)
        assertTrue(Contrast.ratio(0xFF120C0A.toInt(), 0xFFFF6B47.toInt()) >= 4.5)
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
        for (bg in (light.values + dark.values)) for (accent in listOf(0xFF3355C2, 0xFFD9932F, 0xFF7D8A35, 0xFFE0482B, 0xFF5845B6)) {
            val fg = Contrast.ensure(accent.toInt(), bg.toInt())
            assertTrue(Contrast.ratio(fg, bg.toInt()) >= 4.5)
        }
    }
}
