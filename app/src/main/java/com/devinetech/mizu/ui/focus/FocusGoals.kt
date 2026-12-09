package com.devinetech.mizu.ui.focus

import androidx.compose.runtime.remember
import com.devinetech.mizu.data.DropLegend
import com.devinetech.mizu.data.DropLegends
import com.devinetech.mizu.data.dropState
import com.devinetech.mizu.ui.drops.DropShowroom
import com.devinetech.mizu.ui.drops.dropCollection

import com.devinetech.mizu.ui.components.proPicked
import androidx.compose.material3.HorizontalDivider
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.devinetech.mizu.R
import com.devinetech.mizu.data.CrewAvatars
import com.devinetech.mizu.data.CrewAvatar
import com.devinetech.mizu.data.AppData
import com.devinetech.mizu.data.BadgeTier
import com.devinetech.mizu.data.Player
import com.devinetech.mizu.data.RANKS
import com.devinetech.mizu.data.Rarity
import com.devinetech.mizu.data.Vessel
import com.devinetech.mizu.data.Vessels
import com.devinetech.mizu.data.badgeDef
import com.devinetech.mizu.data.bestStreak
import com.devinetech.mizu.data.boardView
import com.devinetech.mizu.data.canCollect
import com.devinetech.mizu.data.hasAccount
import com.devinetech.mizu.data.hasVessel
import com.devinetech.mizu.data.nameRes
import com.devinetech.mizu.data.neededPlan
import com.devinetech.mizu.data.nextRank
import com.devinetech.mizu.data.rankFor
import com.devinetech.mizu.data.shownVessel
import com.devinetech.mizu.data.streak
import com.devinetech.mizu.data.todayLog
import com.devinetech.mizu.data.waterProgress
import com.devinetech.mizu.data.week
import com.devinetech.mizu.data.Buddies
import com.devinetech.mizu.ui.badges.BadgeUnlockDialog
import com.devinetech.mizu.ui.badges.badgeGallery
import com.devinetech.mizu.ui.components.MizuCard
import com.devinetech.mizu.ui.components.SegmentedTabs
import com.devinetech.mizu.ui.theme.MizuColors
import com.devinetech.mizu.ui.theme.MizuShapes
import com.devinetech.mizu.ui.theme.focusNumber
import java.time.format.TextStyle
import java.util.Locale

/** What Crew's actions do: choose the vessel Home fills, and open the full league page. */
class CrewActions(
    val onSetVessel: (Vessel?) -> Unit = {},
    /** A crew avatar was seen (showroom or unlock): its "New" dot goes. */
    val onSeen: (CrewAvatar) -> Unit = {},
    val onLeague: () -> Unit = {},
    /** Drop Legends: pick the active legend, and one was seen in the showroom (no "New" dot). */
    val onSetDrop: (DropLegend) -> Unit = {},
    val onDropSeen: (DropLegend) -> Unit = {}
)

/** Each rarity's colour: the line along a vessel's card, and its name. */
fun Rarity.proColor(): Color = when (this) {
    Rarity.COMMON -> Color(0xFF8A94A3)
    Rarity.RARE -> Color(0xFF3D8BFF)
    Rarity.EPIC -> Color(0xFFB57CFF)
    Rarity.LEGENDARY -> Color(0xFFFFB020)
}

/**
 * Pro's Crew: the collection as vessels (shared with the buddies), the ranks as metal insignia,
 * the 55 badges as medals, and the weekly league.
 */
@Composable
fun FocusGoals(data: AppData, actions: CrewActions = CrewActions(), startSegment: Int = 0, startDrop: String? = null) {
    var segment by rememberSaveable { mutableIntStateOf(startSegment) }
    var tier by rememberSaveable { mutableStateOf<BadgeTier?>(null) }
    var openBadge by rememberSaveable { mutableStateOf<String?>(null) }
    var openAvatar by rememberSaveable { mutableStateOf<String?>(null) }
    var openDrop by rememberSaveable { mutableStateOf(startDrop) }
    val drops = remember(data) { data.dropState() }
    openDrop?.let { id ->
        DropLegends.byId(id)?.takeIf { drops.isUnlocked(it) }?.let { legend ->
            DropShowroom(data, drops, legend, actions.onSetDrop, actions.onDropSeen, onClose = { openDrop = null })
        }
    }
    var filter by rememberSaveable { mutableStateOf(CrewFilter.ALL) }
    openBadge?.let { id -> badgeDef(id)?.let { BadgeUnlockDialog(it, data, celebrate = false, onClose = { openBadge = null }) } }
    openAvatar?.let { id ->
        CrewAvatars.byId(id)?.let { avatar ->
            CrewShowroom(
                data, avatar,
                onSetActive = { actions.onSetVessel(Vessels.forBuddy(it.buddyId)) },
                onSeen = actions.onSeen,
                onClose = { openAvatar = null }
            )
        }
    }

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(
                stringResource(R.string.tab_crew), modifier = Modifier.semantics { heading() },
                color = MizuColors.Text, fontSize = 26.sp, fontWeight = FontWeight.SemiBold
            )
        }
        item {
            SegmentedTabs(
                listOf(
                    stringResource(R.string.crew_vessels), stringResource(R.string.crew_ranks),
                    stringResource(R.string.goals_badges), stringResource(R.string.crew_league)
                ),
                segment, { segment = it }
            )
        }
        when (segment) {
            // Pro's crew is the 60 Drop Legends (the old crystal crew carried over into them).
            0 -> dropCollection(data, drops, filter, { filter = it }) { openDrop = it.id }
            1 -> {
                item { StreakCard(data) }
                item { RankCard(data) }
            }
            2 -> badgeGallery(data, tier, onTier = { tier = it }, onOpen = { openBadge = it.id })
            else -> league(data, actions.onLeague)
        }
    }
}

