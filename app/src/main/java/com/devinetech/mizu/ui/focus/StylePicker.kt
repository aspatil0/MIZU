package com.devinetech.mizu.ui.focus

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
 * colours, so each looks like its own style whichever is showing now.
 */
@Composable
fun StylePicker(selected: AppStyle, onSelect: (AppStyle) -> Unit, modifier: Modifier = Modifier) {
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
                    if (style == AppStyle.FOCUS) FocusPreview() else PlayfulPreview()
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

/** A tiny dark Pro screen: a ring, a few bars, and today in orange. */
@Composable
private fun FocusPreview() {
    Box(
        Modifier
            .size(width = 96.dp, height = 116.dp)
            .clip(PreviewShape)
            .background(Color(0xFF050608))
            .clearAndSetSemantics {}
            .drawBehind {
                val stroke = 6.dp.toPx()
                val r = size.width * 0.28f
                val c = Offset(size.width / 2, size.height * 0.38f)
                drawCircle(Color(0xFF1D232C), r, c, style = Stroke(stroke))
                drawArc(
                    Brush.sweepGradient(listOf(FocusAccents.Aqua, FocusAccents.Blue), c), -90f, 250f, false,
                    Offset(c.x - r, c.y - r), Size(r * 2, r * 2), style = Stroke(stroke, cap = StrokeCap.Round)
                )
                val bars = listOf(0.4f, 0.7f, 0.55f, 0.9f, 0.3f)
                val w = size.width * 0.09f
                val left = size.width * 0.22f
                bars.forEachIndexed { i, h ->
                    val bh = size.height * 0.16f * h
                    drawRoundRect(
                        if (i == 3) FocusAccents.Orange else FocusAccents.Aqua.copy(alpha = 0.55f),
                        Offset(left + i * w * 1.5f, size.height * 0.88f - bh), Size(w, bh), CornerRadius(w / 2)
                    )
                }
            }
    )
}

/** A tiny sunny Playful screen with Mizu. */
@Composable
private fun PlayfulPreview() {
    Box(
        Modifier
            .size(width = 96.dp, height = 116.dp)
            .clip(PreviewShape)
            .background(Brush.verticalGradient(listOf(Color(0xFFBFE6FF), Color(0xFFEAF6FF))))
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
