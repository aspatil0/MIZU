package com.devinetech.mizu.ui.screens

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.devinetech.mizu.R
import com.devinetech.mizu.data.AppData
import com.devinetech.mizu.data.Buddies
import com.devinetech.mizu.data.MAX_WEEKLY_POINTS
import com.devinetech.mizu.data.Player
import com.devinetech.mizu.data.boardUpdated
import com.devinetech.mizu.data.boardView
import com.devinetech.mizu.data.nicknameIdeas
import com.devinetech.mizu.ui.AccountWork
import com.devinetech.mizu.ui.components.EmptyState
import com.devinetech.mizu.ui.components.GlassSurface
import com.devinetech.mizu.ui.components.GoldTag
import com.devinetech.mizu.ui.components.MizuCard
import com.devinetech.mizu.ui.components.ScreenHeader
import com.devinetech.mizu.ui.components.text
import com.devinetech.mizu.ui.isBusy
import com.devinetech.mizu.ui.theme.HeadingFont
import com.devinetech.mizu.ui.theme.MizuColors
import com.devinetech.mizu.ui.theme.MizuShapes
import com.devinetech.mizu.ui.theme.Space
import java.util.Locale
import kotlin.math.abs
import kotlin.random.Random
import kotlinx.coroutines.delay

private val AVATAR_COLORS = listOf(
    Color(0xFFB79CFF), Color(0xFFFF8FA3), Color(0xFF7FD99A), Color(0xFFFFB84D),
    Color(0xFF4FD6E8), Color(0xFFC9D6E3), Color(0xFF9ED36A)
)

private fun avatarColor(p: Player) =
    if (p.isYou) MizuColors.Accent2 else AVATAR_COLORS[abs(p.name.hashCode()) % AVATAR_COLORS.size]

private fun pts(n: Int) = String.format(Locale.US, "%,d", n)

/** What people can do on the leaderboard. The view model provides all of these. */
class BoardActions(
    val refresh: () -> Unit = {},
    val join: (nickname: String) -> Unit = {},
    val hide: (Boolean) -> Unit = {}
)

/** Moves on every minute, so "Updated 5 min ago" stays right. */
@Composable
private fun rememberNow(): Long {
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(60_000)
            now = System.currentTimeMillis()
        }
    }
    return now
}

/**
 * The real leaderboard, only for account users.
 *
 * @param time only for tests, like [seed], which picks the suggested nicknames.
 */
