package com.firatnexus.vitrin.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.dp
import com.firatnexus.vitrin.data.PaletteId

/**
 * One palette variant. See docs/DESIGN.md — every text/background pair is ≥ 4.5:1 (WCAG AA) and
 * this is enforced for all ten variants by ContrastTest.
 */
@Immutable
data class VitrinColors(
    val canvas: Color,
    val surface: Color,
    val surfaceAlt: Color,
    val hairline: Color,
    val ink: Color,
    val ink2: Color,
    val ink3: Color,
    /** Brand colour; safe as text on canvas/surface/surfaceAlt and as a fill under [onBrand]. */
    val brand: Color,
    val onBrand: Color,
    /** "New" badge fill (lemon in Graphite, brand elsewhere). */
    val fresh: Color,
    val onFresh: Color,
    val positive: Color,
    val danger: Color,
    val isDark: Boolean,
    /** How much of an app's accent tints surfaces and glows (stronger in dark). */
    val accentTint: Float,
    val accentGlow: Float,
    /** Multiplier on accent saturation (OLED pushes accents harder against true black). */
    val accentSaturation: Float,
    /** Card outline so cards separate from the canvas even where luminance can't (OLED). */
    val cardStroke: Color,
    val strokeWidthDp: Float,
) {
    val stroke get() = strokeWidthDp.dp
}

object Palettes {
    private val cocoaDark = VitrinColors(
        canvas = Color(0xFF1C1210), surface = Color(0xFF2C1E19), surfaceAlt = Color(0xFF3A2822), hairline = Color(0xFF5A3F37),
        ink = Color(0xFFFFF3EA), ink2 = Color(0xFFEBD5C7), ink3 = Color(0xFFBC9F90),
        brand = Color(0xFFFF6B47), onBrand = Color(0xFF120C0A), fresh = Color(0xFFFF6B47), onFresh = Color(0xFF120C0A),
        positive = Color(0xFF8FD3A0), danger = Color(0xFFFFB4AB),
        isDark = true, accentTint = 0.14f, accentGlow = 0.28f, accentSaturation = 1.0f,
        cardStroke = Color(0xFF5A3F37), strokeWidthDp = 1f,
    )
    private val inkDark = VitrinColors(
        canvas = Color(0xFF110E1F), surface = Color(0xFF211C3A), surfaceAlt = Color(0xFF2E2850), hairline = Color(0xFF4D4478),
        ink = Color(0xFFF6F2FF), ink2 = Color(0xFFD9D1F0), ink3 = Color(0xFFA99FCB),
        brand = Color(0xFFFF7A55), onBrand = Color(0xFF160B07), fresh = Color(0xFFFF7A55), onFresh = Color(0xFF160B07),
        positive = Color(0xFF8FDDB0), danger = Color(0xFFFFB4AB),
        isDark = true, accentTint = 0.14f, accentGlow = 0.3f, accentSaturation = 1.08f,
        cardStroke = Color(0xFF4D4478), strokeWidthDp = 1f,
    )
    private val oledDark = VitrinColors(
        canvas = Color(0xFF000000), surface = Color(0xFF101010), surfaceAlt = Color(0xFF1C1C1C), hairline = Color(0xFF4A4A4A),
        ink = Color(0xFFFFFFFF), ink2 = Color(0xFFE6E6E6), ink3 = Color(0xFFABABAB),
        brand = Color(0xFFFF4F2B), onBrand = Color(0xFF000000), fresh = Color(0xFFFF4F2B), onFresh = Color(0xFF000000),
        positive = Color(0xFF5CF09A), danger = Color(0xFFFF8A80),
        isDark = true, accentTint = 0.1f, accentGlow = 0.34f, accentSaturation = 1.25f,
        cardStroke = Color(0xFF4A4A4A), strokeWidthDp = 1.25f,
    )
    private val forestDark = VitrinColors(
        canvas = Color(0xFF0C1912), surface = Color(0xFF17301F), surfaceAlt = Color(0xFF213E2D), hairline = Color(0xFF3A6049),
        ink = Color(0xFFF0F8F1), ink2 = Color(0xFFCFE3D4), ink3 = Color(0xFF9DBBA6),
        brand = Color(0xFFF4BC3A), onBrand = Color(0xFF191204), fresh = Color(0xFFF4BC3A), onFresh = Color(0xFF191204),
        positive = Color(0xFF8FDDA6), danger = Color(0xFFFFB4AB),
        isDark = true, accentTint = 0.13f, accentGlow = 0.28f, accentSaturation = 1.05f,
        cardStroke = Color(0xFF3A6049), strokeWidthDp = 1f,
    )
    private val graphiteDark = VitrinColors(
        canvas = Color(0xFF15171B), surface = Color(0xFF23272E), surfaceAlt = Color(0xFF30353E), hairline = Color(0xFF4C5360),
        ink = Color(0xFFF5F7FA), ink2 = Color(0xFFD3D8E0), ink3 = Color(0xFFA9B1BD),
        brand = Color(0xFF5AA8FF), onBrand = Color(0xFF06101F), fresh = Color(0xFFD8F24C), onFresh = Color(0xFF141A02),
        positive = Color(0xFFD8F24C), danger = Color(0xFFFFB4AB),
        isDark = true, accentTint = 0.12f, accentGlow = 0.3f, accentSaturation = 1.12f,
        cardStroke = Color(0xFF4C5360), strokeWidthDp = 1f,
    )
    private val cocoaLight = VitrinColors(
        canvas = Color(0xFFF5F0E6), surface = Color(0xFFFFFCF6), surfaceAlt = Color(0xFFEBE4D7), hairline = Color(0xFFDCD3C3),
        ink = Color(0xFF17140F), ink2 = Color(0xFF4A443B), ink3 = Color(0xFF675F53),
        brand = Color(0xFFB53A1F), onBrand = Color(0xFFFFFFFF), fresh = Color(0xFFB53A1F), onFresh = Color(0xFFFFFFFF),
        positive = Color(0xFF2F6B40), danger = Color(0xFFB3261E),
        isDark = false, accentTint = 0.06f, accentGlow = 0.1f, accentSaturation = 1.0f,
        cardStroke = Color(0xFFDCD3C3), strokeWidthDp = 1f,
    )
    private val inkLight = VitrinColors(
        canvas = Color(0xFFF3F1F9), surface = Color(0xFFFFFFFF), surfaceAlt = Color(0xFFE6E2F2), hairline = Color(0xFFD2CCE4),
        ink = Color(0xFF14111F), ink2 = Color(0xFF413B57), ink3 = Color(0xFF5F5878),
        brand = Color(0xFFA8391A), onBrand = Color(0xFFFFFFFF), fresh = Color(0xFFA8391A), onFresh = Color(0xFFFFFFFF),
        positive = Color(0xFF2F6B40), danger = Color(0xFFB3261E),
        isDark = false, accentTint = 0.06f, accentGlow = 0.1f, accentSaturation = 1.0f,
        cardStroke = Color(0xFFD2CCE4), strokeWidthDp = 1f,
    )
    private val oledLight = VitrinColors(
        canvas = Color(0xFFFFFFFF), surface = Color(0xFFFFFFFF), surfaceAlt = Color(0xFFF2F2F2), hairline = Color(0xFFBDBDBD),
        ink = Color(0xFF000000), ink2 = Color(0xFF2E2E2E), ink3 = Color(0xFF595959),
        brand = Color(0xFFC42A0A), onBrand = Color(0xFFFFFFFF), fresh = Color(0xFFC42A0A), onFresh = Color(0xFFFFFFFF),
        positive = Color(0xFF1E6B36), danger = Color(0xFFB3261E),
        isDark = false, accentTint = 0.05f, accentGlow = 0.1f, accentSaturation = 1.1f,
        cardStroke = Color(0xFFBDBDBD), strokeWidthDp = 1.25f,
    )
    private val forestLight = VitrinColors(
        canvas = Color(0xFFEFF4EE), surface = Color(0xFFFAFDF9), surfaceAlt = Color(0xFFE0E9DE), hairline = Color(0xFFC7D5C5),
        ink = Color(0xFF0E1A12), ink2 = Color(0xFF33463A), ink3 = Color(0xFF53685A),
        brand = Color(0xFF7F5500), onBrand = Color(0xFFFFFFFF), fresh = Color(0xFF7F5500), onFresh = Color(0xFFFFFFFF),
        positive = Color(0xFF2F6B40), danger = Color(0xFFB3261E),
        isDark = false, accentTint = 0.06f, accentGlow = 0.1f, accentSaturation = 1.0f,
        cardStroke = Color(0xFFC7D5C5), strokeWidthDp = 1f,
    )
    private val graphiteLight = VitrinColors(
        canvas = Color(0xFFF1F3F6), surface = Color(0xFFFFFFFF), surfaceAlt = Color(0xFFE3E7ED), hairline = Color(0xFFCBD2DC),
        ink = Color(0xFF101317), ink2 = Color(0xFF383F49), ink3 = Color(0xFF58616D),
        brand = Color(0xFF1A5DD6), onBrand = Color(0xFFFFFFFF), fresh = Color(0xFFD8F24C), onFresh = Color(0xFF141A02),
        positive = Color(0xFF2F6B40), danger = Color(0xFFB3261E),
        isDark = false, accentTint = 0.06f, accentGlow = 0.1f, accentSaturation = 1.0f,
        cardStroke = Color(0xFFCBD2DC), strokeWidthDp = 1f,
    )

