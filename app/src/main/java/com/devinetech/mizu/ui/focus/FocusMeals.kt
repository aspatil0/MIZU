package com.devinetech.mizu.ui.focus

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.devinetech.mizu.R
import com.devinetech.mizu.data.DayLog
import com.devinetech.mizu.data.MealType
import com.devinetech.mizu.data.formatMl
import com.devinetech.mizu.data.nameRes
import com.devinetech.mizu.ui.theme.MizuColors
import com.devinetech.mizu.ui.theme.MizuShapes
import com.devinetech.mizu.ui.theme.focusNumber

/**
 * Focus's version of the bento: a ring in four parts (breakfast, lunch, snacks, dinner), each
 * filled once that meal is logged, then the four meals as a list. Tapping one opens the same
 * sheet as the bento. Kid mode never shows calories.
 */
@Composable
fun FocusMealList(log: DayLog, kid: Boolean, onOpen: (MealType) -> Unit) {
    val logged = MealType.entries.map { t -> log.meals.any { it.type == t } }
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Box(Modifier.fillMaxWidth().padding(vertical = 8.dp), contentAlignment = Alignment.Center) {
            MealRing(logged, Modifier.size(168.dp))
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.clearAndSetSemantics {}) {
                Text(logged.count { it }.toString(), style = focusNumber(36), color = MizuColors.Text)
                Text(stringResource(R.string.focus_meals_of_four), color = MizuColors.Muted, fontSize = 13.sp)
            }
        }
        MealType.entries.forEach { type ->
            val entries = log.meals.filter { it.type == type }
            MealRow(type, entries.size, entries.sumOf { it.kcal }, entries.joinToString { it.name }, kid) { onOpen(type) }
        }
    }
}

/** Four arcs, one per meal, with small gaps. Decorative: the list below says the same. */
@Composable
private fun MealRing(logged: List<Boolean>, modifier: Modifier) {
    val colors = logged.mapIndexed { i, on ->
        animateColorAsState(if (on) MizuColors.Accent else MizuColors.Track, tween(FOCUS_MOTION_MS), label = "meal$i").value
    }
    Box(
        modifier.clearAndSetSemantics {}.drawWithCache {
            val width = 14.dp.toPx()
            val r = (size.minDimension - width) / 2
            val topLeft = Offset(size.width / 2 - r, size.height / 2 - r)
            val arc = Size(r * 2, r * 2)
            val stroke = Stroke(width, cap = StrokeCap.Round)
            // The round ends need room, so each gap is wider than it looks.
            val gap = 18f
            onDrawBehind {
                colors.forEachIndexed { i, c ->
                    drawArc(c, -90f + i * 90f + gap / 2, 90f - gap, false, topLeft, arc, style = stroke)
                }
            }
        }
    )
}

@Composable
private fun MealRow(type: MealType, count: Int, kcal: Int, names: String, kid: Boolean, onClick: () -> Unit) {
    val name = stringResource(type.nameRes)
    val detail = when {
        count == 0 -> stringResource(R.string.meals_tap_to_log)
        kid -> names.take(40).ifBlank { stringResource(R.string.focus_meal_logged) }
        count == 1 -> stringResource(R.string.meals_items_one, formatMl(kcal))
        else -> stringResource(R.string.meals_items_many, count, formatMl(kcal))
    }
    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().heightIn(min = 64.dp).semantics(mergeDescendants = true) {},
        shape = MizuShapes.Card, color = MizuColors.Card, contentColor = MizuColors.Text,
        border = BorderStroke(1.dp, if (count > 0) MizuColors.Accent else MizuColors.Line)
    ) {
        Row(
            Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(Modifier.weight(1f)) {
                Text(name, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                Text(detail, color = MizuColors.Muted, fontSize = 13.sp, maxLines = 2)
            }
            Icon(
                painterResource(if (count > 0) R.drawable.sym_check else R.drawable.sym_add), null,
                tint = if (count > 0) MizuColors.Success else MizuColors.Muted, modifier = Modifier.size(22.dp)
            )
        }
    }
}
