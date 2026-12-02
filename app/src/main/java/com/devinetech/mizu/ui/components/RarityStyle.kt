package com.devinetech.mizu.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.devinetech.mizu.data.Rarity
import com.devinetech.mizu.data.nameRes
import com.devinetech.mizu.ui.theme.MizuColors
import com.devinetech.mizu.ui.theme.MizuShapes

/** How a rarity looks everywhere: its glow colour, card frame, background and text colour. */
class RarityStyle(val glow: Color, private val lightText: Color, frameColors: List<Color>) {
    /** The rarity's colour for text on cards. [glow] is too pale to read on white. */
    val text: Color get() = if (MizuColors.isDark) glow else lightText

    val frame: Brush = Brush.linearGradient(frameColors)
    val frameDim: Brush = Brush.linearGradient(frameColors.map { it.copy(alpha = 0.28f) })
    val card: Brush = Brush.verticalGradient(
        0f to glow.copy(alpha = 0.26f), 0.6f to glow.copy(alpha = 0.07f), 1f to Color.Transparent
    )
}

private val Common = RarityStyle(
    Color(0xFF9CC3E6), Color(0xFF4C6A88), listOf(Color(0xFF8FB3D4), Color(0xFF4F6E90), Color(0xFF8FB3D4))
)
private val Rare = RarityStyle(
    Color(0xFF4FB4FF), Color(0xFF1763CF), listOf(Color(0xFF8CE3FF), Color(0xFF2F7DE8), Color(0xFF8CE3FF))
)
private val Epic = RarityStyle(
    Color(0xFFC586FF), Color(0xFF8337CE), listOf(Color(0xFFF0B8FF), Color(0xFF8A4DF0), Color(0xFFFF9AE0))
)
private val Legendary = RarityStyle(
    Color(0xFFFFC94D), Color(0xFF8A5000),
    listOf(Color(0xFFFFF1B8), Color(0xFFFFA726), Color(0xFFFFE27A), Color(0xFFFF8A3D), Color(0xFFFFF1B8))
)

val Rarity.style: RarityStyle
    get() = when (this) {
        Rarity.COMMON -> Common
        Rarity.RARE -> Rare
        Rarity.EPIC -> Epic
        Rarity.LEGENDARY -> Legendary
    }

@Composable
fun RarityTag(
    rarity: Rarity,
    modifier: Modifier = Modifier,
    dim: Boolean = false,
    fontSize: TextUnit = 10.sp,
    color: Color = rarity.style.text
) {
    val style = rarity.style
    Text(
        stringResource(rarity.nameRes).uppercase(),
        modifier = modifier
            .clip(MizuShapes.Pill)
            .background(style.glow.copy(alpha = if (dim) 0.08f else 0.18f))
            .padding(horizontal = 8.dp, vertical = 2.dp),
        color = if (dim) MizuColors.Muted else color,
        fontSize = fontSize,
        fontWeight = FontWeight.ExtraBold,
        letterSpacing = 0.6.sp,
        maxLines = 1
    )
}
