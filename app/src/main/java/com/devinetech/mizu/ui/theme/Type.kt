package com.devinetech.mizu.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Typography
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.devinetech.mizu.R

/*
 * Both fonts are variable: one file holds every weight, and each entry below picks one.
 * They're under the SIL Open Font License (see /licenses).
 */

private val headingWeights = listOf(FontWeight.Normal, FontWeight.Medium, FontWeight.SemiBold, FontWeight.Bold)
private val bodyWeights = headingWeights + FontWeight.ExtraBold

@OptIn(ExperimentalTextApi::class)
internal fun family(file: Int, weights: List<FontWeight>, heaviest: Int = 1000) = FontFamily(
    weights.map { w ->
        val drawn = w.weight.coerceAtMost(heaviest)
        Font(file, weight = w, variationSettings = FontVariation.Settings(FontVariation.weight(drawn)))
    }
)

private val Fredoka: FontFamily = family(R.font.fredoka, headingWeights, heaviest = 600)
private val Nunito: FontFamily = family(R.font.nunito, bodyWeights)

/**
 * Headings, big numbers and buttons: Fredoka, whose bold is too heavy, so it stops at semi-bold.
 * Focus uses Inter for everything. It follows the style, so never copy it into a top-level `val`.
 */
val HeadingFont: FontFamily get() = if (MizuColors.isFocus) InterFont else Fredoka

/** Everything else: Nunito, or Inter in Focus. */
val BodyFont: FontFamily get() = if (MizuColors.isFocus) InterFont else Nunito

internal val MizuTypography: Typography = Typography().let { t ->
    val HeadingFont = Fredoka
    val BodyFont = Nunito
    Typography(
        displayLarge = t.displayLarge.copy(fontFamily = HeadingFont),
        displayMedium = t.displayMedium.copy(fontFamily = HeadingFont),
        displaySmall = t.displaySmall.copy(fontFamily = HeadingFont),
        headlineLarge = t.headlineLarge.copy(fontFamily = HeadingFont),
        headlineMedium = t.headlineMedium.copy(fontFamily = HeadingFont),
        headlineSmall = t.headlineSmall.copy(fontFamily = HeadingFont),
        titleLarge = t.titleLarge.copy(fontFamily = HeadingFont),
        titleMedium = t.titleMedium.copy(fontFamily = HeadingFont),
        titleSmall = t.titleSmall.copy(fontFamily = HeadingFont),
        // Material's wide default letter spacing doesn't suit Nunito.
        bodyLarge = t.bodyLarge.copy(fontFamily = BodyFont, letterSpacing = t.titleLarge.letterSpacing),
        bodyMedium = t.bodyMedium.copy(fontFamily = BodyFont, letterSpacing = t.titleLarge.letterSpacing),
        bodySmall = t.bodySmall.copy(fontFamily = BodyFont, letterSpacing = t.titleLarge.letterSpacing),
        labelLarge = t.labelLarge.copy(fontFamily = HeadingFont), // buttons
        labelMedium = t.labelMedium.copy(fontFamily = BodyFont),
        labelSmall = t.labelSmall.copy(fontFamily = BodyFont)
    )
}

/** The spacing scale. Use these for gaps and padding instead of new numbers. */
object Space {
    val xs = 4.dp
    val s = 8.dp
    val m = 12.dp
    val l = 16.dp

    /** Page margins. */
    val screen = 20.dp
    val xl = 24.dp
}

/** Corners. Focus's are tighter, so these follow the style: never copy one into a top-level `val`. */
object MizuShapes {
    private val Round24 = RoundedCornerShape(24.dp)
    private val Round16 = RoundedCornerShape(16.dp)
    private val Round12 = RoundedCornerShape(12.dp)

    /** Cards, rows and tiles. */
    val Card get() = if (MizuColors.isFocus) Round16 else Round24

    /** Buttons and inputs. */
    val Control get() = if (MizuColors.isFocus) Round12 else Round16
    val Small = RoundedCornerShape(6.dp)
    val Pill = RoundedCornerShape(50)
}
