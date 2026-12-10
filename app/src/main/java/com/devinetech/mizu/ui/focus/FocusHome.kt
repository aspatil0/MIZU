package com.devinetech.mizu.ui.focus

import com.devinetech.mizu.ui.mori.MoriPreviewCard
import androidx.compose.animation.core.FastOutSlowInEasing
import com.devinetech.mizu.data.dropState
import com.devinetech.mizu.data.coinState
import kotlin.math.sin
import kotlin.math.PI
import com.devinetech.mizu.data.dropToCelebrate
import com.devinetech.mizu.data.badgesWaiting
import com.devinetech.mizu.ui.mori.CoinChip
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import com.devinetech.mizu.ui.drops.LegendDrop

import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.animation.core.LinearEasing
import androidx.annotation.DrawableRes
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.currentStateAsState
import com.devinetech.mizu.R
import com.devinetech.mizu.data.AppData
import com.devinetech.mizu.data.DayLog
import com.devinetech.mizu.data.HydrationFacts
import com.devinetech.mizu.data.SourcedFact
import com.devinetech.mizu.data.MealType
import com.devinetech.mizu.data.Targets
import com.devinetech.mizu.data.WaterLimits
import com.devinetech.mizu.data.badgeDef
import com.devinetech.mizu.data.celebratingBadge
import com.devinetech.mizu.data.crew
import com.devinetech.mizu.data.dailyTotals
import com.devinetech.mizu.data.drinkById
import com.devinetech.mizu.data.formatMl
import com.devinetech.mizu.data.greetingFor
import com.devinetech.mizu.data.hydrationMl
import com.devinetech.mizu.data.insight
import com.devinetech.mizu.data.isDone
import com.devinetech.mizu.data.isGuest
import com.devinetech.mizu.data.isKid
import com.devinetech.mizu.data.isOverWarning
import com.devinetech.mizu.data.kcal
import com.devinetech.mizu.data.proteinG
import com.devinetech.mizu.data.streak
import com.devinetech.mizu.data.styleToTry
import com.devinetech.mizu.data.timeLabel
import com.devinetech.mizu.data.today
import com.devinetech.mizu.data.undosLeft
import com.devinetech.mizu.data.updates
import com.devinetech.mizu.data.waterProgress
import com.devinetech.mizu.ui.components.MizuCard
import com.devinetech.mizu.ui.components.StyleNote
import com.devinetech.mizu.ui.components.rememberHaptics
import com.devinetech.mizu.ui.components.softShadow
import com.devinetech.mizu.ui.components.text
import com.devinetech.mizu.ui.screens.GuestChip
import com.devinetech.mizu.ui.screens.HomeActions
import com.devinetech.mizu.ui.theme.FocusAccents
import com.devinetech.mizu.ui.theme.MizuColors
import com.devinetech.mizu.ui.theme.MizuShapes
import com.devinetech.mizu.ui.theme.focusNumber
import java.time.Instant
import java.time.ZonedDateTime
import java.time.format.TextStyle
import java.util.Locale

/*
 * Pro's Today ("Calm Pro"): a quiet greeting, a two-tone headline, then the day's water in big
 * thin numbers beside the crystal avatar filling up (swipe across for meals). Below, two glass
 * cards: this week's bars and today's drinks. "Log water" is pinned at the bottom, with a stepper
 * for the amount; holding it opens the amount sheet.
 */

/** The stepper's range and step, in ml. */
private const val STEP_ML = 50
private const val MIN_ML = 50
private const val MAX_ML = 1000

