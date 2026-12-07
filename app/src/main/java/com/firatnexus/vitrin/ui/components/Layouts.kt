package com.firatnexus.vitrin.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.statusBars
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.firatnexus.vitrin.ui.theme.V
import com.firatnexus.vitrin.ui.theme.VitrinColors

/**
 * Buttons side by side when they fit at their natural single-line width; otherwise stacked,
 * each full width. Never wraps a label onto a second line.
 */
@Composable
fun ButtonGroup(modifier: Modifier = Modifier, spacing: Dp = 10.dp, content: @Composable () -> Unit) {
    Layout(content, modifier) { ms, cs ->
        val gap = spacing.roundToPx()
        val maxW = if (cs.hasBoundedWidth) cs.maxWidth else Int.MAX_VALUE
        val natural = ms.map { it.maxIntrinsicWidth(Constraints.Infinity) }
        val fits = natural.sum() + gap * (ms.size - 1).coerceAtLeast(0) <= maxW
        if (fits) {
            val ps = ms.mapIndexed { i, m -> m.measure(Constraints(minWidth = natural[i], maxWidth = natural[i])) }
            val h = ps.maxOfOrNull { it.height } ?: 0
            val w = ps.sumOf { it.width } + gap * (ps.size - 1).coerceAtLeast(0)
            layout(w.coerceIn(cs.minWidth, maxW), h) {
                var x = 0
                ps.forEach { p -> p.placeRelative(x, (h - p.height) / 2); x += p.width + gap }
            }
        } else {
            val ps = ms.map { it.measure(Constraints.fixedWidth(maxW)) }
            val h = ps.sumOf { it.height } + gap * (ps.size - 1).coerceAtLeast(0)
            layout(maxW, h) {
                var y = 0
                ps.forEach { p -> p.placeRelative(0, y); y += p.height + gap }
            }
        }
    }
}

/** Switch colours: on = brand fill, off = clear outline + thumb in ink3 (≥ 3:1, see ContrastTest). */
object SwitchColors {
    fun onTrack(c: VitrinColors) = c.brand
    fun onThumb(c: VitrinColors) = c.onBrand
    fun offTrack(c: VitrinColors) = c.surface
    fun offOutline(c: VitrinColors) = c.ink3
}

@Composable
fun VitrinSwitch(checked: Boolean, onCheckedChange: ((Boolean) -> Unit)?, modifier: Modifier = Modifier) {
    val c = V.colors
    Switch(
        checked = checked, onCheckedChange = onCheckedChange, modifier = modifier,
        colors = SwitchDefaults.colors(
            checkedTrackColor = SwitchColors.onTrack(c), checkedThumbColor = SwitchColors.onThumb(c),
            checkedBorderColor = SwitchColors.onTrack(c), checkedIconColor = SwitchColors.onTrack(c),
            uncheckedTrackColor = SwitchColors.offTrack(c), uncheckedThumbColor = SwitchColors.offOutline(c),
            uncheckedBorderColor = SwitchColors.offOutline(c), uncheckedIconColor = SwitchColors.offTrack(c),
        ),
    )
}

/**
 * Soft canvas-coloured veil under the (transparent, edge-to-edge) status bar so scrolled content
 * fades out instead of colliding with the clock and icons.
 */
@Composable
fun StatusBarScrim(modifier: Modifier = Modifier, tail: Dp = 28.dp, alpha: Float = 1f) {
    val top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val total = top + tail
    val c = V.colors.canvas
    val solid = if (total.value > 0f) top.value / total.value else 0f
    Box(
        modifier.fillMaxWidth().height(total).background(
            Brush.verticalGradient(
                0f to c.copy(alpha = 0.96f * alpha),
                solid to c.copy(alpha = 0.86f * alpha),
                (solid + (1f - solid) * 0.55f) to c.copy(alpha = 0.35f * alpha),
                1f to Color.Transparent,
            ),
        ),
    )
}
