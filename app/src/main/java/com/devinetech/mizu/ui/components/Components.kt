package com.devinetech.mizu.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.devinetech.mizu.ui.theme.MizuColors
import kotlin.random.Random

@Composable
fun MizuCard(
    modifier: Modifier = Modifier,
    color: Color = MizuColors.Card,
    border: Color? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        color = color,
        border = border?.let { BorderStroke(1.dp, it) }
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp), content = content)
    }
}

@Composable
fun SectionLabel(text: String, modifier: Modifier = Modifier) {
    Text(
        text.uppercase(),
        modifier = modifier,
        color = MizuColors.Muted,
        fontSize = 12.sp,
        fontWeight = FontWeight.ExtraBold,
        letterSpacing = 1.sp
    )
}

/** Pill-style segmented control. */
@Composable
fun SegmentedTabs(options: List<String>, selected: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(MizuColors.Card)
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        options.forEachIndexed { i, label ->
            val bg by animateColorAsState(if (i == selected) MizuColors.Aqua else Color.Transparent, label = "segBg")
            val fg by animateColorAsState(if (i == selected) MizuColors.Bg else MizuColors.Muted, label = "segFg")
            Surface(
                onClick = { onSelect(i) },
                modifier = Modifier.weight(1f).height(44.dp),
                shape = RoundedCornerShape(10.dp),
                color = bg
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(label, color = fg, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp)
                }
            }
        }
    }
}

/** Grid of equal choice buttons. */
@Composable
fun <T> ChoiceRow(options: List<T>, selected: T, label: (T) -> String, onSelect: (T) -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        options.forEach { opt ->
            val on = opt == selected
            Surface(
                onClick = { onSelect(opt) },
                modifier = Modifier.weight(1f).height(48.dp),
                shape = RoundedCornerShape(14.dp),
                color = if (on) MizuColors.Aqua else MizuColors.Card,
                border = BorderStroke(1.dp, if (on) MizuColors.Aqua else MizuColors.Line)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        label(opt),
                        color = if (on) MizuColors.Bg else MizuColors.Text,
                        fontWeight = FontWeight.ExtraBold,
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
        shape = RoundedCornerShape(14.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = MizuColors.Aqua,
            unfocusedBorderColor = MizuColors.Line,
            focusedContainerColor = MizuColors.Card,
            unfocusedContainerColor = MizuColors.Card,
            focusedLabelColor = MizuColors.Aqua,
            unfocusedLabelColor = MizuColors.Muted,
            cursorColor = MizuColors.Aqua
        )
    )
}

@Composable
fun ProgressBar(progress: Float, color: Color, modifier: Modifier = Modifier, height: Int = 8) {
    val p by animateFloatAsState(progress.coerceIn(0f, 1f), tween(700), label = "bar")
    Box(
        modifier
            .fillMaxWidth()
            .height(height.dp)
            .clip(RoundedCornerShape(50))
            .background(MizuColors.Line)
    ) {
        Box(
            Modifier
                .fillMaxWidth(p)
                .height(height.dp)
                .clip(RoundedCornerShape(50))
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
        drawPath(cup, Color.White.copy(alpha = 0.18f))
        drawPath(liquid, color)
        drawRect(Color.White.copy(alpha = 0.35f), Offset(w * 0.30f, h * 0.44f), Size(w * 0.06f, h * 0.36f))
    }
}

private data class Piece(val x: Float, val delay: Float, val rot: Float, val speed: Float, val drift: Float, val color: Color)

private val confettiColors = listOf(
    MizuColors.Aqua, MizuColors.Amber, MizuColors.Red, Color(0xFFB79CFF), Color(0xFF7FD99A), Color.White
)

/** One-shot confetti rain. */
@Composable
fun Confetti(modifier: Modifier = Modifier) {
    val progress = remember { Animatable(0f) }
    LaunchedEffect(Unit) { progress.animateTo(1f, tween(2600, easing = LinearEasing)) }
    val pieces = remember {
        List(80) { i ->
            val r = Random(i * 31 + 7)
            Piece(
                x = r.nextFloat(),
                delay = r.nextFloat() * 0.5f,
                rot = r.nextFloat() * 360f,
                speed = 0.8f + r.nextFloat() * 0.7f,
                drift = (r.nextFloat() - 0.5f) * 0.25f,
                color = confettiColors[i % confettiColors.size]
            )
        }
    }
    Canvas(modifier) {
        val t = progress.value
        pieces.forEach { pc ->
            val y = (t * 1.5f * pc.speed - pc.delay - 0.05f) * size.height
            if (y < -20f || y > size.height + 20f) return@forEach
            val x = (pc.x + pc.drift * t) * size.width
            rotate(pc.rot + t * 720f * pc.speed, Offset(x, y)) {
                drawRect(
                    pc.color.copy(alpha = (1f - t * 0.5f).coerceIn(0f, 1f)),
                    Offset(x - 5f, y - 9f),
                    Size(10f, 18f)
                )
            }
        }
    }
}
