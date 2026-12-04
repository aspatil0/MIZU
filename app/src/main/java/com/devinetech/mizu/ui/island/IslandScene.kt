package com.devinetech.mizu.ui.island

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import com.devinetech.mizu.R
import com.devinetech.mizu.data.IslandItem
import com.devinetech.mizu.data.IslandMood
import com.devinetech.mizu.data.IslandSky
import com.devinetech.mizu.data.IslandSpots
import com.devinetech.mizu.data.IslandView
import com.devinetech.mizu.data.SceneSpot
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sin

/*
 * The island: one painted scene per growth stage (and a dry version of each), with only the
 * crew and small touches drawn live on top: swaying palms, sparkles on the water, foam at the
 * shore, a fish now and then, a crab, butterflies by the garden, clouds, glowing windows at dusk,
 * stars at night, and a tint for the time of day. Everything is placed in shares of the scene, so
 * it looks the same at any size. Animations are read while drawing and stop when the tab isn't
 * on screen.
 */

/** The scene's own colours, from the paintings: the sky at the top and the lagoon at the bottom. */
internal object SceneColours {
    val SkyWet = Color(0xFF51A5F9)
    val SeaWet = Color(0xFF00A1C8)
    val SkyDry = Color(0xFFD3BDBE)
    val SeaDry = Color(0xFFDA9664)

    /**
     * The sea below the painting: its bottom edge's colour, tinted for the time of day like the
     * painting itself. The painting fades into it, so there's no seam.
     */
    fun below(sky: IslandSky, dry: Boolean): Color {
        val sea = if (dry) SeaDry else SeaWet
        return when (sky) {
            IslandSky.NIGHT -> lerp(sea, Color(0xFF0B1638), 0.46f)
            IslandSky.EVENING -> lerp(sea, Color(0xFFFF8A3D), 0.15f)
            IslandSky.MORNING -> lerp(sea, Color(0xFFFF9A8A), 0.08f)
            IslandSky.DAY -> sea
        }
    }
}

/** The painting's last few percent fade into [SceneColours.below]. */
@Composable
private fun SeaFade(colour: Color) {
    Box(Modifier.fillMaxSize().drawWithCache {
        val top = size.height * 0.9f
        val brush = Brush.verticalGradient(listOf(Color.Transparent, colour), startY = top, endY = size.height)
        onDrawBehind { drawRect(brush, Offset(0f, top), Size(size.width, size.height - top)) }
    })
}

/**
 * Draws the island at [stage], fitted to the width of [modifier] (its height follows the
 * painting). [view] gives the water level and who's there; [sky] the time of day. [animate] off
 * draws one still frame. [crew] adds the buddies, in the scene's own size.
 */
@Composable
fun IslandScene(
    view: IslandView,
    sky: IslandSky,
    stage: Int,
    modifier: Modifier = Modifier,
    animate: Boolean = true,
    celebrating: Boolean = false,
    onBottle: (() -> Unit)? = null,
    crew: @Composable (sceneWidth: Dp, sceneHeight: Dp) -> Unit = { _, _ -> }
) {
    // The water level and the dryness change smoothly, never with a jump.
    val level by animateFloatAsState(view.waterLevel, tween(1600, easing = FastOutSlowInEasing), label = "water")
    val night = sky == IslandSky.NIGHT
    val dusk = sky == IslandSky.EVENING || night
    val t: () -> Float
    val slow: () -> Float
    if (animate) {
        val clock = rememberInfiniteTransition(label = "island")
        val fast = clock.animateFloat(0f, 1f, infiniteRepeatable(tween(6_000, easing = LinearEasing)), label = "t")
        val drift = clock.animateFloat(0f, 1f, infiniteRepeatable(tween(60_000, easing = LinearEasing)), label = "drift")
        t = { fast.value }
        slow = { drift.value }
    } else {
        t = { 0.3f }
        slow = { 0.3f }
    }

    BoxWithConstraints(modifier.fillMaxWidth().clearAndSetSemantics {}) {
        val w = maxWidth
        val h = w / IslandSpots.ASPECT
        Box(Modifier.size(w, h)) {
            // The painting. A new stage fades in over the old one.
            Crossfade(stage, animationSpec = tween(1800), label = "stage") { shown ->
                Box(Modifier.fillMaxSize()) {
                    Image(painterResource(IslandSpots.wetArt(shown)), null, Modifier.fillMaxSize(), contentScale = ContentScale.FillBounds)
                    Image(
                        painterResource(IslandSpots.dryArt(shown)), null,
                        Modifier.fillMaxSize().graphicsLayer { alpha = (1f - level).coerceIn(0f, 1f) },
                        contentScale = ContentScale.FillBounds
                    )
                    PalmSway(shown, t, { level })
                }
            }
            if (IslandItem.RAINBOW in view.items && view.mood != IslandMood.DEPARTED) Rainbow()
            Water({ level }, t, slow, stage)
            Critters(t, slow, stage, view.mood)
            crew(w, h)
            if (view.mood == IslandMood.DEPARTED) Bottle(w, h, onBottle)
            Clouds(slow, view.mood == IslandMood.SCARED || view.mood == IslandMood.DEPARTED)
            TimeTint(sky)
            SeaFade(SceneColours.below(sky, view.mood == IslandMood.DEPARTED))
            if (night) Stars(t)
            if (dusk) Glows(stage, t)
            if (night && view.mood == IslandMood.THRIVING) Bonfire(t)
            if (celebrating) Sparkles(t)
        }
    }
}

