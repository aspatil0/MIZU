package com.devinetech.mizu.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.devinetech.mizu.R
import com.devinetech.mizu.data.DayLog
import com.devinetech.mizu.data.FOODS
import com.devinetech.mizu.data.LoggedFood
import com.devinetech.mizu.data.MealEntry
import com.devinetech.mizu.data.MealType
import com.devinetech.mizu.data.PORTION_STEPS
import com.devinetech.mizu.data.Profile
import com.devinetech.mizu.data.Region
import com.devinetech.mizu.data.THALI_MAX
import com.devinetech.mizu.data.THALI_START
import com.devinetech.mizu.data.Targets
import com.devinetech.mizu.data.ThaliPart
import com.devinetech.mizu.data.amount
import com.devinetech.mizu.data.emoji
import com.devinetech.mizu.data.formatMl
import com.devinetech.mizu.data.isKid
import com.devinetech.mizu.data.kcal
import com.devinetech.mizu.data.logged
import com.devinetech.mizu.data.nameRes
import com.devinetech.mizu.data.portionCount
import com.devinetech.mizu.data.proteinG
import com.devinetech.mizu.data.searchFoods
import com.devinetech.mizu.data.thali
import com.devinetech.mizu.ui.focus.FocusMealList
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
        ScreenHeader(stringResource(R.string.page_meals), onBack)
        MizuCard {
            if (!kid) {
                Row(verticalAlignment = Alignment.Bottom) {
                    RollingNumber(log.kcal, MizuColors.AmberText, 46.sp)
                    Text(" / ${formatMl(log.kcalGoal)} kcal", color = MizuColors.Muted, fontSize = 17.sp,
                        modifier = Modifier.padding(bottom = 8.dp))
                }
                val left = log.kcalGoal - log.kcal
                Text(
                    if (left >= 0) stringResource(R.string.meals_left, formatMl(left))
                    else stringResource(R.string.meals_over, formatMl(-left)),
                    color = MizuColors.Muted, fontSize = 14.sp, fontWeight = FontWeight.Bold
                )
                Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Space.s)) {
                    val proteinGoal = Targets.proteinG(profile)
                    Row {
                        Text(
                            stringResource(R.string.meals_protein), color = MizuColors.Text, fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f)
                        )
                        Text("${log.proteinG} / $proteinGoal g", color = MizuColors.Muted)
                    }
                    ProgressBar(log.proteinG / proteinGoal.toFloat().coerceAtLeast(1f), MizuColors.Pink)
                }
            } else {
                RollingNumber(log.meals.size, MizuColors.AmberText, 46.sp)
                Text(stringResource(R.string.meals_healthy), color = MizuColors.Muted, fontWeight = FontWeight.Bold)
            }
        }

        if (MizuColors.isFocus) {
            FocusMealList(log, kid) { openType = it }
        } else {
        Text(
            stringResource(R.string.meals_tap_box),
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
        }
        Text(
            stringResource(R.string.meals_discipline_note),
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
                stringResource(type.nameRes),
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = if (filled) MizuColors.AmberInk else MizuColors.WoodText
            )
            Text(
                when {
                    !filled -> stringResource(R.string.meals_tap_to_log)
                    kid -> entries.joinToString { it.name }.take(40)
                    entries.size == 1 -> stringResource(R.string.meals_items_one, formatMl(entries.sumOf { it.kcal }))
                    else -> stringResource(R.string.meals_items_many, entries.size, formatMl(entries.sumOf { it.kcal }))
                },
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = if (filled) MizuColors.AmberInk else MizuColors.WoodText,
                maxLines = 2
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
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
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MizuColors.Sheet
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Space.screen)
                .padding(bottom = 24.dp)
                .navigationBarsPadding()
        ) { AddMealContent(type, entries, kid, onAdd, onRemove) }
    }
}

