package com.devinetech.mizu.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Path
import androidx.core.content.ContextCompat
import com.devinetech.mizu.R
import com.devinetech.mizu.data.MizuMood

/**
 * Mizu's face for [mood] in a circle, for notifications and the home-screen widget: the mood art
 * if it's been added, or the launcher picture with the mood's colour change. Null if it can't be
 * drawn: a reminder without a picture is better than no reminder.
 */
fun moodBitmap(context: Context, mood: MizuMood, size: Int = 256): Bitmap? = runCatching {
    val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    canvas.clipPath(Path().apply { addCircle(size / 2f, size / 2f, size / 2f, Path.Direction.CW) })
    val art = moodArt(context, mood)
    if (art != 0) {
        canvas.drawColor(0xFFE1F1FF.toInt())
        ContextCompat.getDrawable(context, art)!!.apply {
            setBounds(0, 0, size, size)
            draw(canvas)
        }
    } else {
        // The launcher picture has a margin around the head, so zoom past it.
        val zoomed = (size * 1.45f).toInt()
        val offset = (size - zoomed) / 2
        ContextCompat.getDrawable(context, R.drawable.ic_launcher_fg)!!.mutate().apply {
            setBounds(offset, offset, offset + zoomed, offset + zoomed)
            moodColours(mood)?.let { colorFilter = ColorMatrixColorFilter(ColorMatrix(it)) }
            draw(canvas)
        }
    }
    bitmap
}.getOrNull()
