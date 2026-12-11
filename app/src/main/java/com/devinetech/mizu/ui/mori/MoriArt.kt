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
import com.devinetech.mizu.data.GRID_COLUMNS
import com.devinetech.mizu.data.MAX_SPOTS
import com.devinetech.mizu.data.MoriLand
import com.devinetech.mizu.data.MoriPlant
import com.devinetech.mizu.data.MoriPlot
import com.devinetech.mizu.data.MoriSpecies
import com.devinetech.mizu.data.MoriStage
import com.devinetech.mizu.data.STREAM_ROW
import com.devinetech.mizu.data.moriBlock
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/*
 * Mori's diorama, drawn in code: a floating chunk of land (soil layers on its sides and a faceted
 * rock underneath) in an isometric view that can turn, with low-poly trees in flat shading, two or
 * three tones per shape and no outlines. Nothing here is a picture, so every species, stage and
 * land is the same few shapes in different colours.
 *
 * There's one forest, and each land is scenery drawn around the same grid: the plants stand in
 * the same spots on every land (a spot's place never depends on the land). Around the grid is a
 * margin for the land's own things: River Bank's river, Mountain Valley's rocks and hills, Sakura
 * Garden's lantern, Desert Oasis's dunes, pool and palms, Snow Peak's frozen pond.
 *
 * [MoriPainter.drawGround] draws what never moves (the land, its cracks, grass and flowers, the
 * stream bed, ponds and the plants' shadows); MoriScene keeps it in its own layer, redrawn only
 * when the land or the angle changes. [MoriPainter.drawLife] draws what does: the water, the trees
 * and the land's standing things (sorted back to front together), fireflies, birds, petals, snow
 * and mist. Neither allocates while drawing: the painter reuses one Path and its arrays.
 */

/** The gap between grid rows 3 and 4, where the stream (or River Bank's river) runs. */
internal const val STREAM_GAP = 0.6f
private const val STREAM_Y = STREAM_ROW + STREAM_GAP / 2

/** The land around the grid, on every side, for each land's scenery. */
private const val MARGIN = 0.6f

/** How flat the view is (vertical squash of the ground). */
private const val TILT = 0.56f

/** The soil's depth, and how far the rock underneath hangs below it. */
private const val SOIL = 0.62f
private const val KEEL = 1.05f

/** The most standing things (rocks, hills, reeds, palms, a lantern) a land draws. */
private const val MAX_PROPS = 64

/** The four angles the land rests at: 45° turned, then each quarter turn. */
internal fun restingYaw(step: Int): Float = (PI / 4 + step * PI / 2).toFloat()

/** A number from 0 to 1 that's always the same for the same inputs. */
internal fun hash01(a: Int, b: Int, c: Int = 0): Float {
    var h = a * 374761393 + b * 668265263 + c * 1442695041
    h = (h xor (h ushr 13)) * 1274126177
    h = h xor (h ushr 16)
    return (h and 0xFFFF) / 65535f
}

/** A grid row's top edge, in land units: rows past the stream sit one gap further on. */
private fun rowTop(row: Int): Float = row + if (row >= STREAM_ROW) STREAM_GAP else 0f

/**
 * Where spot [spot] is, in land units. A little off the grid, so it looks planted by hand, and the
 * same on every land.
 */
internal fun spotX(spot: Int): Float = spot % GRID_COLUMNS + 0.5f + (hash01(spot, 0, 1) - 0.5f) * 0.22f

internal fun spotY(spot: Int): Float = rowTop(spot / GRID_COLUMNS) + 0.5f + (hash01(spot, 0, 2) - 0.5f) * 0.18f

/** The stream's middle line across the land. */
private fun streamY(x: Float, land: MoriLand): Float =
    STREAM_Y + (if (land == MoriLand.RIVER) 0.07f else 0.09f) * sin(x * 1.5f + land.ordinal)

/**
 * The isometric camera. Mutable and reused, so drawing allocates nothing. [s] is pixels per land
 * unit; [yaw] turns the land around its middle. The land is the part of the grid in use (see
 * moriBlock) plus a margin, so a bigger forest is seen from further away.
 */
internal class Iso {
    var cx = 0f
    var cy = 0f
    var s = 1f
    var x0 = 0f
    var y0 = 0f
    var x1 = 1f
    var y1 = 1f
    /** The land's size across the diagonal, in land units. */
    var span = 1f
    private var mx = 0f
    private var my = 0f
    private var cosY = 1f
    private var sinY = 0f

    fun set(width: Float, height: Float, yaw: Float, capacity: Int, zoom: Float = 1f) {
        val b = moriBlock(capacity)
        x0 = b.col0 - MARGIN
        x1 = b.col1 + 1 + MARGIN
        y0 = rowTop(b.row0) - MARGIN
        y1 = rowTop(b.row1) + 1 + MARGIN
        mx = (x0 + x1) / 2
        my = (y0 + y1) / 2
        span = (x1 - x0 + y1 - y0) * 0.7071f
        s = min(width / (span + 0.4f), height / (span * TILT + 3.8f)) * zoom
        cx = width / 2f
        cy = height / 2f - 0.05f * s
        cosY = cos(yaw)
        sinY = sin(yaw)
    }

    fun x(wx: Float, wy: Float): Float = cx + ((wx - mx) * cosY - (wy - my) * sinY) * s
    fun y(wx: Float, wy: Float, wz: Float = 0f): Float = cy + ((wx - mx) * sinY + (wy - my) * cosY) * s * TILT - wz * s

    /** Bigger is nearer the viewer: draw it later. */
    fun depth(wx: Float, wy: Float): Float = (wx - mx) * sinY + (wy - my) * cosY

    /** How much a side facing (nx, ny) faces the viewer, and how much it faces left (towards the light). */
    fun facing(nx: Float, ny: Float): Float = nx * sinY + ny * cosY
    fun towardsLeft(nx: Float, ny: Float): Float = -(nx * cosY - ny * sinY)

