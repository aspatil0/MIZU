package com.devinetech.mizu.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.devinetech.mizu.data.DayLog
import com.devinetech.mizu.data.FOODS
import com.devinetech.mizu.data.MealEntry
import com.devinetech.mizu.data.MealType
import com.devinetech.mizu.data.Profile
import com.devinetech.mizu.data.Targets
import com.devinetech.mizu.data.formatMl
import com.devinetech.mizu.data.isKid
import com.devinetech.mizu.data.kcal
import com.devinetech.mizu.data.proteinG
import com.devinetech.mizu.data.streak
import com.devinetech.mizu.data.today
import com.devinetech.mizu.ui.MizuViewModel
import com.devinetech.mizu.ui.components.MizuCard
import com.devinetech.mizu.ui.components.MizuField
import com.devinetech.mizu.ui.components.ProgressBar
import com.devinetech.mizu.ui.components.RollingNumber
import com.devinetech.mizu.ui.components.ScreenHeader
import com.devinetech.mizu.ui.components.SectionLabel
import com.devinetech.mizu.ui.components.rememberHaptics
import com.devinetech.mizu.ui.theme.HeadingFont
import com.devinetech.mizu.ui.theme.MizuColors
import com.devinetech.mizu.ui.theme.MizuShapes
import com.devinetech.mizu.ui.theme.Space

@Composable
fun MealsScreen(
    profile: Profile,
    log: DayLog,
    vm: MizuViewModel,
    mealToOpen: MealType?,
    onMealOpened: () -> Unit,
    onBack: () -> Unit
) {
    val haptics = rememberHaptics()
    var openType by remember { mutableStateOf<MealType?>(null) }
    LaunchedEffect(mealToOpen) {
        if (mealToOpen != null) {
            openType = mealToOpen
            onMealOpened()
        }
    }
    val kid = profile.isKid

    Column(
        Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(Space.screen)
            .navigationBarsPadding(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Space.l)
    ) {
        ScreenHeader("Meals", onBack)
        MizuCard {
            if (!kid) {
                Row(verticalAlignment = Alignment.Bottom) {
                    RollingNumber(log.kcal, MizuColors.AmberText, 46.sp)
                    Text(" / ${formatMl(log.kcalGoal)} kcal", color = MizuColors.Muted, fontSize = 17.sp,
                        modifier = Modifier.padding(bottom = 8.dp))
                }
                val left = log.kcalGoal - log.kcal
                Text(
                    if (left >= 0) "${formatMl(left)} kcal left today" else "${formatMl(-left)} kcal over today",
                    color = MizuColors.Muted, fontSize = 14.sp, fontWeight = FontWeight.Bold
                )
                Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Space.s)) {
                    val proteinGoal = Targets.proteinG(profile)
                    Row {
                        Text("Protein", color = MizuColors.Text, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                        Text("${log.proteinG} / $proteinGoal g", color = MizuColors.Muted)
                    }
                    ProgressBar(log.proteinG / proteinGoal.toFloat().coerceAtLeast(1f), MizuColors.Pink)
                }
            } else {
                RollingNumber(log.meals.size, MizuColors.AmberText, 46.sp)
                Text("healthy meals logged today", color = MizuColors.Muted, fontWeight = FontWeight.Bold)
            }
        }

        Text(
            "Tap a box to log that meal and fill your bento",
            color = MizuColors.Muted, fontSize = 14.sp, textAlign = TextAlign.Center
        )
        Column(
            Modifier
                .fillMaxWidth()
                .clip(MizuShapes.Card)
                .background(MizuColors.Wood)
                .border(6.dp, MizuColors.WoodEdge, MizuShapes.Card)
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(Space.m)
        ) {
            MealType.entries.chunked(2).forEach { pair ->
                Row(horizontalArrangement = Arrangement.spacedBy(Space.m)) {
                    pair.forEach { type ->
                        BentoBox(
                            type = type,
                            entries = log.meals.filter { it.type == type },
                            kid = kid,
                            modifier = Modifier.weight(1f),
                            onClick = { openType = type }
                        )
                    }
                }
            }
        }
        Text(
            "Meals logged near mealtime raise your Discipline score. Your streak only needs your water goal.",
            color = MizuColors.Muted, fontSize = 13.sp, textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(8.dp))
    }

    openType?.let { type ->
        AddMealSheet(
            type = type,
            entries = log.meals.filter { it.type == type },
            kid = kid,
            onAdd = { n, k, p ->
                haptics.confirm()
                vm.addMeal(type, n, k, p)
            },
            onRemove = { vm.removeMeal(it) },
            onDismiss = { openType = null }
        )
    }
}

