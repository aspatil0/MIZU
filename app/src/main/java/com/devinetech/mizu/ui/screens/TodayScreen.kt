package com.devinetech.mizu.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.devinetech.mizu.data.Buddy
import com.devinetech.mizu.data.AppData
import com.devinetech.mizu.data.Buddies
import com.devinetech.mizu.data.DRINKS
import com.devinetech.mizu.data.DayLog
import com.devinetech.mizu.data.FOODS
import com.devinetech.mizu.data.FillTheme
import com.devinetech.mizu.data.MealEntry
import com.devinetech.mizu.data.MealType
import com.devinetech.mizu.data.Profile
import com.devinetech.mizu.data.Streak
import com.devinetech.mizu.data.Targets
import com.devinetech.mizu.data.activeTheme
import com.devinetech.mizu.data.extraMl
import com.devinetech.mizu.data.isDone
import com.devinetech.mizu.data.isKid
import com.devinetech.mizu.data.kcal
import com.devinetech.mizu.data.proteinG
import com.devinetech.mizu.data.shownMl
import com.devinetech.mizu.data.streak
import com.devinetech.mizu.data.today
import com.devinetech.mizu.data.undosLeft
import com.devinetech.mizu.data.waterProgress
import com.devinetech.mizu.ui.MizuViewModel
import com.devinetech.mizu.ui.characters.CharacterCanvas
import com.devinetech.mizu.ui.components.CupIcon
import com.devinetech.mizu.ui.components.FactCard
import com.devinetech.mizu.ui.components.MizuField
import com.devinetech.mizu.ui.components.ProgressBar
import com.devinetech.mizu.ui.components.RollingNumber
import com.devinetech.mizu.ui.components.SectionLabel
import com.devinetech.mizu.ui.components.SegmentedTabs
import com.devinetech.mizu.ui.components.StreakFlame
import com.devinetech.mizu.ui.components.rememberHaptics
import com.devinetech.mizu.ui.fill.ThemedFill
import com.devinetech.mizu.ui.theme.HeadingFont
import com.devinetech.mizu.ui.theme.MizuColors
import com.devinetech.mizu.ui.theme.MizuShapes
import com.devinetech.mizu.ui.theme.Space
import java.time.format.DateTimeFormatter
import java.util.Locale

private fun fmtInt(n: Int) = String.format(Locale.US, "%,d", n)

@Composable
fun TodayScreen(
    data: AppData,
    log: DayLog,
    vm: MizuViewModel,
    onSettings: () -> Unit,
    mealToOpen: MealType? = null,
    onMealOpened: () -> Unit = {}
) {
    val profile = data.profile ?: return
    var tab by rememberSaveable { mutableIntStateOf(0) }
    val character = Buddies.byId(log.characterId)
    LaunchedEffect(mealToOpen) { if (mealToOpen != null) tab = 1 }
    val dateText = data.today().format(DateTimeFormatter.ofPattern("EEEE, d MMM", Locale.getDefault()))

    Column(Modifier.fillMaxSize().padding(horizontal = Space.screen)) {
        Spacer(Modifier.height(12.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(dateText, color = MizuColors.Muted, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                Text("Hi, ${profile.name}", color = MizuColors.Text, fontSize = 24.sp, fontFamily = HeadingFont, fontWeight = FontWeight.Bold)
            }
            StreakChip(data.streak())
            IconButton(onClick = onSettings) {
                Icon(Icons.Filled.Settings, contentDescription = "Settings", tint = MizuColors.Muted)
            }
        }
        val streak = data.streak()
        if (streak.needsToday) {
            Text(
                "${streak.days}-day streak. Keep it alive today!",
                color = MizuColors.Amber, fontSize = 14.sp, fontWeight = FontWeight.Bold,
                modifier = Modifier.clearAndSetSemantics {} // the flame chip already says this
            )
        }
        Spacer(Modifier.height(14.dp))
        SegmentedTabs(listOf("Water", "Meals"), tab, { tab = it })
        AnimatedContent(
            targetState = tab,
            transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(160)) },
            modifier = Modifier.weight(1f),
            label = "todayTab"
        ) { t ->
            if (t == 0) WaterPanel(log, character, data.activeTheme, data.today().toEpochDay(), vm) else MealsPanel(profile, log, vm, mealToOpen, onMealOpened)
        }
    }
}

@Composable
private fun StreakChip(streak: Streak) {
    Row(
        Modifier
            .clip(MizuShapes.Pill)
            .background(Color(0xFF2A1F12))
            .border(1.dp, Color(0xFF5A3E17), MizuShapes.Pill)
            .padding(horizontal = 12.dp, vertical = 8.dp)
            .clearAndSetSemantics { contentDescription = "${streak.days}-day streak. ${streak.hint}" },
        verticalAlignment = Alignment.CenterVertically
    ) {
        StreakFlame(streak, Modifier.height(18.dp))
        Spacer(Modifier.width(6.dp))
        RollingNumber(streak.days, if (streak.doneToday) MizuColors.Amber else MizuColors.Text, 16.sp)
    }
}

