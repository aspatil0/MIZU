package com.devinetech.mizu.ui.focus

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.util.LruCache
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.devinetech.mizu.R
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import com.devinetech.mizu.data.AppData
import com.devinetech.mizu.data.CrewAvatar
import com.devinetech.mizu.data.Vessel
import com.devinetech.mizu.data.crew
import com.devinetech.mizu.data.homeVessel
import com.devinetech.mizu.data.standInFor
import com.devinetech.mizu.data.nameRes
import com.devinetech.mizu.ui.characters.decodeTrimmed
import com.devinetech.mizu.ui.fill.LiquidSim
import com.devinetech.mizu.ui.fill.rememberFillState
import com.devinetech.mizu.ui.theme.MizuColors
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/*
 * The Mizu Crew in Pro: crystal avatars that fill with water. The empty part is the same picture,
 * greyed and darkened like dark glass; the water reveals it in full colour from the bottom up, with
 * a moving two-layer wave, a bright line on the surface, bubbles, and a glow in the avatar's colour
 * behind it. An avatar without a picture yet is a crystal bust ("coming soon"), never a vessel;
 * Home and the celebration show the stand-in avatar instead (homeVessel), so they never show one.
 */

/** The vessel Pro's Home fills: its avatar if it has a picture, otherwise the stand-in's. */
@Composable
fun AppData.heroVessel(): Vessel {
    val context = LocalContext.current.applicationContext
    return homeVessel { CrewImages.has(context, it) }
}

/** [vessel] for a big picture (the celebration): the stand-in's while it has no picture. */
@Composable
fun pictureFor(vessel: Vessel): Vessel {
    val context = LocalContext.current.applicationContext
    return standInFor(vessel) { CrewImages.has(context, it) }
}

/** Loads crew pictures by name (crew_<id>), like BuddyImages does for char_<id>. */
object CrewImages {
    private val SIZES = intArrayOf(256, 512, 1024)
    private val resources = ConcurrentHashMap<String, Int>()
    private val cache = object : LruCache<String, Bitmap>((Runtime.getRuntime().maxMemory() / 16).toInt()) {
        override fun sizeOf(key: String, value: Bitmap) = value.allocationByteCount
    }

    /** The picture's resource, or 0 if the avatar has none yet. */
    // Found by name on purpose, so adding a picture needs no code; res/raw/keep.xml keeps them.
    @SuppressLint("DiscouragedApi")
    fun resourceFor(context: Context, id: String): Int = resources.getOrPut(id) {
        context.resources.getIdentifier("crew_$id", "drawable", context.packageName)
    }

    fun has(context: Context, avatar: CrewAvatar): Boolean = resourceFor(context, avatar.id) != 0

    fun sizeFor(px: Int): Int = SIZES.firstOrNull { it >= px } ?: SIZES.last()

    fun cached(id: String, size: Int): Bitmap? = cache.get("$id@$size")

    /** The picture at about [size] pixels, or null if there's none or it can't be read. */
    fun loadNow(context: Context, id: String, size: Int): Bitmap? {
        cached(id, size)?.let { return it }
        val resource = resourceFor(context, id)
        if (resource == 0) return null
        return decodeTrimmed(size) { context.resources.openRawResource(resource) }?.also { cache.put("$id@$size", it) }
    }

    suspend fun load(context: Context, id: String, size: Int): Bitmap? =
        cached(id, size) ?: withContext(Dispatchers.IO) { loadNow(context, id, size) }