    val midX: Float get() = mx
    val midY: Float get() = my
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
 * A land's colours. [ground] goes from dry to flowering as full trees grow (0, 5, 15 and 30
 * trees); [strata] are its soil layers, top to bottom. [rock] and [feature] colour its scenery:
 * the valley's boulders, the oasis's sand and palms, the garden's stone, the snow.
 */
internal class LandPalette(
    val ground: List<Color>,
    val crack: Color,
    val strata: List<Color>,
    val flowers: List<Color>,
    val bed: Color,
    val water: Color,
    val waterLight: Color,
    val rock: Color = Color(0xFF9C978C),
    val feature: Color = Color(0xFF2F5A3A)
) {
    fun map(f: (Color) -> Color) = LandPalette(
        ground.map(f), f(crack), strata.map(f), flowers.map(f), f(bed), f(water), f(waterLight), f(rock), f(feature)
    )
}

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
        c(0xFF6F6650), c(0xFF4C9FD8), c(0xFFC4E8FB), rock = c(0xFFA7A49A), feature = c(0xFF5F8F4E)
    )
    // Cooler grass, grey stone.
    MoriLand.VALLEY -> LandPalette(
        listOf(c(0xFFB0AE9C), c(0xFF93AE8E), c(0xFF5A8E6C), c(0xFF4C8566)), c(0xFF8E8874),
        listOf(c(0xFF77746A), c(0xFF5E5D57), c(0xFF48484B)), listOf(c(0xFFB9A2DE), c(0xFFF4F1E8), c(0xFFF2D06B)),
        c(0xFF64625A), c(0xFF5BA4CF), c(0xFFC7E6F5), rock = c(0xFF9A9A95)
    )
    // Pink-tinted earth, even once it's green.
    MoriLand.GARDEN -> LandPalette(
        listOf(c(0xFFE4C4C1), c(0xFFD9C3B3), c(0xFFB9C29F), c(0xFFB0BC9A)), c(0xFFC49C98),
        listOf(c(0xFF9A6E64), c(0xFF7A564C), c(0xFF5E443C)), listOf(c(0xFFF6C3D1), c(0xFFFFFFFF), c(0xFFF2A9BE)),
        c(0xFF8D6E66), c(0xFF6BB1D8), c(0xFFD2ECFA), rock = c(0xFFBDB6AA)
    )
    MoriLand.OASIS -> LandPalette(
        listOf(c(0xFFE2C78C), c(0xFFD4C688), c(0xFFA6BC70), c(0xFF8DB169)), c(0xFFC0A266),
        listOf(c(0xFFC79A62), c(0xFFA77B4D), c(0xFF876343)), listOf(c(0xFFF2D06B), c(0xFFF09A6B), c(0xFFF7F3E6)),
        c(0xFFB59563), c(0xFF3FB0C9), c(0xFFC5F0F5), rock = c(0xFFEBD3A0), feature = c(0xFF2E5A3E)
    )
    MoriLand.SNOW -> LandPalette(
        listOf(c(0xFFEEF2F6), c(0xFFE5EDEF), c(0xFFD3E4DA), c(0xFFC8DFD1)), c(0xFFC7D2DC),
        listOf(c(0xFF9AA6B2), c(0xFF77838F), c(0xFF5D6773)), listOf(c(0xFFFFFFFF), c(0xFFAFCBEF), c(0xFFE7D4F4)),
        c(0xFF9AA8B5), c(0xFF8CC3E3), c(0xFFF0FAFF), rock = c(0xFFB4BEC8), feature = c(0xFFF8FBFE)
    )
}

/** The ground's colour with [trees] full trees, blended between the four stops. */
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
private val LanternLight = Color(0xFFFFD98A)
private val Reed = Color(0xFF6F9A4C)
private val ReedHead = Color(0xFF7A5232)

/** The kinds of standing things a land has around its grid. */
private const val PROP_BOULDER = 0
private const val PROP_HILL = 1
private const val PROP_REED = 2
private const val PROP_LANTERN = 3
private const val PROP_PALM = 4
private const val PROP_DUNE = 5

// ---------- The painter ----------

/**
 * Draws one land. Make one per land and theme ([night] is the dark theme's moonlight) and keep it:
 * it holds the colours, worked out once, and the Path and arrays drawing reuses.
 */
internal class MoriPainter(val land: MoriLand, val night: Boolean) {
    val iso = Iso()
    private val path = Path()
    private val palette = land.palette().let { p ->
        if (!night) p else p.map { it.moonlit() }.let {
            LandPalette(it.ground, it.crack, it.strata, it.flowers, it.bed, lerp(p.water, Color(0xFF7FC6E8), 0.2f).moonlit(), it.waterLight, it.rock, it.feature)
        }
    }
    private val looks = MoriSpecies.entries.map { s -> s.look().let { if (night) it.map { c -> c.moonlit() } else it } }
    private val thirstyLooks = looks.map { l -> l.map { it.desaturated(0.2f) } }
    private val seedSoil = palette.strata[0].times(1.05f)
    private val snow = if (night) Color(0xFFF8FBFE).moonlit() else Color(0xFFF8FBFE)
    private val stone = palette.rock
    private val stoneShade = palette.rock.times(0.78f)
    private val reed = if (night) Reed.moonlit() else Reed
    private val reedHead = if (night) ReedHead.moonlit() else ReedHead
    private val ice = if (night) Color(0xFFCFE6F2).moonlit() else Color(0xFFCFE6F2)
    private val order = IntArray(MAX_SPOTS + MAX_PROPS)
    private val depths = FloatArray(MAX_SPOTS + MAX_PROPS)
    private val propKind = IntArray(MAX_PROPS)
    private val propX = FloatArray(MAX_PROPS)
    private val propY = FloatArray(MAX_PROPS)
    private val propSize = FloatArray(MAX_PROPS)
    private var props = 0
    private val xs = FloatArray(24)
    private val ys = FloatArray(24)

