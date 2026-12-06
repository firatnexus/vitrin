package com.firatnexus.vitrin.ui.components

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.BoundsTransform
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.spring
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import com.firatnexus.vitrin.ui.theme.LocalReduceMotion

val LocalSharedScope = compositionLocalOf<SharedTransitionScope?> { null }
val LocalNavScope = compositionLocalOf<AnimatedVisibilityScope?> { null }

private val glideBounds = BoundsTransform { _, _ -> spring(dampingRatio = 0.86f, stiffness = 340f) }

/** Shared element for icons (identical content, flows and grows). */
fun Modifier.sharedIcon(key: String): Modifier = composed {
    val s = LocalSharedScope.current
    val a = LocalNavScope.current
    if (s == null || a == null || LocalReduceMotion.current) return@composed this
    with(s) { this@composed.sharedElement(rememberSharedContentState("icon-$key"), a, boundsTransform = glideBounds) }
}

/** Shared bounds for titles (different text styles: scaled to bounds while flowing). */
fun Modifier.sharedTitle(key: String): Modifier = composed {
    val s = LocalSharedScope.current
    val a = LocalNavScope.current
    if (s == null || a == null || LocalReduceMotion.current) return@composed this
    with(s) {
        this@composed.sharedBounds(
            rememberSharedContentState("title-$key"), a,
            boundsTransform = glideBounds,
            resizeMode = SharedTransitionScope.ResizeMode.ScaleToBounds(),
        )
    }
}
