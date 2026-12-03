package com.devinetech.mizu.ui.island

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.Dp
import com.devinetech.mizu.R
import com.devinetech.mizu.data.IslandItem
import com.devinetech.mizu.data.IslandMood
import com.devinetech.mizu.data.IslandSky
import com.devinetech.mizu.data.IslandView
import kotlin.math.sin

/*
 * The island, drawn in layers, back to front: the sky, the ocean (a tile scrolling slowly), the
 * seabed that shows as the water drains, the island ground (healthy fading to dry), the buildings
 * and trees, the crew, and the effects. Positions are shares of the scene's width and height, so it
 * looks the same at any size. Animations are read in the draw phase, and stop when the scene isn't
 * on screen (Compose stops drawing it).
 */

/** Where things stand, as shares of the scene: the point under the middle of each picture. */
internal object Spots {
    // The island ground fills this box.
    const val GROUND_LEFT = 0.08f
    const val GROUND_TOP = 0.34f
    const val GROUND_WIDTH = 0.84f
    const val GROUND_ASPECT = 851f / 1024f // island_base's height over width

    val HUT = Offset(0.34f, 0.60f)
    val TREE = Offset(0.66f, 0.55f)
    val SECOND_TREE = Offset(0.22f, 0.70f)
    val PIER = Offset(0.82f, 0.86f)
    val GARDEN = Offset(0.56f, 0.73f)
    val SECOND_HUT = Offset(0.74f, 0.70f)
    val LIGHTHOUSE = Offset(0.17f, 0.52f)
    val BOTTLE = Offset(0.62f, 0.86f)
    val RAFT = Offset(0.88f, 0.93f)
    val BONFIRE = Offset(0.50f, 0.66f)
}

private fun saturation(s: Float) = ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(s) })
private val Dusty = saturation(0.35f)

/**
 * The island scene. [view] says what to show; [sky] is the time of day. [animate] off draws one
 * still frame (the Home preview, and screenshots). [crew] draws the buddies in the scene's box.
 */
@Composable
fun IslandScene(
    view: IslandView,
    sky: IslandSky,
    modifier: Modifier = Modifier,
    animate: Boolean = true,
    popping: Set<IslandItem> = emptySet(),
    onBottle: (() -> Unit)? = null,
    crew: @Composable (sceneWidth: Dp, sceneHeight: Dp) -> Unit = { _, _ -> }
) {
    // The water level and the dryness change smoothly, never with a jump.
    val level by animateFloatAsState(view.waterLevel, tween(1600, easing = FastOutSlowInEasing), label = "water")
    val scared = view.mood == IslandMood.SCARED
    val departed = view.mood == IslandMood.DEPARTED
    val dusty = departed
    val night = sky == IslandSky.NIGHT

    // A still frame doesn't keep a clock running (the Home preview, screenshots).
    val t: () -> Float
    val f: () -> Float
    if (animate) {
        val clock = rememberInfiniteTransition(label = "island")
        val drift = clock.animateFloat(0f, 1f, infiniteRepeatable(tween(24_000, easing = LinearEasing)), label = "drift")
        val flicker = clock.animateFloat(0f, 1f, infiniteRepeatable(tween(900, easing = LinearEasing), RepeatMode.Reverse), label = "flicker")
        t = { drift.value }
        f = { flicker.value }
    } else {
        t = { 0.3f }
        f = { 0.5f }
    }

    BoxWithConstraints(modifier.clearAndSetSemantics {}) {
        val w = maxWidth
        val h = maxHeight
        Sky(sky, scared || departed, night, t)
        Ocean(level, t)
        Ground(level)
        Items(view, dusty, night, scared || departed, w, h, popping)
        if (departed) Footprints()
        crew(w, h)
        TimeTint(sky)
        if (night && view.mood == IslandMood.THRIVING) Bonfire(f, w, h)
        if (departed) Bottle(w, h, onBottle)
        Clouds(t, scared || departed)
        if (view.mood == IslandMood.THRIVING && !night) Sparkles(t)
    }
}

