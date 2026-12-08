package com.devinetech.mizu.ui.focus

import com.devinetech.mizu.data.styleToTry
import com.devinetech.mizu.ui.components.StyleNote
import androidx.compose.foundation.clickable
import androidx.compose.ui.semantics.Role
import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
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
import com.devinetech.mizu.data.Targets
import com.devinetech.mizu.data.WaterLimits
import com.devinetech.mizu.data.badgeDef
import com.devinetech.mizu.data.bestStreak
import com.devinetech.mizu.data.celebratingBadge
import com.devinetech.mizu.data.drinkById
import com.devinetech.mizu.data.formatMl
import com.devinetech.mizu.data.greetingFor
import com.devinetech.mizu.data.hydrationMl
import com.devinetech.mizu.data.insight
import com.devinetech.mizu.data.isDone
import com.devinetech.mizu.data.isGuest
import com.devinetech.mizu.data.isKid
import com.devinetech.mizu.data.isOverWarning
import com.devinetech.mizu.data.kcal
import com.devinetech.mizu.data.leaguePosition
import com.devinetech.mizu.data.nameRes
import com.devinetech.mizu.data.pace
import com.devinetech.mizu.data.proteinG
import com.devinetech.mizu.data.rankFor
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
import java.time.Instant
import java.time.ZonedDateTime

/**
 * Pro's Home: a hero card with the vessel filling (swipe it for meals), four quick tiles, today's
 * drinks as a timeline, and one line from the coach. No characters: the fun is in the water.
 */
@Composable
fun FocusHome(data: AppData, log: DayLog, actions: HomeActions) {
    val profile = data.profile ?: return
    // Worked out again when the app comes back to the screen, so the pace and coach line stay current.
    val screen by LocalLifecycleOwner.current.lifecycle.currentStateAsState()
    val now = remember(data, screen) { ZonedDateTime.now().with(data.today()) }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Header(data, profile.name, now, actions)
        data.styleToTry()?.let { s -> StyleNote(s, { actions.onTryStyle(s) }, { actions.onStyleNoteClosed(s) }) }
        Hero(data, log, now, kid = profile.isKid, proteinGoal = Targets.proteinG(profile))
        data.celebratingBadge(System.currentTimeMillis())?.let { BadgeToday(it) }
        if (log.isOverWarning) Notice(
            stringResource(R.string.home_plenty_title),
            stringResource(R.string.home_plenty_text, WaterLimits.WARN_PERCENT / 100)
        )
        Tiles(data, log, kid = profile.isKid, actions)
        Timeline(log, now, actions.onUndo)
        CoachLine(data.insight(now).text())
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
                .clip(CircleShape).background(MizuColors.Button)
        )
    }
}

/** The orange streak chip: a flame and the days. */
@Composable
fun StreakChip(days: Int, label: String, onClick: (() -> Unit)? = null) {
    val open = stringResource(R.string.cal_open)
    Row(
        Modifier
            .clip(MizuShapes.Pill)
            .then(if (onClick != null) Modifier.clickable(onClickLabel = open, role = Role.Button, onClick = onClick) else Modifier)
            .background(MizuColors.AmberSoft)
            .padding(horizontal = 12.dp, vertical = 8.dp)
            .clearAndSetSemantics { contentDescription = label },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(painterResource(R.drawable.sym_flame), null, tint = MizuColors.AmberText, modifier = Modifier.size(18.dp))
        Text(days.toString(), color = MizuColors.AmberText, style = focusNumber(16))
    }
}

@Composable
private fun Header(data: AppData, name: String, now: ZonedDateTime, actions: HomeActions) {
    val streak = data.streak()
    Row(
        Modifier.fillMaxWidth().padding(top = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                greetingFor(now.hour, name).text(), modifier = Modifier.semantics { heading() },
                color = MizuColors.Text, fontSize = 22.sp, fontWeight = FontWeight.SemiBold,
                maxLines = 2, overflow = TextOverflow.Ellipsis
            )
            if (data.isGuest) GuestChip()
        }
        StreakChip(streak.days, stringResource(R.string.focus_streak_label, streak.days), actions.onStreak)
        val waiting = data.updates().count { it.needsAction }
        LineIconButton(
            R.drawable.sym_bell,
            if (waiting > 0) stringResource(R.string.home_updates_waiting, waiting) else stringResource(R.string.home_updates),
            actions.onBell, dot = waiting > 0
        )
    }
}

