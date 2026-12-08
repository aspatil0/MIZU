package com.devinetech.mizu.ui.focus

import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.provider.Settings
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asAndroidPath
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.devinetech.mizu.data.Rarity
import com.devinetech.mizu.data.Vessel
import com.devinetech.mizu.data.VesselFamily
import com.devinetech.mizu.data.VesselMaterial
import com.devinetech.mizu.ui.fill.CausticShader
import com.devinetech.mizu.ui.fill.LiquidSim
import com.devinetech.mizu.ui.fill.rememberFillState
import com.devinetech.mizu.ui.theme.MizuColors
import kotlin.math.sin

/*
 * Pro's vessels, drawn in code on the same 100 × 120 grid as the buddies. Each shape is a lathe
 * profile (half widths from the mouth down), so every family shares one path builder. The water
 * is clipped to the inside, with two moving waves, bubbles and splash drops from the shared
 * LiquidSim, and it leans with the phone. Opaque vessels show it through a level window.
 */

private const val W = LiquidSim.WIDTH
private const val H = LiquidSim.HEIGHT

/** Something drawn over the vessel: a cap, lid, stopper or rim, from [top] to [bottom], [half] wide each side. */
internal class Cap(val top: Float, val bottom: Float, val half: Float)

/**
 * A vessel's shape. [profile] is (y, half width) from the mouth down; the inside is [wall] in
 * from it, with a [base] at the bottom.
 */
internal class VesselShape(
    val profile: List<Pair<Float, Float>>,
    val wall: Float = 2.2f,
    val base: Float = 3.5f,
    val cap: Cap? = null,
    val handle: Boolean = false,
    val plates: Boolean = false,
    val rings: List<Float> = emptyList()
) {
    val cavityTop: Float get() = profile.first().first + 1f
    val cavityBottom: Float get() = profile.last().first - base
    val widest: Float get() = profile.maxOf { it.second }
}

internal fun VesselFamily.shape(): VesselShape = when (this) {
    VesselFamily.TUMBLER -> VesselShape(listOf(20f to 27f, 60f to 25f, 108f to 22f, 112f to 21f), base = 6f)
    VesselFamily.CARAFE -> VesselShape(
        listOf(10f to 10f, 22f to 10.5f, 34f to 18f, 48f to 30f, 80f to 33f, 104f to 29f, 112f to 22f), wall = 2f, base = 3f
    )
    VesselFamily.FLASK -> VesselShape(
        listOf(16f to 13f, 22f to 19f, 30f to 23f, 106f to 23f, 112f to 19f), wall = 2.6f, cap = Cap(4f, 17f, 12.5f)
    )
    VesselFamily.BOTTLE -> VesselShape(
        listOf(14f to 10f, 20f to 11f, 32f to 23f, 108f to 23f, 113f to 20f), wall = 2.4f, cap = Cap(2f, 15f, 10f)
    )
    VesselFamily.LOTA -> VesselShape(
        listOf(22f to 17f, 28f to 12.5f, 38f to 15f, 54f to 33f, 76f to 37f, 98f to 28f, 110f to 14f), base = 3f
    )
    VesselFamily.KALASH -> VesselShape(
        listOf(16f to 20f, 22f to 13f, 30f to 15f, 52f to 36f, 80f to 38f, 102f to 26f, 110f to 16f), base = 3f
    )
    VesselFamily.MATKA -> VesselShape(
        listOf(22f to 14f, 30f to 18f, 48f to 37f, 74f to 40f, 98f to 30f, 110f to 16f), wall = 2.8f, base = 3f
    )
    VesselFamily.CANTEEN -> VesselShape(
        listOf(18f to 8f, 26f to 8.5f, 34f to 24f, 54f to 36f, 84f to 36f, 104f to 26f, 113f to 12f),
        wall = 2.6f, base = 3f, cap = Cap(8f, 19f, 8f)
    )
    VesselFamily.HOURGLASS -> VesselShape(
        listOf(16f to 26f, 24f to 26f, 48f to 22f, 60f to 5f, 72f to 22f, 98f to 26f, 106f to 26f),
        wall = 2f, base = 2f, plates = true
    )
    VesselFamily.LAB_FLASK -> VesselShape(
        listOf(12f to 8f, 40f to 8.5f, 96f to 38f, 106f to 38f, 111f to 34f), wall = 2f, base = 3f, cap = Cap(9f, 14f, 10.5f)
    )
    VesselFamily.SHAKER -> VesselShape(listOf(22f to 26f, 108f to 24f, 112f to 22f), wall = 2.4f, base = 4f, cap = Cap(4f, 23f, 27f))
    VesselFamily.SPORTS -> VesselShape(
        listOf(18f to 21f, 30f to 23f, 56f to 19.5f, 84f to 23f, 108f to 22f, 112f to 20f), cap = Cap(2f, 19f, 17f)
    )
    VesselFamily.THERMOS -> VesselShape(listOf(18f to 22f, 110f to 22f, 113f to 20f), wall = 3f, base = 4f, cap = Cap(2f, 19f, 23f))
    VesselFamily.TEACUP -> VesselShape(
        listOf(48f to 33f, 62f to 32f, 80f to 27f, 96f to 19f, 100f to 14f), wall = 2f, base = 3f, handle = true
    )
    VesselFamily.BAMBOO -> VesselShape(
        listOf(14f to 20f, 110f to 20f, 113f to 19f), wall = 2.6f, cap = Cap(4f, 15f, 19f), rings = listOf(46f, 78f)
    )
    VesselFamily.DECANTER -> VesselShape(
        listOf(12f to 8f, 30f to 8.5f, 42f to 18f, 58f to 36f, 90f to 38f, 106f to 30f, 113f to 22f), cap = Cap(0f, 13f, 7f)
    )
}

