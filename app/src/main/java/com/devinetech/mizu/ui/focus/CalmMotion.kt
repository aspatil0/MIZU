package com.devinetech.mizu.ui.focus

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

/*
 * Calm Pro's motion: 250 to 400 ms, easing out, never bouncing. Cards fade in and rise 8 dp as a
 * screen opens. With Android's "Remove animations" they're simply there.
 */

/** How long Calm Pro's moves take, and their easing (ease out, no bounce). */
internal const val CALM_MS = 350
internal val CalmEasing = FastOutSlowInEasing

/**
 * Fades a card in and lifts it 8 dp into place when it first appears. [order] staggers the cards
 * on a screen by 50 ms each. Read in the layer phase, so it never recomposes.
 */
@Composable
internal fun Modifier.calmEnter(order: Int = 0): Modifier {
    val still = rememberReduceMotion()
    val shown = remember { Animatable(if (still) 1f else 0f) }
    LaunchedEffect(Unit) {
        if (!still && shown.value < 1f) {
            delay(order * 50L)
            shown.animateTo(1f, tween(CALM_MS, easing = CalmEasing))
        }
    }
    return graphicsLayer {
        alpha = shown.value
        translationY = (1f - shown.value) * 8.dp.toPx()
    }
}

/**
 * A big number's size: [size] sp, growing with the phone's text size only up to 1.3 times, so a
 * 56 sp number still fits its half of the screen at 200 % text. Everything else grows fully.
 */
@Composable
internal fun calmNumberSize(size: Int): TextUnit {
    val scale = LocalDensity.current.fontScale
    return (size / maxOf(1f, scale / 1.3f)).sp
}
