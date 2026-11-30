package com.devinetech.mizu.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.core.tween
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Face
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.devinetech.mizu.data.AppData
import com.devinetech.mizu.data.Buddies
import com.devinetech.mizu.data.todayBuddy
import com.devinetech.mizu.data.todayLog
import com.devinetech.mizu.ui.screens.BuddyReveal
import com.devinetech.mizu.ui.screens.CrewScreen
import com.devinetech.mizu.ui.screens.HistoryScreen
import com.devinetech.mizu.ui.screens.LeaderboardScreen
import com.devinetech.mizu.ui.screens.OnboardingScreen
import com.devinetech.mizu.ui.screens.RanksScreen
import com.devinetech.mizu.ui.screens.ReminderIntro
import com.devinetech.mizu.ui.screens.SettingsScreen
import com.devinetech.mizu.ui.screens.TodayScreen
import com.devinetech.mizu.ui.screens.rememberNotificationAccess
import com.devinetech.mizu.ui.theme.MizuColors

@Composable
fun MizuApp(vm: MizuViewModel) {
    val state by vm.data.collectAsStateWithLifecycle()

    Surface(Modifier.fillMaxSize(), color = MizuColors.Bg) {
        val d = state
        if (d == null) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = MizuColors.Aqua)
            }
        } else if (d.profile == null) {
            OnboardingScreen(initial = null, onSave = { vm.saveProfile(it) })
        } else {
            MainShell(d, vm)
        }
    }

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

    d?.pendingReveals?.firstOrNull()?.let { id ->
        // The key restarts the animation when several buddies are waiting.
        key(id, d.pendingReveals.size) {
            BuddyReveal(Buddies.byId(id), collected = d.collected, onDismiss = vm::revealShown)
        }
    }
}

private data class Tab(val label: String, val icon: ImageVector)

private val TABS = listOf(
    Tab("Today", Icons.Filled.Home),
    Tab("Crew", Icons.Filled.Face),
    Tab("Ranks", Icons.Filled.Star),
    Tab("Dojo", Icons.Filled.Person),
    Tab("History", Icons.Filled.DateRange)
)

@Composable
private fun MainShell(d: AppData, vm: MizuViewModel) {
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

    LaunchedEffect(log == null) { if (log == null) vm.ensureToday() }

    if (settings) {
        BackHandler { settings = false }
        SettingsScreen(d, vm, onBack = { settings = false })
        return
    }
    BackHandler(enabled = tab != 0) { tab = 0 }

    Scaffold(
        containerColor = MizuColors.Bg,
        bottomBar = {
            NavigationBar(containerColor = MizuColors.Nav) {
                TABS.forEachIndexed { i, t ->
                    NavigationBarItem(
                        selected = tab == i,
                        onClick = { tab = i },
                        icon = { Icon(t.icon, contentDescription = t.label) },
                        label = { Text(t.label) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = MizuColors.Bg,
                            selectedTextColor = MizuColors.Aqua,
                            indicatorColor = MizuColors.Aqua,
                            unselectedIconColor = MizuColors.Muted,
                            unselectedTextColor = MizuColors.Muted
                        )
                    )
                }
            }
        }
    ) { padding ->
        AnimatedContent(
            targetState = tab,
            transitionSpec = { fadeIn(tween(200)) togetherWith fadeOut(tween(150)) },
            modifier = Modifier.fillMaxSize().padding(padding),
            label = "tabs"
        ) { t ->
            when (t) {
                0 -> if (log == null) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(Modifier.size(32.dp), color = MizuColors.Aqua)
                    }
                } else {
                    TodayScreen(
                        d, log, vm,
                        onSettings = { settings = true },
                        mealToOpen = mealToOpen,
                        onMealOpened = vm::mealOpened
                    )
                }
                1 -> CrewScreen(d)
                2 -> RanksScreen(d)
                3 -> LeaderboardScreen(d)
                else -> HistoryScreen(d)
            }
        }
    }
}
