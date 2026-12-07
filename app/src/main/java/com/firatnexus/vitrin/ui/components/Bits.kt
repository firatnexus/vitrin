package com.firatnexus.vitrin.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.firatnexus.vitrin.ui.theme.LocalReduceMotion
import com.firatnexus.vitrin.ui.theme.Space
import com.firatnexus.vitrin.ui.theme.V
import com.firatnexus.vitrin.ui.theme.readableOn
import androidx.compose.ui.graphics.lerp as lerpColor

/**
 * Locale-aware upper case for UI labels: Turkish needs Locale("tr") so that i → İ and ı → I
 * (YENİ, DAKİKA, İLE, EŞİTLENDİ). Other languages use the active UI locale.
 */
@Composable
@androidx.compose.runtime.ReadOnlyComposable
fun uiUpper(text: String, localized: Boolean = true): String {
    val loc = androidx.compose.ui.platform.LocalConfiguration.current.locales[0] ?: java.util.Locale.getDefault()
    // Turkish casing only for Turkish UI strings; dynamic text (app names, tags) uses ROOT casing.
    return com.firatnexus.vitrin.util.Upper.apply(text, turkish = localized && (loc.language == "tr" || loc.language == "az"))
}

@Composable
fun Kicker(text: String, modifier: Modifier = Modifier, color: Color = V.colors.ink3, localized: Boolean = true) {
    Text(uiUpper(text, localized), style = V.type.label, color = color, modifier = modifier, maxLines = 1, softWrap = false, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
}

enum class TagKind { New, Update, Private, Pre, Neutral }

@Composable
fun Tag(text: String, kind: TagKind, accent: Color = V.colors.brand, onDark: Boolean = false, modifier: Modifier = Modifier) {
    val c = V.colors
    val (bg, fg, stroke) = when (kind) {
        TagKind.New -> Triple(c.fresh, c.onFresh, Color.Transparent)
        TagKind.Update -> Triple(accent.copy(alpha = 0.14f), accent.readableOn(lerpColor(c.surface, accent, 0.14f)), Color.Transparent)
        TagKind.Private, TagKind.Pre, TagKind.Neutral ->
            if (onDark) Triple(Color.Transparent, Color(0xFFFFF8EE), Color.White.copy(alpha = 0.4f))
            else Triple(Color.Transparent, c.ink2, c.hairline)
    }
    // Never wraps or shortens: the row gives the name the flexible space instead (item 3).
    Text(
        uiUpper(text),
        style = V.type.label.copy(fontSize = V.type.label.fontSize * 0.92f),
        color = fg,
        maxLines = 1,
        softWrap = false,
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(bg)
            .border(1.dp, stroke, RoundedCornerShape(50))
            .padding(horizontal = 8.dp, vertical = 3.dp),
    )
}

@Composable
fun VersionBadge(version: String, onDark: Boolean = false) {
    val c = V.colors
    Text(
        version,
        style = V.type.mono.copy(fontSize = V.type.mono.fontSize * 0.95f),
        color = if (onDark) Color(0xFFFFF8EE) else c.ink,
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(if (onDark) Color.White.copy(alpha = 0.16f) else c.surfaceAlt)
            .padding(horizontal = 7.dp, vertical = 2.dp),
    )
}

@Composable
fun Hairline(modifier: Modifier = Modifier) {
    Box(modifier.fillMaxWidth().height(1.dp).background(V.colors.hairline))
}

@Composable
fun SectionHeader(title: String, kicker: String?, modifier: Modifier = Modifier, trailing: (@Composable () -> Unit)? = null) {
    Row(
        modifier.fillMaxWidth().padding(horizontal = Space.gutter),
        verticalAlignment = Alignment.Bottom,
    ) {
        Column(Modifier.weight(1f)) {
            if (kicker != null) {
                Kicker(kicker)
                Spacer(Modifier.height(6.dp))
            }
            Text(title, style = V.type.title, color = V.colors.ink)
        }
        trailing?.invoke()
    }
}

@Composable
fun TextAction(text: String, onClick: () -> Unit, color: Color = V.colors.ink, modifier: Modifier = Modifier) {
    Text(
        text,
        style = V.type.button,
        color = color,
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
    )
}

@Composable
fun PillButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, filled: Boolean = true, color: Color = V.colors.ink) {
    val c = V.colors
    Box(
        modifier
            .clip(RoundedCornerShape(50))
            .then(if (filled) Modifier.background(accessibleFill(color)) else Modifier.border(1.dp, c.hairline, RoundedCornerShape(50)))
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 13.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, style = V.type.button, color = if (filled) onAccent(color) else c.ink, maxLines = 1, softWrap = false, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
    }
}

enum class Illustration { Empty, Done, Offline, Error, Gallery }