/**
 * The outline through [profile], smoothed (Catmull-Rom), [inset] in from each side, with the top
 * [top] lower and the bottom [bottom] higher. Art units.
 */
internal fun profilePath(profile: List<Pair<Float, Float>>, inset: Float = 0f, top: Float = 0f, bottom: Float = 0f): Path {
    val pts = profile.mapIndexed { i, (y, w) ->
        val yy = when (i) {
            0 -> y + top
            profile.lastIndex -> y - bottom
            else -> y
        }
        Offset(W / 2 + (w - inset).coerceAtLeast(1f), yy)
    }
    val path = Path()
    path.moveTo(pts[0].x, pts[0].y)
    fun curve(a: List<Offset>) {
        for (i in 0 until a.lastIndex) {
            val p0 = a[maxOf(i - 1, 0)]
            val p1 = a[i]
            val p2 = a[i + 1]
            val p3 = a[minOf(i + 2, a.lastIndex)]
            path.cubicTo(
                p1.x + (p2.x - p0.x) / 6f, p1.y + (p2.y - p0.y) / 6f,
                p2.x - (p3.x - p1.x) / 6f, p2.y - (p3.y - p1.y) / 6f,
                p2.x, p2.y
            )
        }
    }
    curve(pts)
    val left = pts.reversed().map { Offset(W - it.x, it.y) }
    path.lineTo(left[0].x, left[0].y)
    curve(left)
    path.close()
    return path
}

private fun scaled(src: Path, u: Float): Path = Path().apply {
    addPath(src)
    transform(Matrix().apply { scale(u, u) })
}

