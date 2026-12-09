package com.devinetech.mizu.ui.focus

import android.graphics.Bitmap
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import com.devinetech.mizu.R
import com.devinetech.mizu.data.AppData
import com.devinetech.mizu.data.CrewAvatar
import com.devinetech.mizu.data.CrewAvatars
import com.devinetech.mizu.data.DailyFill
import com.devinetech.mizu.data.FillKind
import com.devinetech.mizu.data.Vessels
import com.devinetech.mizu.data.todayFill
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Today's fill on Pro's Today (see DailyFill.kt): the avatar once it has a picture, otherwise the day's. */
@Composable
fun AppData.todayFill(): DailyFill {
    val context = LocalContext.current.applicationContext
    return todayFill { CrewImages.has(context, it) }
}

/** What a fill is called, for TalkBack. */
@Composable
fun DailyFill.label(): String = when (kind) {
    FillKind.AVATAR -> CrewAvatars.byId(id)?.name ?: stringResource(R.string.daily_fill_water)
    FillKind.VESSEL -> Vessels.byId(id)?.name ?: stringResource(R.string.daily_fill_water)
    FillKind.PICTURE -> stringResource(R.string.daily_fill_oni)
    FillKind.SWORD -> stringResource(R.string.daily_fill_sword)
    FillKind.AQUARIUM -> stringResource(R.string.daily_fill_aquarium)
    FillKind.TREE -> stringResource(R.string.daily_fill_tree)
    FillKind.CAT -> stringResource(R.string.daily_fill_cat)
    FillKind.DOG -> stringResource(R.string.daily_fill_dog)
    FillKind.BODY -> stringResource(R.string.daily_fill_body)
}

/** Each drawn fill's glow, behind it. */
private fun FillKind.glow(): Long = when (this) {
    FillKind.SWORD -> 0xFF9FB8D9
    FillKind.AQUARIUM -> 0xFF2FB8C9
    FillKind.TREE -> 0xFF5BC489
    FillKind.CAT -> 0xFFF2B35A
    FillKind.DOG -> 0xFFD9A066
    FillKind.BODY -> 0xFF5AB8FF
    else -> 0xFFE5484D // the red oni pictures
}

/**
 * [fill] filled to [progress] with the shared water engine: a crew avatar or a vessel as usual, an
 * extra picture like a crystal avatar, a drawn shape as a faint silhouette that the water colours in.
 */
@Composable
fun DailyFillArt(
    fill: DailyFill,
    progress: Float,
    description: String?,
    modifier: Modifier = Modifier,
    bumpKey: Int = 0,
    splashStrength: Float = 1f
) {
    when (fill.kind) {
        FillKind.AVATAR -> {
            val avatar = CrewAvatars.byId(fill.id) ?: CrewAvatars.all.first()
            CrewFill(Vessels.forBuddy(avatar.buddyId), progress, description, modifier, bumpKey, splashStrength)
        }
        FillKind.VESSEL ->
            VesselFill(Vessels.byId(fill.id) ?: Vessels.all.first(), progress, description, modifier, bumpKey, splashStrength)
        else -> {
            val context = LocalContext.current.applicationContext
            val shape = fill.kind != FillKind.PICTURE
            val avatar = remember(fill) { CrewAvatar("fill_${fill.kind.name.lowercase()}_${fill.id}", "", "", fill.kind.glow()) }
            BoxWithConstraints(modifier.aspectRatio(1f)) {
                val px = CrewImages.sizeFor(constraints.maxWidth)
                var bitmap by remember(fill, px) { mutableStateOf<Bitmap?>(if (shape) ShapeFills.bitmap(fill.kind, px) else null) }
                var drawn by remember(fill) { mutableStateOf(shape) }
                LaunchedEffect(fill, px) {
                    if (bitmap == null) {
                        val picture = withContext(Dispatchers.IO) { CrewImages.loadNamedNow(context, "fill_${fill.id}", px) }
                        // A missing picture falls back to a drawn shape, so there's always something to fill.
                        if (picture == null) drawn = true
                        bitmap = picture ?: ShapeFills.bitmap(FillKind.AQUARIUM, px)
                    }
                }
                val image = bitmap
                if (image != null) {
                    val art = remember(image) { image.asImageBitmap() }
                    CrystalFill(
                        avatar, art, progress, description, bumpKey, splashStrength, live = true, locked = false,
                        golden = false, frosted = false, shape = drawn
                    )
                } else Spacer(Modifier.fillMaxSize().clearAndSetSemantics { if (description != null) contentDescription = description })
            }
        }
    }
}
