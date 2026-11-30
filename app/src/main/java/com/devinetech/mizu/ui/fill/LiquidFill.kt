package com.devinetech.mizu.ui.fill

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.CacheDrawScope
import androidx.compose.ui.draw.DrawResult
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import com.devinetech.mizu.ui.theme.MizuColors
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/** What gets filled. All painters share the same 100 × 120 outline, which is also the mask. */
class FillArt(
    val id: String,
    val normal: Painter,
    val happy: Painter = normal,
    val blink: Painter = normal
)

class LiquidPalette(
    val bright: Color = Color(0xFF8DF3FF),
    val mid: Color = Color(0xFF35BFE0),
    val deep: Color = Color(0xFF0B4F9E),
    val silhouette: Color = MizuColors.Silhouette
)

private val DefaultPalette = LiquidPalette()

/**
 * The hero of the Today screen: [art] filling with liquid up to [progress].
 *
 * Every liquid effect is drawn with [BlendMode.SrcAtop] onto an offscreen layer that already
 * holds the silhouette, so nothing can appear outside the character's shape. Only the golden
 * glow and sparkles for a finished goal are drawn outside it, on purpose.
 *
 * Animation state is read only while drawing, so there's no recomposition per frame.
 *
 * @param bumpKey goes up by one with each drink. An increase causes a splash.
 * @param splashStrength how hard the latest drink lands (about 0.6 to 1.6).
 */
@Composable
fun LiquidFill(
    art: FillArt,
    progress: Float,
    bumpKey: Int,
    description: String,
    modifier: Modifier = Modifier,
    splashStrength: Float = 1f,
    palette: LiquidPalette = DefaultPalette
) {
    val sim = remember(art.id) { LiquidSim(seed = art.id.hashCode()) }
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
    FillReactions(sim, art.id, progress, bumpKey, splashStrength)

    val full = progress >= 1f
    Box(
        modifier
            .aspectRatio(LiquidSim.WIDTH / LiquidSim.HEIGHT)
            .clearAndSetSemantics { contentDescription = description }
            .graphicsLayer {
                frame.longValue // redraw on every frame without recomposing
                val bob = sin(sim.time * 2.1f)
                transformOrigin = TransformOrigin(0.5f, 0.97f)
                translationY = -(bob + 1f) * 0.009f * size.height
                rotationZ = sim.tilt * 0.45f
                val swell = 1f + sim.pulse * 0.6f
                scaleX = swell * (1f + sim.squash + bob * 0.006f)
                scaleY = swell * (1f - sim.squash - bob * 0.006f)
            }
    ) {
        if (full) GoldenGlow(art.normal, sim, frame)
        Spacer(
            Modifier
                .fillMaxSize()
                .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                .drawWithCache { liquidLayer(art, palette, sim, frame) }
        )
        if (full) Sparkles(sim, frame)
    }
}

