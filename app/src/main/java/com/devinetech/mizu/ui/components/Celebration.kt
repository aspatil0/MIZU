package com.devinetech.mizu.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Spacer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import com.devinetech.mizu.ui.fill.sparklePath
import com.devinetech.mizu.ui.theme.MizuColors
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random

private val confettiColors = listOf(
    MizuColors.Aqua, MizuColors.Amber, MizuColors.Red, Color(0xFFB79CFF), Color(0xFF7FD99A), Color.White
)

private class Piece(
    val angle: Float, val speed: Float, val delay: Float,
    val spin: Float, val flip: Float, val sway: Float,
    val size: Float, val shape: Int, val color: Color
)

/**
 * One burst of confetti from [originY] (0 = top, 1 = bottom) that slows down, then flutters
 * down as paper does: each piece spins, flips and sways at its own rate.
 */
@Composable
fun Confetti(modifier: Modifier = Modifier, originY: Float = 0.38f) {
    val time = remember { Animatable(0f) }
    LaunchedEffect(Unit) { time.animateTo(3.6f, tween(3600, easing = LinearEasing)) }
    val pieces = remember {
        val r = Random(41)
        List(110) { i ->
            Piece(
                angle = (-PI / 2).toFloat() + (r.nextFloat() - 0.5f) * 2.9f,
                speed = 0.5f + r.nextFloat() * 1.15f,
                delay = r.nextFloat() * 0.18f,
                spin = (r.nextFloat() - 0.5f) * 620f,
                flip = 4f + r.nextFloat() * 8f,
                sway = r.nextFloat() * 6.28f,
                size = 0.7f + r.nextFloat() * 0.7f,
                shape = i % 4,
                color = confettiColors[i % confettiColors.size]
            )
        }
    }
    Spacer(
        modifier.drawWithCache {
            val unit = size.width / 100f
            val star = Path().also { sparklePath(it, 0f, 0f, unit * 1.9f) }
            val strip = Size(unit * 1.5f, unit * 3.2f)
            val corner = CornerRadius(unit * 0.5f)
            onDrawBehind {
                val now = time.value
                if (now >= 3.6f) return@onDrawBehind
                for (i in pieces.indices) {
                    val p = pieces[i]
                    val t = now - p.delay
                    if (t <= 0f) continue
                    // Fast launch with air drag, then a steady fall.
                    val burst = (1f - exp(-3.4f * t)) * 0.62f * p.speed
                    val x = size.width * (0.5f + cos(p.angle) * burst) + sin(t * 2.6f + p.sway) * unit * 2.4f * t
                    val y = size.height * (originY + sin(p.angle) * burst * 0.8f + 0.13f * t * t)
                    if (y > size.height + unit * 4f) continue
                    val fade = ((3.6f - now) / 0.9f).coerceIn(0f, 1f)
                    withTransform({
                        translate(x, y)
                        rotate(p.spin * t, Offset.Zero)
                        scale(p.size, p.size * (0.18f + 0.82f * abs(cos(t * p.flip))), Offset.Zero)
                    }) {
                        when (p.shape) {
                            0 -> drawCircle(p.color, unit * 1.1f, Offset.Zero, alpha = fade)
                            1 -> drawPath(star, p.color, alpha = fade)
                            else -> drawRoundRect(
                                p.color, Offset(-strip.width / 2f, -strip.height / 2f), strip, corner, alpha = fade
                            )
                        }
                    }
                }
            }
        }
    )
}

/** Soft light rays that slowly turn behind a newly unlocked buddy. */
@Composable
fun LightRays(color: Color, modifier: Modifier = Modifier, rays: Int = 12) {
    val spin = rememberInfiniteTransition(label = "rays")
    val angle = spin.animateFloat(
        0f, 360f, infiniteRepeatable(tween(26_000, easing = LinearEasing)), label = "raysAngle"
    )
    Canvas(modifier.graphicsLayer { rotationZ = angle.value }) {
        val r = hypot(size.width, size.height) / 2f
        val brush = Brush.radialGradient(
            0f to color.copy(alpha = 0.42f), 0.75f to color.copy(alpha = 0.06f), 1f to Color.Transparent,
            center = center, radius = r
        )
        val half = (PI / rays / 2.2).toFloat()
        val path = Path()
        for (i in 0 until rays) {
            val a = (2 * PI * i / rays).toFloat()
            path.moveTo(center.x, center.y)
            path.lineTo(center.x + cos(a - half) * r, center.y + sin(a - half) * r)
            path.lineTo(center.x + cos(a + half) * r, center.y + sin(a + half) * r)
            path.close()
        }
        drawPath(path, brush)
        drawCircle(
            Brush.radialGradient(
                listOf(color.copy(alpha = 0.38f), Color.Transparent), center, r * 0.62f
            ),
            r * 0.62f
        )
    }
}
