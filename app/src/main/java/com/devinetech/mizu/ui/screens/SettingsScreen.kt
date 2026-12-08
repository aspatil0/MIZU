package com.devinetech.mizu.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.material3.Switch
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.devinetech.mizu.BuildConfig
import com.devinetech.mizu.R
import com.devinetech.mizu.cloud.SyncStatus
import com.devinetech.mizu.data.AppData
import com.devinetech.mizu.data.AppIcon
import com.devinetech.mizu.data.AppLanguage
import com.devinetech.mizu.data.AppMode
import com.devinetech.mizu.data.AppStyle
import com.devinetech.mizu.data.AppTheme
import com.devinetech.mizu.data.activeStyle
import com.devinetech.mizu.data.progressOn
import com.devinetech.mizu.ui.focus.blurb
import com.devinetech.mizu.ui.focus.title
import com.devinetech.mizu.data.Buddy
import com.devinetech.mizu.data.CHOOSABLE_ICONS
import com.devinetech.mizu.data.FillTheme
import com.devinetech.mizu.data.HEALTH_NOTE
import com.devinetech.mizu.data.LivingState
import com.devinetech.mizu.data.PRIVACY_URL
import com.devinetech.mizu.data.Premium
import com.devinetech.mizu.data.Targets
import com.devinetech.mizu.data.activeInterval
import com.devinetech.mizu.data.activeTheme
import com.devinetech.mizu.data.canCreateAccount
import com.devinetech.mizu.data.formatInterval
import com.devinetech.mizu.data.hasAccount
import com.devinetech.mizu.data.iconUnlocked
import com.devinetech.mizu.data.includes
import com.devinetech.mizu.data.isGuest
import com.devinetech.mizu.data.isKid
import com.devinetech.mizu.data.livingOn
import com.devinetech.mizu.data.livingStateFor
import com.devinetech.mizu.data.nameRes
import com.devinetech.mizu.data.neededPlan
import com.devinetech.mizu.data.profileMinAge
import com.devinetech.mizu.data.subRes
import com.devinetech.mizu.data.today
import com.devinetech.mizu.data.todayBuddy
import com.devinetech.mizu.ui.MizuViewModel
import com.devinetech.mizu.ui.components.ChoiceRow
import com.devinetech.mizu.ui.components.GlassSurface
import com.devinetech.mizu.ui.components.GoldTag
import com.devinetech.mizu.ui.components.LivingImage
import com.devinetech.mizu.ui.components.MenuRow
import com.devinetech.mizu.ui.components.MizuCard
import com.devinetech.mizu.ui.components.MizuLogo
import com.devinetech.mizu.ui.components.ScreenHeader
import com.devinetech.mizu.ui.components.SectionLabel
import com.devinetech.mizu.ui.components.slidePage
import com.devinetech.mizu.ui.components.translated
import com.devinetech.mizu.ui.currentAppLanguage
import com.devinetech.mizu.ui.fill.ThemedFill
import com.devinetech.mizu.ui.setAppLanguage
import com.devinetech.mizu.ui.theme.HeadingFont
import com.devinetech.mizu.ui.theme.MizuColors
import com.devinetech.mizu.ui.theme.MizuShapes
import com.devinetech.mizu.ui.theme.Space
import java.time.ZonedDateTime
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
                    Text(stringResource(theme.nameRes), color = MizuColors.Text, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    if (!plan.includes(theme)) GoldTag(theme.neededPlan().label)
                    Text(
                        stringResource(theme.subRes), color = MizuColors.Muted, fontSize = 12.sp, lineHeight = 15.sp,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

/** Settings, and the profile editor it opens. Reminders and Premium are pages of their own. */
@OptIn(ExperimentalLayoutApi::class)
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
    val focus = MizuColors.isFocus

    Column(
        Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .verticalScroll(scroll)
            .padding(Space.screen)
            .navigationBarsPadding(),
        verticalArrangement = Arrangement.spacedBy(Space.l)
    ) {
        ScreenHeader(stringResource(R.string.settings_title), onBack) { if (data.isGuest) GuestChip() }
        if (!data.hasAccount) BackUpCard(data.canCreateAccount, onBackUp)

        if (profile != null) {
            MizuCard {
                SectionLabel(stringResource(R.string.settings_profile))
                Text(profile.name, color = MizuColors.Text, fontSize = 20.sp, fontFamily = HeadingFont, fontWeight = FontWeight.Bold)
                Text(
                    stringResource(
                        R.string.settings_profile_line, profile.age, profile.heightCm, profile.weightKg.toString(),
                        stringResource(profile.activity.nameRes)
                    ),
                    color = MizuColors.Muted
                )
                val water = stringResource(
                    R.string.settings_water, String.format(Locale.US, "%.1f", Targets.waterMl(profile) / 1000f)
                )
                val kidMode = stringResource(R.string.settings_kid_mode)
                val goalName = stringResource(profile.goal.nameRes)
                Text(
                    buildString {
                        append(water)
                        if (!profile.isKid) append(" · ${Targets.kcal(profile)} kcal · $goalName")
                        else append(" · $kidMode")
                    },
                    color = MizuColors.Link, fontWeight = FontWeight.Bold
                )
                Button(
                    onClick = onEdit,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                    shape = MizuShapes.Control,
                    colors = ButtonDefaults.buttonColors(containerColor = MizuColors.Button, contentColor = MizuColors.OnButton)
                ) { Text(stringResource(R.string.settings_edit_goals), fontWeight = FontWeight.Bold) }
            }
        }

        MizuCard {
            SectionLabel(stringResource(R.string.settings_look))
            // Switching is instant and keeps everything: only the look changes.
            Text(stringResource(R.string.settings_style), color = MizuColors.Text, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            val styleNames = AppStyle.entries.associateWith { it.title() }
            ChoiceRow(AppStyle.entries, data.activeStyle, { styleNames.getValue(it) }, vm::setStyle)
            Text(data.activeStyle.blurb(), color = MizuColors.Muted, fontSize = 13.sp, lineHeight = 18.sp)
            Text(stringResource(R.string.settings_theme), color = MizuColors.Text, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            val themes = listOf(AppTheme.SYSTEM, AppTheme.LIGHT, AppTheme.DARK)
            val themeNames = themes.associateWith { stringResource(it.nameRes) }
            ChoiceRow(themes, data.appTheme, { themeNames.getValue(it) }, vm::setAppTheme)
            // The quote under the Streak Calendar's record card is Pro's.
            if (focus) {
                Row(
                    Modifier.fillMaxWidth().toggleable(
                        value = data.showQuotes, role = Role.Switch, onValueChange = { vm.setShowQuotes(it) }
                    ),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        stringResource(R.string.cal_show_quotes), modifier = Modifier.weight(1f),
                        color = MizuColors.Text, fontSize = 16.sp, fontWeight = FontWeight.Bold
                    )
                    Switch(checked = data.showQuotes, onCheckedChange = null)
                }
                Text(stringResource(R.string.settings_quotes_note), color = MizuColors.Muted, fontSize = 13.sp, lineHeight = 18.sp)
            }
        }

        LanguageCard()
        AppIconCard(data, vm)
        // Mizu's moods and the fill themes belong to Playful's characters.
        if (!focus) MizuCard {
            SectionLabel(stringResource(R.string.settings_moods))
            Row(
                Modifier.fillMaxWidth().toggleable(
                    value = data.showSadMoods, role = Role.Switch, onValueChange = { vm.setShowSadMoods(it) }
                ),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    stringResource(R.string.settings_sad_moods), modifier = Modifier.weight(1f),
                    color = MizuColors.Text, fontSize = 16.sp, fontWeight = FontWeight.Bold
                )
                Switch(checked = data.showSadMoods, onCheckedChange = null)
            }
            Text(stringResource(R.string.settings_sad_moods_note), color = MizuColors.Muted, fontSize = 13.sp, lineHeight = 18.sp)
        }

        if (!focus) MizuCard {
            SectionLabel(stringResource(R.string.settings_fill))
            Text(
                stringResource(R.string.settings_fill_text),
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
                    Page.ACCOUNT.icon, Page.ACCOUNT.title,
                    sync?.let { translated(it.label) } ?: data.account?.email ?: stringResource(R.string.settings_saved_on_phone)
                ) { onPage(Page.ACCOUNT) }
                HorizontalDivider(Modifier.padding(horizontal = Space.l), color = MizuColors.Line)
                MenuRow(
                    Page.REMINDERS.icon, stringResource(R.string.settings_reminders),
                    if (data.reminders.enabled) {
                        stringResource(R.string.settings_reminders_on, formatInterval(data.activeInterval))
                    } else {
                        stringResource(R.string.settings_reminders_off)
                    }
                ) { onPage(Page.REMINDERS) }
                HorizontalDivider(Modifier.padding(horizontal = Space.l), color = MizuColors.Line)
                MenuRow(
                    Page.PREMIUM.icon, stringResource(R.string.settings_premium),
                    if (data.premium == Premium.NONE) stringResource(R.string.settings_premium_unlock)
                    else stringResource(R.string.settings_premium_active, data.premium.label)
                ) { onPage(Page.PREMIUM) }
                HorizontalDivider(Modifier.padding(horizontal = Space.l), color = MizuColors.Line)
                // Focus hides the island (it's kept for Playful).
                if (!focus) {
                    MenuRow(Page.ISLAND.icon, Page.ISLAND.title, stringResource(R.string.settings_island_sub)) { onPage(Page.ISLAND) }
                    HorizontalDivider(Modifier.padding(horizontal = Space.l), color = MizuColors.Line)
                }
                MenuRow(Page.GUIDE.icon, Page.GUIDE.title, stringResource(R.string.settings_guide_again)) {
                    onPage(Page.GUIDE)
                }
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
            if (BuildConfig.DEBUG) {
                // Shows one Living icon state whatever the time. Leave the app to see the launcher change.
                Text(
                    "Living icon: " + (data.livingTest?.name?.lowercase() ?: "follows the time") +
                        ". Leave the app to update the launcher icon.",
                    color = MizuColors.Muted, fontSize = 14.sp
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(Space.s), verticalArrangement = Arrangement.spacedBy(Space.s)) {
                    (listOf<LivingState?>(null) + LivingState.entries).forEach { state ->
                        OutlinedButton(onClick = { vm.setLivingTest(state) }) {
                            Text(
                                state?.name?.lowercase() ?: "auto",
                                color = if (data.livingTest == state) MizuColors.Link else MizuColors.Muted,
                                fontWeight = if (data.livingTest == state) FontWeight.Bold else FontWeight.Normal
                            )
                        }
                    }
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
            SectionLabel(stringResource(R.string.settings_your_data))
            Text(
                stringResource(R.string.settings_saved_only),
                color = MizuColors.Muted, fontSize = 14.sp
            )
            OutlinedButton(onClick = { confirmReset = true }, modifier = Modifier.fillMaxWidth()) {
                Text(
                    stringResource(if (data.isGuest) R.string.settings_leave_guest else R.string.settings_reset_all),
                    color = MizuColors.Red
                )
            }
        }

        // Guests never see sign-up, so this is the only place they can find the policy.
        MizuCard {
            SectionLabel(stringResource(R.string.settings_about))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.m)) {
                MizuLogo(Modifier.size(56.dp))
                Column {
                    Text(
                        "Mizu", color = MizuColors.Text, fontSize = 22.sp, fontFamily = HeadingFont,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        stringResource(R.string.about_version, BuildConfig.VERSION_NAME, BuildConfig.VERSION_CODE),
                        color = MizuColors.Muted, fontSize = 13.sp
                    )
                }
            }
            Text(HEALTH_NOTE, color = MizuColors.Muted, fontSize = 14.sp, lineHeight = 20.sp)
            TextButton(onClick = { runCatching { links.openUri(PRIVACY_URL) } }) { // does nothing if there's no browser
                Text(stringResource(R.string.settings_read_privacy), color = MizuColors.Link, fontWeight = FontWeight.Bold)
            }
        }
    }

    if (confirmReset) {
        AlertDialog(
            onDismissRequest = { confirmReset = false },
            icon = {
                Icon(Icons.Filled.Warning, contentDescription = stringResource(R.string.settings_warning), tint = MizuColors.Red)
            },
            title = { Text(stringResource(R.string.settings_reset_title)) },
            text = {
                val stays = stringResource(R.string.settings_reset_package, data.premium.label)
                Text(
                    stringResource(R.string.settings_reset_text) +
                        if (data.premium != Premium.NONE) " $stays" else ""
                )
            },
            confirmButton = {
                TextButton(onClick = { confirmReset = false; vm.resetAll() }) {
                    Text(stringResource(R.string.settings_delete_everything), color = MizuColors.Red)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmReset = false }) { Text(stringResource(R.string.cancel)) }
            },
            containerColor = MizuColors.Card
        )
    }
}

