package com.devinetech.mizu.ui.characters

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.InputStream
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Optional picture art, such as soft 3D renders. If `res/drawable-nodpi/char_<id>.webp` (or
 * .png) exists, it replaces that buddy's vector drawing. No code has to change.
 *
 * The vectors are called `buddy_<id>.xml`. They can't share a name with the pictures: Android
 * would then choose between the two by screen density, so some phones would get the wrong one,
 * and the vector loader would crash on a picture.
 */
object BuddyImages {

    /** The sizes pictures are loaded at, in pixels along the longer side. */
    private val SIZES = intArrayOf(256, 512, 1024)
    val LARGEST = SIZES.last()

    private val resources = ConcurrentHashMap<String, Int>()

    private val cache = object : LruCache<String, Bitmap>((Runtime.getRuntime().maxMemory() / 8).toInt()) {
        override fun sizeOf(key: String, value: Bitmap) = value.allocationByteCount
    }

    /** The picture for a buddy, or 0 if there isn't one. */
    // Looked up by name on purpose, so adding a picture needs no code. res/raw/keep.xml stops
    // resource shrinking from removing pictures that no code mentions.
    @SuppressLint("DiscouragedApi")
    fun resourceFor(context: Context, id: String): Int = resources.getOrPut(id) {
        context.resources.getIdentifier("char_$id", "drawable", context.packageName)
    }

    /** The smallest loading size that still looks sharp at [px] pixels. */
    fun sizeFor(px: Int): Int = SIZES.firstOrNull { it >= px } ?: LARGEST

    fun cached(id: String, size: Int): Bitmap? = cache.get("$id@$size")

    /** Loads a picture at about [size] pixels. Null if there isn't one or it can't be read. */
    suspend fun load(context: Context, id: String, size: Int): Bitmap? =
        cached(id, size) ?: withContext(Dispatchers.IO) { loadNow(context, id, size) }

    /** Like [load], for code that's already off the main thread. */
    fun loadNow(context: Context, id: String, size: Int): Bitmap? {
        cached(id, size)?.let { return it }
        val resource = resourceFor(context, id)
        if (resource == 0) return null
        return decodeTrimmed(size) { context.resources.openRawResource(resource) }
            ?.also { cache.put("$id@$size", it) }
    }
}

/**
 * Decodes a picture close to [size] pixels, then trims its transparent edges. AI tools often
 * leave empty space around a character, which would make it small and put the water line in
 * the wrong place. Returns null for a broken or fully transparent picture.
 */
internal fun decodeTrimmed(size: Int, open: () -> InputStream): Bitmap? = runCatching {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    open().use { BitmapFactory.decodeStream(it, null, bounds) }
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@runCatching null

    val options = BitmapFactory.Options().apply {
        inSampleSize = 1
        inScaled = false
        inPreferredConfig = Bitmap.Config.ARGB_8888
        // Halve it while it stays at least as big as needed.
        while (max(bounds.outWidth, bounds.outHeight) / (inSampleSize * 2) >= size) inSampleSize *= 2
    }
    open().use { BitmapFactory.decodeStream(it, null, options) }?.let(::trimTransparent)
}.getOrNull()

/** Pixels fainter than this are ignored, such as soft shadows and stray specks at the edges. */
private const val VISIBLE_ALPHA = 24

internal fun trimTransparent(source: Bitmap): Bitmap? {
    val w = source.width
    val h = source.height
    var left = w
    var top = h
    var right = -1
    var bottom = -1
    val row = IntArray(w)
    for (y in 0 until h) {
        source.getPixels(row, 0, w, 0, y, w, 1)
        for (x in 0 until w) {
            if (row[x] ushr 24 >= VISIBLE_ALPHA) {
                left = min(left, x)
                right = max(right, x)
                top = min(top, y)
                bottom = y
            }
        }
    }
    if (right < 0) return null
    if (left == 0 && top == 0 && right == w - 1 && bottom == h - 1) return source
    return Bitmap.createBitmap(source, left, top, right - left + 1, bottom - top + 1)
}

/**
 * Where a [w] × [h] picture goes in a buddy's 100 × 120 box, in that box's units: as big as
 * fits inside a small margin, centred, and standing on the same ground line as the vectors.
 */
internal class ArtFit(w: Int, h: Int) {
    private val scale = min((100f - 2 * MARGIN) / w, (GROUND - MARGIN) / h)
    val width = w * scale
    val height = h * scale
    val left = (100f - width) / 2f
    val top = GROUND - height

    private companion object {
        const val MARGIN = 2f
        const val GROUND = 117f
    }
}

/** Draws a trimmed picture in a buddy's 100 × 120 box. */
internal class PicturePainter(val bitmap: Bitmap) : Painter() {
    private val image = bitmap.asImageBitmap()
    private val fit = ArtFit(bitmap.width, bitmap.height)
    private var alpha = 1f
    private var filter: ColorFilter? = null

    override val intrinsicSize = Size(100f, 120f)

    override fun applyAlpha(alpha: Float): Boolean {
        this.alpha = alpha
        return true
    }

    override fun applyColorFilter(colorFilter: ColorFilter?): Boolean {
        filter = colorFilter
        return true
    }

    override fun DrawScope.onDraw() {
        val u = min(size.width / 100f, size.height / 120f)
        val x = (size.width - 100f * u) / 2f
        val y = (size.height - 120f * u) / 2f
        drawImage(
            image,
            dstOffset = IntOffset((x + fit.left * u).roundToInt(), (y + fit.top * u).roundToInt()),
            dstSize = IntSize((fit.width * u).roundToInt(), (fit.height * u).roundToInt()),
            alpha = alpha,
            colorFilter = filter,
            filterQuality = FilterQuality.Medium // stays smooth when it's drawn much smaller
        )
    }
}

/** Draws nothing. Used while a picture loads, so the vector doesn't flash up first. */
private object BlankPainter : Painter() {
    override val intrinsicSize = Size(100f, 120f)
    override fun applyColorFilter(colorFilter: ColorFilter?) = true
    override fun applyAlpha(alpha: Float) = true
    override fun DrawScope.onDraw() = Unit
}

@Stable
internal sealed interface PictureState {
    /** There's no picture, or it can't be read, so use the vector. */
    data object None : PictureState
    class Ready(val painter: Painter) : PictureState
}

/** [px] is the size it's shown at, in pixels. */
@Composable
internal fun rememberPicture(id: String, px: Int): PictureState {
    val context = LocalContext.current.applicationContext
    val exists = remember(id) { BuddyImages.resourceFor(context, id) != 0 }
    if (!exists) return PictureState.None

    val size = BuddyImages.sizeFor(px)
    var state by remember(id) {
        val ready = BuddyImages.cached(id, size)?.let { PictureState.Ready(PicturePainter(it)) }
        mutableStateOf<PictureState>(ready ?: PictureState.Ready(BlankPainter))
    }
    LaunchedEffect(id, size) {
        val bitmap = BuddyImages.load(context, id, size)
        val shown = ((state as? PictureState.Ready)?.painter as? PicturePainter)?.bitmap
        when {
            bitmap == null -> state = PictureState.None
            bitmap !== shown -> state = PictureState.Ready(PicturePainter(bitmap))
        }
    }
    return state
}
