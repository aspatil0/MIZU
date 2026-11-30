package com.devinetech.mizu.ui.fill

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.devinetech.mizu.R
import com.devinetech.mizu.data.Buddy
import com.devinetech.mizu.data.FillTheme
import com.devinetech.mizu.ui.characters.FillingCharacter
import com.devinetech.mizu.ui.characters.rememberBuddyPainter

/** Today's progress, drawn in the user's chosen theme. */
@Composable
fun ThemedFill(
    theme: FillTheme,
    buddy: Buddy,
    progress: Float,
    bumpKey: Int,
    modifier: Modifier = Modifier,
    splashStrength: Float = 1f
) {
    val percent = (progress * 100).toInt()
    when (theme) {
        FillTheme.BUDDY -> FillingCharacter(buddy, progress, bumpKey, modifier, splashStrength)
        FillTheme.TREE -> TreeFill(
            progress, bumpKey, "Your tree, $percent percent grown", modifier, splashStrength
        )
        FillTheme.BODY -> {
            val painter = rememberBuddyPainter(R.drawable.theme_body)
            val art = remember(painter) { FillArt("body", painter) }
            LiquidFill(
                art, progress, bumpKey, "Hydration level, $percent percent",
                modifier, splashStrength, BodyPalette
            )
        }
    }
}

private val BodyPalette = LiquidPalette(silhouette = Color(0xFF27425F))