@Composable
private fun Sky(sky: IslandSky, grey: Boolean, night: Boolean, t: () -> Float) {
    val colours = when {
        grey -> listOf(Color(0xFF8E9AA8), Color(0xFFB5BEC8))
        sky == IslandSky.MORNING -> listOf(Color(0xFFFFC9A8), Color(0xFFBFE3FF))
        sky == IslandSky.DAY -> listOf(Color(0xFF7CC4F5), Color(0xFFCDEBFF))
        sky == IslandSky.EVENING -> listOf(Color(0xFFFF9E6B), Color(0xFFFFD39A))
        else -> listOf(Color(0xFF0E1A3A), Color(0xFF2A3E6E))
    }
    // Stars at fixed spots, worked out once.
    val stars = remember { FloatArray(60).also { a -> var s = 7; for (i in a.indices) { s = (s * 1103515245 + 12345) and 0x7fffffff; a[i] = (s % 1000) / 1000f } } }
    Canvas(Modifier.fillMaxSize()) {
        drawRect(Brush.verticalGradient(colours, endY = size.height * 0.5f))
        if (night && !grey) {
            for (i in 0 until stars.size / 2) {
                val twinkle = 0.5f + 0.5f * sin((t() * 40f + i) * 1.7f)
                drawCircle(Color.White.copy(alpha = 0.35f + 0.5f * twinkle), radius = 1.6f + (i % 3),
                    center = Offset(stars[i * 2] * size.width, stars[i * 2 + 1] * size.height * 0.36f))
            }
        }
    }
}

@Composable
private fun Ocean(level: Float, t: () -> Float) {
    val tile = ImageBitmapCache.ocean()
    Box(
        Modifier
            .fillMaxSize()
            .drawWithCache {
                val brush = ShaderBrush(ImageShader(tile, TileMode.Repeated, TileMode.Repeated))
                val shimmer = Brush.horizontalGradient(
                    listOf(Color.Transparent, Color.White.copy(alpha = 0.10f), Color.Transparent),
                    startX = 0f, endX = size.width * 0.5f, tileMode = TileMode.Mirror
                )
                val seaTop = size.height * 0.30f
                val seabed = Color(0xFFD9B77E)
                val wet = Color(0xFFB98F55)
                val centre = Offset(size.width * 0.5f, size.height * 0.62f)
                val radius = size.width * 0.44f
                onDrawBehind {
                    // The sea drifts slowly: the tile moves by up to one tile's size, then repeats.
                    val dx = -t() * tile.width
                    val dy = -(t() * 2f % 1f) * tile.height * 0.5f
                    clipRect(top = seaTop) {
                        translate(dx, dy) {
                            drawRect(brush, topLeft = Offset(0f, seaTop - tile.height),
                                size = Size(size.width + tile.width * 2f, size.height + tile.height * 2f))
                        }
                        translate(t() * size.width) {
                            drawRect(shimmer, topLeft = Offset(-size.width, seaTop), size = Size(size.width * 2f, size.height))
                        }
                        // As the water drains, the seabed shows: wet sand first, then dry sand everywhere.
                        val drained = 1f - level
                        if (drained > 0.001f) {
                            drawOval(wet.copy(alpha = (drained * 1.6f).coerceAtMost(0.9f)),
                                topLeft = Offset(centre.x - radius * (1f + drained * 0.6f), centre.y - radius * 0.62f * (1f + drained * 0.6f)),
                                size = Size(radius * 2f * (1f + drained * 0.6f), radius * 1.24f * (1f + drained * 0.6f)))
                            drawRect(seabed.copy(alpha = (drained - 0.35f).coerceIn(0f, 0.65f) / 0.65f), topLeft = Offset(0f, seaTop))
                        }
                    }
                }
            }
    )
}

@Composable
private fun Ground(level: Float) {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val gw = maxWidth * Spots.GROUND_WIDTH
        val gh = gw * Spots.GROUND_ASPECT
        val at = Modifier
            .offset(maxWidth * Spots.GROUND_LEFT, maxHeight * Spots.GROUND_TOP)
            .size(gw, gh)
        Image(painterResource(R.drawable.island_base), null, at, contentScale = ContentScale.FillBounds)
        // Dry ground fades in as the water drains: a little when scared, all of it when the crew has left.
        Image(
            painterResource(R.drawable.island_dry), null,
            at.graphicsLayer { alpha = (1f - level).coerceIn(0f, 1f) },
            contentScale = ContentScale.FillBounds
        )
    }
}

/** A picture standing on [spot] (the middle of its bottom edge), [width] as a share of the scene. */
@Composable
internal fun Placed(
    art: Int, spot: Offset, width: Float, sceneW: Dp, sceneH: Dp,
    aspect: Float, mirror: Boolean = false, filter: ColorFilter? = null, alpha: Float = 1f, pop: Boolean = false
) {
    val wDp = sceneW * width
    val hDp = wDp * aspect
    // Something new pops in with a bounce.
    val scale = remember { Animatable(if (pop) 0.2f else 1f) }
    if (pop) LaunchedEffect(Unit) { scale.animateTo(1f, spring(dampingRatio = 0.45f, stiffness = 220f)) }
    Image(
        painterResource(art), null,
        Modifier
            .offset(sceneW * spot.x - wDp / 2, sceneH * spot.y - hDp)
            .size(wDp, hDp)
            .graphicsLayer {
                scaleX = (if (mirror) -1f else 1f) * scale.value
                scaleY = scale.value
                transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0.5f, 1f)
                this.alpha = alpha
            },
        contentScale = ContentScale.Fit,
        colorFilter = filter
    )
}

