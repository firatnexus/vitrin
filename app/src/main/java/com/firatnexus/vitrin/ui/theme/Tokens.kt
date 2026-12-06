package com.firatnexus.vitrin.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/** "Warm Gallery" palette — see docs/DESIGN.md. */
@Immutable
data class VitrinColors(
    val canvas: Color,
    val surface: Color,
    val surfaceAlt: Color,
    val hairline: Color,
    val ink: Color,
    val ink2: Color,
    val ink3: Color,
    val brand: Color,
    val positive: Color,
    val danger: Color,
    val isDark: Boolean,
)

val LightColors = VitrinColors(
    canvas = Color(0xFFF5F0E6),
    surface = Color(0xFFFFFCF6),
    surfaceAlt = Color(0xFFEBE4D7),
    hairline = Color(0xFFDCD3C3),
    ink = Color(0xFF17140F),
    ink2 = Color(0xFF4A443B),
    ink3 = Color(0xFF857D70),
    brand = Color(0xFFE0482B),
    positive = Color(0xFF3F7A4F),
    danger = Color(0xFFB3261E),
    isDark = false,
)

val DarkColors = VitrinColors(
    canvas = Color(0xFF14120E),
    surface = Color(0xFF1D1A15),
    surfaceAlt = Color(0xFF29251E),
    hairline = Color(0xFF38322A),
    ink = Color(0xFFF3EDE2),
    ink2 = Color(0xFFC6BDAE),
    ink3 = Color(0xFF8E8678),
    brand = Color(0xFFF0603F),
    positive = Color(0xFF7FB98C),
    danger = Color(0xFFF2B8B5),
    isDark = true,
)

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
