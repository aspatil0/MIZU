package com.devinetech.mizu.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.withTransform
import com.devinetech.mizu.data.Streak
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * The streak flame. It's lit once today is done, and grey until then. The moment today is
 * finished it flares up and throws sparks. Decorative: label the parent for TalkBack.
 */
@Composable
fun StreakFlame(streak: Streak, modifier: Modifier = Modifier) {
    val lit = streak.doneToday
    val flicker = rememberInfiniteTransition(label = "flame").animateFloat(
        0f, (2 * PI).toFloat(), infiniteRepeatable(tween(1700, easing = LinearEasing)), label = "flicker"
    )
    val pop = remember { Animatable(1f) }
    val sparks = remember { Animatable(1f) } // 1 means there are none
    val haptics = rememberHaptics()
    var last by remember { mutableStateOf(streak) }
    LaunchedEffect(streak) {
        val justDone = streak.doneToday && !last.doneToday
        last = streak
        if (justDone) {
            haptics.confirm()
            launch {
                sparks.snapTo(0f)
                sparks.animateTo(1f, tween(900, easing = LinearOutSlowInEasing))
            }
            pop.snapTo(1.7f)
            pop.animateTo(1f, spring(dampingRatio = 0.35f, stiffness = 220f))
        }
    }

    Spacer(
        modifier.aspectRatio(0.82f).drawWithCache {
            val w = size.width
            val h = size.height
            val outer = flamePath(w, h)
            val inner = flamePath(w * 0.54f, h * 0.56f)
            val core = if (lit) Color(0xFFFFE27A) else Color(0xFFE6EEF6)
            val body = Brush.verticalGradient(
                if (lit) listOf(Color(0xFFFF9A2E), Color(0xFFFF5A36))
                else listOf(Color(0xFFC3D2E2), Color(0xFF9DB2C9))
            )
            onDrawBehind {
                val t = flicker.value
                val base = Offset(w / 2, h)
                withTransform({
                    rotate(if (lit) sin(t) * 2.5f else 0f, base)
                    scale(pop.value, pop.value * (if (lit) 1f + sin(t * 2f) * 0.035f else 1f), base)
                }) {
                    drawPath(outer, body)
                    withTransform({ translate(w * 0.23f, h * 0.42f) }) { drawPath(inner, core) }
                }
                val s = sparks.value
                if (s < 1f) {
                    val r = w * (0.5f + 0.9f * s)
                    for (i in 0 until 8) {
                        val a = (2 * PI * i / 8).toFloat()
                        drawCircle(
                            Color(0xFFFFB02E), w * 0.08f * (1f - s),
                            Offset(w / 2 + cos(a) * r, h * 0.55f + sin(a) * r), alpha = 1f - s
                        )
                    }
                }
            }
        }
    )
}

private fun flamePath(w: Float, h: Float) = Path().apply {
    moveTo(w * 0.52f, 0f)
    cubicTo(w * 0.58f, h * 0.20f, w * 0.98f, h * 0.36f, w * 0.98f, h * 0.66f)
    cubicTo(w * 0.98f, h * 0.87f, w * 0.77f, h, w * 0.50f, h)
    cubicTo(w * 0.23f, h, w * 0.02f, h * 0.87f, w * 0.02f, h * 0.65f)
    cubicTo(w * 0.02f, h * 0.50f, w * 0.10f, h * 0.40f, w * 0.20f, h * 0.30f)
    cubicTo(w * 0.22f, h * 0.40f, w * 0.27f, h * 0.45f, w * 0.34f, h * 0.47f)
    cubicTo(w * 0.30f, h * 0.28f, w * 0.38f, h * 0.10f, w * 0.52f, 0f)
    close()
}
