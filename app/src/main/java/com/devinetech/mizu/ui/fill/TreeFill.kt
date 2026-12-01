package com.devinetech.mizu.ui.fill

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * A sapling that grows with [progress]: the trunk, then branches, then leaves popping in,
 * and blossom at 100 %. It uses the same [LiquidSim] as the liquid themes, so each drink
 * makes it sway and bounce, and milestones feel the same.
 */
@Composable
fun TreeFill(
    progress: Float,
    bumpKey: Int,
    description: String,
    modifier: Modifier = Modifier,
    splashStrength: Float = 1f
) {
    val state = rememberFillState("tree", progress, bumpKey, splashStrength)
    Spacer(
        modifier
            .aspectRatio(LiquidSim.WIDTH / LiquidSim.HEIGHT)
            .clearAndSetSemantics { contentDescription = description }
            .drawWithCache {
                val u = size.width / LiquidSim.WIDTH
                val tree = TreePainter()
                onDrawBehind {
                    state.frame.longValue // redraw each frame
                    scale(u, u, pivot = Offset.Zero) { with(tree) { draw(state.sim) } }
                }
            }
    )
}

// Branches: parent, angle from the parent (degrees), length, width, growth start, growth end.
private val BRANCHES = floatArrayOf(
    -1f, -90f, 21f, 9.0f, 0.00f, 0.24f,
    0f, 5f, 18f, 7.2f, 0.14f, 0.38f,
    1f, -9f, 14f, 5.2f, 0.30f, 0.52f,
    0f, -50f, 20f, 4.8f, 0.26f, 0.48f,
    1f, 50f, 20f, 4.8f, 0.34f, 0.56f,
    1f, -46f, 16f, 4.0f, 0.40f, 0.60f,
    3f, 34f, 12f, 3.2f, 0.44f, 0.64f,
    4f, -34f, 13f, 3.2f, 0.48f, 0.68f,
    2f, -34f, 11f, 3.2f, 0.48f, 0.66f,
    2f, 34f, 11f, 3.2f, 0.50f, 0.70f,
    0f, 46f, 14f, 3.6f, 0.46f, 0.66f
)
private const val B = 6
private val BRANCH_COUNT = BRANCHES.size / B

// Foliage: branch it sits on, x and y offset from that branch's tip, radius, pops in at.
private val PUFFS = floatArrayOf(
    3f, -2f, -1f, 11f, 0.62f,
    10f, 2f, -1f, 9.5f, 0.66f,
    4f, 3f, 0f, 12f, 0.70f,
    6f, -1f, -2f, 12f, 0.74f,
    7f, 2f, -3f, 12f, 0.78f,
    5f, 0f, -3f, 11.5f, 0.81f,
    2f, 0f, 0f, 13.5f, 0.84f,
    8f, -2f, -2f, 12f, 0.87f,
    9f, 2f, -2f, 12f, 0.90f
)
private const val P = 5
private val PUFF_COUNT = PUFFS.size / P

// Blossom: the puff it sits on, and its x and y offset as a fraction of that puff's radius.
private val BLOSSOMS = floatArrayOf(
    0f, -0.3f, 0.1f, 1f, 0.3f, 0.2f, 2f, 0.35f, 0.1f, 3f, -0.4f, -0.2f, 4f, 0.45f, -0.2f,
    5f, -0.1f, 0.1f, 6f, 0.15f, 0.35f, 7f, -0.35f, -0.35f, 8f, 0.35f, -0.4f, 6f, -0.45f, -0.2f,
    2f, -0.35f, -0.45f, 3f, 0.35f, 0.45f, 8f, -0.25f, 0.4f
)
private val BLOSSOM_COUNT = BLOSSOMS.size / 3
private const val PETALS = 7

private val BarkInk = Color(0xFF4A2B2E)
private val Bark = Color(0xFFB67A50)
private val BarkDark = Color(0xFF8F5A3F)
private val LeafInk = Color(0xFF1F5145)
private val Leaf = Color(0xFF63CF6E)
private val LeafDark = Color(0xFF38A35C)
private val LeafLight = Color(0xFFA5EE8B)
private val PinkInk = Color(0xFF8E3566)
private val Pink = Color(0xFFFF9FCB)
private val PinkLight = Color(0xFFFFD4E8)
private val Core = Color(0xFFFFD65C)

/** Draws the tree in 100 × 120 units. Keeps its arrays and paths, so drawing allocates nothing. */
private class TreePainter {
    private val endX = FloatArray(BRANCH_COUNT)
    private val endY = FloatArray(BRANCH_COUNT)
    private val angle = FloatArray(BRANCH_COUNT)
    private val grown = FloatArray(BRANCH_COUNT)
    private val puffX = FloatArray(PUFF_COUNT)
    private val puffY = FloatArray(PUFF_COUNT)
    private val puffR = FloatArray(PUFF_COUNT)