/** The palms' crowns sway gently: their part of the painting, drawn again with a small shear. */
@Composable
private fun PalmSway(stage: Int, t: () -> Float, level: () -> Float) {
    val art: ImageBitmap = ImageBitmap.imageResource(IslandSpots.wetArt(stage))
    val palms = if (stage >= 2) listOf(IslandSpots.BIG_PALM, IslandSpots.SMALL_PALM) else listOf(IslandSpots.BIG_PALM)
    Canvas(Modifier.fillMaxSize()) {
        if (level() < 0.6f) return@Canvas // dry palms droop and don't sway
        palms.forEachIndexed { i, box ->
            val src = IntOffset((box[0] * art.width).roundToInt(), (box[1] * art.height).roundToInt())
            val srcSize = IntSize(((box[2] - box[0]) * art.width).roundToInt(), ((box[3] - box[1]) * art.height).roundToInt())
            val dst = IntOffset((box[0] * size.width).roundToInt(), (box[1] * size.height).roundToInt())
            val dstSize = IntSize(((box[2] - box[0]) * size.width).roundToInt(), ((box[3] - box[1]) * size.height).roundToInt())
            val sway = 0.012f * sin((t() + i * 0.4f) * 2f * PI.toFloat())
            drawIntoCanvas { canvas ->
                canvas.save()
                // Pivot at the bottom of the crown, where it meets the trunk.
                canvas.translate(dst.x + dstSize.width / 2f, (dst.y + dstSize.height).toFloat())
                canvas.skew(sway, 0f)
                canvas.translate(-(dst.x + dstSize.width / 2f), -(dst.y + dstSize.height).toFloat())
                drawImage(art, src, srcSize, dst, dstSize, alpha = level().coerceIn(0f, 1f))
                canvas.restore()
            }
        }
    }
}

/** Sparkles on the water and foam pulsing at the shore, while there's water. */
@Composable
private fun Water(level: () -> Float, t: () -> Float, slow: () -> Float, stage: Int) {
    Canvas(Modifier.fillMaxSize()) {
        val wet = level()
        if (wet < 0.4f) return@Canvas
        val a = (wet - 0.4f) / 0.6f
        for (i in 0 until 10) {
            val phase = (t() * 2f + i * 0.137f) % 1f
            val x = ((i * 0.293f + slow() * 0.2f) % 1f) * size.width
            val y = (0.76f + (i % 5) * 0.045f) * size.height
            val twinkle = sin(phase * PI.toFloat())
            drawCircle(Color.White.copy(alpha = 0.7f * twinkle * a), size.width * 0.005f * twinkle, Offset(x, y))
        }
        IslandSpots.FOAM.forEachIndexed { i, spot ->
            val pulse = (sin((t() + i * 0.21f) * 2f * PI.toFloat()) + 1f) / 2f
            drawOval(
                Color.White.copy(alpha = 0.18f + 0.22f * pulse * a),
                topLeft = Offset(spot.x * size.width - size.width * 0.035f, spot.y * size.height - size.width * 0.008f),
                size = Size(size.width * 0.07f, size.width * 0.016f)
            )
        }
        // Now and then a fish jumps.
        val jump = (t() * 1.5f) % 1f
        if (jump < 0.35f && wet > 0.8f) {
            val spot = IslandSpots.FISH[((t() * 3f).toInt()) % IslandSpots.FISH.size]
            val p = jump / 0.35f
            val x = (spot.x + 0.05f * p) * size.width
            val y = spot.y * size.height - sin(p * PI.toFloat()) * size.width * 0.05f
            drawOval(Color(0xFFFF9A3D), Offset(x - size.width * 0.012f, y - size.width * 0.006f), Size(size.width * 0.024f, size.width * 0.012f))
        }
    }
}

