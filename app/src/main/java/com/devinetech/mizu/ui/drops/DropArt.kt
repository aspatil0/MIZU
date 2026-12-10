package com.devinetech.mizu.ui.drops

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import com.devinetech.mizu.data.DropLegend
import com.devinetech.mizu.data.DropRarity
import com.devinetech.mizu.ui.fill.CausticShader
import com.devinetech.mizu.ui.focus.CrewImages
import com.devinetech.mizu.ui.focus.rememberReduceMotion
import com.devinetech.mizu.ui.theme.MizuColors
import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/*
 * The glass water drop every Drop Legend fills, drawn in code and the same for all 60. Its picture
 * (drop_<id>.webp, already in the drop's shape) is clipped inside. Above the water the legend is
 * dark and frosted; below it, it's in full colour with a glow, a two-layer wave, bubbles and light
 * caustics (Android 13+). The rim shows the rarity; Mythic's shifts through the colours.
 */

/** The drop is this wide for each 1 high (tools/art/convert_images.py DROP_ASPECT). */
const val DROP_ASPECT = 288f / 393f

/** The space under the drop for its reflection, as a share of the drop's height. */
private const val REFLECTION = 0.1f

/** What a LegendDrop needs around it: the drop and its reflection. Use with Modifier.aspectRatio. */
const val DROP_BOX_ASPECT = DROP_ASPECT / (1f + REFLECTION)

/** The drop's outline in [r]: a pointed tip, curved sides and a round bottom. Reuses [path]. */
internal fun dropPath(r: Rect, path: Path = Path()): Path {
    val w = r.width
    val h = r.height
    val rad = w / 2
    val cx = r.left + w / 2
    val cy = r.top + h - rad
    path.reset()
    path.moveTo(cx, r.top)
    path.cubicTo(cx - w * 0.10f, r.top + h * 0.16f, r.left, cy - rad * 0.95f, r.left, cy)
    path.arcTo(Rect(r.left, cy - rad, r.right, cy + rad), 180f, -180f, false)
    path.cubicTo(r.right, cy - rad * 0.95f, cx + w * 0.10f, r.top + h * 0.16f, cx, r.top)
    path.close()
    return path
}

/** Where the drop sits in a box of [size]: as big as fits, centred, with room for the reflection below. */
internal fun dropRect(size: Size): Rect {
    var h = size.height / (1f + REFLECTION)
    var w = h * DROP_ASPECT
    if (w > size.width) {
        w = size.width
        h = w / DROP_ASPECT
    }
    val left = (size.width - w) / 2
    val top = (size.height - h * (1f + REFLECTION)) / 2
    return Rect(left, top, left + w, top + h)
}

/** Each rarity's rim. Mythic's is animated through [MythicHues]. */
fun DropRarity.rim(): Color = when (this) {
    DropRarity.COMMON -> Color(0xFFE6F2FF)
    DropRarity.RARE -> Color(0xFF4C9BFF)
    DropRarity.ADVANCED -> Color(0xFFA779FF)
    DropRarity.ELITE -> Color(0xFF8FE3E0)
    DropRarity.LEGENDARY -> Color(0xFFFFC94D)
    DropRarity.MYTHIC -> Color(0xFFFFB3F0)
}

internal val MythicHues = listOf(
    Color(0xFF7CF5FF), Color(0xFFB79CFF), Color(0xFFFF9EDB), Color(0xFFFFE08A), Color(0xFF8CFFC1), Color(0xFF7CF5FF)
)

/** The iridescent colour at [t] (0 to 1, looping). */
internal fun mythicHue(t: Float): Color {
    val x = ((t % 1f) + 1f) % 1f * (MythicHues.size - 1)
    val i = x.toInt().coerceAtMost(MythicHues.size - 2)
    return lerp(MythicHues[i], MythicHues[i + 1], x - i)
}

/** The legend's signature colour. */
val DropLegend.signature: Color get() = Color(colour)