    /**
     * A locked avatar: the real picture's shape only, blurred and tinted, like a figure behind frosted
     * glass (light frost in the dark theme, navy in the light). Null if there's no picture.
     */
    fun silhouetteNow(context: Context, id: String, size: Int, dark: Boolean): Bitmap? {
        val key = "sil:$id@$size@$dark"
        cache.get(key)?.let { return it }
        val source = loadNow(context, id, size) ?: return null
        val shape = source.extractAlpha()
        val out = Bitmap.createBitmap(source.width, source.height, Bitmap.Config.ARGB_8888)
        val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
            color = if (dark) 0x4DFFFFFF else 0x590D2340
            // A software canvas, so the blur works on every Android version.
            maskFilter = android.graphics.BlurMaskFilter(source.width * 0.02f, android.graphics.BlurMaskFilter.Blur.NORMAL)
        }
        android.graphics.Canvas(out).drawBitmap(shape, 0f, 0f, paint)
        return out.also { cache.put(key, it) }
    }

    fun cachedSilhouette(id: String, size: Int, dark: Boolean): Bitmap? = cache.get("sil:$id@$size@$dark")

    /** Another picture in res/drawable-nodpi by its full [name] (such as fill_red_oni_a), or null. */
    @SuppressLint("DiscouragedApi")
    fun loadNamedNow(context: Context, name: String, size: Int): Bitmap? {
        cache.get("$name@$size")?.let { return it }
        val resource = resources.getOrPut("name:$name") { context.resources.getIdentifier(name, "drawable", context.packageName) }
        if (resource == 0) return null
        return decodeTrimmed(size) { context.resources.openRawResource(resource) }?.also { cache.put("$name@$size", it) }
    }

    /**
     * The frosted bust for a slot without a picture, or a locked one: a soft, blurred head and
     * shoulders, like a figure behind frosted glass. [dark] picks white frost for the dark theme and
     * a navy one for the light. Drawn in code, once per size, and filled with water like a picture.
     */
    fun placeholder(size: Int, dark: Boolean): Bitmap =
        cache.get("placeholder@$size@$dark") ?: drawBust(size, dark).also { cache.put("placeholder@$size@$dark", it) }

    private fun drawBust(size: Int, dark: Boolean): Bitmap {
        val s = size.toFloat()
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = android.graphics.Canvas(bitmap)
        val bust = android.graphics.Path().apply {
            // Shoulders, a neck and a head: plain shapes, so it reads as "someone", not a cartoon.
            moveTo(0.12f * s, 0.96f * s)
            cubicTo(0.12f * s, 0.76f * s, 0.24f * s, 0.66f * s, 0.40f * s, 0.63f * s)
            lineTo(0.60f * s, 0.63f * s)
            cubicTo(0.76f * s, 0.66f * s, 0.88f * s, 0.76f * s, 0.88f * s, 0.96f * s)
            close()
            addRoundRect(0.42f * s, 0.50f * s, 0.58f * s, 0.66f * s, 0.04f * s, 0.04f * s, android.graphics.Path.Direction.CW)
            addOval(0.33f * s, 0.18f * s, 0.67f * s, 0.56f * s, android.graphics.Path.Direction.CW)
        }
        val frost = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
            // A software canvas, so the blur works on every Android version.
            maskFilter = android.graphics.BlurMaskFilter(0.035f * s, android.graphics.BlurMaskFilter.Blur.NORMAL)
            shader = android.graphics.LinearGradient(
                0f, 0.18f * s, 0f, s,
                if (dark) 0xA6FFFFFF.toInt() else 0x730D2340,
                if (dark) 0x59FFFFFF else 0x400D2340,
                android.graphics.Shader.TileMode.CLAMP
            )
        }
        canvas.drawPath(bust, frost)
        return bitmap
    }
}

/** Whether [this] vessel's avatar has a picture yet (otherwise Pro shows the "coming soon" bust). */
@Composable
fun Vessel.hasCrewArt(): Boolean {
    val context = LocalContext.current.applicationContext
    val avatar = crew
    return remember(avatar.id) { CrewImages.has(context, avatar) }
}

/** The name Pro shows for [this]: always its avatar's (Pro no longer shows vessels). */
fun Vessel.proName(): String = crew.name

/** Its avatar's rarity (from its tier), as Pro shows it. */
@Composable
fun Vessel.rarityLabel(): String = stringResource(crew.rarity.nameRes)


/**
 * [vessel]'s crystal avatar filled to [progress], or the "coming soon" crystal bust while the
 * avatar has no picture (never the vessel). The same parameters as [VesselFill]: [live] runs the
 * water (waves, slosh, bubbles, the phone's tilt and a haptic tap on each drink), [locked] draws a
 * dark silhouette.
 */