@Composable
private fun Items(view: IslandView, dusty: Boolean, night: Boolean, droopy: Boolean, w: Dp, h: Dp, popping: Set<IslandItem>) {
    val filter = if (dusty) Dusty else null
    val droop by animateFloatAsState(if (droopy) 1f else 0f, tween(1500), label = "droop")
    val items = view.items
    // Back to front: further up the screen is further away.
    if (IslandItem.LIGHTHOUSE in items) {
        Placed(R.drawable.island_lighthouse, Spots.LIGHTHOUSE, 0.15f, w, h, 512f / 292f, filter = filter, pop = IslandItem.LIGHTHOUSE in popping)
        if (night && !dusty) LighthouseGlow(w, h)
    }
    if (IslandItem.WATERFALL in items) Waterfall(w, h, dusty)
    Placed(R.drawable.island_coconut_tree, Spots.TREE, 0.28f, w, h, 512f / 412f, filter = filter, alpha = 1f - droop)
    Placed(R.drawable.island_coconut_tree_droopy, Spots.TREE, 0.28f, w, h, 512f / 412f, filter = filter, alpha = droop)
    Placed(R.drawable.island_hut, Spots.HUT, 0.27f, w, h, 512f / 392f, filter = filter)
    if (IslandItem.SECOND_HUT in items) {
        Placed(R.drawable.island_hut, Spots.SECOND_HUT, 0.19f, w, h, 512f / 392f, mirror = true, filter = filter, pop = IslandItem.SECOND_HUT in popping)
    }
    if (IslandItem.SECOND_TREE in items) {
        val art = if (droopy) R.drawable.island_coconut_tree_droopy else R.drawable.island_coconut_tree
        Placed(art, Spots.SECOND_TREE, 0.22f, w, h, 512f / 412f, mirror = true, filter = filter, pop = IslandItem.SECOND_TREE in popping)
    }
    if (IslandItem.GARDEN in items) {
        Placed(R.drawable.island_garden, Spots.GARDEN, 0.22f, w, h, 491f / 512f, filter = filter, pop = IslandItem.GARDEN in popping)
    }
    if (IslandItem.PIER in items) {
        Placed(R.drawable.island_pier, Spots.PIER, 0.30f, w, h, 477f / 512f, filter = filter, pop = IslandItem.PIER in popping)
    }
    if (view.mood == IslandMood.RETURNING && view.arrivingToday != null) {
        Placed(R.drawable.island_raft, Spots.RAFT, 0.22f, w, h, 512f / 455f)
    }
}

@Composable
private fun LighthouseGlow(w: Dp, h: Dp) {
    Canvas(Modifier.fillMaxSize()) {
        val c = Offset(size.width * Spots.LIGHTHOUSE.x, size.height * (Spots.LIGHTHOUSE.y - 0.17f))
        drawCircle(Brush.radialGradient(listOf(Color(0x88FFE9A0), Color.Transparent), c, size.width * 0.12f), size.width * 0.12f, c)
    }
}

/** Drawn for now; real art can replace it later. */
@Composable
private fun Waterfall(w: Dp, h: Dp, dusty: Boolean) {
    Canvas(Modifier.fillMaxSize()) {
        // A rainbow arc in the sky.
        if (!dusty) {
            val colours = listOf(0xFFFF6B6B, 0xFFFFB86B, 0xFFFFE66B, 0xFF7BE07B, 0xFF6BB8FF, 0xFFA07BFF)
            colours.forEachIndexed { i, c ->
                val r = size.width * (0.42f - i * 0.018f)
                drawArc(Color(c).copy(alpha = 0.45f), 190f, 160f, false,
                    topLeft = Offset(size.width * 0.5f - r, size.height * 0.34f - r * 0.6f), size = Size(r * 2, r * 1.2f),
                    style = androidx.compose.ui.graphics.drawscope.Stroke(size.width * 0.016f))
            }
        }
        // A little waterfall down the island's left edge.
        val top = Offset(size.width * 0.13f, size.height * 0.56f)
        drawRect(
            Brush.verticalGradient(listOf(Color(0xCCBFEFFF), Color(0x998FD8F0)), startY = top.y, endY = top.y + size.height * 0.16f),
            topLeft = top, size = Size(size.width * 0.04f, size.height * 0.16f),
            alpha = if (dusty) 0.25f else 1f
        )
    }
}

