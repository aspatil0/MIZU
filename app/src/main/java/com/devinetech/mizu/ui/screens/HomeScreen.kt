package com.devinetech.mizu.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.devinetech.mizu.R
import com.devinetech.mizu.data.AppData
import com.devinetech.mizu.data.Buddies
import com.devinetech.mizu.data.Buddy
import com.devinetech.mizu.data.DayLog
import com.devinetech.mizu.data.Drink
import com.devinetech.mizu.data.FillTheme
import com.devinetech.mizu.data.MealType
import com.devinetech.mizu.data.Streak
import com.devinetech.mizu.data.WaterLimits
import com.devinetech.mizu.data.WeekDay
import com.devinetech.mizu.data.activeTheme
import com.devinetech.mizu.data.amountText
import com.devinetech.mizu.data.encouragement
import com.devinetech.mizu.data.formatMl
import com.devinetech.mizu.data.isDone
import com.devinetech.mizu.data.isGuest
import com.devinetech.mizu.data.isOverWarning
import com.devinetech.mizu.data.message
import com.devinetech.mizu.data.shownMl
import com.devinetech.mizu.data.speech
import com.devinetech.mizu.data.streak
import com.devinetech.mizu.data.today
import com.devinetech.mizu.data.updates
import com.devinetech.mizu.data.waterProgress
import com.devinetech.mizu.data.week
import com.devinetech.mizu.ui.characters.CharacterCanvas
import com.devinetech.mizu.ui.characters.Mood
import com.devinetech.mizu.ui.components.Drop
import com.devinetech.mizu.ui.components.FactCard
import com.devinetech.mizu.ui.components.GlassSurface
import com.devinetech.mizu.ui.components.MizuCard
import com.devinetech.mizu.ui.components.QuickAddCard
import com.devinetech.mizu.ui.components.RollingNumber
import com.devinetech.mizu.ui.components.RoundIconButton
import com.devinetech.mizu.ui.components.StreakFlame
import com.devinetech.mizu.ui.components.WeekDrops
import com.devinetech.mizu.ui.components.text
import com.devinetech.mizu.ui.fill.ThemedFill
import com.devinetech.mizu.ui.theme.HeadingFont
import com.devinetech.mizu.ui.theme.MizuColors
import com.devinetech.mizu.ui.theme.MizuShapes
import com.devinetech.mizu.ui.theme.Space

class HomeActions(
    val onMenu: () -> Unit = {},
    val onBell: () -> Unit = {},
    val onMeals: () -> Unit = {},
    val onGoals: () -> Unit = {},
    val onAdd: (Drink, Int) -> Unit = { _, _ -> },
    val onUndo: () -> Unit = {}
)

@Composable
fun HomeScreen(data: AppData, log: DayLog, actions: HomeActions) {
    val profile = data.profile ?: return
    val buddy = Buddies.byId(log.characterId)
    val streak = data.streak()
    var drinkIndex by rememberSaveable { mutableIntStateOf(0) }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = Space.screen),
        verticalArrangement = Arrangement.spacedBy(Space.l)
    ) {
        Row(
            Modifier.padding(top = Space.m),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Space.m)
        ) {
            RoundIconButton(Icons.Filled.Menu, stringResource(R.string.home_menu), actions.onMenu)
            if (data.isGuest) GuestChip()
            Spacer(Modifier.weight(1f))
            StreakChip(streak)
            val waiting = data.updates().count { it.needsAction }
            RoundIconButton(
                Icons.Filled.Notifications,
                if (waiting > 0) stringResource(R.string.home_updates_waiting, waiting)
                else stringResource(R.string.home_updates),
                actions.onBell,
                dot = waiting > 0
            )
        }

        Hero(profile.name, log, buddy, data.activeTheme)
        if (log.isDone) GoalAchieved(log)
        if (log.isOverWarning) TooMuchWater()
        ProgressRow(log, buddy)
        QuickAddCard(log, drinkIndex, { drinkIndex = it }, actions.onAdd, actions.onUndo)
        StreakCard(streak, data.week(), buddy, actions.onGoals)
        MealsCard(log, actions.onMeals)
        FactCard(data.today().toEpochDay())
        Spacer(Modifier.height(Space.s))
    }
}

