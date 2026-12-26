package com.hiaashuu.yootube

import android.provider.Settings
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import android.view.HapticFeedbackConstants
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.ui.platform.LocalView
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.material3.LocalContentColor
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.runtime.withFrameNanos
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext

object Motion {
    val Emphasized = CubicBezierEasing(0.2f, 0.9f, 0.2f, 1f)
    val Morph = CubicBezierEasing(0.35f, 0f, 0.15f, 1.12f)

    val Exit = CubicBezierEasing(0.3f, 0f, 0.8f, 0.15f)

    val Pop = CubicBezierEasing(0.34f, 1.56f, 0.64f, 1f)
    const val PageEnterMs = 220
    const val PageRiseMs = 280
    const val PageExitMs = 90

    const val DockTravelMs = 220

    const val MorphMs = 420

    const val CollapseMs = 320

    const val ControlsHideMs = 2_000L
}

@Composable
fun rememberReducedMotion(): Boolean {
    val context = LocalContext.current
    return remember(context) {
        runCatching {
            Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f)
        }.getOrDefault(1f) == 0f
    }
}

@OptIn(ExperimentalFoundationApi::class)
fun Modifier.pressable(
    enabled: Boolean = true,
    pressedScale: Float = 0.94f,
    focusedScale: Float = 1.08f,
    focusCorner: Dp = 20.dp,

    focusTone: Boolean = true,
    onLongClick: (() -> Unit)? = null,
    onClick: () -> Unit,
): Modifier = composed {
    val view = LocalView.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val focused by interaction.collectIsFocusedAsState()
    val reduced = rememberReducedMotion()
    val scale by animateFloatAsState(
        targetValue = when {
            pressed && !reduced -> pressedScale
            focused && !reduced -> focusedScale
            else -> 1f
        },
        animationSpec = spring(dampingRatio = 0.6f, stiffness = if (focused && !pressed) 700f else 1400f),
        label = "pressScale",
    )
    val toneShown by animateFloatAsState(if (focused) 1f else 0f, if (reduced) snap() else tween(140), label = "focusTone")
    val ink = LocalContentColor.current
    val layer = this.graphicsLayer {

        val s = if (scale > 1f && size.width > 0f) 1f + (scale - 1f) * minOf(1f, MaxFocusGrow.toPx() / ((focusedScale - 1f) * size.width)) else scale
        scaleX = s
        scaleY = s
    }

    if (!enabled) return@composed layer
    layer
        .drawWithContent {
            drawContent()
            if (focusTone && toneShown > 0f) {
                val r = minOf(size.minDimension / 2f, focusCorner.toPx())
                drawRoundRect(ink.copy(alpha = FocusToneAlpha * toneShown), cornerRadius = CornerRadius(r))
            }
        }
        .combinedClickable(
            interactionSource = interaction,
            indication = null,
            enabled = enabled,
            onLongClick = onLongClick?.let { long -> { view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS); long() } },
            onClick = onClick,
        )
}

private val MaxFocusGrow = 24.dp

const val FocusToneAlpha = 0.16f

suspend fun FocusRequester.focusWhenReady(frames: Int = 30) {
    repeat(frames) {
        withFrameNanos { }

        val done = try { requestFocus(); true } catch (_: IllegalStateException) { false }
        if (done) return
    }
}
