package com.firatnexus.vitrin.ui.components

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.firatnexus.vitrin.ui.theme.Motion
import com.firatnexus.vitrin.ui.theme.V
import com.firatnexus.vitrin.ui.theme.motion

@Composable
fun Segmented(options: List<String>, selected: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
    val c = V.colors
    BoxWithConstraints(
        modifier.fillMaxWidth().height(42.dp).clip(RoundedCornerShape(50)).background(c.surfaceAlt).padding(3.dp),
    ) {
        val w = maxWidth / options.size
        val x = animateDpAsState(w * selected, motion(Motion.settle()), label = "seg")
        // Lambda offset: the slide only re-places the pill (layout phase), no recomposition per frame.
        Box(Modifier.offset { androidx.compose.ui.unit.IntOffset(x.value.roundToPx(), 0) }.width(w).fillMaxHeight().clip(RoundedCornerShape(50)).background(c.surface))
        Row(Modifier.fillMaxWidth().fillMaxHeight()) {
            options.forEachIndexed { i, o ->
                Box(
                    Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(50))
                        .clickable(role = Role.RadioButton) { onSelect(i) }
                        .semantics { this.selected = i == selected },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(o, style = V.type.bodySmall.copy(fontWeight = androidx.compose.ui.text.font.FontWeight(600)), color = if (i == selected) c.ink else c.ink2, maxLines = 1)
                }
            }
        }
    }
}
