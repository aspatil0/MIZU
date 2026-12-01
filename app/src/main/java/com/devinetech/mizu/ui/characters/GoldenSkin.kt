package com.devinetech.mizu.ui.characters

import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.painter.Painter

/** True when Legendary buddies should wear gold (a Legend package perk). */
val LocalGoldenSkins = staticCompositionLocalOf { false }

/**
 * Turns any art into polished gold. It keeps the light and shade, so every detail still shows,
 * plus a little of the original colour. It's only a colour filter, so it works on any drawing
 * or image and doesn't change the silhouette.
 */
val GoldenSkin: ColorFilter = run {
    val keep = 0.22f
    fun row(strength: Float, channel: Int, offset: Float) = FloatArray(5).also { r ->
        val luminance = floatArrayOf(0.30f, 0.59f, 0.11f)
        for (i in 0..2) r[i] = luminance[i] * strength * (1f - keep) + if (i == channel) keep else 0f
        r[4] = offset
    }
    ColorFilter.colorMatrix(
        ColorMatrix(
            // The offsets lift the dark tones, which would otherwise turn brown.
            row(1.22f, 0, 66f) + row(1.00f, 1, 38f) + row(0.34f, 2, 0f) + floatArrayOf(0f, 0f, 0f, 1f, 0f)
        )
    )
}

/** Draws [inner] through [filter], unless the caller passes its own filter (for silhouettes). */
internal class FilteredPainter(private val inner: Painter, private val filter: ColorFilter) : Painter() {

    private var requested: ColorFilter? = null

    override val intrinsicSize get() = inner.intrinsicSize

    override fun applyColorFilter(colorFilter: ColorFilter?): Boolean {
        requested = colorFilter
        return true
    }

    override fun DrawScope.onDraw() {
        with(inner) { draw(size, colorFilter = requested ?: filter) }
    }
}