/** A crab walking on the sand, and butterflies by the garden. */
@Composable
private fun Critters(t: () -> Float, slow: () -> Float, stage: Int, mood: IslandMood) {
    Canvas(Modifier.fillMaxSize()) {
        val u = size.width
        // The crab walks back and forth.
        val p = (sin(slow() * 8f * PI.toFloat()) + 1f) / 2f
        val cx = (IslandSpots.CRAB_FROM.x + (IslandSpots.CRAB_TO.x - IslandSpots.CRAB_FROM.x) * p) * size.width
        val cy = IslandSpots.CRAB_FROM.y * size.height
        drawOval(Color(0x33000000), Offset(cx - u * 0.014f, cy + u * 0.004f), Size(u * 0.028f, u * 0.008f))
        drawOval(Color(0xFFE5553B), Offset(cx - u * 0.013f, cy - u * 0.01f), Size(u * 0.026f, u * 0.016f))
        val claw = u * 0.006f * (1f + 0.3f * sin(t() * 12f))
        drawCircle(Color(0xFFE5553B), claw, Offset(cx - u * 0.017f, cy - u * 0.012f))
        drawCircle(Color(0xFFE5553B), claw, Offset(cx + u * 0.017f, cy - u * 0.012f))
        // Butterflies once the garden has grown, and only while the island is green.
        if (stage >= 3 && mood != IslandMood.DEPARTED) {
            for (i in 0 until 2) {
                val a = (t() + i * 0.5f) * 2f * PI.toFloat()
                val bx = (IslandSpots.BUTTERFLIES.x + 0.035f * sin(a) + i * 0.03f) * size.width
                val by = (IslandSpots.BUTTERFLIES.y - 0.02f + 0.012f * sin(a * 2f)) * size.height
                val flap = abs(sin(t() * 40f + i)) * u * 0.01f + u * 0.003f
                val colour = if (i == 0) Color(0xFFFFB3D1) else Color(0xFFFFE27A)
                drawOval(colour, Offset(bx - flap, by - u * 0.006f), Size(flap, u * 0.012f))
                drawOval(colour, Offset(bx, by - u * 0.006f), Size(flap, u * 0.012f))
            }
        }
    }
}

/** A rainbow across the sky: the reward for a 60-day best streak. */
@Composable
private fun Rainbow() {
    Canvas(Modifier.fillMaxSize()) {
        val colours = longArrayOf(0xFFFF6B6B, 0xFFFFB86B, 0xFFFFE66B, 0xFF7BE07B, 0xFF6BB8FF, 0xFFA07BFF)
        for (i in colours.indices) {
            val r = size.width * (0.55f - i * 0.022f)
            drawArc(
                Color(colours[i]).copy(alpha = 0.42f), 195f, 150f, false,
                topLeft = Offset(size.width * 0.5f - r, size.height * 0.22f - r * 0.55f), size = Size(r * 2, r * 1.1f),
                style = Stroke(size.width * 0.02f)
            )
        }
    }
}

@Composable
private fun Clouds(slow: () -> Float, grey: Boolean) {
    val colour = if (grey) Color(0x99B9B2B6) else Color(0x99FFFFFF)
    Canvas(Modifier.fillMaxSize()) {
        for (i in 0 until 2) {
            val x = ((slow() * (1f + i * 0.4f) + i * 0.55f) % 1.3f - 0.15f) * size.width
            val y = size.height * (0.05f + i * 0.04f)
            val r = size.width * (0.045f + i * 0.01f)
            drawCircle(colour, r, Offset(x, y))
            drawCircle(colour, r * 0.8f, Offset(x + r, y + r * 0.25f))
            drawCircle(colour, r * 0.7f, Offset(x - r * 0.9f, y + r * 0.3f))
        }
    }
}

/** Mornings blush, evenings warm up and nights go deep blue. */
@Composable
private fun TimeTint(sky: IslandSky) {
    val tint = when (sky) {
        IslandSky.MORNING -> Color(0x14FF9A8A)
        IslandSky.EVENING -> Color(0x26FF8A3D)
        IslandSky.NIGHT -> Color(0x750B1638)
        IslandSky.DAY -> return
    }
    Canvas(Modifier.fillMaxSize()) { drawRect(tint) }
}

