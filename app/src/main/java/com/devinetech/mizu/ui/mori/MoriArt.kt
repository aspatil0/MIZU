package com.devinetech.mizu.ui.mori

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.lerp
import com.devinetech.mizu.data.MoriLand
import com.devinetech.mizu.data.MoriPlant
import com.devinetech.mizu.data.MoriPlot
import com.devinetech.mizu.data.MoriSpecies
import com.devinetech.mizu.data.MoriStage
import com.devinetech.mizu.data.PLOT_COLUMNS
import com.devinetech.mizu.data.PLOT_SPOTS
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/*
 * Mori's diorama, drawn in code: a floating chunk of land (soil layers on its sides and a faceted
 * rock underneath) in an isometric view that can turn, with low-poly trees in flat shading, two or
 * three tones per shape and no outlines. Nothing here is a picture, so every species, stage and
 * plot is the same few shapes in different colours.
 *
 * [MoriPainter.drawGround] draws what never moves (the land, its cracks, grass and flowers, the
 * stream bed and the plants' shadows); MoriScene keeps it in its own layer, redrawn only when the
 * plot or the angle changes. [MoriPainter.drawLife] draws what does: the water, the trees with
 * their leaves swaying, fireflies, birds and petals. Neither allocates while drawing: the painter
 * reuses one Path and its arrays.
 */

/** The land is 6 wide; the rows have a gap after the third, where the stream runs. */
internal const val PLOT_W = 6f
internal const val STREAM_GAP = 0.6f
internal const val PLOT_D = 5f + STREAM_GAP
private const val STREAM_Y = 3f + STREAM_GAP / 2

/** How flat the view is (vertical squash of the ground). */
private const val TILT = 0.56f

/** The soil's depth, and how far the rock underneath hangs below it. */
private const val SOIL = 0.62f
private const val KEEL = 1.05f

/** The four angles the plot rests at: 45° turned, then each quarter turn. */
internal fun restingYaw(step: Int): Float = (PI / 4 + step * PI / 2).toFloat()

/** A number from 0 to 1 that's always the same for the same inputs. */
internal fun hash01(a: Int, b: Int, c: Int = 0): Float {
    var h = a * 374761393 + b * 668265263 + c * 1442695041
    h = (h xor (h ushr 13)) * 1274126177
    h = h xor (h ushr 16)
    return (h and 0xFFFF) / 65535f
}

/** Where spot [spot] is on the land, in plot units. A little off the grid, so it looks planted by hand. */
internal fun spotX(spot: Int, land: MoriLand): Float = spot % PLOT_COLUMNS + 0.5f + (hash01(spot, land.ordinal, 1) - 0.5f) * 0.22f

internal fun spotY(spot: Int, land: MoriLand): Float {
    val row = spot / PLOT_COLUMNS
    return row + 0.5f + (if (row >= 3) STREAM_GAP else 0f) + (hash01(spot, land.ordinal, 2) - 0.5f) * 0.18f
}

/** The stream's middle line across the land. */
private fun streamY(x: Float, land: MoriLand): Float = STREAM_Y + 0.09f * sin(x * 1.5f + land.ordinal)

/**
 * The isometric camera. Mutable and reused, so drawing allocates nothing. [s] is pixels per
 * plot unit; [yaw] turns the land around its middle.
 */
internal class Iso {
    var cx = 0f
    var cy = 0f
    var s = 1f
    private var cosY = 1f
    private var sinY = 0f

    fun set(width: Float, height: Float, yaw: Float, zoom: Float = 1f) {
        s = min(width / 8.6f, height / 8.4f) * zoom
        cx = width / 2f
        cy = height / 2f - 0.05f * s
        cosY = cos(yaw)
        sinY = sin(yaw)
    }

    fun x(wx: Float, wy: Float): Float = cx + ((wx - PLOT_W / 2) * cosY - (wy - PLOT_D / 2) * sinY) * s
    fun y(wx: Float, wy: Float, wz: Float = 0f): Float = cy + ((wx - PLOT_W / 2) * sinY + (wy - PLOT_D / 2) * cosY) * s * TILT - wz * s

    /** Bigger is nearer the viewer: draw it later. */
    fun depth(wx: Float, wy: Float): Float = (wx - PLOT_W / 2) * sinY + (wy - PLOT_D / 2) * cosY

    /** How much a side facing (nx, ny) faces the viewer, and how much it faces left (towards the light). */
    fun facing(nx: Float, ny: Float): Float = nx * sinY + ny * cosY
    fun towardsLeft(nx: Float, ny: Float): Float = -(nx * cosY - ny * sinY)
}

// ---------- Colours ----------

private fun Color.times(f: Float) = Color((red * f).coerceIn(0f, 1f), (green * f).coerceIn(0f, 1f), (blue * f).coerceIn(0f, 1f), alpha)

/** Greyer by [amount]: a thirsty plant is 20 % greyer. */
internal fun Color.desaturated(amount: Float): Color {
    val l = 0.3f * red + 0.59f * green + 0.11f * blue
    return Color(red + (l - red) * amount, green + (l - green) * amount, blue + (l - blue) * amount, alpha)
}

private val Moon = Color(0xFF1E3552)

/** Lit by moonlight: cooler and darker, never black. */
private fun Color.moonlit(): Color = lerp(this, Moon, 0.42f).times(0.92f)

/**
 * A plot's colours. [ground] goes from dry to flowering as full trees grow on it (0, 5, 15 and 30
 * trees); [strata] are its soil layers, top to bottom.
 */
