package com.devinetech.mizu.ui.focus

import com.devinetech.mizu.data.feelingOn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.clickable
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.size
import com.devinetech.mizu.ui.theme.MizuShapes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.foundation.layout.heightIn
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.devinetech.mizu.R
import com.devinetech.mizu.data.AppData
import com.devinetech.mizu.data.averageChange
import com.devinetech.mizu.data.bestDay
import com.devinetech.mizu.data.dailyTotals
import com.devinetech.mizu.data.disciplineOn
import com.devinetech.mizu.data.disciplineScore
import com.devinetech.mizu.data.disciplineTrend
import com.devinetech.mizu.data.firstLoggedDay
import com.devinetech.mizu.data.formatMl
import com.devinetech.mizu.data.heatmap
import com.devinetech.mizu.data.hourLabel
import com.devinetech.mizu.data.hourlyMl
import com.devinetech.mizu.data.isKid
import com.devinetech.mizu.data.mealTrend
import com.devinetech.mizu.data.monthlyTotals
import com.devinetech.mizu.data.recentDates
import com.devinetech.mizu.data.summary
import com.devinetech.mizu.data.timeLabel
import com.devinetech.mizu.data.today
import com.devinetech.mizu.data.todayLog
import com.devinetech.mizu.data.totalMl
import com.devinetech.mizu.ui.components.DisciplineCard
import com.devinetech.mizu.ui.components.DisciplineLocked
import com.devinetech.mizu.ui.components.MizuCard
import com.devinetech.mizu.ui.components.SegmentedTabs
import com.devinetech.mizu.ui.screens.historyItems
import com.devinetech.mizu.ui.theme.MizuColors
import com.devinetech.mizu.ui.theme.focusNumber
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.time.temporal.ChronoUnit
import java.util.Locale

/** The 30-day consistency heatmap: five weeks. */
private const val HEAT_WEEKS = 5

/** Day, week, month or all time. */
private enum class Range { DAY, WEEK, MONTH, ALL }

/** "4.2 L": litres with one decimal. */
private fun litres(ml: Int) = String.format(Locale.US, "%.1f", ml / 1000f)

/**
 * Pro's Stats tab: a big total for the period, pill bars with the best day called out, the
 * consistency heatmap, averages against last month, the meals trend and the Discipline score.
 */