/** The material's light, middle and dark tones, for the round shading of an opaque body. */
private fun VesselMaterial.tones(): Triple<Color, Color, Color> = when (this) {
    VesselMaterial.STEEL -> Triple(Color(0xFFE3E8EE), Color(0xFFB5BEC8), Color(0xFF6E7884))
    VesselMaterial.COPPER -> Triple(Color(0xFFF2B48A), Color(0xFFC9773F), Color(0xFF7A3F1A))
    VesselMaterial.MATTE_BLACK -> Triple(Color(0xFF4A4E55), Color(0xFF2A2D32), Color(0xFF111214))
    VesselMaterial.CLAY -> Triple(Color(0xFFE2A27A), Color(0xFFB5683E), Color(0xFF6E3519))
    VesselMaterial.BAMBOO -> Triple(Color(0xFFE6CF8A), Color(0xFFC2A256), Color(0xFF7D6428))
    VesselMaterial.TITANIUM -> Triple(Color(0xFFC9D2DC), Color(0xFF8C99A8), Color(0xFF4C5866))
    VesselMaterial.BRASS -> Triple(Color(0xFFF6DD8A), Color(0xFFD1A845), Color(0xFF7E6017))
    // Clear materials: a cap or rim in a neutral dark.
    else -> Triple(Color(0xFF5A6472), Color(0xFF353C46), Color(0xFF1C2128))
}

/** How a clear material tints its glass, in the dark theme and the light one. */
private fun VesselMaterial.glass(dark: Boolean): Color = when (this) {
    VesselMaterial.FROSTED -> if (dark) Color.White.copy(alpha = 0.22f) else Color(0xFFCFE0F0).copy(alpha = 0.6f)
    VesselMaterial.TINTED -> Color(0xFF3D8BFF).copy(alpha = if (dark) 0.2f else 0.16f)
    VesselMaterial.PLASTIC -> if (dark) Color.White.copy(alpha = 0.05f) else Color(0xFFBFD8F0).copy(alpha = 0.16f)
    VesselMaterial.CRYSTAL -> Color(0xFFE4F2FF).copy(alpha = if (dark) 0.12f else 0.3f)
    VesselMaterial.DIAMOND -> Color.White.copy(alpha = if (dark) 0.16f else 0.4f)
    else -> if (dark) Color.White.copy(alpha = 0.07f) else Color(0xFF9CC3E8).copy(alpha = 0.18f)
}

/** Android's "remove animations": waves stand still and the phone's tilt is ignored. */
@Composable
internal fun rememberReduceMotion(): Boolean {
    val context = LocalContext.current
    return remember(context) {
        runCatching {
            Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
        }.getOrDefault(false)
    }
}

/**
 * Leans [sim]'s water with the phone, from the accelerometer, smoothed. Listens only while the
 * screen is resumed, so it costs nothing in the background.
 */
@Composable
internal fun TiltFeed(sim: LiquidSim) {
    val context = LocalContext.current
    LifecycleResumeEffect(sim) {
        val sensors = context.getSystemService(SensorManager::class.java)
        val sensor = sensors?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        val listener = object : SensorEventListener {
            private var x = 0f
            override fun onSensorChanged(event: SensorEvent) {
                // Low-pass filtered sideways gravity. Right edge down (x < 0) piles the water to
                // the right, which raises the surface there: a negative lean.
                x += (event.values[0] - x) * 0.12f
                sim.phoneTilt = (x / SensorManager.GRAVITY_EARTH).coerceIn(-1f, 1f) * 16f
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
        }
        if (sensor != null) sensors?.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_UI)
        onPauseOrDispose {
            sensors?.unregisterListener(listener)
            sim.phoneTilt = 0f
        }
    }
}

/**
 * [vessel] filled to [progress]. [live] runs the water (waves, slosh, bubbles and the phone's
 * tilt); grids of vessels pass false and stay still. [locked] draws a dark silhouette, for one
 * not collected yet. Decorative apart from [description], which TalkBack reads.
 */
