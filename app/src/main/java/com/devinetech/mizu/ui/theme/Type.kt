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
private fun family(file: Int, weights: List<FontWeight>, heaviest: Int = 1000) = FontFamily(
    weights.map { w ->
        val drawn = w.weight.coerceAtMost(heaviest)
        Font(file, weight = w, variationSettings = FontVariation.Settings(FontVariation.weight(drawn)))
    }
)

/** Fredoka: headings, big numbers and buttons. Its bold is too heavy, so it stops at semi-bold. */
val HeadingFont: FontFamily = family(R.font.fredoka, headingWeights, heaviest = 600)

/** Nunito: everything else. */
val BodyFont: FontFamily = family(R.font.nunito, bodyWeights)

internal val MizuTypography: Typography = Typography().let { t ->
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

object MizuShapes {
    /** Cards, rows and tiles. */
    val Card = RoundedCornerShape(24.dp)

    /** Buttons and inputs. */
    val Control = RoundedCornerShape(16.dp)
    val Small = RoundedCornerShape(6.dp)
    val Pill = RoundedCornerShape(50)
}