/** Home's food menu: choose the meal, then the same foods, search and thali as the Meals page. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun FoodMenuSheet(
    start: MealType,
    log: DayLog,
    kid: Boolean,
    onAdd: (MealType, String, Int, Int) -> Unit,
    onRemove: (Long) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MizuColors.Sheet
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Space.screen)
                .padding(bottom = 24.dp)
                .navigationBarsPadding()
        ) { FoodMenuContent(start, log, kid, onAdd, onRemove) }
    }
}

/** Separate from the sheet so it can be tested on its own. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun FoodMenuContent(
    start: MealType,
    log: DayLog,
    kid: Boolean,
    onAdd: (MealType, String, Int, Int) -> Unit,
    onRemove: (Long) -> Unit
) {
    var type by rememberSaveable { mutableStateOf(start) }
    Column(verticalArrangement = Arrangement.spacedBy(Space.m)) {
        SectionLabel(stringResource(R.string.food_menu_which))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(Space.s),
            verticalArrangement = Arrangement.spacedBy(Space.s)
        ) {
            MealType.entries.forEach { t ->
                PillChoice("${t.emoji} ${stringResource(t.nameRes)}", t == type) { type = t }
            }
        }
        AddMealContent(
            type, log.meals.filter { it.type == type }, kid,
            onAdd = { name, kcal, protein -> onAdd(type, name, kcal, protein) },
            onRemove = onRemove
        )
    }
}

/**
 * Logged foods, then search, regions and a portion size for the quick-add foods, then anything
 * else. Separate from the sheet so it can be tested on its own.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun AddMealContent(
    type: MealType,
    entries: List<MealEntry>,
    kid: Boolean,
    onAdd: (String, Int, Int) -> Unit,
    onRemove: (Long) -> Unit,
    startQuery: String = "",
    startThali: Boolean = false
) {
    var query by rememberSaveable { mutableStateOf(startQuery) }
    var region by rememberSaveable { mutableStateOf(Region.EVERYDAY) }
    var quarters by rememberSaveable { mutableIntStateOf(4) }
    var customName by rememberSaveable { mutableStateOf("") }
    var customKcal by rememberSaveable { mutableStateOf("") }
    var building by rememberSaveable { mutableStateOf(startThali) }
    if (building) {
        ThaliBuilder(type, kid, onAdd = {
            onAdd(it.name, it.kcal, it.proteinG)
            building = false
        }, onBack = { building = false })
        return
    }
    val shown = remember(query, region) {
        if (query.isBlank()) FOODS.filter { it.region == region } else searchFoods(query)
    }

    Column(verticalArrangement = Arrangement.spacedBy(Space.m)) {
        Text(
            stringResource(type.nameRes), color = MizuColors.Text, fontSize = 24.sp, fontFamily = HeadingFont,
            fontWeight = FontWeight.Bold, modifier = Modifier.semantics { heading() }
        )

        if (entries.isNotEmpty()) {
            SectionLabel(stringResource(R.string.meals_logged))
            entries.forEach { e ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(e.name, color = MizuColors.Text, modifier = Modifier.weight(1f))
                    if (!kid) Text("${e.kcal} kcal", color = MizuColors.Muted)
                    IconButton(onClick = { onRemove(e.id) }) {
                        Icon(Icons.Filled.Delete, contentDescription = stringResource(R.string.meals_remove, e.name), tint = MizuColors.Muted)
                    }
                }
            }
        }

        OutlinedButton(
            onClick = { building = true },
            modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp),
            shape = MizuShapes.Control,
            border = BorderStroke(1.5.dp, MizuColors.Amber)
        ) { Text(stringResource(R.string.meals_build_thali), color = MizuColors.Text, fontWeight = FontWeight.Bold) }

        SectionLabel(stringResource(R.string.quick_add))
        MizuField(stringResource(R.string.meals_search), query, { query = it.take(40) }, Modifier.fillMaxWidth(), KeyboardType.Text)
        if (query.isBlank()) {
            LazyRow(Modifier.selectableGroup(), horizontalArrangement = Arrangement.spacedBy(Space.s)) {
                items(Region.entries) { r ->
                    PillChoice(r.label, r == region) { region = r }
                }
            }
        }
        Text(stringResource(R.string.meals_how_much), color = MizuColors.Muted, fontSize = 13.sp, fontWeight = FontWeight.Bold)
        Row(Modifier.selectableGroup(), horizontalArrangement = Arrangement.spacedBy(Space.s)) {
            PORTION_STEPS.forEach { step ->
                PillChoice(portionCount(step), step == quarters, Modifier.weight(1f)) { quarters = step }
            }
        }
        if (shown.isEmpty()) {
            Text(
                stringResource(R.string.meals_no_match), color = MizuColors.Muted, fontSize = 14.sp
            )
        }
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(Space.s),
            verticalArrangement = Arrangement.spacedBy(Space.s)
        ) {
            shown.forEach { f ->
                val item = f.logged(quarters)
                Surface(
                    onClick = { onAdd(item.name, item.kcal, item.proteinG) },
                    modifier = Modifier.heightIn(min = 44.dp),
                    shape = MizuShapes.Pill,
                    color = MizuColors.Inset,
                    border = BorderStroke(1.dp, MizuColors.Line)
                ) {
                    Column(Modifier.padding(horizontal = 12.dp, vertical = 7.dp)) {
                        Text(f.name, color = MizuColors.Text, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        Text(
                            f.portion.amount(quarters) + if (kid) "" else " · ${item.kcal} kcal",
                            color = MizuColors.Muted, fontSize = 11.sp
                        )
                    }
                }
            }
        }
        Text(
            stringResource(if (kid) R.string.meals_tap_food else R.string.meals_rough),
            color = MizuColors.Muted, fontSize = 12.sp
        )

        SectionLabel(stringResource(R.string.meals_something_else))
        Row(horizontalArrangement = Arrangement.spacedBy(Space.m), verticalAlignment = Alignment.CenterVertically) {
            MizuField(stringResource(R.string.meals_food), customName, { customName = it.take(30) }, Modifier.weight(1.6f), KeyboardType.Text)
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
            Text(stringResource(R.string.meals_add_to, stringResource(type.nameRes)), fontWeight = FontWeight.Bold)
        }
    }
}

/**
 * Steppers for each part of a thali, then one button that logs it all as one meal. Kid mode
 * never shows calories, so it shows only the amounts.
 */