@Composable
fun FocusHome(data: AppData, log: DayLog, actions: HomeActions) {
    val profile = data.profile ?: return
    // Worked out again when the app comes back to the screen, so the pace and coach line stay current.
    val screen by LocalLifecycleOwner.current.lifecycle.currentStateAsState()
    val now = remember(data, screen) { ZonedDateTime.now().with(data.today()) }
    val pager = rememberPagerState { 2 }
    var amount by rememberSaveable { mutableIntStateOf(250) }
    val haptics = rememberHaptics()
    val water = remember { drinkById("water") }

    // Coins: the chip shows them once the celebrations are over, and a coin flies to it from the drop.
    val balance = remember(data) { data.coinState().balance }
    val calm = data.pendingReveals.isEmpty() && data.dropToCelebrate() == null && !data.badgesWaiting
    var shownCoins by remember { mutableIntStateOf(balance) }
    val flight = remember { Animatable(1f) }
    val still = rememberReduceMotion()
    var rootAt by remember { mutableStateOf(Offset.Zero) }
    var dropAt by remember { mutableStateOf(Offset.Zero) }
    var chipAt by remember { mutableStateOf(Offset.Zero) }
    LaunchedEffect(balance, calm) {
        if (!calm) return@LaunchedEffect
        if (balance > shownCoins && !still && dropAt != Offset.Zero) {
            flight.snapTo(0f)
            flight.animateTo(1f, tween(850, easing = FastOutSlowInEasing))
        }
        shownCoins = balance
    }

    Box(Modifier.fillMaxSize().onGloballyPositioned { rootAt = it.positionInRoot() }) {
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 96.dp), // room for the pinned button
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            Header(data, profile.name, now, actions, shownCoins, Modifier.onGloballyPositioned {
                chipAt = it.positionInRoot() + Offset(it.size.width / 2f, it.size.height / 2f)
            })
            data.styleToTry()?.let { s -> StyleNote(s, { actions.onTryStyle(s) }, { actions.onStyleNoteClosed(s) }) }
            Headline(meals = pager.currentPage == 1)
            HorizontalPager(state = pager, modifier = Modifier.fillMaxWidth()) { page ->
                if (page == 0) WaterHero(
                    data, log, amount, { amount = it }, actions.onUndo, actions.onDropHeroShown,
                    Modifier.onGloballyPositioned { dropAt = it.positionInRoot() + Offset(it.size.width / 2f, it.size.height * 0.55f) }
                )
                else MealsHero(log, profile.isKid, Targets.proteinG(profile), actions.onMeals)
            }
            PageDots(pager.currentPage)
            data.celebratingBadge(System.currentTimeMillis())?.let { BadgeToday(it) }
            if (log.isOverWarning) Notice(
                stringResource(R.string.home_plenty_title),
                stringResource(R.string.home_plenty_text, WaterLimits.WARN_PERCENT / 100)
            )
            // The forest, small: tap it to open Mori.
            MoriPreviewCard(data, actions.onMori, Modifier.calmEnter(0))
            // One quiet card: a short, sourced fact about water, the same for everyone today.
            FactCard(HydrationFacts.forDate(data.today()), Modifier.calmEnter(1))
            CoachLine(data.insight(now).text())
        }
        LogWaterButton(
            amount,
            onLog = {
                haptics.confirm()
                actions.onAdd(water, amount)
            },
            onLong = {
                haptics.tick()
                actions.onCustomAdd()
            },
            modifier = Modifier.align(Alignment.BottomCenter).padding(horizontal = 20.dp, vertical = 12.dp)
        )
        // The coin's flight, from the drop up to the chip, in a gentle arc. Read while drawing.
        androidx.compose.foundation.layout.Spacer(
            Modifier.fillMaxSize().drawBehind {
                val p = flight.value
                if (p >= 1f || dropAt == Offset.Zero || chipAt == Offset.Zero) return@drawBehind
                val from = dropAt - rootAt
                val to = chipAt - rootAt
                val at = from + (to - from) * p - Offset(0f, 80.dp.toPx() * sin(p * PI.toFloat()))
                val r = 9.dp.toPx() * (1f - 0.3f * p)
                drawCircle(Color(0x66FFD35C), r * 2f, at)
                drawCircle(Color(0xFFE2A93B), r, at)
                drawCircle(Color(0xFFFFE08A), r * 0.62f, at)
            }
        )
    }
}

/** A plain line icon you can tap (44 dp), with an optional dot for something waiting. No circle. */
@Composable
fun LineIconButton(@DrawableRes icon: Int, label: String, onClick: () -> Unit, dot: Boolean = false) {
    Box(
        Modifier
            .size(44.dp)
            .clip(CircleShape)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center
    ) {
        Icon(painterResource(icon), contentDescription = null, tint = MizuColors.Text, modifier = Modifier.size(24.dp))
        if (dot) Box(
            Modifier.align(Alignment.TopEnd).padding(top = 9.dp, end = 9.dp).size(7.dp)
                .clip(CircleShape).background(MizuColors.Accent)
        )
    }
}

