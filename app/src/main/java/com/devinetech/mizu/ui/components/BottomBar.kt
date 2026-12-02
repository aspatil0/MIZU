package com.devinetech.mizu.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.devinetech.mizu.R
import com.devinetech.mizu.ui.theme.MizuColors
import com.devinetech.mizu.ui.theme.MizuShapes

class BottomTab(val label: String, val icon: ImageVector)

private val MarkerWidth = 26.dp
private val ButtonSize = 64.dp

/** How far the + button rises above the bar. */
private val Rise = 24.dp

/**
 * Four tabs, two on each side of a raised "Add Water" button. A small marker springs between
 * the tabs, and their icons pop.
 */
@Composable
fun BottomBar(tabs: List<BottomTab>, selected: Int, onSelect: (Int) -> Unit, onAdd: () -> Unit) {
    val addLabel = stringResource(R.string.add_water_label)
    require(tabs.size == 4) { "The bar is laid out for four tabs and the button" }
    val haptics = rememberHaptics()
    val barShape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)

    Box(Modifier.fillMaxWidth()) {
        BoxWithConstraints(
            Modifier
                .padding(top = Rise)
                .fillMaxWidth()
                .softShadow(barShape)
                .clip(barShape)
                .background(MizuColors.Card)
                .navigationBarsPadding()
                .padding(top = 8.dp, bottom = 6.dp)
        ) {
            val slot = maxWidth / 5
            Marker(slot, selected)
            Row(Modifier.fillMaxWidth().selectableGroup()) {
                tabs.forEachIndexed { i, tab ->
                    if (i == 2) Box(Modifier.width(slot)) // room for the button
                    TabItem(tab, i == selected, Modifier.width(slot)) {
                        if (i != selected) haptics.tick()
                        onSelect(i)
                    }
                }
            }
        }

        Column(
            Modifier.align(Alignment.TopCenter),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Surface(
                onClick = {
                    haptics.tick()
                    onAdd()
                },
                modifier = Modifier
                    .size(ButtonSize)
                    .softShadow(CircleShape)
                    .semantics { contentDescription = addLabel },
                shape = CircleShape,
                color = MizuColors.Accent,
                border = BorderStroke(4.dp, MizuColors.Card)
            ) {
                Box(
                    Modifier.fillMaxSize().background(
                        Brush.verticalGradient(listOf(MizuColors.Accent2, MizuColors.Accent))
                    ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Filled.Add, contentDescription = null,
                        tint = if (MizuColors.isDark) MizuColors.Ink else Color.White,
                        modifier = Modifier.size(34.dp)
                    )
                }
            }
            Text(
                stringResource(R.string.add_water_button),
                modifier = Modifier.clearAndSetSemantics {}, // the button already says it
                color = MizuColors.Link, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1
            )
        }
    }
}

@Composable
private fun Marker(slot: Dp, selected: Int) {
    val column = if (selected < 2) selected else selected + 1 // skip the button's place
    val x by animateDpAsState(
        slot * column + (slot - MarkerWidth) / 2,
        spring(dampingRatio = 0.58f, stiffness = 320f),
        label = "navMarker"
    )
    Box(
        Modifier
            .offset { IntOffset(x.roundToPx(), -8.dp.roundToPx()) }
            .size(MarkerWidth, 4.dp)
            .clip(MizuShapes.Pill)
            .background(MizuColors.Accent)
    )
}

@Composable
private fun TabItem(tab: BottomTab, on: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val pop by animateFloatAsState(
        if (on) 1.14f else 1f, spring(dampingRatio = 0.35f, stiffness = 420f), label = "navPop"
    )
    val tint by animateColorAsState(if (on) MizuColors.Link else MizuColors.Muted, label = "navTint")
    Column(
        modifier
            .heightIn(min = 52.dp)
            .selectable(
                selected = on, role = Role.Tab, interactionSource = null, indication = null, onClick = onClick
            ),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterVertically)
    ) {
        // The label below names the tab, so the icon needs no description.
        Icon(
            tab.icon, contentDescription = null, tint = tint,
            modifier = Modifier.size(25.dp).graphicsLayer {
                scaleX = pop
                scaleY = pop
            }
        )
        Text(
            tab.label, color = tint, fontSize = 12.sp,
            fontWeight = if (on) FontWeight.ExtraBold else FontWeight.Bold,
            maxLines = 1, overflow = TextOverflow.Ellipsis
        )
    }
}
