package com.devinetech.mizu.ui.badges

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.text.TextUtils
import androidx.compose.ui.graphics.toArgb
import androidx.core.content.res.ResourcesCompat
import com.devinetech.mizu.R
import com.devinetech.mizu.data.BadgeDef
import com.devinetech.mizu.data.BadgeTier
import com.devinetech.mizu.ui.components.drawMedallion
import com.devinetech.mizu.ui.components.tierColours
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import kotlin.math.cos
import kotlin.math.sin

/**
 * The 1080 × 1920 picture people share: a gradient, the medallion, the badge's name, tag and tier,
 * the date, Mizu celebrating, and the app's name. Drawn straight onto a bitmap, so what's shared is
 * exactly what the tests render.
 *
 * Only ever the badge and, if the person leaves it on, their first name: never weight, body
 * details, email or water totals (a water badge's own tag is the only number about water).
 */
object BadgeCard {
    const val WIDTH = 1080
    const val HEIGHT = 1920

    fun render(context: Context, def: BadgeDef, earned: LocalDate?, name: String?): Bitmap {
        val bitmap = Bitmap.createBitmap(WIDTH, HEIGHT, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val fonts = Fonts(context)
        val metal = tierColours(def.tier).map { it.toArgb() }
        background(canvas, metal)

        // The heading: whose badge it is, if they want their name on it.
        val heading = name?.let { context.getString(R.string.badge_card_by, it) } ?: context.getString(R.string.badge_card_heading)
        var y = 170f
        y += text(canvas, heading, fonts.body(52f, bold = true, colour = metal[2]), y, maxLines = 2) + 20f

        // The medallion, over rays in the tier's colour.
        val size = 640f
        val top = y
        rays(canvas, WIDTH / 2f, top + size * 0.44f, size * 0.75f, metal[2], if (def.tier == BadgeTier.LEGENDARY) 18 else 12)
        drawMedallion(context, canvas, def, (WIDTH - size) / 2, top, size)
        y = top + size * 0.44f + size * 0.36f * 1.62f + 40f

        y += text(canvas, def.name, fonts.heading(96f), y, maxLines = 2) + 16f
        y += text(canvas, def.tag, fonts.body(48f, colour = 0xFFDCE6F5.toInt()), y, maxLines = 3) + 36f

        // "Gold · Earned on 3 March 2026" in a pill.
        val tier = context.getString(tierName(def.tier))
        val date = earned?.let { context.getString(R.string.badge_card_earned_on, it.format(dateFormat(context))) }
        pill(canvas, listOfNotNull(tier, date).joinToString(" · "), fonts.body(40f, bold = true, colour = 0xFF1B1405.toInt()), metal[2], y)

        mizuAndFooter(context, canvas, fonts, below = y + 84f)
        return bitmap
    }

    /** A card for several badges at once: "12 badges earned!" and up to 12 medallions. */
    fun renderMany(context: Context, defs: List<BadgeDef>, name: String?): Bitmap {
        val bitmap = Bitmap.createBitmap(WIDTH, HEIGHT, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val fonts = Fonts(context)
        val best = defs.maxByOrNull { it.tier.ordinal }?.tier ?: BadgeTier.BRONZE
        val metal = tierColours(best).map { it.toArgb() }
        background(canvas, metal)
        var y = 170f
        name?.let { y += text(canvas, it, fonts.body(52f, bold = true, colour = metal[2]), y, maxLines = 1) + 10f }
        y += text(canvas, context.getString(R.string.badge_card_count, defs.size), fonts.heading(92f), y, maxLines = 2) + 50f
        val shown = defs.sortedByDescending { it.tier.ordinal }.take(12)
        val cell = 300f
        val left = (WIDTH - cell * 3) / 2
        shown.forEachIndexed { i, def ->
            drawMedallion(context, canvas, def, left + (i % 3) * cell + 15f, y + (i / 3) * cell * 0.92f, cell - 30f)
        }
        mizuAndFooter(context, canvas, fonts, below = y + ((shown.size + 2) / 3) * cell * 0.92f)
        return bitmap
    }

    private fun background(canvas: Canvas, metal: List<Int>) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        paint.shader = LinearGradient(
            0f, 0f, 0f, HEIGHT.toFloat(),
            intArrayOf(0xFF0B1F45.toInt(), 0xFF173F7A.toInt(), 0xFF2E86C9.toInt()), floatArrayOf(0f, 0.55f, 1f), Shader.TileMode.CLAMP
        )
        canvas.drawRect(0f, 0f, WIDTH.toFloat(), HEIGHT.toFloat(), paint)
        // A glow in the tier's colour where the medallion sits.
        paint.shader = RadialGradient(WIDTH / 2f, 560f, 620f, (metal[1] and 0x00FFFFFF) or 0x8C000000.toInt(), 0, Shader.TileMode.CLAMP)
        canvas.drawRect(0f, 0f, WIDTH.toFloat(), HEIGHT.toFloat(), paint)
        // A scatter of soft sparkles (always the same, so the card is the same every time).
        paint.shader = null
        val rnd = java.util.Random(7)
        repeat(40) {
            paint.color = ((30 + rnd.nextInt(90)) shl 24) or 0xFFFFFF
            canvas.drawCircle(rnd.nextFloat() * WIDTH, rnd.nextFloat() * HEIGHT, 3f + rnd.nextFloat() * 6f, paint)
        }
    }

    private fun rays(canvas: Canvas, cx: Float, cy: Float, length: Float, colour: Int, count: Int) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        paint.shader = RadialGradient(cx, cy, length, (colour and 0x00FFFFFF) or 0x66000000, colour and 0x00FFFFFF, Shader.TileMode.CLAMP)
        val path = Path()
        val half = (Math.PI / count / 2.6).toFloat()
        for (i in 0 until count) {
            val a = (i * 2 * Math.PI / count).toFloat()
            path.moveTo(cx, cy)
            path.lineTo(cx + length * cos(a - half), cy + length * sin(a - half))
            path.lineTo(cx + length * cos(a + half), cy + length * sin(a + half))
            path.close()
        }
        canvas.drawPath(path, paint)
    }