internal class LandPalette(
    val ground: List<Color>,
    val crack: Color,
    val strata: List<Color>,
    val flowers: List<Color>,
    val bed: Color,
    val water: Color,
    val waterLight: Color
)

private fun c(hex: Long) = Color(hex)

internal fun MoriLand.palette(): LandPalette = when (this) {
    MoriLand.HOME -> LandPalette(
        listOf(c(0xFFC9A97A), c(0xFFB3BC7A), c(0xFF6E9F5A), c(0xFF5F9853)), c(0xFF9C7C52),
        listOf(c(0xFF8A6A45), c(0xFF6E5236), c(0xFF54443A)), listOf(c(0xFFF4F1E8), c(0xFFF2D06B), c(0xFFE9A6B8)),
        c(0xFF7A6A4E), c(0xFF5AA9D6), c(0xFFBFE6FA)
    )
    MoriLand.RIVER -> LandPalette(
        listOf(c(0xFFD3C08F), c(0xFFA8C48A), c(0xFF5FA06A), c(0xFF4E9663)), c(0xFFAA9464),
        listOf(c(0xFF7E6A4E), c(0xFF5D4E3E), c(0xFF4A4640)), listOf(c(0xFFF7F3E6), c(0xFF9FC6F0), c(0xFFF2D06B)),
        c(0xFF6F6650), c(0xFF4C9FD8), c(0xFFC4E8FB)
    )
    MoriLand.VALLEY -> LandPalette(
        listOf(c(0xFFB5AF98), c(0xFF9DB384), c(0xFF5D8F5B), c(0xFF4F8657)), c(0xFF8E8874),
        listOf(c(0xFF77746A), c(0xFF5E5D57), c(0xFF48484B)), listOf(c(0xFFB9A2DE), c(0xFFF4F1E8), c(0xFFF2D06B)),
        c(0xFF64625A), c(0xFF5BA4CF), c(0xFFC7E6F5)
    )
    MoriLand.GARDEN -> LandPalette(
        listOf(c(0xFFD8C2A4), c(0xFFBCC69A), c(0xFF80AE74), c(0xFF73A86F)), c(0xFFB09878),
        listOf(c(0xFF8C6B55), c(0xFF6E5444), c(0xFF574538)), listOf(c(0xFFF6C3D1), c(0xFFFFFFFF), c(0xFFF2A9BE)),
        c(0xFF7D6A58), c(0xFF6BB1D8), c(0xFFD2ECFA)
    )
    MoriLand.OASIS -> LandPalette(
        listOf(c(0xFFE2C78C), c(0xFFD4C688), c(0xFFA6BC70), c(0xFF8DB169)), c(0xFFC0A266),
        listOf(c(0xFFC79A62), c(0xFFA77B4D), c(0xFF876343)), listOf(c(0xFFF2D06B), c(0xFFF09A6B), c(0xFFF7F3E6)),
        c(0xFFB59563), c(0xFF3FB0C9), c(0xFFC5F0F5)
    )
    MoriLand.SNOW -> LandPalette(
        listOf(c(0xFFE6ECF1), c(0xFFDAE5E2), c(0xFFC3D9C7), c(0xFFB2D1BA)), c(0xFFB9C4CE),
        listOf(c(0xFF9AA6B2), c(0xFF77838F), c(0xFF5D6773)), listOf(c(0xFFFFFFFF), c(0xFFAFCBEF), c(0xFFE7D4F4)),
        c(0xFF9AA8B5), c(0xFF8CC3E3), c(0xFFF0FAFF)
    )
}

/** The ground's colour with [trees] full trees on the plot, blended between the four stops. */
internal fun LandPalette.groundFor(trees: Int): Color {
    val stops = intArrayOf(0, 5, 15, 30)
    val t = trees.coerceIn(0, 30)
    for (i in 0 until 3) {
        if (t <= stops[i + 1]) return lerp(ground[i], ground[i + 1], (t - stops[i]).toFloat() / (stops[i + 1] - stops[i]))
    }
    return ground[3]
}

/** A tree's colours: leaves in three tones (base, shade, light) and its trunk in two. */
internal class TreeLook(val leaf: Color, val shade: Color, val light: Color, val trunk: Color, val trunkShade: Color) {
    fun map(f: (Color) -> Color) = TreeLook(f(leaf), f(shade), f(light), f(trunk), f(trunkShade))
}

internal fun MoriSpecies.look(): TreeLook = when (this) {
    MoriSpecies.NEEM -> TreeLook(c(0xFF5E9B4E), c(0xFF44773C), c(0xFF80B865), c(0xFF6B4E37), c(0xFF4E3826))
    MoriSpecies.BANYAN -> TreeLook(c(0xFF4F8A47), c(0xFF3A6A37), c(0xFF6FA45E), c(0xFF7A5E45), c(0xFF5A4432))
    MoriSpecies.PINE -> TreeLook(c(0xFF3F7A55), c(0xFF2C5A40), c(0xFF5C9771), c(0xFF5F4330), c(0xFF442F21))
    MoriSpecies.MAPLE -> TreeLook(c(0xFFD9733F), c(0xFFB0532D), c(0xFFF09A5A), c(0xFF5E4231), c(0xFF432E22))
    MoriSpecies.BAMBOO -> TreeLook(c(0xFF9DBF5A), c(0xFF789A42), c(0xFFBCD67C), c(0xFFA9C26A), c(0xFF83A04B))
    MoriSpecies.SAKURA -> TreeLook(c(0xFFF0B3C4), c(0xFFDA8FA5), c(0xFFF9D3DD), c(0xFF5A3F35), c(0xFF402B24))
}