// ---------- Vessels ----------

private fun androidx.compose.foundation.lazy.LazyListScope.vessels(data: AppData, onOpen: (Vessel) -> Unit) {
    val owned = Vessels.all.count { data.hasVessel(it) }
    item {
        Row(verticalAlignment = Alignment.Bottom, modifier = Modifier.semantics(mergeDescendants = true) {}) {
            Text(owned.toString(), style = focusNumber(36), color = MizuColors.Text)
            Text(
                " / ${Vessels.all.size} " + stringResource(R.string.pro_crew_collected), color = MizuColors.Muted, fontSize = 15.sp,
                modifier = Modifier.padding(bottom = 6.dp)
            )
        }
    }
    items(Vessels.all.chunked(3), key = { row -> "vessels_" + row.first().id }) { row ->
        Row(Modifier.fillMaxWidth().height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            row.forEach { VesselCard(it, data, Modifier.weight(1f).fillMaxHeight()) { onOpen(it) } }
            repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
        }
    }
}

/** What's known about one vessel: collected, being filled today, or what unlocks it. */
@Composable
private fun vesselStatus(vessel: Vessel, data: AppData): String {
    val buddy = Buddies.byId(vessel.buddyId)
    val today = data.todayLog()
    return when {
        data.hasVessel(vessel) && !vessel.hasCrewArt() -> stringResource(R.string.crew_coming_soon, vessel.rarityLabel())
        data.hasVessel(vessel) -> vessel.rarityLabel()
        today?.characterId == vessel.buddyId -> stringResource(R.string.crew_today, (today.waterProgress * 100).toInt())
        buddy.streakDays != null -> stringResource(R.string.crew_unlock_streak, buddy.streakDays)
        !data.canCollect(buddy) -> stringResource(R.string.package_name, buddy.neededPlan().label)
        else -> stringResource(R.string.crew_unlock_goal)
    }
}

/** What a locked slot is called: Pro shows crew members, never vessels. */
@Composable
@Suppress("UnusedReceiverParameter")
private fun Vessel.lockedName(): String = stringResource(R.string.crew_locked_avatar)

@Composable
private fun VesselCard(vessel: Vessel, data: AppData, modifier: Modifier, onOpen: () -> Unit) {
    val owned = data.hasVessel(vessel)
    val today = data.todayLog()
    val filling = !owned && today?.characterId == vessel.buddyId
    val active = owned && data.shownVessel() == vessel
    val status = vesselStatus(vessel, data)
    val name = if (owned || filling) vessel.proName() else vessel.lockedName()
    Surface(
        onClick = onOpen,
        modifier = modifier.semantics(mergeDescendants = true) {
            contentDescription = "$name. $status"
            role = Role.Button
        },
        // Glass, no border: the one Home fills is brighter glass.
        shape = MizuShapes.Card,
        color = if (active) MizuColors.CardHi else MizuColors.Card
    ) {
        Column(
            Modifier.padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            CrewFill(
                vessel, if (owned) 0.72f else if (filling) today?.waterProgress ?: 0f else 0f, description = null,
                modifier = Modifier.fillMaxWidth(0.9f), live = false, locked = !owned && !filling
            )
            Text(
                name, color = if (owned) MizuColors.Text else MizuColors.Muted, fontSize = 13.sp,
                textAlign = TextAlign.Center, maxLines = 2, lineHeight = 16.sp
            )
            Text(status, color = MizuColors.Muted, fontSize = 12.sp, textAlign = TextAlign.Center, maxLines = 2, lineHeight = 15.sp)
        }
    }
}