@Composable
private fun Stars(t: () -> Float) {
    Canvas(Modifier.fillMaxSize()) {
        for (i in 0 until 26) {
            val x = ((i * 0.381f) % 1f) * size.width
            val y = ((i * 0.617f) % 1f) * size.height * 0.16f
            val twinkle = 0.5f + 0.5f * sin((t() * 6f + i) * 1.7f)
            drawCircle(Color.White.copy(alpha = 0.3f + 0.6f * twinkle), size.width * (0.0025f + (i % 3) * 0.001f), Offset(x, y))
        }
    }
}

/** Windows and lanterns glow at dusk and night; the lighthouse lamp too. */
@Composable
private fun Glows(stage: Int, t: () -> Float) {
    Canvas(Modifier.fillMaxSize().drawWithCache { onDrawBehind { } }) {
        val flicker = 0.85f + 0.15f * sin(t() * 30f)
        val spots: List<SceneSpot> = IslandSpots.glows(stage)
        for (spot in spots) glow(Offset(spot.x * size.width, spot.y * size.height), size.width * 0.05f * flicker)
        if (stage >= 4) {
            val lamp = IslandSpots.LIGHTHOUSE_LAMP
            glow(Offset(lamp.x * size.width, lamp.y * size.height), size.width * 0.12f * flicker)
        }
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.glow(c: Offset, r: Float) {
    drawCircle(Brush.radialGradient(listOf(Color(0x99FFD98A), Color.Transparent), c, r), r, c)
}

/** A campfire on good nights. */
@Composable
private fun Bonfire(t: () -> Float) {
    Canvas(Modifier.fillMaxSize()) {
        val c = Offset(IslandSpots.BONFIRE.x * size.width, IslandSpots.BONFIRE.y * size.height)
        val u = size.width
        val f = (sin(t() * 40f) + 1f) / 2f
        val glow = u * (0.2f + 0.02f * f)
        drawCircle(Brush.radialGradient(listOf(Color(0x88FFB347), Color.Transparent), c, glow), glow, c)
        drawLine(Color(0xFF6B3E1F), Offset(c.x - u * 0.03f, c.y + u * 0.004f), Offset(c.x + u * 0.03f, c.y - u * 0.006f), u * 0.011f)
        drawLine(Color(0xFF7A4724), Offset(c.x - u * 0.03f, c.y - u * 0.006f), Offset(c.x + u * 0.03f, c.y + u * 0.004f), u * 0.011f)
        drawOval(Color(0xFFFF6A2B), Offset(c.x - u * 0.02f, c.y - u * (0.05f + 0.01f * f)), Size(u * 0.04f, u * (0.05f + 0.01f * f)))
        drawOval(Color(0xFFFFA63D), Offset(c.x - u * 0.013f, c.y - u * (0.038f + 0.008f * f)), Size(u * 0.026f, u * (0.036f + 0.008f * f)))
        drawOval(Color(0xFFFFE27A), Offset(c.x - u * 0.007f, c.y - u * 0.025f), Size(u * 0.014f, u * 0.022f))
    }
}

/** The message in a bottle, on the beach while the crew is away. */
@Composable
private fun Bottle(w: Dp, h: Dp, onBottle: (() -> Unit)?) {
    val bw = w * 0.13f
    val bh = bw * (338f / 512f)
    val at = Modifier
        .offset(w * IslandSpots.BOTTLE.x - bw / 2, h * IslandSpots.BOTTLE.y - bh)
        .size(bw, bh)
    Image(
        painterResource(R.drawable.island_bottle), null,
        if (onBottle != null) at.clickable { onBottle() } else at,
        contentScale = ContentScale.Fit
    )
}

/** Sparkles all over when the island grows. */
@Composable
private fun Sparkles(t: () -> Float) {
    Canvas(Modifier.fillMaxSize()) {
        for (i in 0 until 18) {
            val a = (sin((t() * 8f + i * 0.9f)) + 1f) / 2f
            val c = Offset(((i * 0.37f) % 1f) * size.width, (0.2f + ((i * 0.53f) % 1f) * 0.55f) * size.height)
            val r = size.width * 0.012f * a
            drawLine(Color.White.copy(alpha = a), Offset(c.x - r, c.y), Offset(c.x + r, c.y), size.width * 0.003f)
            drawLine(Color.White.copy(alpha = a), Offset(c.x, c.y - r), Offset(c.x, c.y + r), size.width * 0.003f)
        }
    }
}
