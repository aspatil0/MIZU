package com.devinetech.mizu.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.devinetech.mizu.data.AppData
import com.devinetech.mizu.data.bestStreak
import com.devinetech.mizu.data.hydrationMl
import com.devinetech.mizu.data.isComplete
import com.devinetech.mizu.data.isKid
import com.devinetech.mizu.data.kcal
import com.devinetech.mizu.data.todayKey
import com.devinetech.mizu.data.waterProgress
import com.devinetech.mizu.ui.characters.CharacterCanvas
import com.devinetech.mizu.ui.characters.Characters
import com.devinetech.mizu.ui.components.ProgressBar
import com.devinetech.mizu.ui.theme.MizuColors
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun HistoryScreen(data: AppData) {
    val logs = data.days.values.sortedByDescending { it.date }
    val kid = data.profile?.isKid == true
    val totalL = logs.sumOf { it.hydrationMl } / 1000f
    val fmt = DateTimeFormatter.ofPattern("EEE, d MMM", Locale.getDefault())
    val todayKey = data.todayKey()

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item { Text("History", color = MizuColors.Text, fontSize = 26.sp, fontWeight = FontWeight.Bold) }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Stat(String.format(Locale.US, "%.1f L", totalL), "water drunk", MizuColors.Aqua, Modifier.weight(1f))
                Stat("${logs.count { it.isComplete }}", "streak days", MizuColors.Amber, Modifier.weight(1f))
                Stat("${data.bestStreak()}", "best streak", Color(0xFFFF8FA3), Modifier.weight(1f))
                Stat("${data.collected.size}", "buddies", Color(0xFFB79CFF), Modifier.weight(1f))
            }
        }
        if (logs.isEmpty()) {
            item { Text("Nothing logged yet. Your days will show up here.", color = MizuColors.Muted) }
        }
        items(logs, key = { it.date }) { log ->
            val c = Characters.byId(log.characterId)
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MizuColors.Card,
                border = if (log.date == todayKey) BorderStroke(1.dp, MizuColors.Aqua) else null
            ) {
                Row(
                    Modifier.fillMaxWidth().padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    CharacterCanvas(c, log.waterProgress, Modifier.height(58.dp))
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            if (log.date == todayKey) "Today" else LocalDate.parse(log.date).format(fmt),
                            color = MizuColors.Text, fontWeight = FontWeight.ExtraBold
                        )
                        val water = String.format(Locale.US, "%.1f / %.1f L", log.hydrationMl / 1000f, log.waterGoalMl / 1000f)
                        val food = if (kid) "${log.meals.size} meals" else "${log.kcal} kcal · ${log.meals.size} meals"
                        Text("$water · $food", color = MizuColors.Muted, fontSize = 13.sp)
                        ProgressBar(log.waterProgress, MizuColors.Aqua, height = 6)
                    }
                    if (log.isComplete) {
                        Icon(Icons.Filled.CheckCircle, contentDescription = "Streak day", tint = MizuColors.Amber)
                    }
                }
            }
        }
    }
}

@Composable
private fun Stat(value: String, label: String, color: Color, modifier: Modifier) {
    Surface(modifier = modifier, shape = RoundedCornerShape(14.dp), color = MizuColors.Card) {
        Column(Modifier.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(value, color = color, fontSize = 18.sp, fontWeight = FontWeight.Bold, maxLines = 1)
            Text(label, color = MizuColors.Muted, fontSize = 11.sp, maxLines = 1)
        }
    }
}
