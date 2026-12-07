package com.devinetech.mizu.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.devinetech.mizu.R

/*
 * The Focus style: clean, minimal and data-driven. MizuTheme switches the shared MizuColors,
 * fonts and shapes to these, so every screen follows without its own checks. Screens made only
 * for Focus live in ui/focus.
 *
 * Text contrast is at least 4.5 everywhere. The light theme's aqua (#0FA9CC) is only 2.6 on
 * white, so it's used for rings, fills and icons, and the deeper [FocusLight] link colour for text.
 */

/** Aqua into blue: the progress ring and the main highlights. */
object FocusAccents {
    val Aqua = Color(0xFF3DD6F5)
    val AquaLight = Color(0xFF0FA9CC)
    val Blue = Color(0xFF2F7DFF)
}

internal val FocusDark = MizuPalette(
    isDark = true, focus = true,
    bgTop = Color(0xFF0B0F14), bg = Color(0xFF0B0F14), bgBottom = Color(0xFF0B0F14),
    card = Color(0xFF121A24), cardHi = Color(0xFF18222F), inset = Color(0xFF18222F),
    line = Color(0xFF22303F), track = Color(0xFF22303F),
    text = Color(0xFFE8EEF5), muted = Color(0xFF8FA1B5), link = FocusAccents.Aqua,
    accent = FocusAccents.Aqua, accent2 = FocusAccents.Blue,
    button = FocusAccents.Aqua, onButton = Color(0xFF0B0F14),
    amberText = Color(0xFFFFB020), amberSoft = Color(0xFF241D10), amberLine = Color(0xFF4A3A16),
    red = Color(0xFFFF5A5F), pink = Color(0xFFFF8FA3), violet = Color(0xFFB79CFF), bronze = Color(0xFFE0A67A),
    success = Color(0xFF3DDC97),
    silhouette = Color(0xFF1A2531), shadow = Color(0xFF000000),
    wood = Color(0xFF3A2414), woodEdge = Color(0xFF6B3F1F),
    woodEmpty = Color(0xFF24170C), woodText = Color(0xFFC9A27A)
)

internal val FocusLight = MizuPalette(
    isDark = false, focus = true,
    bgTop = Color(0xFFF5F7FA), bg = Color(0xFFF5F7FA), bgBottom = Color(0xFFF5F7FA),
    card = Color(0xFFFFFFFF), cardHi = Color(0xFFEAF6FA), inset = Color(0xFFF5F7FA),
    line = Color(0xFFE3E8EF), track = Color(0xFFE3E8EF),
    text = Color(0xFF0B1F3A), muted = Color(0xFF5B6B7F), link = Color(0xFF08738E),
    accent = FocusAccents.AquaLight, accent2 = FocusAccents.Blue,
    button = Color(0xFF08738E), onButton = Color(0xFFFFFFFF),
    amberText = Color(0xFF8F5A00), amberSoft = Color(0xFFFFF6E5), amberLine = Color(0xFFFFDDA0),
    red = Color(0xFFC8282E), pink = Color(0xFFB83266), violet = Color(0xFF7443CE), bronze = Color(0xFF925527),
    success = Color(0xFF1B7F55),
    silhouette = Color(0xFFDCE4EE), shadow = Color(0xFF0B1F3A),
    wood = Color(0xFFF0CFA3), woodEdge = Color(0xFFC99462),
    woodEmpty = Color(0xFFFBEBD3), woodText = Color(0xFF7A4B20)
)

private val interWeights = listOf(
    FontWeight.Normal, FontWeight.Medium, FontWeight.SemiBold, FontWeight.Bold, FontWeight.ExtraBold
)

/** Inter, for everything in Focus. Variable, under the SIL Open Font License (see /licenses). */
val InterFont: FontFamily = family(R.font.inter, interWeights)

/** Tabular figures, so numbers don't jump about as they change. */
const val TABULAR = "tnum"

/** Big numbers in Focus: Inter Bold with tabular figures. */
fun focusNumber(size: Int) = TextStyle(
    fontFamily = InterFont, fontWeight = FontWeight.Bold, fontSize = size.sp,
    fontFeatureSettings = TABULAR, letterSpacing = (-0.02 * size).sp
)

internal val FocusTypography: Typography = Typography().let { t ->
    fun TextStyle.inter(tight: Boolean = false) = copy(
        fontFamily = InterFont, fontFeatureSettings = TABULAR,
        letterSpacing = if (tight) (-0.2).sp else letterSpacing
    )
    Typography(
        displayLarge = t.displayLarge.inter(tight = true),
        displayMedium = t.displayMedium.inter(tight = true),
        displaySmall = t.displaySmall.inter(tight = true),
        headlineLarge = t.headlineLarge.inter(tight = true),
        headlineMedium = t.headlineMedium.inter(tight = true),
        headlineSmall = t.headlineSmall.inter(tight = true),
        titleLarge = t.titleLarge.inter(tight = true),
        titleMedium = t.titleMedium.inter(),
        titleSmall = t.titleSmall.inter(),
        bodyLarge = t.bodyLarge.copy(fontFamily = InterFont, fontFeatureSettings = TABULAR, letterSpacing = 0.sp),
        bodyMedium = t.bodyMedium.copy(fontFamily = InterFont, fontFeatureSettings = TABULAR, letterSpacing = 0.sp),
        bodySmall = t.bodySmall.copy(fontFamily = InterFont, fontFeatureSettings = TABULAR, letterSpacing = 0.sp),
        labelLarge = t.labelLarge.inter(),
        labelMedium = t.labelMedium.inter(),
        labelSmall = t.labelSmall.inter()
    )
}

/** Focus spacing: an 8-point grid. */
object FocusSpace {
    val xs = 4.dp
    val s = 8.dp
    val m = 16.dp
    val l = 24.dp
    val xl = 32.dp
}
