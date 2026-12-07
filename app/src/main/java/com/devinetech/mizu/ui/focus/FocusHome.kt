package com.devinetech.mizu.ui.focus

import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.currentStateAsState
import com.devinetech.mizu.R
import com.devinetech.mizu.data.AppData
import com.devinetech.mizu.data.DayLog
import com.devinetech.mizu.data.MealType
import com.devinetech.mizu.data.Pace
import com.devinetech.mizu.data.WaterLimits
import com.devinetech.mizu.data.badgeDef
import com.devinetech.mizu.data.celebratingBadge
import com.devinetech.mizu.data.drinkById
import com.devinetech.mizu.data.formatMl
import com.devinetech.mizu.data.hourLabel
import com.devinetech.mizu.data.hourlyMl
import com.devinetech.mizu.data.insight
import com.devinetech.mizu.data.isDone
import com.devinetech.mizu.data.isGuest
import com.devinetech.mizu.data.isKid
import com.devinetech.mizu.data.isOverWarning
import com.devinetech.mizu.data.kcal
import com.devinetech.mizu.data.pace
import com.devinetech.mizu.data.hydrationMl
import com.devinetech.mizu.data.streak
import com.devinetech.mizu.data.timeLabel
import com.devinetech.mizu.data.today
import com.devinetech.mizu.data.undosLeft
import com.devinetech.mizu.data.updates
import com.devinetech.mizu.data.waterProgress
import com.devinetech.mizu.ui.components.MizuCard
import com.devinetech.mizu.ui.components.rememberHaptics
import com.devinetech.mizu.ui.components.text
import com.devinetech.mizu.ui.screens.GuestChip
import com.devinetech.mizu.ui.screens.HomeActions
import com.devinetech.mizu.ui.theme.MizuColors
import com.devinetech.mizu.ui.theme.MizuShapes
import com.devinetech.mizu.ui.theme.focusNumber
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

/** The quick-add amounts on Focus's Home. */
private val QUICK_ML = listOf(250, 500, 750)

/**
 * Focus's Home: today's water as a ring around a filling drop, the numbers under it, quick add,
 * today by hour, and one insight. No characters: the same data as Playful's Home.
 */
@Composable
fun FocusHome(data: AppData, log: DayLog, actions: HomeActions) {
    val profile = data.profile ?: return
    // Worked out again when the app comes back to the screen, so the pace and insight stay current.
    val screen by LocalLifecycleOwner.current.lifecycle.currentStateAsState()
    val now = remember(data, screen) { ZonedDateTime.now().with(data.today()) }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        TopRow(data, now, actions)
        Hero(log, now)
        data.celebratingBadge(System.currentTimeMillis())?.let { BadgeToday(it) }
        if (log.isOverWarning) Notice(
            stringResource(R.string.home_plenty_title),
            stringResource(R.string.home_plenty_text, WaterLimits.WARN_PERCENT / 100)
        )
        QuickAdd(log, actions)
        Timeline(log, now)
        InsightCard(data.insight(now).text())
        MealsRow(log, kid = profile.isKid, onOpen = actions.onMeals)
        Spacer(Modifier.height(8.dp))
    }
}

/** A small round button with a line icon. [dot] marks something waiting. */
@Composable
fun LineIconButton(@DrawableRes icon: Int, label: String, onClick: () -> Unit, dot: Boolean = false) {
    Box {
        Surface(
            onClick = onClick,
            modifier = Modifier.size(44.dp).semantics { contentDescription = label },
            shape = CircleShape, color = MizuColors.Card, border = BorderStroke(1.dp, MizuColors.Line)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(painterResource(icon), contentDescription = null, tint = MizuColors.Text, modifier = Modifier.size(22.dp))
            }
        }
        if (dot) Box(
            Modifier.align(Alignment.TopEnd).padding(top = 6.dp, end = 6.dp).size(8.dp)
                .clip(CircleShape).background(MizuColors.Accent)
        )
    }
}