/** Splashes, milestone reactions and haptics. Draws nothing. */
@Composable
private fun FillReactions(
    sim: LiquidSim, artId: String, progress: Float, bumpKey: Int, splashStrength: Float
) {
    val haptics = LocalHapticFeedback.current
    var lastBump by remember(artId) { mutableIntStateOf(bumpKey) }
    var lastProgress by remember(artId) { mutableFloatStateOf(progress) }
    LaunchedEffect(artId, bumpKey, progress) {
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
}

internal fun quarter(progress: Float): Int = (progress.coerceIn(0f, 1f) * 4f + 0.0001f).toInt()

// ---------------------------------------------------------------------------
// The masked liquid
// ---------------------------------------------------------------------------

private const val WAVE_STEP = 2f // art units between points on the surface
private const val TAU = (2 * PI).toFloat()

private fun CacheDrawScope.liquidLayer(
    art: FillArt, palette: LiquidPalette, sim: LiquidSim, frame: LongState
): DrawResult {
    // Everything here is built once per size. The draw block below only reuses it.
    val u = size.width / LiquidSim.WIDTH
    val w = size.width
    val h = size.height
    val px = IntSize(w.roundToInt().coerceAtLeast(1), h.roundToInt().coerceAtLeast(1))
    val normal = raster(art.normal, px)
    val normalBrush = ShaderBrush(ImageShader(normal))
    val happyBrush = if (art.happy === art.normal) normalBrush else ShaderBrush(ImageShader(raster(art.happy, px)))
    val blinkBrush = if (art.blink === art.normal) normalBrush else ShaderBrush(ImageShader(raster(art.blink, px)))
    val silhouette = ColorFilter.tint(palette.silhouette)

    val back = Path()
    val front = Path()
    val frontRel = Path() // the front wave, but with its surface at y = 0
    val line = Path()

    val backBrush = Brush.verticalGradient(
        listOf(palette.mid, palette.deep), startY = 0f, endY = h
    )
    // Two gradients, so the surface is always bright and the bottom always deep, at any level.
    val surfaceBrush = Brush.verticalGradient(
        0f to palette.bright.copy(alpha = 0.62f),
        0.35f to palette.mid.copy(alpha = 0.34f),
        1f to palette.mid.copy(alpha = 0.16f),
        startY = 0f, endY = 60f * u
    )
    val depthBrush = Brush.verticalGradient(
        0f to Color.Transparent,
        0.45f to palette.deep.copy(alpha = 0.14f),
        1f to palette.deep.copy(alpha = 0.62f),
        startY = 0f, endY = h
    )
    val shineBrush = Brush.radialGradient(
        listOf(Color.White.copy(alpha = 0.34f), Color.Transparent),
        center = Offset(w * 0.30f, h * 0.34f), radius = w * 0.46f
    )
    val rimBrush = Brush.horizontalGradient(
        0f to Color.White.copy(alpha = 0.16f),
        0.2f to Color.Transparent,
        0.8f to Color.Transparent,
        1f to palette.deep.copy(alpha = 0.30f)
    )
    val glowWide = Stroke(9f * u, cap = StrokeCap.Round, join = StrokeJoin.Round)
    val glowSoft = Stroke(4f * u, cap = StrokeCap.Round, join = StrokeJoin.Round)
    val hairline = Stroke(1.1f * u, cap = StrokeCap.Round, join = StrokeJoin.Round)
    val bubbleRing = Stroke(0.45f * u)
    val caustics = CausticShader.create(w, h)

    return onDrawBehind {
        frame.longValue // subscribe: redraw each frame
        val t = sim.time
        val surface = sim.surfaceY * u
        val amp = sim.waveAmp
        val visible = sim.level > 0.004f

        // 1. The empty buddy: a solid silhouette (this is also the mask) with a hint of its face.
        drawImage(normal, colorFilter = silhouette)
        drawImage(normal, alpha = 0.13f)
        if (!visible) return@onDrawBehind

        // 2. Back wave: darker, slower and slightly higher, so it peeks out behind the front one.
        back.rewind()
        wave(back, null, null, u, surface - 1.6f * u, amp * 1.15f, sim.tilt * 0.6f, 1.25f, -t * 1.5f, 1.9f)
        drawPath(back, backBrush, alpha = 0.78f, blendMode = BlendMode.SrcAtop)

        // 3. Front wave: the full-colour buddy, then the liquid on top of it.
        front.rewind(); frontRel.rewind(); line.rewind()
        wave(front, frontRel, line, u, surface, amp, sim.tilt, 1.6f, t * 2.7f, 0f)
        val face = when {
            // A finished buddy keeps beaming every few seconds.
            sim.isJoyful || (sim.level > 0.99f && t % 7f < 2.4f) -> happyBrush
            blinking(t) -> blinkBrush
            else -> normalBrush
        }
        drawPath(front, face, blendMode = BlendMode.SrcAtop)

        // The tint clears as the goal gets close, so a finished buddy shows its true colours.
        val tint = 1f - 0.86f * LiquidSim.smooth(0.82f, 1f, sim.level)
        translate(top = surface) {
            drawPath(frontRel, surfaceBrush, alpha = tint, blendMode = BlendMode.SrcAtop)
        }
        drawPath(front, depthBrush, alpha = tint, blendMode = BlendMode.SrcAtop)
        if (caustics != null) {
            caustics.update(t)
            drawPath(front, caustics.brush, alpha = 0.35f + 0.65f * tint, blendMode = BlendMode.SrcAtop)
        }
        drawPath(front, rimBrush, alpha = tint, blendMode = BlendMode.SrcAtop)
        drawPath(front, shineBrush, alpha = 0.5f + 0.5f * tint, blendMode = BlendMode.SrcAtop)

        // 4. Bubbles. They fade in just above the feet and pop at the surface.
        for (i in 0 until LiquidSim.BUBBLES) {
            val by = sim.bubbleY[i]
            if (by > LiquidSim.HEIGHT) continue
            val r = sim.bubbleR[i] * u
            val c = Offset(sim.bubbleX[i] * u, by * u)
            val a = LiquidSim.smooth(sim.surfaceY, sim.surfaceY + 7f, by) * (0.45f + 0.55f * tint)
            drawCircle(Color.White, r, c, alpha = 0.16f * a, blendMode = BlendMode.SrcAtop)
            drawCircle(Color.White, r, c, alpha = 0.62f * a, style = bubbleRing, blendMode = BlendMode.SrcAtop)
            drawCircle(
                Color.White, r * 0.28f, Offset(c.x - r * 0.36f, c.y - r * 0.36f),
                alpha = 0.9f * a, blendMode = BlendMode.SrcAtop
            )
        }

        // 5. The glowing surface, with a thin white highlight on top.
        if (sim.level < 0.985f) {
            drawPath(line, palette.bright, alpha = 0.13f, style = glowWide, blendMode = BlendMode.SrcAtop)
            drawPath(line, palette.bright, alpha = 0.30f, style = glowSoft, blendMode = BlendMode.SrcAtop)
            drawPath(line, Color.White, alpha = 0.92f, style = hairline, blendMode = BlendMode.SrcAtop)
        }

        // 6. Splash droplets.
        for (i in 0 until LiquidSim.DROPS) {
            val life = sim.dropLife[i]
            if (life <= 0f) continue
            val r = sim.dropR[i] * u
            val c = Offset(sim.dropX[i] * u, sim.dropY[i] * u)
            val a = (life * 2.4f).coerceAtMost(1f)
            drawCircle(palette.bright, r, c, alpha = a, blendMode = BlendMode.SrcAtop)
            drawCircle(
                Color.White, r * 0.38f, Offset(c.x - r * 0.3f, c.y - r * 0.3f),
                alpha = a, blendMode = BlendMode.SrcAtop
            )
        }
    }
}

/** A quick blink every few seconds. */
private fun blinking(time: Float): Boolean {
    val t = time % 4.3f
    return t > 4.15f || (t > 3.85f && t < 3.95f)
}

/**
 * Adds one wave to [body] (closed down to the bottom edge). It can also add the same wave with
 * its surface at y = 0 to [relative], and just the surface curve to [surfaceLine].
 */
private fun wave(
    body: Path, relative: Path?, surfaceLine: Path?,
    u: Float, surface: Float, amp: Float, tilt: Float,
    waves: Float, phase: Float, shift: Float
) {
    val left = -6f
    val right = LiquidSim.WIDTH + 6f
    val bottom = (LiquidSim.HEIGHT + 6f) * u
    var x = left
    var first = true
    while (x <= right + 0.01f) {
        val n = x / LiquidSim.WIDTH
        val ripple = sin(n * TAU * waves + phase + shift) * amp +
            sin(n * TAU * (waves * 1.9f) - phase * 0.7f + shift) * amp * 0.32f
        val y = (ripple + (n - 0.5f) * 2f * tilt) * u
        val px = x * u
        if (first) {
            body.moveTo(px, surface + y)
            relative?.moveTo(px, y)
            surfaceLine?.moveTo(px, surface + y)
            first = false
        } else {
            body.lineTo(px, surface + y)
            relative?.lineTo(px, y)
            surfaceLine?.lineTo(px, surface + y)
        }
        x += WAVE_STEP
    }
    body.lineTo(right * u, bottom)
    body.lineTo(left * u, bottom)
    body.close()
    relative?.let {
        it.lineTo(right * u, bottom - surface)
        it.lineTo(left * u, bottom - surface)
        it.close()
    }
}

/** Draws [painter] once into a bitmap, so each frame reuses pixels instead of vector paths. */
internal fun CacheDrawScope.raster(
    painter: Painter, size: IntSize, filter: ColorFilter? = null
): ImageBitmap {
    val bitmap = ImageBitmap(size.width, size.height)
    CanvasDrawScope().draw(this, layoutDirection, Canvas(bitmap), Size(size.width.toFloat(), size.height.toFloat())) {
        with(painter) { draw(this@draw.size, colorFilter = filter) }
    }
    return bitmap
}

// ---------------------------------------------------------------------------
// 100 %: golden glow and sparkles (drawn outside the mask on purpose)
// ---------------------------------------------------------------------------

private const val GLOW_PAD = 12f // art units of room around the buddy
private const val GLOW_DOTS = 14

private val GoldLight = Color(0xFFFFE9A8)
private val Gold = Color(0xFFFFC94D)

@Composable
private fun GoldenGlow(painter: Painter, sim: LiquidSim, frame: LongState) {
    Spacer(
        Modifier
            .fillMaxSize()
            .drawWithCache {
                val u = size.width / LiquidSim.WIDTH
                // Baked once at half size: it's blurry anyway, and this keeps it cheap.
                val s = 0.5f
                val art = IntSize(
                    (size.width * s).roundToInt().coerceAtLeast(1),
                    (size.height * s).roundToInt().coerceAtLeast(1)
                )
                val pad = (GLOW_PAD * u * s).roundToInt()
                val mask = raster(painter, art)
                val out = IntSize(art.width + pad * 2, art.height + pad * 2)
                val bitmap = ImageBitmap(out.width, out.height)
                val halo = ColorFilter.tint(Gold)
                val edge = ColorFilter.tint(GoldLight)
                CanvasDrawScope().draw(
                    this, layoutDirection, Canvas(bitmap), Size(out.width.toFloat(), out.height.toFloat())
                ) {
                    fun ring(radius: Float, alpha: Float, filter: ColorFilter) {
                        for (i in 0 until GLOW_DOTS) {
                            val a = i * TAU / GLOW_DOTS
                            drawImage(
                                mask,
                                Offset(pad + cos(a) * radius * u * s, pad + sin(a) * radius * u * s),
                                alpha = alpha, colorFilter = filter
                            )
                        }
                    }
                    ring(9.5f, 0.022f, halo)
                    ring(7f, 0.04f, halo)
                    ring(4.6f, 0.09f, halo)
                    ring(2.7f, 0.30f, halo)
                    ring(1.3f, 1f, edge)
                }
                val topLeft = IntOffset(-(pad / s).roundToInt(), -(pad / s).roundToInt())
                val shown = IntSize((out.width / s).roundToInt(), (out.height / s).roundToInt())
                onDrawBehind {
                    frame.longValue
                    // Not a layer alpha: that would clip the glow to this box.
                    val alpha = 0.80f + 0.20f * sin(sim.time * 2.6f)
                    drawImage(bitmap, dstOffset = topLeft, dstSize = shown, alpha = alpha)
                }
            }
    )
}

// x, y, size (art units) and phase for each sparkle.
private val SPARKLES = floatArrayOf(
    8f, 30f, 5.0f, 0.0f,
    92f, 24f, 6.2f, 1.1f,
    4f, 72f, 4.2f, 2.3f,
    97f, 66f, 4.8f, 3.2f,
    18f, 6f, 4.4f, 4.1f,
    82f, 4f, 3.8f, 5.0f,
    14f, 104f, 3.6f, 5.8f,
    90f, 100f, 4.4f, 0.6f
)

@Composable
private fun Sparkles(sim: LiquidSim, frame: LongState) {
    Spacer(
        Modifier.fillMaxSize().drawWithCache {
            val u = size.width / LiquidSim.WIDTH
            val star = Path()
            onDrawBehind {
                frame.longValue
                var i = 0
                while (i < SPARKLES.size) {
                    val twinkle = sin(sim.time * 2.4f + SPARKLES[i + 3])
                    if (twinkle > 0f) {
                        val r = SPARKLES[i + 2] * u * twinkle
                        sparklePath(star, SPARKLES[i] * u, SPARKLES[i + 1] * u, r)
                        drawPath(star, GoldLight, alpha = twinkle)
                    }
                    i += 4
                }
            }
        }
    )
}

/** Four-pointed star. Clears and reuses [path]. */
internal fun sparklePath(path: Path, cx: Float, cy: Float, r: Float) {
    val k = r * 0.16f
    path.rewind()
    path.moveTo(cx, cy - r)
    path.quadraticTo(cx + k, cy - k, cx + r, cy)
    path.quadraticTo(cx + k, cy + k, cx, cy + r)
    path.quadraticTo(cx - k, cy + k, cx - r, cy)
    path.quadraticTo(cx - k, cy - k, cx, cy - r)
    path.close()
}
