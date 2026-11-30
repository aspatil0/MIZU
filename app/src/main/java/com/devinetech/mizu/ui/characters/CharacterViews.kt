package com.devinetech.mizu.ui.characters

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import com.devinetech.mizu.ui.theme.MizuColors
import kotlin.math.PI
import kotlin.math.min
import kotlin.math.sin

/**
 * Draws a buddy filled up to [level] (0..1): grey silhouette above the line,
 * full colour below it, with a soft wave on the water line.
 */
@Composable
fun CharacterCanvas(
    character: MizuCharacter,
    level: Float,
    modifier: Modifier = Modifier,
    wavePhase: Float = 0f,
    silhouette: Color = MizuColors.Silhouette
) {
    val silPal: Pal = remember(silhouette) { { _: Color -> silhouette } }
    Canvas(modifier.aspectRatio(100f / 120f)) {
        val s = min(size.width / 100f, size.height / 120f)
        val dx = (size.width - 100f * s) / 2f
        val dy = (size.height - 120f * s) / 2f
        val lvl = level.coerceIn(0f, 1f)
        withTransform({
            translate(dx, dy)
            scale(s, s, pivot = Offset.Zero)
        }) {
            if (lvl < 0.999f) character.draw(this, silPal)
            if (lvl > 0.001f) {
                val top = 121f - lvl * 124f
                val amp = if (lvl in 0.02f..0.98f) 2.4f else 0f
                val wave = Path().apply {
                    moveTo(-4f, top)
                    var x = -4f
                    while (x <= 104f) {
                        lineTo(x, top + sin(x / 100f * 3f * PI.toFloat() + wavePhase) * amp)
                        x += 3f
                    }
                    lineTo(104f, 124f)
                    lineTo(-4f, 124f)
                    close()
                }
                clipPath(wave) { character.draw(this, NormalPal) }
            }
        }
    }
}

/**
 * The hero view on the Today screen: springy fill, rolling wave, idle bob and
 * a squish every time a drink is added ([bumpKey] changes).
 */
@Composable
fun FillingCharacter(
    character: MizuCharacter,
    progress: Float,
    bumpKey: Int,
    modifier: Modifier = Modifier
) {
    val level = remember(character.id) { Animatable(0f) }
    LaunchedEffect(progress, character.id) {
        level.animateTo(progress, spring(dampingRatio = 0.55f, stiffness = 90f))
    }

    val idle = rememberInfiniteTransition(label = "idle")
    val phase by idle.animateFloat(
        initialValue = 0f,
        targetValue = (2 * PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(2000, easing = LinearEasing)),
        label = "wave"
    )
    val bob by idle.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1500, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "bob"
    )

    val squish = remember { Animatable(1f) }
    var lastBump by remember { mutableIntStateOf(bumpKey) }
    LaunchedEffect(bumpKey) {
        if (bumpKey > lastBump) {
            squish.snapTo(1.14f)
            squish.animateTo(1f, spring(dampingRatio = 0.3f, stiffness = 260f))
        }
        lastBump = bumpKey
    }

    CharacterCanvas(
        character = character,
        level = level.value,
        wavePhase = phase,
        modifier = modifier.graphicsLayer {
            transformOrigin = TransformOrigin(0.5f, 1f)
            translationY = -bob * 6.dp.toPx()
            scaleX = squish.value
            scaleY = 2f - squish.value
        }
    )
}
