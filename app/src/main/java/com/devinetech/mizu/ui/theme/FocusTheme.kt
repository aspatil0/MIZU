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
 * The Pro style (saved as AppStyle.FOCUS, shown as "Pro"): premium and high-energy, with true
 * black or airy blue-white, electric water blue, and orange for streaks, main buttons and
 * celebrations. MizuTheme switches the shared MizuColors, fonts and shapes to these, so every
 * screen follows without its own checks. Screens made only for Pro live in ui/focus.
 *
 * Text contrast is at least 4.5 everywhere. White on the orange is only 2.6, so buttons carry
 * dark ink instead. The light theme's water blue (#0A74DA) is for fills and bars; its text uses
 * the deeper link colour.
 */

/** The water's blues and the orange accent. */
object FocusAccents {
    /** The water, bright end (dark theme) and deep end. */
    val Aqua = Color(0xFF3D8BFF)
    val AquaLight = Color(0xFF0A74DA)
    val Blue = Color(0xFF1F6BFF)

    /** Streaks, main buttons and celebrations, in both themes. */
    val Orange = Color(0xFFFF7A1A)

    /** Text on the orange. */
    val OnOrange = Color(0xFF1A0B00)
}

internal val FocusDark = MizuPalette(
    isDark = true, focus = true,
    bgTop = Color(0xFF050608), bg = Color(0xFF050608), bgBottom = Color(0xFF050608),
    card = Color(0xFF101318), cardHi = Color(0xFF171B22), inset = Color(0xFF171B22),
    line = Color(0xFF1D232C), track = Color(0xFF1D232C),
    text = Color(0xFFF2F5F9), muted = Color(0xFF8A94A3), link = FocusAccents.Aqua,
    accent = FocusAccents.Aqua, accent2 = FocusAccents.Blue,
    button = FocusAccents.Orange, onButton = FocusAccents.OnOrange,
    amberText = FocusAccents.Orange, amberSoft = Color(0xFF2A1606), amberLine = Color(0xFF5A2E0C),
    red = Color(0xFFFF4D5E), pink = Color(0xFFFF8FA3), violet = Color(0xFFB79CFF), bronze = Color(0xFFE0A67A),
    success = Color(0xFF2EE6A6),
    silhouette = Color(0xFF171B22), shadow = Color(0xFF000000),
    wood = Color(0xFF3A2414), woodEdge = Color(0xFF6B3F1F),
    woodEmpty = Color(0xFF24170C), woodText = Color(0xFFC9A27A)
)

internal val FocusLight = MizuPalette(
    isDark = false, focus = true,
    bgTop = Color(0xFFF2F7FC), bg = Color(0xFFF2F7FC), bgBottom = Color(0xFFF2F7FC),
    card = Color(0xFFFFFFFF), cardHi = Color(0xFFDDEBFA), inset = Color(0xFFEEF4FB),
    line = Color(0xFFE3EAF3), track = Color(0xFFE3EAF3),
    text = Color(0xFF0B1F3A), muted = Color(0xFF5B6B80), link = Color(0xFF0A66C2),
    accent = FocusAccents.AquaLight, accent2 = Color(0xFF2F8BEA),
    button = FocusAccents.Orange, onButton = FocusAccents.OnOrange,
    amberText = Color(0xFF9C4508), amberSoft = Color(0xFFFFE9D6), amberLine = Color(0xFFFFD2AE),
    red = Color(0xFFC8282E), pink = Color(0xFFB83266), violet = Color(0xFF7443CE), bronze = Color(0xFF925527),
    success = Color(0xFF1B7F55),
    silhouette = Color(0xFFDDEBFA), shadow = Color(0xFF0B1F3A),
    wood = Color(0xFFF0CFA3), woodEdge = Color(0xFFC99462),
    woodEmpty = Color(0xFFFBEBD3), woodText = Color(0xFF7A4B20)
)

private val soraWeights = listOf(
    FontWeight.Normal, FontWeight.Medium, FontWeight.SemiBold, FontWeight.Bold, FontWeight.ExtraBold
)

/** Sora, for everything in Pro. Variable, under the SIL Open Font License (see /licenses). */
val ProFont: FontFamily = family(R.font.sora, soraWeights)

/** Tabular figures, so numbers don't jump about as they change. */
const val TABULAR = "tnum"

/** Big numbers in Pro: Sora SemiBold with tabular figures, set a little tight. */
fun focusNumber(size: Int) = TextStyle(
    fontFamily = ProFont, fontWeight = FontWeight.SemiBold, fontSize = size.sp,
    fontFeatureSettings = TABULAR, letterSpacing = (-size / 44f).sp
)

/** Pro's text sizes: titles 22, body 15, captions 12, and the 44 sp hero number ([focusNumber]). */
internal val FocusTypography: Typography = Typography().let { t ->
    fun TextStyle.sora(size: Int? = null, tight: Boolean = false) = copy(
        fontFamily = ProFont, fontFeatureSettings = TABULAR,
        fontSize = size?.sp ?: fontSize,
        letterSpacing = if (tight) (-0.3).sp else 0.sp
    )
    Typography(
        displayLarge = t.displayLarge.sora(tight = true),
        displayMedium = t.displayMedium.sora(tight = true),
        displaySmall = t.displaySmall.sora(tight = true),
        headlineLarge = t.headlineLarge.sora(tight = true),
        headlineMedium = t.headlineMedium.sora(tight = true),
        headlineSmall = t.headlineSmall.sora(tight = true),
        titleLarge = t.titleLarge.sora(size = 22, tight = true),
        titleMedium = t.titleMedium.sora(),
        titleSmall = t.titleSmall.sora(),
        bodyLarge = t.bodyLarge.sora(size = 15),
        bodyMedium = t.bodyMedium.sora(),
        bodySmall = t.bodySmall.sora(size = 12),
        labelLarge = t.labelLarge.sora(),
        labelMedium = t.labelMedium.sora(),
        labelSmall = t.labelSmall.sora(size = 12)
    )
}

/** Pro spacing: a 4-point grid. */
object FocusSpace {
    val xs = 4.dp
    val s = 8.dp
    val m = 16.dp
    val l = 24.dp
    val xl = 32.dp
}