    /** Mizu celebrating in the space left under [below], then the small logo and the app's name. */
    private fun mizuAndFooter(context: Context, canvas: Canvas, fonts: Fonts, below: Float) {
        val filter = Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG)
        val bottom = HEIGHT - 150f
        val s = minOf(440f, bottom - below - 50f)
        if (s > 160f) BitmapFactory.decodeResource(context.resources, R.drawable.living_celebrate)?.let {
            val box = RectF((WIDTH - s) / 2, bottom - s, (WIDTH + s) / 2, bottom)
            canvas.save()
            canvas.clipPath(Path().apply { addRoundRect(box, s * 0.12f, s * 0.12f, Path.Direction.CW) })
            canvas.drawBitmap(it, null, box, filter)
            canvas.restore()
        }
        val footer = context.getString(R.string.badge_card_footer)
        val paint = fonts.body(38f, bold = true, colour = 0xFFFFFFFF.toInt())
        val logo = 76f
        val textWidth = paint.measureText(footer)
        val left = (WIDTH - logo - 20f - textWidth) / 2
        val cy = HEIGHT - 80f
        BitmapFactory.decodeResource(context.resources, R.drawable.mizu_scene)?.let {
            canvas.save()
            canvas.clipPath(Path().apply { addCircle(left + logo / 2, cy, logo / 2, Path.Direction.CW) })
            canvas.drawBitmap(it, null, RectF(left, cy - logo / 2, left + logo, cy + logo / 2), filter)
            canvas.restore()
        }
        canvas.drawText(footer, left + logo + 20f, cy - (paint.descent() + paint.ascent()) / 2, paint)
    }

    private fun pill(canvas: Canvas, label: String, paint: TextPaint, fill: Int, y: Float) {
        val w = paint.measureText(label).coerceAtMost(WIDTH - 200f) + 80f
        val h = 84f
        val bg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = fill }
        canvas.drawRoundRect(RectF((WIDTH - w) / 2, y, (WIDTH + w) / 2, y + h), h / 2, h / 2, bg)
        val shown = TextUtils.ellipsize(label, paint, WIDTH - 200f, TextUtils.TruncateAt.END).toString()
        paint.textAlign = Paint.Align.CENTER
        canvas.drawText(shown, WIDTH / 2f, y + h / 2 - (paint.descent() + paint.ascent()) / 2, paint)
    }

    /** Centred, wrapped text starting at [y]. Returns its height. */
    private fun text(canvas: Canvas, value: String, paint: TextPaint, y: Float, maxLines: Int): Float {
        val width = WIDTH - 160
        val layout = StaticLayout.Builder.obtain(value, 0, value.length, paint, width)
            .setAlignment(Layout.Alignment.ALIGN_CENTER)
            .setMaxLines(maxLines)
            .setEllipsize(TextUtils.TruncateAt.END)
            .build()
        canvas.save()
        canvas.translate(80f, y)
        layout.draw(canvas)
        canvas.restore()
        return layout.height.toFloat()
    }

    private fun tierName(tier: BadgeTier) = when (tier) {
        BadgeTier.BRONZE -> R.string.badge_tier_bronze
        BadgeTier.SILVER -> R.string.badge_tier_silver
        BadgeTier.GOLD -> R.string.badge_tier_gold
        BadgeTier.LEGENDARY -> R.string.badge_tier_legendary
    }

    private fun dateFormat(context: Context) =
        DateTimeFormatter.ofPattern("d MMMM yyyy", context.resources.configuration.locales[0])

    /** The app's two fonts, falling back to the system ones if they can't be loaded. */
    private class Fonts(context: Context) {
        private val fredoka = runCatching { ResourcesCompat.getFont(context, R.font.fredoka) }.getOrNull() ?: Typeface.DEFAULT
        private val nunito = runCatching { ResourcesCompat.getFont(context, R.font.nunito) }.getOrNull() ?: Typeface.DEFAULT

        fun heading(size: Float) = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create(fredoka, Typeface.BOLD)
            textSize = size
            color = 0xFFFFFFFF.toInt()
        }

        fun body(size: Float, bold: Boolean = false, colour: Int) = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create(nunito, if (bold) Typeface.BOLD else Typeface.NORMAL)
            textSize = size
            color = colour
        }
    }
}