@Composable
fun CrewFill(
    vessel: Vessel,
    progress: Float,
    description: String?,
    modifier: Modifier = Modifier,
    bumpKey: Int = 0,
    splashStrength: Float = 1f,
    live: Boolean = true,
    locked: Boolean = false
) {
    val context = LocalContext.current.applicationContext
    val avatar = vessel.crew
    val exists = remember(avatar.id) { CrewImages.has(context, avatar) }
    val dark = MizuColors.isDark
    // No picture yet: the generic frosted bust. Locked: a frosted silhouette of the real picture.
    val bust = !exists
    BoxWithConstraints(modifier.aspectRatio(1f)) {
        val size = CrewImages.sizeFor(constraints.maxWidth)
        var bitmap by remember(avatar.id, size, bust, dark, locked) {
            mutableStateOf(
                when {
                    bust -> CrewImages.placeholder(size, dark)
                    locked -> CrewImages.cachedSilhouette(avatar.id, size, dark)
                    else -> CrewImages.cached(avatar.id, size)
                }
            )
        }
        var frosted by remember(avatar.id, bust, locked) { mutableStateOf(bust || locked) }
        LaunchedEffect(avatar.id, size, bust, dark, locked) {
            // A picture that can't be read is shown like a missing one: the frosted bust.
            if (bitmap == null) {
                val loaded = if (locked) withContext(Dispatchers.IO) { CrewImages.silhouetteNow(context, avatar.id, size, dark) }
                else CrewImages.load(context, avatar.id, size)
                if (loaded == null) frosted = true
                bitmap = loaded ?: CrewImages.placeholder(size, dark)
            }
        }
        val image = bitmap
        when {
            image != null -> {
                val art = remember(image) { image.asImageBitmap() }
                CrystalFill(avatar, art, progress, description, bumpKey, splashStrength, live, locked, frosted = frosted)
            }
            // Still loading (a few milliseconds): keep the space, so nothing jumps.
            else -> Spacer(Modifier.fillMaxSize().clearAndSetSemantics { if (description != null) contentDescription = description })
        }
    }
}

/** Greyed (saturation 0.15) and darkened (35 %): the empty crystal. */
private val EmptyGlass: ColorFilter = ColorFilter.colorMatrix(
    ColorMatrix().apply {
        setToSaturation(0.15f)
        val b = 0.35f
        timesAssign(ColorMatrix(floatArrayOf(b, 0f, 0f, 0f, 0f, 0f, b, 0f, 0f, 0f, 0f, 0f, b, 0f, 0f, 0f, 0f, 0f, 1f, 0f)))
    }
)


