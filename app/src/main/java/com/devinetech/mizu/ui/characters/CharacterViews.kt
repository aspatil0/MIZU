package com.devinetech.mizu.ui.characters

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import com.devinetech.mizu.data.Buddy
import com.devinetech.mizu.ui.fill.FillArt
import com.devinetech.mizu.ui.fill.LiquidFill
import com.devinetech.mizu.ui.theme.MizuColors
import kotlin.math.max

/** @param usePicture false always uses the vector drawing. */
@Composable
fun rememberFillArt(buddy: Buddy, usePicture: Boolean = true): FillArt {
    val normal = rememberBuddyPainter(buddy, Mood.NORMAL, usePicture = usePicture)
    val context = LocalContext.current
    val hasPicture = remember(buddy.id, usePicture) {
        usePicture && BuddyImages.resourceFor(context, buddy.id) != 0
    }
    // A picture has just one face. Reusing one painter means the engine keeps only one copy.
    val happy = if (hasPicture) normal else rememberBuddyPainter(buddy, Mood.HAPPY)
    val blink = if (hasPicture) normal else rememberBuddyPainter(buddy, Mood.BLINK)
    return remember(buddy.id, normal, happy, blink) { FillArt(buddy.id, normal, happy, blink) }
}

/**
 * A still buddy filled up to [level] (0..1): silhouette above the line, colour below it.
 * The silhouette is the same drawing, tinted. It's decorative: label the parent for TalkBack.
 */
@Composable
fun CharacterCanvas(
    buddy: Buddy,
    level: Float,
    modifier: Modifier = Modifier,
    silhouette: Color = MizuColors.Silhouette,
    mood: Mood = Mood.NORMAL
) {
    var px by remember { mutableIntStateOf(0) }
    val painter = rememberBuddyPainter(buddy, mood, px)
    val tint = remember(silhouette) { ColorFilter.tint(silhouette) }
    Canvas(modifier.aspectRatio(100f / 120f).onSizeChanged { px = BuddyImages.sizeFor(max(it.width, it.height)) }) {
        val lvl = level.coerceIn(0f, 1f)
        if (lvl < 0.999f) with(painter) { draw(size, colorFilter = tint) }
        if (lvl > 0.001f) {
            val top = if (lvl > 0.999f) 0f else size.height * (1f - lvl)
            clipRect(top = top) { with(painter) { draw(size) } }
        }
    }
}

/** The animated hero on the Today screen. */
@Composable
fun FillingCharacter(
    buddy: Buddy,
    progress: Float,
    bumpKey: Int,
    modifier: Modifier = Modifier,
    splashStrength: Float = 1f
) {
    LiquidFill(
        art = rememberFillArt(buddy),
        progress = progress,
        bumpKey = bumpKey,
        description = "${buddy.name}, ${(progress * 100).toInt()} percent full",
        modifier = modifier,
        splashStrength = splashStrength
    )
}
