package com.devinetech.mizu.ui.focus

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.devinetech.mizu.R
import com.devinetech.mizu.data.AppData
import com.devinetech.mizu.data.dailyTotals
import com.devinetech.mizu.data.disciplineOn
import com.devinetech.mizu.data.disciplineScore
import com.devinetech.mizu.data.disciplineTrend
import com.devinetech.mizu.data.formatMl
import com.devinetech.mizu.data.heatmap
import com.devinetech.mizu.data.hourLabel
import com.devinetech.mizu.data.summary
import com.devinetech.mizu.data.timeLabel
import com.devinetech.mizu.data.today
import com.devinetech.mizu.data.todayLog
import com.devinetech.mizu.ui.components.DisciplineCard
import com.devinetech.mizu.ui.components.DisciplineLocked
import com.devinetech.mizu.ui.components.MizuCard
import com.devinetech.mizu.ui.components.SegmentedTabs
import com.devinetech.mizu.ui.theme.MizuColors
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

/** Weeks shown in the consistency heatmap: about three and a half months. */
private const val HEAT_WEEKS = 15

/**
 * Focus's Insights tab (where Playful has the island): intake by day, how often the goal is
 * reached, the consistency heatmap, usual times and the Discipline score.
 */
@Composable
fun FocusInsights(data: AppData, onPro: () -> Unit) {
    var range by rememberSaveable { mutableIntStateOf(0) }
    val count = if (range == 0) 7 else 30
    val zone = ZoneId.systemDefault()
    val summary = remember(data, count) { data.summary(count, zone) }
    val totals = remember(data, count) { data.dailyTotals(count) }
    val heat = remember(data) { data.heatmap(HEAT_WEEKS) }
    val trend = remember(data) { data.disciplineTrend() }
    val lastWeek = remember(data) { data.disciplineOn(data.today().minusDays(7))?.score }
    val goal = data.todayLog()?.waterGoalMl
    val none = stringResource(R.string.insights_none)

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    stringResource(R.string.tab_insights), modifier = Modifier.semantics { heading() },
                    color = MizuColors.Text, fontSize = 26.sp, fontWeight = FontWeight.SemiBold
                )
                Text(stringResource(R.string.insights_sub), color = MizuColors.Muted, fontSize = 14.sp)
            }
        }
        item {
            SegmentedTabs(
                listOf(stringResource(R.string.insights_week), stringResource(R.string.insights_month)),
                range, { range = it }
            )
        }

        item {
            MizuCard {
                FocusSectionTitle(stringResource(R.string.insights_intake))
                val locale = Locale.getDefault()
                val labels = if (count == 7) {
                    totals.indices.associateWith { totals[it].first.dayOfWeek.getDisplayName(TextStyle.SHORT, locale) }
                } else {
                    val format = DateTimeFormatter.ofPattern("d MMM", locale)
                    listOf(0, 10, 20).associateWith { totals[it].first.format(format) }
                }
                BarChart(
                    values = totals.map { it.second },
                    description = stringResource(R.string.insights_intake_label, count, formatMl(summary.averageMl)),
                    highlight = totals.lastIndex,
                    goal = goal,
                    labels = labels,
                    height = 140.dp
                )
            }
        }

        item {
            TileRow(
                { StatTile(stringResource(R.string.insights_average), formatMl(summary.averageMl), it, unit = "ml") },
                { StatTile(stringResource(R.string.insights_hit_rate), summary.hitRate?.toString() ?: none, it, unit = summary.hitRate?.let { "%" }) }
            )
        }
        item {
            TileRow(
                {
                    StatTile(
                        stringResource(R.string.insights_goal_days),
                        stringResource(R.string.insights_goal_days_value, summary.goalDays, summary.tracked), it
                    )
                },
                { StatTile(stringResource(R.string.insights_meals), summary.meals.toString(), it) }
            )
        }

        item {
            val reached = heat.sumOf { week -> week.count { it.second == 4 } }
            MizuCard {
                FocusSectionTitle(stringResource(R.string.insights_consistency))
                Text(stringResource(R.string.insights_consistency_sub, HEAT_WEEKS), color = MizuColors.Muted, fontSize = 13.sp)
                Heatmap(heat, stringResource(R.string.insights_heat_label, HEAT_WEEKS, reached))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    HeatLegend(stringResource(R.string.insights_less), stringResource(R.string.insights_more))
                }
            }
        }

        item {
            MizuCard {
                FocusSectionTitle(stringResource(R.string.insights_times))
                TimeRow(stringResource(R.string.insights_first_drink), summary.firstDrink?.let(::timeLabel) ?: none)
                HorizontalDivider(color = MizuColors.Line)
                TimeRow(stringResource(R.string.insights_goal_time), summary.goalTime?.let(::timeLabel) ?: none)
                HorizontalDivider(color = MizuColors.Line)
                TimeRow(stringResource(R.string.insights_best_hour), summary.bestHour?.let(::hourLabel) ?: none)
            }
        }

        item { if (data.premium.disciplineScore) DisciplineCard(trend, lastWeek) else DisciplineLocked(onPro) }
    }
}

/** Two tiles side by side, the same height. */
@Composable
private fun TileRow(first: @Composable (Modifier) -> Unit, second: @Composable (Modifier) -> Unit) {
    Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        first(Modifier.weight(1f).fillMaxHeight())
        second(Modifier.weight(1f).fillMaxHeight())
    }
}

@Composable
private fun TimeRow(label: String, value: String) {
    Row(
        Modifier.fillMaxWidth().semantics(mergeDescendants = true) {},
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, color = MizuColors.Muted, fontSize = 14.sp, modifier = Modifier.weight(1f))
        Text(value, color = MizuColors.Text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
    }
}
