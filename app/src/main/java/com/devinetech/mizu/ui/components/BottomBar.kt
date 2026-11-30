package com.devinetech.mizu.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.devinetech.mizu.ui.theme.MizuColors
import com.devinetech.mizu.ui.theme.MizuShapes

class BottomTab(val label: String, val icon: ImageVector)

private val PillWidth = 56.dp
private val PillHeight = 32.dp

/** Bottom navigation with a glowing pill that springs between tabs, and icons that pop. */
@Composable
fun BottomBar(tabs: List<BottomTab>, selected: Int, onSelect: (Int) -> Unit) {
    val haptics = rememberHaptics()
    BoxWithConstraints(
        Modifier
            .fillMaxWidth()
            .background(Brush.verticalGradient(listOf(Color(0xFF12213A), MizuColors.Nav)))
            .drawBehind {
                drawLine(
                    Color.White.copy(alpha = 0.08f), Offset.Zero, Offset(size.width, 0f), 1.dp.toPx()
                )
            }
            .navigationBarsPadding()
            .padding(vertical = 8.dp)
    ) {
        val slot = maxWidth / tabs.size
        val pillX by animateDpAsState(
            slot * selected + (slot - PillWidth) / 2,
            spring(dampingRatio = 0.58f, stiffness = 320f),
            label = "navPill"
        )
        Box(
            Modifier
                .offset { IntOffset(pillX.roundToPx(), 0) }
                .size(PillWidth, PillHeight)
                .clip(MizuShapes.Pill)
                .background(Brush.linearGradient(listOf(Color(0xFF8DF3FF), MizuColors.Aqua)))
        )
        Row(Modifier.fillMaxWidth().selectableGroup()) {
            tabs.forEachIndexed { i, tab ->
                val on = i == selected
                val pop by animateFloatAsState(
                    if (on) 1.12f else 1f, spring(dampingRatio = 0.35f, stiffness = 420f), label = "navPop"
                )
                val tint by animateColorAsState(if (on) MizuColors.Bg else MizuColors.Muted, label = "navTint")
                Column(
                    Modifier
                        .width(slot)
                        .heightIn(min = 52.dp)
                        .selectable(selected = on, role = Role.Tab, interactionSource = null, indication = null) {
                            if (!on) haptics.tick()
                            onSelect(i)
                        },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Box(Modifier.height(PillHeight), contentAlignment = Alignment.Center) {
                        // The label below names the tab, so the icon needs no description.
                        Icon(
                            tab.icon, contentDescription = null, tint = tint,
                            modifier = Modifier.size(24.dp).graphicsLayer {
                                scaleX = pop
                                scaleY = pop
                            }
                        )
                    }
                    Text(
                        tab.label,
                        color = if (on) MizuColors.Aqua else MizuColors.Muted,
                        fontSize = 12.sp, fontWeight = FontWeight.Bold,
                        maxLines = 1, overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}