/** The streak as a small glass chip: "8 day streak". Opens the streak calendar. */
@Composable
fun StreakChip(days: Int, label: String, onClick: (() -> Unit)? = null) {
    val open = stringResource(R.string.cal_open)
    Row(
        Modifier
            .clip(MizuShapes.Pill)
            .then(if (onClick != null) Modifier.clickable(onClickLabel = open, role = Role.Button, onClick = onClick) else Modifier)
            .background(MizuColors.Card)
            .padding(horizontal = 12.dp, vertical = 7.dp)
            .clearAndSetSemantics { contentDescription = label },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(painterResource(R.drawable.sym_flame), null, tint = MizuColors.Muted, modifier = Modifier.size(15.dp))
        Text(stringResource(R.string.calm_streak_chip, days), color = MizuColors.Text, fontSize = 13.sp, maxLines = 1)
    }
}

@Composable
private fun Header(data: AppData, name: String, now: ZonedDateTime, actions: HomeActions, coins: Int, coinModifier: Modifier = Modifier) {
    val streak = data.streak()
    Row(
        Modifier.fillMaxWidth().padding(top = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        // Tight gaps: the greeting shares the row with the coins, the streak and the bell.
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                greetingFor(now.hour, name).text(), modifier = Modifier.semantics { heading() },
                color = MizuColors.Muted, fontSize = 15.sp, maxLines = 2, overflow = TextOverflow.Ellipsis
            )
            if (data.isGuest) GuestChip()
        }
        CoinChip(coins, coinModifier, onClick = actions.onCoins, compact = true)
        StreakChip(streak.days, stringResource(R.string.focus_streak_label, streak.days), actions.onStreak)
        val waiting = data.updates().count { it.needsAction }
        LineIconButton(
            R.drawable.sym_bell,
            if (waiting > 0) stringResource(R.string.home_updates_waiting, waiting) else stringResource(R.string.home_updates),
            actions.onBell, dot = waiting > 0
        )
    }
}

/** "You drank / water today" (or "You logged / meals today"): thin and secondary, then regular and primary. */
@Composable
private fun Headline(meals: Boolean) {
    val first = stringResource(if (meals) R.string.calm_logged else R.string.calm_drank)
    val second = stringResource(if (meals) R.string.calm_meals_today else R.string.calm_water_today)
    val muted = MizuColors.Muted
    val text = MizuColors.Text
    Text(
        buildAnnotatedString {
            withStyle(SpanStyle(color = muted, fontWeight = FontWeight.Light)) { append(first) }
            append("\n")
            withStyle(SpanStyle(color = text, fontWeight = FontWeight.Normal)) { append(second) }
        },
        fontSize = 30.sp, lineHeight = 36.sp, modifier = Modifier.semantics { heading() }
    )
}

/**
 * The water: the big thin number, its goal and the amount stepper on the left; the crystal avatar
 * filling on the right, with a thin scale and the percentage. Reaching the goal turns the number
 * green and sends one slow ripple through the avatar.
 */