/** Settings > App icon: Classic, Sparkle (7-day streak) and Golden (Legend), and the mood icon. */
@Composable
private fun AppIconCard(data: AppData, vm: MizuViewModel) {
    MizuCard {
        SectionLabel(stringResource(R.string.icon_title))
        Row(
            Modifier.fillMaxWidth().toggleable(value = data.livingOn, role = Role.Switch, onValueChange = { vm.setLivingIcon(it) }),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Space.m)
        ) {
            LivingImage(livingStateFor(data, ZonedDateTime.now()), Modifier.size(48.dp))
            Text(
                stringResource(R.string.icon_living), modifier = Modifier.weight(1f),
                color = MizuColors.Text, fontSize = 16.sp, fontWeight = FontWeight.Bold
            )
            Switch(checked = data.livingOn, onCheckedChange = null)
        }
        Text(stringResource(R.string.icon_living_note), color = MizuColors.Muted, fontSize = 13.sp, lineHeight = 18.sp)
        Row(horizontalArrangement = Arrangement.spacedBy(Space.s)) {
            CHOOSABLE_ICONS.forEach { icon ->
                IconChoice(icon, chosen = !data.livingOn && !data.progressOn && data.appIcon == icon, unlocked = data.iconUnlocked(icon), Modifier.weight(1f)) {
                    vm.setAppIcon(icon)
                }
            }
        }
        Text(stringResource(R.string.icon_when), color = MizuColors.Muted, fontSize = 13.sp, lineHeight = 18.sp)
        // The default icon's ring can follow today's water instead (off unless turned on).
        Row(
            Modifier.fillMaxWidth().toggleable(value = data.progressOn, role = Role.Switch, onValueChange = { vm.setProgressIcon(it) }),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                stringResource(R.string.icon_progress), modifier = Modifier.weight(1f),
                color = MizuColors.Text, fontSize = 16.sp, fontWeight = FontWeight.Bold
            )
            Switch(checked = data.progressOn, onCheckedChange = null)
        }
        Text(stringResource(R.string.icon_progress_note), color = MizuColors.Muted, fontSize = 13.sp, lineHeight = 18.sp)
        // The Living icon has its own evening states, so the mood icon only applies without it.
        if (!data.livingOn && !data.progressOn) Row(
            Modifier.fillMaxWidth().toggleable(value = data.moodIcon, role = Role.Switch, onValueChange = { vm.setMoodIcon(it) }),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                stringResource(R.string.icon_mood), modifier = Modifier.weight(1f),
                color = MizuColors.Text, fontSize = 16.sp, fontWeight = FontWeight.Bold
            )
            Switch(checked = data.moodIcon, onCheckedChange = null)
        }
        if (!data.livingOn && !data.progressOn) {
            Text(stringResource(R.string.icon_mood_note), color = MizuColors.Muted, fontSize = 13.sp, lineHeight = 18.sp)
        }
    }
}