/** How big each stage is, as a share of a full tree. */
private fun MoriStage.growth(): Float = when (this) {
    MoriStage.SEED, MoriStage.SPROUT -> 0f
    MoriStage.SAPLING -> 0.42f
    MoriStage.YOUNG -> 0.64f
    MoriStage.TREE -> 0.84f
    MoriStage.FULL -> 1f
}

private val Gold = Color(0xFFFFD35C)
private val Firefly = Color(0xFFE6F59A)

// ---------- The painter ----------

/**
 * Draws one plot. Make one per plot and theme ([night] is the dark theme's moonlight) and keep it:
 * it holds the colours, worked out once, and the Path and arrays drawing reuses.
 */
internal class MoriPainter(val land: MoriLand, val night: Boolean) {
    val iso = Iso()
    private val path = Path()
    private val palette = land.palette().let { p ->
        if (!night) p else LandPalette(
            p.ground.map { it.moonlit() }, p.crack.moonlit(), p.strata.map { it.moonlit() },
            p.flowers.map { it.moonlit() }, p.bed.moonlit(), lerp(p.water, Color(0xFF7FC6E8), 0.2f).moonlit(), p.waterLight.moonlit()
        )
    }
    private val looks = MoriSpecies.entries.map { s -> s.look().let { if (night) it.map { c -> c.moonlit() } else it } }
    private val thirstyLooks = looks.map { l -> l.map { it.desaturated(0.2f) } }
    private val seedSoil = palette.strata[0].times(1.05f)
    private val order = IntArray(PLOT_SPOTS)
    private val depths = FloatArray(PLOT_SPOTS)
    private val xs = FloatArray(8)
    private val ys = FloatArray(8)

    private fun DrawScope.poly(color: Color, n: Int, alpha: Float = 1f) {
        path.reset()
        path.moveTo(xs[0], ys[0])
        for (i in 1 until n) path.lineTo(xs[i], ys[i])
        path.close()
        drawPath(path, color, alpha = alpha)
    }

    private fun DrawScope.quad(color: Color, x0: Float, y0: Float, x1: Float, y1: Float, x2: Float, y2: Float, x3: Float, y3: Float) {
        xs[0] = x0; ys[0] = y0; xs[1] = x1; ys[1] = y1; xs[2] = x2; ys[2] = y2; xs[3] = x3; ys[3] = y3
        poly(color, 4)
    }

    private fun DrawScope.tri(color: Color, x0: Float, y0: Float, x1: Float, y1: Float, x2: Float, y2: Float, alpha: Float = 1f) {
        xs[0] = x0; ys[0] = y0; xs[1] = x1; ys[1] = y1; xs[2] = x2; ys[2] = y2
        poly(color, 3, alpha)
    }

    // ---------- What never moves ----------