@Composable
private fun WaterHero(
    data: AppData, log: DayLog, amount: Int, onAmount: (Int) -> Unit, onUndo: () -> Unit, onHeroShown: () -> Unit = {},
    dropModifier: Modifier = Modifier
) {
    // Today's Drop Legend: the next one to unlock (or, after all 60, the active one), filling with the water.
    val drops = remember(data) { data.dropState() }
    val legend = drops.today
    val level = if (drops.filledToday) 1f else log.waterProgress
    val percent = (log.waterProgress * 100).toInt()
    // Ronin, the first legend everyone meets: on his first day, a slow push-in under a moonlit glow.
    val ronin = legend.id == "ronin"
    val heroNow = ronin && !data.drops.heroShown
    val heroStill = rememberReduceMotion()
    val push = remember { Animatable(if (heroNow && !heroStill) 0f else 1f) }
    LaunchedEffect(heroNow) {
        if (!heroNow) return@LaunchedEffect
        if (!heroStill) push.animateTo(1f, tween(2800, easing = FastOutSlowInEasing))
        onHeroShown()
    }
    val done = log.isDone
    val shown by animateIntAsState(log.hydrationMl, tween(CALM_MS + 50, easing = CalmEasing), label = "ml")
    val numberColor by animateColorAsState(if (done) MizuColors.Success else MizuColors.Text, tween(CALM_MS), label = "done")
    val still = rememberReduceMotion()
    val haptics = rememberHaptics()
    val ripple = remember { Animatable(1f) }
    var wasDone by remember { mutableStateOf(done) }
    LaunchedEffect(done) {
        if (done && !wasDone && !still) {
            haptics.tick()
            ripple.snapTo(0f)
            ripple.animateTo(1f, tween(1800, easing = LinearEasing))
        }
        wasDone = done
    }
    val accent = MizuColors.Accent
    Row(Modifier.fillMaxWidth().heightIn(min = 220.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(
            Modifier.weight(0.52f),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Column(Modifier.semantics(mergeDescendants = true) {}) {
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        formatMl(shown), color = numberColor, maxLines = 1,
                        style = focusNumber(56).copy(fontSize = calmNumberSize(56))
                    )
                    Text(" ml", color = MizuColors.Muted, fontSize = 14.sp, modifier = Modifier.padding(bottom = 10.dp))
                }
                Text(
                    if (done) stringResource(R.string.focus_goal_reached) else stringResource(R.string.calm_of_ml, formatMl(log.waterGoalMl)),
                    color = if (done) MizuColors.Success else MizuColors.Muted, fontSize = 15.sp
                )
            }
            Spacer(Modifier.height(12.dp))
            Stepper(amount, onAmount)
            UndoLink(log, onUndo)
        }
        Row(Modifier.weight(0.48f), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                LegendDrop(
                    legend, level,
                    description = stringResource(R.string.drop_today_desc, legend.name, legend.title, percent),
                    modifier = dropModifier
                        .fillMaxWidth()
                        // Ronin's moon: a soft pale glow behind the drop, brightest during his first-day moment.
                        .then(if (ronin) Modifier.drawBehind {
                            val glow = 0.35f + 0.65f * (1f - push.value)
                            // Kept inside the drop's own space, so the page never cuts the glow off.
                            val c = Offset(size.width * 0.6f, size.height * 0.3f)
                            val r = size.width * 0.4f
                            drawCircle(Brush.radialGradient(listOf(Color(0xFFEAF2FF).copy(alpha = 0.55f * glow), Color(0x00EAF2FF)), c, r), r, c)
                        } else Modifier)
                        // Offscreen, so the shine lands only on the avatar (SrcAtop), not around it.
                        .graphicsLayer {
                            compositingStrategy = CompositingStrategy.Offscreen
                            // The camera pushes in slowly from a little further back.
                            val s = 0.82f + 0.18f * push.value
                            scaleX = s
                            scaleY = s
                        }
                        .drawWithContent {
                            drawContent()
                            // At 100 %: one slow shine sweeps across the glass.
                            val r = ripple.value
                            if (r < 1f) {
                                val x = -size.width * 0.6f + r * size.width * 2.2f
                                drawRect(
                                    Brush.linearGradient(
                                        listOf(Color.Transparent, Color.White.copy(alpha = 0.6f), Color.Transparent),
                                        start = Offset(x, 0f), end = Offset(x + size.width * 0.45f, size.height)
                                    ),
                                    blendMode = BlendMode.SrcAtop
                                )
                            }
                        },
                    bumpKey = log.water.size,
                    grow = true
                )
                Text(
                    legend.name, color = MizuColors.Text, fontSize = 15.sp, maxLines = 1,
                    modifier = Modifier.clearAndSetSemantics {}
                )
                val next = drops.next
                if (drops.filledToday && next != null) {
                    // Full: tomorrow's legend waits as a dark teaser.
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.semantics(mergeDescendants = true) {}) {
                        LegendDrop(next, 0f, description = null, modifier = Modifier.width(18.dp), hidden = true, live = false, small = true)
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.drop_next_tomorrow), color = MizuColors.Muted, fontSize = 12.sp)
                    }
                } else Text(
                    "$percent %", style = focusNumber(20), color = MizuColors.Text,
                    modifier = Modifier.clearAndSetSemantics {}
                )
            }
            TickScale(log.waterProgress, Modifier.width(14.dp).height(150.dp))
        }
    }
}

/** A thin scale beside the avatar: a tick every quarter, and a short accent mark at the level. */
@Composable
private fun TickScale(progress: Float, modifier: Modifier) {
    val line = MizuColors.Muted
    val accent = MizuColors.Accent
    Box(
        modifier.clearAndSetSemantics {}.drawBehind {
            val stroke = 1.dp.toPx()
            for (q in 0..4) {
                val y = size.height * (1f - q / 4f)
                val w = if (q % 2 == 0) size.width else size.width * 0.6f
                drawLine(line.copy(alpha = 0.5f), Offset(size.width - w, y), Offset(size.width, y), stroke)
            }
            val y = size.height * (1f - progress.coerceIn(0f, 1f))
            drawLine(accent, Offset(0f, y), Offset(size.width, y), 2.dp.toPx(), cap = StrokeCap.Round)
        }
    )
}

