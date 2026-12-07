package com.devinetech.mizu.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.coerceIn
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.devinetech.mizu.R
import com.devinetech.mizu.data.Buddies
import com.devinetech.mizu.data.DRINKS
import com.devinetech.mizu.data.GuidePage
import com.devinetech.mizu.data.MealType
import com.devinetech.mizu.data.DayLog
import com.devinetech.mizu.data.MealEntry
import com.devinetech.mizu.data.RANKS
import com.devinetech.mizu.ui.focus.FillingDrop
import com.devinetech.mizu.ui.focus.FocusMealList
import com.devinetech.mizu.ui.focus.Insignia
import com.devinetech.mizu.ui.focus.ProgressRing
import androidx.compose.foundation.layout.width
import com.devinetech.mizu.data.WeekDay
import com.devinetech.mizu.data.drinkById
import com.devinetech.mizu.data.textTxt
import com.devinetech.mizu.data.titleTxt
import com.devinetech.mizu.data.waterText
import com.devinetech.mizu.ui.characters.CharacterCanvas
import com.devinetech.mizu.ui.characters.FillingCharacter
import com.devinetech.mizu.ui.characters.Mood
import com.devinetech.mizu.ui.components.DrinkPicker
import com.devinetech.mizu.ui.components.Drop
import com.devinetech.mizu.ui.components.GlassSurface
import com.devinetech.mizu.ui.components.LightRays
import com.devinetech.mizu.ui.components.MizuLogo
import com.devinetech.mizu.ui.components.ProgressBar
import com.devinetech.mizu.ui.components.ServingIcon
import com.devinetech.mizu.ui.components.WeekDrops
import com.devinetech.mizu.ui.components.rememberHaptics
import com.devinetech.mizu.ui.components.slidePage
import com.devinetech.mizu.ui.components.softShadow
import com.devinetech.mizu.ui.components.text
import com.devinetech.mizu.ui.theme.HeadingFont
import com.devinetech.mizu.ui.theme.MizuColors
import com.devinetech.mizu.ui.theme.MizuShapes
import com.devinetech.mizu.ui.theme.Space
import java.time.LocalDate
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
internal fun rememberGuidePager(initialPage: Int = 0): PagerState =
    rememberPagerState(initialPage) { GuidePage.entries.size }

/**
 * What a new user sees first: the guide, which can be skipped, then the Welcome screen.
 *
 * @param introSeen true once the guide is finished, so it doesn't open again by itself.
 */
@Composable
fun WelcomeFlow(
    introSeen: Boolean, onIntroDone: () -> Unit,
    onCreate: () -> Unit, onLogin: () -> Unit, onGuest: () -> Unit
) {
    var showGuide by rememberSaveable { mutableStateOf(!introSeen) }
    var tour by rememberSaveable { mutableIntStateOf(0) }
    val pager = key(tour) { rememberGuidePager() } // each tour starts on the first page

    AnimatedContent(
        targetState = showGuide,
        transitionSpec = { slidePage(forward = !targetState) },
        label = "welcome"
    ) { guide ->
        if (guide) {
            // On the guide's first page. On the others, GuideScreen goes back a page first.
            BackHandler(enabled = introSeen) { showGuide = false }
            GuideScreen(
                stringResource(R.string.guide_skip), stringResource(R.string.guide_get_started),
                onClose = {
                    onIntroDone()
                    showGuide = false
                },
                pager = pager
            )
        } else {
            WelcomeScreen(
                onCreate, onLogin, onGuest,
                onGuide = {
                    tour++
                    showGuide = true
                }
            )
        }
    }
}

/**
 * The guide. People can try things on most pages, and nothing they try is saved.
 *
 * @param closeLabel the button at the top, which leaves the guide from any page.
 * @param lastLabel the main button on the last page.
 */