    private fun DrawScope.poly(color: Color, n: Int, alpha: Float = 1f) {
        path.reset()
        path.moveTo(xs[0], ys[0])
        for (i in 1 until n) path.lineTo(xs[i], ys[i])
        path.close()
        drawPath(path, color, alpha = alpha)
    }

    private fun DrawScope.quad(color: Color, x0: Float, y0: Float, x1: Float, y1: Float, x2: Float, y2: Float, x3: Float, y3: Float, alpha: Float = 1f) {
        xs[0] = x0; ys[0] = y0; xs[1] = x1; ys[1] = y1; xs[2] = x2; ys[2] = y2; xs[3] = x3; ys[3] = y3
        poly(color, 4, alpha)
    }

    private fun DrawScope.tri(color: Color, x0: Float, y0: Float, x1: Float, y1: Float, x2: Float, y2: Float, alpha: Float = 1f) {
        xs[0] = x0; ys[0] = y0; xs[1] = x1; ys[1] = y1; xs[2] = x2; ys[2] = y2
        poly(color, 3, alpha)
    }

    /** A flat ellipse lying on the land at ([wx], [wy]), [rx] by [ry] land units, turning with it. */
    private fun DrawScope.groundEllipse(wx: Float, wy: Float, rx: Float, ry: Float, color: Color, alpha: Float = 1f) {
        val n = 18
        for (i in 0 until n) {
            val a = i * 2f * PI.toFloat() / n
            val px = wx + cos(a) * rx
            val py = wy + sin(a) * ry
            xs[i] = iso.x(px, py)
            ys[i] = iso.y(px, py)
        }
        poly(color, n, alpha)
    }

    /** Where Desert Oasis's pool, or Snow Peak's frozen pond, lies: at the end of the stream's gap. */
    private fun pondX(): Float = if (land == MoriLand.OASIS) iso.x0 + 0.62f else iso.x1 - 0.62f

    /** Where the stream starts and ends: edge to edge, or from the pool / into the pond. */
    private fun streamStart(): Float = if (land == MoriLand.OASIS) pondX() else iso.x0
    private fun streamEnd(): Float = if (land == MoriLand.SNOW) pondX() else iso.x1

    private fun nearPond(x: Float, y: Float): Boolean =
        (land == MoriLand.OASIS || land == MoriLand.SNOW) && abs(x - pondX()) < 0.75f && abs(y - STREAM_Y) < 0.5f

    // ---------- What never moves ----------

