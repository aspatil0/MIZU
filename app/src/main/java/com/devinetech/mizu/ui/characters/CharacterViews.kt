package com.devinetech.mizu.ui.characters

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.painter.Painter
import com.devinetech.mizu.ui.fill.FillArt
import com.devinetech.mizu.ui.fill.LiquidFill
import com.devinetech.mizu.ui.theme.MizuColors
import kotlin.math.min

/** Makes a code-drawn buddy usable anywhere a [Painter] is. */
private class CodePainter(private val character: MizuCharacter, private val pal: Pal) : Painter() {
    override val intrinsicSize = Size(100f, 120f)

    override fun DrawScope.onDraw() {
        val s = min(size.width / 100f, size.height / 120f)
        withTransform({
            translate((size.width - 100f * s) / 2f, (size.height - 120f * s) / 2f)
            scale(s, s, pivot = Offset.Zero)
        }) { character.draw(this, pal) }
    }
}

@Composable
fun rememberFillArt(character: MizuCharacter): FillArt = remember(character.id) {
    FillArt(
        id = character.id,
        normal = CodePainter(character, NormalPal),
        happy = CodePainter(character, HappyPal)
    )
}

/** A still buddy filled up to [level] (0..1): grey silhouette above the line, colour below it. */
@Composable
fun CharacterCanvas(
    character: MizuCharacter,
    level: Float,
    modifier: Modifier = Modifier,
    silhouette: Color = MizuColors.Silhouette
) {
    val art = rememberFillArt(character)
    val empty = remember(character.id, silhouette) { CodePainter(character) { _ -> silhouette } }
    Canvas(modifier.aspectRatio(100f / 120f)) {
        val lvl = level.coerceIn(0f, 1f)
        if (lvl < 0.999f) with(empty) { draw(size) }
        if (lvl > 0.001f) {
            val top = if (lvl > 0.999f) 0f else size.height * (1f - lvl)
            clipRect(top = top) { with(art.normal) { draw(size) } }
        }
    }
}

/** The animated hero on the Today screen. */
@Composable
fun FillingCharacter(
    character: MizuCharacter,
    progress: Float,
    bumpKey: Int,
    modifier: Modifier = Modifier,
    splashStrength: Float = 1f
) {
    LiquidFill(
        art = rememberFillArt(character),
        progress = progress,
        bumpKey = bumpKey,
        description = "${character.name}, ${(progress * 100).toInt()} percent full",
        modifier = modifier,
        splashStrength = splashStrength
    )
}
