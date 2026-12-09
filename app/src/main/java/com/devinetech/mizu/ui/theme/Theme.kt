package com.devinetech.mizu.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import com.devinetech.mizu.data.AppTheme

/**
 * Every colour that changes between light and dark. See [MizuColors] for what each is for.
 *
 * Text colours have a contrast of at least 4.5 on cards and on the background. Check any new
 * one before using it for text: bright blues and golds usually fail on white.
 */
class MizuPalette(
    val isDark: Boolean,
    /** The Focus style's colours (FocusTheme.kt): flat surfaces with thin borders, and no painted backdrop. */
    val focus: Boolean = false,
    val bgTop: Color, val bg: Color, val bgBottom: Color,
    val card: Color, val cardHi: Color, val inset: Color, val line: Color, val track: Color,
    val text: Color, val muted: Color, val link: Color,
    val accent: Color, val accent2: Color, val button: Color, val onButton: Color,
    val amberText: Color, val amberSoft: Color, val amberLine: Color,
    val red: Color, val pink: Color, val violet: Color, val bronze: Color,
    /** Text and icons for good news, such as a goal reached. */
    val success: Color,
    val silhouette: Color, val shadow: Color,
    val wood: Color, val woodEdge: Color, val woodEmpty: Color, val woodText: Color,
    /** An opaque surface for sheets, dialogs and menus, which can't be see-through glass. */
    val sheet: Color = card
)

private val Light = MizuPalette(
    isDark = false,
    bgTop = Color(0xFFEAF6FF), bg = Color(0xFFE1F1FF), bgBottom = Color(0xFFD6ECFF),
    card = Color(0xFFFFFFFF), cardHi = Color(0xFFE6F2FF), inset = Color(0xFFF0F7FF),
    line = Color(0xFFC8DDF3), track = Color(0xFFD9EAFC),
    text = Color(0xFF0B2A5B), muted = Color(0xFF486285), link = Color(0xFF1763CF),
    accent = Color(0xFF2F8CFF), accent2 = Color(0xFF5BC0FF),
    button = Color(0xFF1F6FE5), onButton = Color(0xFFFFFFFF),
    amberText = Color(0xFF935500), amberSoft = Color(0xFFFFF3DF), amberLine = Color(0xFFFFD79A),
    red = Color(0xFFBC2233), pink = Color(0xFFB83266), violet = Color(0xFF7443CE), bronze = Color(0xFF925527),
    success = Color(0xFF1B7F55),
    silhouette = Color(0xFFB9D0EA), shadow = Color(0xFF3B82D6),
    wood = Color(0xFFF0CFA3), woodEdge = Color(0xFFC99462),
    woodEmpty = Color(0xFFFBEBD3), woodText = Color(0xFF7A4B20)
)

private val Dark = MizuPalette(
    isDark = true,
    bgTop = Color(0xFF12233A), bg = Color(0xFF0E1A2B), bgBottom = Color(0xFF0B1524),
    card = Color(0xFF16263B), cardHi = Color(0xFF1B3350), inset = Color(0xFF0E1A2B),
    line = Color(0xFF2A4160), track = Color(0xFF1F4A5E),
    text = Color(0xFFEAF2FA), muted = Color(0xFF9FB3C8), link = Color(0xFF6BD9F0),
    accent = Color(0xFF4FC3F7), accent2 = Color(0xFF8DF3FF),
    button = Color(0xFF5BC0FF), onButton = Color(0xFF0B1D36),
    amberText = Color(0xFFFFB84D), amberSoft = Color(0xFF2A1F12), amberLine = Color(0xFF5A3E17),
    red = Color(0xFFFF7C84), pink = Color(0xFFFF8FA3), violet = Color(0xFFB79CFF), bronze = Color(0xFFE0A67A),
    success = Color(0xFF5FE0A6),
    silhouette = Color(0xFF2A3B52), shadow = Color(0xFF02060C),
    wood = Color(0xFF3A2414), woodEdge = Color(0xFF6B3F1F),
    woodEmpty = Color(0xFF24170C), woodText = Color(0xFFC9A27A)
)

/**
 * The colours in use now. They're backed by Compose state, so anything that reads one, even
 * while drawing, updates when the theme changes. Never copy one into a top-level `val`: it
 * would keep its old value. Use a getter instead.
 */
