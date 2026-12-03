package com.devinetech.mizu.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import com.devinetech.mizu.data.LivingState
import com.devinetech.mizu.data.art
import com.devinetech.mizu.ui.theme.MizuShapes

/**
 * The Living icon's picture for [state], the same art as the launcher icon. A new state fades
 * in softly. Decorative: the screen says in words what's going on.
 */
@Composable
fun LivingImage(state: LivingState, modifier: Modifier = Modifier, shape: Shape = MizuShapes.Control) {
    Crossfade(state, modifier.clearAndSetSemantics {}, animationSpec = tween(700), label = "living") { shown ->
        Image(
            painterResource(shown.art), null,
            Modifier.fillMaxSize().clip(shape),
            contentScale = ContentScale.Crop
        )
    }
}

/**
 * The same picture in a circle, for notifications and the home-screen widget. Null if it can't be
 * drawn: a reminder without a picture is better than no reminder.
 */
fun livingBitmap(context: Context, state: LivingState, size: Int = 256): Bitmap? = runCatching {
    val options = BitmapFactory.Options().apply { inPreferredConfig = Bitmap.Config.ARGB_8888 }
    val art = BitmapFactory.decodeResource(context.resources, state.art, options) ?: return@runCatching null
    val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    canvas.clipPath(Path().apply { addCircle(size / 2f, size / 2f, size / 2f, Path.Direction.CW) })
    canvas.drawBitmap(art, null, Rect(0, 0, size, size), Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
    bitmap
}.getOrNull()