/**
 * One vessel, full screen and live: it leans as the phone tilts. A collected one can be set as
 * the one Home fills.
 */
@Composable
private fun Showroom(vessel: Vessel, data: AppData, onSet: (Vessel?) -> Unit, onClose: () -> Unit) {
    val owned = data.hasVessel(vessel)
    val active = owned && data.shownVessel() == vessel && data.activeVessel == vessel.id
    val status = vesselStatus(vessel, data)
    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        Box(Modifier.fillMaxSize().background(MizuColors.Bg)) {
            Column(
                Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .verticalScroll(rememberScrollState())
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically)
            ) {
                // Rarity colours are bright: on the light theme they'd be too faint as text.
                Text(
                    vessel.rarityLabel(), color = if (MizuColors.isDark) vessel.rarity.proColor() else MizuColors.Link,
                    fontSize = 14.sp, fontWeight = FontWeight.SemiBold
                )
                CrewFill(
                    vessel, if (owned) 0.7f else 0f,
                    description = if (owned) vessel.proName() else vessel.lockedName(),
                    modifier = Modifier.width(220.dp), live = owned, locked = !owned
                )
                Text(
                    if (owned) vessel.proName() else vessel.lockedName(), color = MizuColors.Text,
                    fontSize = 28.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center, modifier = Modifier.semantics { heading() }
                )
                Text(status, color = MizuColors.Muted, fontSize = 15.sp, textAlign = TextAlign.Center)
                if (owned) {
                    if (active) {
                        Text(stringResource(R.string.crew_active), color = MizuColors.Success, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                        OutlinedButton(
                            onClick = { onSet(null); onClose() }, modifier = Modifier.heightIn(min = 52.dp),
                            shape = MizuShapes.Control, border = BorderStroke(1.dp, MizuColors.Line)
                        ) { Text(stringResource(R.string.crew_use_today), color = MizuColors.Text) }
                    } else {
                        Button(
                            onClick = { onSet(vessel); onClose() }, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                            shape = MizuShapes.Control,
                            colors = ButtonDefaults.buttonColors(containerColor = MizuColors.Button, contentColor = MizuColors.OnButton)
                        ) { Text(stringResource(R.string.crew_set_active), fontWeight = FontWeight.SemiBold) }
                    }
                }
                TextButton(onClick = onClose, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text(stringResource(R.string.crew_close), color = MizuColors.Link, fontSize = 16.sp)
                }
            }
        }
    }
}

// ---------- Ranks ----------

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
            Box(
                Modifier.size(52.dp).clip(CircleShape).background(MizuColors.AmberSoft),
                contentAlignment = Alignment.Center
            ) {
                Icon(painterResource(R.drawable.sym_flame), null, tint = MizuColors.AmberText, modifier = Modifier.size(30.dp))
            }
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.focus_streak_title), color = MizuColors.Muted, fontSize = 13.sp)
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(streak.days.toString(), style = focusNumber(40), color = MizuColors.Text)
                    Text(
                        " " + stringResource(R.string.focus_days_unit), color = MizuColors.Muted, fontSize = 15.sp,
                        modifier = Modifier.padding(bottom = 7.dp)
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
                            .background(if (day.done) MizuColors.Button else MizuColors.Track)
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

/** The current rank, the way to the next one, and the whole ladder as metal insignia. */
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
            Insignia(rank.name, reached = true, size = 64.dp)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(stringResource(R.string.goals_current_rank), color = MizuColors.Muted, fontSize = 13.sp)
                Text(rank.name, color = MizuColors.Text, fontSize = 26.sp, fontWeight = FontWeight.Light)
            }
        }
        if (next != null) {
            ThinProgress((best - rank.minStreak) / (next.minStreak - rank.minStreak).toFloat(), color = MizuColors.Accent)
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
                        Insignia(r.name, reached, size = 44.dp)
                        // The line joining each rank to the next.
                        if (i < RANKS.lastIndex) Box(
                            Modifier.width(2.dp).height(14.dp)
                                .background(if (best >= RANKS[i + 1].minStreak) MizuColors.Accent else MizuColors.Line)
                        )
                    }
                    Column(Modifier.weight(1f).padding(bottom = if (i < RANKS.lastIndex) 16.dp else 0.dp)) {
                        Text(
                            r.name, color = if (reached) MizuColors.Text else MizuColors.Muted,
                            fontSize = 16.sp, fontWeight = if (current) FontWeight.Medium else FontWeight.Normal
                        )
                        Text(
                            if (r.minStreak == 0) stringResource(R.string.rank_perk_first)
                            else stringResource(R.string.goals_streak, r.minStreak),
                            color = MizuColors.Muted, fontSize = 13.sp
                        )
                    }
                    Text(
                        status, color = if (current) MizuColors.Text else MizuColors.Muted, fontSize = 13.sp,
                        fontWeight = if (current) FontWeight.Medium else FontWeight.Normal,
                        modifier = Modifier.padding(bottom = if (i < RANKS.lastIndex) 16.dp else 0.dp)
                    )
                }
            }
        }
    }
}

