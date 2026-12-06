package com.firatnexus.vitrin.ui.components

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Constraints

/**
 * One-line "v2.0.1 · 4.1 MB · 3 days ago". Parts keep their order; a part that does not fit is
 * dropped together with its separator, so the line never ends in a dangling "·" and no part is
 * cut in the middle.
 */
@Composable
fun MetaLine(parts: List<String>, style: TextStyle, color: Color, modifier: Modifier = Modifier, separator: String = "  ·  ") {
    val items = parts.filter { it.isNotBlank() }
    Layout(
        modifier = modifier,
        content = {
            items.forEach { Text(it, style = style, color = color, maxLines = 1, softWrap = false) }
            items.forEach { _ -> Text(separator, style = style, color = color, maxLines = 1, softWrap = false) }
        },
    ) { measurables, cons ->
        val n = items.size
        val loose = Constraints(maxHeight = cons.maxHeight)
        val texts = measurables.take(n).map { it.measure(loose) }
        val seps = measurables.drop(n).map { it.measure(loose) }
        val max = if (cons.hasBoundedWidth) cons.maxWidth else Int.MAX_VALUE
        val shown = mutableListOf<Int>()
        var used = 0
        for (i in 0 until n) {
            val extra = texts[i].width + if (shown.isEmpty()) 0 else seps[i].width
            if (used + extra <= max) { shown += i; used += extra }
        }
        val h = (texts.maxOfOrNull { it.height } ?: 0)
        layout(if (cons.hasBoundedWidth && cons.minWidth > used) cons.minWidth else used, h) {
            var x = 0
            shown.forEachIndexed { k, i ->
                if (k > 0) { seps[i].place(x, 0); x += seps[i].width }
                texts[i].place(x, 0); x += texts[i].width
            }
        }
    }
}
