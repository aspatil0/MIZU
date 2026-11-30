package com.devinetech.mizu.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.devinetech.mizu.data.AppData
import com.devinetech.mizu.data.todayLog
import com.devinetech.mizu.data.waterProgress
import com.devinetech.mizu.ui.characters.CharacterCanvas
import com.devinetech.mizu.ui.characters.Characters
import com.devinetech.mizu.ui.characters.MizuCharacter
import com.devinetech.mizu.ui.components.Confetti
import com.devinetech.mizu.ui.components.LightRays
import com.devinetech.mizu.ui.components.ProgressBar
import com.devinetech.mizu.ui.theme.MizuColors
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun CrewScreen(data: AppData) {
    val todayLog = data.todayLog()
    var selected by remember { mutableStateOf<MizuCharacter?>(null) }
    val total = Characters.all.size

    LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(20.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Your crew", color = MizuColors.Text, fontSize = 26.sp, fontWeight = FontWeight.Bold)
                Text(
                    "Fill a buddy by hitting your water goal. Each one you fill joins your crew, and a new friend appears the next day.",
                    color = MizuColors.Muted, fontSize = 14.sp
                )
                Text(
                    "${data.collected.size} of $total collected",
                    color = MizuColors.Aqua, fontWeight = FontWeight.ExtraBold
                )
                ProgressBar(data.collected.size / total.toFloat(), MizuColors.Aqua)
            }
        }
        items(Characters.all, key = { it.id }) { c ->
            val owned = c.id in data.collected
            val isToday = todayLog?.characterId == c.id
            val level = when {
                owned -> 1f
                isToday -> todayLog?.waterProgress ?: 0f
                else -> 0f
            }
            Surface(
                onClick = { selected = c },
                enabled = owned || isToday,
                shape = RoundedCornerShape(20.dp),
                color = if (isToday) MizuColors.CardHi else MizuColors.Card,
                border = BorderStroke(1.dp, if (isToday) MizuColors.Aqua else MizuColors.Line)
            ) {
                Column(
                    Modifier.padding(14.dp).fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    CharacterCanvas(c, level, Modifier.height(120.dp))
                    Text(
                        if (owned || isToday) c.name else "???",
                        color = MizuColors.Text, fontWeight = FontWeight.Bold, fontSize = 17.sp
                    )
                    Text(
                        when {
                            owned -> c.vibe
                            isToday -> "Filling today · ${(level * 100).toInt()}%"
                            else -> "Locked"
                        },
                        color = if (isToday && !owned) MizuColors.Aqua else MizuColors.Muted,
                        fontSize = 13.sp, fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }

    selected?.let { c ->
        val day = data.days.values
            .filter { it.characterId == c.id && it.goalReachedAt != null }
            .minByOrNull { it.date }
        val owned = c.id in data.collected
        CharacterDialog(
            character = c,
            level = if (owned) 1f else todayLog?.waterProgress ?: 0f,
            subtitle = day?.let {
                "Joined your crew on " + LocalDate.parse(it.date)
                    .format(DateTimeFormatter.ofPattern("d MMM yyyy", Locale.getDefault()))
            } ?: "Hit today's water goal to bring ${c.name} home.",
            celebrate = false,
            onDismiss = { selected = null }
        )
    }
}

/** Big character card. With [celebrate] it pops in with confetti (used when a buddy is unlocked). */
@Composable
fun CharacterDialog(
    character: MizuCharacter,
    level: Float,
    subtitle: String,
    celebrate: Boolean,
    onDismiss: () -> Unit,
    title: String? = null
) {
    Dialog(onDismissRequest = onDismiss) {
        Box {
            Surface(
                shape = RoundedCornerShape(28.dp),
                color = MizuColors.Card,
                border = if (celebrate) BorderStroke(1.5.dp, MizuColors.Amber) else null
            ) {
                Column(
                    Modifier.padding(24.dp).fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (title != null) {
                        Text(
                            title, color = MizuColors.Amber, fontWeight = FontWeight.ExtraBold,
                            fontSize = 17.sp, letterSpacing = 1.5.sp, textAlign = TextAlign.Center
                        )
                    }
                    val pop = remember { Animatable(if (celebrate) 0.2f else 1f) }
                    LaunchedEffect(Unit) { pop.animateTo(1f, spring(dampingRatio = 0.42f, stiffness = 160f)) }
                    Box(Modifier.size(width = 240.dp, height = 224.dp), contentAlignment = Alignment.Center) {
                        if (celebrate) LightRays(MizuColors.Amber, Modifier.fillMaxSize())
                        CharacterCanvas(
                            character, level,
                            Modifier.size(width = 170.dp, height = 204.dp).graphicsLayer {
                                scaleX = pop.value
                                scaleY = pop.value
                                rotationZ = (1f - pop.value) * -24f
                            }
                        )
                    }
                    Text(character.name, color = MizuColors.Text, fontSize = 28.sp, fontWeight = FontWeight.Bold)
                    Text(character.vibe.uppercase(), color = MizuColors.Aqua, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
                    Text(character.bio, color = MizuColors.Text, textAlign = TextAlign.Center)
                    Text(subtitle, color = MizuColors.Muted, fontSize = 13.sp, textAlign = TextAlign.Center)
                    Button(
                        onClick = onDismiss,
                        modifier = Modifier.fillMaxWidth().height(50.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MizuColors.Aqua, contentColor = MizuColors.Bg)
                    ) {
                        Text(if (celebrate) "Yay!" else "Close", fontWeight = FontWeight.Bold)
                    }
                }
            }
            if (celebrate) Confetti(Modifier.matchParentSize())
        }
    }
}