    /** The land: its shadow, the rock under it, its soil sides, the top, and everything lying on it. */
    fun DrawScope.drawGround(plot: MoriPlot) {
        val iso = iso
        val s = iso.s
        val trees = plot.trees
        val ground = palette.groundFor(trees)

        // A soft shadow far below, where the chunk of land floats.
        val shadowY = iso.cy + (SOIL + KEEL + 1.6f) * s
        val shadow = Brush.radialGradient(
            listOf(Color.Black.copy(alpha = if (night) 0.22f else 0.10f), Color.Transparent), Offset(iso.cx, shadowY), 3.2f * s
        )
        scale(1f, 0.22f, Offset(iso.cx, shadowY)) { drawCircle(shadow, 3.2f * s, Offset(iso.cx, shadowY)) }

        // The sides that face the viewer (by each edge's outward direction): the rock under all of
        // them first, then their soil, so no rock is drawn over soil at a corner.
        for (edge in 0 until 4) {
            val nx = EDGE_NX[edge]
            val ny = EDGE_NY[edge]
            if (iso.facing(nx, ny) <= 0.001f) continue
            drawKeel(cornerX(edge), cornerY(edge), cornerX(edge + 1), cornerY(edge + 1), edge, 0.84f + 0.16f * iso.towardsLeft(nx, ny))
        }
        for (edge in 0 until 4) {
            val nx = EDGE_NX[edge]
            val ny = EDGE_NY[edge]
            if (iso.facing(nx, ny) <= 0.001f) continue
            val ax = cornerX(edge)
            val ay = cornerY(edge)
            val bx = cornerX(edge + 1)
            val by = cornerY(edge + 1)
            val light = 0.84f + 0.16f * iso.towardsLeft(nx, ny)
            // Soil layers: a grassy lip, then the strata.
            val bands = BANDS
            for (b in 0 until 4) {
                val col = (if (b == 0) ground.times(0.78f) else palette.strata[b - 1]).times(light)
                quad(
                    col,
                    iso.x(ax, ay), iso.y(ax, ay, -bands[b]), iso.x(bx, by), iso.y(bx, by, -bands[b]),
                    iso.x(bx, by), iso.y(bx, by, -bands[b + 1]), iso.x(ax, ay), iso.y(ax, ay, -bands[b + 1])
                )
            }
        }

        // The top: small tiles in two triangles each, every one a shade apart (low-poly).
        val nx = 12
        val ny = 14
        val tw = PLOT_W / nx
        val th = PLOT_D / ny
        for (i in 0 until nx) for (j in 0 until ny) {
            val x0 = i * tw
            val y0 = j * th
            val x1 = x0 + tw
            val y1 = y0 + th
            val a = ground.times(0.965f + 0.07f * hash01(i, j, land.ordinal))
            val b = ground.times(0.965f + 0.07f * hash01(j, i, land.ordinal + 7))
            tri(a, iso.x(x0, y0), iso.y(x0, y0), iso.x(x1, y0), iso.y(x1, y0), iso.x(x1, y1), iso.y(x1, y1))
            tri(b, iso.x(x0, y0), iso.y(x0, y0), iso.x(x1, y1), iso.y(x1, y1), iso.x(x0, y1), iso.y(x0, y1))
        }

        // Dry land is cracked; the cracks fade as the first five trees grow.
        if (trees < 5) {
            val alpha = (1f - trees / 5f) * 0.6f
            val width = (s * 0.022f).coerceAtLeast(1f)
            for (k in 0 until 9) {
                var x = 0.5f + hash01(k, 3, land.ordinal) * (PLOT_W - 1f)
                var y = 0.5f + hash01(k, 4, land.ordinal) * (PLOT_D - 1f)
                for (seg in 0 until 4) {
                    val angle = hash01(k, seg, 9) * 2f * PI.toFloat()
                    val len = 0.18f + 0.16f * hash01(seg, k, 5)
                    val x2 = (x + cos(angle) * len).coerceIn(0.1f, PLOT_W - 0.1f)
                    val y2 = (y + sin(angle) * len).coerceIn(0.1f, PLOT_D - 0.1f)
                    drawLine(palette.crack, Offset(iso.x(x, y), iso.y(x, y)), Offset(iso.x(x2, y2), iso.y(x2, y2)), width, StrokeCap.Round, alpha = alpha)
                    x = x2
                    y = y2
                }
            }
        }

        // Grass tufts from the third tree, then tiny flowers from the twelfth.
        val tufts = if (trees < 3) 0 else min(48, trees * 3)
        val blade = (s * 0.018f).coerceAtLeast(1f)
        val grass = ground.times(0.78f)
        for (k in 0 until tufts) {
            val x = 0.2f + hash01(k, 11, land.ordinal) * (PLOT_W - 0.4f)
            val y = 0.2f + hash01(k, 12, land.ordinal) * (PLOT_D - 0.4f)
            if (plot.hasStream && abs(y - streamY(x, land)) < 0.34f) continue
            val bx = iso.x(x, y)
            val by = iso.y(x, y)
            for (b in -1..1) drawLine(grass, Offset(bx, by), Offset(bx + b * 0.035f * s, by - 0.07f * s), blade, StrokeCap.Round)
        }
        val flowers = if (trees < 12) 0 else min(60, (trees - 11) * 3)
        for (k in 0 until flowers) {
            val x = 0.2f + hash01(k, 21, land.ordinal) * (PLOT_W - 0.4f)
            val y = 0.2f + hash01(k, 22, land.ordinal) * (PLOT_D - 0.4f)
            if (plot.hasStream && abs(y - streamY(x, land)) < 0.34f) continue
            drawCircle(palette.flowers[k % palette.flowers.size], 0.028f * s, Offset(iso.x(x, y), iso.y(x, y)))
        }

        // The stream's bed, once ten trees have grown here. The water itself moves, in drawLife.
        if (plot.hasStream) streamBand(0.27f, palette.bed, 1f)

        // Each plant's soft shadow, cast down and to the right (the light is upper left).
        plot.plants.forEach { p ->
            val k = p.stage.growth()
            val r = (if (k == 0f) 0.12f else 0.18f + 0.32f * k) * s
            val x = spotX(p.spot, land) + 0.08f
            val y = spotY(p.spot, land) + 0.08f
            drawOval(
                Color.Black, Offset(iso.x(x, y) - r, iso.y(x, y) - r * TILT * 0.8f), Size(2 * r, 2 * r * TILT * 0.8f),
                alpha = if (night) 0.18f else 0.11f
            )
        }
    }

    private fun cornerX(i: Int): Float = when (i % 4) { 0, 3 -> 0f; else -> PLOT_W }
    private fun cornerY(i: Int): Float = when (i % 4) { 0, 1 -> 0f; else -> PLOT_D }

    /** The rock under one side: faceted down to a point below the middle. */
    private fun DrawScope.drawKeel(ax: Float, ay: Float, bx: Float, by: Float, edge: Int, light: Float) {
        val kx = PLOT_W / 2 + 0.3f
        val ky = PLOT_D / 2 - 0.2f
        val kz = -SOIL - KEEL
        val rock = palette.strata[2]
        val steps = 4
        for (j in 0 until steps) {
            val t0 = j / steps.toFloat()
            val t1 = (j + 1) / steps.toFloat()
            val px0 = ax + (bx - ax) * t0
            val py0 = ay + (by - ay) * t0
            val px1 = ax + (bx - ax) * t1
            val py1 = ay + (by - ay) * t1
            // A ring of points part of the way to the keel, at uneven depths.
            val d0 = 0.42f + 0.12f * hash01(edge, j, 31)
            val d1 = 0.42f + 0.12f * hash01(edge, j + 1, 31)
            val z0 = -SOIL - KEEL * (0.35f + 0.2f * hash01(edge, j, 32))
            val z1 = -SOIL - KEEL * (0.35f + 0.2f * hash01(edge, j + 1, 32))
            val qx0 = px0 + (kx - px0) * d0
            val qy0 = py0 + (ky - py0) * d0
            val qx1 = px1 + (kx - px1) * d1
            val qy1 = py1 + (ky - py1) * d1
            tri(
                rock.times(light * (0.72f + 0.08f * hash01(edge, j, 33))),
                iso.x(qx0, qy0), iso.y(qx0, qy0, z0), iso.x(qx1, qy1), iso.y(qx1, qy1, z1), iso.x(kx, ky), iso.y(kx, ky, kz)
            )
            quad(
                rock.times(light * (0.86f + 0.1f * hash01(edge, j, 34))),
                iso.x(px0, py0), iso.y(px0, py0, -SOIL), iso.x(px1, py1), iso.y(px1, py1, -SOIL),
                iso.x(qx1, qy1), iso.y(qx1, qy1, z1), iso.x(qx0, qy0), iso.y(qx0, qy0, z0)
            )
        }
    }

