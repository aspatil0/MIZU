package com.devinetech.mizu.ui.screens

import com.devinetech.mizu.data.styleToTry
import com.devinetech.mizu.ui.components.StyleNote
import com.devinetech.mizu.data.AppStyle
import androidx.compose.foundation.clickable
import androidx.compose.ui.semantics.Role
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectTapGestures
import com.devinetech.mizu.data.SECRET_TAPS
import com.devinetech.mizu.data.secretTaps
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.currentStateAsState
import com.devinetech.mizu.R
import com.devinetech.mizu.data.AppData
import com.devinetech.mizu.data.Buddies
import com.devinetech.mizu.data.Buddy
import com.devinetech.mizu.data.DayLog
import com.devinetech.mizu.data.Drink
import com.devinetech.mizu.data.FillTheme
import com.devinetech.mizu.data.LivingState
import com.devinetech.mizu.data.MealEntry
import com.devinetech.mizu.data.MealType
import com.devinetech.mizu.data.Streak
import com.devinetech.mizu.data.WaterLimits
import com.devinetech.mizu.data.WeekDay
import com.devinetech.mizu.data.activeTheme
import com.devinetech.mizu.data.amountText
import com.devinetech.mizu.data.badgeDef
import com.devinetech.mizu.data.celebratingBadge
import com.devinetech.mizu.data.formatMl
import com.devinetech.mizu.data.isDone
import com.devinetech.mizu.data.isGuest
import com.devinetech.mizu.data.isKid
import com.devinetech.mizu.data.isOverWarning
import com.devinetech.mizu.data.islandName
import com.devinetech.mizu.data.kcal
import com.devinetech.mizu.data.emoji
import com.devinetech.mizu.data.line
import com.devinetech.mizu.data.livingStateFor
import com.devinetech.mizu.data.mealTypeAt
import com.devinetech.mizu.data.moodFor
import com.devinetech.mizu.data.nameRes
import com.devinetech.mizu.data.proteinG
import com.devinetech.mizu.data.message
import com.devinetech.mizu.data.shownMl
import com.devinetech.mizu.data.streak
import com.devinetech.mizu.data.today
import com.devinetech.mizu.data.updates
import com.devinetech.mizu.data.waterProgress
import com.devinetech.mizu.data.week
import com.devinetech.mizu.ui.characters.CharacterCanvas
import com.devinetech.mizu.ui.characters.Mood
import com.devinetech.mizu.ui.components.FactCard
import com.devinetech.mizu.ui.components.GlassSurface
import com.devinetech.mizu.ui.components.LivingImage
import com.devinetech.mizu.ui.components.MizuCard
import com.devinetech.mizu.ui.components.MizuLogo
import com.devinetech.mizu.ui.components.MoodAvatar
import com.devinetech.mizu.ui.components.ProgressBar
import com.devinetech.mizu.ui.components.QuickAddCard
import com.devinetech.mizu.ui.components.RollingNumber
import com.devinetech.mizu.ui.components.RoundIconButton
import com.devinetech.mizu.ui.components.StreakFlame
import com.devinetech.mizu.ui.components.WeekDrops
import com.devinetech.mizu.ui.components.rememberHaptics
import com.devinetech.mizu.ui.components.text
import com.devinetech.mizu.ui.fill.ThemedFill
import com.devinetech.mizu.data.islandStage
import com.devinetech.mizu.ui.island.IslandPicture
import com.devinetech.mizu.ui.island.rememberIsland
import com.devinetech.mizu.ui.island.statusText
import com.devinetech.mizu.ui.theme.HeadingFont
import com.devinetech.mizu.ui.theme.MizuColors
import com.devinetech.mizu.ui.theme.MizuShapes
import com.devinetech.mizu.data.offersFocus
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import com.devinetech.mizu.ui.theme.Space
import com.devinetech.mizu.widget.WideWidgetReceiver
import java.time.LocalTime
import java.time.ZonedDateTime
import kotlinx.coroutines.delay

