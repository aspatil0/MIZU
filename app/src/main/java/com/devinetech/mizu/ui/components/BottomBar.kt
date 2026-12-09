package com.devinetech.mizu.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.res.painterResource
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

/** A tab: a Material icon, or a [painter] such as Focus's line icons. */
class BottomTab(val label: String, val painter: Painter?, val icon: ImageVector?) {
    constructor(label: String, icon: ImageVector) : this(label, null, icon)
    constructor(label: String, painter: Painter) : this(label, painter, null)
}

private val MarkerWidth = 26.dp
private val ButtonSize = 64.dp

/** How far the + button rises above the bar. */
private val Rise = 24.dp
private val FocusRise = 14.dp
private val FocusButtonSize = 56.dp

/**
 * Four tabs, two on each side of a raised "Add Water" button. A small marker springs between
 * the tabs, and their icons pop. In Focus the bar is flat, with a thin line on top, and calm.
 */
@Composable
fun BottomBar(
    tabs: List<BottomTab>, selected: Int, onSelect: (Int) -> Unit, onAdd: () -> Unit, onAddLong: (() -> Unit)? = null
) {
    // Pro: a floating glass pill with five text tabs, and no centre button (Today has "Log water").
    if (MizuColors.isFocus) {
        ProTabBar(tabs, selected, onSelect)
        return
    }
    require(tabs.size == 4) { "The bar is laid out for four tabs and the button" }
    val addLabel = stringResource(R.string.add_water_label)
    val haptics = rememberHaptics()
    val focus = MizuColors.isFocus
    val barShape = if (focus) RectangleShape else RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    val rise = if (focus) FocusRise else Rise
    val line = MizuColors.Line

    Box(Modifier.fillMaxWidth()) {
        BoxWithConstraints(
            Modifier
                .padding(top = rise)
                .fillMaxWidth()
                .softShadow(barShape)
                .clip(barShape)
                .background(MizuColors.Card)
                .then(if (focus) Modifier.drawBehind { drawLine(line, Offset.Zero, Offset(size.width, 0f), 1.dp.toPx()) } else Modifier)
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
                    .size(if (focus) FocusButtonSize else ButtonSize)
                    .softShadow(CircleShape)
                    .semantics { contentDescription = addLabel },
                shape = CircleShape,
                color = if (focus) MizuColors.Button else MizuColors.Accent,
                border = BorderStroke(if (focus) 0.dp else 4.dp, MizuColors.Card)
            ) {
                Box(
                    Modifier.fillMaxSize().then(
                        if (focus) Modifier
                        else Modifier.background(Brush.verticalGradient(listOf(MizuColors.Accent2, MizuColors.Accent)))
                    ),
                    contentAlignment = Alignment.Center
                ) {
                    if (focus) Icon(
                        painterResource(R.drawable.sym_add), contentDescription = null,
                        tint = MizuColors.OnButton, modifier = Modifier.size(30.dp)
                    ) else Icon(
                        Icons.Filled.Add, contentDescription = null,
                        tint = if (MizuColors.isDark) MizuColors.Ink else Color.White,
                        modifier = Modifier.size(34.dp)
                    )
                }
            }
            // Focus keeps the bar quiet: the button's TalkBack label already says what it does.
            if (!focus) Text(
                stringResource(R.string.add_water_button),
                modifier = Modifier.clearAndSetSemantics {}, // the button already says it
                color = MizuColors.Link, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1
            )
        }
    }
}

/**
 * Pro's tab bar: a glass pill floating 16 dp above the bottom, with five text tabs. The open one
 * sits in a white pill (16 % white in the dark); the others are text only. Five fit at 1.3 times
 * the text size because the bar's sides and the labels are a little smaller than with four.
 */
@Composable
private fun ProTabBar(tabs: List<BottomTab>, selected: Int, onSelect: (Int) -> Unit) {
    val haptics = rememberHaptics()
    val bar = if (MizuColors.isDark) Color(0x14FFFFFF) else Color(0xB8FFFFFF)
    Box(
        Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = if (tabs.size > 4) 12.dp else 24.dp)
            .padding(top = 8.dp, bottom = 16.dp)
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .softShadow(MizuShapes.Pill)
                .background(bar)
                .padding(5.dp)
                .selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(if (tabs.size > 4) 2.dp else 4.dp)
        ) {
            tabs.forEachIndexed { i, tab ->
                val on = i == selected
                val pill by animateColorAsState(
                    if (on) proPicked else Color.Transparent, tween(300, easing = FastOutSlowInEasing), label = "proTab"
                )
                Box(
                    Modifier
                        .weight(1f)
                        .heightIn(min = 44.dp)
                        .clip(MizuShapes.Pill)
                        .background(pill)
                        .selectable(selected = on, role = Role.Tab) {
                            if (!on) haptics.tick()
                            onSelect(i)
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        tab.label, color = if (on) MizuColors.Text else MizuColors.Muted, fontSize = if (tabs.size > 4) 14.sp else 15.sp,
                        fontWeight = if (on) FontWeight.Medium else FontWeight.Normal, maxLines = 1, overflow = TextOverflow.Ellipsis
                    )
                }
            }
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
        if (on && !MizuColors.isFocus) 1.14f else 1f, spring(dampingRatio = 0.35f, stiffness = 420f), label = "navPop"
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
        val iconModifier = Modifier.size(25.dp).graphicsLayer {
            scaleX = pop
            scaleY = pop
        }
        if (tab.painter != null) Icon(tab.painter, contentDescription = null, tint = tint, modifier = iconModifier)
        else if (tab.icon != null) Icon(tab.icon, contentDescription = null, tint = tint, modifier = iconModifier)
        Text(
            tab.label, color = tint, fontSize = 12.sp,
            fontWeight = if (on) FontWeight.ExtraBold else FontWeight.Bold,
            maxLines = 1, overflow = TextOverflow.Ellipsis
        )
    }
}
