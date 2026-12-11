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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.devinetech.mizu.R
import com.devinetech.mizu.data.Premium
import com.devinetech.mizu.ui.theme.MizuColors
import com.devinetech.mizu.ui.theme.MizuShapes
import com.devinetech.mizu.ui.theme.Space

val ProGold = Color(0xFFFFD35C)
val ProGradient: Brush = Brush.linearGradient(listOf(Color(0xFFFFC94D), Color(0xFFFFA63D), Color(0xFFFF8A4D)))

/** Like [ProGradient], but dark enough for large text on a light background. */
val ProTextBrush: Brush
    get() = if (MizuColors.isDark) ProGradient
    else Brush.linearGradient(listOf(Color(0xFFB86A00), Color(0xFFD0501C)))

/** A small gold tag, such as the package something needs. */
@Composable
fun GoldTag(text: String, modifier: Modifier = Modifier) {
    Text(
        text.uppercase(),
        modifier = modifier
            .clip(MizuShapes.Pill)
            .background(ProGradient)
            .padding(horizontal = 8.dp, vertical = 2.dp),
        color = MizuColors.AmberInk, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold,
        letterSpacing = 0.8.sp, maxLines = 1
    )
}

/** Any main button about packages. */
@Composable
fun ProButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Button(
        onClick = onClick,
        modifier = modifier.fillMaxWidth().heightIn(min = 54.dp),
        shape = MizuShapes.Control,
        colors = ButtonDefaults.buttonColors(containerColor = ProGold, contentColor = MizuColors.AmberInk)
    ) { Text(text, fontWeight = FontWeight.SemiBold, fontSize = 17.sp) }
}

@Composable
fun CodeButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    OutlinedButton(
        onClick = onClick,
        modifier = modifier.fillMaxWidth().heightIn(min = 54.dp),
        shape = MizuShapes.Control,
        border = BorderStroke(1.5.dp, ProGradient)
    ) { Text(stringResource(R.string.have_code), color = MizuColors.Text, fontWeight = FontWeight.SemiBold, fontSize = 17.sp) }
}

@Composable
fun PerkList(plan: Premium, modifier: Modifier = Modifier) = PerkList(plan.perks, modifier)

@Composable
fun PerkList(perks: List<String>, modifier: Modifier = Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(Space.s)) {
        perks.forEach { perk ->
            Row(horizontalArrangement = Arrangement.spacedBy(Space.s)) {
                Icon(
                    Icons.Filled.Check, contentDescription = null, tint = MizuColors.AmberText,
                    modifier = Modifier.padding(top = 2.dp).size(18.dp)
                )
                Text(translated(perk), color = MizuColors.Text, fontSize = 15.sp, modifier = Modifier.weight(1f))
            }
        }
    }
}

/** Shown on Ranks instead of the Discipline score when the package doesn't include it. */
@Composable
fun DisciplineLocked(onPlans: () -> Unit) {
    MizuCard {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Space.s)
        ) {
            SectionLabel(stringResource(R.string.disc_title))
            GoldTag(Premium.PRO.label)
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
                        style = Stroke(stroke)
                    )
                }
                Icon(Icons.Filled.Lock, contentDescription = null, tint = MizuColors.AmberText, modifier = Modifier.size(28.dp))
            }
            Text(
                stringResource(R.string.pro_disc_text),
                color = MizuColors.Muted, fontSize = 15.sp, modifier = Modifier.weight(1f)
            )
        }
        ProButton(stringResource(R.string.see_packages), onPlans)
    }
}

/** What's free, in the order of PremiumRules.kt. */
@Composable
fun freePerks(): List<String> = listOf(
    com.devinetech.mizu.R.string.free_tracking, com.devinetech.mizu.R.string.free_reminders, com.devinetech.mizu.R.string.free_streak,
    com.devinetech.mizu.R.string.free_stats, com.devinetech.mizu.R.string.free_backup, com.devinetech.mizu.R.string.free_avatars,
    com.devinetech.mizu.R.string.free_mori, com.devinetech.mizu.R.string.free_widget
).map { androidx.compose.ui.res.stringResource(it) }

/** What Premium (the lifetime purchase) adds, in the order of PremiumRules.kt. */
@Composable
fun premiumPerks(): List<String> = listOf(
    com.devinetech.mizu.R.string.perk_avatars, com.devinetech.mizu.R.string.perk_themes, com.devinetech.mizu.R.string.perk_stats,
    com.devinetech.mizu.R.string.perk_mori, com.devinetech.mizu.R.string.perk_widgets, com.devinetech.mizu.R.string.perk_freezes,
    com.devinetech.mizu.R.string.perk_frame
).map { androidx.compose.ui.res.stringResource(it) }
