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
import androidx.compose.foundation.layout.size
import com.devinetech.mizu.ui.focus.ProgressRing
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.devinetech.mizu.R
import com.devinetech.mizu.data.AppData
import com.devinetech.mizu.data.Buddies
import com.devinetech.mizu.data.DayLog
import com.devinetech.mizu.data.bestStreak
import com.devinetech.mizu.data.extraMl
import com.devinetech.mizu.data.hydrationMl
import com.devinetech.mizu.data.isDone
import com.devinetech.mizu.data.isKid
import com.devinetech.mizu.data.kcal
import com.devinetech.mizu.data.shownMl
import com.devinetech.mizu.data.todayBuddy
import com.devinetech.mizu.data.todayKey
import com.devinetech.mizu.data.waterProgress
import com.devinetech.mizu.ui.characters.CharacterCanvas
import com.devinetech.mizu.ui.components.EmptyState
import com.devinetech.mizu.ui.components.GlassSurface
import com.devinetech.mizu.ui.components.ProgressBar
import com.devinetech.mizu.ui.components.ScreenHeader
import com.devinetech.mizu.ui.theme.MizuColors
import com.devinetech.mizu.ui.theme.MizuShapes
import com.devinetech.mizu.ui.theme.Space
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

/** History on its own page. Goals shows the same thing as its last section (see [historyItems]). */
@Composable
fun HistoryScreen(data: AppData) {
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(Space.screen),
        verticalArrangement = Arrangement.spacedBy(Space.m)
    ) {
        item { ScreenHeader(stringResource(R.string.tab_history)) }
        historyItems(data)
    }
}

/** The totals, then every day, newest first. */
fun LazyListScope.historyItems(data: AppData) {
    val logs = data.days.values.sortedByDescending { it.date }
    val totalL = logs.sumOf { it.hydrationMl } / 1000f
    item {
        Row(horizontalArrangement = Arrangement.spacedBy(Space.m)) {
            Stat(
                String.format(Locale.US, "%.1f L", totalL), stringResource(R.string.hist_water_drunk), MizuColors.Link,
                Modifier.weight(1f)
            )
            Stat("${logs.count { it.isDone }}", stringResource(R.string.hist_days_done), MizuColors.AmberText, Modifier.weight(1f))
            Stat("${data.bestStreak()}", stringResource(R.string.hist_best), MizuColors.Pink, Modifier.weight(1f))
            // Focus hides buddies.
            if (!MizuColors.isFocus) Stat("${data.collected.size}", "buddies", MizuColors.Violet, Modifier.weight(1f))
        }
    }
    if (logs.none { it.water.isNotEmpty() || it.meals.isNotEmpty() }) {
        item {
            EmptyState(
                data.todayBuddy(), stringResource(R.string.hist_empty_title),
                stringResource(R.string.hist_empty_text)
            )
        }
        return
    }
    items(logs, key = { "day-" + it.date }) { log -> HistoryDay(data, log) }
}

@Composable
private fun HistoryDay(data: AppData, log: DayLog) {
    val kid = data.profile?.isKid == true
    // The app's own language, which can differ from the phone's.
    val fmt = DateTimeFormatter.ofPattern("EEE, d MMM", LocalConfiguration.current.locales[0])
    val todayKey = data.todayKey()
    val c = Buddies.byId(log.characterId)
    GlassSurface(
        shape = MizuShapes.Card,
        color = MizuColors.Card,
        border = if (log.date == todayKey) BorderStroke(2.dp, MizuColors.Accent) else null
    ) {
        Row(
            Modifier.fillMaxWidth().padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Space.m)
        ) {
            if (MizuColors.isFocus) ProgressRing(log.waterProgress, Modifier.size(44.dp), stroke = 5.dp)
            else CharacterCanvas(c, log.waterProgress, Modifier.height(58.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Space.xs)) {
                Text(
                    if (log.date == todayKey) stringResource(R.string.today) else LocalDate.parse(log.date).format(fmt),
                    color = MizuColors.Text, fontWeight = FontWeight.ExtraBold
                )
                val water = String.format(Locale.US, "%.1f / %.1f L", log.shownMl / 1000f, log.waterGoalMl / 1000f) +
                    if (log.extraMl > 0) String.format(Locale.US, " +%.1f", log.extraMl / 1000f) else ""
                val food = if (kid) stringResource(R.string.hist_meals_kid, log.meals.size)
                else stringResource(R.string.hist_meals, log.kcal, log.meals.size)
                Text("$water · $food", color = MizuColors.Muted, fontSize = 13.sp)
                if (!MizuColors.isFocus) ProgressBar(
                    log.waterProgress, if (log.isDone) MizuColors.Amber else MizuColors.Accent, height = 6
                )
            }
            if (log.isDone) {
                Icon(
                    Icons.Filled.CheckCircle, contentDescription = stringResource(R.string.goal_achieved_label),
                    tint = if (MizuColors.isFocus) MizuColors.Success else MizuColors.Amber
                )
            }
        }
    }
}

@Composable
private fun Stat(value: String, label: String, color: Color, modifier: Modifier) {
    GlassSurface(modifier = modifier, shape = MizuShapes.Card, color = MizuColors.Card) {
        Column(
            Modifier.fillMaxWidth().padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(value, color = color, fontSize = 18.sp, fontWeight = FontWeight.Bold, maxLines = 1)
            Text(label, color = MizuColors.Muted, fontSize = 11.sp, maxLines = 1)
        }
    }
}
