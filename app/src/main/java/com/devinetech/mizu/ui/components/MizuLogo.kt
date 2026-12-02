package com.devinetech.mizu.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import com.devinetech.mizu.R

/** Washed-out colours: almost grey, and lighter. The colour rises back from the bottom as [MizuLogo] fills. */
private val Pale: ColorFilter = run {
    val s = 0.15f // saturation left
    val keep = 0.55f // the rest is white
    val r = 0.213f
    val g = 0.715f
    val b = 0.072f
    val white = 255f * (1 - keep)
    ColorFilter.colorMatrix(
        ColorMatrix(
            floatArrayOf(
                keep * (r + (1 - r) * s), keep * (g - g * s), keep * (b - b * s), 0f, white,
                keep * (r - r * s), keep * (g + (1 - g) * s), keep * (b - b * s), 0f, white,
                keep * (r - r * s), keep * (g - g * s), keep * (b + (1 - b) * s), 0f, white,
                0f, 0f, 0f, 1f, 0f
            )
        )
    )
}

/**
 * The official Mizu picture (tools/brand/make_icons.py), cropped to [shape].
 *
 * [fill] goes from 0 to 1. At 0 the picture is pale, and full colour rises from the bottom with a
 * gentle wave until it's all in colour at 1. It's read while drawing, so animating it doesn't
 * recompose. Without [pale], only the coloured part is drawn: the splash puts it over Android's
 * own pale splash icon. Decorative, so TalkBack skips it.
 */
@Composable
fun MizuLogo(
    modifier: Modifier = Modifier,
    fill: () -> Float = { 1f },
    shape: Shape = CircleShape,
    pale: Boolean = true
) {
    val painter = painterResource(R.drawable.mizu_scene)
    val wave = remember { Path() }
    Box(modifier.clip(shape).clearAndSetSemantics {}) {
        if (pale) {
            Image(painter, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop, colorFilter = Pale)
        }
        Image(
            painter, null,
            Modifier
                .fillMaxSize()
                .drawWithContent {
                    val level = fill().coerceIn(0f, 1f)
                    when {
                        level >= 1f -> drawContent()
                        level > 0f -> {
                            val w = size.width
                            val h = size.height
                            val top = h * (1f - level)
                            val swell = h * 0.025f
                            wave.rewind()
                            wave.moveTo(0f, top)
                            wave.quadraticTo(w * 0.25f, top - swell, w * 0.5f, top)
                            wave.quadraticTo(w * 0.75f, top + swell, w, top)
                            wave.lineTo(w, h)
                            wave.lineTo(0f, h)
                            wave.close()
                            clipPath(wave) { this@drawWithContent.drawContent() }
                        }
                    }
                },
            contentScale = ContentScale.Crop
        )
    }
}