    /** The land: its shadow, the rock under it, its soil sides, the top, and everything lying on it. */
    fun DrawScope.drawGround(plot: MoriPlot) {
        val iso = iso
        val s = iso.s
        val x0 = iso.x0
        val y0 = iso.y0
        val w = iso.x1 - x0
        val d = iso.y1 - y0
        // Grass, flowers and cracks are spread by area, so a bigger land isn't sparser.
        val area = w * d / 33.6f
        val trees = plot.trees
        val ground = palette.groundFor(trees)

        // A soft shadow far below, where the chunk of land floats.
        val shadowY = iso.cy + (SOIL + KEEL + 1.6f) * s
        val shadowR = 3.2f * s * iso.span / 8.2f
        val shadow = Brush.radialGradient(
            listOf(Color.Black.copy(alpha = if (night) 0.22f else 0.10f), Color.Transparent), Offset(iso.cx, shadowY), shadowR
        )
        scale(1f, 0.22f, Offset(iso.cx, shadowY)) { drawCircle(shadow, shadowR, Offset(iso.cx, shadowY)) }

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
            // Soil layers: a grassy (or snowy, or sandy) lip, then the strata.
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
        val nx = ceil(w / 0.5f).toInt()
        val ny = ceil(d / 0.42f).toInt()
        val tw = w / nx
        val th = d / ny
        for (i in 0 until nx) for (j in 0 until ny) {
            val ax = x0 + i * tw
            val ay = y0 + j * th
            val bx = ax + tw
            val by = ay + th
            val a = ground.times(0.965f + 0.07f * hash01(i, j, land.ordinal))
            val b = ground.times(0.965f + 0.07f * hash01(j, i, land.ordinal + 7))
            tri(a, iso.x(ax, ay), iso.y(ax, ay), iso.x(bx, ay), iso.y(bx, ay), iso.x(bx, by), iso.y(bx, by))
            tri(b, iso.x(ax, ay), iso.y(ax, ay), iso.x(bx, by), iso.y(bx, by), iso.x(ax, by), iso.y(ax, by))
        }

        // River Bank: green grass along both banks, whatever else has grown.
        if (land == MoriLand.RIVER) streamBand(streamStart(), streamEnd(), 0.6f, palette.ground[2], 0.9f)

        // Dry land is cracked; the cracks fade as the first five trees grow.
        if (trees < 5) {
            val alpha = (1f - trees / 5f) * (if (land == MoriLand.SNOW) 0.3f else 0.6f)
            val width = (s * 0.022f).coerceAtLeast(1f)
            for (k in 0 until (9 * area).toInt()) {
                var x = x0 + 0.5f + hash01(k, 3, land.ordinal) * (w - 1f)
                var y = y0 + 0.5f + hash01(k, 4, land.ordinal) * (d - 1f)
                if (plot.hasStream && abs(y - STREAM_Y) < 0.5f) continue
                for (seg in 0 until 4) {
                    val angle = hash01(k, seg, 9) * 2f * PI.toFloat()
                    val len = 0.18f + 0.16f * hash01(seg, k, 5)
                    val x2 = (x + cos(angle) * len).coerceIn(x0 + 0.1f, x0 + w - 0.1f)
                    val y2 = (y + sin(angle) * len).coerceIn(y0 + 0.1f, y0 + d - 0.1f)
                    drawLine(palette.crack, Offset(iso.x(x, y), iso.y(x, y)), Offset(iso.x(x2, y2), iso.y(x2, y2)), width, StrokeCap.Round, alpha = alpha)
                    x = x2
                    y = y2
                }
            }
        }

        // Grass tufts from the third tree, then tiny flowers from the twelfth.
        val tufts = if (trees < 3) 0 else (min(48, trees * 3) * area).toInt()
        val blade = (s * 0.018f).coerceAtLeast(1f)
        val grass = ground.times(0.78f)
        for (k in 0 until tufts) {
            val x = x0 + 0.2f + hash01(k, 11, land.ordinal) * (w - 0.4f)
            val y = y0 + 0.2f + hash01(k, 12, land.ordinal) * (d - 0.4f)
            if (plot.hasStream && abs(y - streamY(x, land)) < 0.4f) continue
            if (nearPond(x, y)) continue
            val bx = iso.x(x, y)
            val by = iso.y(x, y)
            for (b in -1..1) drawLine(grass, Offset(bx, by), Offset(bx + b * 0.035f * s, by - 0.07f * s), blade, StrokeCap.Round)
        }
        val flowers = if (trees < 12) 0 else (min(60, (trees - 11) * 3) * area).toInt()
        for (k in 0 until flowers) {
            val x = x0 + 0.2f + hash01(k, 21, land.ordinal) * (w - 0.4f)
            val y = y0 + 0.2f + hash01(k, 22, land.ordinal) * (d - 0.4f)
            if (plot.hasStream && abs(y - streamY(x, land)) < 0.4f) continue
            if (nearPond(x, y)) continue
            drawCircle(palette.flowers[k % palette.flowers.size], 0.028f * s, Offset(iso.x(x, y), iso.y(x, y)))
        }

        // Sakura Garden: fallen petals tint the ground pink.
        if (land == MoriLand.GARDEN) for (k in 0 until (40 * area).toInt()) {
            val x = x0 + 0.15f + hash01(k, 25, 3) * (w - 0.3f)
            val y = y0 + 0.15f + hash01(k, 26, 3) * (d - 0.3f)
            if (plot.hasStream && abs(y - streamY(x, land)) < 0.35f) continue
            drawOval(
                palette.flowers[if (k % 3 == 1) 2 else 0], Offset(iso.x(x, y) - 0.03f * s, iso.y(x, y) - 0.015f * s),
                Size(0.06f * s, 0.03f * s), alpha = 0.85f
            )
        }

        // The stream's bed, once ten trees have grown (River Bank's river is always there).
        if (plot.hasStream) streamBand(streamStart(), streamEnd(), if (land == MoriLand.RIVER) 0.38f else 0.27f, palette.bed, 1f)

        // River Bank: small stones along the water's edges.
        if (land == MoriLand.RIVER) {
            val n = (w * 2.4f).toInt()
            for (k in 0 until n) {
                val x = x0 + 0.15f + hash01(k, 31, 5) * (w - 0.3f)
                val side = if (k % 2 == 0) -1f else 1f
                val y = streamY(x, land) + side * (0.36f + 0.08f * hash01(k, 32, 5))
                val r = (0.05f + 0.05f * hash01(k, 33, 5)) * s
                val px = iso.x(x, y)
                val py = iso.y(x, y)
                drawOval(stoneShade, Offset(px - r, py - r * 0.45f), Size(2 * r, r * 1.0f))
                drawOval(stone, Offset(px - r * 0.9f, py - r * 0.6f), Size(1.6f * r, r * 0.8f))
            }
        }

        // Desert Oasis's pool and Snow Peak's frozen pond, at the end of the stream's gap.
        if (land == MoriLand.OASIS) {
            val px = pondX()
            groundEllipse(px, STREAM_Y, 0.58f, 0.4f, palette.rock.times(0.86f))
            groundEllipse(px, STREAM_Y, 0.5f, 0.33f, palette.water)
            groundEllipse(px - 0.12f, STREAM_Y - 0.08f, 0.22f, 0.1f, palette.waterLight, 0.7f)
        } else if (land == MoriLand.SNOW) {
            val px = pondX()
            groundEllipse(px, STREAM_Y, 0.58f, 0.4f, palette.rock)
            groundEllipse(px, STREAM_Y, 0.5f, 0.33f, ice)
            val wl = (s * 0.02f).coerceAtLeast(1f)
            for (k in 0 until 3) {
                val ax = px - 0.3f + 0.18f * k
                val ay = STREAM_Y - 0.12f + 0.09f * k
                drawLine(Color.White, Offset(iso.x(ax, ay), iso.y(ax, ay)), Offset(iso.x(ax + 0.2f, ay - 0.06f), iso.y(ax + 0.2f, ay - 0.06f)), wl, StrokeCap.Round, alpha = 0.8f)
            }
        }

        // Each plant's soft shadow, cast down and to the right (the light is upper left).
        plot.plants.forEach { p ->
            val k = p.stage.growth()
            val r = (if (k == 0f) 0.12f else 0.18f + 0.32f * k) * s
            val x = spotX(p.spot) + 0.08f
            val y = spotY(p.spot) + 0.08f
            drawOval(
                Color.Black, Offset(iso.x(x, y) - r, iso.y(x, y) - r * TILT * 0.8f), Size(2 * r, 2 * r * TILT * 0.8f),
                alpha = if (night) 0.18f else 0.11f
            )
        }
    }

    private fun cornerX(i: Int): Float = when (i % 4) { 0, 3 -> iso.x0; else -> iso.x1 }
    private fun cornerY(i: Int): Float = when (i % 4) { 0, 1 -> iso.y0; else -> iso.y1 }

