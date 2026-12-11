package com.devinetech.mizu.ui.mori

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.geometry.Size
import com.devinetech.mizu.data.MoriPlant
import com.devinetech.mizu.data.MoriPlot
import com.devinetech.mizu.ui.components.text
import com.devinetech.mizu.data.describe
import com.devinetech.mizu.ui.focus.CalmEasing
import com.devinetech.mizu.ui.focus.rememberReduceMotion
import com.devinetech.mizu.ui.theme.MizuColors
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

/** The size of each plant's tap target (also what TalkBack reads for it). */
private val PlantTarget = 40.dp

/**
 * One land as a little floating diorama, with the whole forest on it. Drag sideways to turn it between its four angles, pinch
 * to zoom, and tap a plant to see it ([onPlant]). The land is drawn in its own layer, redrawn only
 * when the angle or plot changes; only the second layer (water, leaves and small life) redraws
 * every frame. With "Remove animations", or [live] off, it all stands still.
 *
 * @param level today's water progress, 0 to 1: the stream's water.
 * @param glowIds trees that have just become full: they pulse gold three times.
 * @param orbit the camera turns slowly around the plot (the milestone moments).
 */
@Composable
internal fun MoriScene(
    plot: MoriPlot,
    thirsty: Boolean,
    level: Float,
    description: String,
    modifier: Modifier = Modifier,
    glowIds: Set<String> = emptySet(),
    interactive: Boolean = true,
    live: Boolean = true,
    orbit: Boolean = false,
    turnLeftLabel: String = "",
    turnRightLabel: String = "",
    onPlant: (MoriPlant) -> Unit = {}
) {
    val night = MizuColors.isDark
    val painter = remember(plot.land, night) { MoriPainter(plot.land, night) }
    val layoutIso = remember { Iso() }
    val still = rememberReduceMotion() || !live
    val clock: State<Float>? = if (still) null else rememberInfiniteTransition(label = "mori").animateFloat(
        0f, 600f, infiniteRepeatable(tween(600_000, easing = LinearEasing)), label = "moriTime"
    )
    val shownLevel by animateFloatAsState(level, tween(if (still) 0 else 1400, easing = CalmEasing), label = "moriStream")
    var yaw by remember { mutableFloatStateOf(restingYaw(0)) }
    var zoom by remember { mutableFloatStateOf(1f) }
    var panX by remember { mutableFloatStateOf(0f) }
    var panY by remember { mutableFloatStateOf(0f) }
    var box by remember { mutableStateOf(IntSize.Zero) }
    val scope = rememberCoroutineScope()

    // Newly full trees pulse gold three times, then rest.
    val glow = remember { Animatable(0f) }
    LaunchedEffect(glowIds, still) {
        if (glowIds.isEmpty()) return@LaunchedEffect
        if (still) {
            glow.snapTo(0.8f)
            return@LaunchedEffect
        }
        repeat(3) {
            glow.animateTo(1f, tween(700, easing = CalmEasing))
            glow.animateTo(0.15f, tween(900, easing = CalmEasing))
        }
        glow.animateTo(0f, tween(600))
    }

    fun yawNow(t: Float): Float = if (orbit && !still) yaw + t * 2f * PI.toFloat() / 40f else yaw
    fun turnTo(target: Float) {
        if (still) yaw = target
        else scope.launch { animate(yaw, target, animationSpec = tween(380, easing = CalmEasing)) { v, _ -> yaw = v } }
    }

    val gestures = if (!interactive) Modifier else Modifier.pointerInput(still) {
        awaitEachGesture {
            awaitFirstDown(requireUnconsumed = false)
            var turning = false
            var pinching = false
            var scrolling = false
            var dx = 0f
            var dy = 0f
            val slop = viewConfiguration.touchSlop
            do {
                val event = awaitPointerEvent()
                val fingers = event.changes.count { it.pressed }
                if (fingers >= 2) {
                    pinching = true
                    zoom = (zoom * event.calculateZoom()).coerceIn(1f, 2.6f)
                    val pan = event.calculatePan()
                    val maxX = (zoom - 1f) * size.width / 2f
                    val maxY = (zoom - 1f) * size.height / 2f
                    panX = (panX + pan.x).coerceIn(-maxX, maxX)
                    panY = (panY + pan.y).coerceIn(-maxY, maxY)
                    event.changes.forEach { if (it.positionChanged()) it.consume() }
                } else if (!pinching && !scrolling) {
                    val pan = event.calculatePan()
                    if (!turning) {
                        dx += pan.x
                        dy += pan.y
                        if (abs(dx) > slop && abs(dx) > abs(dy)) turning = true
                        else if (abs(dy) > slop) scrolling = true // the page scrolls instead
                    }
                    if (turning) {
                        yaw += turnFor(pan.x, size.width.toFloat())
                        event.changes.forEach { if (it.positionChanged()) it.consume() }
                    }
                }
            } while (event.changes.any { it.pressed })
            if (turning) turnTo(nearestRest(yaw))
            if (zoom < 1.05f) {
                zoom = 1f
                panX = 0f
                panY = 0f
            }
        }
    }

    Box(
        modifier
            .clipToBounds()
            .onSizeChanged { box = it }
            .semantics {
                contentDescription = description
                if (interactive && turnLeftLabel.isNotEmpty()) customActions = listOf(
                    CustomAccessibilityAction(turnLeftLabel) {
                        turnTo(restingYaw(nearestStep(yaw) - 1))
                        true
                    },
                    CustomAccessibilityAction(turnRightLabel) {
                        turnTo(restingYaw(nearestStep(yaw) + 1))
                        true
                    }
                )
            }
            .then(gestures)
    ) {
        Box(
            Modifier
                .matchParentSize()
                .graphicsLayer {
                    scaleX = zoom
                    scaleY = zoom
                    translationX = panX
                    translationY = panY
                }
        ) {
            // The land: its own layer, so the swaying leaves above never redraw it.
            Spacer(
                Modifier
                    .matchParentSize()
                    .graphicsLayer()
                    .drawBehind {
                        painter.iso.set(size.width, size.height, if (orbit) yawNow(clock?.value ?: 0f) else yaw, plot.capacity)
                        with(painter) { drawGround(plot) }
                    }
            )
            // What moves.
            Spacer(
                Modifier
                    .matchParentSize()
                    .graphicsLayer()
                    .drawBehind {
                        val t = clock?.value ?: 0f
                        painter.iso.set(size.width, size.height, yawNow(t), plot.capacity)
                        with(painter) { drawLife(plot, t, shownLevel, thirsty, glowIds, glow.value, still) }
                    }
            )
            if (interactive && box != IntSize.Zero) {
                plot.plants.forEach { p ->
                    val label = p.describe().text()
                    Box(
                        Modifier
                            .offset {
                                layoutIso.set(box.width.toFloat(), box.height.toFloat(), yaw, plot.capacity)
                                val c = plantCentre(layoutIso, p)
                                val half = PlantTarget.roundToPx() / 2
                                IntOffset(c.x.roundToInt() - half, c.y.roundToInt() - half)
                            }
                            .size(PlantTarget)
                            .semantics { contentDescription = label }
                            .clickable(role = Role.Button, interactionSource = null, indication = null) { onPlant(p) }
                    )
                }
            }
        }
    }
}

/**
 * The land drawn at rest onto a [width] × [height] picture, for the share card. Day colours, from
 * the first angle, with nothing moving.
 */
internal fun moriPicture(plot: MoriPlot, level: Float, width: Int, height: Int, night: Boolean = false): ImageBitmap {
    val bitmap = ImageBitmap(width, height)
    val canvas = androidx.compose.ui.graphics.Canvas(bitmap)
    val painter = MoriPainter(plot.land, night)
    CanvasDrawScope().draw(Density(1f), LayoutDirection.Ltr, canvas, Size(width.toFloat(), height.toFloat())) {
        painter.iso.set(size.width, size.height, restingYaw(0), plot.capacity)
        with(painter) {
            drawGround(plot)
            drawLife(plot, 0f, level, thirsty = false, still = true)
        }
    }
    return bitmap
}
