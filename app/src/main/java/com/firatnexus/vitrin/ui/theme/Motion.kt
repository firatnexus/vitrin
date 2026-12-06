package com.firatnexus.vitrin.ui.theme

import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf

val LocalReduceMotion = staticCompositionLocalOf { false }

/**
 * Motion tokens (docs/DESIGN.md §Motion). Springs everywhere, at most a small overshoot.
 * Every helper collapses to snap()/short fades when "reduce motion" is on.
 */
object Motion {
    const val STAGGER_MS = 45
    const val STAGGER_MAX = 8

    /** Layout / position changes. */
    fun <T> settle(): FiniteAnimationSpec<T> = spring(dampingRatio = 0.86f, stiffness = 380f)
    /** Button morphs: a touch of overshoot. */
    fun <T> morph(): FiniteAnimationSpec<T> = spring(dampingRatio = 0.68f, stiffness = 520f)
    /** Large surfaces (shared element, header). */
    fun <T> glide(): FiniteAnimationSpec<T> = spring(dampingRatio = 0.9f, stiffness = Spring.StiffnessMediumLow)
    /** Tab indicator edges: the leading edge is stiffer than the trailing one -> liquid stretch. */
    fun <T> leadingEdge(): FiniteAnimationSpec<T> = spring(dampingRatio = 0.8f, stiffness = 900f)
    fun <T> trailingEdge(): FiniteAnimationSpec<T> = spring(dampingRatio = 0.85f, stiffness = 260f)
    fun <T> fade(ms: Int = 200): FiniteAnimationSpec<T> = tween(ms)
}

@Composable
@ReadOnlyComposable
fun <T> motion(spec: FiniteAnimationSpec<T>): FiniteAnimationSpec<T> =
    if (LocalReduceMotion.current) snap() else spec

@Composable
@ReadOnlyComposable
fun <T> motionAny(spec: AnimationSpec<T>): AnimationSpec<T> =
    if (LocalReduceMotion.current) snap() else spec