object MizuColors {
    internal var palette by mutableStateOf(Light)

    val isDark get() = palette.isDark

    /** The Focus style is showing. Prefer the shared colours to checking this. */
    val isFocus get() = palette.focus

    val BgTop get() = palette.bgTop
    val Bg get() = palette.bg
    val BgBottom get() = palette.bgBottom
    val Card get() = palette.card

    /** Bottom sheets, dialogs and menus: like [Card], but never see-through (Pro's cards are glass). */
    val Sheet get() = palette.sheet

    /** A selected or highlighted card. */
    val CardHi get() = palette.cardHi

    /** A row or chip inside a card. */
    val Inset get() = palette.inset
    val Line get() = palette.line

    /** The unfilled part of a ring or progress bar. */
    val Track get() = palette.track

    val Text get() = palette.text
    val Muted get() = palette.muted

    /** Coloured text. [Accent] is too light to read on white. */
    val Link get() = palette.link

    /** Rings, drops, icons and borders. Not for text. */
    val Accent get() = palette.accent
    val Accent2 get() = palette.accent2

    /** Filled buttons and selected chips, with [OnButton] for their text. */
    val Button get() = palette.button
    val OnButton get() = palette.onButton

    /** Gold fills, with [AmberInk] for text on them. */
    val Amber = Color(0xFFFFB84D)
    val AmberInk = Color(0xFF2A1A08)

    /** Gold text on cards and the background. */
    val AmberText get() = palette.amberText
    val AmberSoft get() = palette.amberSoft
    val AmberLine get() = palette.amberLine

    val Red get() = palette.red
    val Pink get() = palette.pink
    val Violet get() = palette.violet
    val Bronze get() = palette.bronze
    val Success get() = palette.success

    /** Dark text on any bright fill, such as a rarity colour or an avatar. */
    val Ink = Color(0xFF0B1D36)

    /** Text on scenes that are dark in both themes, such as the Legendary reveal. */
    val OnDark = Color(0xFFF2F7FD)

    val Silhouette get() = palette.silhouette
    val Shadow get() = palette.shadow
    val Scrim = Color(0xCC061630)

    val Wood get() = palette.wood
    val WoodEdge get() = palette.woodEdge
    val WoodEmpty get() = palette.woodEmpty
    val WoodText get() = palette.woodText
}

/** Whether a saved [theme] choice means dark right now. */
@Composable
fun isDarkTheme(theme: AppTheme): Boolean = when (theme) {
    AppTheme.LIGHT -> false
    AppTheme.DARK -> true
    AppTheme.SYSTEM -> isSystemInDarkTheme()
}

/**
 * The app's colours, fonts and shapes. [focus] picks the Focus style's (FocusTheme.kt), and
 * otherwise the Playful style's.
 */
@Composable
fun MizuTheme(dark: Boolean = false, focus: Boolean = false, content: @Composable () -> Unit) {
    // Set before anything below reads a colour, so the first frame is already right.
    val palette = when {
        focus && dark -> FocusDark
        focus -> FocusLight
        dark -> Dark
        else -> Light
    }
    if (MizuColors.palette !== palette) MizuColors.palette = palette

    val base = if (dark) darkColorScheme() else lightColorScheme()
    val scheme = base.copy(
        primary = palette.button,
        onPrimary = palette.onButton,
        primaryContainer = palette.cardHi,
        onPrimaryContainer = palette.text,
        secondary = MizuColors.Amber,
        onSecondary = MizuColors.AmberInk,
        tertiaryContainer = palette.cardHi,
        onTertiaryContainer = palette.text,
        background = palette.bg,
        onBackground = palette.text,
        surface = palette.sheet,
        onSurface = palette.text,
        surfaceVariant = palette.cardHi,
        onSurfaceVariant = palette.muted,
        surfaceContainerLowest = palette.sheet,
        surfaceContainerLow = palette.sheet,
        surfaceContainer = palette.sheet,
        surfaceContainerHigh = palette.cardHi,
        surfaceContainerHighest = palette.cardHi,
        outline = palette.line,
        outlineVariant = palette.line,
        error = palette.red
    )
    MaterialTheme(colorScheme = scheme, typography = if (focus) FocusTypography else MizuTypography) {
        LatinDigits(content)
    }
}