@Composable
private fun IconChoice(icon: AppIcon, chosen: Boolean, unlocked: Boolean, modifier: Modifier, onChoose: () -> Unit) {
    val name = stringResource(
        when (icon) {
            AppIcon.SPARKLE -> R.string.icon_sparkle
            AppIcon.GOLDEN -> R.string.icon_golden
            AppIcon.MIZU -> R.string.icon_mizu
            else -> R.string.icon_classic
        }
    )
    val lock = when (icon) {
        AppIcon.SPARKLE -> stringResource(R.string.icon_sparkle_lock)
        AppIcon.GOLDEN -> stringResource(R.string.icon_golden_lock)
        else -> ""
    }
    val label = when {
        !unlocked -> stringResource(R.string.icon_locked, name, lock)
        chosen -> stringResource(R.string.icon_chosen, name)
        else -> name
    }
    Surface(
        selected = chosen,
        enabled = unlocked,
        onClick = onChoose,
        modifier = modifier.semantics(mergeDescendants = true) {
            contentDescription = label
            role = Role.RadioButton
        },
        shape = MizuShapes.Control,
        color = if (chosen) MizuColors.CardHi else MizuColors.Inset,
        border = BorderStroke(if (chosen) 2.dp else 1.dp, if (chosen) MizuColors.Accent else MizuColors.Line)
    ) {
        Column(
            Modifier.padding(Space.s).clearAndSetSemantics {},
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Space.xs)
        ) {
            // The default icon is Focus's drop in a ring: its background is a separate layer.
            Box(Modifier.size(56.dp).clip(CircleShape)) {
            if (icon == AppIcon.CLASSIC) Image(
                painterResource(R.drawable.ic_focus_bg), contentDescription = null, modifier = Modifier.size(56.dp)
            )
            Image(
                painterResource(
                    when (icon) {
                        AppIcon.SPARKLE -> R.drawable.ic_launcher_fg_sparkle
                        AppIcon.GOLDEN -> R.drawable.ic_launcher_fg_golden
                        AppIcon.CLASSIC -> R.drawable.ic_focus_fg
                        else -> R.drawable.ic_launcher_fg
                    }
                ),
                contentDescription = null,
                // The picture has a margin for the launcher's mask: zoom past it, like a launcher does.
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .graphicsLayer {
                        scaleX = 1.5f
                        scaleY = 1.5f
                        alpha = if (unlocked) 1f else 0.45f
                    }
            )
            }
            Text(name, color = MizuColors.Text, fontSize = 14.sp, fontWeight = FontWeight.Bold, maxLines = 1)
            if (!unlocked) {
                Text(
                    "🔒 $lock", color = MizuColors.Muted, fontSize = 11.sp, lineHeight = 14.sp,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

/** The app's language. Choosing one restarts the screen in it. */
@Composable
private fun LanguageCard() {
    val current = remember { currentAppLanguage() }
    val phone = stringResource(R.string.settings_language_phone)
    MizuCard {
        SectionLabel(stringResource(R.string.settings_language))
        ChoiceRow(AppLanguage.entries, current, { if (it == AppLanguage.SYSTEM) phone else it.nativeName }) {
            if (it != current) setAppLanguage(it)
        }
        Text(stringResource(R.string.settings_language_note), color = MizuColors.Muted, fontSize = 13.sp, lineHeight = 18.sp)
    }
}

