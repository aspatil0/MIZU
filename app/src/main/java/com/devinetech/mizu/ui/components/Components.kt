package com.devinetech.mizu.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.devinetech.mizu.ui.theme.MizuColors
import com.devinetech.mizu.ui.theme.MizuShapes
import com.devinetech.mizu.ui.theme.Space

@Composable
fun MizuCard(
    modifier: Modifier = Modifier,
    color: Color = MizuColors.Card,
    border: Color? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    GlassSurface(modifier, color = color, border = border?.let { BorderStroke(1.5.dp, it) }) {
        Column(
            Modifier.fillMaxWidth().padding(Space.l),
            verticalArrangement = Arrangement.spacedBy(Space.m),
            content = content
        )
    }
}

/** A card's small label. Playful: CAPITALS. Pro: sentence case, as Calm Pro has no capitals. */
@Composable
fun SectionLabel(text: String, modifier: Modifier = Modifier) {
    val pro = MizuColors.isFocus
    Text(
        if (pro) text else text.uppercase(),
        modifier = modifier,
        color = MizuColors.Muted,
        fontSize = if (pro) 14.sp else 12.sp,
        fontWeight = if (pro) FontWeight.Medium else FontWeight.ExtraBold,
        letterSpacing = if (pro) 0.sp else 1.sp
    )
}

/** Pro's selected pill: white in the light theme, white at 16 % in the dark. */
val proPicked: Color get() = if (MizuColors.isDark) Color(0x29FFFFFF) else Color.White

/** Pill-style segmented control. In Pro, a glass pill with the selected option in a white pill. */
@Composable
fun SegmentedTabs(
    options: List<String>, selected: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier,
    track: Color = if (MizuColors.isFocus) MizuColors.Inset else MizuColors.Card,
    picked: Color = if (MizuColors.isFocus) proPicked else MizuColors.Button,
    onPicked: Color = if (MizuColors.isFocus) MizuColors.Text else MizuColors.OnButton,
    other: Color = MizuColors.Muted
) {
    val haptics = rememberHaptics()
    val pro = MizuColors.isFocus
    val shape = if (pro) MizuShapes.Pill else MizuShapes.Control
    Row(
        modifier
            .fillMaxWidth()
            .clip(shape)
            .background(track)
            .padding(Space.xs)
            .selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(Space.xs)
    ) {
        options.forEachIndexed { i, label ->
            val bg by animateColorAsState(if (i == selected) picked else Color.Transparent, label = "segBg")
            val fg by animateColorAsState(if (i == selected) onPicked else other, label = "segFg")
            Surface(
                selected = i == selected,
                onClick = {
                    if (i != selected) haptics.tick()
                    onSelect(i)
                },
                modifier = Modifier.weight(1f).heightIn(min = 44.dp).semantics { role = Role.Tab },
                shape = if (pro) MizuShapes.Pill else RoundedCornerShape(12.dp),
                color = bg
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        label, color = fg, fontWeight = if (pro) FontWeight.Medium else FontWeight.ExtraBold, fontSize = 15.sp,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

/** Grid of equal choice buttons. */
@Composable
fun <T> ChoiceRow(options: List<T>, selected: T, label: (T) -> String, onSelect: (T) -> Unit) {
    val haptics = rememberHaptics()
    val pro = MizuColors.isFocus
    Row(Modifier.fillMaxWidth().selectableGroup(), horizontalArrangement = Arrangement.spacedBy(Space.s)) {
        options.forEach { opt ->
            val on = opt == selected
            Surface(
                selected = on,
                onClick = {
                    if (!on) haptics.tick()
                    onSelect(opt)
                },
                modifier = Modifier.weight(1f).heightIn(min = 48.dp).semantics { role = Role.RadioButton },
                shape = if (pro) MizuShapes.Pill else MizuShapes.Control,
                color = when {
                    pro && on -> proPicked
                    pro -> MizuColors.Inset
                    on -> MizuColors.Button
                    else -> MizuColors.Card
                },
                // Pro's pills are glass, with no border.
                border = if (pro) null else BorderStroke(1.dp, if (on) MizuColors.Button else MizuColors.Line)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        label(opt),
                        modifier = Modifier.padding(Space.xs),
                        color = if (on && !pro) MizuColors.OnButton else MizuColors.Text,
                        fontWeight = if (pro) FontWeight.Medium else FontWeight.ExtraBold,
                        fontSize = 14.sp,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

@Composable
fun MizuField(
    label: String,
    value: String,
    onChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    keyboard: KeyboardType = KeyboardType.Number
) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        modifier = modifier,
        label = { Text(label) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = keyboard),
        shape = MizuShapes.Control,
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = MizuColors.Accent,
            unfocusedBorderColor = MizuColors.Line,
            focusedContainerColor = MizuColors.Card,
            unfocusedContainerColor = MizuColors.Card,
            focusedLabelColor = MizuColors.Link,
            unfocusedLabelColor = MizuColors.Muted,
            cursorColor = MizuColors.Accent
        )
    )
}

@Composable
fun ProgressBar(
    progress: Float,
    color: Color,
    modifier: Modifier = Modifier,
    height: Int = 8,
    track: Color = MizuColors.Track
) {
    val p by animateFloatAsState(progress.coerceIn(0f, 1f), tween(700), label = "bar")
    Box(
        modifier
            .fillMaxWidth()
            .height(height.dp)
            .clip(MizuShapes.Pill)
            .background(track)
    ) {
        Box(
            Modifier
                .fillMaxWidth(p)
                .height(height.dp)
                .clip(MizuShapes.Pill)
                .background(color)
        )
    }
}

/** Little cup drawn in code, filled with the drink's colour. */
@Composable
fun CupIcon(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        val cup = Path().apply {
            moveTo(w * 0.18f, h * 0.12f); lineTo(w * 0.82f, h * 0.12f)
            lineTo(w * 0.72f, h * 0.92f); lineTo(w * 0.28f, h * 0.92f); close()
        }
        val liquid = Path().apply {
            moveTo(w * 0.225f, h * 0.38f); lineTo(w * 0.775f, h * 0.38f)
            lineTo(w * 0.72f, h * 0.92f); lineTo(w * 0.28f, h * 0.92f); close()
        }
        drawPath(cup, if (MizuColors.isDark) Color.White.copy(alpha = 0.18f) else Color(0xFFC3DCF5))
        drawPath(liquid, color)
        drawRect(Color.White.copy(alpha = 0.35f), Offset(w * 0.30f, h * 0.44f), Size(w * 0.06f, h * 0.36f))
    }
}
