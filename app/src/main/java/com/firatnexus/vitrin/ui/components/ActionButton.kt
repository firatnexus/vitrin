package com.firatnexus.vitrin.ui.components

import android.os.Build
import android.view.HapticFeedbackConstants
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.firatnexus.vitrin.R
import com.firatnexus.vitrin.data.AppStatus
import com.firatnexus.vitrin.install.TaskState
import com.firatnexus.vitrin.ui.theme.LocalReduceMotion
import com.firatnexus.vitrin.ui.theme.Motion
import com.firatnexus.vitrin.ui.theme.V
import com.firatnexus.vitrin.ui.theme.motion
import kotlin.math.cos
import kotlin.math.sin

sealed class ButtonModel {
    data object Get : ButtonModel()
    data object Update : ButtonModel()
    data object Open : ButtonModel()
    data class Progress(val value: Float) : ButtonModel()
    data object Busy : ButtonModel()
    data object Install : ButtonModel()
    data object Retry : ButtonModel()

    val isRing get() = this is Progress || this is Busy
}

fun buttonModel(status: AppStatus, task: TaskState?): ButtonModel = when (task) {
    is TaskState.Downloading -> ButtonModel.Progress(task.progress)
    TaskState.Verifying, TaskState.Installing -> ButtonModel.Busy
    is TaskState.Ready -> ButtonModel.Install
    TaskState.Success -> ButtonModel.Open
    is TaskState.Failed -> ButtonModel.Retry
    else -> when (status) {
        AppStatus.NotInstalled -> ButtonModel.Get
        AppStatus.UpdateAvailable -> ButtonModel.Update
        AppStatus.Installed -> ButtonModel.Open
    }
}

enum class ButtonSize { Compact, Large }

/**
 * The store's main action. One continuous shape that morphs: pill "Get" -> progress ring ->
 * pill "Install" -> tonal "Open". Each change: spring + light haptic. [celebrate] plays a small
 * burst once (successful install).
 */
@Composable
fun ActionButton(
    model: ButtonModel,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: ButtonSize = ButtonSize.Compact,
    celebrate: Boolean = false,
    onDark: Boolean = false,
    /** Solid fill for the tonal states on a hero card (makes "Open" prominent). */
    heroFill: Color? = null,
) {
    val c = V.colors
    val reduce = LocalReduceMotion.current
    val view = LocalView.current
    val h = if (size == ButtonSize.Large) 52.dp else 36.dp
    val pillW = if (size == ButtonSize.Large) 148.dp else 84.dp
    val width by animateDpAsState(if (model.isRing) h else pillW, motion(Motion.morph()), label = "w")

    val tonal = model is ButtonModel.Open
    val strong = model is ButtonModel.Install
    val bg by animateColorAsState(
        when {
            model.isRing -> Color.Transparent
            heroFill != null -> heroFill
            tonal -> if (onDark) Color.White.copy(alpha = 0.18f) else c.surfaceAlt
            strong -> if (onDark) Color(0xFFFFF8EE) else c.ink
            else -> accessibleFill(accent)
        },
        motion(tween(220)), label = "bg",
    )
    val fg = when {
        heroFill != null -> Color(com.firatnexus.vitrin.ui.theme.Contrast.ensure(accent.darken(0.35f).toArgb(), heroFill.toArgb()))
        tonal -> if (onDark) Color(0xFFFFF8EE) else c.ink
        strong -> if (onDark) Color(0xFF17140F) else c.canvas
        else -> onAccent(accent)
    }

    // Haptic on every state change (not on first composition).
    val first = remember { booleanArrayOf(true) }
    val kind = model::class
    LaunchedEffect(kind) {
        if (first[0]) { first[0] = false; return@LaunchedEffect }
        val constant = when {
            model is ButtonModel.Open && Build.VERSION.SDK_INT >= 30 -> HapticFeedbackConstants.CONFIRM
            model is ButtonModel.Retry && Build.VERSION.SDK_INT >= 30 -> HapticFeedbackConstants.REJECT
            else -> HapticFeedbackConstants.CLOCK_TICK
        }
        view.performHapticFeedback(constant)
    }

    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val bump = remember { Animatable(1f) }
    val burst = remember { Animatable(0f) }
    LaunchedEffect(celebrate) {
        if (celebrate && !reduce) {
            burst.snapTo(0f)
            bump.animateTo(1.08f, spring(dampingRatio = 0.5f, stiffness = 900f))
            bump.animateTo(1f, spring(dampingRatio = 0.6f, stiffness = 400f))
        }
    }
    LaunchedEffect(celebrate) {
        if (celebrate && !reduce) burst.animateTo(1f, tween(720))
    }
    val pressScale by animateFloatAsState(if (pressed) 0.95f else 1f, motion(Motion.settle()), label = "press")

    val label = when (model) {
        ButtonModel.Get -> stringResource(R.string.action_get)
        ButtonModel.Update -> stringResource(R.string.action_update)
        ButtonModel.Open -> stringResource(R.string.action_open)
        ButtonModel.Install -> stringResource(R.string.action_install)
        ButtonModel.Retry -> stringResource(R.string.action_retry)
        is ButtonModel.Progress -> stringResource(R.string.action_cancel_download)
        ButtonModel.Busy -> stringResource(R.string.action_working)
    }

    Box(
        modifier
            .width(pillW)
            .height(h),
        contentAlignment = if (size == ButtonSize.Large) Alignment.CenterStart else Alignment.CenterEnd,
    ) {
        // Celebration: a few warm dots flying out, then fading. Deliberately small.
        if (celebrate && !reduce && burst.value in 0.001f..0.999f) {
            Canvas(Modifier.fillMaxSize()) {
                val cx = if (size == ButtonSize.Large) width.toPx() / 2f else this.size.width - width.toPx() / 2f
                val center = Offset(cx, this.size.height / 2f)
                val t = burst.value
                val n = 10
                for (i in 0 until n) {
                    val a = (i / n.toFloat()) * 6.2832f + 0.3f
                    val dist = (h.toPx() * 0.55f) + t * h.toPx() * 0.75f
                    val col = if (i % 2 == 0) accent else c.brand
                    drawCircle(
                        col.copy(alpha = (1f - t).coerceIn(0f, 1f)),
                        radius = (1f - t) * 3.2.dp.toPx() + 0.6.dp.toPx(),
                        center = Offset(center.x + cos(a) * dist, center.y + sin(a) * dist),
                    )
                }
            }
        }
        Box(
            Modifier
                .width(width)
                .height(h)
                .graphicsLayer {
                    val s = pressScale * bump.value
                    scaleX = s; scaleY = s
                }
                .clip(RoundedCornerShape(50))
                .background(bg)
                .clickable(interactionSource = interaction, indication = null, onClick = onClick)
                .semantics { contentDescription = label },
            contentAlignment = Alignment.Center,
        ) {
            AnimatedContent(
                targetState = model,
                contentKey = { it::class },
                transitionSpec = {
                    if (reduce) fadeIn(tween(90)) togetherWith fadeOut(tween(90))
                    else (fadeIn(tween(160, delayMillis = 60)) + scaleIn(spring(0.7f, 600f), 0.85f)) togetherWith
                        (fadeOut(tween(90)) + scaleOut(tween(120), 0.9f))
                },
                label = "content",
            ) { m ->
                when (m) {
                    is ButtonModel.Progress -> ProgressRing(m.value, accent, h, onDark, heroFill)
                    ButtonModel.Busy -> BusyRing(accent, h, onDark, heroFill)
                    else -> Text(label, style = V.type.button.copy(fontSize = if (size == ButtonSize.Large) 16f.sp else 14f.sp), color = fg)
                }
            }
        }
    }
}