/** Dark and greyed, as above the water: [brightness] of the full colour, at 15 % saturation. */
internal fun veil(brightness: Float): ColorFilter = ColorFilter.colorMatrix(
    ColorMatrix().apply {
        setToSaturation(0.15f)
        val b = brightness
        timesAssign(ColorMatrix(floatArrayOf(b, 0f, 0f, 0f, 0f, 0f, b, 0f, 0f, 0f, 0f, 0f, b, 0f, 0f, 0f, 0f, 0f, 1f, 0f)))
    }
)

private val AboveWater = veil(0.35f)
// Locked: dark and frosted, but bright enough (45 %) that the character's shape shows, not a black blob.
private val Hidden = veil(0.45f)

/**
 * The pictures: drop_<id>.webp for big drops, drop_<id>_256.webp for tiles. Found by name, so a new
 * picture needs no code (res/raw/keep.xml keeps them). Cached; a missing one is null.
 */
object DropImages {
    private val ids = java.util.concurrent.ConcurrentHashMap<String, Int>()
    private val cache = object : LruCache<String, ImageBitmap>((Runtime.getRuntime().maxMemory() / 12).toInt()) {
        override fun sizeOf(key: String, value: ImageBitmap) = value.width * value.height * 4
    }

    @SuppressLint("DiscouragedApi")
    private fun resource(context: Context, name: String): Int =
        ids.getOrPut(name) { context.resources.getIdentifier(name, "drawable", context.packageName) }

    private fun name(legend: DropLegend, small: Boolean) = if (small) "drop_${legend.id}_256" else "drop_${legend.id}"

    fun has(context: Context, legend: DropLegend): Boolean = resource(context, name(legend, false)) != 0

    fun cached(legend: DropLegend, small: Boolean): ImageBitmap? = cache.get(name(legend, small))

    /** The picture, or null if there's none or it can't be read. */
    fun loadNow(context: Context, legend: DropLegend, small: Boolean): ImageBitmap? {
        val key = name(legend, small)
        cache.get(key)?.let { return it }
        val id = resource(context, key).takeIf { it != 0 } ?: if (small) resource(context, name(legend, false)) else 0
        if (id == 0) return null
        return runCatching { BitmapFactory.decodeResource(context.resources, id)?.asImageBitmap() }.getOrNull()
            ?.also { cache.put(key, it) }
    }
}

/** The picture for [legend], loaded off the main thread the first time. Null while loading or if there's none. */
@Composable
fun rememberDropImage(legend: DropLegend, small: Boolean): ImageBitmap? {
    val context = LocalContext.current.applicationContext
    var image by remember(legend.id, small) { mutableStateOf(DropImages.cached(legend, small)) }
    LaunchedEffect(legend.id, small) {
        if (image == null) image = withContext(Dispatchers.IO) { DropImages.loadNow(context, legend, small) }
    }
    return image
}

/** The frosted bust shown in a drop without a picture. */
@Composable
private fun rememberBust(): ImageBitmap {
    val dark = MizuColors.isDark
    return remember(dark) { CrewImages.placeholder(256, dark = true).asImageBitmap() }
}

/**
 * One legend in its glass drop, [level] full (0 to 1). [hidden] draws a locked one: only a dim
 * shape behind frosted glass. [live] runs the water (waves, bubbles, caustics and a slosh each time
 * [bumpKey] changes); off, it's a still picture (tiles, cards). [grow] makes the drop swell a little
 * as it fills. [rim] overrides the rarity rim (the gold frame after a Legendary unlock).
 */
