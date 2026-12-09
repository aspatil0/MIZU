package com.devinetech.mizu.ui.focus

import androidx.compose.foundation.Image
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.graphics.graphicsLayer
import com.devinetech.mizu.data.AppTheme
import com.devinetech.mizu.data.LookChoice
import com.devinetech.mizu.data.StartIcon
import com.devinetech.mizu.data.LivingState
import com.devinetech.mizu.data.nameRes
import com.devinetech.mizu.ui.components.ChoiceRow
import com.devinetech.mizu.ui.components.LivingImage
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.devinetech.mizu.R
import com.devinetech.mizu.data.AppStyle
import com.devinetech.mizu.data.Buddies
import com.devinetech.mizu.ui.characters.CharacterCanvas
import com.devinetech.mizu.ui.theme.FocusAccents
import com.devinetech.mizu.ui.theme.MizuColors
import com.devinetech.mizu.ui.theme.MizuShapes

/** The name and one-line description of each style, as the picker and Settings show them. */
@Composable
fun AppStyle.title(): String = stringResource(if (this == AppStyle.FOCUS) R.string.style_focus else R.string.style_playful)

@Composable
fun AppStyle.blurb(): String = stringResource(if (this == AppStyle.FOCUS) R.string.style_focus_sub else R.string.style_playful_sub)

/**
 * "Choose your style": two large cards with a small preview of each. Previews use fixed
 * colours, so each looks like its own style whichever is showing now. [dark] shows both previews
 * in light or dark; null shows each in its usual one (Pro dark, Playful light).
 */
@Composable
fun StylePicker(selected: AppStyle, onSelect: (AppStyle) -> Unit, modifier: Modifier = Modifier, dark: Boolean? = null) {
    Column(modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        AppStyle.entries.forEach { style ->
            val on = style == selected
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 140.dp)
                    .selectable(selected = on, role = Role.RadioButton, onClick = { onSelect(style) }),
                shape = MizuShapes.Card,
                color = if (on) MizuColors.CardHi else MizuColors.Card,
                contentColor = MizuColors.Text,
                border = BorderStroke(if (on) 2.dp else 1.dp, if (on) MizuColors.Accent else MizuColors.Line)
            ) {
                Row(
                    Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    if (style == AppStyle.FOCUS) FocusPreview(dark ?: true) else PlayfulPreview(dark ?: false)
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(style.title(), fontSize = 19.sp, fontWeight = FontWeight.SemiBold)
                        Text(style.blurb(), color = MizuColors.Muted, fontSize = 14.sp, lineHeight = 19.sp)
                    }
                    if (on) Icon(
                        painterResource(R.drawable.sym_check), null, tint = MizuColors.Link, modifier = Modifier.size(24.dp)
                    )
                }
            }
        }
    }
}

private val PreviewShape = RoundedCornerShape(14.dp)

/** A tiny Pro screen, dark or light: a ring, a few bars, and today in orange. */
@Composable
private fun FocusPreview(dark: Boolean) {
    Box(
        Modifier
            .size(width = 96.dp, height = 116.dp)
            .clip(PreviewShape)
            // Calm Pro's backdrops: the dark "Deep Ocean" or the light "Sky".
            .background(
                Brush.verticalGradient(
                    if (dark) listOf(Color(0xFF2E5566), Color(0xFF1B3644), Color(0xFF0E1C25))
                    else listOf(Color(0xFF8EC5FF), Color(0xFFC9DEFF), Color(0xFFF6D8EC))
                )
            )
            .clearAndSetSemantics {}
            .drawBehind {
                val stroke = 6.dp.toPx()
                val r = size.width * 0.28f
                val c = Offset(size.width / 2, size.height * 0.38f)
                drawCircle(Color.White.copy(alpha = if (dark) 0.12f else 0.5f), r, c, style = Stroke(stroke))
                drawArc(
                    if (dark) SolidColor(FocusAccents.Aqua) else Brush.sweepGradient(listOf(FocusAccents.Water, FocusAccents.WaterBright), c),
                    -90f, 250f, false,
                    Offset(c.x - r, c.y - r), Size(r * 2, r * 2), style = Stroke(stroke, cap = StrokeCap.Round)
                )
                val bars = listOf(0.4f, 0.7f, 0.55f, 0.9f, 0.3f)
                val w = size.width * 0.09f
                val left = size.width * 0.22f
                bars.forEachIndexed { i, h ->
                    val bh = size.height * 0.16f * h
                    drawRoundRect(
                        (if (dark) FocusAccents.Aqua else FocusAccents.Water).copy(alpha = if (i == 3) 1f else 0.4f),
                        Offset(left + i * w * 1.5f, size.height * 0.88f - bh), Size(w, bh), CornerRadius(w / 2)
                    )
                }
            }
    )
}

