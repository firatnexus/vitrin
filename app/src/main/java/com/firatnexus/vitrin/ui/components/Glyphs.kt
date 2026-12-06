package com.firatnexus.vitrin.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathBuilder
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/** Hand-drawn 24dp line glyphs (1.7 stroke) so the tab bar matches the logo's arch language. */
object Glyphs {
    private fun glyph(name: String, block: PathBuilder.() -> Unit): ImageVector =
        ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f).path(
            stroke = SolidColor(Color.Black), strokeLineWidth = 1.7f,
            strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round, fill = null,
            pathBuilder = block,
        ).build()

    val Discover = glyph("discover") {
        // arch window + shelf
        moveTo(6f, 18f); lineTo(6f, 10.5f)
        curveTo(6f, 4.8f, 18f, 4.8f, 18f, 10.5f); lineTo(18f, 18f)
        moveTo(4f, 20.5f); lineTo(20f, 20.5f)
        moveTo(9.5f, 11f); lineTo(12f, 15.5f); lineTo(14.5f, 11f)
    }

    val Updates = glyph("updates") {
        moveTo(19.5f, 12f)
        curveTo(19.5f, 16.1f, 16.1f, 19.5f, 12f, 19.5f)
        curveTo(9.6f, 19.5f, 7.5f, 18.4f, 6.1f, 16.6f)
        moveTo(4.5f, 12f)
        curveTo(4.5f, 7.9f, 7.9f, 4.5f, 12f, 4.5f)
        curveTo(14.4f, 4.5f, 16.5f, 5.6f, 17.9f, 7.4f)
        moveTo(18.2f, 3.8f); lineTo(18.2f, 7.6f); lineTo(14.4f, 7.6f)
        moveTo(5.8f, 20.2f); lineTo(5.8f, 16.4f); lineTo(9.6f, 16.4f)
    }

    val Installed = glyph("installed") {
        moveTo(5f, 8f); lineTo(12f, 4.5f); lineTo(19f, 8f); lineTo(19f, 16f); lineTo(12f, 19.5f); lineTo(5f, 16f); close()
        moveTo(5f, 8f); lineTo(12f, 11.5f); lineTo(19f, 8f)
        moveTo(12f, 11.5f); lineTo(12f, 19.5f)
    }

    val Settings = glyph("settings") {
        moveTo(4f, 7f); lineTo(20f, 7f)
        moveTo(4f, 12f); lineTo(20f, 12f)
        moveTo(4f, 17f); lineTo(20f, 17f)
        moveTo(9f, 5.2f); lineTo(9f, 8.8f)
        moveTo(15f, 10.2f); lineTo(15f, 13.8f)
        moveTo(7f, 15.2f); lineTo(7f, 18.8f)
    }

    val Back = glyph("back") {
        moveTo(14.5f, 5.5f); lineTo(8f, 12f); lineTo(14.5f, 18.5f)
    }

    val External = glyph("external") {
        moveTo(13.5f, 5f); lineTo(19f, 5f); lineTo(19f, 10.5f)
        moveTo(19f, 5f); lineTo(11f, 13f)
        moveTo(17f, 14f); lineTo(17f, 19f); lineTo(5f, 19f); lineTo(5f, 7f); lineTo(10f, 7f)
    }

    val Chevron = glyph("chevron") {
        moveTo(7f, 10f); lineTo(12f, 15f); lineTo(17f, 10f)
    }

    val Refresh = Updates
}