/** Evening warms the whole scene a little, and night darkens it, so the fire and lamp stand out. */
@Composable
private fun TimeTint(sky: IslandSky) {
    val tint = when (sky) {
        IslandSky.NIGHT -> Color(0x5C0B1638)
        IslandSky.EVENING -> Color(0x1FFF8A3D)
        else -> return
    }
    Canvas(Modifier.fillMaxSize()) { drawRect(tint, topLeft = Offset(0f, size.height * 0.3f)) }
}

/** A small campfire: logs, a flickering flame and a warm glow. Drawn for now; art can replace it. */
@Composable
private fun Bonfire(f: () -> Float, w: Dp, h: Dp) {
    Canvas(Modifier.fillMaxSize()) {
        val c = Offset(size.width * Spots.BONFIRE.x, size.height * Spots.BONFIRE.y)
        val u = size.width
        val glow = u * (0.22f + 0.02f * f())
        drawCircle(Brush.radialGradient(listOf(Color(0x88FFB347), Color.Transparent), c, glow), glow, c)
        // Two crossed logs.
        drawLine(Color(0xFF6B3E1F), c.copy(x = c.x - u * 0.035f, y = c.y + u * 0.004f), c.copy(x = c.x + u * 0.035f, y = c.y - u * 0.006f), u * 0.012f)
        drawLine(Color(0xFF7A4724), c.copy(x = c.x - u * 0.035f, y = c.y - u * 0.006f), c.copy(x = c.x + u * 0.035f, y = c.y + u * 0.004f), u * 0.012f)
        // The flame: three layers that flicker.
        drawOval(Color(0xFFFF6A2B), Offset(c.x - u * 0.022f, c.y - u * (0.055f + 0.01f * f())), Size(u * 0.044f, u * (0.055f + 0.01f * f())))
        drawOval(Color(0xFFFFA63D), Offset(c.x - u * 0.015f, c.y - u * (0.042f + 0.008f * f())), Size(u * 0.03f, u * (0.04f + 0.008f * f())))
        drawOval(Color(0xFFFFE27A), Offset(c.x - u * 0.008f, c.y - u * 0.028f), Size(u * 0.016f, u * 0.024f))
    }
}

/** Little footprints from the hut down to the shore, where the raft left from. */
@Composable
private fun Footprints() {
    Canvas(Modifier.fillMaxSize()) {
        val from = Offset(Spots.HUT.x + 0.04f, Spots.HUT.y + 0.03f)
        val to = Offset(0.80f, 0.86f)
        val prints = 9
        for (i in 0 until prints) {
            val t = i / (prints - 1f)
            val x = (from.x + (to.x - from.x) * t) * size.width + (if (i % 2 == 0) -1f else 1f) * size.width * 0.008f
            val y = (from.y + (to.y - from.y) * t) * size.height
            drawOval(Color(0x667A5A33), Offset(x, y), Size(size.width * 0.012f, size.width * 0.007f))
        }
    }
}

@Composable
private fun Bottle(w: Dp, h: Dp, onBottle: (() -> Unit)?) {
    val wDp = w * 0.13f
    val hDp = wDp * (338f / 512f)
    val modifier = Modifier
        .offset(w * Spots.BOTTLE.x - wDp / 2, h * Spots.BOTTLE.y - hDp)
        .size(wDp, hDp)
    Image(
        painterResource(R.drawable.island_bottle), null,
        if (onBottle != null) modifier.clickable { onBottle() } else modifier,
        contentScale = ContentScale.Fit
    )
}

@Composable
private fun Clouds(t: () -> Float, grey: Boolean) {
    val colour = if (grey) Color(0xCC9AA4B0) else Color(0xE6FFFFFF)
    Canvas(Modifier.fillMaxSize()) {
        for (i in 0 until 3) {
            val x = ((t() * (0.6f + i * 0.2f) + i * 0.37f) % 1.2f - 0.1f) * size.width
            val y = size.height * (0.06f + i * 0.07f)
            val r = size.width * (0.05f + i * 0.012f)
            drawCircle(colour, r, Offset(x, y))
            drawCircle(colour, r * 0.8f, Offset(x + r, y + r * 0.2f))
            drawCircle(colour, r * 0.7f, Offset(x - r * 0.9f, y + r * 0.25f))
        }
    }
}

@Composable
private fun Sparkles(t: () -> Float) {
    Canvas(Modifier.fillMaxSize()) {
        for (i in 0 until 5) {
            val a = (sin((t() * 30f + i * 1.3f)) + 1f) / 2f
            val c = Offset(size.width * (0.2f + i * 0.15f), size.height * (0.38f + (i % 2) * 0.05f))
            drawCircle(Color.White.copy(alpha = a * 0.8f), size.width * 0.006f, c)
        }
    }
}

/** The ocean tile, loaded once. */
private object ImageBitmapCache {
    @Composable
    fun ocean() = androidx.compose.ui.graphics.ImageBitmap.imageResource(R.drawable.ocean_tile)
}