class HomeActions(
    val onMenu: () -> Unit = {},
    val onBell: () -> Unit = {},
    val onMeals: () -> Unit = {},
    val onGoals: () -> Unit = {},
    val onAdd: (Drink, Int) -> Unit = { _, _ -> },
    val onUndo: () -> Unit = {},
    val onMealAdd: (MealType, String, Int, Int) -> Unit = { _, _, _, _ -> },
    val onMealRemove: (Long) -> Unit = {},
    val onComebackSeen: () -> Unit = {},
    val onWidgetPromptSeen: () -> Unit = {},
    val onIsland: () -> Unit = {},
    val onSecret: () -> Unit = {},
    /** Focus's "Custom" quick add: opens the full Add Water sheet. */
    val onCustomAdd: () -> Unit = {},
    /** The one-time "Try the new Focus style" card. */
    val onTryFocus: () -> Unit = {},
    val onKeepPlayful: () -> Unit = {},
    /** The streak chip: opens the Streak Calendar. */
    val onStreak: () -> Unit = {},
    /** The small "Try our … style" note: switch to that style, or close the note. */
    val onTryStyle: (AppStyle) -> Unit = {},
    val onStyleNoteClosed: (AppStyle) -> Unit = {},
    /** Pro's Mori card on Today: opens the Mori tab. */
    val onMori: () -> Unit = {},
    /** Ronin's first-day moment on Today has played. */
    val onDropHeroShown: () -> Unit = {},
    /** The coin chip: opens the coin history. */
    val onCoins: () -> Unit = {}
)

/**
 * The buddy and today's water at the top, with nothing else in the way. Water, meals and the
 * streak follow, each in its own section.
 */
@Composable
fun HomeScreen(data: AppData, log: DayLog, actions: HomeActions, startMenu: MealType? = null) {
    val profile = data.profile ?: return
    val buddy = Buddies.byId(log.characterId)
    val streak = data.streak()
    var drinkIndex by rememberSaveable { mutableIntStateOf(0) }
    var menuFor by rememberSaveable { mutableStateOf(startMenu) }
    val haptics = rememberHaptics()

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = Space.screen),
        verticalArrangement = Arrangement.spacedBy(Space.l)
    ) {
        TopRow(profile.name, data, streak, actions)
        if (data.offersFocus) FocusOffer(actions.onTryFocus, actions.onKeepPlayful)
        data.styleToTry()?.let { s -> StyleNote(s, { actions.onTryStyle(s) }, { actions.onStyleNoteClosed(s) }) }
        val screen by LocalLifecycleOwner.current.lifecycle.currentStateAsState()
        val living = remember(data, screen) { livingStateFor(data, ZonedDateTime.now()) }
        Stage(log, buddy, data.activeTheme, living)
        data.celebratingBadge(System.currentTimeMillis())?.let { BadgeDay(it) }
        if (log.isDone) GoalAchieved(log)
        if (log.isOverWarning) TooMuchWater()

        SectionHeader(stringResource(R.string.home_water_title))
        MoodRow(data, actions.onComebackSeen, actions.onSecret)
        QuickAddCard(log, drinkIndex, { drinkIndex = it }, actions.onAdd, actions.onUndo)

        SectionHeader(stringResource(R.string.home_meals)) {
            FoodMenuButton { menuFor = mealTypeAt(LocalTime.now().hour) }
        }
        MealsCard(log, profile.isKid, onOpen = { menuFor = it }, onAll = actions.onMeals)

        SectionHeader(stringResource(R.string.home_streak_title))
        StreakCard(streak, data.week(), buddy, actions.onGoals)
        IslandPreview(data, actions.onIsland)
        if (!data.widgetPromptSeen && canPinWidget()) WidgetPrompt(actions.onWidgetPromptSeen)
        FactCard(data.today().toEpochDay())
        Spacer(Modifier.height(Space.s))
    }

    menuFor?.let { type ->
        FoodMenuSheet(
            start = type, log = log, kid = profile.isKid,
            onAdd = { t, name, kcal, protein ->
                haptics.confirm()
                actions.onMealAdd(t, name, kcal, protein)
            },
            onRemove = actions.onMealRemove,
            onDismiss = { menuFor = null }
        )
    }
}