@Composable
fun LegendDrop(
    legend: DropLegend,
    level: Float,
    description: String?,
    modifier: Modifier = Modifier,
    hidden: Boolean = false,
    live: Boolean = true,
    small: Boolean = false,
    bumpKey: Int = 0,
    grow: Boolean = false,
    rim: Color? = null,
    shimmer: Boolean = legend.rarity == com.devinetech.mizu.data.DropRarity.MYTHIC,
    /** Off while the glass is shattered (a Legendary unlock): no inner shadow or shine, just the legend. */
    glass: Boolean = true
) {
    val still = rememberReduceMotion() || !live
    val image = rememberDropImage(legend, small)
    val bust = rememberBust()
    val shown by animateFloatAsState(
        level.coerceIn(0f, 1f), if (still) tween(0) else spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessVeryLow),
        label = "dropLevel"
    )
    val clock: State<Float>? = if (still && !shimmer) null else rememberInfiniteTransition(label = "drop").animateFloat(
        0f, 600f, infiniteRepeatable(tween(600_000, easing = LinearEasing)), label = "dropTime"
    )
    // Each drink sloshes the water, then it settles.
    val slosh = remember { Animatable(0f) }
    var lastBump by remember { mutableStateOf(bumpKey) }
    LaunchedEffect(bumpKey) {
        if (bumpKey != lastBump && !still) {
            slosh.snapTo(1f)
            slosh.animateTo(0f, tween(1600))
        }
        lastBump = bumpKey
    }
    val sig = legend.signature
    val rimColour = rim ?: legend.rarity.rim()
    val dark = MizuColors.isDark
    val painter = remember { DropPainter() }

    androidx.compose.foundation.layout.Spacer(
        modifier
            .aspectRatio(DROP_BOX_ASPECT)
            .clearAndSetSemantics { if (description != null) contentDescription = description }
            .drawWithCache {
                val box = dropRect(size)
                val caustic = if (still) null else CausticShader.create(box.width, box.height)
                // Android 13+: the legend wobbles a little below the water line.
                val refraction = if (still || hidden) null else dropRefraction(image)
                onDrawBehind {
                    val t = clock?.value ?: 0f
                    val l = shown
                    val scale = if (grow) 0.9f + 0.1f * l else 1f
                    val r = box.scaled(scale)
                    with(painter) {
                        drawDrop(
                            r, image, bust, sig, rimColour, l, hidden, if (still) 0f else t, slosh.value, dark,
                            mythic = shimmer, caustic = caustic, water = !still || l in 0.001f..0.999f, rimT = t,
                            refraction = refraction, glass = glass
                        )
                    }
                }
            }
    )
}

/** [this] scaled about its bottom middle (the drop swells upwards as it fills). */
internal fun Rect.scaled(s: Float): Rect {
    if (s == 1f) return this
    val w = width * s
    val h = height * s
    val cx = center.x
    return Rect(cx - w / 2, bottom - h, cx + w / 2, bottom)
}

/**
 * Draws drops. Keep one per composable: it reuses its Paths, so drawing allocates nothing.
 */
internal class DropPainter {
    private val outline = Path()
    private val wave = Path()
    private val line = Path()
    private val bubble = Stroke(1.2f)
    private var glowBrush: Brush? = null
    private var glowFor: Pair<Rect, Color>? = null

    private fun glowCentre(r: Rect) = Offset(r.center.x, r.top + r.height * 0.6f)

    /** The glow behind the drop, made once for each size and colour. */
    private fun glow(r: Rect, sig: Color): Brush {
        val key = r to sig
        glowBrush?.takeIf { glowFor == key }?.let { return it }
        return Brush.radialGradient(
            0f to sig.copy(alpha = 0.45f), 0.55f to sig.copy(alpha = 0.18f), 1f to sig.copy(alpha = 0f),
            center = glowCentre(r), radius = r.width * 0.5f
        ).also {
            glowBrush = it
            glowFor = key
        }
    }