@Composable
fun FocusInsights(data: AppData, startRange: Int = 1, onCalendar: () -> Unit = {}, onPro: () -> Unit) {
    var index by rememberSaveable { mutableIntStateOf(startRange) }
    val range = Range.entries[index]
    val zone = ZoneId.systemDefault()
    val locale = Locale.getDefault()
    val kid = data.profile?.isKid == true
    val heat = remember(data) { data.heatmap(HEAT_WEEKS) }
    val summary = remember(data) { data.summary(30, zone) }
    val change = remember(data) { data.averageChange() }
    val meals = remember(data) { data.mealTrend(7) }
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
            Text(
                stringResource(R.string.tab_stats), modifier = Modifier.padding(top = 8.dp).semantics { heading() },
                color = MizuColors.Text, fontSize = 30.sp, fontWeight = FontWeight.Normal
            )
        }
        item {
            SegmentedTabs(
                listOf(
                    stringResource(R.string.stats_day), stringResource(R.string.insights_week),
                    stringResource(R.string.insights_month), stringResource(R.string.stats_all)
                ),
                index, { index = it }
            )
        }

        item {
            // The period's bars, its total, and its best moment.
            val today = data.today()
            val chart: Chart = when (range) {
                Range.DAY -> {
                    val hours = data.todayLog()?.hourlyMl(zone) ?: IntArray(24)
                    val shown = (6 until 24).map { hours[it] }
                    val busiest = (6 until 24).maxByOrNull { hours[it] }?.takeIf { hours[it] > 0 }
                    Chart(
                        shown, (java.time.LocalTime.now().hour - 6).takeIf { it in shown.indices }, null,
                        mapOf(0 to hourLabel(6), 6 to hourLabel(12), 12 to hourLabel(18)),
                        hours.sum(), stringResource(R.string.stats_total_day),
                        busiest?.let { stringResource(R.string.stats_busiest_hour, hourLabel(it)) }
                    )
                }
                Range.WEEK, Range.MONTH -> {
                    val count = if (range == Range.WEEK) 7 else 30
                    val totals = data.dailyTotals(count)
                    val labels = if (count == 7) totals.indices.associateWith { totals[it].first.dayOfWeek.getDisplayName(TextStyle.SHORT, locale) }
                    else listOf(0, 10, 20).associateWith { totals[it].first.format(DateTimeFormatter.ofPattern("d MMM", locale)) }
                    val best = data.bestDay(count)
                    Chart(
                        totals.map { it.second }, totals.lastIndex, goal, labels,
                        data.totalMl(data.recentDates(count)),
                        stringResource(if (count == 7) R.string.stats_total_week else R.string.stats_total_month),
                        best?.let {
                            stringResource(
                                R.string.stats_best_day,
                                it.first.format(DateTimeFormatter.ofPattern("EEE d MMM", locale)), litres(it.second)
                            )
                        }
                    )
                }
                Range.ALL -> {
                    val months = data.monthlyTotals(12)
                    val first = data.firstLoggedDay()
                    val days = first?.let { ChronoUnit.DAYS.between(it, today).toInt() + 1 } ?: 0
                    val best = months.maxByOrNull { it.second }?.takeIf { it.second > 0 }
                    Chart(
                        months.map { it.second }, months.lastIndex.takeIf { it >= 0 }, null,
                        months.indices.filter { it % 3 == 0 || it == months.lastIndex }.associateWith {
                            months[it].first.month.getDisplayName(TextStyle.SHORT, locale)
                        },
                        months.sumOf { it.second },
                        stringResource(R.string.stats_total_all, days),
                        best?.let {
                            stringResource(R.string.stats_best_month, it.first.month.getDisplayName(TextStyle.FULL, locale), litres(it.second))
                        }
                    )
                }
            }
            MizuCard(Modifier.calmEnter(0)) {
                Row(verticalAlignment = Alignment.Bottom, modifier = Modifier.semantics(mergeDescendants = true) {}) {
                    Text(litres(chart.total), style = focusNumber(48).copy(fontSize = calmNumberSize(48)), color = MizuColors.Text)
                    Text(" L " + chart.totalLabel, color = MizuColors.Muted, fontSize = 15.sp, modifier = Modifier.padding(bottom = 9.dp))
                }
                BarChart(
                    values = chart.values,
                    description = chart.totalLabel + ": " + litres(chart.total) + " L",
                    highlight = chart.highlight,
                    goal = chart.goal,
                    labels = chart.labels,
                    height = 150.dp
                )
                chart.best?.let { Text(it, color = MizuColors.Muted, fontSize = 15.sp) }
            }
        }

        item {
            val reached = heat.sumOf { week -> week.count { it.second == 4 } }
            MizuCard(Modifier.calmEnter(1)) {
                FocusSectionTitle(stringResource(R.string.insights_consistency))
                Text(stringResource(R.string.stats_consistency_sub), color = MizuColors.Muted, fontSize = 14.sp)
                // Bubbles, not squares: filled when the goal was met, outlined for part of it.
                BubbleGrid(heat, stringResource(R.string.insights_heat_label, HEAT_WEEKS, reached))
                BubbleLegend(
                    stringResource(R.string.calm_bubble_met), stringResource(R.string.calm_bubble_partial),
                    stringResource(R.string.calm_bubble_missed)
                )
            }
        }

        item {
            // The way into the Streak Calendar.
            MizuCard(
                Modifier.clip(MizuShapes.Card).clickable(role = Role.Button, onClick = onCalendar)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    LineIcon(R.drawable.sym_calendar, Modifier.size(26.dp), tint = MizuColors.Link)
                    Column(Modifier.weight(1f)) {
                        Text(stringResource(R.string.page_calendar), color = MizuColors.Text, fontSize = 17.sp)
                        Text(stringResource(R.string.stats_calendar_sub), color = MizuColors.Muted, fontSize = 13.sp, lineHeight = 18.sp)
                    }
                    LineIcon(R.drawable.sym_chevron, Modifier.size(18.dp), tint = MizuColors.Muted)
                }
            }
        }

        item {
            MizuCard(Modifier.calmEnter(2)) {
                FocusSectionTitle(stringResource(R.string.stats_averages))
                StatRow(stringResource(R.string.insights_average), formatMl(summary.averageMl) + " ml")
                HorizontalDivider(color = MizuColors.Line)
                StatRow(
                    stringResource(R.string.stats_vs_last_month),
                    change?.let { (if (it >= 0) "▲ " else "▼ ") + kotlin.math.abs(it) + " %" } ?: none,
                    color = when {
                        change == null -> MizuColors.Text
                        change >= 0 -> MizuColors.Success
                        else -> MizuColors.Red
                    }
                )
                HorizontalDivider(color = MizuColors.Line)
                StatRow(stringResource(R.string.insights_hit_rate), summary.hitRate?.let { "$it %" } ?: none)
                HorizontalDivider(color = MizuColors.Line)
                StatRow(stringResource(R.string.insights_first_drink), summary.firstDrink?.let(::timeLabel) ?: none)
                HorizontalDivider(color = MizuColors.Line)
                StatRow(stringResource(R.string.insights_goal_time), summary.goalTime?.let(::timeLabel) ?: none)
                HorizontalDivider(color = MizuColors.Line)
                StatRow(stringResource(R.string.insights_best_hour), summary.bestHour?.let(::hourLabel) ?: none)
            }
        }

        item {
            MizuCard {
                FocusSectionTitle(stringResource(R.string.stats_meals))
                StatRow(stringResource(R.string.stats_meal_days), stringResource(R.string.insights_goal_days_value, meals.days, 7))
                // Kid mode never shows calories.
                if (!kid) {
                    HorizontalDivider(color = MizuColors.Line)
                    StatRow(stringResource(R.string.stats_avg_kcal), if (meals.days == 0) none else formatMl(meals.kcal) + " kcal")
                    HorizontalDivider(color = MizuColors.Line)
                    StatRow(stringResource(R.string.stats_avg_protein), if (meals.days == 0) none else "${meals.proteinG} g")
                }
            }
        }

        // The mood check-in's last seven days, if it's on or has been used.
        if (data.feelingCheckIn || data.feelings.isNotEmpty()) item { FeelingsCard(data) }

        item { if (data.premium.disciplineScore) DisciplineCard(trend, lastWeek) else DisciplineLocked(onPro) }

        // Every day so far, newest first.
        item {
            Text(
                stringResource(R.string.tab_history), color = MizuColors.Text, fontSize = 22.sp, fontWeight = FontWeight.Normal,
                modifier = Modifier.padding(top = 8.dp).semantics { heading() }
            )
        }
        historyItems(data)
    }
}