/** Shown once to people from before styles: try Focus, or keep this look. Either answer hides it. */
@Composable
private fun FocusOffer(onTry: () -> Unit, onKeep: () -> Unit) {
    MizuCard(border = MizuColors.Accent) {
        Text(
            stringResource(R.string.style_offer_title), color = MizuColors.Text, fontSize = 18.sp,
            fontFamily = HeadingFont, fontWeight = FontWeight.SemiBold
        )
        Text(stringResource(R.string.style_offer_text), color = MizuColors.Muted, fontSize = 14.sp, lineHeight = 19.sp)
        Row(horizontalArrangement = Arrangement.spacedBy(Space.s)) {
            Button(
                onClick = onTry, modifier = Modifier.weight(1f).heightIn(min = 48.dp), shape = MizuShapes.Control,
                colors = ButtonDefaults.buttonColors(containerColor = MizuColors.Button, contentColor = MizuColors.OnButton)
            ) { Text(stringResource(R.string.style_offer_try), fontWeight = FontWeight.Bold) }
            OutlinedButton(
                onClick = onKeep, modifier = Modifier.weight(1f).heightIn(min = 48.dp), shape = MizuShapes.Control
            ) { Text(stringResource(R.string.style_offer_keep), color = MizuColors.Text, fontWeight = FontWeight.Bold) }
        }
    }
}

@Composable
private fun TopRow(name: String, data: AppData, streak: Streak, actions: HomeActions) {
    Row(
        Modifier.padding(top = Space.m),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Space.m)
    ) {
        RoundIconButton(Icons.Filled.Menu, stringResource(R.string.home_menu), actions.onMenu)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                stringResource(R.string.home_hi, name),
                modifier = Modifier.semantics { heading() },
                color = MizuColors.Text, fontSize = 22.sp, lineHeight = 26.sp,
                fontFamily = HeadingFont, fontWeight = FontWeight.SemiBold,
                maxLines = 1, overflow = TextOverflow.Ellipsis
            )
            if (data.isGuest) GuestChip()
        }
        StreakChip(streak, actions.onStreak)
        val waiting = data.updates().count { it.needsAction }
        RoundIconButton(
            Icons.Filled.Notifications,
            if (waiting > 0) stringResource(R.string.home_updates_waiting, waiting)
            else stringResource(R.string.home_updates),
            actions.onBell,
            dot = waiting > 0
        )
    }
}

@Composable
private fun StreakChip(streak: Streak, onClick: () -> Unit) {
    val label = stringResource(R.string.home_streak_label, streak.days, streak.hint.text())
    Row(
        Modifier
            .clip(MizuShapes.Pill)
            .clickable(onClickLabel = stringResource(R.string.cal_open), role = Role.Button, onClick = onClick)
            .background(MizuColors.AmberSoft)
            .border(1.dp, MizuColors.AmberLine, MizuShapes.Pill)
            .padding(horizontal = Space.m, vertical = Space.s)
            .clearAndSetSemantics { contentDescription = label },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        StreakFlame(streak, Modifier.height(20.dp))
        RollingNumber(streak.days, if (streak.doneToday) MizuColors.AmberText else MizuColors.Muted, 17.sp)
    }
}

// ---------------------------------------------------------------------------
// The stage: today's buddy, large, and the water meter
// ---------------------------------------------------------------------------

@Composable
private fun Stage(log: DayLog, buddy: Buddy, theme: FillTheme, living: LivingState) {
    val glow = MizuColors.Accent2.copy(alpha = if (MizuColors.isDark) 0.22f else 0.38f)
    GlassSurface(color = MizuColors.CardHi) {
        Column(
            Modifier
                .fillMaxWidth()
                .drawWithCache {
                    val light = Brush.radialGradient(
                        listOf(glow, Color.Transparent),
                        center = Offset(size.width / 2, size.height * 0.4f),
                        radius = (size.width * 0.62f).coerceAtLeast(1f)
                    )
                    onDrawBehind { drawRect(light) }
                }
                .padding(Space.l),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Space.m)
        ) {
            // Other themes still collect the day's buddy, so keep its name in sight.
            Text(
                if (theme == FillTheme.BUDDY) "${buddy.name} · ${buddy.vibe}"
                else stringResource(R.string.home_collecting, buddy.name),
                modifier = Modifier
                    .clip(MizuShapes.Pill)
                    .background(MizuColors.Card.copy(alpha = 0.7f))
                    .padding(horizontal = Space.m, vertical = 6.dp),
                color = MizuColors.Muted, fontSize = 13.sp, fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
            Box(contentAlignment = Alignment.Center) {
                ThemedFill(
                    theme = theme,
                    buddy = buddy,
                    progress = log.waterProgress,
                    bumpKey = log.water.size,
                    splashStrength = (log.water.lastOrNull()?.ml ?: 250) / 250f,
                    modifier = Modifier.widthIn(max = 300.dp).fillMaxWidth(0.82f)
                )
                FloatingGain(key = log.water.size, text = log.water.lastOrNull()?.let { "+${formatMl(it.hydrationMl)} ml" })
            }
            WaterMeter(log, living)
        }
    }
}