private val Float.sp get() = androidx.compose.ui.unit.TextUnit(this, androidx.compose.ui.unit.TextUnitType.Sp)

@Composable
private fun ProgressRing(value: Float, accent: Color, d: androidx.compose.ui.unit.Dp, onDark: Boolean, ink: Color? = null) {
    val c = V.colors
    val p by animateFloatAsState(value, motion(spring(dampingRatio = 1f, stiffness = 120f)), label = "p")
    val track = ink?.copy(alpha = 0.28f) ?: if (onDark) Color.White.copy(alpha = 0.25f) else c.hairline
    val stopColor = ink ?: if (onDark) Color(0xFFFFF8EE) else c.ink
    val arc = ink ?: if (onDark) Color(0xFFFFF8EE) else accent
    Canvas(Modifier.size(d)) {
        val sw = 3.dp.toPx()
        val inset = sw / 2 + 1.dp.toPx()
        val sz = Size(size.width - inset * 2, size.height - inset * 2)
        drawArc(track, 0f, 360f, false, Offset(inset, inset), sz, style = Stroke(sw))
        drawArc(arc, -90f, 360f * p, false, Offset(inset, inset), sz, style = Stroke(sw, cap = StrokeCap.Round))
        val s = size.minDimension * 0.24f
        drawRoundRect(
            stopColor, Offset(center.x - s / 2, center.y - s / 2), Size(s, s),
            cornerRadius = CornerRadius(2.dp.toPx()),
        )
    }
}

@Composable
private fun BusyRing(accent: Color, d: androidx.compose.ui.unit.Dp, onDark: Boolean, ink: Color? = null) {
    val c = V.colors
    val reduce = LocalReduceMotion.current
    val t = rememberInfiniteTransition(label = "busy")
    val rot by t.animateFloat(0f, 360f, infiniteRepeatable(tween(900, easing = LinearEasing), RepeatMode.Restart), label = "r")
    val track = ink?.copy(alpha = 0.28f) ?: if (onDark) Color.White.copy(alpha = 0.25f) else c.hairline
    val arc = ink ?: if (onDark) Color(0xFFFFF8EE) else accent
    Canvas(Modifier.size(d)) {
        val sw = 3.dp.toPx()
        val inset = sw / 2 + 1.dp.toPx()
        val sz = Size(size.width - inset * 2, size.height - inset * 2)
        drawArc(track, 0f, 360f, false, Offset(inset, inset), sz, style = Stroke(sw))
        drawArc(arc, if (reduce) -90f else rot - 90f, 90f, false, Offset(inset, inset), sz, style = Stroke(sw, cap = StrokeCap.Round))
    }
}
