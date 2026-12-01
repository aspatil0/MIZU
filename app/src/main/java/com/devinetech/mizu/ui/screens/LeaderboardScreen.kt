package com.devinetech.mizu.ui.screens

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.devinetech.mizu.data.AppData
import com.devinetech.mizu.data.Player
import com.devinetech.mizu.data.leaderboard
import com.devinetech.mizu.ui.components.GlassSurface
import com.devinetech.mizu.ui.components.GoldTag
import com.devinetech.mizu.ui.components.SegmentedTabs
import com.devinetech.mizu.ui.theme.HeadingFont
import com.devinetech.mizu.ui.theme.MizuColors
import com.devinetech.mizu.ui.theme.MizuShapes
import com.devinetech.mizu.ui.theme.Space
import java.util.Locale
import kotlin.math.abs

private val AVATAR_COLORS = listOf(
    Color(0xFFB79CFF), Color(0xFFFF8FA3), Color(0xFF7FD99A), Color(0xFFFFB84D),
    Color(0xFF4FD6E8), Color(0xFFC9D6E3), Color(0xFF9ED36A)
)

private fun avatarColor(p: Player) =
    if (p.isYou) MizuColors.Aqua else AVATAR_COLORS[abs(p.name.hashCode()) % AVATAR_COLORS.size]

private fun pts(n: Int) = String.format(Locale.US, "%,d", n)

@Composable
fun LeaderboardScreen(data: AppData) {
    var scope by rememberSaveable { mutableIntStateOf(0) }
    val players = remember(data, scope) { data.leaderboard(scope) }
    val top = players.take(3)
    val rest = players.drop(3)

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(Space.screen),
        verticalArrangement = Arrangement.spacedBy(Space.m)
    ) {
        item {
            Row(verticalAlignment = Alignment.Bottom) {
                Text("The Dojo", color = MizuColors.Text, fontSize = 26.sp, fontFamily = HeadingFont, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                Text("This week", color = MizuColors.Muted, fontSize = 13.sp, fontWeight = FontWeight.Bold)
            }
        }
        item { SegmentedTabs(listOf("Friends", "My college", "City"), scope, { scope = it }) }
        item {
            Row(
                Modifier.fillMaxWidth().padding(top = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(Space.m),
                verticalAlignment = Alignment.Bottom
            ) {
                // podium order: 2nd, 1st, 3rd
                listOf(1, 0, 2).forEach { i ->
                    val p = top.getOrNull(i)
                    if (p != null) {
                        PodiumSpot(
                            player = p,
                            place = i + 1,
                            height = when (i) { 0 -> 120.dp; 1 -> 88.dp; else -> 68.dp },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
        itemsIndexed(rest, key = { _, p -> p.name + p.isYou }) { idx, p ->
            PlayerRow(place = idx + 4, player = p)
        }
        item {
            Text(
                "+10 pts per drink · +25 per meal · ×2 on streak days\nOther players are demo data until a server is connected.",
                color = MizuColors.Muted, fontSize = 12.sp, textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
            )
        }
    }
}

@Composable
private fun Avatar(player: Player, size: Dp) {
    Box(
        Modifier.size(size).clip(CircleShape).background(avatarColor(player)),
        contentAlignment = Alignment.Center
    ) {
        Text(
            player.name.take(1).uppercase(),
            color = MizuColors.Bg, fontWeight = FontWeight.Bold, fontSize = (size.value * 0.42f).sp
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
            if (player.isYou) "You" else player.name,
            color = if (player.isYou) MizuColors.Aqua else MizuColors.Text,
            fontWeight = FontWeight.ExtraBold, fontSize = 14.sp, maxLines = 1
        )
        Box(
            Modifier
                .fillMaxWidth()
                .height(h)
                .clip(RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp))
                .background(if (place == 1) Color(0xFF24405F) else MizuColors.CardHi),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    "$place",
                    color = when (place) { 1 -> MizuColors.Amber; 2 -> Color(0xFFC9D6E3); else -> Color(0xFFE0A67A) },
                    fontSize = if (place == 1) 28.sp else 22.sp, fontWeight = FontWeight.Bold
                )
                Text("${pts(player.points)} pts", color = MizuColors.Muted, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun PlayerRow(place: Int, player: Player) {
    GlassSurface(
        shape = MizuShapes.Card,
        color = if (player.isYou) MizuColors.CardHi else MizuColors.Card,
        border = if (player.isYou) BorderStroke(1.dp, MizuColors.Aqua) else null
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
                "$place", color = if (player.isYou) MizuColors.Aqua else MizuColors.Muted,
                fontWeight = FontWeight.ExtraBold, modifier = Modifier.width(24.dp)
            )
            Avatar(player, 38.dp)
            Column(Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(Space.s)
                ) {
                    Text(
                        if (player.isYou) "${player.name} (you)" else player.name,
                        color = MizuColors.Text, fontWeight = FontWeight.ExtraBold,
                        maxLines = 1, overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (player.legend) GoldTag("👑 Legend")
                }
                Text("${player.rank} · ${player.streak}-day streak", color = MizuColors.Muted, fontSize = 12.sp)
            }
            Text(
                pts(player.points),
                color = if (player.isYou) MizuColors.Aqua else MizuColors.Text,
                fontWeight = FontWeight.ExtraBold
            )
        }
    }
}