/** "− 250 ml +": the amount "Log water" adds, in steps of 50 ml. */
@Composable
private fun Stepper(amount: Int, onAmount: (Int) -> Unit) {
    val haptics = rememberHaptics()
    Row(
        Modifier.clip(MizuShapes.Pill).background(MizuColors.Card),
        verticalAlignment = Alignment.CenterVertically
    ) {
        StepButton("−", stringResource(R.string.calm_less), enabled = amount > MIN_ML) {
            haptics.tick()
            onAmount((amount - STEP_ML).coerceAtLeast(MIN_ML))
        }
        Text(
            stringResource(R.string.calm_amount, amount), color = MizuColors.Text, fontSize = 15.sp,
            modifier = Modifier.padding(horizontal = 4.dp)
        )
        StepButton("+", stringResource(R.string.calm_more), enabled = amount < MAX_ML) {
            haptics.tick()
            onAmount((amount + STEP_ML).coerceAtMost(MAX_ML))
        }
    }
}

@Composable
private fun StepButton(symbol: String, label: String, enabled: Boolean, onClick: () -> Unit) {
    Box(
        Modifier
            .size(44.dp)
            .clip(CircleShape)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center
    ) {
        Text(symbol, color = if (enabled) MizuColors.Text else MizuColors.Muted.copy(alpha = 0.5f), fontSize = 22.sp, fontWeight = FontWeight.Light)
    }
}

/** Meals, the second page: the same thin layout, with calories and protein as two thin rings. */
@Composable
private fun MealsHero(log: DayLog, kid: Boolean, proteinGoal: Int, onOpen: () -> Unit) {
    val logged = MealType.entries.count { t -> log.meals.any { it.type == t } }
    val kcalShare = if (log.kcalGoal > 0) log.kcal / log.kcalGoal.toFloat() else 0f
    val proteinShare = if (proteinGoal > 0) log.proteinG / proteinGoal.toFloat() else 0f
    val water = MizuColors.Accent
    val water2 = MizuColors.Accent2
    val track = MizuColors.Track
    Row(
        Modifier.fillMaxWidth().heightIn(min = 220.dp).clip(MizuShapes.Card).clickable(role = Role.Button, onClick = onOpen),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(0.52f).semantics(mergeDescendants = true) {}, verticalArrangement = Arrangement.spacedBy(4.dp)) {
            if (kid) {
                // Kid mode never shows calories.
                Text("$logged", style = focusNumber(56).copy(fontSize = calmNumberSize(56)), color = MizuColors.Text)
                Text(stringResource(R.string.focus_meals_kid, logged), color = MizuColors.Muted, fontSize = 15.sp)
            } else {
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(formatMl(log.kcal), style = focusNumber(56).copy(fontSize = calmNumberSize(56)), color = MizuColors.Text, maxLines = 1)
                    Text(" kcal", color = MizuColors.Muted, fontSize = 14.sp, modifier = Modifier.padding(bottom = 10.dp))
                }
                Text(stringResource(R.string.pro_kcal_of, formatMl(log.kcalGoal)), color = MizuColors.Muted, fontSize = 15.sp)
                Spacer(Modifier.height(8.dp))
                Text(stringResource(R.string.pro_protein, log.proteinG, proteinGoal), color = MizuColors.Text, fontSize = 15.sp)
                Text(stringResource(R.string.focus_meals_kid, logged), color = MizuColors.Muted, fontSize = 15.sp)
            }
        }
        Box(
            Modifier.weight(0.48f).aspectRatio(1f).clearAndSetSemantics {}.drawBehind {
                val w = 6.dp.toPx()
                val outer = size.minDimension / 2 - w
                fun ring(r: Float, share: Float, color: Color) {
                    val tl = Offset(center.x - r, center.y - r)
                    drawCircle(track, r, center, style = Stroke(w))
                    if (share > 0f) drawArc(color, -90f, 360f * share.coerceIn(0f, 1f), false, tl, Size(r * 2, r * 2), style = Stroke(w, cap = StrokeCap.Round))
                }
                if (kid) ring(outer, logged / 4f, water)
                else {
                    ring(outer, kcalShare, water)
                    ring(outer - w * 2.4f, proteinShare, water2)
                }
            }
        )
    }
}