// ---------------------------------------------------------------------------
// Water
// ---------------------------------------------------------------------------

private val CONTROLS_HEIGHT = 366.dp

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WaterPanel(
    log: DayLog,
    character: Buddy,
    theme: FillTheme,
    epochDay: Long,
    vm: MizuViewModel
) {
    var drinkIdx by rememberSaveable { mutableIntStateOf(0) }
    val drink = DRINKS[drinkIdx]
    val progress = log.waterProgress
    val haptics = rememberHaptics()

    BoxWithConstraints(Modifier.fillMaxSize()) {
        // The buddy takes whatever the controls leave, less a peek of the fact card. On short
        // screens or with large text it keeps a minimum size and the panel scrolls.
        val heroHeight = (maxHeight - CONTROLS_HEIGHT * LocalDensity.current.fontScale).coerceIn(220.dp, 520.dp)
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.height(16.dp))
            FlowRow(
                horizontalArrangement = Arrangement.Center,
                verticalArrangement = Arrangement.Center
            ) {
                RollingNumber(
                    log.shownMl, if (log.isDone) MizuColors.Amber else MizuColors.Aqua, 46.sp
                )
                Text(
                    " / ${fmtInt(log.waterGoalMl)} ml", color = MizuColors.Muted, fontSize = 17.sp,
                    modifier = Modifier.align(Alignment.Bottom).padding(bottom = 8.dp)
                )
                if (log.extraMl > 0) {
                    Text(
                        " · +${fmtInt(log.extraMl)} extra", color = MizuColors.Amber, fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.align(Alignment.Bottom).padding(bottom = 8.dp)
                    )
                }
            }
            if (log.isDone) {
                GoalAchievedBadge()
            } else {
                Text(
                    moodLine(theme, progress, character.name),
                    color = MizuColors.Muted, fontSize = 14.sp, fontWeight = FontWeight.Bold
                )
            }

            Box(Modifier.height(heroHeight).fillMaxWidth(), contentAlignment = Alignment.Center) {
                ThemedFill(
                    theme = theme,
                    buddy = character,
                    progress = progress,
                    bumpKey = log.water.size,
                    splashStrength = (log.water.lastOrNull()?.ml ?: 250) / 250f,
                    modifier = Modifier.fillMaxHeight(0.86f)
                )
                FloatingGain(key = log.water.size, text = log.water.lastOrNull()?.let { "+${it.hydrationMl} ml" })
            }
            val percent = "${(progress * 100).toInt()}%"
            if (theme == FillTheme.BUDDY) {
                Text(
                    "${character.name} · ${character.vibe} · $percent",
                    color = MizuColors.Text, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp
                )
            } else {
                // Other themes still collect the day's buddy, so keep it in sight.
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(Space.s)
                ) {
                    CharacterCanvas(character, progress, Modifier.height(34.dp))
                    Text(
                        (if (theme == FillTheme.BODY) "Hydration level $percent" else "Tree $percent grown") +
                            " · collecting ${character.name}",
                        color = MizuColors.Text, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp
                    )
                }
            }
            Spacer(Modifier.height(12.dp))

            LazyRow(
                modifier = Modifier.selectableGroup(),
                horizontalArrangement = Arrangement.spacedBy(Space.s),
                contentPadding = PaddingValues(horizontal = 2.dp)
            ) {
                itemsIndexed(DRINKS) { i, d ->
                    val on = i == drinkIdx
                    Surface(
                        selected = on,
                        onClick = {
                            if (!on) haptics.tick()
                            drinkIdx = i
                        },
                        modifier = Modifier.semantics { role = Role.RadioButton },
                        shape = MizuShapes.Control,
                        color = if (on) MizuColors.CardHi else MizuColors.Card,
                        border = BorderStroke(if (on) 2.dp else 1.dp, if (on) MizuColors.Aqua else MizuColors.Line)
                    ) {
                        Column(
                            Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            CupIcon(Color(d.color), Modifier.size(26.dp))
                            Text(d.name, color = MizuColors.Text, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Space.m)) {
                listOf(150 to "Glass", 250 to "Cup", 500 to "Bottle").forEach { (amount, label) ->
                    Surface(
                        onClick = { vm.addWater(drink, amount) },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 62.dp)
                            .semantics(mergeDescendants = true) {
                                contentDescription = "Add $amount millilitres of ${drink.name.lowercase()}"
                            },
                        shape = MizuShapes.Control,
                        color = MizuColors.Card,
                        border = BorderStroke(1.dp, MizuColors.Line)
                    ) {
                        Column(
                            verticalArrangement = Arrangement.Center,
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text("+$amount", color = Color(drink.color), fontSize = 18.sp, fontWeight = FontWeight.Bold)
                            Text(label, color = MizuColors.Muted, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
            TextButton(
                onClick = {
                    haptics.tick()
                    vm.undoWater()
                },
                enabled = log.undosLeft() > 0
            ) {
                Text(undoLabel(log), color = MizuColors.Muted, fontWeight = FontWeight.Bold)
            }
            FactCard(epochDay)
            Spacer(Modifier.height(20.dp))
        }
    }
}

/** "Undo +500 ml · 4 more after that" */
private fun undoLabel(log: DayLog): String {
    val left = log.undosLeft()
    val last = log.water.lastOrNull()
    return when {
        last == null -> "Nothing to undo"
        left == 0 -> "No more undos until your next drink"
        left == 1 -> "Undo +${fmtInt(last.ml)} ml"
        else -> "Undo +${fmtInt(last.ml)} ml · ${left - 1} more after that"
    }
}

@Composable
private fun GoalAchievedBadge() {
    val pop = remember { Animatable(0.6f) }
    LaunchedEffect(Unit) { pop.animateTo(1f, spring(dampingRatio = 0.4f, stiffness = 260f)) }
    Text(
        "Goal achieved ✓",
        modifier = Modifier
            .scale(pop.value)
            .clip(MizuShapes.Pill)
            .background(MizuColors.Amber)
            .padding(horizontal = 16.dp, vertical = 5.dp)
            .semantics { liveRegion = LiveRegionMode.Polite },
        color = MizuColors.AmberInk, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold
    )
}

private fun moodLine(theme: FillTheme, p: Float, name: String): String = when (theme) {
    FillTheme.BUDDY -> buddyMood(p, name)
    FillTheme.TREE -> when {
        p <= 0f -> "A tiny sprout. Its first drink is waiting"
        p < 0.5f -> "Your tree is stretching towards the sky"
        p < 1f -> "New leaves are popping out"
        else -> "In full bloom. Mission complete!"
    }
    FillTheme.BODY -> when {
        p <= 0f -> "Ready when you are. Add your first drink"
        p < 0.5f -> "Off to a good start"
        p < 1f -> "Almost at today's goal"
        else -> "Today's goal reached. Mission complete!"
    }
}

private fun buddyMood(p: Float, name: String): String = when {
    p <= 0f -> "$name is thirsty… add your first drink"
    p < 0.5f -> "Keep sipping — $name is filling up"
    p < 1f -> "Almost there! $name can feel it"
    else -> "$name is full. Mission complete!"
}

/** "+250 ml" that floats up and fades each time a drink is added. */
@Composable
private fun FloatingGain(key: Int, text: String?) {
    val firstKey = remember { key }
    if (text == null || key <= firstKey) return
    val a = remember(key) { Animatable(0f) }
    LaunchedEffect(key) { a.animateTo(1f, tween(1000)) }
    Text(
        text,
        color = MizuColors.Aqua,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 24.sp, fontFamily = HeadingFont,
        modifier = Modifier.graphicsLayer {
            translationY = -160f * a.value
            alpha = 1f - a.value
        }
    )
}

// ---------------------------------------------------------------------------
// Meals
// ---------------------------------------------------------------------------

@Composable
private fun MealsPanel(
    profile: Profile,
    log: DayLog,
    vm: MizuViewModel,
    mealToOpen: MealType?,
    onMealOpened: () -> Unit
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
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Space.l)
    ) {
        Spacer(Modifier.height(4.dp))
        if (!kid) {
            Row(verticalAlignment = Alignment.Bottom) {
                RollingNumber(log.kcal, MizuColors.Amber, 46.sp)
                Text(" / ${fmtInt(log.kcalGoal)} kcal", color = MizuColors.Muted, fontSize = 17.sp,
                    modifier = Modifier.padding(bottom = 8.dp))
            }
            val left = log.kcalGoal - log.kcal
            Text(
                if (left >= 0) "${fmtInt(left)} kcal left today" else "${fmtInt(-left)} kcal over today",
                color = MizuColors.Muted, fontSize = 14.sp, fontWeight = FontWeight.Bold
            )
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Space.s)) {
                val proteinGoal = Targets.proteinG(profile)
                Row {
                    Text("Protein", color = MizuColors.Text, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                    Text("${log.proteinG} / $proteinGoal g", color = MizuColors.Muted)
                }
                ProgressBar(log.proteinG / proteinGoal.toFloat().coerceAtLeast(1f), Color(0xFFFF8FA3))
            }
        } else {
            RollingNumber(log.meals.size, MizuColors.Amber, 46.sp)
            Text("healthy meals logged today", color = MizuColors.Muted, fontWeight = FontWeight.Bold)
        }

        Text(
            "Fill the bento — tap a box to log that meal",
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
    val bg by animateColorAsState(if (filled) MizuColors.Amber else Color(0xFF24170C), tween(400), label = "bento")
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
                color = if (filled) MizuColors.AmberInk else Color(0xFFC9A27A)
            )
            Text(
                when {
                    !filled -> "Tap to log"
                    kid -> entries.joinToString { it.name }.take(40)
                    else -> "${entries.size} item${if (entries.size > 1) "s" else ""} · ${fmtInt(entries.sumOf { it.kcal })} kcal"
                },
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = if (filled) MizuColors.AmberInk else Color(0xFFC9A27A),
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
                        color = MizuColors.CardHi,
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
