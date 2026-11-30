package com.devinetech.mizu.ui.fill

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.LongState
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback

/**
 * The progress engine every fill theme shares.
 *
 * @property frame changes on every frame. Read it only while drawing (or in `graphicsLayer`),
 * so the animation redraws without recomposing.
 */
class FillState(val sim: LiquidSim, val frame: LongState)

/**
 * Runs the physics once per frame and reacts to drinks: a splash and a haptic tap on each
 * one, plus a small celebration at every quarter and a big one at 100 %.
 */
@Composable
fun rememberFillState(id: String, progress: Float, bumpKey: Int, splashStrength: Float): FillState {
    val sim = remember(id) { LiquidSim(seed = id.hashCode()) }
    val frame = remember { mutableLongStateOf(0L) }
    SideEffect { sim.target = progress.coerceIn(0f, 1f) }

    LaunchedEffect(sim) {
        var last = 0L
        while (true) {
            withFrameNanos { now ->
                if (last != 0L) sim.step((now - last) / 1_000_000_000f)
                last = now
                frame.longValue = now
            }
        }
    }

    val haptics = LocalHapticFeedback.current
    var lastBump by remember(id) { mutableIntStateOf(bumpKey) }
    var lastProgress by remember(id) { mutableFloatStateOf(progress) }
    LaunchedEffect(id, bumpKey, progress) {
        val drank = bumpKey > lastBump
        // Only a drink counts. Undoing, or opening the screen half full, isn't a milestone.
        val crossed = drank && quarter(progress) > quarter(lastProgress)
        if (drank) {
            sim.splash(splashStrength)
            haptics.performHapticFeedback(
                if (crossed) HapticFeedbackType.LongPress else HapticFeedbackType.TextHandleMove
            )
        }
        if (crossed) sim.celebrate(big = progress >= 1f)
        lastBump = bumpKey
        lastProgress = progress
    }
    return remember(sim) { FillState(sim, frame) }
}

internal fun quarter(progress: Float): Int = (progress.coerceIn(0f, 1f) * 4f + 0.0001f).toInt()
