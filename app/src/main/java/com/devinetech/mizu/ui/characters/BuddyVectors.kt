package com.devinetech.mizu.ui.characters

import androidx.annotation.DrawableRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.VectorGroup
import androidx.compose.ui.graphics.vector.VectorNode
import androidx.compose.ui.graphics.vector.VectorPath
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.vectorResource
import android.content.Context
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import com.devinetech.mizu.data.Buddy
import com.devinetech.mizu.data.Rarity

/**
 * A buddy's expressions. Each one shows some of the named groups in its drawing:
 * `eyes`, `eyes_closed`, `eyes_happy`, `mouth` and `mouth_happy`.
 *
 * A drawing without those groups still works. It just keeps the same face.
 */
enum class Mood(internal val shown: Set<String>) {
    NORMAL(setOf("eyes", "mouth")),
    BLINK(setOf("eyes_closed", "mouth")),
    HAPPY(setOf("eyes_happy", "mouth_happy"))
}

private val FACE_GROUPS = setOf("eyes", "eyes_closed", "eyes_happy", "mouth", "mouth_happy")

/**
 * A buddy's art: its picture if there is one, otherwise its vector drawing. Either can wear a
 * golden skin. Pictures have just one face, so [mood] only changes vector drawings.
 *
 * @param px the size it's shown at, in pixels, so pictures load no bigger than they need to.
 * @param usePicture false always draws the vector.
 */
@Composable
fun rememberBuddyPainter(
    buddy: Buddy,
    mood: Mood = Mood.NORMAL,
    px: Int = BuddyImages.LARGEST,
    usePicture: Boolean = true
): Painter {
    val picture = if (usePicture) rememberPicture(buddy.id, px) else PictureState.None
    val painter = when (picture) {
        is PictureState.Ready -> picture.painter
        PictureState.None -> rememberBuddyPainter(buddy.art, mood)
    }
    val golden = LocalGoldenSkins.current && buddy.rarity == Rarity.LEGENDARY
    return remember(painter, golden) { if (golden) FilteredPainter(painter, GoldenSkin) else painter }
}

@Composable
fun rememberBuddyPainter(@DrawableRes art: Int, mood: Mood = Mood.NORMAL): Painter {
    val context = LocalContext.current
    val vector = remember(art, mood) { BuddyVectorCache.get(context, art, mood) }
    return rememberVectorPainter(vector)
}

/**
 * Every buddy drawing, parsed once for the whole app. Parsing is slow: the crew picker shows all
 * 60 buddies, and parsing them on the main thread each time it opened made it lag. The drawings
 * never change while the app runs, and a parsed one is a small tree.
 */
object BuddyVectorCache {
    private val parsed = ConcurrentHashMap<Long, ImageVector>()

    fun get(context: Context, @DrawableRes art: Int, mood: Mood): ImageVector =
        parsed.getOrPut(art.toLong() shl 8 or mood.ordinal.toLong()) {
            ImageVector.vectorResource(context.theme, context.resources, art).withMood(mood)
        }

    /** Parses [buddies] off the main thread ahead of time, so a screen showing them opens at once. */
    suspend fun warm(context: Context, buddies: List<Buddy>, moods: List<Mood>) = withContext(Dispatchers.Default) {
        buddies.forEach { b -> moods.forEach { m -> runCatching { get(context, b.art, m) } } }
    }
}

/** A copy of this drawing that keeps only [mood]'s face groups. */
internal fun ImageVector.withMood(mood: Mood): ImageVector {
    // A drawing with no alternate for this mood keeps its normal face rather than losing it.
    val present = HashSet<String>()
    root.collectFaceGroups(present)
    val shown = if (mood.shown.any { it.startsWith("eyes") && it in present }) mood.shown else Mood.NORMAL.shown
    return copied("$name-$mood", shown) { it }
}

/** A copy of this drawing with each fill replaced by [change]'s result. */
internal fun ImageVector.withFills(change: (Brush?) -> Brush?): ImageVector =
    copied("$name-filled", Mood.NORMAL.shown, change)

private fun ImageVector.copied(
    name: String, shown: Set<String>, change: (Brush?) -> Brush?
): ImageVector {
    val builder = ImageVector.Builder(
        name = name,
        defaultWidth = defaultWidth,
        defaultHeight = defaultHeight,
        viewportWidth = viewportWidth,
        viewportHeight = viewportHeight
    )
    for (node in root) builder.copy(node, shown, change)
    return builder.build()
}

private fun VectorGroup.collectFaceGroups(into: MutableSet<String>) {
    for (node in this) {
        if (node is VectorGroup) {
            if (node.name in FACE_GROUPS) into += node.name
            node.collectFaceGroups(into)
        }
    }
}

private fun ImageVector.Builder.copy(
    node: VectorNode, shown: Set<String>, change: (Brush?) -> Brush?
) {
    when (node) {
        is VectorGroup -> {
            val isFace = node.name in FACE_GROUPS
            if (isFace && node.name !in shown) return
            addGroup(
                name = node.name,
                rotate = node.rotation,
                pivotX = node.pivotX,
                pivotY = node.pivotY,
                // Alternate faces are stored at scale 0, so other viewers show only the normal one.
                scaleX = if (isFace) 1f else node.scaleX,
                scaleY = if (isFace) 1f else node.scaleY,
                translationX = node.translationX,
                translationY = node.translationY,
                clipPathData = node.clipPathData
            )
            for (child in node) copy(child, shown, change)
            clearGroup()
        }
        is VectorPath -> addPath(
            pathData = node.pathData,
            pathFillType = node.pathFillType,
            name = node.name,
            fill = change(node.fill),
            fillAlpha = node.fillAlpha,
            stroke = node.stroke,
            strokeAlpha = node.strokeAlpha,
            strokeLineWidth = node.strokeLineWidth,
            strokeLineCap = node.strokeLineCap,
            strokeLineJoin = node.strokeLineJoin,
            strokeLineMiter = node.strokeLineMiter,
            trimPathStart = node.trimPathStart,
            trimPathEnd = node.trimPathEnd,
            trimPathOffset = node.trimPathOffset
        )
    }
}
