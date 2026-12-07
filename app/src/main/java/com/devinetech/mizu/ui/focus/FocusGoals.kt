package com.devinetech.mizu.ui.focus

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.devinetech.mizu.R
import com.devinetech.mizu.data.AppData
import com.devinetech.mizu.data.BadgeTier
import com.devinetech.mizu.data.RANKS
import com.devinetech.mizu.data.badgeDef
import com.devinetech.mizu.data.bestStreak
import com.devinetech.mizu.data.nextRank
import com.devinetech.mizu.data.rankFor
import com.devinetech.mizu.data.streak
import com.devinetech.mizu.data.week
import com.devinetech.mizu.ui.badges.BadgeUnlockDialog
import com.devinetech.mizu.ui.badges.badgeGallery
import com.devinetech.mizu.ui.components.MizuCard
import com.devinetech.mizu.ui.screens.historyItems
import com.devinetech.mizu.ui.theme.MizuColors
import com.devinetech.mizu.ui.theme.focusNumber
import java.time.format.TextStyle
import java.util.Locale

/**
 * Focus's Goals: the streak, the rank ladder as a plain progression with insignia, then the
 * same badges (drawn as medals) and history as Playful.
 */
@Composable
fun FocusGoals(data: AppData) {
    var tier by rememberSaveable { mutableStateOf<BadgeTier?>(null) }
    var open by rememberSaveable { mutableStateOf<String?>(null) }
    open?.let { id -> badgeDef(id)?.let { BadgeUnlockDialog(it, data, celebrate = false, onClose = { open = null }) } }

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(
                stringResource(R.string.tab_goals), modifier = Modifier.semantics { heading() },
                color = MizuColors.Text, fontSize = 26.sp, fontWeight = FontWeight.SemiBold
            )
        }
        item { StreakCard(data) }
        item { RankCard(data) }
        badgeGallery(data, tier, onTier = { tier = it }, onOpen = { open = it.id })
        item {
            Text(
                stringResource(R.string.tab_history), color = MizuColors.Text, fontSize = 20.sp, fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(top = 16.dp).semantics { heading() }
            )
        }
        historyItems(data)
    }
}

@Composable
private fun StreakCard(data: AppData) {
    val streak = data.streak()
    val best = data.bestStreak()
    MizuCard {
        Row(
            Modifier.fillMaxWidth().semantics(mergeDescendants = true) {},
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                painterResource(R.drawable.sym_flame), null,
                tint = if (streak.doneToday) MizuColors.AmberText else MizuColors.Muted, modifier = Modifier.size(32.dp)
            )
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.focus_streak_title), color = MizuColors.Muted, fontSize = 13.sp)
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(streak.days.toString(), style = focusNumber(36), color = MizuColors.Text)
                    Text(
                        " " + stringResource(R.string.focus_days_unit), color = MizuColors.Muted, fontSize = 15.sp,
                        modifier = Modifier.padding(bottom = 6.dp)
                    )
                }
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(stringResource(R.string.focus_best), color = MizuColors.Muted, fontSize = 13.sp)
                Text(best.toString(), style = focusNumber(22), color = MizuColors.Text)
            }
        }
        // The week, Monday to Sunday: filled for a goal day, ringed for today.
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            data.week().forEach { day ->
                val name = day.date.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.getDefault())
                val label = stringResource(if (day.done) R.string.focus_week_done else R.string.focus_week_open, name)
                Column(
                    Modifier.clearAndSetSemantics { contentDescription = label },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        Modifier
                            .size(26.dp)
                            .clip(CircleShape)
                            .background(if (day.done) MizuColors.Accent else MizuColors.Track)
                            .then(if (day.isToday) Modifier.border(2.dp, MizuColors.Text, CircleShape) else Modifier)
                    )
                    Text(name, color = if (day.isToday) MizuColors.Text else MizuColors.Muted, fontSize = 11.sp, maxLines = 1)
                }
            }
        }
        Text(
            stringResource(
                when {
                    streak.doneToday -> R.string.focus_streak_done
                    streak.days > 0 -> R.string.focus_streak_keep
                    else -> R.string.focus_streak_start
                }
            ),
            color = MizuColors.Muted, fontSize = 14.sp
        )
    }
}

/** The current rank, the way to the next one, and the whole ladder. Ranks follow the best streak. */
@Composable
private fun RankCard(data: AppData) {
    val best = data.bestStreak()
    val rank = rankFor(best)
    val next = nextRank(best)
    MizuCard {
        Row(
            Modifier.semantics(mergeDescendants = true) {},
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Insignia(rank.name, reached = true, size = 56.dp)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(stringResource(R.string.goals_current_rank), color = MizuColors.Muted, fontSize = 13.sp)
                Text(rank.name, color = MizuColors.Text, fontSize = 22.sp, fontWeight = FontWeight.SemiBold)
            }
        }
        if (next != null) {
            ThinProgress((best - rank.minStreak) / (next.minStreak - rank.minStreak).toFloat())
            Text(stringResource(R.string.goals_more, next.minStreak - best, next.name), color = MizuColors.Muted, fontSize = 13.sp)
        } else {
            Text(stringResource(R.string.focus_rank_top), color = MizuColors.Muted, fontSize = 13.sp)
        }
        Column(Modifier.padding(top = 8.dp)) {
            RANKS.forEachIndexed { i, r ->
                val reached = best >= r.minStreak
                val current = r == rank
                val status = stringResource(
                    when {
                        current -> R.string.rank_you
                        reached -> R.string.rank_earned
                        else -> R.string.rank_locked
                    }
                )
                Row(
                    Modifier.fillMaxWidth().semantics(mergeDescendants = true) {},
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Insignia(r.name, reached)
                        // The line joining each rank to the next.
                        if (i < RANKS.lastIndex) Box(
                            Modifier.width(2.dp).height(14.dp)
                                .background(if (best >= RANKS[i + 1].minStreak) MizuColors.Accent else MizuColors.Line)
                        )
                    }
                    Column(Modifier.weight(1f).padding(bottom = if (i < RANKS.lastIndex) 16.dp else 0.dp)) {
                        Text(
                            r.name, color = if (reached) MizuColors.Text else MizuColors.Muted,
                            fontSize = 16.sp, fontWeight = if (current) FontWeight.SemiBold else FontWeight.Normal
                        )
                        Text(
                            if (r.minStreak == 0) stringResource(R.string.rank_perk_first)
                            else stringResource(R.string.goals_streak, r.minStreak),
                            color = MizuColors.Muted, fontSize = 13.sp
                        )
                    }
                    Text(
                        status, color = if (current) MizuColors.Link else MizuColors.Muted, fontSize = 13.sp,
                        fontWeight = if (current) FontWeight.SemiBold else FontWeight.Normal,
                        modifier = Modifier.padding(bottom = if (i < RANKS.lastIndex) 16.dp else 0.dp)
                    )
                }
            }
        }
    }
}