    /** A band along the stream, [half] wide on each side of its middle. */
    private fun DrawScope.streamBand(half: Float, color: Color, alpha: Float) {
        path.reset()
        val steps = 24
        for (i in 0..steps) {
            val x = PLOT_W * i / steps
            val y = streamY(x, land) - half
            if (i == 0) path.moveTo(iso.x(x, y), iso.y(x, y)) else path.lineTo(iso.x(x, y), iso.y(x, y))
        }
        for (i in steps downTo 0) {
            val x = PLOT_W * i / steps
            val y = streamY(x, land) + half
            path.lineTo(iso.x(x, y), iso.y(x, y))
        }
        path.close()
        drawPath(path, color, alpha = alpha)
    }

    // ---------- What moves ----------

    /**
     * The living part, at [time] seconds: the stream's water ([level] is today's progress, 0 to 1),
     * the plants (back to front), and the small life around them. [glow] (0 to 1) pulses the trees
     * in [glowIds]. [still] draws everything at rest.
     */
    fun DrawScope.drawLife(
        plot: MoriPlot, time: Float, level: Float, thirsty: Boolean,
        glowIds: Set<String> = emptySet(), glow: Float = 0f, still: Boolean = false
    ) {
        val iso = iso
        val s = iso.s
        val t = if (still) 0f else time

        if (plot.hasStream) {
            val half = 0.03f + 0.19f * level.coerceIn(0f, 1f)
            streamBand(half, palette.water, 0.92f)
            // Light moving along the water.
            if (level > 0.05f) for (k in 0 until 6) {
                val x0 = ((t * 0.11f + k / 6f) % 1f) * (PLOT_W - 0.4f)
                val x1 = x0 + 0.3f
                val y0 = streamY(x0, land) + (hash01(k, 41) - 0.5f) * half
                val y1 = streamY(x1, land) + (hash01(k, 41) - 0.5f) * half
                drawLine(
                    palette.waterLight, Offset(iso.x(x0, y0), iso.y(x0, y0)), Offset(iso.x(x1, y1), iso.y(x1, y1)),
                    (s * 0.022f).coerceAtLeast(1f), StrokeCap.Round, alpha = 0.55f
                )
            }
            // Today's goal reached: a soft sparkle runs along it.
            if (level >= 1f) for (k in 0 until 4) {
                val x = ((t * 0.18f + k / 4f) % 1f) * PLOT_W
                val y = streamY(x, land)
                val a = 0.5f + 0.5f * sin(t * 4f + k * 1.7f)
                val r = 0.07f * s * (0.6f + 0.4f * a)
                val px = iso.x(x, y)
                val py = iso.y(x, y) - 0.03f * s
                drawLine(Color.White, Offset(px - r, py), Offset(px + r, py), (s * 0.016f).coerceAtLeast(1f), StrokeCap.Round, alpha = 0.85f * a)
                drawLine(Color.White, Offset(px, py - r), Offset(px, py + r), (s * 0.016f).coerceAtLeast(1f), StrokeCap.Round, alpha = 0.85f * a)
                drawCircle(Color.White, r * 0.35f, Offset(px, py), alpha = a)
            }
        }

        // The plants, back to front. A simple insertion sort into reused arrays: at most 30.
        val plants = plot.plants
        val n = min(plants.size, PLOT_SPOTS)
        for (i in 0 until n) {
            val p = plants[i]
            val d = iso.depth(spotX(p.spot, land), spotY(p.spot, land))
            var j = i - 1
            while (j >= 0 && depths[j] > d) {
                depths[j + 1] = depths[j]
                order[j + 1] = order[j]
                j--
            }
            depths[j + 1] = d
            order[j + 1] = i
        }
        for (i in 0 until n) {
            val p = plants[order[i]]
            val wx = spotX(p.spot, land)
            val wy = spotY(p.spot, land)
            drawPlant(
                p, iso.x(wx, wy), iso.y(wx, wy), s, t, thirsty && !p.isFull,
                if (p.id in glowIds) glow else 0f
            )
        }

        // Moonlight: fireflies drift over the full trees.
        if (night) {
            var shown = 0
            for (i in 0 until n) {
                val p = plants[i]
                if (!p.isFull || shown >= 14) continue
                shown++
                val ph = hash01(p.spot, 51) * 6.28f
                val fx = iso.x(spotX(p.spot, land), spotY(p.spot, land)) + sin(t * 0.6f + ph) * 0.45f * s
                val fy = iso.y(spotX(p.spot, land), spotY(p.spot, land), 1.55f) + cos(t * 0.45f + ph) * 0.28f * s
                val a = 0.45f + 0.55f * (0.5f + 0.5f * sin(t * 2.1f + ph * 3f))
                drawCircle(Firefly, 0.09f * s, Offset(fx, fy), alpha = 0.16f * a)
                drawCircle(Firefly, 0.028f * s, Offset(fx, fy), alpha = a)
            }
        } else if (!still) {
            drawBirds(t)
        }
        if (land == MoriLand.GARDEN && !still) drawPetals(t)
    }

