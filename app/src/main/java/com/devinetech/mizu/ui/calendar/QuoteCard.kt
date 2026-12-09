package com.devinetech.mizu.ui.calendar

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.ContextCompat
import androidx.core.content.res.ResourcesCompat
import com.devinetech.mizu.R

/**
 * The picture shared from a discipline quote: 1080 × 1350, Calm Pro's deep ocean, with the quote, an aqua line
 * beside it, the streak, and "Mizu". Drawn straight onto a bitmap, like the badge cards. Only the
 * quote and the streak length, nothing personal.
 */
object QuoteCard {
    const val WIDTH = 1080
    const val HEIGHT = 1350

    private val BG = 0xFF0E1C25.toInt()
    private val PANEL = 0xFF1B3644.toInt()
    private val LINE = 0x1FFFFFFF
    private val TEXT = 0xFFEAF3F7.toInt()
    private val MUTED = 0xFFC8D8E0.toInt()
    private val ORANGE = 0xFF7FD3F0.toInt() // the aqua accent (the name is older than Calm Pro)
    private val WATER = 0xFF7FD3F0.toInt()

    fun render(context: Context, quote: String, streakText: String): Bitmap {
        val bitmap = Bitmap.createBitmap(WIDTH, HEIGHT, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val font = runCatching { ResourcesCompat.getFont(context, R.font.inter) }.getOrNull() ?: Typeface.DEFAULT
        fun paint(size: Float, weight: Int, colour: Int) = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = font
            textSize = size
            color = colour
            runCatching { fontVariationSettings = "'wght' $weight" }
        }

        canvas.drawColor(BG)
        val panel = RectF(60f, 60f, WIDTH - 60f, HEIGHT - 60f)
        val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = PANEL }
        canvas.drawRoundRect(panel, 56f, 56f, fill)
        fill.style = Paint.Style.STROKE
        fill.strokeWidth = 3f
        fill.color = LINE
        canvas.drawRoundRect(panel, 56f, 56f, fill)

        // The quote, with the orange line beside it.
        val left = 180f
        val width = (WIDTH - left - 150f).toInt()
        val layout = StaticLayout.Builder.obtain(quote, 0, quote.length, paint(66f, 400, TEXT), width)
            .setAlignment(Layout.Alignment.ALIGN_NORMAL).setLineSpacing(10f, 1f).setMaxLines(8).build()
        val top = (HEIGHT - layout.height) / 2f - 80f
        fill.style = Paint.Style.FILL
        fill.color = ORANGE
        canvas.drawRoundRect(RectF(130f, top, 140f, top + layout.height), 5f, 5f, fill)
        canvas.save()
        canvas.translate(left, top)
        layout.draw(canvas)
        canvas.restore()

        canvas.drawText(streakText, left, top + layout.height + 110f, paint(48f, 400, ORANGE))

        // A small drop and "Mizu" at the bottom.
        val word = "Mizu"
        val mark = paint(48f, 500, TEXT)
        val drop = 60f
        val textWidth = mark.measureText(word)
        val x = (WIDTH - drop - 18f - textWidth) / 2
        val cy = HEIGHT - 170f
        ContextCompat.getDrawable(context, R.drawable.sym_drop)?.mutate()?.let {
            it.setTint(WATER)
            it.setBounds(x.toInt(), (cy - drop / 2).toInt(), (x + drop).toInt(), (cy + drop / 2).toInt())
            it.draw(canvas)
        }
        canvas.drawText(word, x + drop + 18f, cy - (mark.descent() + mark.ascent()) / 2, mark)
        canvas.drawText(context.getString(R.string.cal_card_tag), WIDTH / 2f - paint(34f, 400, MUTED).measureText(context.getString(R.string.cal_card_tag)) / 2, HEIGHT - 100f, paint(34f, 400, MUTED))
        return bitmap
    }
}
