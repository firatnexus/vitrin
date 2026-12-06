package com.firatnexus.vitrin.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import coil.compose.AsyncImage
import com.firatnexus.vitrin.data.AppEntry
import com.firatnexus.vitrin.data.AppMeta
import com.firatnexus.vitrin.ui.theme.SerifFamily
import java.io.File
import kotlin.math.abs

/** Curated hues for generated icons; picked by a stable hash of the repo name. */
private val GeneratedHues = listOf(
    Color(0xFFE0482B), Color(0xFFD9932F), Color(0xFF7D8A35), Color(0xFF3E7B52), Color(0xFF2C7D84),
    Color(0xFF3355C2), Color(0xFF5845B6), Color(0xFF8B3F8E), Color(0xFFC5466B), Color(0xFFB0623C),
)

fun generatedAccent(name: String): Color = GeneratedHues[abs(name.lowercase().hashCode()) % GeneratedHues.size]

fun accentFor(app: AppEntry, meta: AppMeta?): Color = meta?.accent?.let { Color(it) } ?: generatedAccent(app.repo.name)

fun onAccent(accent: Color): Color = if (accent.luminance() > 0.52f) Color(0xFF17140F) else Color(0xFFFFF8EE)

fun Color.lighten(f: Float) = lerp(this, Color.White, f)
fun Color.darken(f: Float) = lerp(this, Color.Black, f)

fun initials(name: String): String {
    val parts = name.split('-', '_', '.', ' ').filter { it.isNotBlank() }
    return when {
        parts.size >= 2 -> "${parts[0].first().uppercaseChar()}${parts[1].first().lowercaseChar()}"
        name.length >= 2 -> "${name[0].uppercaseChar()}${name[1].lowercaseChar()}"
        name.isNotEmpty() -> name.take(1).uppercase()
        else -> "?"
    }
}

@Composable
fun AppIcon(app: AppEntry, meta: AppMeta?, size: Dp, modifier: Modifier = Modifier) {
    val iconFile = remember(meta?.iconPath) { meta?.iconPath?.let(::File)?.takeIf { it.exists() } }
    if (iconFile != null) {
        AsyncImage(
            model = iconFile,
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = modifier.size(size),
        )
    } else {
        LetterIcon(app.repo.name, accentFor(app, meta), size, modifier)
    }
}

/** Generated placeholder: gradient squircle + serif initials + a faint arch (Vitrin motif). */
@Composable
fun LetterIcon(name: String, accent: Color, size: Dp, modifier: Modifier = Modifier) {
    val text = remember(name) { initials(name) }
    val fg = onAccent(accent)
    val fontSize = with(LocalDensity.current) { (size * 0.44f).toSp() }
    Box(modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val r = this.size.minDimension * 0.27f
            drawRoundRect(
                brush = Brush.linearGradient(
                    listOf(accent.lighten(0.18f), accent, accent.darken(0.22f)),
                    start = Offset.Zero, end = Offset(this.size.width, this.size.height),
                ),
                cornerRadius = CornerRadius(r, r),
            )
            val w = this.size.width
            val h = this.size.height
            val arch = Path().apply {
                moveTo(w * 0.24f, h * 1.02f)
                lineTo(w * 0.24f, h * 0.5f)
                cubicTo(w * 0.24f, h * 0.18f, w * 0.76f, h * 0.18f, w * 0.76f, h * 0.5f)
                lineTo(w * 0.76f, h * 1.02f)
            }
            drawPath(arch, fg.copy(alpha = 0.13f), style = Stroke(width = w * 0.035f))
            drawRoundRect(
                color = Color.White.copy(alpha = 0.10f),
                topLeft = Offset(0f, 0f), size = Size(w, h * 0.5f), cornerRadius = CornerRadius(r, r),
            )
        }
        Text(text, style = TextStyle(fontFamily = SerifFamily, fontSize = fontSize, color = fg))
    }
}
