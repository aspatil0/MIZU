package com.devinetech.mizu.ui.focus

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RectF
import android.util.LruCache
import com.devinetech.mizu.data.FillKind
import com.devinetech.mizu.ui.characters.trimTransparent

/*
 * The fills drawn in code for Pro's Today: a sword, an aquarium, a tree, a cat, a dog and a human
 * figure. Plain, friendly silhouettes on a 1 x 1 square (scaled to the size asked for), so the
 * water engine can fill them like a picture: only their outline matters, as it's the mask. The
 * aquarium's fish are cut out, so they show as shapes in the water. Original, generic shapes.
 */
internal object ShapeFills {
    private val cache = object : LruCache<String, Bitmap>(12) {}

    /** [kind]'s silhouette at [size] pixels, trimmed to its edges (so the water starts at its foot). */
    fun bitmap(kind: FillKind, size: Int): Bitmap? {
        val key = "${kind.name}@$size"
        cache.get(key)?.let { return it }
        val drawn = draw(kind, size) ?: return null
        return (trimTransparent(drawn) ?: drawn).also { cache.put(key, it) }
    }

    private fun draw(kind: FillKind, size: Int): Bitmap? {
        val s = size.toFloat()
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(bitmap)
        val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = android.graphics.Color.WHITE }
        val line = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.WHITE
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }
        val cut = Paint(Paint.ANTI_ALIAS_FLAG).apply { xfermode = PorterDuffXfermode(PorterDuff.Mode.CLEAR) }
        fun r(l: Float, t: Float, rt: Float, b: Float) = RectF(l * s, t * s, rt * s, b * s)
        when (kind) {
            FillKind.SWORD -> {
                // A gently curved blade with a round guard and a wrapped grip.
                val blade = Path().apply {
                    moveTo(0.53f * s, 0.04f * s)
                    cubicTo(0.58f * s, 0.20f * s, 0.57f * s, 0.45f * s, 0.545f * s, 0.66f * s)
                    lineTo(0.465f * s, 0.66f * s)
                    cubicTo(0.49f * s, 0.45f * s, 0.50f * s, 0.22f * s, 0.53f * s, 0.04f * s)
                    close()
                }
                c.drawPath(blade, fill)
                c.drawOval(r(0.38f, 0.655f, 0.62f, 0.705f), fill)
                c.drawRoundRect(r(0.465f, 0.70f, 0.535f, 0.93f), 0.02f * s, 0.02f * s, fill)
                c.drawCircle(0.5f * s, 0.94f * s, 0.035f * s, fill)
            }
            FillKind.AQUARIUM -> {
                c.drawRoundRect(r(0.12f, 0.24f, 0.88f, 0.84f), 0.06f * s, 0.06f * s, fill)
                c.drawRoundRect(r(0.10f, 0.20f, 0.90f, 0.25f), 0.02f * s, 0.02f * s, fill)
                c.drawRoundRect(r(0.20f, 0.84f, 0.80f, 0.90f), 0.02f * s, 0.02f * s, fill)
                // Two fish and a few bubbles, cut out so they show in the water.
                fun fish(cx: Float, cy: Float, w: Float, h: Float, left: Boolean) {
                    c.drawOval(r(cx - w, cy - h, cx + w, cy + h), cut)
                    val tail = Path().apply {
                        val tx = if (left) cx + w * 0.85f else cx - w * 0.85f
                        val tip = if (left) cx + w * 1.6f else cx - w * 1.6f
                        moveTo(tx * s, cy * s)
                        lineTo(tip * s, (cy - h * 0.9f) * s)
                        lineTo(tip * s, (cy + h * 0.9f) * s)
                        close()
                    }
                    c.drawPath(tail, cut)
                }
                fish(0.40f, 0.60f, 0.11f, 0.06f, left = true)
                fish(0.64f, 0.42f, 0.075f, 0.042f, left = false)
                c.drawCircle(0.30f * s, 0.40f * s, 0.018f * s, cut)
                c.drawCircle(0.34f * s, 0.33f * s, 0.012f * s, cut)
                // Weed at the bottom, cut out too.
                line.strokeWidth = 0.022f * s
                line.xfermode = PorterDuffXfermode(PorterDuff.Mode.CLEAR)
                c.drawPath(Path().apply {
                    moveTo(0.76f * s, 0.82f * s)
                    cubicTo(0.72f * s, 0.74f * s, 0.80f * s, 0.68f * s, 0.75f * s, 0.58f * s)
                }, line)
                line.xfermode = null
            }
            FillKind.TREE -> {
                c.drawRoundRect(r(0.455f, 0.58f, 0.545f, 0.92f), 0.02f * s, 0.02f * s, fill)
                c.drawCircle(0.50f * s, 0.30f * s, 0.21f * s, fill)
                c.drawCircle(0.33f * s, 0.44f * s, 0.16f * s, fill)
                c.drawCircle(0.67f * s, 0.44f * s, 0.16f * s, fill)
                c.drawCircle(0.50f * s, 0.50f * s, 0.17f * s, fill)
                c.drawOval(r(0.30f, 0.90f, 0.70f, 0.95f), fill)
            }
            FillKind.CAT -> {
                // Sitting, facing you: pointed ears and a curled tail.
                c.drawOval(r(0.29f, 0.46f, 0.71f, 0.95f), fill)
                c.drawCircle(0.50f * s, 0.34f * s, 0.16f * s, fill)
                c.drawPath(Path().apply {
                    moveTo(0.35f * s, 0.30f * s); lineTo(0.37f * s, 0.10f * s); lineTo(0.48f * s, 0.21f * s); close()
                    moveTo(0.65f * s, 0.30f * s); lineTo(0.63f * s, 0.10f * s); lineTo(0.52f * s, 0.21f * s); close()
                }, fill)
                line.strokeWidth = 0.055f * s
                c.drawPath(Path().apply {
                    moveTo(0.66f * s, 0.90f * s)
                    cubicTo(0.86f * s, 0.92f * s, 0.92f * s, 0.74f * s, 0.84f * s, 0.62f * s)
                }, line)
            }
            FillKind.DOG -> {
                // Sitting, facing you: floppy ears, a snout and two front legs.
                c.drawOval(r(0.30f, 0.48f, 0.70f, 0.90f), fill)
                c.drawRoundRect(r(0.38f, 0.70f, 0.47f, 0.96f), 0.04f * s, 0.04f * s, fill)
                c.drawRoundRect(r(0.53f, 0.70f, 0.62f, 0.96f), 0.04f * s, 0.04f * s, fill)
                c.drawCircle(0.50f * s, 0.32f * s, 0.155f * s, fill)
                c.drawOval(r(0.41f, 0.36f, 0.59f, 0.50f), fill)
                c.save(); c.rotate(18f, 0.34f * s, 0.30f * s)
                c.drawOval(r(0.27f, 0.20f, 0.39f, 0.48f), fill); c.restore()
                c.save(); c.rotate(-18f, 0.66f * s, 0.30f * s)
                c.drawOval(r(0.61f, 0.20f, 0.73f, 0.48f), fill); c.restore()
                line.strokeWidth = 0.045f * s
                c.drawPath(Path().apply {
                    moveTo(0.68f * s, 0.80f * s)
                    quadTo(0.84f * s, 0.76f * s, 0.86f * s, 0.62f * s)
                }, line)
            }
            FillKind.BODY -> {
                // A plain standing figure, arms at its sides.
                c.drawCircle(0.50f * s, 0.12f * s, 0.075f * s, fill)
                c.drawRoundRect(r(0.47f, 0.18f, 0.53f, 0.24f), 0.01f * s, 0.01f * s, fill)
                c.drawRoundRect(r(0.37f, 0.23f, 0.63f, 0.57f), 0.07f * s, 0.07f * s, fill)
                c.drawRoundRect(r(0.28f, 0.25f, 0.355f, 0.56f), 0.035f * s, 0.035f * s, fill)
                c.drawRoundRect(r(0.645f, 0.25f, 0.72f, 0.56f), 0.035f * s, 0.035f * s, fill)
                c.drawRoundRect(r(0.395f, 0.53f, 0.49f, 0.96f), 0.04f * s, 0.04f * s, fill)
                c.drawRoundRect(r(0.51f, 0.53f, 0.605f, 0.96f), 0.04f * s, 0.04f * s, fill)
            }
            FillKind.AVATAR, FillKind.PICTURE, FillKind.VESSEL -> return null
        }
        return bitmap
    }
}
