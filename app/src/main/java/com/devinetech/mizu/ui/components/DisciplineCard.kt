package com.devinetech.mizu.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitHorizontalTouchSlopOrCancellation
import androidx.compose.foundation.gestures.horizontalDrag
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.devinetech.mizu.R
import com.devinetech.mizu.data.Buddies
import com.devinetech.mizu.data.Discipline
import com.devinetech.mizu.ui.characters.CharacterCanvas
import com.devinetech.mizu.ui.theme.HeadingFont
import com.devinetech.mizu.ui.theme.MizuColors
import com.devinetech.mizu.ui.theme.Space
import java.time.format.TextStyle
import kotlin.math.roundToInt

/** Everything on this card shares one hue: it's all the same score. */
private val Accent get() = MizuColors.Accent
private val Track get() = MizuColors.Track

/**
 * The discipline score: one ring, its three parts, and the last seven days.
 *
 * @param trend oldest first. The last one is today, and matches the ring.
 * @param lastWeek the score seven days ago, if there was one.
 */
@Composable
fun DisciplineCard(trend: List<Discipline>, lastWeek: Int?, modifier: Modifier = Modifier) {
    MizuCard(modifier) {
        SectionLabel(stringResource(R.string.disc_title))
        val today = trend.lastOrNull()
        if (today == null) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Space.m)
            ) {
                CharacterCanvas(Buddies.byId("kenji"), 1f, Modifier.height(92.dp))
                Text(
                    stringResource(R.string.disc_empty),
                    color = MizuColors.Muted, fontSize = 15.sp, modifier = Modifier.weight(1f)
                )
            }
            return@MizuCard
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Space.l)
        ) {
            ScoreRing(today.score, Modifier.size(124.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Space.m)) {
                Part(stringResource(R.string.disc_logging), today.consistency)
                Part(stringResource(R.string.disc_meals_on_time), today.mealsOnTime)
                Part(stringResource(R.string.disc_streak), today.streak)
            }
        }
        Text(summary(today.score, lastWeek), color = MizuColors.Text, fontSize = 15.sp, fontWeight = FontWeight.Bold)
        if (trend.size >= 2) {
            TrendLine(trend, Modifier.fillMaxWidth())
        } else {
            Text(stringResource(R.string.disc_tomorrow), color = MizuColors.Muted, fontSize = 14.sp)
        }
    }
}

@Composable
private fun summary(score: Int, lastWeek: Int?): String {
    val change = lastWeek?.let { score - it }
    return when {
        change == null -> stringResource(if (score >= 80) R.string.disc_great_start else R.string.disc_every_log)
        change > 0 -> stringResource(R.string.disc_up, change)
        change < 0 -> stringResource(R.string.disc_down, -change)
        else -> stringResource(R.string.disc_steady)
    }
}

@Composable
private fun ScoreRing(score: Int, modifier: Modifier) {
    val sweep by animateFloatAsState(score / 100f, tween(1100, easing = FastOutSlowInEasing), label = "ring")
    val number by animateIntAsState(score, tween(1100, easing = FastOutSlowInEasing), label = "score")
    val label = stringResource(R.string.disc_label, score)
    Box(
        modifier.clearAndSetSemantics { contentDescription = label },
        contentAlignment = Alignment.Center
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val stroke = 13.dp.toPx()
            val arc = Size(size.width - stroke, size.height - stroke)
            val at = Offset(stroke / 2, stroke / 2)
            drawArc(Track, 0f, 360f, false, at, arc, style = Stroke(stroke))
            if (sweep > 0f) {
                // A wider, fainter arc underneath gives it a soft glow.
                drawArc(
                    Accent, -90f, 360f * sweep, false, at, arc, alpha = 0.16f,
                    style = Stroke(stroke * 1.7f, cap = StrokeCap.Round)
                )
                drawArc(
                    Accent, -90f, 360f * sweep, false, at, arc,
                    style = Stroke(stroke, cap = StrokeCap.Round)
                )
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("$number", color = MizuColors.Text, fontSize = 38.sp, fontFamily = HeadingFont, fontWeight = FontWeight.Bold, lineHeight = 40.sp)
            Text(stringResource(R.string.disc_of_100), color = MizuColors.Muted, fontSize = 12.sp)
        }
    }
}

/** [value] is from 0 to 1, or null if there's nothing to judge yet. */
@Composable
private fun Part(label: String, value: Float?) {
    val percent = value?.let { "${(it * 100).roundToInt()} %" }
    val spoken = stringResource(R.string.disc_part_label, label, percent ?: stringResource(R.string.disc_nothing_due))
    Column(
        Modifier.clearAndSetSemantics { contentDescription = spoken },
        verticalArrangement = Arrangement.spacedBy(Space.xs)
    ) {
        Row {
            Text(label, color = MizuColors.Text, fontSize = 14.sp, modifier = Modifier.weight(1f))
            Text(percent ?: "–", color = MizuColors.Text, fontSize = 14.sp, fontWeight = FontWeight.Bold)
        }
        ProgressBar(value ?: 0f, Accent, height = 6, track = Track)
    }
}