@Composable
private fun StreakChip(streak: Streak) {
    val label = stringResource(R.string.home_streak_label, streak.days, streak.hint.text())
    Row(
        Modifier
            .clip(MizuShapes.Pill)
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
// Greeting and character
// ---------------------------------------------------------------------------

@Composable
private fun Hero(name: String, log: DayLog, buddy: Buddy, theme: FillTheme) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Space.s)) {
            Row(
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(Space.xs)
            ) {
                Text(
                    stringResource(R.string.home_hi, name),
                    modifier = Modifier.weight(1f, fill = false).semantics { heading() },
                    color = MizuColors.Text, fontSize = 32.sp, lineHeight = 36.sp,
                    fontFamily = HeadingFont, fontWeight = FontWeight.SemiBold
                )
                Drop(filled = true, Modifier.size(width = 15.dp, height = 19.dp))
            }
            Text(
                stringResource(R.string.home_subtitle),
                color = MizuColors.Muted, fontSize = 16.sp, lineHeight = 22.sp
            )
            SpeechBubble(log.speech().text(), Modifier.padding(top = Space.s))
        }
        Column(
            Modifier.weight(1.05f),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Space.xs)
        ) {
            Box(contentAlignment = Alignment.Center) {
                ThemedFill(
                    theme = theme,
                    buddy = buddy,
                    progress = log.waterProgress,
                    bumpKey = log.water.size,
                    splashStrength = (log.water.lastOrNull()?.ml ?: 250) / 250f,
                    modifier = Modifier.fillMaxWidth().padding(Space.s)
                )
                FloatingGain(key = log.water.size, text = log.water.lastOrNull()?.let { "+${formatMl(it.hydrationMl)} ml" })
            }
            // Other themes still collect the day's buddy, so keep its name in sight.
            Text(
                if (theme == FillTheme.BUDDY) "${buddy.name} · ${buddy.vibe}"
                else stringResource(R.string.home_collecting, buddy.name),
                color = MizuColors.Muted, fontSize = 13.sp, fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
        }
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

/** The two cards sit side by side, or stack if there isn't room for their text. */
@Composable
private fun ProgressRow(log: DayLog, buddy: Buddy) {
    BoxWithConstraints {
        if (maxWidth / LocalDensity.current.fontScale >= 310.dp) {
            Row(
                Modifier.height(IntrinsicSize.Max),
                horizontalArrangement = Arrangement.spacedBy(Space.m)
            ) {
                ProgressCard(log, Modifier.weight(1.4f).fillMaxHeight())
                EncouragementCard(log, buddy, Modifier.weight(1f).fillMaxHeight())
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(Space.l)) {
                ProgressCard(log, Modifier)
                EncouragementCard(log, buddy, Modifier)
            }
        }
    }
}

@Composable
private fun ProgressCard(log: DayLog, modifier: Modifier) {
    val percent = (log.waterProgress * 100).toInt()
    val sweep by animateFloatAsState(
        log.waterProgress, tween(900, easing = FastOutSlowInEasing), label = "ring"
    )
    val gold = log.isDone
    val label = stringResource(R.string.home_progress_label, log.amountText().text(), percent)
    GlassSurface(modifier) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(Space.m)
                .clearAndSetSemantics { contentDescription = label },
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Space.m)
        ) {
            Text(
                stringResource(R.string.home_progress), color = MizuColors.Text, fontSize = 17.sp,
                fontFamily = HeadingFont, fontWeight = FontWeight.SemiBold
            )
            Box(
                Modifier.widthIn(max = 220.dp).fillMaxWidth().aspectRatio(1f),
                contentAlignment = Alignment.Center
            ) {
                val ring = Brush.verticalGradient(
                    if (gold) listOf(MizuColors.Amber, MizuColors.Amber)
                    else listOf(MizuColors.Accent2, MizuColors.Accent)
                )
                val track = MizuColors.Track
                Canvas(Modifier.fillMaxSize()) {
                    val stroke = size.width * 0.095f
                    val arc = Size(size.width - stroke, size.height - stroke)
                    val at = Offset(stroke / 2, stroke / 2)
                    drawArc(track, 0f, 360f, false, at, arc, style = Stroke(stroke))
                    if (sweep > 0f) drawArc(
                        ring, -90f, 360f * sweep, false, at, arc, style = Stroke(stroke, cap = StrokeCap.Round)
                    )
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Row(verticalAlignment = Alignment.Bottom) {
                        RollingNumber(log.shownMl, MizuColors.Text, 27.sp)
                        Text(
                            " ml", color = MizuColors.Text, fontSize = 14.sp, fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(bottom = 4.dp)
                        )
                    }
                    Text(
                        stringResource(R.string.home_of_goal, formatMl(log.waterGoalMl)),
                        color = MizuColors.Muted, fontSize = 12.sp, fontWeight = FontWeight.Bold
                    )
                }
            }
            Text(
                if (gold) stringResource(R.string.home_goal_star) else stringResource(R.string.home_percent, percent),
                modifier = Modifier
                    .clip(MizuShapes.Pill)
                    .background(if (gold) MizuColors.AmberSoft else MizuColors.CardHi)
                    .padding(horizontal = Space.m, vertical = 6.dp),
                color = if (gold) MizuColors.AmberText else MizuColors.Link,
                fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun EncouragementCard(log: DayLog, buddy: Buddy, modifier: Modifier) {
    val words = log.encouragement()
    GlassSurface(modifier, color = MizuColors.CardHi) {
        Column(
            Modifier
                .align(Alignment.Center)
                .fillMaxWidth()
                .padding(Space.m)
                .semantics(mergeDescendants = true) {},
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Space.s)
        ) {
            CharacterCanvas(buddy, 1f, Modifier.height(104.dp), mood = Mood.HAPPY)
            Text(
                words.title.text(), color = MizuColors.Text, fontSize = 20.sp, fontFamily = HeadingFont,
                fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center
            )
            Text(
                words.text.text(), color = MizuColors.Muted, fontSize = 14.sp, lineHeight = 19.sp,
                textAlign = TextAlign.Center
            )
        }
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

@Composable
private fun MealsCard(log: DayLog, onClick: () -> Unit) {
    val logged = MealType.entries.filter { type -> log.meals.any { it.type == type } }
    GlassSurface(onClick = onClick) {
        Row(
            Modifier.fillMaxWidth().padding(Space.l),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Space.m)
        ) {
            // A tiny bento box: one part for each meal.
            Column(
                Modifier
                    .clip(MizuShapes.Control)
                    .background(MizuColors.Wood)
                    .border(2.5.dp, MizuColors.WoodEdge, MizuShapes.Control)
                    .padding(7.dp),
                verticalArrangement = Arrangement.spacedBy(Space.xs)
            ) {
                MealType.entries.chunked(2).forEach { pair ->
                    Row(horizontalArrangement = Arrangement.spacedBy(Space.xs)) {
                        pair.forEach { type ->
                            Box(
                                Modifier
                                    .size(width = 22.dp, height = 17.dp)
                                    .clip(MizuShapes.Small)
                                    .background(if (type in logged) MizuColors.Amber else MizuColors.WoodEmpty)
                            )
                        }
                    }
                }
            }
            Column(Modifier.weight(1f)) {
                Text(
                    stringResource(R.string.home_meals), color = MizuColors.Text, fontSize = 18.sp,
                    fontFamily = HeadingFont, fontWeight = FontWeight.SemiBold
                )
                Text(
                    if (logged.isEmpty()) stringResource(R.string.home_meals_empty)
                    else stringResource(R.string.home_meals_count, logged.size, MealType.entries.size),
                    color = MizuColors.Muted, fontSize = 14.sp
                )
            }
            Icon(
                Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null, tint = MizuColors.Muted
            )
        }
    }
}
