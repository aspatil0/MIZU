package com.devinetech.mizu.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.devinetech.mizu.data.AppData
import com.devinetech.mizu.data.Buddy
import com.devinetech.mizu.data.FillTheme
import com.devinetech.mizu.data.Targets
import com.devinetech.mizu.data.activeTheme
import com.devinetech.mizu.data.formatInterval
import com.devinetech.mizu.data.intervalFor
import com.devinetech.mizu.data.isKid
import com.devinetech.mizu.data.today
import com.devinetech.mizu.data.todayBuddy
import com.devinetech.mizu.ui.MizuViewModel
import com.devinetech.mizu.ui.components.GlassSurface
import com.devinetech.mizu.ui.components.MizuCard
import com.devinetech.mizu.ui.components.ProBadge
import com.devinetech.mizu.ui.components.ProBanner
import com.devinetech.mizu.ui.components.SectionLabel
import com.devinetech.mizu.ui.components.slidePage
import com.devinetech.mizu.ui.fill.ThemedFill
import com.devinetech.mizu.ui.theme.HeadingFont
import com.devinetech.mizu.ui.theme.MizuColors
import com.devinetech.mizu.ui.theme.MizuShapes
import com.devinetech.mizu.ui.theme.Space
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
private fun FillThemePicker(
    selected: FillTheme,
    buddy: Buddy,
    isPro: Boolean,
    onSelect: (FillTheme) -> Unit
) {
    Row(
        Modifier.selectableGroup().height(IntrinsicSize.Max),
        horizontalArrangement = Arrangement.spacedBy(Space.m)
    ) {
        FillTheme.entries.forEach { theme ->
            val on = theme == selected
            Surface(
                selected = on,
                onClick = { onSelect(theme) },
                modifier = Modifier.weight(1f).fillMaxHeight().semantics { role = Role.RadioButton },
                shape = MizuShapes.Card,
                color = if (on) MizuColors.CardHi else MizuColors.Bg,
                border = BorderStroke(if (on) 2.dp else 1.dp, if (on) MizuColors.Aqua else MizuColors.Line)
            ) {
                Column(
                    Modifier.padding(horizontal = 6.dp, vertical = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(Space.xs)
                ) {
                    Box(Modifier.height(92.dp).clearAndSetSemantics {}) {
                        ThemedFill(theme, buddy, progress = 0.72f, bumpKey = 0)
                    }
                    Text(theme.label, color = MizuColors.Text, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    if (!isPro && theme != FillTheme.BUDDY) ProBadge()
                    Text(
                        theme.sub, color = MizuColors.Muted, fontSize = 12.sp, lineHeight = 15.sp,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

private enum class SettingsPage { MAIN, PROFILE, REMINDERS }

@Composable
fun SettingsScreen(data: AppData, vm: MizuViewModel, onBack: () -> Unit, onPro: () -> Unit) {
    var page by rememberSaveable { mutableStateOf(SettingsPage.MAIN) }
    val scroll = rememberScrollState() // kept here, so going back returns to the same place
    val toMain = { page = SettingsPage.MAIN }
    BackHandler(enabled = page != SettingsPage.MAIN, onBack = toMain)

    AnimatedContent(
        targetState = page,
        transitionSpec = { slidePage(forward = targetState != SettingsPage.MAIN) },
        label = "settingsPage"
    ) { shown ->
        val profile = data.profile
        when {
            shown == SettingsPage.PROFILE && profile != null -> OnboardingScreen(
                initial = profile,
                onSave = { vm.saveProfile(it); toMain() },
                onCancel = toMain
            )
            shown == SettingsPage.REMINDERS -> RemindersScreen(
                settings = data.reminders,
                buddy = data.todayBuddy(),
                isPro = data.proUnlocked,
                onPro = onPro,
                onChange = vm::setReminders,
                onTest = vm::sendTestReminder,
                onBack = toMain
            )
            else -> SettingsMain(
                data, vm, scroll,
                onBack = onBack,
                onEdit = { page = SettingsPage.PROFILE },
                onReminders = { page = SettingsPage.REMINDERS },
                onPro = onPro
            )
        }
    }
}

@Composable
private fun SettingsMain(
    data: AppData,
    vm: MizuViewModel,
    scroll: ScrollState,
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onReminders: () -> Unit,
    onPro: () -> Unit
) {
    var confirmReset by remember { mutableStateOf(false) }
    val profile = data.profile

    Column(
        Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .verticalScroll(scroll)
            .padding(Space.screen)
            .navigationBarsPadding(),
        verticalArrangement = Arrangement.spacedBy(Space.l)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = MizuColors.Text)
            }
            Text("Settings", color = MizuColors.Text, fontSize = 24.sp, fontFamily = HeadingFont, fontWeight = FontWeight.Bold)
        }

        ProBanner(data.proUnlocked, onPro)

        if (profile != null) {
            MizuCard {
                SectionLabel("Profile")
                Text(profile.name, color = MizuColors.Text, fontSize = 20.sp, fontFamily = HeadingFont, fontWeight = FontWeight.Bold)
                Text(
                    "${profile.age} yrs · ${profile.heightCm} cm · ${profile.weightKg} kg · ${profile.activity.label}",
                    color = MizuColors.Muted
                )
                Text(
                    buildString {
                        append(String.format(Locale.US, "Water %.1f L", Targets.waterMl(profile) / 1000f))
                        if (!profile.isKid) append(" · ${Targets.kcal(profile)} kcal · ${profile.goal.label}")
                        else append(" · Kid mode")
                    },
                    color = MizuColors.Aqua, fontWeight = FontWeight.Bold
                )
                Button(
                    onClick = onEdit,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                    shape = MizuShapes.Control,
                    colors = ButtonDefaults.buttonColors(containerColor = MizuColors.Aqua, contentColor = MizuColors.Bg)
                ) { Text("Edit goals", fontWeight = FontWeight.Bold) }
            }
        }

        MizuCard {
            SectionLabel("Fill theme")
            Text(
                "Choose what fills up as you drink. Every theme still collects the day's buddy.",
                color = MizuColors.Muted, fontSize = 14.sp
            )
            FillThemePicker(
                selected = data.activeTheme,
                buddy = data.todayBuddy(),
                isPro = data.proUnlocked,
                onSelect = { if (data.proUnlocked || it == FillTheme.BUDDY) vm.setFillTheme(it) else onPro() }
            )
        }

        GlassSurface(onClick = onReminders) {
            Row(
                Modifier.fillMaxWidth().padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Space.m)
            ) {
                Icon(Icons.Filled.Notifications, contentDescription = null, tint = MizuColors.Aqua)
                Column(Modifier.weight(1f)) {
                    Text("Reminders", color = MizuColors.Text, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                    Text(
                        if (data.reminders.enabled) "On, every ${formatInterval(data.reminders.intervalFor(data.proUnlocked))}" else "Off",
                        color = MizuColors.Muted, fontSize = 14.sp
                    )
                }
                Icon(
                    Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = null, tint = MizuColors.Muted
                )
            }
        }

        MizuCard {
            SectionLabel("Testing")
            val appDate = data.today().format(DateTimeFormatter.ofPattern("d MMM yyyy", Locale.getDefault()))
            val shift = if (data.dayOffset > 0) " (+${data.dayOffset} days)" else ""
            Text(
                "Try streaks, ranks and new buddies without waiting a day. App date: $appDate$shift",
                color = MizuColors.Muted, fontSize = 14.sp
            )
            if (vm.canTestPro) {
                SwitchRow(
                    "Mizu Pro", "For testing only. Nothing is charged.", data.proUnlocked, vm::setTestPro
                )
            }
            OutlinedButton(onClick = { vm.nextDay() }, modifier = Modifier.fillMaxWidth()) {
                Text("Jump to next day", color = MizuColors.Aqua)
            }
            if (data.dayOffset > 0) {
                TextButton(onClick = { vm.backToRealDate() }, modifier = Modifier.fillMaxWidth()) {
                    Text("Back to the real date", color = MizuColors.Muted)
                }
            }
        }

        MizuCard {
            SectionLabel("Your data")
            Text(
                "Everything is stored only on this phone. No account, no server.",
                color = MizuColors.Muted, fontSize = 14.sp
            )
            OutlinedButton(onClick = { confirmReset = true }, modifier = Modifier.fillMaxWidth()) {
                Text("Reset all data", color = MizuColors.Red)
            }
        }
    }

    if (confirmReset) {
        AlertDialog(
            onDismissRequest = { confirmReset = false },
            title = { Text("Reset everything?") },
            text = { Text("This deletes your goals, history, streaks and collected buddies. It can't be undone.") },
            confirmButton = {
                TextButton(onClick = { confirmReset = false; vm.resetAll() }) {
                    Text("Reset", color = MizuColors.Red)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmReset = false }) { Text("Cancel") }
            },
            containerColor = MizuColors.Card
        )
    }
}
