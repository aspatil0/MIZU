package com.devinetech.mizu.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.devinetech.mizu.data.Buddies
import com.devinetech.mizu.ui.characters.CharacterCanvas
import com.devinetech.mizu.ui.theme.HeadingFont
import com.devinetech.mizu.ui.theme.MizuColors
import com.devinetech.mizu.ui.theme.MizuShapes
import com.devinetech.mizu.ui.theme.Space

val ProGold = Color(0xFFFFD35C)
val ProGradient: Brush = Brush.linearGradient(listOf(Color(0xFFFFE9A8), Color(0xFFFFC94D), Color(0xFFFF9F5A)))

@Composable
fun ProBadge(modifier: Modifier = Modifier) {
    Text(
        "PRO",
        modifier = modifier
            .clip(MizuShapes.Pill)
            .background(ProGradient)
            .padding(horizontal = 8.dp, vertical = 2.dp),
        color = MizuColors.AmberInk, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold,
        letterSpacing = 0.8.sp, maxLines = 1
    )
}

/** Any button that opens the paywall. */
@Composable
fun ProButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Button(
        onClick = onClick,
        modifier = modifier.fillMaxWidth().heightIn(min = 50.dp),
        shape = MizuShapes.Control,
        colors = ButtonDefaults.buttonColors(containerColor = ProGold, contentColor = MizuColors.AmberInk)
    ) { Text(text, fontWeight = FontWeight.SemiBold, fontSize = 16.sp) }
}

/** The Mizu Pro card at the top of Settings. */
@Composable
fun ProBanner(isPro: Boolean, onOpen: () -> Unit) {
    GlassSurface(
        color = Color(0xFF2B2436),
        border = BorderStroke(1.5.dp, ProGradient),
        onClick = if (isPro) null else onOpen
    ) {
        Row(
            Modifier.padding(Space.l),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Space.m)
        ) {
            CharacterCanvas(Buddies.byId("mizu_legend"), 1f, Modifier.height(64.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    "Mizu Pro", color = ProGold, fontSize = 20.sp,
                    fontFamily = HeadingFont, fontWeight = FontWeight.SemiBold
                )
                Text(
                    if (isPro) "Active. Thank you for supporting Mizu!"
                    else "All 60 buddies, Tree and Body themes, and more",
                    color = MizuColors.Text, fontSize = 14.sp
                )
            }
        }
    }
}

/** Shown on Ranks instead of the discipline score when Pro isn't unlocked. */
@Composable
fun DisciplineLocked(onPro: () -> Unit) {
    MizuCard {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Space.s)
        ) {
            SectionLabel("Discipline score")
            ProBadge()
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Space.l)
        ) {
            Box(Modifier.size(84.dp), contentAlignment = Alignment.Center) {
                // Only decoration: an empty ring, so it can't be mistaken for a real score.
                Canvas(Modifier.fillMaxSize()) {
                    val stroke = 9.dp.toPx()
                    drawArc(
                        MizuColors.Line, 0f, 360f, false,
                        Offset(stroke / 2, stroke / 2), Size(size.width - stroke, size.height - stroke),
                        style = Stroke(stroke, cap = StrokeCap.Round)
                    )
                }
                Icon(Icons.Filled.Lock, contentDescription = null, tint = ProGold, modifier = Modifier.size(28.dp))
            }
            Text(
                "See how steady your routine is: logging, meals on time and streak in one score, with a 7-day trend.",
                color = MizuColors.Muted, fontSize = 15.sp, modifier = Modifier.weight(1f)
            )
        }
        ProButton("See Mizu Pro", onPro)
    }
}
