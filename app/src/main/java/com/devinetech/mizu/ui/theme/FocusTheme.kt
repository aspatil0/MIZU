package com.devinetech.mizu.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.devinetech.mizu.R

/*
 * The Pro style (saved as AppStyle.FOCUS, shown as "Pro"), "Calm Pro": airy and quiet. Every
 * screen sits on a soft full-screen gradient (a light "Sky" or a dark "Deep Ocean", drawn by
 * mizuBackdrop), cards are frosted glass with no borders, numbers are big and thin, and there's one
 * water accent. MizuTheme switches the shared MizuColors, fonts and shapes to these, so every screen
 * follows without its own checks. Screens made only for Pro live in ui/focus.
 *
 * Text contrast is at least 4.5 on the gradients and on glass (CalmContrastTest checks it). That's
 * why some colours are a shade deeper than the design: the secondary text, the link, the button
 * and the "goal reached" green. The water gradient is for fills only, never behind small text.
 */

/** The water accent, and the few fixed colours Pro uses. */
object FocusAccents {
    /** The water: light theme gradient (deep to bright), and the dark theme's aqua. */
    val Water = Color(0xFF2F7BFF)
    val WaterBright = Color(0xFF5AB8FF)
    val Aqua = Color(0xFF7FD3F0)

    /** The light theme's main button (white text reads on it: 5.3 to 1). */
    val ButtonLight = Color(0xFF1F64E0)

    /** Older names, kept so nothing points at a colour that's gone. Pro has no orange now. */
    val AquaLight = Water
    val Blue = Water
    val Orange = ButtonLight
    val OnOrange = Color(0xFFFFFFFF)

    /** "Goal reached", the only other colour: soft green. */
    val Calm = Color(0xFF4CC38A)
}

/** Light "Sky": #8EC5FF at the top, through #C9DEFF, to a soft pink #F6D8EC at the bottom. */
internal val FocusLight = MizuPalette(
    isDark = false, focus = true,
    bgTop = Color(0xFF8EC5FF), bg = Color(0xFFC9DEFF), bgBottom = Color(0xFFF6D8EC),
    // Glass: white at 62 %. Selected glass is brighter; insets are fainter.
    card = Color(0x9EFFFFFF), cardHi = Color(0xE6FFFFFF), inset = Color(0x66FFFFFF),
    line = Color(0x1F0D2340), track = Color(0x290D2340),
    text = Color(0xFF0D2340), muted = Color(0xFF2E4C76), link = Color(0xFF163F94),
    accent = FocusAccents.Water, accent2 = FocusAccents.WaterBright,
    button = FocusAccents.ButtonLight, onButton = Color(0xFFFFFFFF),
    amberText = Color(0xFF0D2340), amberSoft = Color(0x9EFFFFFF), amberLine = Color(0x00FFFFFF),
    red = Color(0xFFB3261E), pink = Color(0xFFB83266), violet = Color(0xFF7443CE), bronze = Color(0xFF925527),
    success = Color(0xFF0C5536),
    silhouette = Color(0x660D2340), shadow = Color(0xFF1F3B66),
    wood = Color(0xFFF0CFA3), woodEdge = Color(0xFFC99462),
    woodEmpty = Color(0xFFFBEBD3), woodText = Color(0xFF7A4B20),
    sheet = Color(0xFFF4F8FF)
)

/** Dark "Deep Ocean": #2E5566 at the top, through #1B3644, to #0E1C25 at the bottom. */
internal val FocusDark = MizuPalette(
    isDark = true, focus = true,
    bgTop = Color(0xFF2E5566), bg = Color(0xFF1B3644), bgBottom = Color(0xFF0E1C25),
    // Glass: white at 7 %; selected at 16 %.
    card = Color(0x12FFFFFF), cardHi = Color(0x29FFFFFF), inset = Color(0x0DFFFFFF),
    line = Color(0x1FFFFFFF), track = Color(0x24FFFFFF),
    text = Color(0xFFEAF3F7), muted = Color(0xFFC8D8E0), link = FocusAccents.Aqua,
    accent = FocusAccents.Aqua, accent2 = Color(0xFF4FB6E0),
    // The main button is light with dark text.
    button = Color(0xFFEAF3F7), onButton = Color(0xFF0D2340),
    amberText = Color(0xFFEAF3F7), amberSoft = Color(0x12FFFFFF), amberLine = Color(0x00FFFFFF),
    red = Color(0xFFFF8A80), pink = Color(0xFFFF8FA3), violet = Color(0xFFB79CFF), bronze = Color(0xFFE0A67A),
    success = Color(0xFF93E8C0),
    silhouette = Color(0x33FFFFFF), shadow = Color(0xFF000000),
    wood = Color(0xFF3A2414), woodEdge = Color(0xFF6B3F1F),
    woodEmpty = Color(0xFF24170C), woodText = Color(0xFFC9A27A),
    sheet = Color(0xFF1B3644)
)

private val interWeights = listOf(
    FontWeight.Light, FontWeight.Normal, FontWeight.Medium, FontWeight.SemiBold, FontWeight.Bold, FontWeight.ExtraBold
)

/**
 * Inter, for everything in Pro. Variable, under the SIL Open Font License (see /licenses). Drawn no
 * heavier than Medium (500), whatever a screen asks for: Calm Pro has no bold text.
 */
val ProFont: FontFamily = family(R.font.inter, interWeights, heaviest = 500)

/** Tabular figures, so numbers don't jump about as they change. */
const val TABULAR = "tnum"

/** Big numbers in Pro: Inter Light (300) with tabular figures, 1.5 % tight. */
fun focusNumber(size: Int) = TextStyle(
    fontFamily = ProFont, fontWeight = FontWeight.Light, fontSize = size.sp,
    fontFeatureSettings = TABULAR, letterSpacing = (-0.015).em
)

/** Pro's text sizes: titles 22 (regular), body 15, captions 12, and the thin hero numbers ([focusNumber]). */
internal val FocusTypography: Typography = Typography().let { t ->
    fun TextStyle.inter(size: Int? = null, tight: Boolean = false) = copy(
        fontFamily = ProFont, fontFeatureSettings = TABULAR,
        fontSize = size?.sp ?: fontSize,
        letterSpacing = if (tight) (-0.3).sp else 0.sp
    )
    Typography(
        displayLarge = t.displayLarge.inter(tight = true),
        displayMedium = t.displayMedium.inter(tight = true),
        displaySmall = t.displaySmall.inter(tight = true),
        headlineLarge = t.headlineLarge.inter(tight = true),
        headlineMedium = t.headlineMedium.inter(tight = true),
        headlineSmall = t.headlineSmall.inter(tight = true),
        titleLarge = t.titleLarge.inter(size = 22, tight = true),
        titleMedium = t.titleMedium.inter(),
        titleSmall = t.titleSmall.inter(),
        bodyLarge = t.bodyLarge.inter(size = 15),
        bodyMedium = t.bodyMedium.inter(),
        bodySmall = t.bodySmall.inter(size = 12),
        labelLarge = t.labelLarge.inter(),
        labelMedium = t.labelMedium.inter(),
        labelSmall = t.labelSmall.inter(size = 12)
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
