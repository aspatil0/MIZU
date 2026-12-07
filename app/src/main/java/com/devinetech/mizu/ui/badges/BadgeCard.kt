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
import androidx.core.content.ContextCompat
import androidx.core.content.res.ResourcesCompat
import com.devinetech.mizu.R
import com.devinetech.mizu.data.BadgeDef
import com.devinetech.mizu.data.BadgeTier
import com.devinetech.mizu.ui.components.drawMedallion
import com.devinetech.mizu.ui.components.tierColours
import com.devinetech.mizu.ui.focus.metal
import com.devinetech.mizu.ui.focus.symbol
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

    fun render(context: Context, def: BadgeDef, earned: LocalDate?, name: String?, focus: Boolean = false): Bitmap {
        if (focus) return renderFocus(context, def, earned, name)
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
    fun renderMany(context: Context, defs: List<BadgeDef>, name: String?, focus: Boolean = false): Bitmap {
        if (focus) return renderManyFocus(context, defs, name)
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

    // ---------- Focus: a dark, quiet card ----------

    private val FOCUS_BG = 0xFF0B0F14.toInt()
    private val FOCUS_PANEL = 0xFF121A24.toInt()
    private val FOCUS_LINE = 0xFF22303F.toInt()
    private val FOCUS_TEXT = 0xFFE8EEF5.toInt()
    private val FOCUS_MUTED = 0xFF8FA1B5.toInt()
    private val FOCUS_AQUA = 0xFF3DD6F5.toInt()

    /** Focus's card: the medal on a dark panel, the badge, its tier and date, and "Mizu". */
    private fun renderFocus(context: Context, def: BadgeDef, earned: LocalDate?, name: String?): Bitmap {
        val bitmap = Bitmap.createBitmap(WIDTH, HEIGHT, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val inter = Inter(context)
        val (ring, _) = metal(def.tier)
        focusBackground(canvas, ring.toArgb())

        val heading = name?.let { context.getString(R.string.focus_card_by, it) } ?: context.getString(R.string.focus_badge_earned)
        var y = 230f
        y += text(canvas, heading, inter.paint(46f, 500, FOCUS_MUTED), y, maxLines = 2) + 90f
        val r = 280f
        drawFocusMedal(context, canvas, def, WIDTH / 2f, y + r, r)
        y += r * 2 + 110f
        y += text(canvas, def.name, inter.paint(92f, 700, FOCUS_TEXT), y, maxLines = 2) + 28f
        y += text(canvas, def.tag, inter.paint(46f, 400, FOCUS_MUTED), y, maxLines = 3) + 56f
        val tier = context.getString(tierName(def.tier))
        val date = earned?.let { context.getString(R.string.badge_card_earned_on, it.format(dateFormat(context))) }
        text(canvas, listOfNotNull(tier, date).joinToString("  ·  "), inter.paint(40f, 600, ring.toArgb()), y, maxLines = 2)
        focusFooter(context, canvas, inter)
        return bitmap
    }

    /** Focus's card for several badges: the count and up to 12 medals. */
    private fun renderManyFocus(context: Context, defs: List<BadgeDef>, name: String?): Bitmap {
        val bitmap = Bitmap.createBitmap(WIDTH, HEIGHT, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val inter = Inter(context)
        val best = defs.maxByOrNull { it.tier.ordinal }?.tier ?: BadgeTier.BRONZE
        focusBackground(canvas, metal(best).first.toArgb())
        var y = 230f
        name?.let { y += text(canvas, it, inter.paint(46f, 500, FOCUS_MUTED), y, maxLines = 1) + 16f }
        val title = context.resources.getQuantityString(R.plurals.focus_badge_summary, defs.size, defs.size)
        y += text(canvas, title, inter.paint(84f, 700, FOCUS_TEXT), y, maxLines = 2) + 90f
        val shown = defs.sortedByDescending { it.tier.ordinal }.take(12)
        val cell = 290f
        val left = (WIDTH - cell * 3) / 2
        shown.forEachIndexed { i, def ->
            drawFocusMedal(context, canvas, def, left + (i % 3) * cell + cell / 2, y + (i / 3) * cell + cell / 2, cell * 0.4f)
        }
        focusFooter(context, canvas, inter)
        return bitmap
    }

    private fun focusBackground(canvas: Canvas, glow: Int) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        canvas.drawColor(FOCUS_BG)
        val panel = RectF(60f, 60f, WIDTH - 60f, HEIGHT - 60f)
        paint.color = FOCUS_PANEL
        canvas.drawRoundRect(panel, 56f, 56f, paint)
        // A faint light in the medal's metal, where it sits.
        paint.shader = RadialGradient(WIDTH / 2f, 720f, 560f, (glow and 0x00FFFFFF) or 0x1F000000, glow and 0x00FFFFFF, Shader.TileMode.CLAMP)
        canvas.drawRoundRect(panel, 56f, 56f, paint)
        paint.shader = null
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 3f
        paint.color = FOCUS_LINE
        canvas.drawRoundRect(panel, 56f, 56f, paint)
    }

    /** The flat metal medal, as Focus draws it on screen: a ring, a thin line inside, and the line icon. */
    private fun drawFocusMedal(context: Context, canvas: Canvas, def: BadgeDef, cx: Float, cy: Float, r: Float) {
        val (ring, inner) = metal(def.tier)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        paint.color = FOCUS_BG
        canvas.drawCircle(cx, cy, r, paint)
        val width = r * 0.16f
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = width
        paint.color = ring.toArgb()
        canvas.drawCircle(cx, cy, r - width / 2, paint)
        paint.strokeWidth = maxOf(2f, r * 0.012f)
        paint.color = inner.toArgb()
        canvas.drawCircle(cx, cy, r - width * 1.6f, paint)
        ContextCompat.getDrawable(context, def.category.symbol())?.mutate()?.let { icon ->
            val half = r * 0.42f
            icon.setTint(ring.toArgb())
            icon.setBounds((cx - half).toInt(), (cy - half).toInt(), (cx + half).toInt(), (cy + half).toInt())
            icon.draw(canvas)
        }
    }

    /** A small aqua drop and "Mizu", centred at the bottom. */
    private fun focusFooter(context: Context, canvas: Canvas, inter: Inter) {
        val paint = inter.paint(48f, 600, FOCUS_TEXT)
        val word = context.getString(R.string.focus_card_footer)
        val drop = 64f
        val textWidth = paint.measureText(word)
        val left = (WIDTH - drop - 18f - textWidth) / 2
        val cy = HEIGHT - 170f
        ContextCompat.getDrawable(context, R.drawable.sym_drop)?.mutate()?.let {
            it.setTint(FOCUS_AQUA)
            it.setBounds(left.toInt(), (cy - drop / 2).toInt(), (left + drop).toInt(), (cy + drop / 2).toInt())
            it.draw(canvas)
        }
        paint.textAlign = Paint.Align.LEFT
        canvas.drawText(word, left + drop + 18f, cy - (paint.descent() + paint.ascent()) / 2, paint)
    }

    /** Inter at any weight. Falls back to the system font if it can't be loaded. */
    private class Inter(context: Context) {
        private val font = runCatching { ResourcesCompat.getFont(context, R.font.inter) }.getOrNull() ?: Typeface.DEFAULT

        fun paint(size: Float, weight: Int, colour: Int) = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = font
            textSize = size
            color = colour
            runCatching { fontVariationSettings = "'wght' $weight" }
        }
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