    /** Now and then two birds cross the sky, slowly. */
    private fun DrawScope.drawBirds(t: Float) {
        val cycle = 26f
        val p = (t % cycle) / 8f
        if (p >= 1f) return
        val w = size.width
        val x = -0.08f * w + p * 1.16f * w
        val y = size.height * (0.1f + 0.03f * sin(p * 3f))
        val ink = Color(0xFF2E4C76)
        bird(x, y, 6f * density, sin(t * 7f), ink)
        bird(x - 16f * density, y + 7f * density, 4.5f * density, sin(t * 7f + 1.3f), ink)
    }

    private val birdStroke = androidx.compose.ui.graphics.drawscope.Stroke(width = 2f, cap = StrokeCap.Round)

    private fun DrawScope.bird(x: Float, y: Float, span: Float, flap: Float, ink: Color) {
        path.reset()
        path.moveTo(x - span, y - span * 0.35f * flap)
        path.quadraticTo(x - span * 0.45f, y - span * 0.45f, x, y)
        path.quadraticTo(x + span * 0.45f, y - span * 0.45f, x + span, y - span * 0.35f * flap)
        drawPath(path, ink, alpha = 0.5f, style = birdStroke)
    }

    /** Sakura Garden: petals drifting down. */
    private fun DrawScope.drawPetals(t: Float) {
        val pink = if (night) Color(0xFFE3B7C6) else Color(0xFFF6C3D1)
        val r = iso.s * 0.06f
        for (i in 0 until 12) {
            val speed = 0.035f + 0.03f * hash01(i, 61)
            val yN = (t * speed + hash01(i, 62)) % 1f
            val px = (hash01(i, 63) + 0.04f * sin(t * 0.8f + i)) * size.width
            val py = yN * size.height
            val a = t * 1.4f + i
            val ca = cos(a) * r
            val sa = sin(a) * r * 0.5f
            xs[0] = px + ca; ys[0] = py + sin(a) * r
            xs[1] = px - sa; ys[1] = py + cos(a) * r * 0.5f
            xs[2] = px - ca; ys[2] = py - sin(a) * r
            xs[3] = px + sa; ys[3] = py - cos(a) * r * 0.5f
            poly(pink, 4, 0.85f * (1f - yN * 0.6f))
        }
    }

    // ---------- Plants ----------

    /** One plant on its own, standing at the bottom middle, as big as fits (the shop's tree list). */
    fun DrawScope.drawTreeIcon(p: MoriPlant) {
        val s = min(size.width / 1.5f, size.height / 2f)
        drawPlant(p, size.width / 2f, size.height * 0.95f, s, 0f, thirsty = false, glow = 0f)
    }

