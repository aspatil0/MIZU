package com.devinetech.mizu.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

object MizuColors {
    val Bg = Color(0xFF0E1A2B)
    val Nav = Color(0xFF0A1422)
    val Card = Color(0xFF16263B)
    val CardHi = Color(0xFF1B3350)
    val Line = Color(0xFF243954)
    val Text = Color(0xFFEAF2FA)
    val Muted = Color(0xFF9FB3C8)
    val Aqua = Color(0xFF4FD6E8)
    val AquaDeep = Color(0xFF2FB5CC)
    val Amber = Color(0xFFFFB84D)
    val AmberInk = Color(0xFF2A1A08)
    val Red = Color(0xFFE5484D)
    val Silhouette = Color(0xFF2A3B52)
    val Scrim = Color(0xD9060D18)
    val Wood = Color(0xFF3A2414)
    val WoodEdge = Color(0xFF6B3F1F)
}

private val scheme = darkColorScheme(
    primary = MizuColors.Aqua,
    onPrimary = MizuColors.Bg,
    secondary = MizuColors.Amber,
    onSecondary = MizuColors.AmberInk,
    background = MizuColors.Bg,
    onBackground = MizuColors.Text,
    surface = MizuColors.Card,
    onSurface = MizuColors.Text,
    surfaceVariant = MizuColors.CardHi,
    onSurfaceVariant = MizuColors.Muted,
    surfaceContainer = MizuColors.Card,
    surfaceContainerHigh = MizuColors.CardHi,
    surfaceContainerLow = MizuColors.Card,
    outline = MizuColors.Line,
    error = MizuColors.Red
)

@Composable
fun MizuTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = scheme, typography = Typography(), content = content)
}
