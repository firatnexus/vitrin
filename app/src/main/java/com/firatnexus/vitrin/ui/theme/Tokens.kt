package com.firatnexus.vitrin.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.dp

/** "Warm Gallery" palette — see docs/DESIGN.md (all text pairs checked for WCAG AA 4.5:1). */
@Immutable
data class VitrinColors(
    val canvas: Color,
    val surface: Color,
    val surfaceAlt: Color,
    val hairline: Color,
    val ink: Color,
    val ink2: Color,
    val ink3: Color,
    /** Brand vermilion; safe as text on canvas/surface and as a fill under [onBrand]. */
    val brand: Color,
    val onBrand: Color,
    val positive: Color,
    val danger: Color,
    val isDark: Boolean,
    /** How much of an app's accent tints surfaces and glows (stronger in dark). */
    val accentTint: Float,
    val accentGlow: Float,
)

val LightColors = VitrinColors(
    canvas = Color(0xFFF5F0E6),
    surface = Color(0xFFFFFCF6),
    surfaceAlt = Color(0xFFEBE4D7),
    hairline = Color(0xFFDCD3C3),
    ink = Color(0xFF17140F),
    ink2 = Color(0xFF4A443B),
    ink3 = Color(0xFF675F53),
    brand = Color(0xFFB53A1F),
    onBrand = Color(0xFFFFFFFF),
    positive = Color(0xFF2F6B40),
    danger = Color(0xFFB3261E),
    isDark = false,
    accentTint = 0.06f,
    accentGlow = 0.10f,
)

/** "Ember night": warm, slightly red-tinted dark instead of cold grey or dull brown. */
val DarkColors = VitrinColors(
    canvas = Color(0xFF1C1210),
    surface = Color(0xFF271A16),
    surfaceAlt = Color(0xFF35231E),
    hairline = Color(0xFF523831),
    ink = Color(0xFFFFF3EA),
    ink2 = Color(0xFFEBD5C7),
    ink3 = Color(0xFFBC9F90),
    brand = Color(0xFFFF6B47),
    onBrand = Color(0xFF120C0A),
    positive = Color(0xFF8FD3A0),
    danger = Color(0xFFFFB4AB),
    isDark = true,
    accentTint = 0.14f,
    accentGlow = 0.28f,
)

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