    /** One plant standing at ([bx], [by]) on screen. */
    private fun DrawScope.drawPlant(p: MoriPlant, bx: Float, by: Float, s: Float, t: Float, thirsty: Boolean, glow: Float) {
        val look = (if (thirsty) thirstyLooks else looks)[p.species.ordinal]
        val seed = p.id.hashCode()
        val period = 4f + 2f * hash01(seed, 71)
        val k = p.stage.growth()
        // Leaves sway on a slow 4 to 6 second sine; a thirsty plant barely moves.
        val sway = sin(t * 2f * PI.toFloat() / period + hash01(seed, 72) * 6.28f) * 0.024f * s * (if (k == 0f) 0.6f else k) * (if (thirsty) 0.4f else 1f)
        val droop = if (thirsty) 0.05f * s * maxOf(k, 0.4f) else 0f

        when (p.stage) {
            MoriStage.SEED -> {
                drawOval(seedSoil, Offset(bx - 0.13f * s, by - 0.06f * s), Size(0.26f * s, 0.12f * s))
                drawOval(seedSoil.times(0.86f), Offset(bx - 0.02f * s, by - 0.06f * s), Size(0.15f * s, 0.12f * s))
                drawCircle(look.light, 0.03f * s, Offset(bx + sway * 0.3f, by - 0.07f * s))
                return
            }
            MoriStage.SPROUT -> {
                drawOval(seedSoil, Offset(bx - 0.1f * s, by - 0.04f * s), Size(0.2f * s, 0.08f * s))
                val tx = bx + sway
                val ty = by - 0.24f * s + droop * 0.5f
                drawLine(look.shade, Offset(bx, by - 0.02f * s), Offset(tx, ty), 0.024f * s, StrokeCap.Round)
                // Two leaves, drooping when thirsty.
                val dy = if (thirsty) 0.05f * s else -0.04f * s
                leaf(tx, ty, tx - 0.15f * s, ty + dy, look.leaf, look.shade)
                leaf(tx, ty, tx + 0.15f * s, ty + dy, look.light, look.leaf)
                return
            }
            else -> Unit
        }

        val crownY = by - CROWN_Z[p.species.ordinal] * s * k + droop
        val crownX = bx + sway
        if (glow > 0f) {
            val r = 0.5f * s * k
            drawCircle(Gold, r * 1.7f, Offset(crownX, crownY), alpha = 0.08f * glow)
            drawCircle(Gold, r * 1.3f, Offset(crownX, crownY), alpha = 0.12f * glow)
            drawCircle(Gold, r * 0.95f, Offset(crownX, crownY), alpha = 0.16f * glow)
        }
        when (p.species) {
            MoriSpecies.NEEM -> {
                trunk(bx, by, crownX, crownY + 0.12f * s * k, 0.09f * s * k, look)
                blob(crownX - 0.27f * s * k, crownY + 0.17f * s * k, 0.28f * s * k, look, seed + 1, thirsty)
                blob(crownX + 0.26f * s * k, crownY + 0.19f * s * k, 0.27f * s * k, look, seed + 2, thirsty)
                blob(crownX, crownY, 0.42f * s * k, look, seed, thirsty)
            }
            MoriSpecies.SAKURA -> {
                trunk(bx, by, crownX - 0.04f * s * k, crownY + 0.14f * s * k, 0.08f * s * k, look)
                blob(crownX - 0.28f * s * k, crownY + 0.16f * s * k, 0.26f * s * k, look, seed + 1, thirsty)
                blob(crownX + 0.3f * s * k, crownY + 0.12f * s * k, 0.27f * s * k, look, seed + 2, thirsty)
                blob(crownX, crownY, 0.36f * s * k, look, seed, thirsty)
                if (p.isFull) for (b in 0 until 5) {
                    val a = hash01(seed, b, 3) * 6.28f
                    drawCircle(look.light, 0.035f * s, Offset(crownX + cos(a) * 0.3f * s, crownY + sin(a) * 0.22f * s), alpha = 0.9f)
                }
            }
            MoriSpecies.MAPLE -> {
                trunk(bx, by, crownX, crownY + 0.15f * s * k, 0.085f * s * k, look)
                blob(crownX, crownY, 0.44f * s * k, look, seed, thirsty, spiky = true)
            }
            MoriSpecies.PINE -> {
                trunk(bx, by, crownX, by - 0.35f * s * k, 0.08f * s * k, look)
                pineTier(crownX, by - 0.32f * s * k, 0.5f * s * k, 0.55f * s * k, look, droop)
                pineTier(crownX, by - 0.72f * s * k, 0.4f * s * k, 0.5f * s * k, look, droop)
                pineTier(crownX, by - 1.08f * s * k, 0.28f * s * k, 0.5f * s * k, look, droop)
            }
            MoriSpecies.BANYAN -> {
                // Aerial roots on either side, then the trunk and a wide, low canopy.
                trunk(bx - 0.36f * s * k, by, crownX - 0.36f * s * k, crownY, 0.035f * s * k, look)
                trunk(bx + 0.38f * s * k, by, crownX + 0.38f * s * k, crownY, 0.035f * s * k, look)
                trunk(bx, by, crownX, crownY, 0.11f * s * k, look)
                blob(crownX, crownY, 0.62f * s * k, look, seed, thirsty, squash = 0.48f)
                blob(crownX - 0.05f * s * k, crownY - 0.18f * s * k, 0.38f * s * k, look, seed + 3, thirsty, squash = 0.6f)
            }
            MoriSpecies.BAMBOO -> bamboo(bx, by, s * k, sway, droop, look, seed)
        }
    }

    /** A trunk from the ground to the crown, lit on the left. */
    private fun DrawScope.trunk(bx: Float, by: Float, tx: Float, ty: Float, w: Float, look: TreeLook) {
        val wb = maxOf(w, 1.5f)
        val wt = wb * 0.6f
        quad(look.trunk, bx - wb / 2, by, bx + wb / 2, by, tx + wt / 2, ty, tx - wt / 2, ty)
        quad(look.trunkShade, bx, by, bx + wb / 2, by, tx + wt / 2, ty, tx, ty)
    }

    /**
     * A low-poly crown: seven corners, filled in [TreeLook.leaf], with its lower right in shade and a
     * small lit facet at the top left. [spiky] alternates the corners (maple); [squash] flattens it.
     */
    private fun DrawScope.blob(
        cx: Float, cy: Float, r: Float, look: TreeLook, seed: Int, thirsty: Boolean,
        spiky: Boolean = false, squash: Float = 0.92f
    ) {
        val corners = 7
        val sq = if (thirsty) squash * 0.9f else squash
        for (i in 0 until corners) {
            val a = (-PI / 2 + i * 2 * PI / corners + hash01(seed, 81) * 0.4f).toFloat()
            val rr = r * (if (spiky && i % 2 == 0) 1.08f else if (spiky) 0.8f else 0.88f + 0.14f * hash01(seed, i, 82))
            xs[i] = cx + cos(a) * rr
            ys[i] = cy + sin(a) * rr * sq
        }
        poly(look.leaf, corners)
        // Shade: the middle and the corners facing right and down.
        path.reset()
        path.moveTo(cx - r * 0.08f, cy - r * 0.05f)
        var started = false
        for (i in 0 until corners) {
            val a = (-PI / 2 + i * 2 * PI / corners + hash01(seed, 81) * 0.4f).toFloat()
            val norm = ((a % (2 * PI).toFloat()) + 2 * PI.toFloat()) % (2 * PI.toFloat())
            if (norm in -0.6f..2.6f || norm >= 5.7f) {
                path.lineTo(xs[i], ys[i])
                started = true
            }
        }
        if (started) {
            path.close()
            drawPath(path, look.shade)
        }
        // The lit facet, top left.
        tri(look.light, cx - r * 0.12f, cy - r * 0.1f * sq, xs[corners - 1], ys[corners - 1], xs[0], ys[0])
        tri(look.light, cx - r * 0.12f, cy - r * 0.1f * sq, xs[corners - 2], ys[corners - 2], xs[corners - 1], ys[corners - 1], alpha = 0.6f)
    }

