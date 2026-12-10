package co.electriccoin.zcash.ui.design.util

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.graphicsLayer

private const val PULSE_SCALE = 1.06f
private const val PULSE_ALPHA = 0.8f
private const val PULSE_MILLIS = 1100

/** A slow, soft pulse (scale and opacity) in a loop, used by the Post Quantum medallion. */
fun Modifier.pulse(): Modifier =
    composed {
        val transition = rememberInfiniteTransition(label = "pulse")
        val scale by transition.animateFloat(
            initialValue = 1f,
            targetValue = PULSE_SCALE,
            animationSpec = infiniteRepeatable(tween(PULSE_MILLIS, easing = FastOutSlowInEasing), RepeatMode.Reverse),
            label = "scale"
        )
        val alpha by transition.animateFloat(
            initialValue = 1f,
            targetValue = PULSE_ALPHA,
            animationSpec = infiniteRepeatable(tween(PULSE_MILLIS, easing = FastOutSlowInEasing), RepeatMode.Reverse),
            label = "alpha"
        )
        graphicsLayer(scaleX = scale, scaleY = scale, alpha = alpha)
    }