@Composable
internal fun CrystalFill(
    avatar: CrewAvatar,
    art: ImageBitmap,
    progress: Float,
    description: String?,
    bumpKey: Int,
    splashStrength: Float,
    live: Boolean,
    locked: Boolean,
    frosted: Boolean = false,
    shape: Boolean = false
) {
    val animate = live && !locked && !rememberReduceMotion()
    val state = if (animate) rememberFillState("crew_" + avatar.id, progress, bumpKey, splashStrength) else null
    if (state != null) TiltFeed(state.sim)
    val signature = Color(avatar.colour)
    // The frosted bust fills with the water's colour (or gold); a picture shows its own colours.
    val water = when {
        // A drawn shape or the frosted bust fills with the water's colour (or gold).
        frosted || shape -> ColorFilter.tint(MizuColors.Accent, BlendMode.SrcIn)
        else -> null
    }
    // Empty: a picture is greyed; a drawn shape is a faint silhouette; the frost stays as it is.
    val empty = when {
        shape -> ColorFilter.tint(MizuColors.Text.copy(alpha = if (MizuColors.isDark) 0.22f else 0.16f), BlendMode.SrcIn)
        frosted -> null
        else -> EmptyGlass
    }
    val silhouette = MizuColors.Line

    Box(Modifier.fillMaxSize().clearAndSetSemantics { if (description != null) contentDescription = description }) {
        // The glow behind, in the avatar's colour: stronger and wider as it fills.
        if (!locked) Spacer(
            Modifier.fillMaxSize().drawBehind {
                state?.frame?.longValue // redraw every frame while it's live
                val level = (state?.sim?.level ?: progress).coerceIn(0f, 1f)
                val r = size.minDimension * (0.34f + 0.18f * level)
                val c = Offset(size.width / 2, size.height * 0.55f)
                drawCircle(
                    Brush.radialGradient(
                        listOf(signature.copy(alpha = 0.12f + 0.43f * level), signature.copy(alpha = 0f)), c, r
                    ),
                    r, c
                )
            }
        )
        Spacer(
            Modifier
                .fillMaxSize()
                // Offscreen, so the surface line and bubbles can be clipped to the picture (SrcAtop).
                .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                .drawWithCache {
                    // The picture fitted into the square, and where its top and bottom are.
                    val scale = min(size.width / art.width, size.height / art.height)
                    val dw = (art.width * scale).roundToInt()
                    val dh = (art.height * scale).roundToInt()
                    val dst = IntSize(dw, dh)
                    val at = IntOffset(((size.width - dw) / 2).roundToInt(), ((size.height - dh) / 2).roundToInt())
                    val top = at.y.toFloat()
                    val bottom = (at.y + dh).toFloat()
                    val u = size.width / LiquidSim.WIDTH // the sim works on a 100-wide grid
                    val v = dh / LiquidSim.HEIGHT
                    val lockedFilter = ColorFilter.tint(silhouette)
                    val front = Path()
                    val back = Path()
                    val line = Path()
                    val glowLine = Stroke(5f * u, cap = StrokeCap.Round)
                    val hairline = Stroke(1.1f * u, cap = StrokeCap.Round)
                    val bubbleRing = Stroke(0.5f * u)

                    // One wave (two sines), closed down past the bottom; also its surface line.
                    fun wave(path: Path, surfaceLine: Path?, surface: Float, amp: Float, tilt: Float, k: Float, phase: Float) {
                        path.rewind()
                        surfaceLine?.rewind()
                        var x = -4f
                        var first = true
                        while (x <= LiquidSim.WIDTH + 4f) {
                            val n = x / LiquidSim.WIDTH
                            val y = surface + (sin(x * k + phase) * amp + sin(x * k * 1.9f - phase * 0.7f) * amp * 0.32f +
                                (n - 0.5f) * 2f * tilt) * u
                            if (first) {
                                path.moveTo(x * u, y)
                                surfaceLine?.moveTo(x * u, y)
                                first = false
                            } else {
                                path.lineTo(x * u, y)
                                surfaceLine?.lineTo(x * u, y)
                            }
                            x += 2f
                        }
                        path.lineTo((LiquidSim.WIDTH + 4f) * u, size.height + 4f)
                        path.lineTo(-4f * u, size.height + 4f)
                        path.close()
                    }

                    onDrawBehind {
                        state?.frame?.longValue // redraw every frame while it's live
                        if (locked) {
                            // The frosted bust is already a silhouette; a picture is tinted into one.
                            drawImage(art, dstOffset = at, dstSize = dst, colorFilter = if (frosted) null else lockedFilter, filterQuality = FilterQuality.Medium)
                            return@onDrawBehind
                        }
                        // 1. The empty crystal: the whole picture, dark and grey (the frost stays as it is).
                        drawImage(art, dstOffset = at, dstSize = dst, colorFilter = empty, filterQuality = FilterQuality.Medium)

                        val sim = state?.sim
                        val level = (sim?.level ?: progress).coerceIn(0f, 1.02f)
                        if (level <= 0.004f) return@onDrawBehind
                        val surface = bottom - level * (bottom - top)
                        // A still picture keeps a gentle wave, so the edge still reads as water.
                        val amp = sim?.waveAmp ?: 0.9f
                        val tilt = sim?.tilt ?: 0f
                        val t = sim?.time ?: 0f

                        // 2. The water: a slower, fainter back wave, then the front one in full colour.
                        wave(back, null, surface - 1.2f * u, amp * 1.1f, tilt * 0.6f, 0.11f, -t * 1.5f + 1.9f)
                        clipPath(back) { drawImage(art, dstOffset = at, dstSize = dst, alpha = 0.55f, colorFilter = water, filterQuality = FilterQuality.Medium) }
                        wave(front, line, surface, amp, tilt, 0.14f, t * 2.6f)
                        clipPath(front) { drawImage(art, dstOffset = at, dstSize = dst, colorFilter = water, filterQuality = FilterQuality.Medium) }

                        // 3. Bubbles rising through the water, inside the picture only.
                        if (sim != null) for (i in 0 until LiquidSim.BUBBLES) {
                            val by = top + sim.bubbleY[i] * v
                            if (by < surface + 2f * u || by > bottom) continue
                            drawCircle(
                                Color.White.copy(alpha = 0.55f), sim.bubbleR[i] * u, Offset(sim.bubbleX[i] * u, by),
                                style = bubbleRing, blendMode = BlendMode.SrcAtop
                            )
                        }

                        // 4. The thin bright line where light catches the surface, with a soft glow.
                        if (level < 1f) {
                            drawPath(line, signature.copy(alpha = 0.45f), style = glowLine, blendMode = BlendMode.SrcAtop)
                            drawPath(line, Color.White.copy(alpha = 0.9f), style = hairline, blendMode = BlendMode.SrcAtop)
                        }
                    }
                }
        )
    }
}