@Composable
private fun BentoBox(
    type: MealType,
    entries: List<MealEntry>,
    kid: Boolean,
    modifier: Modifier,
    onClick: () -> Unit
) {
    val filled = entries.isNotEmpty()
    val bg by animateColorAsState(if (filled) MizuColors.Amber else MizuColors.WoodEmpty, tween(400), label = "bento")
    val pop by animateFloatAsState(
        if (filled) 1f else 0.96f,
        spring(dampingRatio = 0.4f, stiffness = 300f),
        label = "bentoPop"
    )
    Surface(
        onClick = onClick,
        modifier = modifier.heightIn(min = 120.dp).scale(pop),
        shape = MizuShapes.Control,
        color = bg,
        border = if (filled) null else BorderStroke(2.dp, MizuColors.WoodEdge)
    ) {
        Column(
            Modifier.padding(12.dp),
            verticalArrangement = Arrangement.Bottom
        ) {
            Spacer(Modifier.weight(1f))
            Text(
                type.label,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = if (filled) MizuColors.AmberInk else MizuColors.WoodText
            )
            Text(
                when {
                    !filled -> "Tap to log"
                    kid -> entries.joinToString { it.name }.take(40)
                    else -> "${entries.size} item${if (entries.size > 1) "s" else ""} · ${formatMl(entries.sumOf { it.kcal })} kcal"
                },
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = if (filled) MizuColors.AmberInk else MizuColors.WoodText,
                maxLines = 2
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun AddMealSheet(
    type: MealType,
    entries: List<MealEntry>,
    kid: Boolean,
    onAdd: (String, Int, Int) -> Unit,
    onRemove: (Long) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var customName by rememberSaveable { mutableStateOf("") }
    var customKcal by rememberSaveable { mutableStateOf("") }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MizuColors.Card
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Space.screen)
                .padding(bottom = 24.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(Space.m)
        ) {
            Text(type.label, color = MizuColors.Text, fontSize = 24.sp, fontFamily = HeadingFont, fontWeight = FontWeight.Bold)

            if (entries.isNotEmpty()) {
                SectionLabel("Logged")
                entries.forEach { e ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(e.name, color = MizuColors.Text, modifier = Modifier.weight(1f))
                        if (!kid) Text("${e.kcal} kcal", color = MizuColors.Muted)
                        IconButton(onClick = { onRemove(e.id) }) {
                            Icon(Icons.Filled.Delete, contentDescription = "Remove ${e.name}", tint = MizuColors.Muted)
                        }
                    }
                }
            }

            SectionLabel("Quick add")
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(Space.s),
                verticalArrangement = Arrangement.spacedBy(Space.s)
            ) {
                FOODS.forEach { f ->
                    Surface(
                        onClick = { onAdd(f.name, f.kcal, f.proteinG) },
                        shape = MizuShapes.Pill,
                        color = MizuColors.Inset,
                        border = BorderStroke(1.dp, MizuColors.Line)
                    ) {
                        Text(
                            if (kid) f.name else "${f.name} · ${f.kcal}",
                            color = MizuColors.Text,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                        )
                    }
                }
            }

            SectionLabel("Something else")
            Row(horizontalArrangement = Arrangement.spacedBy(Space.m), verticalAlignment = Alignment.CenterVertically) {
                MizuField("Food", customName, { customName = it.take(30) }, Modifier.weight(1.6f), KeyboardType.Text)
                if (!kid) {
                    MizuField("kcal", customKcal, { customKcal = it.filter(Char::isDigit).take(4) }, Modifier.weight(1f))
                }
            }
            Button(
                onClick = {
                    onAdd(customName, customKcal.toIntOrNull() ?: 0, 0)
                    customName = ""
                    customKcal = ""
                },
                enabled = customName.isNotBlank() && (kid || customKcal.isNotBlank()),
                modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp),
                shape = MizuShapes.Control,
                colors = ButtonDefaults.buttonColors(containerColor = MizuColors.Amber, contentColor = MizuColors.AmberInk)
            ) {
                Text("Add to ${type.label}", fontWeight = FontWeight.Bold)
            }
        }
    }
}