@Composable
fun VesselFill(
    vessel: Vessel,
    progress: Float,
    description: String?,
    modifier: Modifier = Modifier,
    bumpKey: Int = 0,
    splashStrength: Float = 1f,
    live: Boolean = true,
    locked: Boolean = false
) {
    val animate = live && !locked && !rememberReduceMotion()
    val state = if (animate) rememberFillState(vessel.id, progress, bumpKey, splashStrength) else null
    if (state != null) TiltFeed(state.sim)

    val dark = MizuColors.isDark
    val shape = remember(vessel.family) { vessel.family.shape() }
    val glass = vessel.material.glass(dark)
    val tones = vessel.material.tones()
    val rim = if (dark) Color.White.copy(alpha = 0.5f) else Color(0xFF5F86AD).copy(alpha = 0.8f)
    val silhouette = MizuColors.Line
    val bright = if (dark) Color(0xFF8CC2FF) else Color(0xFF6BB2F7)
    val mid = if (dark) Color(0xFF3D8BFF) else Color(0xFF2F8BEA)
    val deep = if (dark) Color(0xFF1F6BFF) else Color(0xFF0A5FC0)
    val windowBg = if (dark) Color(0xFF07090C) else Color(0xFF16222F)
    val prismatic = vessel.rarity == Rarity.LEGENDARY

    Spacer(
        modifier
            .aspectRatio(W / H)
            .clearAndSetSemantics { if (description != null) contentDescription = description }
            .drawWithCache {
                val u = size.width / W
                val body = scaled(profilePath(shape.profile), u)
                val cavity = scaled(profilePath(shape.profile, inset = shape.wall, top = 1f, bottom = shape.base), u)
                val clear = vessel.material.clear
                // Opaque vessels show the water through a window down the middle.
                val window = if (clear) cavity else Path().apply {
                    val r = RoundRect(
                        Rect(Offset((W / 2 - 6f) * u, (shape.cavityTop + 6f) * u), Size(12f * u, (shape.cavityBottom - shape.cavityTop - 10f) * u)),
                        CornerRadius(6f * u)
                    )
                    val rect = Path().apply { addRoundRect(r) }
                    op(rect, cavity, PathOperation.Intersect)
                }
                val half = shape.widest * u
                val cx = W / 2 * u
                val bodyBrush = if (clear) Brush.verticalGradient(listOf(glass, glass.copy(alpha = glass.alpha * 0.6f)))
                else Brush.horizontalGradient(
                    0f to tones.third, 0.3f to tones.first, 0.62f to tones.second, 1f to tones.third,
                    startX = cx - half, endX = cx + half
                )
                val capBrush = Brush.horizontalGradient(
                    0f to tones.third, 0.35f to tones.first, 1f to tones.third,
                    startX = cx - (shape.cap?.half ?: 10f) * u, endX = cx + (shape.cap?.half ?: 10f) * u
                )
                val front = Path()
                val back = Path()
                val line = Path()
                val top = shape.cavityTop
                val bottom = shape.cavityBottom
                val caustics = if (prismatic && clear) CausticShader.create(size.width, size.height) else null
                val rimStroke = Stroke(1.3f * u)
                val prism = Brush.sweepGradient(
                    listOf(Color(0xFF8CE8FF), Color(0xFFC6A8FF), Color(0xFFFFC7E8), Color(0xFFFFF0A8), Color(0xFF8CE8FF)),
                    Offset(cx, size.height / 2)
                )
                val rimBrush: Brush = if (prismatic) prism else SolidColor(rim)
                val shine = Brush.horizontalGradient(
                    listOf(Color.White.copy(alpha = 0f), Color.White.copy(alpha = if (clear) 0.45f else 0.28f), Color.White.copy(alpha = 0f)),
                    startX = cx - half * 0.62f, endX = cx - half * 0.32f
                )
                val waterBrush = Brush.verticalGradient(listOf(bright, mid, deep), startY = top * u, endY = bottom * u)
                val surfaceStroke = Stroke(1.2f * u, cap = StrokeCap.Round)

                fun wave(path: Path, surface: Float, amp: Float, tilt: Float, k: Float, phase: Float) {
                    path.rewind()
                    var x = 0f
                    path.moveTo(0f, (surface + sin(phase) * amp - tilt) * u)
                    while (x <= W) {
                        val y = surface + sin(x * k + phase) * amp + (x - W / 2) / (W / 2) * tilt
                        path.lineTo(x * u, y * u)
                        x += 2f
                    }
                    path.lineTo(W * u, H * u)
                    path.lineTo(0f, H * u)
                    path.close()
                }

                onDrawBehind {
                    state?.frame?.longValue // redraw every frame while it's live
                    val sim = state?.sim
                    if (locked) {
                        drawPath(body, silhouette)
                        shape.cap?.let { c -> drawRoundRect(silhouette, Offset((W / 2 - c.half) * u, c.top * u), Size(c.half * 2 * u, (c.bottom - c.top) * u), CornerRadius(2.5f * u)) }
                        return@onDrawBehind
                    }
                    if (shape.handle) drawCircle(
                        if (clear) rim else tones.second, 10f * u, Offset(84f * u, 68f * u), style = Stroke(3.5f * u)
                    )
                    drawPath(body, bodyBrush)

                    val level = (sim?.level ?: progress).coerceIn(0f, 1.02f)
                    val surface = bottom - level * (bottom - top)
                    val amp = sim?.waveAmp ?: 0f
                    val tilt = sim?.tilt ?: 0f
                    val t = sim?.time ?: 0f
                    if (level > 0.004f) clipPath(window) {
                        if (!clear) drawRect(windowBg)
                        wave(back, surface - 1.4f, amp * 1.1f, tilt * 0.6f, 0.11f, -t * 1.5f + 1.9f)
                        drawPath(back, deep.copy(alpha = 0.75f))
                        wave(front, surface, amp, tilt, 0.14f, t * 2.6f)
                        drawPath(front, waterBrush)
                        if (caustics != null) {
                            caustics.update(t)
                            drawPath(front, caustics.brush)
                        }
                        if (sim != null) for (i in 0 until LiquidSim.BUBBLES) {
                            val by = sim.bubbleY[i]
                            if (by < surface + 2f || by > H) continue
                            drawCircle(Color.White.copy(alpha = 0.5f), sim.bubbleR[i] * u, Offset(sim.bubbleX[i] * u, by * u), style = Stroke(0.5f * u))
                        }
                        // The bright line where the light catches the surface.
                        line.rewind()
                        var x = 0f
                        while (x <= W) {
                            val y = surface + sin(x * 0.14f + t * 2.6f) * amp + (x - W / 2) / (W / 2) * tilt
                            if (x == 0f) line.moveTo(0f, y * u) else line.lineTo(x * u, y * u)
                            x += 2f
                        }
                        drawPath(line, Color.White.copy(alpha = 0.7f), style = surfaceStroke)
                    } else if (!clear) clipPath(window) { drawRect(windowBg) }

                    // The glass or metal over the water: a highlight down one side, and the rim.
                    drawPath(body, shine)
                    if (clear) {
                        drawPath(body, rimBrush, style = rimStroke)
                        drawPath(cavity, rim.copy(alpha = rim.alpha * 0.3f), style = Stroke(0.8f * u))
                    } else {
                        drawPath(window, tones.third, style = Stroke(1.2f * u))
                    }
                    shape.rings.forEach { y ->
                        drawLine(tones.third, Offset((W / 2 - 20f) * u, y * u), Offset((W / 2 + 20f) * u, y * u), 1.8f * u)
                    }
                    if (shape.plates) listOf(10f, 106f).forEach { y ->
                        drawRoundRect(capBrush, Offset((W / 2 - 32f) * u, y * u), Size(64f * u, 6f * u), CornerRadius(2f * u))
                    }
                    shape.cap?.let { c ->
                        drawRoundRect(
                            capBrush, Offset((W / 2 - c.half) * u, c.top * u), Size(c.half * 2 * u, (c.bottom - c.top) * u),
                            CornerRadius(2.5f * u)
                        )
                    }
                    // Splash drops fly out over everything.
                    if (sim != null) for (i in 0 until LiquidSim.DROPS) {
                        val life = sim.dropLife[i]
                        if (life <= 0f) continue
                        val y = sim.dropY[i] * (bottom - top) / H + top
                        drawCircle(mid.copy(alpha = (life * 2.4f).coerceAtMost(1f)), sim.dropR[i] * u, Offset(sim.dropX[i] * u, y * u))
                    }
                }
            }
    )
}