@Composable
private fun TopRow(data: AppData, now: ZonedDateTime, actions: HomeActions) {
    val streak = data.streak()
    Row(
        Modifier.fillMaxWidth().padding(top = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        LineIconButton(R.drawable.sym_menu, stringResource(R.string.home_menu), actions.onMenu)
        Column(Modifier.weight(1f)) {
            Text(
                stringResource(R.string.focus_today), modifier = Modifier.semantics { heading() },
                color = MizuColors.Text, fontSize = 22.sp, fontWeight = FontWeight.SemiBold, maxLines = 1
            )
            Text(
                now.format(DateTimeFormatter.ofPattern("EEEE, d MMMM", Locale.getDefault())),
                color = MizuColors.Muted, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis
            )
            if (data.isGuest) GuestChip()
        }
        FocusChip(
            R.drawable.sym_flame, streak.days.toString(),
            stringResource(R.string.focus_streak_label, streak.days),
            tint = if (streak.doneToday) MizuColors.AmberText else MizuColors.Muted
        )
        val waiting = data.updates().count { it.needsAction }
        LineIconButton(
            R.drawable.sym_bell,
            if (waiting > 0) stringResource(R.string.home_updates_waiting, waiting) else stringResource(R.string.home_updates),
            actions.onBell, dot = waiting > 0
        )
    }
}

/** The ring and the drop, then the numbers: amount, percent and pace. */
@Composable
private fun Hero(log: DayLog, now: ZonedDateTime) {
    val percent = (log.waterProgress * 100).toInt()
    val amount = stringResource(R.string.focus_amount, formatMl(log.hydrationMl), formatMl(log.waterGoalMl))
    MizuCard {
        Box(
            Modifier.fillMaxWidth().padding(top = 8.dp),
            contentAlignment = Alignment.Center
        ) {
            ProgressRing(log.waterProgress, Modifier.size(240.dp))
            FillingDrop(
                progress = log.waterProgress,
                bumpKey = log.water.size,
                description = stringResource(R.string.focus_ring_label, amount, percent),
                modifier = Modifier.width(100.dp),
                splashStrength = (log.water.lastOrNull()?.ml ?: 250) / 250f
            )
        }
        Column(
            Modifier.fillMaxWidth().semantics(mergeDescendants = true) {},
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(amount, style = focusNumber(30), color = MizuColors.Text, textAlign = TextAlign.Center)
            val pace = log.pace(now)
            val (line, good) = when (pace) {
                Pace.Done -> stringResource(R.string.focus_goal_reached) to true
                Pace.NotStarted -> stringResource(R.string.focus_pace_start, formatMl(log.waterGoalMl)) to false
                is Pace.OnTrack -> stringResource(R.string.focus_pace_on_track, formatMl(pace.leftMl), timeLabel(pace.finishAt)) to false
                is Pace.Behind -> stringResource(R.string.focus_pace_behind, formatMl(pace.leftMl)) to false
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    stringResource(R.string.focus_percent, percent),
                    color = if (log.isDone) MizuColors.Success else MizuColors.Link,
                    fontSize = 16.sp, fontWeight = FontWeight.SemiBold
                )
                if (good) Icon(painterResource(R.drawable.sym_check), null, tint = MizuColors.Success, modifier = Modifier.size(18.dp))
            }
            Text(line, color = if (good) MizuColors.Success else MizuColors.Muted, fontSize = 14.sp, textAlign = TextAlign.Center)
        }
    }
}

@Composable
private fun QuickAdd(log: DayLog, actions: HomeActions) {
    val haptics = rememberHaptics()
    val water = remember { drinkById("water") }
    val custom = stringResource(R.string.focus_quick_custom)
    // With large text the four buttons don't fit in a row, so they make a 2 × 2 grid.
    val perRow = if (LocalDensity.current.fontScale > 1.3f) 2 else 4
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        (QUICK_ML + null).chunked(perRow).forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { ml ->
                    if (ml == null) {
                        QuickButton(custom, custom, Modifier.weight(1f), accent = true, onClick = actions.onCustomAdd)
                    } else {
                        QuickButton("$ml ml", stringResource(R.string.focus_quick_label, ml), Modifier.weight(1f)) {
                            haptics.tick()
                            actions.onAdd(water, ml)
                        }
                    }
                }
            }
        }
        if (log.undosLeft() > 0) {
            TextButton(onClick = actions.onUndo, modifier = Modifier.align(Alignment.End)) {
                Text(stringResource(R.string.focus_undo), color = MizuColors.Link, fontSize = 14.sp)
            }
        }
    }
}

