package com.devinetech.mizu.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.devinetech.mizu.data.AppData
import com.devinetech.mizu.data.Badge
import com.devinetech.mizu.data.RANKS
import com.devinetech.mizu.data.badges
import com.devinetech.mizu.data.bestStreak
import com.devinetech.mizu.data.currentStreak
import com.devinetech.mizu.data.disciplineOn
import com.devinetech.mizu.data.disciplineTrend
import com.devinetech.mizu.data.isComplete
import com.devinetech.mizu.data.nextRank
import com.devinetech.mizu.data.rankFor
import com.devinetech.mizu.data.today
import com.devinetech.mizu.ui.components.DisciplineCard
import com.devinetech.mizu.ui.components.MizuCard
import com.devinetech.mizu.ui.components.ProgressBar
import com.devinetech.mizu.ui.components.SectionLabel
import com.devinetech.mizu.ui.theme.MizuColors
import java.time.format.TextStyle
import java.util.Locale

val RANK_COLORS = listOf(
    Color(0xFF8A9BB0), // Recruit
    Color(0xFF4FD6E8), // Warrior
    Color(0xFF7FD99A), // Soldier
    Color(0xFFE5484D), // Samurai
    Color(0xFFFFB84D), // Shogun
    Color(0xFFB79CFF)  // Legend
)

fun rankColor(name: String): Color = RANK_COLORS[RANKS.indexOfFirst { it.name == name }.coerceAtLeast(0)]

@Composable
fun RanksScreen(data: AppData) {
    val current = data.currentStreak()
    val best = data.bestStreak()
    val rank = rankFor(best)
    val next = nextRank(best)
    val today = data.today()
    val badges = data.badges()
    val trend = remember(data) { data.disciplineTrend() }
    val lastWeek = remember(data) { data.disciplineOn(today.minusDays(7))?.score }

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { Text("Your path", color = MizuColors.Text, fontSize = 26.sp, fontWeight = FontWeight.Bold) }

        item {
            MizuCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("$current-day streak", color = MizuColors.Amber, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                        Text("Best: $best days", color = MizuColors.Muted, fontSize = 13.sp)
                    }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    (6 downTo 0).forEach { back ->
                        val day = today.minusDays(back.toLong())
                        val log = data.days[day.toString()]
                        val done = log?.isComplete == true
                        val isToday = back == 0
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                day.dayOfWeek.getDisplayName(TextStyle.NARROW, Locale.getDefault()),
                                color = if (isToday) MizuColors.Amber else MizuColors.Muted,
                                fontSize = 12.sp, fontWeight = FontWeight.ExtraBold
                            )
                            Spacer(Modifier.size(6.dp))
                            Box(
                                Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(if (done) MizuColors.Aqua else MizuColors.Line)
                                    .then(
                                        if (isToday && !done) Modifier.border(2.dp, MizuColors.Amber, CircleShape)
                                        else Modifier
                                    )
                            )
                        }
                    }
                }
                Text(
                    "A day counts when you hit your water goal and log at least 2 meals.",
                    color = MizuColors.Muted, fontSize = 13.sp
                )
            }
        }

        item { DisciplineCard(trend, lastWeek) }

        item {
            MizuCard(color = MizuColors.CardHi, border = rankColor(rank.name)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    RankEmblem(rankColor(rank.name), Modifier.size(width = 64.dp, height = 72.dp))
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        SectionLabel("Current rank")
                        Text(rank.name, color = MizuColors.Text, fontSize = 26.sp, fontWeight = FontWeight.Bold)
                        if (next != null) {
                            ProgressBar(
                                (best - rank.minStreak) / (next.minStreak - rank.minStreak).toFloat(),
                                rankColor(rank.name)
                            )
                            Text("${next.minStreak - best} more streak days to ${next.name}", color = MizuColors.Muted, fontSize = 13.sp)
                        } else {
                            Text("You reached the top. Legendary!", color = MizuColors.Muted, fontSize = 13.sp)
                        }
                    }
                }
            }
        }

        items(RANKS) { r ->
            val earned = best >= r.minStreak
            val isCurrent = r == rank
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = if (earned) MizuColors.Card else MizuColors.Bg,
                border = BorderStroke(1.dp, if (isCurrent) rankColor(r.name) else MizuColors.Line)
            ) {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    RankEmblem(if (earned) rankColor(r.name) else MizuColors.Line, Modifier.size(width = 32.dp, height = 36.dp))
                    Column(Modifier.weight(1f)) {
                        Text(r.name, color = if (earned) MizuColors.Text else MizuColors.Muted, fontWeight = FontWeight.ExtraBold)
                        Text(r.perk, color = MizuColors.Muted, fontSize = 13.sp)
                    }
                    Text(
                        when { isCurrent -> "You"; earned -> "Earned"; else -> "Locked" },
                        color = if (isCurrent) rankColor(r.name) else MizuColors.Muted,
                        fontSize = 12.sp, fontWeight = FontWeight.ExtraBold
                    )
                }
            }
        }

        item { SectionLabel("Badges", Modifier.padding(top = 8.dp)) }
        items(badges.chunked(3)) { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                row.forEach { b -> BadgeTile(b, Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
private fun BadgeTile(b: Badge, modifier: Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = if (b.earned) MizuColors.CardHi else MizuColors.Card,
        border = BorderStroke(1.dp, if (b.earned) MizuColors.Amber else MizuColors.Line)
    ) {
        Column(
            Modifier.padding(10.dp).fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Medal(if (b.earned) MizuColors.Amber else MizuColors.Line, Modifier.size(40.dp))
            Text(
                b.name, color = if (b.earned) MizuColors.Text else MizuColors.Muted,
                fontWeight = FontWeight.ExtraBold, fontSize = 13.sp, textAlign = TextAlign.Center
            )
            Text(b.desc, color = MizuColors.Muted, fontSize = 11.sp, textAlign = TextAlign.Center, lineHeight = 14.sp)
        }
    }
}

@Composable
fun RankEmblem(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        val shield = Path().apply {
            moveTo(w * 0.5f, h * 0.04f)
            lineTo(w * 0.94f, h * 0.2f)
            lineTo(w * 0.94f, h * 0.5f)
            cubicTo(w * 0.94f, h * 0.76f, w * 0.72f, h * 0.9f, w * 0.5f, h * 0.97f)
            cubicTo(w * 0.28f, h * 0.9f, w * 0.06f, h * 0.76f, w * 0.06f, h * 0.5f)
            lineTo(w * 0.06f, h * 0.2f)
            close()
        }
        drawPath(shield, color)
        val ink = Color(0xFF0E1A2B)
        val sw = w * 0.08f
        drawLine(ink, Offset(w * 0.3f, h * 0.68f), Offset(w * 0.7f, h * 0.32f), sw, StrokeCap.Round)
        drawLine(ink, Offset(w * 0.7f, h * 0.68f), Offset(w * 0.3f, h * 0.32f), sw, StrokeCap.Round)
    }
}

@Composable
private fun Medal(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        val ribbon = Path().apply {
            moveTo(w * 0.3f, 0f); lineTo(w * 0.45f, h * 0.45f); lineTo(w * 0.55f, h * 0.45f); lineTo(w * 0.7f, 0f); close()
        }
        drawPath(ribbon, MizuColors.Red.copy(alpha = if (color == MizuColors.Line) 0.3f else 1f))
        drawCircle(color, w * 0.3f, Offset(w * 0.5f, h * 0.64f))
        drawCircle(Color.White.copy(alpha = 0.35f), w * 0.2f, Offset(w * 0.5f, h * 0.64f), style = Stroke(w * 0.05f))
    }
}