/**
 * [vessel] filled to [progress] as a still picture [width] pixels wide, for places that can't run
 * Compose, such as the home-screen widget. The same shapes and materials as [VesselFill].
 */
fun vesselBitmap(vessel: Vessel, progress: Float, dark: Boolean, width: Int = 200): android.graphics.Bitmap {
    val height = (width * H / W).toInt()
    val bitmap = android.graphics.Bitmap.createBitmap(width, height, android.graphics.Bitmap.Config.ARGB_8888)
    val canvas = android.graphics.Canvas(bitmap)
    val u = width / W
    val shape = vessel.family.shape()
    val scale = android.graphics.Matrix().apply { setScale(u, u) }
    fun toAndroid(path: Path) = android.graphics.Path(path.asAndroidPath()).apply { transform(scale) }
    val body = toAndroid(profilePath(shape.profile))
    val cavity = toAndroid(profilePath(shape.profile, inset = shape.wall, top = 1f, bottom = shape.base))
    val clear = vessel.material.clear
    val window = if (clear) cavity else android.graphics.Path().apply {
        addRoundRect(
            (W / 2 - 6f) * u, (shape.cavityTop + 6f) * u, (W / 2 + 6f) * u, (shape.cavityBottom - 4f) * u,
            6f * u, 6f * u, android.graphics.Path.Direction.CW
        )
        op(cavity, android.graphics.Path.Op.INTERSECT)
    }
    val (light, mid, shade) = vessel.material.tones()
    val half = shape.widest * u
    val cx = W / 2 * u
    val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG)

    if (clear) paint.color = vessel.material.glass(dark).toArgb()
    else paint.shader = android.graphics.LinearGradient(
        cx - half, 0f, cx + half, 0f,
        intArrayOf(shade.toArgb(), light.toArgb(), mid.toArgb(), shade.toArgb()), floatArrayOf(0f, 0.3f, 0.62f, 1f),
        android.graphics.Shader.TileMode.CLAMP
    )
    canvas.drawPath(body, paint)
    paint.shader = null

    canvas.save()
    canvas.clipPath(window)
    if (!clear) {
        paint.color = (if (dark) Color(0xFF07090C) else Color(0xFF16222F)).toArgb()
        canvas.drawPaint(paint)
    }
    val top = shape.cavityTop
    val bottom = shape.cavityBottom
    val surface = (bottom - progress.coerceIn(0f, 1f) * (bottom - top)) * u
    if (progress > 0f) {
        paint.shader = android.graphics.LinearGradient(
            0f, surface, 0f, bottom * u,
            (if (dark) Color(0xFF8CC2FF) else Color(0xFF6BB2F7)).toArgb(), (if (dark) Color(0xFF1F6BFF) else Color(0xFF0A5FC0)).toArgb(),
            android.graphics.Shader.TileMode.CLAMP
        )
        canvas.drawRect(0f, surface, width.toFloat(), height.toFloat(), paint)
        paint.shader = null
    }
    canvas.restore()

    paint.style = android.graphics.Paint.Style.STROKE
    paint.strokeWidth = 1.4f * u
    paint.color = if (clear) (if (dark) Color.White.copy(alpha = 0.5f) else Color(0xFF5F86AD)).toArgb() else shade.toArgb()
    canvas.drawPath(if (clear) body else window, paint)
    paint.style = android.graphics.Paint.Style.FILL
    shape.cap?.let { c ->
        paint.shader = android.graphics.LinearGradient(
            cx - c.half * u, 0f, cx + c.half * u, 0f,
            intArrayOf(shade.toArgb(), light.toArgb(), shade.toArgb()), floatArrayOf(0f, 0.35f, 1f), android.graphics.Shader.TileMode.CLAMP
        )
        canvas.drawRoundRect((W / 2 - c.half) * u, c.top * u, (W / 2 + c.half) * u, c.bottom * u, 2.5f * u, 2.5f * u, paint)
        paint.shader = null
    }
    return bitmap
}
