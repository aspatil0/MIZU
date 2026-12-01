package com.devinetech.mizu.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.devinetech.mizu.data.Buddies
import com.devinetech.mizu.data.DRINKS
import com.devinetech.mizu.data.FREE_FEATURES
import com.devinetech.mizu.data.GuidePage
import com.devinetech.mizu.data.MealType
import com.devinetech.mizu.data.WeekDay
import com.devinetech.mizu.data.drinkById
import com.devinetech.mizu.data.waterText
import com.devinetech.mizu.ui.characters.CharacterCanvas
import com.devinetech.mizu.ui.characters.FillingCharacter
import com.devinetech.mizu.ui.characters.Mood
import com.devinetech.mizu.ui.components.DrinkPicker
import com.devinetech.mizu.ui.components.Drop
import com.devinetech.mizu.ui.components.GlassSurface
import com.devinetech.mizu.ui.components.LightRays
import com.devinetech.mizu.ui.components.MizuCard
import com.devinetech.mizu.ui.components.PerkList
import com.devinetech.mizu.ui.components.ProgressBar
import com.devinetech.mizu.ui.components.ServingIcon
import com.devinetech.mizu.ui.components.WeekDrops
import com.devinetech.mizu.ui.components.rememberHaptics
import com.devinetech.mizu.ui.components.slidePage
import com.devinetech.mizu.ui.theme.HeadingFont
import com.devinetech.mizu.ui.theme.MizuColors
import com.devinetech.mizu.ui.theme.MizuShapes
import com.devinetech.mizu.ui.theme.Space
import java.time.LocalDate
import kotlinx.coroutines.launch

@Composable
internal fun rememberGuidePager(initialPage: Int = 0): PagerState =
    rememberPagerState(initialPage) { GuidePage.entries.size }

/** What a new user sees first: the guide, which can be skipped, then "Start for free". */
@Composable
fun WelcomeFlow(onDone: () -> Unit) {
    var ready by rememberSaveable { mutableStateOf(false) }
    var tour by rememberSaveable { mutableIntStateOf(0) }
    // Kept here so going back from "Start for free" returns to the same page. A new tour starts
    // again from the first one.
    val pager = key(tour) { rememberGuidePager() }

    AnimatedContent(
        targetState = ready,
        transitionSpec = { slidePage(forward = targetState) },
        label = "welcome"
    ) { showStart ->
        if (showStart) {
            BackHandler { ready = false }
            StartFreeScreen(
                onStart = onDone,
                onGuide = {
                    tour++
                    ready = false
                }
            )
        } else {
            GuideScreen("Skip", "Get started", onClose = { ready = true }, pager = pager)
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
            Row(
                Modifier.clearAndSetSemantics { contentDescription = "Page ${current + 1} of ${last + 1}" },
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
                when (page) {
                    GuidePage.FILL -> FillDemo()
                    GuidePage.DRINKS -> DrinksDemo()
                    GuidePage.STREAKS -> StreaksDemo()
                    GuidePage.MEALS -> MealsDemo()
                }
                Text(
                    page.title, modifier = Modifier.padding(top = Space.s).semantics { heading() },
                    color = MizuColors.Text, fontSize = 28.sp, lineHeight = 34.sp,
                    fontFamily = HeadingFont, fontWeight = FontWeight.SemiBold
                )
                Text(page.text, color = MizuColors.Muted, fontSize = 16.sp, lineHeight = 23.sp)
            }
        }

        MainButton(
            if (current == last) lastLabel else "Next",
            onClick = { if (current == last) onClose() else goTo(current + 1) },
            modifier = Modifier.padding(horizontal = Space.screen, vertical = Space.l)
        )
    }
}

@Composable
private fun MainButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Button(
        onClick = onClick,
        modifier = modifier.fillMaxWidth().heightIn(min = 56.dp),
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
        FillingCharacter(
            Buddies.byId("mizu"), glasses / DEMO_GLASSES.toFloat(), bumpKey = glasses,
            Modifier.size(width = 170.dp, height = 204.dp)
        )
        Text(
            if (full) "Goal reached! 🎉" else "$glasses of $DEMO_GLASSES glasses",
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
                    if (full) "Try again" else "Add a glass",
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
            drink.waterText(serving.ml), color = MizuColors.Text, fontSize = 17.sp, lineHeight = 23.sp,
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
        Text("4 days in a row!", color = MizuColors.AmberText, fontSize = 17.sp, fontWeight = FontWeight.Bold)
        // TalkBack would otherwise read this example as the user's own week.
        Box(Modifier.clearAndSetSemantics { contentDescription = "An example week with a 4-day streak" }) {
            WeekDrops(SampleWeek)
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
// Start for free
// ---------------------------------------------------------------------------

/**
 * What Free includes. There's no trial, payment or account, so never add a countdown or a price.
 * Packages are sold only once we know the user's age, so this just says where to find them.
 */
@Composable
fun StartFreeScreen(onStart: () -> Unit, onGuide: () -> Unit) {
    val mizu = remember { Buddies.byId("mizu") }
    Column(
        Modifier
            .fillMaxSize()
            .systemBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(Space.screen),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Space.l, Alignment.CenterVertically)
    ) {
        Box(Modifier.size(width = 230.dp, height = 190.dp), contentAlignment = Alignment.Center) {
            LightRays(Color(mizu.accent), Modifier.fillMaxSize())
            CharacterCanvas(mizu, 1f, Modifier.width(140.dp), mood = Mood.HAPPY)
        }
        Text(
            "Start for free", modifier = Modifier.semantics { heading() },
            color = MizuColors.Text, fontSize = 32.sp, lineHeight = 38.sp, fontFamily = HeadingFont,
            fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center
        )
        Text(
            "No account or payment needed. Everything stays on this phone.",
            color = MizuColors.Muted, fontSize = 16.sp, lineHeight = 22.sp, textAlign = TextAlign.Center
        )
        MizuCard {
            Text(
                "What you get", color = MizuColors.Text, fontSize = 19.sp,
                fontFamily = HeadingFont, fontWeight = FontWeight.SemiBold
            )
            PerkList(FREE_FEATURES)
        }
        Text(
            "You can see all the packages later in Profile › Premium.",
            color = MizuColors.Muted, fontSize = 14.sp, lineHeight = 19.sp, textAlign = TextAlign.Center
        )
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Space.xs)) {
            MainButton("Start free", onStart)
            TextButton(onClick = onGuide, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                Text("See how it works", color = MizuColors.Link, fontSize = 15.sp)
            }
        }
    }
}