@Composable
fun GuideScreen(
    closeLabel: String, lastLabel: String, onClose: () -> Unit, pager: PagerState = rememberGuidePager()
) {
    val scope = rememberCoroutineScope()
    val current = pager.currentPage
    val last = GuidePage.entries.lastIndex
    fun goTo(page: Int) = scope.launch { pager.animateScrollToPage(page.coerceIn(0, last)) }

    BackHandler(enabled = current > 0) { goTo(current - 1) }

    Column(Modifier.fillMaxSize().systemBarsPadding()) {
        Row(
            Modifier.fillMaxWidth().padding(start = Space.screen, end = Space.s, top = Space.s),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // One drop per page, filled up to this one.
            val pageLabel = stringResource(R.string.guide_page, current + 1, last + 1)
            Row(
                Modifier.clearAndSetSemantics { contentDescription = pageLabel },
                horizontalArrangement = Arrangement.spacedBy(Space.s)
            ) {
                repeat(last + 1) { i -> Drop(filled = i <= current, Modifier.size(width = 18.dp, height = 22.dp)) }
            }
            Spacer(Modifier.weight(1f))
            TextButton(onClick = onClose, modifier = Modifier.heightIn(min = 48.dp)) {
                Text(closeLabel, color = MizuColors.Link, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            }
        }

        HorizontalPager(state = pager, modifier = Modifier.weight(1f)) { i ->
            val page = GuidePage.entries[i]
            Column(
                Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = Space.screen, vertical = Space.l),
                verticalArrangement = Arrangement.spacedBy(Space.l, Alignment.CenterVertically)
            ) {
                val focus = MizuColors.isFocus
                when (page) {
                    GuidePage.FILL -> FillDemo()
                    GuidePage.DRINKS -> DrinksDemo()
                    GuidePage.STREAKS -> if (focus) FocusStreaksDemo() else StreaksDemo()
                    GuidePage.MEALS -> if (focus) FocusMealsDemo() else MealsDemo()
                }
                Text(
                    page.titleTxt(focus).text(), modifier = Modifier.padding(top = Space.s).semantics { heading() },
                    color = MizuColors.Text, fontSize = 28.sp, lineHeight = 34.sp,
                    fontFamily = HeadingFont, fontWeight = FontWeight.SemiBold
                )
                Text(page.textTxt(focus).text(), color = MizuColors.Muted, fontSize = 16.sp, lineHeight = 23.sp)
            }
        }

        MainButton(
            if (current == last) lastLabel else stringResource(R.string.guide_next),
            onClick = { if (current == last) onClose() else goTo(current + 1) },
            modifier = Modifier.padding(horizontal = Space.screen, vertical = Space.l)
        )
    }
}

@Composable
internal fun MainButton(
    text: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true
) {
    Button(
        onClick = onClick,
        modifier = modifier.fillMaxWidth().heightIn(min = 56.dp),
        enabled = enabled,
        shape = MizuShapes.Control,
        colors = ButtonDefaults.buttonColors(containerColor = MizuColors.Button, contentColor = MizuColors.OnButton)
    ) { Text(text, fontWeight = FontWeight.Bold, fontSize = 17.sp) }
}

// ---------------------------------------------------------------------------
// Things to try
// ---------------------------------------------------------------------------

@Composable
private fun DemoCard(content: @Composable ColumnScope.() -> Unit) {
    GlassSurface {
        Column(
            Modifier.fillMaxWidth().padding(Space.l),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Space.m),
            content = content
        )
    }
}

private const val DEMO_GLASSES = 4

