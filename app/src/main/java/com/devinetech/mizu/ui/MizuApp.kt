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
import com.devinetech.mizu.data.CHARACTER_ORDER
import com.devinetech.mizu.data.todayLog
import com.devinetech.mizu.ui.characters.Characters
import com.devinetech.mizu.ui.screens.CharacterDialog
import com.devinetech.mizu.ui.screens.CrewScreen
import com.devinetech.mizu.ui.screens.HistoryScreen
import com.devinetech.mizu.ui.screens.LeaderboardScreen
import com.devinetech.mizu.ui.screens.OnboardingScreen
import com.devinetech.mizu.ui.screens.RanksScreen
import com.devinetech.mizu.ui.screens.SettingsScreen
import com.devinetech.mizu.ui.screens.TodayScreen
import com.devinetech.mizu.ui.theme.MizuColors

@Composable
fun MizuApp(vm: MizuViewModel) {
    val state by vm.data.collectAsStateWithLifecycle()
    var unlockedId by rememberSaveable { mutableStateOf<String?>(null) }

    LaunchedEffect(vm) {
        vm.events.collect { e ->
            when (e) {
                is MizuEvent.GoalReached -> unlockedId = e.characterId
            }
        }
    }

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

    unlockedId?.let { id ->
        val c = Characters.byId(id)
        val collectedCount = state?.collected?.size ?: 0
        val allDone = collectedCount >= CHARACTER_ORDER.size
        CharacterDialog(
            character = c,
            level = 1f,
            title = "GOAL COMPLETE!",
            subtitle = if (allDone) "You collected the whole crew. Legend!"
            else "${c.name} joined your crew. Come back tomorrow — a new friend is waiting.",
            celebrate = true,
            onDismiss = { unlockedId = null }
        )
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
                    TodayScreen(d, log, vm, onSettings = { settings = true })
                }
                1 -> CrewScreen(d)
                2 -> RanksScreen(d)
                3 -> LeaderboardScreen(d)
                else -> HistoryScreen(d)
            }
        }
    }
}