// ---------- League ----------

private fun androidx.compose.foundation.lazy.LazyListScope.league(data: AppData, onLeague: () -> Unit) {
    val view = data.boardView()
    if (!data.hasAccount || view.top.isEmpty()) {
        item {
            MizuCard {
                FocusSectionTitle(stringResource(R.string.crew_league_title))
                Text(
                    stringResource(if (data.hasAccount) R.string.crew_league_join else R.string.crew_league_account),
                    color = MizuColors.Muted, fontSize = 14.sp, lineHeight = 20.sp
                )
                Button(
                    onClick = onLeague, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp), shape = MizuShapes.Control,
                    colors = ButtonDefaults.buttonColors(containerColor = MizuColors.Button, contentColor = MizuColors.OnButton)
                ) { Text(stringResource(R.string.crew_league_open), fontWeight = FontWeight.Medium) }
            }
        }
        return
    }
    // A clean list in one glass card: place, name and rank, points. Your own row sits in a glass pill.
    item(key = "league_list") {
        MizuCard {
            FocusSectionTitle(stringResource(R.string.crew_league_title))
            Column {
                view.top.forEachIndexed { i, player ->
                    if (i > 0 && !player.isYou && !view.top[i - 1].isYou) HorizontalDivider(color = MizuColors.Line)
                    LeagueRow(player, position = i + 1)
                }
                view.you?.let { you ->
                    Spacer(Modifier.height(6.dp))
                    LeagueRow(you, position = null)
                }
            }
        }
    }
    item {
        TextButton(onClick = onLeague, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
            Text(stringResource(R.string.crew_league_open), color = MizuColors.Link, fontSize = 15.sp)
        }
    }
}

/** The top three: second, first and third, the first one raised. */
@Composable
private fun Podium(top: List<Player>) {
    val order = listOfNotNull(top.getOrNull(1)?.let { it to 2 }, top.getOrNull(0)?.let { it to 1 }, top.getOrNull(2)?.let { it to 3 })
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.Bottom) {
        order.forEach { (player, place) ->
            val metal = when (place) {
                1 -> Color(0xFFE6C15C)
                2 -> Color(0xFFC9D3DE)
                else -> Color(0xFFC8895B)
            }
            Surface(
                modifier = Modifier.weight(1f).heightIn(min = if (place == 1) 150.dp else 124.dp)
                    .semantics(mergeDescendants = true) {},
                shape = MizuShapes.Control,
                color = if (player.isYou) MizuColors.CardHi else MizuColors.Card,
                border = BorderStroke(if (player.isYou) 2.dp else 1.dp, if (player.isYou) MizuColors.Button else MizuColors.Line)
            ) {
                Column(Modifier.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Box(Modifier.size(30.dp).clip(CircleShape).background(metal), contentAlignment = Alignment.Center) {
                        Text(place.toString(), color = Color(0xFF1A1206), fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    }
                    Text(player.name, color = MizuColors.Text, fontSize = 12.sp, textAlign = TextAlign.Center, maxLines = 2, lineHeight = 15.sp, overflow = TextOverflow.Ellipsis)
                    Text(player.points.toString(), style = focusNumber(22), color = MizuColors.Text)
                    Text(stringResource(R.string.crew_points), color = MizuColors.Muted, fontSize = 11.sp)
                }
            }
        }
    }
}

/** One row: place, name, rank and points. [position] null is this user's own row, pinned below. */
@Composable
private fun LeagueRow(player: Player, position: Int?) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(MizuShapes.Pill)
            .then(if (player.isYou) Modifier.background(proPicked) else Modifier)
            .heightIn(min = 52.dp)
            .padding(horizontal = 12.dp, vertical = 8.dp)
            .semantics(mergeDescendants = true) {},
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(position?.toString() ?: "·", style = focusNumber(17), color = MizuColors.Muted, modifier = Modifier.width(26.dp))
        Insignia(player.rank, reached = true, size = 28.dp)
        Column(Modifier.weight(1f)) {
            Text(player.name, color = MizuColors.Text, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(player.rank, color = MizuColors.Muted, fontSize = 13.sp)
        }
        Text(player.points.toString(), style = focusNumber(20), color = MizuColors.Text)
    }
}
