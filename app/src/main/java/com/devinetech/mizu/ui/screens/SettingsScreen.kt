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
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.devinetech.mizu.BuildConfig
import com.devinetech.mizu.cloud.SyncStatus
import com.devinetech.mizu.data.AppData
import com.devinetech.mizu.data.AppMode
import com.devinetech.mizu.data.AppTheme
import com.devinetech.mizu.data.Buddy
import com.devinetech.mizu.data.FillTheme
import com.devinetech.mizu.data.HEALTH_NOTE
import com.devinetech.mizu.data.PRIVACY_URL
import com.devinetech.mizu.data.Premium
import com.devinetech.mizu.data.Targets
import com.devinetech.mizu.data.activeInterval
import com.devinetech.mizu.data.activeTheme
import com.devinetech.mizu.data.canCreateAccount
import com.devinetech.mizu.data.formatInterval
import com.devinetech.mizu.data.hasAccount
import com.devinetech.mizu.data.includes
import com.devinetech.mizu.data.isGuest
import com.devinetech.mizu.data.isKid
import com.devinetech.mizu.data.neededPlan
import com.devinetech.mizu.data.profileMinAge
import com.devinetech.mizu.data.today
import com.devinetech.mizu.data.todayBuddy
import com.devinetech.mizu.ui.MizuViewModel
import com.devinetech.mizu.ui.components.ChoiceRow
import com.devinetech.mizu.ui.components.GlassSurface
import com.devinetech.mizu.ui.components.GoldTag
import com.devinetech.mizu.ui.components.MenuRow
import com.devinetech.mizu.ui.components.MizuCard
import com.devinetech.mizu.ui.components.ScreenHeader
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
    plan: Premium,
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
                color = if (on) MizuColors.CardHi else MizuColors.Inset,
                border = BorderStroke(if (on) 2.dp else 1.dp, if (on) MizuColors.Accent else MizuColors.Line)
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
                    if (!plan.includes(theme)) GoldTag(theme.neededPlan().label)
                    Text(
                        theme.sub, color = MizuColors.Muted, fontSize = 12.sp, lineHeight = 15.sp,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

/** Settings, and the profile editor it opens. Reminders and Premium are pages of their own. */
@Composable
fun SettingsScreen(
    data: AppData,
    vm: MizuViewModel,
    onBack: () -> Unit,
    onPage: (Page) -> Unit,
    onPlans: () -> Unit,
    onBackUp: () -> Unit = {},
    sync: SyncStatus? = null
) {
    var editing by rememberSaveable { mutableStateOf(false) }
    val scroll = rememberScrollState() // kept here, so going back returns to the same place
    BackHandler(enabled = editing) { editing = false }

    AnimatedContent(
        targetState = editing,
        transitionSpec = { slidePage(forward = targetState) },
        label = "settingsPage"
    ) { edit ->
        val profile = data.profile
        if (edit && profile != null) {
            OnboardingScreen(
                initial = profile,
                onSave = { vm.saveProfile(it); editing = false },
                onCancel = { editing = false },
                minAge = data.profileMinAge
            )
        } else {
            SettingsMain(data, vm, scroll, onBack, onEdit = { editing = true }, onPage = onPage, onPlans = onPlans, onBackUp = onBackUp, sync = sync)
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
    onPage: (Page) -> Unit,
    onPlans: () -> Unit,
    onBackUp: () -> Unit = {},
    sync: SyncStatus? = null
) {
    var confirmReset by remember { mutableStateOf(false) }
    val links = LocalUriHandler.current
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
        ScreenHeader("Settings", onBack) { if (data.isGuest) GuestChip() }
        if (!data.hasAccount) BackUpCard(data.canCreateAccount, onBackUp)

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
                    color = MizuColors.Link, fontWeight = FontWeight.Bold
                )
                Button(
                    onClick = onEdit,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                    shape = MizuShapes.Control,
                    colors = ButtonDefaults.buttonColors(containerColor = MizuColors.Button, contentColor = MizuColors.OnButton)
                ) { Text("Edit goals", fontWeight = FontWeight.Bold) }
            }
        }

        MizuCard {
            SectionLabel("Look")
            ChoiceRow(AppTheme.entries, data.appTheme, { it.label }, vm::setAppTheme)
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
                plan = data.premium,
                onSelect = { if (data.premium.includes(it)) vm.setFillTheme(it) else onPlans() }
            )
        }

        GlassSurface {
            Column {
                MenuRow(
                    Page.ACCOUNT.icon, Page.ACCOUNT.title, sync?.label ?: data.account?.email ?: "Saved only on this phone"
                ) { onPage(Page.ACCOUNT) }
                HorizontalDivider(Modifier.padding(horizontal = Space.l), color = MizuColors.Line)
                MenuRow(
                    Page.REMINDERS.icon, "Reminders",
                    if (data.reminders.enabled) "On, every ${formatInterval(data.activeInterval)}" else "Off"
                ) { onPage(Page.REMINDERS) }
                HorizontalDivider(Modifier.padding(horizontal = Space.l), color = MizuColors.Line)
                MenuRow(
                    Page.PREMIUM.icon, "Premium",
                    if (data.premium == Premium.NONE) "Unlock more buddies, themes and extras"
                    else "${data.premium.label} is active"
                ) { onPage(Page.PREMIUM) }
                HorizontalDivider(Modifier.padding(horizontal = Space.l), color = MizuColors.Line)
                MenuRow(Page.GUIDE.icon, Page.GUIDE.title, "See the welcome guide again") { onPage(Page.GUIDE) }
            }
        }

        // Jumping ahead would let anyone fake a streak, so it's only in debug builds. Someone who
        // already jumped can still get back to the real date in any build.
        if (BuildConfig.DEBUG || data.dayOffset > 0) MizuCard {
            SectionLabel("Testing")
            val appDate = data.today().format(DateTimeFormatter.ofPattern("d MMM yyyy", Locale.getDefault()))
            val shift = if (data.dayOffset > 0) " (+${data.dayOffset} days)" else ""
            Text(
                "Try streaks, ranks and new buddies without waiting a day. App date: $appDate$shift",
                color = MizuColors.Muted, fontSize = 14.sp
            )
            if (BuildConfig.DEBUG) {
                OutlinedButton(onClick = { vm.nextDay() }, modifier = Modifier.fillMaxWidth()) {
                    Text("Jump to next day", color = MizuColors.Link)
                }
            }
            if (data.dayOffset > 0) {
                TextButton(onClick = { vm.backToRealDate() }, modifier = Modifier.fillMaxWidth()) {
                    Text("Back to the real date", color = MizuColors.Muted)
                }
            }
        }

        // Account users can log out or delete their account instead.
        if (data.mode != AppMode.ACCOUNT) MizuCard {
            SectionLabel("Your data")
            Text(
                "Everything is saved only on this phone.",
                color = MizuColors.Muted, fontSize = 14.sp
            )
            OutlinedButton(onClick = { confirmReset = true }, modifier = Modifier.fillMaxWidth()) {
                Text(if (data.isGuest) "Leave guest mode" else "Reset all data", color = MizuColors.Red)
            }
        }

        // Guests never see sign-up, so this is the only place they can find the policy.
        MizuCard {
            SectionLabel("About Mizu")
            Text(HEALTH_NOTE, color = MizuColors.Muted, fontSize = 14.sp, lineHeight = 20.sp)
            TextButton(onClick = { runCatching { links.openUri(PRIVACY_URL) } }) { // does nothing if there's no browser
                Text("Read the Privacy Policy", color = MizuColors.Link, fontWeight = FontWeight.Bold)
            }
        }
    }

    if (confirmReset) {
        AlertDialog(
            onDismissRequest = { confirmReset = false },
            icon = { Icon(Icons.Filled.Warning, contentDescription = "Warning", tint = MizuColors.Red) },
            title = { Text("Delete all your progress?") },
            text = {
                Text(
                    "This permanently deletes your goals, water history, meals, streaks, badges and buddies. " +
                        "There's no backup, so nobody can get them back." +
                        if (data.premium != Premium.NONE) " Your ${data.premium.label} package stays." else ""
                )
            },
            confirmButton = {
                TextButton(onClick = { confirmReset = false; vm.resetAll() }) {
                    Text("Delete everything", color = MizuColors.Red)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmReset = false }) { Text("Cancel") }
            },
            containerColor = MizuColors.Card
        )
    }
}