@Composable
internal fun ThaliBuilder(
    type: MealType, kid: Boolean, onAdd: (LoggedFood) -> Unit, onBack: () -> Unit, start: List<Int> = THALI_START
) {
    var counts by rememberSaveable { mutableStateOf(ArrayList(start)) }
    val meal = thali(counts)

    Column(verticalArrangement = Arrangement.spacedBy(Space.m)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.s)) {
            IconButton(onClick = onBack) {
                Icon(
                    Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = stringResource(R.string.thali_back, stringResource(type.nameRes)), tint = MizuColors.Text
                )
            }
            Text(
                stringResource(R.string.thali_title), color = MizuColors.Text, fontSize = 24.sp, fontFamily = HeadingFont,
                fontWeight = FontWeight.Bold, modifier = Modifier.semantics { heading() }
            )
        }
        ThaliPart.entries.forEachIndexed { i, part ->
            val n = counts[i]
            val food = part.food
            Row(
                Modifier.fillMaxWidth().heightIn(min = 56.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Space.m)
            ) {
                Text(part.emoji, fontSize = 26.sp, modifier = Modifier.clearAndSetSemantics {})
                Column(Modifier.weight(1f)) {
                    Text(part.title, color = MizuColors.Text, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    Text(
                        if (kid) food.portion.amount(4) else stringResource(R.string.thali_each, food.portion.amount(4), food.kcal),
                        color = MizuColors.Muted, fontSize = 12.sp
                    )
                }
                StepButton("−", stringResource(R.string.thali_less, part.short), enabled = n > 0) {
                    counts = ArrayList(counts).also { it[i] = n - 1 }
                }
                Text(
                    "$n", color = MizuColors.Text, fontSize = 18.sp, fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.width(28.dp).semantics { contentDescription = "$n ${part.short}" }
                )
                StepButton("+", stringResource(R.string.thali_more, part.short), enabled = n < THALI_MAX) {
                    counts = ArrayList(counts).also { it[i] = n + 1 }
                }
            }
        }
        Surface(Modifier.fillMaxWidth(), shape = MizuShapes.Control, color = MizuColors.Inset) {
            Text(
                when {
                    meal == null -> stringResource(R.string.thali_empty)
                    kid -> meal.name
                    else -> meal.name + "\n" + stringResource(R.string.thali_total, formatMl(meal.kcal), meal.proteinG)
                },
                color = MizuColors.Text, fontSize = 14.sp, lineHeight = 20.sp, fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(Space.m)
            )
        }
        Button(
            onClick = { meal?.let(onAdd) },
            enabled = meal != null,
            modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp),
            shape = MizuShapes.Control,
            colors = ButtonDefaults.buttonColors(containerColor = MizuColors.Amber, contentColor = MizuColors.AmberInk)
        ) { Text(stringResource(R.string.thali_add, stringResource(type.nameRes)), fontWeight = FontWeight.Bold) }
    }
}

@Composable
private fun StepButton(symbol: String, label: String, enabled: Boolean, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier.size(44.dp).semantics { contentDescription = label },
        shape = CircleShape,
        color = if (enabled) MizuColors.CardHi else MizuColors.Inset,
        border = BorderStroke(1.dp, if (enabled) MizuColors.Accent else MizuColors.Line)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                symbol, fontSize = 22.sp, fontWeight = FontWeight.Bold,
                color = if (enabled) MizuColors.Link else MizuColors.Muted,
                modifier = Modifier.clearAndSetSemantics {}
            )
        }
    }
}

/** A small choice that looks like the drink picker's. */
@Composable
internal fun PillChoice(label: String, on: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Surface(
        selected = on,
        onClick = onClick,
        modifier = modifier.heightIn(min = 44.dp).semantics { role = Role.RadioButton },
        shape = MizuShapes.Pill,
        color = if (on) MizuColors.CardHi else MizuColors.Inset,
        border = BorderStroke(if (on) 2.dp else 1.dp, if (on) MizuColors.Accent else MizuColors.Line)
    ) {
        Box(Modifier.padding(horizontal = Space.m, vertical = Space.s), contentAlignment = Alignment.Center) {
            Text(label, color = MizuColors.Text, fontSize = 14.sp, fontWeight = FontWeight.Bold, maxLines = 1)
        }
    }
}