/** A new badge's day: Mizu is celebrating it, like the Living icon. */
@Composable
private fun BadgeDay(badge: String) {
    val name = badgeDef(badge)?.name ?: badge
    GlassSurface(color = MizuColors.AmberSoft, border = BorderStroke(1.5.dp, MizuColors.AmberLine)) {
        Row(
            Modifier.fillMaxWidth().padding(Space.m).semantics(mergeDescendants = true) {},
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Space.m)
        ) {
            LivingImage(LivingState.CELEBRATE, Modifier.size(56.dp))
            Text(
                stringResource(R.string.living_badge_title, name), modifier = Modifier.weight(1f),
                color = MizuColors.AmberText, fontSize = 16.sp, fontWeight = FontWeight.Bold, lineHeight = 21.sp
            )
        }
    }
}

@Composable
private fun WaterMeter(log: DayLog, living: LivingState) {
    val percent = (log.waterProgress * 100).toInt()
    val gold = log.isDone
    val label = stringResource(R.string.home_progress_label, log.amountText().text(), percent)
    val fill by animateFloatAsState(
        log.waterProgress.coerceIn(0f, 1f), tween(900, easing = FastOutSlowInEasing), label = "meter"
    )
    val colors = if (gold) listOf(MizuColors.Amber, MizuColors.Amber) else listOf(MizuColors.Accent2, MizuColors.Accent)
    val track = MizuColors.Track
    Column(
        Modifier
            .fillMaxWidth()
            .clearAndSetSemantics { contentDescription = label },
        verticalArrangement = Arrangement.spacedBy(Space.s)
    ) {
        Row(verticalAlignment = Alignment.Bottom) {
            // The Living icon's picture, so the app and the launcher icon tell the same story.
            LivingImage(living, Modifier.padding(end = Space.m).size(56.dp))
            RollingNumber(log.shownMl, MizuColors.Text, 34.sp)
            Text(
                " ml", color = MizuColors.Text, fontSize = 16.sp, fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(bottom = 6.dp)
            )
            Spacer(Modifier.weight(1f))
            Text(
                if (gold) "⭐ $percent%" else "$percent%",
                modifier = Modifier
                    .padding(bottom = 4.dp)
                    .clip(MizuShapes.Pill)
                    .background(if (gold) MizuColors.AmberSoft else MizuColors.Card)
                    .padding(horizontal = Space.m, vertical = 6.dp),
                color = if (gold) MizuColors.AmberText else MizuColors.Link,
                fontSize = 15.sp, fontWeight = FontWeight.ExtraBold
            )
        }
        Box(
            Modifier
                .fillMaxWidth()
                .height(14.dp)
                .drawWithCache {
                    val brush = Brush.horizontalGradient(colors)
                    val corner = CornerRadius(size.height / 2)
                    onDrawBehind {
                        drawRoundRect(track, cornerRadius = corner)
                        if (fill > 0f) drawRoundRect(
                            brush, size = Size(maxOf(size.width * fill, size.height), size.height), cornerRadius = corner
                        )
                    }
                }
        )
        Text(
            stringResource(R.string.home_of_goal, formatMl(log.waterGoalMl)),
            color = MizuColors.Muted, fontSize = 13.sp, fontWeight = FontWeight.Bold
        )
    }
}

/**
 * Mizu's face for the current mood, and what Mizu says. It's worked out again after every change
 * and whenever the app comes back to the screen. A comeback shows its moment once.
 */