    /** One tier of a pine: a triangle, lit on the left and shaded on the right. */
    private fun DrawScope.pineTier(cx: Float, baseY: Float, half: Float, height: Float, look: TreeLook, droop: Float) {
        val apexY = baseY - height + droop * 0.5f
        val edgeY = baseY + droop * 0.4f
        tri(look.light, cx, apexY, cx - half, edgeY, cx, baseY + half * 0.12f)
        tri(look.shade, cx, apexY, cx, baseY + half * 0.12f, cx + half, edgeY)
    }

    /** A clump of bamboo: five segmented stalks with small leaves at the top. */
    private fun DrawScope.bamboo(bx: Float, by: Float, sk: Float, sway: Float, droop: Float, look: TreeLook, seed: Int) {
        for (i in 0 until 5) {
            val off = BAMBOO_X[i] * sk
            val h = BAMBOO_H[i] * sk * (0.92f + 0.16f * hash01(seed, i, 92))
            val w = maxOf(0.045f * sk, 1.5f)
            val topX = bx + off + sway * (1.2f + 0.15f * i)
            val topY = by - h + droop
            val baseX = bx + off
            quad(if (i % 2 == 0) look.trunk else look.trunkShade, baseX - w / 2, by, baseX + w / 2, by, topX + w / 2, topY, topX - w / 2, topY)
            // Nodes along the stalk.
            var z = 0.25f * sk
            while (z < h - 0.1f * sk) {
                val f = z / h
                val nx = baseX + (topX - baseX) * f
                val nyy = by + (topY - by) * f
                drawLine(look.shade, Offset(nx - w * 0.7f, nyy), Offset(nx + w * 0.7f, nyy), maxOf(1f, w * 0.25f))
                z += 0.25f * sk
            }
            // Leaves: two narrow blades at the top, pointing out.
            val dir = if (i % 2 == 0) -1f else 1f
            val lean = if (droop > 0f) 0.08f * sk else -0.02f * sk
            tri(look.light, topX, topY, topX + dir * 0.2f * sk, topY + lean, topX + dir * 0.05f * sk, topY + 0.04f * sk)
            tri(look.leaf, topX, topY + 0.12f * sk, topX - dir * 0.18f * sk, topY + 0.12f * sk + lean, topX - dir * 0.04f * sk, topY + 0.16f * sk)
        }
    }

    /** A sprout's leaf: a narrow diamond from the stem's top, lit on one side. */
    private fun DrawScope.leaf(x0: Float, y0: Float, x1: Float, y1: Float, light: Color, dark: Color) {
        val mx = (x0 + x1) / 2
        val my = (y0 + y1) / 2
        val dx = (y1 - y0) * 0.35f
        val dy = (x0 - x1) * 0.35f
        tri(light, x0, y0, mx + dx, my + dy, x1, y1)
        tri(dark, x0, y0, x1, y1, mx - dx, my - dy)
    }

    private companion object {
        /** Each edge's outward direction: north, east, south, west. */
        val EDGE_NX = floatArrayOf(0f, 1f, 0f, -1f)
        val EDGE_NY = floatArrayOf(-1f, 0f, 1f, 0f)

        /** The soil layers' depths: a grassy lip, then three strata. */
        val BANDS = floatArrayOf(0f, 0.09f, 0.3f, 0.47f, SOIL)

        /** How high each species' crown (or, for pine and bamboo, its glow) sits on a full tree (Neem to Sakura). */
        val CROWN_Z = floatArrayOf(1.25f, 1.05f, 0.9f, 1.2f, 0.9f, 1.2f)
        val BAMBOO_X = floatArrayOf(-0.2f, -0.08f, 0.03f, 0.13f, 0.22f)
        val BAMBOO_H = floatArrayOf(1.45f, 1.75f, 1.3f, 1.62f, 1.18f)
    }
}

/** Where a plant's middle is on screen through [iso], for its tap target, in pixels. */
internal fun plantCentre(iso: Iso, land: MoriLand, p: MoriPlant): Offset {
    val wx = spotX(p.spot, land)
    val wy = spotY(p.spot, land)
    val k = when (p.stage) {
        MoriStage.SEED, MoriStage.SPROUT -> 0.15f
        MoriStage.SAPLING -> 0.3f
        MoriStage.YOUNG -> 0.45f
        MoriStage.TREE -> 0.6f
        MoriStage.FULL -> 0.7f
    }
    return Offset(iso.x(wx, wy), iso.y(wx, wy, k))
}

/** The distance a pointer moves before a drag turns the land. */
internal fun turnFor(dx: Float, width: Float): Float = dx / width * PI.toFloat() * 1.2f

internal fun nearestStep(yaw: Float): Int {
    val step = Math.round((yaw - PI / 4) / (PI / 2)).toInt()
    return ((step % 4) + 4) % 4
}

internal fun nearestRest(yaw: Float): Float {
    val step = Math.round((yaw - PI / 4) / (PI / 2)).toInt()
    return restingYaw(step)
}