@Composable
private fun QuickButton(text: String, label: String, modifier: Modifier, accent: Boolean = false, onClick: () -> Unit) {
    OutlinedButton(
        onClick = onClick,
        modifier = modifier.heightIn(min = 48.dp).semantics { contentDescription = label },
        shape = MizuShapes.Control,
        border = BorderStroke(1.dp, if (accent) MizuColors.Accent else MizuColors.Line),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = if (accent) MizuColors.Link else MizuColors.Text),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 4.dp, vertical = 8.dp)
    ) {
        Text(text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/** Today's water by hour, from 6 AM to midnight, with the current hour highlighted. */
@Composable
private fun Timeline(log: DayLog, now: ZonedDateTime) {
    val hours = remember(log) { log.hourlyMl(now.zone) }
    val shown = (6 until 24).map { hours[it] }
    val busiest = (6 until 24).maxByOrNull { hours[it] }?.takeIf { hours[it] > 0 }
    MizuCard {
        FocusSectionTitle(stringResource(R.string.focus_timeline))
        BarChart(
            values = shown,
            description = if (busiest == null) stringResource(R.string.focus_timeline_empty)
            else stringResource(R.string.focus_timeline_label, hourLabel(busiest)),
            highlight = (now.hour - 6).takeIf { it in shown.indices },
            labels = mapOf(0 to hourLabel(6), 6 to hourLabel(12), 12 to hourLabel(18)),
            height = 96.dp
        )
    }
}

@Composable
private fun InsightCard(text: String) {
    MizuCard {
        Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Icon(painterResource(R.drawable.sym_insights), null, tint = MizuColors.Accent, modifier = Modifier.size(22.dp))
            Column(Modifier.weight(1f).semantics(mergeDescendants = true) {}, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(stringResource(R.string.focus_insight), color = MizuColors.Muted, fontSize = 13.sp)
                Text(text, color = MizuColors.Text, fontSize = 15.sp, lineHeight = 21.sp)
            }
        }
    }
}

@Composable
private fun MealsRow(log: DayLog, kid: Boolean, onOpen: () -> Unit) {
    val logged = MealType.entries.count { t -> log.meals.any { it.type == t } }
    Surface(
        onClick = onOpen, modifier = Modifier.fillMaxWidth(), shape = MizuShapes.Card,
        color = MizuColors.Card, contentColor = MizuColors.Text, border = BorderStroke(1.dp, MizuColors.Line)
    ) {
        Row(
            Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(painterResource(R.drawable.sym_meals), null, tint = MizuColors.Accent, modifier = Modifier.size(22.dp))
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.home_meals), fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                Text(
                    // Kid mode never shows calories.
                    if (kid) stringResource(R.string.focus_meals_kid, logged)
                    else stringResource(R.string.focus_meals_summary, logged, formatMl(log.kcal)),
                    color = MizuColors.Muted, fontSize = 13.sp
                )
            }
            Icon(painterResource(R.drawable.sym_chevron), null, tint = MizuColors.Muted, modifier = Modifier.size(22.dp))
        }
    }
}

/** A plain notice card: a title and a line of text. */
@Composable
internal fun Notice(title: String, text: String, color: androidx.compose.ui.graphics.Color = MizuColors.Accent) {
    MizuCard(border = color) {
        Text(title, color = MizuColors.Text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
        Text(text, color = MizuColors.Muted, fontSize = 14.sp)
    }
}

/** A badge earned in the last day, shown as its medal. */
@Composable
private fun BadgeToday(id: String) {
    val def = badgeDef(id) ?: return
    MizuCard {
        Row(
            Modifier.semantics(mergeDescendants = true) {},
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Medal(def.tier, def.category, earned = true, size = 44.dp)
            Text(
                stringResource(R.string.focus_badge_today, def.name), modifier = Modifier.weight(1f),
                color = MizuColors.Text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold
            )
        }
    }
}
