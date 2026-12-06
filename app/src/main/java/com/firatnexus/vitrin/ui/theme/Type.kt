package com.firatnexus.vitrin.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.firatnexus.vitrin.R

val SerifFamily = FontFamily(
    Font(R.font.instrument_serif, FontWeight.Normal, FontStyle.Normal),
    Font(R.font.instrument_serif_italic, FontWeight.Normal, FontStyle.Italic),
)

@OptIn(ExperimentalTextApi::class)
private fun sans(w: Int) = Font(
    R.font.instrument_sans, FontWeight(w), FontStyle.Normal,
    variationSettings = FontVariation.Settings(FontVariation.weight(w)),
)

@OptIn(ExperimentalTextApi::class)
private fun mono(w: Int) = Font(
    R.font.jetbrains_mono, FontWeight(w), FontStyle.Normal,
    variationSettings = FontVariation.Settings(FontVariation.weight(w)),
)

val SansFamily = FontFamily(sans(400), sans(500), sans(600), sans(700))
val MonoFamily = FontFamily(mono(400), mono(500), mono(600))

private val tight = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.None)

@Immutable
data class VitrinType(
    val display: TextStyle = TextStyle(fontFamily = SerifFamily, fontSize = 56.sp, lineHeight = 56.sp, letterSpacing = (-0.02).em, lineHeightStyle = tight),
    val headline: TextStyle = TextStyle(fontFamily = SerifFamily, fontSize = 40.sp, lineHeight = 42.sp, letterSpacing = (-0.015).em, lineHeightStyle = tight),
    val title: TextStyle = TextStyle(fontFamily = SerifFamily, fontSize = 28.sp, lineHeight = 32.sp, letterSpacing = (-0.01).em),
    val titleSmall: TextStyle = TextStyle(fontFamily = SerifFamily, fontSize = 22.sp, lineHeight = 26.sp),
    val subtitle: TextStyle = TextStyle(fontFamily = SansFamily, fontWeight = FontWeight(600), fontSize = 16.sp, lineHeight = 22.sp, letterSpacing = (-0.005).em),
    val body: TextStyle = TextStyle(fontFamily = SansFamily, fontWeight = FontWeight(400), fontSize = 15.sp, lineHeight = 23.sp),
    val bodySmall: TextStyle = TextStyle(fontFamily = SansFamily, fontWeight = FontWeight(400), fontSize = 13.sp, lineHeight = 19.sp),
    val button: TextStyle = TextStyle(fontFamily = SansFamily, fontWeight = FontWeight(600), fontSize = 15.sp, lineHeight = 18.sp, letterSpacing = 0.01.em),
    /** Mono micro-label, always UPPERCASE in the UI. */
    val label: TextStyle = TextStyle(fontFamily = MonoFamily, fontWeight = FontWeight(500), fontSize = 11.sp, lineHeight = 14.sp, letterSpacing = 0.12.em),
    val mono: TextStyle = TextStyle(fontFamily = MonoFamily, fontWeight = FontWeight(400), fontSize = 12.sp, lineHeight = 17.sp),
)

val LocalVitrinType = staticCompositionLocalOf { VitrinType() }
