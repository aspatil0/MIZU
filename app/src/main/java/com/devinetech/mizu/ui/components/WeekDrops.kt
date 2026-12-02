package com.devinetech.mizu.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.devinetech.mizu.R
import com.devinetech.mizu.data.WeekDay
import com.devinetech.mizu.ui.theme.MizuColors
import com.devinetech.mizu.ui.theme.MizuShapes
import java.time.format.TextStyle

/** Monday to Sunday as water drops: filled when done, outlined when not, with today highlighted. */
@Composable
fun WeekDrops(week: List<WeekDay>, modifier: Modifier = Modifier) {
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        week.forEach { DropDay(it) }
    }
}

@Composable
private fun DropDay(day: WeekDay) {
    val name = day.date.dayOfWeek.getDisplayName(TextStyle.FULL, LocalConfiguration.current.locales[0])
    val state = stringResource(
        when {
            day.done -> R.string.wd_done
            day.isToday -> R.string.wd_today
            day.isFuture -> R.string.wd_future
            else -> R.string.wd_missed
        }
    )
    Column(
        Modifier
            .clip(MizuShapes.Control)
            .background(if (day.isToday) MizuColors.CardHi else Color.Transparent)
            .padding(horizontal = 5.dp, vertical = 8.dp)
            .clearAndSetSemantics { contentDescription = "$name, $state" },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            day.date.dayOfWeek.getDisplayName(TextStyle.NARROW, LocalConfiguration.current.locales[0]),
            color = if (day.isToday) MizuColors.Link else MizuColors.Muted,
            fontSize = 13.sp,
            fontWeight = if (day.isToday) FontWeight.ExtraBold else FontWeight.Bold
        )
        Drop(
            filled = day.done,
            outline = if (day.isToday) MizuColors.Accent else MizuColors.Line,
            modifier = Modifier.size(width = 26.dp, height = 32.dp)
        )
    }
}

/** A decorative water drop. */
@Composable
fun Drop(filled: Boolean, modifier: Modifier = Modifier, outline: Color = MizuColors.Line) {
    val top = MizuColors.Accent2
    val bottom = MizuColors.Accent
    Spacer(
        modifier.drawWithCache {
            val edge = 2.2.dp.toPx()
            val w = size.width - edge
            val h = size.height - edge
            val x = edge / 2
            val y = edge / 2
            val drop = Path().apply {
                moveTo(x + w / 2, y)
                cubicTo(x + w * 0.60f, y + h * 0.20f, x + w, y + h * 0.40f, x + w, y + h * 0.65f)
                cubicTo(x + w, y + h * 0.86f, x + w * 0.78f, y + h, x + w / 2, y + h)
                cubicTo(x + w * 0.22f, y + h, x, y + h * 0.86f, x, y + h * 0.65f)
                cubicTo(x, y + h * 0.40f, x + w * 0.40f, y + h * 0.20f, x + w / 2, y)
                close()
            }
            val fill = Brush.verticalGradient(listOf(top, bottom))
            val stroke = Stroke(edge, cap = StrokeCap.Round, join = StrokeJoin.Round)
            onDrawBehind {
                if (filled) {
                    drawPath(drop, fill)
                    drawCircle(
                        Color.White, w * 0.10f, Offset(x + w * 0.32f, y + h * 0.58f), alpha = 0.85f
                    )
                } else {
                    drawPath(drop, outline, style = stroke)
                }
            }
        }
    )
}