    private val leafShape = Path().apply {
        moveTo(0f, 0f)
        cubicTo(2.2f, -3.6f, 6.4f, -3.6f, 9f, 0f)
        cubicTo(6.4f, 3.6f, 2.2f, 3.6f, 0f, 0f)
        close()
    }
    private val petalShape = Path().apply {
        moveTo(0f, 0f)
        cubicTo(-2.3f, -1.4f, -2.1f, -4.6f, 0f, -4.4f)
        cubicTo(2.1f, -4.6f, 2.3f, -1.4f, 0f, 0f)
        close()
    }
    private val ground = Path().apply {
        moveTo(8f, 114f)
        cubicTo(16f, 105f, 34f, 104f, 50f, 104f)
        cubicTo(66f, 104f, 84f, 105f, 92f, 114f)
        cubicTo(80f, 118.5f, 20f, 118.5f, 8f, 114f)
        close()
    }
    private val groundFill = Brush.verticalGradient(
        listOf(Color(0xFF7ED67A), Color(0xFF3E9C6A)), startY = 104f, endY = 118f
    )
    private val outline = Stroke(2.6f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    private val thin = Stroke(1.5f, cap = StrokeCap.Round, join = StrokeJoin.Round)

    fun DrawScope.draw(sim: LiquidSim) {
        val level = sim.level.coerceIn(0f, 1.04f)
        val t = sim.time
        val swell = SIZE * (1f + sim.pulse * 0.5f)

        drawOval(Color.Black, Offset(14f, 112f), Size(72f, 6.5f), alpha = 0.22f)
        drawPath(ground, groundFill)
        drawPath(ground, LeafInk, style = outline)

        withTransform({
            scale(swell * (1f + sim.squash * 0.7f), swell * (1f - sim.squash * 0.7f), Offset(50f, 108f))
        }) {
            placeBranches(level, t, sim.tilt)
            placePuffs(level, t)
            drawBranches(level)
            drawSproutLeaves(level, t)
            drawPuffs()
            drawLeaves(level, t)
            drawBlossoms(level, t)
        }
        if (level > 0.985f) drawFallingPetals(t)
    }

    /** Each branch leans a little more than its parent, so the tips sway most. */
    private fun placeBranches(level: Float, t: Float, tilt: Float) {
        for (i in 0 until BRANCH_COUNT) {
            val o = i * B
            val parent = BRANCHES[o].toInt()
            var g = LiquidSim.smooth(BRANCHES[o + 4], BRANCHES[o + 5], level)
            if (i == 0) g = 0.34f + 0.66f * g // even an empty day starts with a sprout
            grown[i] = g
            val lean = sin(t * 1.3f + i * 0.7f) * (if (i == 0) 0.5f else 1.3f) +
                tilt * (if (i == 0) 0.25f else 0.55f)
            val base = if (parent < 0) 0f else angle[parent]
            angle[i] = base + BRANCHES[o + 1] + lean
            val a = angle[i] * RAD
            val len = BRANCHES[o + 2] * g
            endX[i] = (if (parent < 0) 50f else endX[parent]) + cos(a) * len
            endY[i] = (if (parent < 0) 107f else endY[parent]) + sin(a) * len
        }
    }

    private fun placePuffs(level: Float, t: Float) {
        for (i in 0 until PUFF_COUNT) {
            val o = i * P
            val branch = PUFFS[o].toInt()
            puffX[i] = endX[branch] + PUFFS[o + 1] + sin(t * 1.1f + i) * 0.5f
            puffY[i] = endY[branch] + PUFFS[o + 2]
            puffR[i] = PUFFS[o + 3] * pop(level, PUFFS[o + 4], 0.07f)
        }
    }

    private fun DrawScope.drawBranches(level: Float) {
        val thick = 0.42f + 0.58f * LiquidSim.smooth(0f, 0.7f, level)
        branchPass(BarkInk, thick, extra = 4.4f, shift = 0f, share = 1f)
        branchPass(BarkDark, thick, extra = 0f, shift = 0f, share = 1f)
        branchPass(Bark, thick, extra = 0f, shift = -0.13f, share = 0.66f)
    }

    private fun DrawScope.branchPass(color: Color, thick: Float, extra: Float, shift: Float, share: Float) {
        for (i in 0 until BRANCH_COUNT) {
            if (grown[i] < 0.02f) continue
            val o = i * B
            val parent = BRANCHES[o].toInt()
            val w = BRANCHES[o + 3] * thick * (0.5f + 0.5f * grown[i])
            val dx = w * shift
            val sx = if (parent < 0) 50f else endX[parent]
            val sy = if (parent < 0) 107f else endY[parent]
            drawLine(
                color, Offset(sx + dx, sy), Offset(endX[i] + dx, endY[i]),
                strokeWidth = w * share + extra, cap = StrokeCap.Round
            )
        }
    }

    /** The first two leaves, which give way once the real branches grow. */
    private fun DrawScope.drawSproutLeaves(level: Float, t: Float) {
        val s = 1.5f * (1f - LiquidSim.smooth(0.22f, 0.36f, level))
        if (s < 0.03f) return
        val sway = sin(t * 1.8f) * 5f
        leaf(endX[1], endY[1], -35f + sway, s)
        leaf(endX[1], endY[1], -145f + sway, s)
    }

    private fun DrawScope.drawPuffs() {
        for (i in 0 until PUFF_COUNT) if (puffR[i] > 0.2f) {
            drawCircle(LeafInk, puffR[i] + 1.4f, Offset(puffX[i], puffY[i]))
        }
        for (i in 0 until PUFF_COUNT) if (puffR[i] > 0.2f) {
            drawCircle(LeafDark, puffR[i], Offset(puffX[i], puffY[i]))
        }
        for (i in 0 until PUFF_COUNT) if (puffR[i] > 0.2f) {
            val r = puffR[i]
            drawCircle(Leaf, r * 0.84f, Offset(puffX[i] - r * 0.12f, puffY[i] - r * 0.15f))
        }
        for (i in 0 until PUFF_COUNT) if (puffR[i] > 0.2f) {
            val r = puffR[i]
            drawCircle(LeafLight, r * 0.26f, Offset(puffX[i] - r * 0.38f, puffY[i] - r * 0.42f), alpha = 0.75f)
        }
    }

    /** Leaves pop in along each branch, starting as soon as that branch has grown. */
    private fun DrawScope.drawLeaves(level: Float, t: Float) {
        for (i in 2 until BRANCH_COUNT) {
            if (grown[i] < 0.3f) continue
            val o = i * B
            val parent = BRANCHES[o].toInt()
            for (k in 0 until LEAVES) {
                val s = pop(level, BRANCHES[o + 5] - 0.10f + k * 0.055f, 0.06f)
                if (s < 0.02f) continue
                val along = 0.45f + 0.55f * k / (LEAVES - 1f)
                val x = endX[parent] + (endX[i] - endX[parent]) * along
                val y = endY[parent] + (endY[i] - endY[parent]) * along
                val side = if (k == LEAVES - 1) 0f else if (k % 2 == 0) 52f else -52f
                val sway = sin(t * 1.7f + i * 1.3f + k) * 7f
                leaf(x, y, angle[i] + side + sway, s * (0.95f + 0.1f * (k % 3)))
            }
        }
    }

    private fun DrawScope.leaf(x: Float, y: Float, degrees: Float, s: Float) {
        withTransform({
            translate(x, y)
            rotate(degrees, Offset.Zero)
            scale(s, s, Offset.Zero)
        }) {
            drawPath(leafShape, LeafInk, style = outline)
            drawPath(leafShape, Leaf)
            drawLine(LeafDark, Offset(1.5f, 0f), Offset(7.2f, 0f), strokeWidth = 0.9f, cap = StrokeCap.Round)
        }
    }

    private fun DrawScope.drawBlossoms(level: Float, t: Float) {
        for (i in 0 until BLOSSOM_COUNT) {
            val o = i * 3
            val s = pop(level, 0.945f + i * 0.0035f, 0.012f)
            if (s < 0.02f) continue
            val puff = BLOSSOMS[o].toInt()
            withTransform({
                translate(
                    puffX[puff] + BLOSSOMS[o + 1] * puffR[puff],
                    puffY[puff] + BLOSSOMS[o + 2] * puffR[puff]
                )
                rotate(i * 23f + sin(t * 1.2f + i) * 8f, Offset.Zero)
                scale(s, s, Offset.Zero)
            }) {
                for (pass in 0..1) for (k in 0 until 5) {
                    withTransform({ rotate(k * 72f, Offset.Zero) }) {
                        if (pass == 0) drawPath(petalShape, PinkInk, style = outline)
                        else drawPath(petalShape, if (k < 2) PinkLight else Pink)
                    }
                }
                drawCircle(Core, 1.3f, Offset.Zero)
                drawCircle(PinkInk, 1.3f, Offset.Zero, alpha = 0.5f, style = thin)
            }
        }
    }

    private fun DrawScope.drawFallingPetals(t: Float) {
        for (i in 0 until PETALS) {
            val fall = (t * 0.13f + i * 0.618f) % 1f
            withTransform({
                translate(
                    20f + (i * 37f) % 62f + sin(t * 1.4f + i * 2f) * 5f,
                    42f + fall * 66f
                )
                rotate(t * 60f + i * 70f, Offset.Zero)
                scale(0.75f, 0.75f, Offset.Zero)
            }) {
                drawPath(petalShape, Pink, alpha = LiquidSim.smooth(0f, 0.15f, fall) * LiquidSim.smooth(1f, 0.8f, fall))
            }
        }
    }

    private companion object {
        const val LEAVES = 4

        /** Scales the whole tree so it fills the space when fully grown. */
        const val SIZE = 1.26f
        const val RAD = (PI / 180).toFloat()

        /** 0 before [at], then pops past full size and settles at 1. */
        fun pop(level: Float, at: Float, span: Float): Float {
            val x = ((level - at) / span).coerceIn(0f, 1f) - 1f
            return if (x <= -1f) 0f else 1f + 2.7f * x * x * x + 1.7f * x * x
        }
    }
}
