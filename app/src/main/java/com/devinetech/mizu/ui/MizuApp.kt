package com.devinetech.mizu.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.fadeOut
import androidx.compose.animation.core.tween
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Face
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.devinetech.mizu.data.AppData
import com.devinetech.mizu.data.Buddies
import com.devinetech.mizu.data.legendPerks
import com.devinetech.mizu.data.todayBuddy
import com.devinetech.mizu.data.todayLog
import com.devinetech.mizu.ui.characters.LocalGoldenSkins
import com.devinetech.mizu.ui.components.BottomBar
import com.devinetech.mizu.ui.components.BottomTab
import com.devinetech.mizu.ui.components.TodaySkeleton
import com.devinetech.mizu.ui.components.mizuBackdrop
import com.devinetech.mizu.ui.components.slidePage
import com.devinetech.mizu.ui.screens.BuddyReveal
import com.devinetech.mizu.ui.screens.CodeEntry
import com.devinetech.mizu.ui.screens.CrewScreen
import com.devinetech.mizu.ui.screens.HistoryScreen
import com.devinetech.mizu.ui.screens.LeaderboardScreen
import com.devinetech.mizu.ui.screens.OnboardingScreen
import com.devinetech.mizu.ui.screens.Paywall
import com.devinetech.mizu.ui.screens.RanksScreen
import com.devinetech.mizu.ui.screens.ReminderIntro
import com.devinetech.mizu.ui.screens.SettingsScreen
import com.devinetech.mizu.ui.screens.SplashOverlay
import com.devinetech.mizu.ui.screens.TodayScreen
import com.devinetech.mizu.ui.screens.WaterPromptDialog
import com.devinetech.mizu.ui.screens.rememberNotificationAccess
import com.devinetech.mizu.ui.theme.MizuColors
import java.time.Duration
import java.time.LocalDateTime
import kotlinx.coroutines.delay

@Composable
fun MizuApp(vm: MizuViewModel, showSplash: Boolean = false) {
    var splash by rememberSaveable { mutableStateOf(showSplash) }
    var paywall by rememberSaveable { mutableStateOf(false) }
    var codeEntry by rememberSaveable { mutableStateOf(false) }
    val state by vm.data.collectAsStateWithLifecycle()

    CompositionLocalProvider(LocalGoldenSkins provides (state?.premium?.legendPerks == true)) {
        Surface(Modifier.fillMaxSize().mizuBackdrop(), color = Color.Transparent, contentColor = MizuColors.Text) {
            val d = state
            when {
                d == null -> TodaySkeleton(Modifier.systemBarsPadding())
                d.profile == null -> OnboardingScreen(initial = null, onSave = { vm.saveProfile(it) })
                else -> MainShell(d, vm, onPro = { paywall = true }, onCode = { codeEntry = true })
            }
            AnimatedVisibility(
                visible = splash,
                enter = EnterTransition.None,
                exit = fadeOut(tween(380)) + scaleOut(tween(380), targetScale = 1.12f)
            ) { SplashOverlay(onFinished = { splash = false }) }
        }
        if (splash) return@CompositionLocalProvider // dialogs would appear on top of it

        val d = state
        if (d?.profile != null && !d.reminderIntroSeen && d.pendingReveals.isEmpty()) {
            if (d.reminders.enabled) {
                LaunchedEffect(Unit) { vm.reminderIntroShown() }
            } else {
                val access = rememberNotificationAccess()
                ReminderIntro(
                    buddy = d.todayBuddy(),
                    onAccept = {
                        access.request { granted ->
                            if (granted) vm.setReminders(d.reminders.copy(enabled = true))
                            vm.reminderIntroShown()
                        }
                    },
                    onDecline = vm::reminderIntroShown
                )
            }
        }

        val waterPrompt by vm.waterPrompt.collectAsStateWithLifecycle()
        waterPrompt?.let { WaterPromptDialog(it, onYes = vm::confirmWater, onDismiss = vm::dismissWaterPrompt) }

        if (d?.profile != null) {
            if (paywall) Paywall(d, vm, onCode = { codeEntry = true }, onClose = { paywall = false })
            if (codeEntry) CodeEntry(d, vm, onClose = {
                codeEntry = false
                paywall = false
            })
        }
        // A new package can award buddies. They wait until its own celebration has closed.
        if (paywall || codeEntry) return@CompositionLocalProvider

        d?.pendingReveals?.firstOrNull()?.let { id ->
            // The key restarts the animation when several buddies are waiting.
            key(id, d.pendingReveals.size) {
                BuddyReveal(Buddies.byId(id), d, onDismiss = vm::revealShown)
            }
        }
    }
}

private val TABS = listOf(
    BottomTab("Today", Icons.Filled.Home),
    BottomTab("Crew", Icons.Filled.Face),
    BottomTab("Ranks", Icons.Filled.Star),
    BottomTab("Dojo", Icons.Filled.Person),
    BottomTab("History", Icons.Filled.DateRange)
)

@Composable
private fun MainShell(d: AppData, vm: MizuViewModel, onPro: () -> Unit, onCode: () -> Unit) {
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var settings by rememberSaveable { mutableStateOf(false) }
    val log = d.todayLog()

    val mealToOpen by vm.mealToOpen.collectAsStateWithLifecycle()
    LaunchedEffect(mealToOpen) {
        if (mealToOpen != null) {
            settings = false
            tab = 0
        }
    }

    LaunchedEffect(Unit) {
        while (true) {
            val now = LocalDateTime.now()
            val midnight = now.toLocalDate().plusDays(1).atStartOfDay()
            delay(Duration.between(now, midnight).toMillis() + 1000)
            vm.ensureToday()
        }
    }

    LaunchedEffect(log == null) { if (log == null) vm.ensureToday() }

    BackHandler(enabled = tab != 0 && !settings) { tab = 0 }
    BackHandler(enabled = settings) { settings = false }

    AnimatedContent(
        targetState = settings,
        transitionSpec = { slidePage(forward = targetState) },
        label = "settings"
    ) { inSettings ->
        if (inSettings) {
            SettingsScreen(d, vm, onBack = { settings = false }, onPro = onPro, onCode = onCode)
            return@AnimatedContent
        }
        Scaffold(
            containerColor = Color.Transparent,
            bottomBar = { BottomBar(TABS, tab) { tab = it } }
        ) { padding ->
            AnimatedContent(
                targetState = tab,
                // Tabs slide the way you move along the bar.
                transitionSpec = { slidePage(forward = targetState > initialState) },
                modifier = Modifier.fillMaxSize().padding(padding),
                label = "tabs"
            ) { t ->
                when (t) {
                    0 -> if (log == null) TodaySkeleton() else TodayScreen(
                        d, log, vm,
                        onSettings = { settings = true },
                        mealToOpen = mealToOpen,
                        onMealOpened = vm::mealOpened
                    )
                    1 -> CrewScreen(d, onPro)
                    2 -> RanksScreen(d, onPro)
                    3 -> LeaderboardScreen(d)
                    else -> HistoryScreen(d)
                }
            }
        }
    }
}