@Composable
private fun FillDemo() {
    val haptics = rememberHaptics()
    var glasses by rememberSaveable { mutableIntStateOf(0) }
    val full = glasses == DEMO_GLASSES
    val water = DRINKS.first()

    DemoCard {
        val progress = glasses / DEMO_GLASSES.toFloat()
        // Focus fills a drop inside the ring, as on its Home.
        if (MizuColors.isFocus) Box(contentAlignment = Alignment.Center) {
            ProgressRing(progress, Modifier.size(200.dp))
            FillingDrop(progress, glasses, stringResource(R.string.guide_glasses, glasses, DEMO_GLASSES), Modifier.width(84.dp))
        } else FillingCharacter(
            Buddies.byId("mizu"), progress, bumpKey = glasses,
            Modifier.size(width = 170.dp, height = 204.dp)
        )
        Text(
            if (full) stringResource(R.string.guide_goal_reached) else stringResource(R.string.guide_glasses, glasses, DEMO_GLASSES),
            color = if (full) MizuColors.AmberText else MizuColors.Text,
            fontSize = 17.sp, fontWeight = FontWeight.Bold
        )
        Surface(
            onClick = {
                haptics.tick()
                glasses = if (full) 0 else glasses + 1
            },
            modifier = Modifier.heightIn(min = 56.dp).semantics { role = Role.Button },
            shape = MizuShapes.Pill,
            color = MizuColors.CardHi,
            border = BorderStroke(2.dp, MizuColors.Accent)
        ) {
            Row(
                Modifier.padding(horizontal = Space.xl, vertical = Space.s),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Space.s)
            ) {
                if (!full) ServingIcon(water.servings.first(), water, Modifier.size(width = 30.dp, height = 36.dp))
                Text(
                    if (full) stringResource(R.string.guide_try_again) else stringResource(R.string.guide_add_glass),
                    color = MizuColors.Link, fontSize = 16.sp, fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun DrinksDemo() {
    var index by rememberSaveable { mutableIntStateOf(DRINKS.indexOf(drinkById("tea"))) }
    val drink = DRINKS[index]
    val serving = drink.servings[1]

    DemoCard {
        DrinkPicker(index, { index = it })
        ServingIcon(serving, drink, Modifier.size(width = 110.dp, height = 132.dp))
        Text(
            drink.waterText(serving.ml).text(), color = MizuColors.Text, fontSize = 17.sp, lineHeight = 23.sp,
            fontWeight = FontWeight.Bold, textAlign = TextAlign.Center
        )
        ProgressBar(drink.waterPercent / 100f, MizuColors.Accent, height = 12)
    }
}

/** A made-up week that starts on a Monday: four days done, up to "today". */
private val SampleWeek = List(7) { i ->
    WeekDay(LocalDate.of(2024, 1, 1).plusDays(i.toLong()), done = i <= 3, isToday = i == 3, isFuture = i > 3)
}

@Composable
private fun StreaksDemo() {
    DemoCard {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Space.s)) {
            listOf("mizu", "hootini", "kenji").forEach { id ->
                CharacterCanvas(Buddies.byId(id), 1f, Modifier.weight(1f), mood = Mood.HAPPY)
            }
            // Still to collect.
            CharacterCanvas(Buddies.byId("snowpuff"), 0f, Modifier.weight(1f))
        }
        Text(stringResource(R.string.guide_four_days), color = MizuColors.AmberText, fontSize = 17.sp, fontWeight = FontWeight.Bold)
        // TalkBack would otherwise read this example as the user's own week.
        val example = stringResource(R.string.guide_example_week)
        Box(Modifier.clearAndSetSemantics { contentDescription = example }) {
            WeekDrops(SampleWeek)
        }
    }
}

/** Focus: the ranks a streak climbs through, then the same example week. */
@Composable
private fun FocusStreaksDemo() {
    DemoCard {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            RANKS.take(4).forEachIndexed { i, rank -> Insignia(rank.name, reached = i < 2, size = 52.dp) }
        }
        Text(stringResource(R.string.guide_four_days), color = MizuColors.Text, fontSize = 17.sp, fontWeight = FontWeight.Bold)
        val example = stringResource(R.string.guide_example_week)
        Box(Modifier.clearAndSetSemantics { contentDescription = example }) {
            WeekDrops(SampleWeek)
        }
    }
}

/** Focus: the four-part meal ring and list, to try. Nothing is saved. */
@Composable
private fun FocusMealsDemo() {
    val haptics = rememberHaptics()
    var eaten by rememberSaveable { mutableStateOf(listOf(MealType.BREAKFAST.name)) }
    val log = DayLog(
        date = "2024-01-01", characterId = "mizu", waterGoalMl = 2000, kcalGoal = 2000,
        meals = eaten.mapIndexed { i, name ->
            MealEntry(i.toLong(), 0, MealType.valueOf(name), "", 0, 0)
        }
    )
    DemoCard {
        // Calories aren't shown here: the guide comes before we know someone's age.
        FocusMealList(log, kid = true) { type ->
            haptics.tick()
            eaten = if (type.name in eaten) eaten - type.name else eaten + type.name
        }
    }
}

@Composable
private fun MealsDemo() {
    val haptics = rememberHaptics()
    var eaten by rememberSaveable { mutableStateOf(listOf(MealType.BREAKFAST.name)) }

    DemoCard {
        Surface(
            shape = MizuShapes.Card, color = MizuColors.Wood, border = BorderStroke(4.dp, MizuColors.WoodEdge)
        ) {
            Column(Modifier.padding(Space.m), verticalArrangement = Arrangement.spacedBy(Space.s)) {
                MealType.entries.chunked(2).forEach { pair ->
                    Row(horizontalArrangement = Arrangement.spacedBy(Space.s)) {
                        pair.forEach { meal ->
                            val on = meal.name in eaten
                            Surface(
                                checked = on,
                                onCheckedChange = {
                                    haptics.tick()
                                    eaten = if (on) eaten - meal.name else eaten + meal.name
                                },
                                modifier = Modifier.weight(1f).semantics { role = Role.Checkbox },
                                shape = MizuShapes.Control,
                                color = if (on) MizuColors.Amber else MizuColors.WoodEmpty,
                                border = BorderStroke(1.dp, MizuColors.WoodEdge)
                            ) {
                                Box(
                                    Modifier.heightIn(min = 60.dp).padding(Space.s),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        meal.label, color = if (on) MizuColors.Ink else MizuColors.WoodText,
                                        fontSize = 15.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
    ReminderSample(Buddies.byId("mizu"))
}

// ---------------------------------------------------------------------------
// The Welcome screen
// ---------------------------------------------------------------------------

/** Create an account, log in, or carry on as a guest. Mizu fills with water as it opens. */
@Composable
fun WelcomeScreen(onCreate: () -> Unit, onLogin: () -> Unit, onGuest: () -> Unit, onGuide: () -> Unit) {
    val fill = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        delay(300)
        fill.animateTo(1f, tween(1400, easing = FastOutSlowInEasing))
    }

    Column(Modifier.fillMaxSize().systemBarsPadding()) {
        TextButton(
            onClick = onGuide,
            modifier = Modifier.align(Alignment.End).padding(end = Space.s, top = Space.s).heightIn(min = 48.dp)
        ) { Text(stringResource(R.string.page_guide), color = MizuColors.Link, fontSize = 15.sp, fontWeight = FontWeight.Bold) }

        BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
            // Leaves room for the name and tagline on small phones and with large text.
            val art = (maxHeight - 165.dp * LocalDensity.current.fontScale).coerceIn(110.dp, 240.dp)
            Column(
                Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = Space.screen),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(Space.m, Alignment.CenterVertically)
            ) {
                Box(Modifier.size(width = art * 1.16f, height = art * 1.12f), contentAlignment = Alignment.Center) {
                    LightRays(MizuColors.Accent2, Modifier.fillMaxSize())
                    MizuLogo(Modifier.size(art).softShadow(CircleShape), fill = { fill.value })
                }
                Text(
                    "Mizu", modifier = Modifier.semantics { heading() },
                    color = MizuColors.Text, fontSize = 48.sp, lineHeight = 54.sp,
                    fontFamily = HeadingFont, fontWeight = FontWeight.SemiBold
                )
                Text(
                    stringResource(R.string.welcome_tagline),
                    color = MizuColors.Muted, fontSize = 18.sp, lineHeight = 25.sp, textAlign = TextAlign.Center
                )
            }
        }

        Column(
            Modifier.fillMaxWidth().padding(horizontal = Space.screen, vertical = Space.l),
            verticalArrangement = Arrangement.spacedBy(Space.s)
        ) {
            MainButton(stringResource(R.string.create_account), onCreate)
            OutlinedButton(
                onClick = onLogin,
                modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
                shape = MizuShapes.Control,
                border = BorderStroke(2.dp, MizuColors.Accent),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = MizuColors.Card, contentColor = MizuColors.Link
                )
            ) { Text(stringResource(R.string.log_in), fontWeight = FontWeight.Bold, fontSize = 17.sp) }
            TextButton(onClick = onGuest, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                Text(stringResource(R.string.continue_as_guest), color = MizuColors.Muted, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}