/** A tiny Playful screen with Mizu: a sunny sky, or a moonlit one in dark mode. */
@Composable
private fun PlayfulPreview(dark: Boolean) {
    Box(
        Modifier
            .size(width = 96.dp, height = 116.dp)
            .clip(PreviewShape)
            .background(
                Brush.verticalGradient(
                    if (dark) listOf(Color(0xFF0E1A3A), Color(0xFF1C2F5E)) else listOf(Color(0xFFBFE6FF), Color(0xFFEAF6FF))
                )
            )
            .clearAndSetSemantics {},
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            CharacterCanvas(Buddies.byId("mizu"), 0.65f, Modifier.height(76.dp))
            Spacer(Modifier.height(6.dp))
            Box(Modifier.width(56.dp).height(6.dp).clip(MizuShapes.Pill).background(Color(0xFF2F8CFF)))
        }
    }
}

/**
 * The sign-up's last step: the style, light or dark, and the app icon, so someone new sees how
 * the app can look. The previews follow the light or dark choice. All of it can be changed later
 * in Profile > Appearance.
 */
@Composable
fun LookPicker(choice: LookChoice, onChange: (LookChoice) -> Unit, modifier: Modifier = Modifier) {
    val dark = when (choice.theme) {
        AppTheme.DARK -> true
        AppTheme.LIGHT -> false
        else -> isSystemInDarkTheme()
    }
    Column(modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        StylePicker(choice.style, { onChange(choice.copy(style = it)) }, dark = dark)
        Text(stringResource(R.string.look_mode), color = MizuColors.Text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
        val themes = listOf(AppTheme.SYSTEM, AppTheme.LIGHT, AppTheme.DARK)
        val names = themes.associateWith { stringResource(it.nameRes) }
        ChoiceRow(themes, choice.theme, { names.getValue(it) }) { onChange(choice.copy(theme = it)) }
        Text(stringResource(R.string.icon_title), color = MizuColors.Text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
        Row(Modifier.fillMaxWidth().selectableGroup(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StartIcon.entries.forEach { icon ->
                StartIconChoice(icon, icon == choice.icon, Modifier.weight(1f)) { onChange(choice.copy(icon = icon)) }
            }
        }
        Text(stringResource(R.string.look_later), color = MizuColors.Muted, fontSize = 13.sp, lineHeight = 18.sp)
    }
}

@Composable
private fun StartIconChoice(icon: StartIcon, chosen: Boolean, modifier: Modifier, onChoose: () -> Unit) {
    val name = stringResource(
        when (icon) {
            StartIcon.PRO -> R.string.look_icon_pro
            StartIcon.MIZU -> R.string.icon_mizu
            StartIcon.LIVING -> R.string.icon_living
        }
    )
    Surface(
        modifier = modifier.selectable(selected = chosen, role = Role.RadioButton, onClick = onChoose),
        shape = MizuShapes.Control,
        color = if (chosen) MizuColors.CardHi else MizuColors.Card,
        contentColor = MizuColors.Text,
        border = BorderStroke(if (chosen) 2.dp else 1.dp, if (chosen) MizuColors.Accent else MizuColors.Line)
    ) {
        Column(
            Modifier.padding(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(Modifier.size(52.dp).clip(CircleShape).clearAndSetSemantics {}) {
                when (icon) {
                    StartIcon.LIVING -> LivingImage(LivingState.JOYFUL, Modifier.size(52.dp), CircleShape)
                    else -> {
                        if (icon == StartIcon.PRO) Image(painterResource(R.drawable.ic_focus_bg), null, Modifier.size(52.dp))
                        // The pictures leave a margin for the launcher's mask: zoom past it, as a launcher does.
                        Image(
                            painterResource(if (icon == StartIcon.PRO) R.drawable.ic_focus_fg else R.drawable.ic_launcher_fg), null,
                            Modifier.size(52.dp).graphicsLayer {
                                scaleX = 1.5f
                                scaleY = 1.5f
                            }
                        )
                    }
                }
            }
            Text(name, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
        }
    }
}