/** The hero: water (the vessel and the numbers), and swiped across, meals. */
@Composable
private fun Hero(data: AppData, log: DayLog, now: ZonedDateTime, kid: Boolean, proteinGoal: Int) {
    val pager = rememberPagerState { 2 }
    MizuCard {
        HorizontalPager(state = pager, modifier = Modifier.fillMaxWidth()) { page ->
            if (page == 0) WaterHero(data, log, now) else MealsHero(log, kid, proteinGoal)
        }
        // Two dots: where you are.
        Row(Modifier.fillMaxWidth().clearAndSetSemantics {}, horizontalArrangement = Arrangement.Center) {
            repeat(2) { i ->
                Box(
                    Modifier.padding(horizontal = 3.dp).size(width = if (pager.currentPage == i) 18.dp else 6.dp, height = 6.dp)
                        .clip(MizuShapes.Pill)
                        .background(if (pager.currentPage == i) MizuColors.Accent else MizuColors.Line)
                )
            }
        }
    }
}

@Composable
private fun WaterHero(data: AppData, log: DayLog, now: ZonedDateTime) {
    val vessel = data.heroVessel()
    val percent = (log.waterProgress * 100).toInt()
    val of = stringResource(R.string.pro_of_goal, formatMl(log.waterGoalMl), percent)
    Row(
        Modifier.fillMaxWidth().heightIn(min = 200.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        CrewFill(
            vessel, log.waterProgress,
            description = stringResource(R.string.focus_ring_label, formatMl(log.hydrationMl) + " ml", percent),
            modifier = Modifier.weight(0.42f),
            bumpKey = log.water.size,
            splashStrength = (log.water.lastOrNull()?.ml ?: 250) / 250f
        )
        Column(Modifier.weight(0.58f).semantics(mergeDescendants = true) {}, verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(formatMl(log.hydrationMl), style = focusNumber(44), color = MizuColors.Text, maxLines = 1)
            Text(of, color = if (log.isDone) MizuColors.Success else MizuColors.Muted, fontSize = 14.sp)
            Spacer(Modifier.height(8.dp))
            Text(vessel.proName(), color = MizuColors.Text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 2)
            Text(vessel.rarityLabel(), color = MizuColors.Link, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(8.dp))
            val pace = log.pace(now)
            Text(
                when (pace) {
                    Pace.Done -> stringResource(R.string.focus_goal_reached)
                    Pace.NotStarted -> stringResource(R.string.focus_pace_start, formatMl(log.waterGoalMl))
                    is Pace.OnTrack -> stringResource(R.string.focus_pace_on_track, formatMl(pace.leftMl), timeLabel(pace.finishAt))
                    is Pace.Behind -> stringResource(R.string.focus_pace_behind, formatMl(pace.leftMl))
                },
                color = if (pace == Pace.Done) MizuColors.Success else MizuColors.Muted, fontSize = 13.sp, lineHeight = 18.sp
            )
        }
    }
}

/** Meals: a calorie ring with protein inside (kid mode: how many of the four meals, no calories). */
@Composable
private fun MealsHero(log: DayLog, kid: Boolean, proteinGoal: Int) {
    val logged = MealType.entries.count { t -> log.meals.any { it.type == t } }
    val kcalShare = if (log.kcalGoal > 0) log.kcal / log.kcalGoal.toFloat() else 0f
    val proteinShare = if (proteinGoal > 0) log.proteinG / proteinGoal.toFloat() else 0f
    val water = MizuColors.Accent
    val orange = MizuColors.Button
    val track = MizuColors.Track
    Row(
        Modifier.fillMaxWidth().heightIn(min = 200.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Box(
            Modifier.weight(0.42f).height(150.dp).clearAndSetSemantics {}.drawBehind {
                val outer = size.minDimension / 2 - 8.dp.toPx()
                val w = 12.dp.toPx()
                fun ring(r: Float, share: Float, color: Color) {
                    val tl = Offset(center.x - r, center.y - r)
                    drawCircle(track, r, center, style = Stroke(w))
                    if (share > 0f) drawArc(color, -90f, 360f * share.coerceIn(0f, 1f), false, tl, Size(r * 2, r * 2), style = Stroke(w, cap = StrokeCap.Round))
                }
                if (kid) ring(outer, logged / 4f, orange)
                else {
                    ring(outer, kcalShare, orange)
                    ring(outer - w * 1.6f, proteinShare, water)
                }
            }
        )
        Column(Modifier.weight(0.58f).semantics(mergeDescendants = true) {}, verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(stringResource(R.string.home_meals), color = MizuColors.Muted, fontSize = 13.sp)
            if (kid) {
                // Kid mode never shows calories.
                Text(stringResource(R.string.focus_meals_kid, logged), style = focusNumber(28), color = MizuColors.Text)
            } else {
                Text(formatMl(log.kcal), style = focusNumber(44), color = MizuColors.Text, maxLines = 1)
                Text(stringResource(R.string.pro_kcal_of, formatMl(log.kcalGoal)), color = MizuColors.Muted, fontSize = 14.sp)
                Spacer(Modifier.height(8.dp))
                Text(stringResource(R.string.pro_protein, log.proteinG, proteinGoal), color = MizuColors.Link, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                Text(stringResource(R.string.focus_meals_kid, logged), color = MizuColors.Muted, fontSize = 13.sp)
            }
        }
    }
}

/** Four tiles: two quick adds, today's meals, and the rank with the league position. */
@Composable
private fun Tiles(data: AppData, log: DayLog, kid: Boolean, actions: HomeActions) {
    val haptics = rememberHaptics()
    val water = remember { drinkById("water") }
    val glass = stringResource(R.string.pro_tile_glass)
    val bottle = stringResource(R.string.pro_tile_bottle)
    val rank = rankFor(data.bestStreak())
    val league = data.leaguePosition()
    val logged = MealType.entries.count { t -> log.meals.any { it.type == t } }
    val tiles = listOf(
        Tile(R.drawable.sym_drop, "+250", glass, stringResource(R.string.focus_quick_label, 250)) {
            haptics.confirm()
            actions.onAdd(water, 250)
        },
        Tile(R.drawable.sym_drop, "+500", bottle, stringResource(R.string.focus_quick_label, 500)) {
            haptics.confirm()
            actions.onAdd(water, 500)
        },
        if (kid) Tile(R.drawable.sym_meals, "$logged/4", stringResource(R.string.pro_tile_meals), null, actions.onMeals)
        else Tile(R.drawable.sym_meals, formatMl(log.kcal), stringResource(R.string.pro_tile_kcal), null, actions.onMeals),
        Tile(
            rankSymbol(rank.name), rank.name,
            league?.let { stringResource(R.string.pro_tile_league, it) } ?: stringResource(R.string.pro_tile_league_join),
            null, actions.onGoals
        )
    )
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        tiles.chunked(2).forEach { row ->
            Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                row.forEach { TileCard(it, Modifier.weight(1f).fillMaxHeight()) }
            }
        }
    }
}

private class Tile(@DrawableRes val icon: Int, val value: String, val label: String, val spoken: String?, val onClick: () -> Unit)

@Composable
private fun TileCard(tile: Tile, modifier: Modifier) {
    Surface(
        onClick = tile.onClick,
        modifier = modifier.heightIn(min = 104.dp).semantics(mergeDescendants = true) {
            tile.spoken?.let { contentDescription = it }
        },
        shape = MizuShapes.Control, color = MizuColors.Card, contentColor = MizuColors.Text,
        border = BorderStroke(1.dp, MizuColors.Line)
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(painterResource(tile.icon), null, tint = MizuColors.Accent, modifier = Modifier.size(22.dp))
                Spacer(Modifier.weight(1f))
                // The arrow chip.
                Box(
                    Modifier.size(28.dp).clip(CircleShape).background(MizuColors.CardHi),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(painterResource(R.drawable.sym_chevron), null, tint = MizuColors.Text, modifier = Modifier.size(18.dp))
                }
            }
            Text(tile.value, style = focusNumber(24), color = MizuColors.Text, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(tile.label, color = MizuColors.Muted, fontSize = 13.sp, maxLines = 2)
        }
    }
}