@Composable
private fun MoodRow(data: AppData, onComebackSeen: () -> Unit, onSecret: () -> Unit = {}) {
    val state by LocalLifecycleOwner.current.lifecycle.currentStateAsState()
    val mood = remember(data, state) { moodFor(data, ZonedDateTime.now()) }
    val comeback = data.pendingComeback
    val haptics = rememberHaptics()
    if (comeback) {
        LaunchedEffect(Unit) {
            haptics.confirm()
            delay(3500)
            onComebackSeen()
        }
    }
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.s)) {
        SpeechBubble(
            if (comeback) stringResource(R.string.mood_comeback) else mood.line().text(),
            Modifier.weight(1f)
        )
        // Mizu's Secret: ten quick taps on Mizu. No hint, no label: it's a secret.
        val taps = remember { mutableListOf<Long>() }
        val found by rememberUpdatedState(data.secretFound)
        val secret by rememberUpdatedState(onSecret)
        MoodAvatar(
            mood,
            Modifier.size(92.dp).pointerInput(Unit) {
                detectTapGestures {
                    if (found) return@detectTapGestures
                    val now = secretTaps(taps, System.currentTimeMillis())
                    taps.clear()
                    taps.addAll(now)
                    if (now.size >= SECRET_TAPS) {
                        taps.clear()
                        secret()
                    }
                }
            },
            comeback = comeback
        )
    }
}

@Composable
private fun SectionHeader(title: String, subtitle: String? = null, action: (@Composable () -> Unit)? = null) {
    Row(
        Modifier.fillMaxWidth().padding(top = Space.s),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Space.m)
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                title, modifier = Modifier.semantics { heading() }, color = MizuColors.Text, fontSize = 21.sp,
                lineHeight = 26.sp, fontFamily = HeadingFont, fontWeight = FontWeight.SemiBold
            )
            if (subtitle != null) Text(
                subtitle, modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                color = MizuColors.Muted, fontSize = 14.sp, lineHeight = 19.sp
            )
        }
        action?.invoke()
    }
}

/** Points at the character on its right. */
@Composable
internal fun SpeechBubble(text: String, modifier: Modifier = Modifier) {
    val color = MizuColors.Card
    val edge = MizuColors.Line
    Text(
        text,
        modifier = modifier
            .drawBehind {
                val corner = CornerRadius(18.dp.toPx())
                val tail = 11.dp.toPx()
                val right = size.width - tail
                val middle = size.height * 0.5f
                val bubble = Path().apply {
                    addRoundRect(
                        RoundRect(0f, 0f, right, size.height, corner)
                    )
                }
                val pointer = Path().apply {
                    moveTo(right - 1f, middle - tail * 0.8f)
                    quadraticTo(right + tail * 0.4f, middle, size.width, middle + tail * 0.2f)
                    quadraticTo(right + tail * 0.4f, middle + tail * 0.7f, right - 1f, middle + tail * 0.8f)
                    close()
                }
                val shape = Path.combine(PathOperation.Union, bubble, pointer)
                drawPath(shape, color)
                drawPath(shape, edge, style = Stroke(1.2.dp.toPx()))
            }
            .padding(start = 14.dp, top = 10.dp, end = 25.dp, bottom = 10.dp)
            .semantics { liveRegion = LiveRegionMode.Polite },
        color = MizuColors.Text, fontSize = 15.sp, lineHeight = 20.sp, fontWeight = FontWeight.ExtraBold
    )
}

/** "+250 ml" that floats up and fades each time a drink is added. */
@Composable
private fun FloatingGain(key: Int, text: String?) {
    val firstKey = remember { key }
    if (text == null || key <= firstKey) return
    val rise = remember(key) { Animatable(0f) }
    LaunchedEffect(key) { rise.animateTo(1f, tween(1100)) }
    Text(
        text,
        modifier = Modifier
            .clearAndSetSemantics {}
            .graphicsLayer {
                translationY = -70.dp.toPx() * rise.value
                alpha = 1f - rise.value
            },
        color = MizuColors.Link, fontWeight = FontWeight.SemiBold, fontSize = 24.sp, fontFamily = HeadingFont
    )
}