/** Small looping line illustration built on the Vitrin arch. Static when motion is reduced. */
@Composable
fun ArchIllustration(kind: Illustration, modifier: Modifier = Modifier) {
    val c = V.colors
    val reduce = LocalReduceMotion.current
    val t = rememberInfiniteTransition(label = "ill")
    val bob by t.animateFloat(0f, 1f, infiniteRepeatable(tween(2200, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "bob")
    val phase = if (reduce) 0.5f else bob
    Canvas(modifier.size(132.dp, 120.dp)) {
        val w = size.width
        val h = size.height
        val sw = 2.dp.toPx()
        val archL = w * 0.26f
        val archR = w * 0.74f
        val base = h * 0.80f
        val arch = Path().apply {
            moveTo(archL, base)
            lineTo(archL, h * 0.42f)
            cubicTo(archL, h * 0.06f, archR, h * 0.06f, archR, h * 0.42f)
            lineTo(archR, base)
        }
        drawPath(arch, c.ink2, style = Stroke(sw, cap = StrokeCap.Round, join = StrokeJoin.Round))
        drawLine(c.ink2, Offset(w * 0.14f, base + 6.dp.toPx()), Offset(w * 0.86f, base + 6.dp.toPx()), sw, StrokeCap.Round)
        val cx = w / 2
        when (kind) {
            Illustration.Empty -> {
                val y = h * 0.52f - phase * 8.dp.toPx()
                val s = 9.dp.toPx()
                val d = Path().apply { moveTo(cx, y - s); lineTo(cx + s, y); lineTo(cx, y + s); lineTo(cx - s, y); close() }
                drawPath(d, c.brand)
                drawLine(c.hairline, Offset(cx - 10.dp.toPx() * (1 - phase * 0.4f), base - 4.dp.toPx()), Offset(cx + 10.dp.toPx() * (1 - phase * 0.4f), base - 4.dp.toPx()), sw, StrokeCap.Round)
            }
            Illustration.Done -> {
                val p = Path().apply {
                    moveTo(cx - 12.dp.toPx(), h * 0.52f)
                    lineTo(cx - 3.dp.toPx(), h * 0.61f)
                    lineTo(cx + 13.dp.toPx(), h * 0.43f)
                }
                drawPath(p, c.positive, style = Stroke(3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
                drawCircle(c.brand, 3.dp.toPx() * (0.6f + phase * 0.6f), Offset(cx + 20.dp.toPx(), h * 0.30f))
            }
            Illustration.Offline -> {
                val amp = 5.dp.toPx() * (0.4f + phase)
                val p = Path().apply {
                    moveTo(cx - 16.dp.toPx(), h * 0.52f)
                    cubicTo(cx - 8.dp.toPx(), h * 0.52f - amp, cx - 4.dp.toPx(), h * 0.52f + amp, cx, h * 0.52f)
                    cubicTo(cx + 4.dp.toPx(), h * 0.52f - amp, cx + 8.dp.toPx(), h * 0.52f + amp, cx + 16.dp.toPx(), h * 0.52f)
                }
                drawPath(p, c.ink3, style = Stroke(sw, cap = StrokeCap.Round))
            }
            Illustration.Error -> {
                drawLine(c.brand, Offset(cx, h * 0.40f), Offset(cx, h * 0.58f), 3.dp.toPx(), StrokeCap.Round)
                drawCircle(c.brand, 2.2.dp.toPx(), Offset(cx, h * 0.66f + phase * 2.dp.toPx()))
            }
            Illustration.Gallery -> {
                val fw = 14.dp.toPx(); val fh = 24.dp.toPx()
                for (i in -1..1) {
                    val x = cx + i * (fw + 4.dp.toPx()) - fw / 2
                    val y = h * 0.42f + (if (i == 0) -phase * 5.dp.toPx() else 0f)
                    drawRoundRect(
                        if (i == 0) c.brand.copy(alpha = 0.85f) else c.hairline,
                        Offset(x, y), androidx.compose.ui.geometry.Size(fw, fh),
                        androidx.compose.ui.geometry.CornerRadius(3.dp.toPx()),
                    )
                }
            }
        }
    }
}

@Composable
fun EmptyState(kind: Illustration, title: String, body: String?, modifier: Modifier = Modifier, action: (@Composable () -> Unit)? = null) {
    Column(
        modifier.fillMaxWidth().padding(horizontal = Space.gutter, vertical = Space.xxl),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Space.m),
    ) {
        ArchIllustration(kind)
        Text(title, style = V.type.titleSmall, color = V.colors.ink, textAlign = TextAlign.Center)
        if (body != null) Text(body, style = V.type.bodySmall, color = V.colors.ink2, textAlign = TextAlign.Center, modifier = Modifier.width(300.dp))
        if (action != null) {
            Spacer(Modifier.height(4.dp))
            action()
        }
    }
}