    /**
     * One drop in [r] at [level]. [t] is seconds (0 at rest); [slosh] 0 to 1 after a drink.
     * [water] draws the moving surface (off when full and still, so a finished picture is clean).
     */
    fun DrawScope.drawDrop(
        r: Rect, image: ImageBitmap?, bust: ImageBitmap, sig: Color, rim: Color, level: Float, hidden: Boolean,
        t: Float, slosh: Float, dark: Boolean, mythic: Boolean = false, caustic: CausticShader? = null, water: Boolean = true,
        rimT: Float = t, refraction: DropRefraction? = null, glass: Boolean = true
    ) {
        val path = dropPath(r, outline)
        val lit = if (hidden) 0f else level
        val waterY = r.bottom - r.height * lit

        // The reflection on the ground, and a glow in the legend's colour that grows with the water.
        val floor = r.bottom + r.height * 0.02f
        drawOval(sig.copy(alpha = 0.16f + 0.18f * lit), Offset(r.left + r.width * 0.12f, floor), Size(r.width * 0.76f, r.height * 0.07f))
        drawOval(Color.White.copy(alpha = 0.08f), Offset(r.left + r.width * 0.25f, floor + r.height * 0.015f), Size(r.width * 0.5f, r.height * 0.035f))
        // A soft glow, fading out within the drop's own width so it never shows a hard edge.
        if (lit > 0f) drawCircle(glow(r, sig), r.width * 0.5f, glowCentre(r), alpha = 0.35f + 0.5f * lit)

        clipPath(path) {
            // The drop's own depth, behind everything.
            drawRect(Brush.verticalGradient(listOf(Color(0xFF0B1A2A), lerp(Color(0xFF0B1A2A), sig, 0.35f)), r.top, r.bottom), r.topLeft, r.size)
            // The picture is a little bigger than the drop, so its own painted glass stays outside.
            val g = r.width * 0.05f
            val dst = IntOffset((r.left - g).roundToInt(), (r.top - g * 1.3f).roundToInt())
            val dstSize = IntSize((r.width + 2 * g).roundToInt(), (r.height + 2 * g * 1.3f).roundToInt())
            val art = image ?: bust
            val artSize = IntSize(art.width, art.height)
            fun picture(filter: ColorFilter?) {
                if (image != null) drawImage(art, IntOffset.Zero, artSize, dst, dstSize, colorFilter = filter)
                else {
                    // No picture yet: the frosted bust, centred in the upper part.
                    val s = (r.width * 0.86f).roundToInt()
                    drawImage(
                        art, IntOffset.Zero, artSize,
                        IntOffset((r.center.x - s / 2f).roundToInt(), (r.top + r.height * 0.28f).roundToInt()), IntSize(s, s),
                        colorFilter = filter ?: ColorFilter.tint(lerp(Color.White, sig, 0.45f), BlendMode.Modulate)
                    )
                }
            }
            picture(if (hidden) Hidden else AboveWater)
            if (lit > 0f) clipRect(top = waterY) {
                if (refraction != null && image != null && t > 0f && lit < 0.999f) {
                    refraction.update(
                        dst.x.toFloat(), dst.y.toFloat(), dstSize.width.toFloat(), dstSize.height.toFloat(),
                        image.width, image.height, t, r.width * (0.005f + 0.01f * slosh)
                    )
                    drawRect(refraction.brush, r.topLeft, r.size)
                } else picture(null)
                drawRect(sig.copy(alpha = 0.12f), r.topLeft, r.size, blendMode = BlendMode.Screen)
            }
            // Frost above the water: a pale haze, thicker at the top.
            if (lit < 1f) drawRect(
                Brush.verticalGradient(
                    listOf(Color.White.copy(alpha = if (dark) 0.10f else 0.16f), Color.White.copy(alpha = 0.04f)), r.top, waterY
                ),
                Offset(r.left, r.top), Size(r.width, (waterY - r.top).coerceAtLeast(0f))
            )
            if (water && lit > 0.001f && lit < 0.999f) {
                // Two waves: a slow deep one, then the bright surface; a drink makes them slosh.
                val amp = r.height * (0.012f + 0.03f * slosh)
                val tilt = sin(t * 3.1f) * slosh * r.height * 0.04f
                surface(r, waterY, amp * 0.8f, tilt * 0.6f, t * 1.3f + 1.7f)
                drawPath(wave, sig.copy(alpha = 0.18f))
                surface(r, waterY, amp, tilt, t * 2f)
                drawPath(wave, Color(0xFF9EE7FF).copy(alpha = 0.16f))
                drawPath(line, Color.White.copy(alpha = 0.55f), style = Stroke(width = r.width * 0.012f, cap = StrokeCap.Round))
            }
            if (water && lit > 0.02f && t > 0f) {
                // Bubbles rising through the water, and light moving on it.
                for (i in 0 until 9) {
                    val speed = 0.06f + 0.05f * hash(i, 1)
                    val p = (t * speed + hash(i, 2)) % 1f
                    val by = r.bottom - p * (r.bottom - waterY)
                    if (by < waterY + r.height * 0.02f) continue
                    val bx = r.left + r.width * (0.2f + 0.6f * hash(i, 3)) + sin(t * 1.7f + i) * r.width * 0.02f
                    drawCircle(Color.White.copy(alpha = 0.45f), r.width * (0.012f + 0.012f * hash(i, 4)), Offset(bx, by), style = bubble)
                }
                caustic?.let { c ->
                    c.update(t)
                    clipRect(top = waterY) { drawRect(c.brush, r.topLeft, r.size) }
                }
            }
            // A soft inner shadow along the glass.
            if (glass) drawPath(path, Color.Black.copy(alpha = 0.28f), style = Stroke(width = r.width * 0.07f))
        }

        // The rim, in the rarity's colour (Mythic shifts through the colours), and the shine.
        val rimColour = if (mythic) mythicHue(rimT / 6f) else rim
        // 90 % of the rim's own opacity: a clear rim (a shattered drop) stays clear, never black.
        drawPath(path, rimColour.copy(alpha = 0.9f * rimColour.alpha), style = Stroke(width = (r.width * 0.014f).coerceAtLeast(1.5f)))
        if (mythic) drawPath(path, mythicHue(rimT / 6f + 0.4f).copy(alpha = 0.45f), style = Stroke(width = (r.width * 0.03f).coerceAtLeast(2f)))
        if (!glass) return
        wave.reset()
        wave.moveTo(r.left + r.width * 0.17f, r.top + r.height * 0.62f)
        wave.quadraticTo(r.left + r.width * 0.14f, r.top + r.height * 0.42f, r.left + r.width * 0.34f, r.top + r.height * 0.24f)
        drawPath(wave, Color.White.copy(alpha = 0.55f), style = Stroke(width = (r.width * 0.025f).coerceAtLeast(2f), cap = StrokeCap.Round))
        drawCircle(Color.White.copy(alpha = 0.7f), (r.width * 0.018f).coerceAtLeast(1.5f), Offset(r.left + r.width * 0.36f, r.top + r.height * 0.19f))
    }

    /** The water's surface across the drop at [y]: the line in [line], and the water under it in [wave]. */
    private fun surface(r: Rect, y: Float, amp: Float, tilt: Float, phase: Float) {
        wave.reset()
        line.reset()
        val steps = 18
        for (i in 0..steps) {
            val f = i / steps.toFloat()
            val x = r.left + r.width * f
            val yy = y + sin(f * 2f * PI.toFloat() * 1.3f + phase) * amp + (f - 0.5f) * tilt
            if (i == 0) {
                wave.moveTo(x, yy)
                line.moveTo(x, yy)
            } else {
                wave.lineTo(x, yy)
                line.lineTo(x, yy)
            }
        }
        wave.lineTo(r.right, r.bottom)
        wave.lineTo(r.left, r.bottom)
        wave.close()
    }
}

/** A number from 0 to 1, always the same for the same inputs. */
internal fun hash(a: Int, b: Int, c: Int = 0): Float {
    var h = a * 374761393 + b * 668265263 + c * 1442695041
    h = (h xor (h ushr 13)) * 1274126177
    h = h xor (h ushr 16)
    return (h and 0xFFFF) / 65535f
}