/** Today's drinks, newest first. Swiping the newest one away undoes it (within the undo limits). */
@Composable
private fun Timeline(log: DayLog, now: ZonedDateTime, onUndo: () -> Unit) {
    val entries = log.water.reversed()
    val canUndo = log.undosLeft() > 0
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        FocusSectionTitle(stringResource(R.string.pro_timeline))
        if (entries.isEmpty()) {
            Text(stringResource(R.string.pro_timeline_empty), color = MizuColors.Muted, fontSize = 14.sp)
            return@Column
        }
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            itemsIndexed(entries, key = { _, e -> e.id }) { i, entry ->
                val time = Instant.ofEpochMilli(entry.time).atZone(now.zone).toLocalTime()
                val text = "${timeLabel(time)} · ${formatMl(entry.ml)} ml"
                if (i == 0 && canUndo) key(entry.id) {
                    val undoLabel = stringResource(R.string.pro_undo_action)
                    val state = rememberSwipeToDismissBoxState(confirmValueChange = { value ->
                        if (value != SwipeToDismissBoxValue.Settled) onUndo()
                        value != SwipeToDismissBoxValue.Settled
                    })
                    SwipeToDismissBox(
                        state = state,
                        backgroundContent = {
                            Box(
                                Modifier.fillMaxSize().clip(MizuShapes.Pill).background(MizuColors.Red.copy(alpha = 0.18f)),
                                contentAlignment = Alignment.Center
                            ) { Icon(painterResource(R.drawable.sym_close), null, tint = MizuColors.Red, modifier = Modifier.size(18.dp)) }
                        },
                        modifier = Modifier.semantics {
                            customActions = listOf(CustomAccessibilityAction(undoLabel) { onUndo(); true })
                        }
                    ) { LogChip(text, newest = true) }
                } else LogChip(text, newest = i == 0)
            }
        }
        if (canUndo) Text(stringResource(R.string.pro_swipe_undo), color = MizuColors.Muted, fontSize = 12.sp)
    }
}

@Composable
private fun LogChip(text: String, newest: Boolean) {
    Row(
        Modifier
            .clip(MizuShapes.Pill)
            .background(if (newest) MizuColors.CardHi else MizuColors.Card)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(painterResource(R.drawable.sym_drop), null, tint = MizuColors.Accent, modifier = Modifier.size(16.dp))
        Text(text, color = MizuColors.Text, fontSize = 14.sp, maxLines = 1)
    }
}

/** One short line from the coach. */
@Composable
private fun CoachLine(text: String) {
    Row(
        Modifier.fillMaxWidth().semantics(mergeDescendants = true) {},
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(painterResource(R.drawable.sym_bolt), null, tint = MizuColors.AmberText, modifier = Modifier.size(20.dp))
        Text(text, color = MizuColors.Text, fontSize = 15.sp, lineHeight = 21.sp, modifier = Modifier.weight(1f))
    }
}

/** A plain notice card: a title and a line of text. */
@Composable
internal fun Notice(title: String, text: String, color: Color = MizuColors.Accent) {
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
                stringResource(R.string.focus_badge_today, def.name),
                modifier = Modifier.weight(1f), color = MizuColors.Text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold
            )
        }
    }
}