@Composable
private fun PageDots(current: Int) {
    Row(Modifier.fillMaxWidth().clearAndSetSemantics {}, horizontalArrangement = Arrangement.Center) {
        repeat(2) { i ->
            val on by animateColorAsState(if (current == i) MizuColors.Text else MizuColors.Track, tween(CALM_MS), label = "dot")
            Box(Modifier.padding(horizontal = 3.dp).size(6.dp).clip(CircleShape).background(on))
        }
    }
}

/** The day's water fact, and where it comes from. */
@Composable
private fun FactCard(fact: SourcedFact, modifier: Modifier) {
    MizuCard(modifier.semantics(mergeDescendants = true) {}) {
        Text(stringResource(R.string.calm_fact_title), color = MizuColors.Muted, fontSize = 14.sp)
        Text(fact.text, color = MizuColors.Text, fontSize = 20.sp, lineHeight = 27.sp, fontWeight = FontWeight.Light)
        Text(stringResource(R.string.calm_fact_source, fact.source), color = MizuColors.Muted, fontSize = 12.sp, lineHeight = 16.sp)
    }
}

/** "Undo 250 ml": takes back the latest drink, within the usual undo limits. */
@Composable
private fun UndoLink(log: DayLog, onUndo: () -> Unit) {
    val last = log.water.lastOrNull() ?: return
    if (log.undosLeft() <= 0) return
    val haptics = rememberHaptics()
    Text(
        stringResource(R.string.calm_undo, formatMl(last.ml)), color = MizuColors.Link, fontSize = 14.sp,
        modifier = Modifier
            .padding(top = 4.dp)
            .clip(MizuShapes.Pill)
            .clickable(role = Role.Button) {
                haptics.tick()
                onUndo()
            }
            .padding(horizontal = 6.dp, vertical = 12.dp)
    )
}

/** "This week": seven rounded bars, today's in the solid water accent. */
@Composable
private fun WeekCard(data: AppData, log: DayLog, modifier: Modifier) {
    val days = remember(data) { data.dailyTotals(7) }
    val goal = log.waterGoalMl.coerceAtLeast(1)
    val locale = Locale.getDefault()
    val solid = if (MizuColors.isDark) Brush.verticalGradient(listOf(FocusAccents.Aqua, FocusAccents.Aqua))
    else Brush.verticalGradient(listOf(FocusAccents.WaterBright, FocusAccents.Water))
    val soft = MizuColors.Accent.copy(alpha = 0.3f)
    val spoken = stringResource(R.string.calm_week_label, days.count { it.second >= goal })
    MizuCard(modifier) {
        Text(stringResource(R.string.calm_this_week), color = MizuColors.Text, fontSize = 17.sp)
        Row(
            Modifier.fillMaxWidth().height(96.dp).clearAndSetSemantics { contentDescription = spoken },
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            days.forEachIndexed { i, (date, ml) ->
                val today = i == days.lastIndex
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(Modifier.weight(1f).width(14.dp), contentAlignment = Alignment.BottomCenter) {
                        val share = (ml / goal.toFloat()).coerceIn(0.04f, 1.1f) / 1.1f
                        Box(
                            Modifier.fillMaxWidth().fillMaxHeight(share).clip(MizuShapes.Pill)
                                .then(if (today) Modifier.background(solid) else Modifier.background(soft))
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        date.dayOfWeek.getDisplayName(TextStyle.NARROW, locale),
                        color = if (today) MizuColors.Text else MizuColors.Muted, fontSize = 12.sp
                    )
                }
            }
        }
    }
}