// ---------------------------------------------------------------------------
// Cards
// ---------------------------------------------------------------------------

@Composable
private fun GoalAchieved(log: DayLog) {
    val pop = remember { Animatable(0.8f) }
    LaunchedEffect(Unit) { pop.animateTo(1f, spring(dampingRatio = 0.4f, stiffness = 260f)) }
    GlassSurface(
        modifier = Modifier.graphicsLayer {
            scaleX = pop.value
            scaleY = pop.value
        },
        color = MizuColors.AmberSoft,
        border = BorderStroke(1.5.dp, MizuColors.Amber)
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = Space.l, vertical = Space.m)
                .semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                stringResource(R.string.goal_achieved), color = MizuColors.AmberText, fontSize = 21.sp,
                fontFamily = HeadingFont, fontWeight = FontWeight.SemiBold
            )
            Text(
                log.amountText().text(), color = MizuColors.Text, fontSize = 16.sp,
                fontWeight = FontWeight.Bold, textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun TooMuchWater() {
    MizuCard(border = MizuColors.Accent) {
        Text(
            stringResource(R.string.home_plenty_title), color = MizuColors.Text, fontSize = 17.sp,
            fontFamily = HeadingFont, fontWeight = FontWeight.SemiBold
        )
        Text(
            stringResource(R.string.home_plenty_text, WaterLimits.WARN_PERCENT / 100),
            color = MizuColors.Muted, fontSize = 15.sp
        )
    }
}

@Composable
private fun StreakCard(streak: Streak, week: List<WeekDay>, buddy: Buddy, onClick: () -> Unit) {
    GlassSurface(onClick = onClick) {
        Column(
            Modifier.fillMaxWidth().padding(Space.l),
            verticalArrangement = Arrangement.spacedBy(Space.m)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Space.m)
            ) {
                CharacterCanvas(
                    buddy, 1f, Modifier.height(66.dp), mood = if (streak.doneToday) Mood.HAPPY else Mood.NORMAL
                )
                Column(Modifier.weight(1f)) {
                    Text(
                        streak.message().text(), color = MizuColors.Text, fontSize = 17.sp, lineHeight = 22.sp,
                        fontFamily = HeadingFont, fontWeight = FontWeight.SemiBold
                    )
                    if (streak.needsToday) {
                        Text(
                            streak.hint.text(), color = MizuColors.AmberText, fontSize = 13.sp, lineHeight = 18.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                StreakFlame(streak, Modifier.height(36.dp))
            }
            WeekDrops(week)
        }
    }
}

/** A still picture of the island as it is now. Tapping it opens the Island tab. */
@Composable
private fun IslandPreview(data: AppData, onOpen: () -> Unit) {
    val (view, _) = rememberIsland(data)
    val label = stringResource(R.string.island_preview_open)
    GlassSurface(onClick = onOpen, modifier = Modifier.semantics { onClick(label) { onOpen(); true } }) {
        Column(Modifier.fillMaxWidth().padding(Space.m), verticalArrangement = Arrangement.spacedBy(Space.s)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    data.islandName().text(), modifier = Modifier.weight(1f), color = MizuColors.Text, fontSize = 18.sp,
                    fontFamily = HeadingFont, fontWeight = FontWeight.SemiBold
                )
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = MizuColors.Muted)
            }
            IslandPicture(view, data.islandStage(), Modifier.fillMaxWidth().aspectRatio(1.6f).clip(MizuShapes.Control))
            Text(statusText(view), color = MizuColors.Muted, fontSize = 14.sp, lineHeight = 19.sp)
        }
    }
}

/** Whether this launcher can add a widget from inside the app. */
@Composable
private fun canPinWidget(): Boolean {
    val context = LocalContext.current
    return remember { runCatching { AppWidgetManager.getInstance(context).isRequestPinAppWidgetSupported }.getOrDefault(false) }
}

