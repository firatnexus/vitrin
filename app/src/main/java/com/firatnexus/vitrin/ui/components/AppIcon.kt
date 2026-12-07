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
import androidx.compose.ui.graphics.toArgb
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import coil.request.ImageRequest
import com.firatnexus.vitrin.ui.theme.Contrast
import com.firatnexus.vitrin.ui.theme.Radius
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
    Color(0xFFF04A26), Color(0xFFEE9A1C), Color(0xFF8A9A1E), Color(0xFF2E9A57), Color(0xFF14929C),
    Color(0xFF2F5BE0), Color(0xFF6A43D6), Color(0xFFA63AA8), Color(0xFFE03C6E), Color(0xFFCF6A2E),
)

fun generatedAccent(name: String): Color = GeneratedHues[abs(name.lowercase().hashCode()) % GeneratedHues.size]

/** App accent from its icon (or the repo-name hue), pushed by the palette's saturation factor. */
@Composable
@androidx.compose.runtime.ReadOnlyComposable
fun accentFor(app: AppEntry, meta: AppMeta?): Color {
    val base = meta?.accent?.let { Color(it) } ?: generatedAccent(app.repo.name)
    val f = com.firatnexus.vitrin.ui.theme.V.colors.accentSaturation
    return if (f == 1f) base else Color(Contrast.saturate(base.toArgb(), f))
}

/** Label colour for text on an accent fill; pair it with [accessibleFill] for AA 4.5:1. */
fun onAccent(accent: Color): Color = Color(Contrast.fillPair(accent.toArgb()).second)

/** The accent nudged (lighter or darker) just enough for its label to reach 4.5:1. */
fun accessibleFill(accent: Color): Color = Color(Contrast.fillPair(accent.toArgb()).first)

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

/**
 * Real icon when one was found (installed app → repo file → release APK, see RepoAssets), else
 * the generated letter icon. Adaptive icons were rendered full-bleed (unmasked) and are clipped
 * to the Vitrin squircle here; legacy bitmaps are drawn as-is so their own shape is kept.
 */
@Composable
fun AppIcon(app: AppEntry, meta: AppMeta?, size: Dp, modifier: Modifier = Modifier) {
    val iconFile = remember(meta?.iconPath, meta?.iconStamp) { meta?.iconPath?.let(::File)?.takeIf { it.exists() } }
    if (iconFile != null) {
        val ctx = LocalContext.current
        // One cache key per icon regardless of the drawn size: the list (52 dp) and the detail
        // header (120 dp) hit the same memory entry, so the shared-element transition never
        // waits on a decode (that reload was the visible hitch in v0.1.0). Files are ≤ 192 px.
        val cacheKey = "icon:${iconFile.path}:${meta?.iconStamp}:${iconFile.lastModified()}"
        val request = remember(cacheKey) {
            ImageRequest.Builder(ctx).data(iconFile).size(coil.size.Size.ORIGINAL)
                .memoryCacheKey(cacheKey).placeholderMemoryCacheKey(cacheKey)
                .crossfade(false).build()
        }
        val shape = if (meta?.iconFullBleed == true) Modifier.clip(RoundedCornerShape(size * Radius.iconFraction)) else Modifier
        AsyncImage(
            model = request,
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = modifier.size(size).then(shape),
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