/** "Today": each drink as a row, time on the left and the amount on the right. Swipe the newest to undo. */
@Composable
private fun TodayCard(log: DayLog, now: ZonedDateTime, onUndo: () -> Unit, modifier: Modifier) {
    val entries = log.water.reversed()
    val canUndo = log.undosLeft() > 0
    MizuCard(modifier) {
        Text(stringResource(R.string.calm_today), color = MizuColors.Text, fontSize = 17.sp)
        if (entries.isEmpty()) {
            Text(stringResource(R.string.pro_timeline_empty), color = MizuColors.Muted, fontSize = 15.sp)
            return@MizuCard
        }
        Column {
            entries.forEachIndexed { i, entry ->
                if (i > 0) HorizontalDivider(color = MizuColors.Line)
                val time = Instant.ofEpochMilli(entry.time).atZone(now.zone).toLocalTime()
                if (i == 0 && canUndo) key(entry.id) {
                    val undoLabel = stringResource(R.string.pro_undo_action)
                    val state = rememberSwipeToDismissBoxState(confirmValueChange = { value ->
                        if (value != SwipeToDismissBoxValue.Settled) onUndo()
                        value != SwipeToDismissBoxValue.Settled
                    })
                    SwipeToDismissBox(
                        state = state,
                        backgroundContent = {
                            // Only while swiping: the row is see-through glass, so this would show behind it.
                            if (state.dismissDirection != SwipeToDismissBoxValue.Settled) Box(
                                Modifier.fillMaxSize().clip(MizuShapes.Pill).background(MizuColors.Red.copy(alpha = 0.14f)),
                                contentAlignment = Alignment.CenterEnd
                            ) {
                                Text(undoLabel, color = MizuColors.Red, fontSize = 14.sp, modifier = Modifier.padding(end = 12.dp))
                            }
                        },
                        modifier = Modifier.semantics {
                            customActions = listOf(CustomAccessibilityAction(undoLabel) { onUndo(); true })
                        }
                    ) { LogRow(timeLabel(time), formatMl(entry.ml)) }
                } else LogRow(timeLabel(time), formatMl(entry.ml))
            }
        }
        if (canUndo) Text(stringResource(R.string.pro_swipe_undo), color = MizuColors.Muted, fontSize = 13.sp)
    }
}

@Composable
private fun LogRow(time: String, ml: String) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 44.dp).semantics(mergeDescendants = true) {},
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(time, color = MizuColors.Muted, fontSize = 15.sp, modifier = Modifier.weight(1f))
        Text("+$ml ml", color = MizuColors.Text, fontSize = 15.sp)
    }
}

/** One short line from the coach, quietly. */
@Composable
private fun CoachLine(text: String) {
    Text(text, color = MizuColors.Muted, fontSize = 15.sp, lineHeight = 21.sp, modifier = Modifier.fillMaxWidth())
}

/**
 * The full-width "+ Log water" pill, pinned at the bottom: it adds the stepper's amount. Holding it
 * opens the amount sheet. Blue in the light theme, pale with dark text in the dark.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun LogWaterButton(amount: Int, onLog: () -> Unit, onLong: () -> Unit, modifier: Modifier) {
    val fill = if (MizuColors.isDark) Brush.horizontalGradient(listOf(MizuColors.Button, MizuColors.Button))
    else Brush.horizontalGradient(listOf(MizuColors.Button, Color(0xFF2A6FE2)))
    Row(
        modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .softShadow(MizuShapes.Pill)
            .background(fill)
            .combinedClickable(
                onClick = onLog, onLongClick = onLong, role = Role.Button,
                onClickLabel = stringResource(R.string.calm_log_label, amount),
                onLongClickLabel = stringResource(R.string.pro_quick_other)
            ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Text("+ ", color = MizuColors.OnButton, fontSize = 20.sp, fontWeight = FontWeight.Light)
        Text(stringResource(R.string.calm_log_water), color = MizuColors.OnButton, fontSize = 17.sp, fontWeight = FontWeight.Medium)
    }
}

/** A plain notice in a glass card: a title and a line of text. */
@Composable
internal fun Notice(title: String, text: String, @Suppress("UNUSED_PARAMETER") color: Color = MizuColors.Accent) {
    MizuCard {
        Text(title, color = MizuColors.Text, fontSize = 16.sp, fontWeight = FontWeight.Medium)
        Text(text, color = MizuColors.Muted, fontSize = 15.sp)
    }
}

/** A badge earned in the last day, shown as its medal. */
@Composable
private fun BadgeToday(id: String) {
    val def = badgeDef(id) ?: return
    MizuCard {
        Row(
            Modifier.semantics(mergeDescendants = true) {},
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Medal(def.tier, def.category, earned = true, size = 44.dp)
            Text(
                stringResource(R.string.focus_badge_today, def.name),
                modifier = Modifier.weight(1f), color = MizuColors.Text, fontSize = 15.sp
            )
        }
    }
}