/** One period's chart: its bars, the one to highlight, labels under some bars, and its total and best. */
private class Chart(
    val values: List<Int>, val highlight: Int?, val goal: Int?, val labels: Map<Int, String>,
    val total: Int, val totalLabel: String, val best: String?
)

@Composable
private fun StatRow(label: String, value: String, color: Color = MizuColors.Text) {
    // A clean row: the label quiet on the left, the value on the right, thin dividers between.
    Row(
        Modifier.fillMaxWidth().heightIn(min = 40.dp).semantics(mergeDescendants = true) {},
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, color = MizuColors.Muted, fontSize = 15.sp, modifier = Modifier.weight(1f))
        Text(value, color = color, fontSize = 16.sp)
    }
}

/** "How you felt": the last seven days of the mood check-in, a face for each answered day. */
@Composable
private fun FeelingsCard(data: AppData) {
    val today = data.today()
    val days = (6L downTo 0L).map { today.minusDays(it) }
    val locale = Locale.getDefault()
    val answered = days.mapNotNull { d -> data.feelingOn(d)?.let { d to it } }
    MizuCard(Modifier.calmEnter(3)) {
        FocusSectionTitle(stringResource(R.string.feel_stats))
        if (answered.isEmpty()) {
            Text(stringResource(R.string.feel_none), color = MizuColors.Muted, fontSize = 15.sp)
            return@MizuCard
        }
        Row(Modifier.fillMaxWidth()) {
            days.forEach { date ->
                val feeling = data.feelingOn(date)
                val day = date.dayOfWeek.getDisplayName(TextStyle.SHORT, locale)
                val spoken = feeling?.let { "$day: ${it.label()}" } ?: day
                Column(
                    Modifier.weight(1f).clearAndSetSemantics { contentDescription = spoken },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (feeling != null) FeelingFace(feeling, 30.dp)
                    else Box(Modifier.size(30.dp).padding(12.dp).clip(CircleShape).background(MizuColors.Track))
                    Text(date.dayOfWeek.getDisplayName(TextStyle.NARROW, locale), color = MizuColors.Muted, fontSize = 12.sp)
                }
            }
        }
    }
}