/** Shown once: "Add Mizu to your home screen". Either button hides it for good. */
@Composable
private fun WidgetPrompt(onSeen: () -> Unit) {
    val context = LocalContext.current
    MizuCard {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.m)) {
            MizuLogo(Modifier.size(52.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    stringResource(R.string.widget_prompt_title), color = MizuColors.Text, fontSize = 17.sp,
                    fontFamily = HeadingFont, fontWeight = FontWeight.SemiBold
                )
                Text(stringResource(R.string.widget_prompt_text), color = MizuColors.Muted, fontSize = 14.sp, lineHeight = 19.sp)
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            TextButton(onClick = onSeen) { Text(stringResource(R.string.not_now), color = MizuColors.Muted) }
            TextButton(onClick = {
                runCatching {
                    AppWidgetManager.getInstance(context)
                        .requestPinAppWidget(ComponentName(context, WideWidgetReceiver::class.java), null, null)
                }
                onSeen()
            }) {
                Text(stringResource(R.string.widget_prompt_add), color = MizuColors.Link, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun FoodMenuButton(onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        modifier = Modifier.heightIn(min = 44.dp),
        shape = MizuShapes.Pill,
        color = MizuColors.Button,
        contentColor = MizuColors.OnButton
    ) {
        Box(Modifier.padding(horizontal = Space.l, vertical = Space.s), contentAlignment = Alignment.Center) {
            Text(stringResource(R.string.food_menu), fontSize = 15.sp, fontWeight = FontWeight.Bold, maxLines = 1)
        }
    }
}

/** Calories and protein so far (never in kid mode), then a tile for each meal. */
@Composable
private fun MealsCard(log: DayLog, kid: Boolean, onOpen: (MealType) -> Unit, onAll: () -> Unit) {
    val now = remember { mealTypeAt(LocalTime.now().hour) }
    MizuCard {
        if (!kid) {
            Text(
                stringResource(R.string.home_kcal_line, formatMl(log.kcal), formatMl(log.kcalGoal), log.proteinG),
                color = MizuColors.Text, fontSize = 15.sp, fontWeight = FontWeight.Bold
            )
            ProgressBar(log.kcal / log.kcalGoal.toFloat().coerceAtLeast(1f), MizuColors.Amber)
        } else {
            val logged = MealType.entries.count { type -> log.meals.any { it.type == type } }
            Text(
                stringResource(R.string.home_meals_count, logged, MealType.entries.size),
                color = MizuColors.Muted, fontSize = 15.sp, fontWeight = FontWeight.Bold
            )
        }
        MealType.entries.chunked(2).forEach { pair ->
            Row(Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(Space.m)) {
                pair.forEach { type ->
                    MealTile(
                        type, log.meals.filter { it.type == type }, kid, suggested = type == now,
                        modifier = Modifier.weight(1f).fillMaxHeight(), onClick = { onOpen(type) }
                    )
                }
            }
        }
        TextButton(onClick = onAll, modifier = Modifier.align(Alignment.End)) {
            Text(
                stringResource(R.string.home_meals_all), color = MizuColors.Link, fontSize = 14.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun MealTile(
    type: MealType,
    entries: List<MealEntry>,
    kid: Boolean,
    suggested: Boolean,
    modifier: Modifier,
    onClick: () -> Unit
) {
    val filled = entries.isNotEmpty()
    Surface(
        onClick = onClick,
        modifier = modifier.heightIn(min = 76.dp),
        shape = MizuShapes.Control,
        color = if (filled) MizuColors.AmberSoft else MizuColors.Inset,
        border = BorderStroke(
            if (suggested && !filled) 2.dp else 1.dp,
            when {
                filled -> MizuColors.AmberLine
                suggested -> MizuColors.Accent
                else -> MizuColors.Line
            }
        )
    ) {
        Column(Modifier.padding(Space.m), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                "${type.emoji} ${stringResource(type.nameRes)}", color = MizuColors.Text, fontSize = 16.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                when {
                    !filled -> stringResource(R.string.meals_tap_to_log)
                    kid -> entries.joinToString { it.name }.take(40)
                    entries.size == 1 -> stringResource(R.string.meals_items_one, formatMl(entries.sumOf { it.kcal }))
                    else -> stringResource(R.string.meals_items_many, entries.size, formatMl(entries.sumOf { it.kcal }))
                },
                color = if (filled) MizuColors.AmberText else MizuColors.Muted,
                fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 2
            )
        }
    }
}