@Composable
fun LeaderboardScreen(
    data: AppData, work: AccountWork, actions: BoardActions, onBack: () -> Unit,
    time: Long? = null, seed: Int? = null
) {
    val now = time ?: rememberNow()
    val view = remember(data) { data.boardView() }
    var choosing by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(Unit) { actions.refresh() }

    LazyColumn(
        Modifier.fillMaxSize().systemBarsPadding(),
        contentPadding = PaddingValues(Space.screen),
        verticalArrangement = Arrangement.spacedBy(Space.m)
    ) {
        item { ScreenHeader(stringResource(R.string.page_dojo), onBack) }
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(stringResource(R.string.dojo_this_week), color = MizuColors.Text, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                Text(
                    data.boardUpdated(now)?.text() ?: if (work.isBusy) stringResource(R.string.dojo_loading) else "",
                    color = MizuColors.Muted, fontSize = 13.sp, fontWeight = FontWeight.Bold
                )
            }
        }
        item {
            when {
                choosing || data.nickname.isEmpty() -> NicknameCard(
                    realName = data.profile?.name.orEmpty(),
                    seed = seed,
                    onJoin = {
                        actions.join(it)
                        choosing = false
                    },
                    onCancel = if (choosing) ({ choosing = false }) else null
                )
                data.hideFromBoard -> HiddenCard(waiting = data.removeEntry, onShow = { actions.hide(false) })
                else -> YouCard(data.nickname, onChange = { choosing = true }, onHide = { actions.hide(true) })
            }
        }
        if (work is AccountWork.Failed) {
            item {
                ErrorCard(work.error.message) {
                    TextButton(onClick = actions.refresh) {
                        Text(stringResource(R.string.guide_try_again), color = MizuColors.Link, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
        if (view.top.isEmpty()) {
            // Only once it's known that there's nobody, not while loading or after an error.
            if (data.boardUpdated(now) != null) item { EmptyBoard() }
        } else {
            item { Podium(view.top.take(3)) }
            itemsIndexed(view.top.drop(3), key = { _, p -> p.id }) { i, p -> PlayerRow(place = "${i + 4}", player = p) }
            view.you?.let { you -> item(key = "you") { PlayerRow(place = "–", player = you) } }
        }
        item {
            Text(
                stringResource(R.string.dojo_rules, pts(MAX_WEEKLY_POINTS)),
                color = MizuColors.Muted, fontSize = 12.sp, lineHeight = 17.sp, textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
            )
        }
    }
}

/** Second, first, then third place. With fewer than three players, it just shows those. */
@Composable
private fun Podium(top: List<Player>) {
    Row(
        Modifier.fillMaxWidth().padding(top = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(Space.m),
        verticalAlignment = Alignment.Bottom
    ) {
        listOf(1, 0, 2).forEach { i ->
            top.getOrNull(i)?.let { player ->
                PodiumSpot(
                    player = player,
                    place = i + 1,
                    height = when (i) { 0 -> 120.dp; 1 -> 88.dp; else -> 68.dp },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

/**
 * Choose a nickname from the suggestions. Nothing is typed, which keeps real names, phone
 * numbers and insults off the leaderboard.
 *
 * @param onCancel null when someone is joining for the first time.
 */
@Composable
private fun NicknameCard(realName: String, seed: Int?, onJoin: (String) -> Unit, onCancel: (() -> Unit)?) {
    var round by rememberSaveable { mutableIntStateOf(seed ?: Random.nextInt()) }
    var chosen by rememberSaveable { mutableStateOf("") }
    val ideas = remember(round, realName) { nicknameIdeas(realName, Random(round)) }

    MizuCard {
        Text(
            stringResource(if (onCancel == null) R.string.dojo_choose_join else R.string.dojo_choose_new),
            modifier = Modifier.semantics { heading() }, color = MizuColors.Text,
            fontSize = 20.sp, fontFamily = HeadingFont, fontWeight = FontWeight.SemiBold
        )
        Text(
            stringResource(R.string.dojo_real_name),
            color = MizuColors.Muted, fontSize = 14.sp, lineHeight = 20.sp
        )
        Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(Space.s)) {
            ideas.forEach { idea ->
                val on = idea == chosen
                Surface(
                    selected = on,
                    onClick = { chosen = idea },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).semantics { role = Role.RadioButton },
                    shape = MizuShapes.Control,
                    color = if (on) MizuColors.CardHi else MizuColors.Inset,
                    border = BorderStroke(if (on) 2.dp else 1.dp, if (on) MizuColors.Accent else MizuColors.Line)
                ) {
                    Text(
                        idea, modifier = Modifier.padding(horizontal = Space.l, vertical = Space.m),
                        color = MizuColors.Text, fontSize = 16.sp, fontWeight = FontWeight.Bold
                    )
                }
            }
        }
        TextButton(onClick = {
            chosen = ""
            round++
        }) { Text(stringResource(R.string.dojo_more), color = MizuColors.Link, fontWeight = FontWeight.Bold) }
        MainButton(
            stringResource(if (onCancel == null) R.string.dojo_join else R.string.save),
            onClick = { onJoin(chosen) }, enabled = chosen in ideas
        )
        if (onCancel != null) {
            TextButton(onClick = onCancel, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.cancel), color = MizuColors.Muted)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun YouCard(nickname: String, onChange: () -> Unit, onHide: () -> Unit) {
    MizuCard {
        Text(stringResource(R.string.dojo_you_are, nickname), color = MizuColors.Text, fontSize = 17.sp, fontWeight = FontWeight.ExtraBold)
        FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Space.s)) {
            TextButton(onClick = onChange) {
                Text(stringResource(R.string.dojo_change), color = MizuColors.Link, fontWeight = FontWeight.Bold)
            }
            TextButton(onClick = onHide) {
                Text(stringResource(R.string.dojo_hide), color = MizuColors.Link, fontWeight = FontWeight.Bold)
            }
        }
    }
}

/** @param waiting their entry is still public, because it hasn't been deleted yet. */
@Composable
private fun HiddenCard(waiting: Boolean, onShow: () -> Unit) {
    MizuCard {
        Text(
            stringResource(if (waiting) R.string.dojo_hiding else R.string.dojo_hidden),
            color = MizuColors.Text, fontSize = 17.sp, fontWeight = FontWeight.ExtraBold
        )
        Text(
            stringResource(if (waiting) R.string.dojo_waiting else R.string.dojo_off),
            color = MizuColors.Muted, fontSize = 14.sp, lineHeight = 20.sp
        )
        TextButton(onClick = onShow) { Text(stringResource(R.string.dojo_show_again), color = MizuColors.Link, fontWeight = FontWeight.Bold) }
    }
}

@Composable
private fun EmptyBoard() {
    EmptyState(
        Buddies.byId("mizu"), stringResource(R.string.dojo_empty_title), stringResource(R.string.dojo_empty_text)
    )
}

@Composable
private fun Avatar(player: Player, size: Dp) {
    Box(
        Modifier
            .size(size)
            // The Legend frame: a gold ring for Premium.
            .then(if (player.legend) Modifier.border(3.dp, com.devinetech.mizu.ui.components.ProGradient, CircleShape) else Modifier)
            .clip(CircleShape)
            .background(avatarColor(player)),
        contentAlignment = Alignment.Center
    ) {
        Text(
            player.name.take(1).uppercase(),
            color = MizuColors.Ink, fontWeight = FontWeight.Bold, fontSize = (size.value * 0.42f).sp
        )
    }
}

@Composable
private fun PodiumSpot(player: Player, place: Int, height: Dp, modifier: Modifier) {
    val h by animateDpAsState(height, spring(dampingRatio = 0.5f, stiffness = 120f), label = "podium")
    Column(
        modifier.semantics(mergeDescendants = true) {},
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Space.s)) {
        Avatar(player, if (place == 1) 62.dp else 50.dp)
        if (player.legend) GoldTag("👑 Legend")
        Text(
            if (player.isYou) stringResource(R.string.name_you) else player.name,
            color = if (player.isYou) MizuColors.Link else MizuColors.Text,
            fontWeight = FontWeight.ExtraBold, fontSize = 14.sp, lineHeight = 18.sp,
            textAlign = TextAlign.Center, maxLines = 3, overflow = TextOverflow.Ellipsis
        )
        Box(
            Modifier
                .fillMaxWidth()
                .height(h)
                .clip(RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp))
                .background(if (place == 1) MizuColors.AmberSoft else MizuColors.Card),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    "$place",
                    color = when (place) { 1 -> MizuColors.AmberText; 2 -> MizuColors.Muted; else -> MizuColors.Bronze },
                    fontSize = if (place == 1) 28.sp else 22.sp, fontWeight = FontWeight.Bold
                )
                Text(stringResource(R.string.dojo_pts, pts(player.points)), color = MizuColors.Muted, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PlayerRow(place: String, player: Player) {
    GlassSurface(
        shape = MizuShapes.Card,
        color = if (player.isYou) MizuColors.CardHi else MizuColors.Card,
        border = if (player.isYou) BorderStroke(2.dp, MizuColors.Accent) else null
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .semantics(mergeDescendants = true) {}
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Space.m)
        ) {
            Text(
                place, color = if (player.isYou) MizuColors.Link else MizuColors.Muted,
                fontWeight = FontWeight.ExtraBold, modifier = Modifier.width(24.dp)
            )
            Avatar(player, 38.dp)
            Column(Modifier.weight(1f)) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(Space.s),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        if (player.isYou) stringResource(R.string.dojo_you_row, player.name) else player.name,
                        color = MizuColors.Text, fontWeight = FontWeight.ExtraBold,
                        maxLines = 3, overflow = TextOverflow.Ellipsis
                    )
                    if (player.legend) GoldTag("👑 Legend")
                }
                Text(stringResource(R.string.dojo_rank_streak, player.rank, player.streak), color = MizuColors.Muted, fontSize = 12.sp)
            }
            Text(
                pts(player.points),
                color = if (player.isYou) MizuColors.Link else MizuColors.Text,
                fontWeight = FontWeight.ExtraBold
            )
        }
    }
}
