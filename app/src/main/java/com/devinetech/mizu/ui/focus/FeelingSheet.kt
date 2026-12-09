package com.devinetech.mizu.ui.focus

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.devinetech.mizu.R
import com.devinetech.mizu.data.Feeling
import com.devinetech.mizu.ui.theme.MizuColors
import com.devinetech.mizu.ui.theme.MizuShapes

/** A feeling's name, as the sheet and Stats show it. */
@Composable
fun Feeling.label(): String = stringResource(
    when (this) {
        Feeling.GREAT -> R.string.feel_great
        Feeling.GOOD -> R.string.feel_good
        Feeling.OKAY -> R.string.feel_okay
        Feeling.LOW -> R.string.feel_low
    }
)

/**
 * "How are you feeling?": a small sheet with four line-drawn faces, after the third drink of the
 * day (AppData.asksFeeling). Picking one, or closing the sheet, answers for today.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FeelingSheet(onPick: (Feeling?) -> Unit) {
    ModalBottomSheet(onDismissRequest = { onPick(null) }, containerColor = MizuColors.Sheet) {
        FeelingContent(onPick)
    }
}

/** The sheet's content, apart from the sheet itself, so screenshot tests can draw it. */
@Composable
fun FeelingContent(onPick: (Feeling?) -> Unit) {
    Column(
        Modifier.fillMaxWidth().padding(horizontal = 24.dp).padding(bottom = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            stringResource(R.string.feel_title), color = MizuColors.Text, fontSize = 22.sp,
            modifier = Modifier.semantics { heading() }
        )
        Text(stringResource(R.string.feel_note), color = MizuColors.Muted, fontSize = 14.sp)
        Row(Modifier.fillMaxWidth().selectableGroup(), horizontalArrangement = Arrangement.SpaceEvenly) {
            Feeling.entries.forEach { feeling ->
                Column(
                    Modifier
                        .clip(MizuShapes.Control)
                        .selectable(selected = false, role = Role.Button) { onPick(feeling) }
                        .padding(8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FeelingFace(feeling, 48.dp)
                    Text(feeling.label(), color = MizuColors.Text, fontSize = 14.sp)
                }
            }
        }
        TextButton(onClick = { onPick(null) }, modifier = Modifier.heightIn(min = 48.dp)) {
            Text(stringResource(R.string.feel_skip), color = MizuColors.Link, fontSize = 15.sp)
        }
    }
}

/** A face drawn in thin lines: a circle, two eyes and a mouth from a big smile to a gentle low. */
@Composable
fun FeelingFace(feeling: Feeling, size: Dp, color: Color = MizuColors.Text) {
    Box(
        Modifier.size(size).clearAndSetSemantics {}.drawBehind {
            val w = 1.5.dp.toPx()
            val r = this.size.minDimension / 2 - w
            drawCircle(color, r, center, style = Stroke(w))
            val eye = r * 0.09f
            drawCircle(color, eye, Offset(center.x - r * 0.34f, center.y - r * 0.18f))
            drawCircle(color, eye, Offset(center.x + r * 0.34f, center.y - r * 0.18f))
            val mouth = Size(r * 0.9f, r * 0.6f)
            val tl = Offset(center.x - mouth.width / 2, center.y)
            val line = Stroke(w, cap = StrokeCap.Round)
            when (feeling) {
                Feeling.GREAT -> drawArc(color, 15f, 150f, false, tl, mouth, style = line)
                Feeling.GOOD -> drawArc(color, 35f, 110f, false, tl.copy(y = tl.y - mouth.height * 0.25f), mouth, style = line)
                Feeling.OKAY -> drawLine(color, Offset(center.x - r * 0.3f, center.y + r * 0.32f), Offset(center.x + r * 0.3f, center.y + r * 0.32f), w, cap = StrokeCap.Round)
                Feeling.LOW -> drawArc(color, 215f, 110f, false, tl.copy(y = tl.y + mouth.height * 0.55f), mouth, style = line)
            }
        }
    )
}
