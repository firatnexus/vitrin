package com.firatnexus.vitrin.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.firatnexus.vitrin.ui.theme.LocalReduceMotion
import com.firatnexus.vitrin.ui.theme.Motion
import com.firatnexus.vitrin.ui.theme.V
import kotlinx.coroutines.delay

/**
 * Staggered entrance. [played] remembers which keys already animated so items do not replay
 * when they scroll back into view.
 */
fun Modifier.enterStagger(key: Any, index: Int, played: MutableSet<Any>): Modifier = composed {
    val reduce = LocalReduceMotion.current
    val skip = remember(key) { reduce || key in played }
    val p = remember(key) { Animatable(if (skip) 1f else 0f) }
    val dy = with(LocalDensity.current) { 22.dp.toPx() }
    LaunchedEffect(key) {
        if (!skip) {
            played += key
            delay((index.coerceAtMost(Motion.STAGGER_MAX) * Motion.STAGGER_MS).toLong())
            p.animateTo(1f, spring(dampingRatio = 0.9f, stiffness = 210f))
        }
    }
    graphicsLayer {
        alpha = p.value
        translationY = (1f - p.value) * dy
    }
}

/** Shimmer sweep for loading skeletons. Static tone when motion is reduced. */
fun Modifier.shimmer(): Modifier = composed {
    val c = V.colors
    val reduce = LocalReduceMotion.current
    if (reduce) return@composed background(c.surfaceAlt)
    val t = rememberInfiniteTransition(label = "shimmer")
    val x by t.animateFloat(
        initialValue = -1f, targetValue = 2f,
        animationSpec = infiniteRepeatable(tween(1400, easing = LinearEasing), RepeatMode.Restart), label = "x",
    )
    drawWithCache {
        onDrawBehind {
            val w = size.width
            val brush = Brush.linearGradient(
                listOf(c.surfaceAlt, c.surface.copy(alpha = 0.9f), c.surfaceAlt),
                start = Offset(w * x - w * 0.6f, 0f), end = Offset(w * x, size.height),
            )
            drawRect(brush)
        }
    }
}

@Composable
fun Skeleton(width: Dp, height: Dp, shape: Shape, modifier: Modifier = Modifier) {
    Box(modifier.size(width, height).clip(shape).shimmer())
}