    /** The rock under one side: faceted down to a point below the middle. */
    private fun DrawScope.drawKeel(ax: Float, ay: Float, bx: Float, by: Float, edge: Int, light: Float) {
        val kx = iso.midX + 0.3f
        val ky = iso.midY - 0.2f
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

    /** A band along the stream from [xa] to [xb], [half] wide on each side of its middle. */
    private fun DrawScope.streamBand(xa: Float, xb: Float, half: Float, color: Color, alpha: Float) {
        path.reset()
        val steps = 32
        for (i in 0..steps) {
            val x = xa + (xb - xa) * i / steps
            val y = streamY(x, land) - half
            if (i == 0) path.moveTo(iso.x(x, y), iso.y(x, y)) else path.lineTo(iso.x(x, y), iso.y(x, y))
        }
        for (i in steps downTo 0) {
            val x = xa + (xb - xa) * i / steps
            val y = streamY(x, land) + half
            path.lineTo(iso.x(x, y), iso.y(x, y))
        }
        path.close()
        drawPath(path, color, alpha = alpha)
    }

    // ---------- The land's standing things ----------

    private fun addProp(kind: Int, x: Float, y: Float, size: Float) {
        if (props >= MAX_PROPS) return
        propKind[props] = kind
        propX[props] = x
        propY[props] = y
        propSize[props] = size
        props++
    }

    /**
     * Lays out this land's standing things around the grid for the land's current size. Worked out
     * each frame from the camera's land edges, into the reused arrays.
     */
    private fun layoutProps() {
        props = 0
        val x0 = iso.x0
        val x1 = iso.x1
        val y0 = iso.y0
        val y1 = iso.y1
        val inset = MARGIN * 0.45f
        when (land) {
            MoriLand.VALLEY -> {
                // Small hills at the corners, and a rocky rim between them.
                addProp(PROP_HILL, x0 + 0.5f, y0 + 0.5f, 0.62f)
                addProp(PROP_HILL, x1 - 0.5f, y0 + 0.45f, 0.5f)
                addProp(PROP_HILL, x0 + 0.45f, y1 - 0.5f, 0.48f)
                addProp(PROP_HILL, x1 - 0.5f, y1 - 0.5f, 0.56f)
                rim(x0 + 1.1f, x1 - 1.1f, y0 + inset, horizontal = true, PROP_BOULDER, 0.75f, 41)
                rim(x0 + 1.1f, x1 - 1.1f, y1 - inset, horizontal = true, PROP_BOULDER, 0.75f, 42)
                rim(y0 + 1.1f, y1 - 1.1f, x0 + inset, horizontal = false, PROP_BOULDER, 0.75f, 43)
                rim(y0 + 1.1f, y1 - 1.1f, x1 - inset, horizontal = false, PROP_BOULDER, 0.75f, 44)
            }
            MoriLand.GARDEN -> addProp(PROP_LANTERN, x0 + 0.34f, y1 - 0.34f, 1f)
            MoriLand.OASIS -> {
                // Palms at the corners, dunes along the edges between them.
                addProp(PROP_PALM, x0 + 0.3f, y0 + 0.3f, 1f)
                addProp(PROP_PALM, x1 - 0.3f, y0 + 0.3f, 0.92f)
                addProp(PROP_PALM, x0 + 0.3f, y1 - 0.3f, 0.96f)
                addProp(PROP_PALM, x1 - 0.3f, y1 - 0.3f, 1.06f)
                rim(x0 + 1.0f, x1 - 1.0f, y0 + inset, horizontal = true, PROP_DUNE, 1.3f, 51)
                rim(x0 + 1.0f, x1 - 1.0f, y1 - inset, horizontal = true, PROP_DUNE, 1.3f, 52)
                rim(y0 + 1.0f, y1 - 1.0f, x1 - inset, horizontal = false, PROP_DUNE, 1.3f, 53)
            }
            MoriLand.RIVER -> {
                // Reeds along both banks.
                val n = ((x1 - x0) * 1.6f).toInt()
                for (k in 0 until n) {
                    val x = x0 + 0.2f + hash01(k, 61, 7) * (x1 - x0 - 0.4f)
                    val side = if (k % 2 == 0) -1f else 1f
                    addProp(PROP_REED, x, streamY(x, land) + side * (0.46f + 0.07f * hash01(k, 62, 7)), 0.8f + 0.4f * hash01(k, 63, 7))
                }
            }
            else -> Unit
        }
    }

    /** Things in a row from [a] to [b] along an edge (at [at]), about [gap] apart, a little uneven. */
    private fun rim(a: Float, b: Float, at: Float, horizontal: Boolean, kind: Int, gap: Float, seed: Int) {
        val n = ((b - a) / gap).toInt().coerceAtLeast(1)
        for (k in 0..n) {
            val along = a + (b - a) * k / n + (hash01(k, seed, 1) - 0.5f) * gap * 0.4f
            val off = (hash01(k, seed, 2) - 0.5f) * 0.12f
            val size = 0.7f + 0.6f * hash01(k, seed, 3)
            if (horizontal) addProp(kind, along, at + off, size) else addProp(kind, at + off, along, size)
        }
    }

    /**
     * A low-poly mound standing at ([bx], [by]) on screen: [rw] wide on each side and [h] high, in
     * [segments] facets, lit on the left and shaded on the right.
     */
    private fun DrawScope.mound(bx: Float, by: Float, rw: Float, h: Float, segments: Int, color: Color, seed: Int) {
        var n = 0
        for (i in 0..segments) {
            val a = PI.toFloat() * i / segments
            val wob = if (i == 0 || i == segments) 1f else 0.9f + 0.2f * hash01(seed, i, 71)
            xs[n] = bx - cos(a) * rw
            ys[n] = by - sin(a) * h * wob
            n++
        }
        for (i in segments - 1 downTo 1) {
            val a = PI.toFloat() * i / segments
            xs[n] = bx - cos(a) * rw
            ys[n] = by + sin(a) * rw * TILT * 0.35f
            n++
        }
        poly(color, n)
        // The right half in shade: from the top down the right side and back along the bottom.
        val mid = segments / 2
        var m = 0
        for (i in mid..segments) {
            val a = PI.toFloat() * i / segments
            val wob = if (i == 0 || i == segments) 1f else 0.9f + 0.2f * hash01(seed, i, 71)
            xs[m] = bx - cos(a) * rw
            ys[m] = by - sin(a) * h * wob
            m++
        }
        xs[m] = bx
        ys[m] = by + rw * TILT * 0.35f
        m++
        poly(color.times(0.8f), m)
        // A lit facet at the top left.
        val a1 = PI.toFloat() * (mid - 1).coerceAtLeast(1) / segments
        tri(color.times(1.08f), bx - rw * 0.15f, by - h * 0.55f, bx - cos(a1) * rw, by - sin(a1) * h, bx, by - h, alpha = 0.8f)
    }

    private fun DrawScope.drawProp(k: Int, t: Float) {
        val wx = propX[k]
        val wy = propY[k]
        val bx = iso.x(wx, wy)
        val by = iso.y(wx, wy)
        val s = iso.s
        val size = propSize[k]
        when (propKind[k]) {
            PROP_BOULDER -> mound(bx, by, 0.17f * size * s, 0.2f * size * s, 4, stone, k + 101)
            PROP_HILL -> {
                val green = palette.groundFor(20).times(0.92f)
                mound(bx, by, size * s, 0.62f * size * s, 7, green, k + 201)
                // A little rock showing at the top.
                mound(bx + 0.12f * size * s, by - 0.42f * size * s, 0.2f * size * s, 0.18f * size * s, 3, stone, k + 211)
            }
            PROP_DUNE -> mound(bx, by, 0.42f * size * s, 0.17f * size * s, 6, palette.rock, k + 301)
            PROP_REED -> {
                val h = 0.3f * size * s
                val sway = sin(t * 1.4f + wx * 2f) * 0.03f * s
                val width = (0.018f * s).coerceAtLeast(1f)
                for (b in -1..1) {
                    val tx = bx + b * 0.04f * s + sway * (1f + 0.3f * b)
                    val ty = by - h * (1f - 0.18f * abs(b))
                    drawLine(reed, Offset(bx + b * 0.015f * s, by), Offset(tx, ty), width, StrokeCap.Round)
                }
                drawOval(reedHead, Offset(bx + sway - 0.022f * s, by - h - 0.02f * s), Size(0.044f * s, 0.1f * s))
            }
            PROP_LANTERN -> lantern(bx, by, 0.55f * s)
            PROP_PALM -> palm(bx, by, size * s, t, if (wx < iso.midX) 1f else -1f, k)
        }
    }

    /** Sakura Garden's small stone lantern: a base, a post, a lit firebox and a roof. */
    private fun DrawScope.lantern(bx: Float, by: Float, u: Float) {
        val shade = stone.times(0.8f)
        fun block(w: Float, bottom: Float, top: Float, col: Color) {
            quad(col, bx - w / 2, by - bottom, bx + w / 2, by - bottom, bx + w / 2, by - top, bx - w / 2, by - top)
            quad(shade, bx + w * 0.15f, by - bottom, bx + w / 2, by - bottom, bx + w / 2, by - top, bx + w * 0.15f, by - top)
        }
        block(0.5f * u, 0f, 0.12f * u, stone)
        block(0.17f * u, 0.12f * u, 0.66f * u, stone)
        block(0.44f * u, 0.66f * u, 0.75f * u, stone)
        block(0.3f * u, 0.75f * u, 1.02f * u, stone.times(1.05f))
        if (night) drawCircle(LanternLight, 0.42f * u, Offset(bx, by - 0.885f * u), alpha = 0.22f)
        drawRect(LanternLight, Offset(bx - 0.07f * u, by - 0.95f * u), Size(0.14f * u, 0.13f * u), alpha = if (night) 0.95f else 0.75f)
        // The roof: wide and low, then a small knob.
        quad(shade, bx - 0.36f * u, by - 1.02f * u, bx + 0.36f * u, by - 1.02f * u, bx + 0.16f * u, by - 1.2f * u, bx - 0.16f * u, by - 1.2f * u)
        tri(stone.times(1.08f), bx - 0.36f * u, by - 1.02f * u, bx - 0.16f * u, by - 1.2f * u, bx, by - 1.08f * u, alpha = 0.7f)
        drawCircle(stone, 0.06f * u, Offset(bx, by - 1.24f * u))
    }

    /** Desert Oasis's palm: a leaning trunk in segments and drooping fronds, in deep silhouette greens. */
    private fun DrawScope.palm(bx: Float, by: Float, u: Float, t: Float, lean: Float, seed: Int) {
        val trunk = palette.strata[1].times(0.85f)
        val leaf = palette.feature
        val leafLight = palette.feature.times(1.3f)
        val segs = 6
        var px = bx
        var py = by
        for (i in 0 until segs) {
            val f = (i + 1f) / segs
            val nx = bx + lean * 0.28f * u * f * f
            val ny = by - 1.25f * u * f
            val w0 = 0.07f * u * (1f - 0.35f * i / segs)
            val w1 = 0.07f * u * (1f - 0.35f * (i + 1) / segs)
            quad(if (i % 2 == 0) trunk else trunk.times(0.88f), px - w0, py, px + w0, py, nx + w1, ny, nx - w1, ny)
            px = nx
            py = ny
        }
        val sway = sin(t * 1.1f + seed) * 0.03f * u
        for (f in 0 until 7) {
            val a = (-PI.toFloat() + f * PI.toFloat() / 6f) + (hash01(seed, f, 81) - 0.5f) * 0.3f
            val len = (0.55f + 0.15f * hash01(seed, f, 82)) * u
            val tipX = px + cos(a) * len + sway
            val tipY = py + sin(a) * len * 0.45f + 0.28f * u
            val midX = px + cos(a) * len * 0.5f + sway * 0.5f
            val midY = py + sin(a) * len * 0.3f - 0.06f * u
            tri(if (f % 2 == 0) leaf else leafLight, px, py, midX, midY - 0.05f * u, tipX, tipY)
            tri(leaf.times(0.85f), px, py, midX, midY + 0.05f * u, tipX, tipY)
        }
        drawCircle(trunk.times(0.8f), 0.06f * u, Offset(px, py + 0.02f * u))
    }

    // ---------- What moves ----------

    /**
     * The living part, at [time] seconds: the stream's water ([level] is today's progress, 0 to 1),
     * the plants and the land's standing things (back to front), and the small life around them.
     * [glow] (0 to 1) pulses the trees in [glowIds]. [still] draws everything at rest.
     */
    fun DrawScope.drawLife(
        plot: MoriPlot, time: Float, level: Float, thirsty: Boolean,
        glowIds: Set<String> = emptySet(), glow: Float = 0f, still: Boolean = false
    ) {
        val iso = iso
        val s = iso.s
        val t = if (still) 0f else time

        if (plot.hasStream) drawWater(level.coerceIn(0f, 1f), t)

        // The plants and the standing things, back to front: a simple insertion sort into reused arrays.
        layoutProps()
        val plants = plot.plants
        val n = min(plants.size, MAX_SPOTS)
        val total = n + props
        for (i in 0 until total) {
            val d = if (i < n) iso.depth(spotX(plants[i].spot), spotY(plants[i].spot)) else iso.depth(propX[i - n], propY[i - n])
            var j = i - 1
            while (j >= 0 && depths[j] > d) {
                depths[j + 1] = depths[j]
                order[j + 1] = order[j]
                j--
            }
            depths[j + 1] = d
            order[j + 1] = i
        }
        val snowy = land == MoriLand.SNOW
        for (i in 0 until total) {
            val k = order[i]
            if (k >= n) {
                drawProp(k - n, t)
                continue
            }
            val p = plants[k]
            val wx = spotX(p.spot)
            val wy = spotY(p.spot)
            drawPlant(
                p, iso.x(wx, wy), iso.y(wx, wy), s, t, thirsty && !p.isFull,
                if (p.id in glowIds) glow else 0f, snowy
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
                val fx = iso.x(spotX(p.spot), spotY(p.spot)) + sin(t * 0.6f + ph) * 0.45f * s
                val fy = iso.y(spotX(p.spot), spotY(p.spot), 1.55f) + cos(t * 0.45f + ph) * 0.28f * s
                val a = 0.45f + 0.55f * (0.5f + 0.5f * sin(t * 2.1f + ph * 3f))
                drawCircle(Firefly, 0.09f * s, Offset(fx, fy), alpha = 0.16f * a)
                drawCircle(Firefly, 0.028f * s, Offset(fx, fy), alpha = a)
            }
        } else if (!still) {
            drawBirds(t)
        }
        when (land) {
            MoriLand.GARDEN -> drawPetals(t)
            MoriLand.SNOW -> drawSnowfall(t)
            MoriLand.VALLEY -> drawMist(t)
            else -> Unit
        }
    }

    /** The stream (or River Bank's river): its water, as wide as today's progress, and where it falls off the land. */
    private fun DrawScope.drawWater(level: Float, t: Float) {
        val s = iso.s
        val river = land == MoriLand.RIVER
        val xa = streamStart()
        val xb = streamEnd()
        val half = if (river) 0.08f + 0.26f * level else 0.03f + 0.19f * level
        streamBand(xa, xb, half, palette.water, 0.92f)
        val len = xb - xa
        // Light moving along the water.
        if (level > 0.05f) {
            val lines = (len * (if (river) 1.4f else 1f)).toInt().coerceAtLeast(4)
            for (k in 0 until lines) {
                val x0 = xa + ((t * (if (river) 0.08f else 0.11f) * 6f / len + k.toFloat() / lines) % 1f) * (len - 0.4f)
                val x1 = x0 + 0.3f
                val y0 = streamY(x0, land) + (hash01(k, 41) - 0.5f) * half
                val y1 = streamY(x1, land) + (hash01(k, 41) - 0.5f) * half
                drawLine(
                    palette.waterLight, Offset(iso.x(x0, y0), iso.y(x0, y0)), Offset(iso.x(x1, y1), iso.y(x1, y1)),
                    (s * 0.022f).coerceAtLeast(1f), StrokeCap.Round, alpha = 0.55f
                )
            }
        }
        // Where the water reaches an edge that faces the viewer, it falls down the side.
        if (xa <= iso.x0 + 0.01f && iso.facing(-1f, 0f) > 0.001f) waterfall(xa, half, t)
        if (xb >= iso.x1 - 0.01f && iso.facing(1f, 0f) > 0.001f) waterfall(xb, half, t)
        // Today's goal reached: a soft sparkle runs along it.
        if (level >= 1f) for (k in 0 until 4) {
            val x = xa + ((t * 0.18f + k / 4f) % 1f) * len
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

    /** Water falling down the land's side at [x], [half] wide, with light running down it. */
    private fun DrawScope.waterfall(x: Float, half: Float, t: Float) {
        val ya = streamY(x, land) - half
        val yb = streamY(x, land) + half
        val drop = SOIL + 0.45f
        quad(
            palette.water, iso.x(x, ya), iso.y(x, ya), iso.x(x, yb), iso.y(x, yb),
            iso.x(x, yb), iso.y(x, yb, -drop), iso.x(x, ya), iso.y(x, ya, -drop), alpha = 0.85f
        )
        val width = (iso.s * 0.018f).coerceAtLeast(1f)
        for (k in 0 until 3) {
            val f = (k + 0.5f) / 3f
            val y = ya + (yb - ya) * f
            val z0 = -((t * 0.5f + hash01(k, 91)) % 1f) * drop
            val z1 = (z0 - 0.18f).coerceAtLeast(-drop)
            drawLine(palette.waterLight, Offset(iso.x(x, y), iso.y(x, y, z0)), Offset(iso.x(x, y), iso.y(x, y, z1)), width, StrokeCap.Round, alpha = 0.7f)
        }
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
        for (i in 0 until 14) {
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

    /** Snow Peak: soft snow falling. */
    private fun DrawScope.drawSnowfall(t: Float) {
        val unit = iso.s
        for (i in 0 until 36) {
            val speed = 0.03f + 0.025f * hash01(i, 65)
            val yN = (t * speed + hash01(i, 66)) % 1f
            val px = (hash01(i, 67) * size.width) + sin(t * 0.7f + i) * 0.08f * unit
            val r = (0.018f + 0.022f * hash01(i, 68)) * unit
            drawCircle(snow, r.coerceAtLeast(1f), Offset(px, yN * size.height), alpha = 0.9f * (1f - yN * 0.4f))
        }
    }

    /** Mountain Valley: a light mist drifting low across the land. */
    private fun DrawScope.drawMist(t: Float) {
        val mist = if (night) Color(0xFFB7C6D8) else Color.White
        for (i in 0 until 3) {
            val w = size.width * (0.55f + 0.2f * hash01(i, 71))
            val h = iso.s * (0.45f + 0.2f * hash01(i, 72))
            val x = ((hash01(i, 73) + t * 0.006f * (1f + i * 0.4f)) % 1.4f - 0.2f) * size.width - w / 2
            val y = iso.cy + (hash01(i, 74) - 0.6f) * iso.s * 1.6f
            for (layer in 0 until 3) {
                val f = 1f - layer * 0.28f
                drawOval(mist, Offset(x + w * (1f - f) / 2, y + h * (1f - f) / 2), Size(w * f, h * f), alpha = 0.09f)
            }
        }
    }

    // ---------- Plants ----------

    /** One plant on its own, standing at the bottom middle, as big as fits (the shop's tree list). */
    fun DrawScope.drawTreeIcon(p: MoriPlant) {
        val s = min(size.width / 1.5f, size.height / 2f)
        drawPlant(p, size.width / 2f, size.height * 0.95f, s, 0f, thirsty = false, glow = 0f)
    }

    /** One plant standing at ([bx], [by]) on screen. On Snow Peak ([snowy]) its top has snow on it. */
    private fun DrawScope.drawPlant(p: MoriPlant, bx: Float, by: Float, s: Float, t: Float, thirsty: Boolean, glow: Float, snowy: Boolean = false) {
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
                if (snowy) snowCap(crownX, crownY, 0.42f * s * k)
            }
            MoriSpecies.SAKURA -> {
                trunk(bx, by, crownX - 0.04f * s * k, crownY + 0.14f * s * k, 0.08f * s * k, look)
                blob(crownX - 0.28f * s * k, crownY + 0.16f * s * k, 0.26f * s * k, look, seed + 1, thirsty)
                blob(crownX + 0.3f * s * k, crownY + 0.12f * s * k, 0.27f * s * k, look, seed + 2, thirsty)
                blob(crownX, crownY, 0.36f * s * k, look, seed, thirsty)
                if (snowy) snowCap(crownX, crownY, 0.36f * s * k)
                if (p.isFull) for (b in 0 until 5) {
                    val a = hash01(seed, b, 3) * 6.28f
                    drawCircle(look.light, 0.035f * s, Offset(crownX + cos(a) * 0.3f * s, crownY + sin(a) * 0.22f * s), alpha = 0.9f)
                }
            }
            MoriSpecies.MAPLE -> {
                trunk(bx, by, crownX, crownY + 0.15f * s * k, 0.085f * s * k, look)
                blob(crownX, crownY, 0.44f * s * k, look, seed, thirsty, spiky = true)
                if (snowy) snowCap(crownX, crownY, 0.44f * s * k)
            }
            MoriSpecies.PINE -> {
                trunk(bx, by, crownX, by - 0.35f * s * k, 0.08f * s * k, look)
                pineTier(crownX, by - 0.32f * s * k, 0.5f * s * k, 0.55f * s * k, look, droop)
                pineTier(crownX, by - 0.72f * s * k, 0.4f * s * k, 0.5f * s * k, look, droop)
                pineTier(crownX, by - 1.08f * s * k, 0.28f * s * k, 0.5f * s * k, look, droop)
                if (snowy) {
                    pineSnow(crownX, by - 0.32f * s * k, 0.5f * s * k, 0.55f * s * k, droop)
                    pineSnow(crownX, by - 0.72f * s * k, 0.4f * s * k, 0.5f * s * k, droop)
                    pineSnow(crownX, by - 1.08f * s * k, 0.28f * s * k, 0.5f * s * k, droop)
                }
            }
            MoriSpecies.BANYAN -> {
                // Aerial roots on either side, then the trunk and a wide, low canopy.
                trunk(bx - 0.36f * s * k, by, crownX - 0.36f * s * k, crownY, 0.035f * s * k, look)
                trunk(bx + 0.38f * s * k, by, crownX + 0.38f * s * k, crownY, 0.035f * s * k, look)
                trunk(bx, by, crownX, crownY, 0.11f * s * k, look)
                blob(crownX, crownY, 0.62f * s * k, look, seed, thirsty, squash = 0.48f)
                blob(crownX - 0.05f * s * k, crownY - 0.18f * s * k, 0.38f * s * k, look, seed + 3, thirsty, squash = 0.6f)
                if (snowy) snowCap(crownX - 0.05f * s * k, crownY - 0.18f * s * k, 0.38f * s * k, squash = 0.6f)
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

    /** Snow lying on top of a crown of radius [r]: a soft cap, brighter at the top left. */
    private fun DrawScope.snowCap(cx: Float, cy: Float, r: Float, squash: Float = 0.92f) {
        val top = cy - r * squash * 0.88f
        drawOval(snow, Offset(cx - r * 0.62f, top - r * 0.04f), Size(r * 1.18f, r * 0.42f * squash))
        drawOval(Color.White, Offset(cx - r * 0.42f, top), Size(r * 0.5f, r * 0.16f), alpha = 0.7f)
    }

    /** Snow on a pine tier: a small white point at its top. */
    private fun DrawScope.pineSnow(cx: Float, baseY: Float, half: Float, height: Float, droop: Float) {
        val apexY = baseY - height + droop * 0.5f
        tri(snow, cx, apexY, cx - half * 0.42f, apexY + height * 0.38f, cx + half * 0.42f, apexY + height * 0.34f)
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
internal fun plantCentre(iso: Iso, p: MoriPlant): Offset {
    val wx = spotX(p.spot)
    val wy = spotY(p.spot)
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