    fun of(id: PaletteId, dark: Boolean): VitrinColors = when (id) {
        PaletteId.Cocoa -> if (dark) cocoaDark else cocoaLight
        PaletteId.Ink -> if (dark) inkDark else inkLight
        PaletteId.Oled -> if (dark) oledDark else oledLight
        PaletteId.Forest -> if (dark) forestDark else forestLight
        PaletteId.Graphite -> if (dark) graphiteDark else graphiteLight
    }

    val all: List<Pair<String, VitrinColors>> get() = PaletteId.entries.flatMap {
        listOf("${it.name}/dark" to of(it, true), "${it.name}/light" to of(it, false))
    }
}

val LightColors = Palettes.of(PaletteId.Ink, false)
val DarkColors = Palettes.of(PaletteId.Ink, true)

/** Accent text that stays ≥ 4.5:1 on [bg]. */
fun Color.readableOn(bg: Color): Color = Color(Contrast.ensure(toArgb(), bg.toArgb()))

object Space {
    val xs = 4.dp
    val s = 8.dp
    val m = 12.dp
    val l = 16.dp
    val xl = 24.dp
    val xxl = 32.dp
    val section = 44.dp
    val gutter = 24.dp
}

object Radius {
    val chip = 999.dp
    val tile = 22.dp
    val card = 30.dp
    val shot = 20.dp
    /** App icons use a squircle-ish rounded square: 27% of the side. */
    const val iconFraction = 0.27f
}

val LocalVitrinColors = staticCompositionLocalOf { LightColors }
