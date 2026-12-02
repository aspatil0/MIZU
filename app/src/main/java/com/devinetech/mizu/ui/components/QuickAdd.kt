package com.devinetech.mizu.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.devinetech.mizu.R
import com.devinetech.mizu.data.DRINKS
import com.devinetech.mizu.data.DayLog
import com.devinetech.mizu.data.Drink
import com.devinetech.mizu.data.addLabel
import com.devinetech.mizu.data.formatMl
import com.devinetech.mizu.data.isAllWater
import com.devinetech.mizu.data.undoLabel
import com.devinetech.mizu.data.undosLeft
import com.devinetech.mizu.data.waterIn
import com.devinetech.mizu.ui.components.text
import com.devinetech.mizu.ui.theme.HeadingFont
import com.devinetech.mizu.ui.theme.MizuColors
import com.devinetech.mizu.ui.theme.MizuShapes
import com.devinetech.mizu.ui.theme.Space

/** The drink's four sizes. Except for plain water, each one also shows how much water it adds. */
@Composable
fun ServingButtons(drink: Drink, onAdd: (ml: Int) -> Unit, modifier: Modifier = Modifier) {
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Space.s)) {
        drink.servings.forEach { serving ->
            val label = drink.addLabel(serving.ml).text()
            Column(
                Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(Space.xs)
            ) {
                Surface(
                    onClick = { onAdd(serving.ml) },
                    modifier = Modifier.size(64.dp).softShadow(CircleShape).semantics {
                        contentDescription = label
                    },
                    shape = CircleShape,
                    color = MizuColors.CardHi
                ) {
                    Box(
                        Modifier.fillMaxSize().background(
                            Brush.verticalGradient(
                                listOf(Color.White.copy(alpha = if (MizuColors.isDark) 0.06f else 0.9f), MizuColors.CardHi)
                            )
                        ),
                        contentAlignment = Alignment.Center
                    ) {
                        ServingIcon(serving, drink, Modifier.size(width = 35.dp, height = 42.dp))
                    }
                }
                // The button already says this.
                Column(
                    Modifier.clearAndSetSemantics {},
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        "${formatMl(serving.ml)} ml", color = MizuColors.Text, fontSize = 14.sp, lineHeight = 18.sp,
                        fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center
                    )
                    Text(
                        serving.label, color = MizuColors.Muted, fontSize = 11.sp, lineHeight = 13.sp,
                        textAlign = TextAlign.Center
                    )
                    if (!drink.isAllWater) {
                        Text(
                            stringResource(R.string.adds_ml, formatMl(drink.waterIn(serving.ml))), color = MizuColors.Link,
                            modifier = Modifier.padding(top = 2.dp), fontSize = 11.sp, lineHeight = 14.sp,
                            fontWeight = FontWeight.Bold, textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun DrinkPicker(selected: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
    val haptics = rememberHaptics()
    LazyRow(
        modifier = modifier.selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(Space.s)
    ) {
        itemsIndexed(DRINKS) { i, drink ->
            val on = i == selected
            Surface(
                selected = on,
                onClick = {
                    if (!on) haptics.tick()
                    onSelect(i)
                },
                modifier = Modifier.heightIn(min = 44.dp).semantics { role = Role.RadioButton },
                shape = MizuShapes.Pill,
                color = if (on) MizuColors.CardHi else MizuColors.Inset,
                border = BorderStroke(if (on) 2.dp else 1.dp, if (on) MizuColors.Accent else MizuColors.Line)
            ) {
                Row(
                    Modifier.padding(horizontal = Space.m, vertical = Space.s),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    CupIcon(Color(drink.color), Modifier.size(20.dp))
                    Text(drink.name, color = MizuColors.Text, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun QuickAddCard(
    log: DayLog, drinkIndex: Int, onDrink: (Int) -> Unit, onAdd: (Drink, Int) -> Unit, onUndo: () -> Unit
) {
    val haptics = rememberHaptics()
    MizuCard {
        // The undo button moves to its own line if there isn't room beside the title.
        FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(
                stringResource(R.string.quick_add), color = MizuColors.Text, fontSize = 19.sp, fontFamily = HeadingFont,
                fontWeight = FontWeight.SemiBold, modifier = Modifier.align(Alignment.CenterVertically)
            )
            if (log.water.isNotEmpty()) {
                TextButton(
                    onClick = {
                        haptics.tick()
                        onUndo()
                    },
                    enabled = log.undosLeft() > 0
                ) {
                    Text(
                        log.undoLabel().text(), fontSize = 14.sp,
                        color = if (log.undosLeft() > 0) MizuColors.Link else MizuColors.Muted
                    )
                }
            }
        }
        ServingButtons(DRINKS[drinkIndex], onAdd = { ml -> onAdd(DRINKS[drinkIndex], ml) })
        DrinkPicker(drinkIndex, onDrink)
        DrinkInfo(DRINKS[drinkIndex])
    }
}
