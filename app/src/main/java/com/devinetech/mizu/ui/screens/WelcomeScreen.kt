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
import com.devinetech.mizu.data.AppStyle
import com.devinetech.mizu.data.IntroPage
import com.devinetech.mizu.ui.intro.IntroScreen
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
    rememberPagerState(initialPage) { IntroPage.entries.size }

/**
 * What a new user sees first: the guide, which can be skipped, then the Welcome screen.
 *
 * @param introSeen true once the guide is finished, so it doesn't open again by itself.
 */
@Composable
fun WelcomeFlow(
    introSeen: Boolean, onIntroDone: () -> Unit,
    onCreate: () -> Unit, onLogin: () -> Unit, onGuest: () -> Unit,
    onStyle: (AppStyle) -> Unit = {}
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
                stringResource(R.string.intro_skip), stringResource(R.string.intro_get_started),
                onClose = {
                    onIntroDone()
                    showGuide = false
                },
                pager = pager,
                onLogin = {
                    onIntroDone()
                    showGuide = false
                    onLogin()
                },
                onStyle = onStyle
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
 * The intro (see [IntroScreen]). Nothing tried in it is saved.
 *
 * @param closeLabel the button at the top, which leaves the intro from any page.
 * @param lastLabel the main button on the last page.
 * @param onLogin shows "I already have an account" on the last page.
 * @param onStyle hears page 2's pick, so sign-up can start on it.
 */
@Composable
fun GuideScreen(
    closeLabel: String, lastLabel: String, onClose: () -> Unit, pager: PagerState = rememberGuidePager(),
    onLogin: (() -> Unit)? = null, onStyle: (AppStyle) -> Unit = {}
) {
    var style by rememberSaveable { mutableStateOf(AppStyle.FOCUS) }
    IntroScreen(
        closeLabel, lastLabel, onClose, pager, onLogin, style,
        onStyle = {
            style = it
            onStyle(it)
        }
    )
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
