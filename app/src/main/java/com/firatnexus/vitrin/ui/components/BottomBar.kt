package com.firatnexus.vitrin.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.firatnexus.vitrin.ui.theme.LocalReduceMotion
import com.firatnexus.vitrin.ui.theme.Motion
import com.firatnexus.vitrin.ui.theme.V
import com.firatnexus.vitrin.ui.theme.motion
import kotlinx.coroutines.launch
import kotlinx.coroutines.coroutineScope
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

data class TabItem(val label: String, val icon: ImageVector, val badge: Int = 0)

/**
 * Bottom bar with a "liquid" indicator: its two edges ride different springs, so the edge that
 * leads the move stretches ahead and the trailing edge catches up (Prompt Motion technique).
 */
@Composable
fun VitrinBottomBar(items: List<TabItem>, selected: Int, onSelect: (Int) -> Unit) {
    val c = V.colors
    val reduce = LocalReduceMotion.current
    var barSize by remember { mutableStateOf(IntSize.Zero) }
    val left = remember { Animatable(selected.toFloat()) }
    val right = remember { Animatable(selected + 1f) }
    LaunchedEffect(selected) {
        val movingRight = selected > left.value
        coroutineScope {
            if (reduce) {
                left.snapTo(selected.toFloat()); right.snapTo(selected + 1f)
            } else {
                launch { left.animateTo(selected.toFloat(), if (movingRight) Motion.trailingEdge() else Motion.leadingEdge()) }
                launch { right.animateTo(selected + 1f, if (movingRight) Motion.leadingEdge() else Motion.trailingEdge()) }
            }
        }
    }
    val inset = with(LocalDensity.current) { 10.dp.toPx() }
    Column(Modifier.fillMaxWidth().background(c.canvas)) {
        Hairline()
        Box(
            Modifier
                .fillMaxWidth()
                .height(66.dp)
                .onSizeChanged { barSize = it }
                .drawBehind {
                    if (barSize.width > 0) {
                        val slot = size.width / items.size
                        val l = left.value * slot + inset
                        val r = right.value * slot - inset
                        val top = 9.dp.toPx()
                        drawRoundRect(
                            color = c.ink.copy(alpha = if (c.isDark) 0.10f else 0.07f),
                            topLeft = Offset(l, top),
                            size = Size((r - l).coerceAtLeast(0f), size.height - top * 2),
                            cornerRadius = CornerRadius(size.height),
                        )
                    }
                },
        ) {
            Row(Modifier.fillMaxWidth().fillMaxHeight()) {
                items.forEachIndexed { i, item ->
                    val active = i == selected
                    val tint by animateColorAsState(if (active) c.ink else c.ink3, motion(Motion.fade(180)), label = "tint")
                    val lift by animateFloatAsState(if (active) 1f else 0f, motion(Motion.morph()), label = "lift")
                    Column(
                        Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clickable(remember { MutableInteractionSource() }, indication = null, role = Role.Tab) { onSelect(i) }
                            .semantics { this.selected = active },
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = androidx.compose.foundation.layout.Arrangement.Center,
                    ) {
                        Box {
                            Icon(
                                item.icon, contentDescription = null, tint = tint,
                                modifier = Modifier.size(24.dp).graphicsLayer {
                                    val s = 1f + 0.08f * lift
                                    scaleX = s; scaleY = s
                                    translationY = -1.5.dp.toPx() * lift
                                },
                            )
                            if (item.badge > 0) {
                                Box(
                                    Modifier.align(Alignment.TopEnd).offset(x = 7.dp, y = (-3).dp)
                                        .clip(RoundedCornerShape(50)).background(c.brand)
                                        .padding(horizontal = 5.dp, vertical = 1.dp),
                                ) {
                                    Text(
                                        if (item.badge > 9) "9+" else item.badge.toString(),
                                        style = V.type.label.copy(fontSize = V.type.label.fontSize * 0.85f, letterSpacing = V.type.label.letterSpacing * 0f),
                                        color = androidx.compose.ui.graphics.Color(0xFFFFF8EE),
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.height(3.dp))
                        Text(item.label, style = V.type.bodySmall.copy(fontSize = V.type.bodySmall.fontSize * 0.88f), color = tint, maxLines = 1)
                    }
                }
            }
        }
        Spacer(Modifier.windowInsetsPadding(WindowInsets.navigationBars).width(1.dp))
    }
}