/**
 * One line on a fixed 0–100 scale, so a small change never looks dramatic. Touch or drag to
 * read any day. TalkBack reads all the values as a list.
 */
@Composable
private fun TrendLine(trend: List<Discipline>, modifier: Modifier) {
    val last = trend.lastIndex
    var picked by remember(trend) { mutableIntStateOf(last) }
    var touching by remember { mutableStateOf(false) }
    val shown = trend[picked]
    val locale = LocalConfiguration.current.locales[0] // the app's own language
    val spoken = stringResource(
        R.string.disc_trend_label, trend.size,
        trend.joinToString { "${it.date.dayOfWeek.getDisplayName(TextStyle.FULL, locale)} ${it.score}" }
    )

    Column(
        modifier.clearAndSetSemantics { contentDescription = spoken },
        verticalArrangement = Arrangement.spacedBy(Space.s)
    ) {
        Row(Modifier.fillMaxWidth()) {
            Text(
                stringResource(R.string.disc_last_days, trend.size), color = MizuColors.Muted, fontSize = 13.sp,
                modifier = Modifier.weight(1f)
            )
            val day = if (picked == last) stringResource(R.string.today)
            else shown.date.dayOfWeek.getDisplayName(TextStyle.FULL, locale)
            Text("$day: ${shown.score}", color = MizuColors.Text, fontSize = 13.sp, fontWeight = FontWeight.Bold)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(Space.s)) {
            Column(
                Modifier.height(CHART_HEIGHT.dp),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.End
            ) {
                listOf("100", "50", "0").forEach {
                    Text(it, color = MizuColors.Muted, fontSize = 11.sp, lineHeight = 12.sp)
                }
            }
            Box(
                Modifier
                    .weight(1f)
                    .height(CHART_HEIGHT.dp)
                    // The nearest day to the finger is picked, so the whole chart is the target.
                    .pointerInput(trend) {
                        fun dayAt(x: Float): Int {
                            val slot = size.width / trend.size.toFloat()
                            return (x / slot).toInt().coerceIn(0, last)
                        }
                        awaitEachGesture {
                            val down = awaitFirstDown()
                            touching = true
                            picked = dayAt(down.position.x)
                            // Only a clearly sideways drag is ours, so the page still scrolls.
                            val drag = awaitHorizontalTouchSlopOrCancellation(down.id) { change, _ ->
                                change.consume()
                            }
                            if (drag != null) {
                                horizontalDrag(drag.id) { change ->
                                    picked = dayAt(change.position.x)
                                    change.consume()
                                }
                            }
                            touching = false
                        }
                    }
                    .drawWithCache {
                        // The labels are centred on the top and bottom gridlines.
                        val inset = 6.dp.toPx()
                        val plot = size.height - inset * 2
                        val slot = size.width / trend.size
                        fun x(i: Int) = slot * (i + 0.5f)
                        fun y(score: Int) = inset + plot * (1f - score / 100f)
                        val line = Path().apply {
                            trend.forEachIndexed { i, d ->
                                if (i == 0) moveTo(x(0), y(d.score)) else lineTo(x(i), y(d.score))
                            }
                        }
                        val area = Path().apply {
                            addPath(line)
                            lineTo(x(last), y(0))
                            lineTo(x(0), y(0))
                            close()
                        }
                        val stroke = Stroke(2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                        val hair = 1.dp.toPx()
                        onDrawBehind {
                            for (mark in 0..100 step 50) {
                                drawLine(MizuColors.Line, Offset(0f, y(mark)), Offset(size.width, y(mark)), hair)
                            }
                            drawPath(area, Accent, alpha = 0.10f)
                            if (touching) {
                                drawLine(MizuColors.Muted, Offset(x(picked), y(100)), Offset(x(picked), y(0)), hair)
                            }
                            drawPath(line, Accent, style = stroke)
                            val dot = Offset(x(picked), y(trend[picked].score))
                            drawCircle(MizuColors.Card, 7.dp.toPx(), dot)
                            drawCircle(Accent, 5.dp.toPx(), dot)
                        }
                    }
            )
        }
        Row(Modifier.fillMaxWidth().padding(start = 28.dp)) {
            trend.forEachIndexed { i, d ->
                Text(
                    d.date.dayOfWeek.getDisplayName(TextStyle.NARROW, locale),
                    modifier = Modifier.weight(1f),
                    color = if (i == picked) MizuColors.Text else MizuColors.Muted,
                    fontWeight = if (i == picked) FontWeight.Bold else FontWeight.Normal,
                    fontSize = 12.sp, textAlign = TextAlign.Center
                )
            }
        }
    }
}

private const val CHART_HEIGHT = 96
