package com.devinetech.mizu.ui

import com.devinetech.mizu.data.asksFeeling
import com.devinetech.mizu.data.forest
import com.devinetech.mizu.data.dropToCelebrate
import com.devinetech.mizu.ui.drops.DropUnlock
import com.devinetech.mizu.data.moriMoment
import com.devinetech.mizu.data.coinState
import com.devinetech.mizu.data.coinNews
import com.devinetech.mizu.data.coinBackfillToShow
import androidx.compose.ui.res.pluralStringResource
import com.devinetech.mizu.ui.components.rememberHaptics
import com.devinetech.mizu.ui.mori.MoriActions
import com.devinetech.mizu.ui.mori.MoriMoment
import com.devinetech.mizu.ui.mori.MoriNameScreen
import com.devinetech.mizu.ui.mori.MoriScreen
import com.devinetech.mizu.ui.mori.MoriShopActions
import com.devinetech.mizu.ui.mori.MoriShopScreen
import com.devinetech.mizu.ui.mori.CoinToast
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.animation.fadeIn
import androidx.compose.ui.Alignment
import androidx.compose.ui.unit.dp
import com.devinetech.mizu.ui.focus.FeelingSheet
import com.devinetech.mizu.ui.screens.AppearanceScreen
import com.devinetech.mizu.ui.calendar.CalendarActions
import com.devinetech.mizu.ui.calendar.StreakCalendarScreen
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.fadeOut
import androidx.compose.animation.core.tween
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.devinetech.mizu.R
import com.devinetech.mizu.cloud.CloudError
import com.devinetech.mizu.data.AppData
import com.devinetech.mizu.data.AppStyle
import com.devinetech.mizu.data.Buddies
import com.devinetech.mizu.data.Vessels
import com.devinetech.mizu.data.badgeDef
import com.devinetech.mizu.data.badgesWaiting
import com.devinetech.mizu.ui.badges.BadgeSummaryDialog
import com.devinetech.mizu.ui.badges.BadgeUnlockDialog
import com.devinetech.mizu.data.DayLog
import com.devinetech.mizu.data.MealType
import com.devinetech.mizu.data.Nudge
import com.devinetech.mizu.data.StartStep
import com.devinetech.mizu.data.UpdateKind
import com.devinetech.mizu.data.badgeToAnnounce
import com.devinetech.mizu.data.canCreateAccount
import com.devinetech.mizu.data.hasAccount
import com.devinetech.mizu.data.isFocus
import com.devinetech.mizu.data.legendPerks
import com.devinetech.mizu.data.legendsCardToShow
import com.devinetech.mizu.ui.screens.LegendsWaitingCard
import com.devinetech.mizu.ui.screens.PremiumWelcome
import com.devinetech.mizu.data.nextNudge
import com.devinetech.mizu.data.nudgeText
import com.devinetech.mizu.data.startStep
import com.devinetech.mizu.data.todayBuddy
import com.devinetech.mizu.data.todayLog
import com.devinetech.mizu.data.updates
import com.devinetech.mizu.data.widgetState
import com.devinetech.mizu.ui.characters.LocalGoldenSkins
import com.devinetech.mizu.ui.components.BottomBar
import com.devinetech.mizu.ui.components.BottomTab
import com.devinetech.mizu.ui.components.HomeSkeleton
import com.devinetech.mizu.ui.components.mizuBackdrop
import com.devinetech.mizu.ui.components.slidePage
import com.devinetech.mizu.ui.components.text
import com.devinetech.mizu.ui.components.translated
import com.devinetech.mizu.ui.focus.CrewActions
import com.devinetech.mizu.ui.focus.ProGoalReached
import com.devinetech.mizu.data.goalMoment
import com.devinetech.mizu.ui.focus.FocusGoals
import com.devinetech.mizu.ui.focus.FocusHome
import com.devinetech.mizu.ui.focus.FocusInsights
import com.devinetech.mizu.ui.island.IslandActions
import com.devinetech.mizu.ui.island.IslandScreen
import com.devinetech.mizu.ui.island.IslandSettingsActions
import com.devinetech.mizu.ui.island.IslandSettingsScreen
import com.devinetech.mizu.ui.screens.AccountActions
import com.devinetech.mizu.ui.screens.AccountScreen
import com.devinetech.mizu.ui.screens.AddWaterSheet
import com.devinetech.mizu.ui.screens.BackUpPromptScreen
import com.devinetech.mizu.ui.screens.BackedUpScreen
import com.devinetech.mizu.ui.screens.BoardActions
import com.devinetech.mizu.ui.screens.BuddyReveal
import com.devinetech.mizu.ui.screens.CodeEntry
import com.devinetech.mizu.ui.screens.CrewScreen
import com.devinetech.mizu.ui.screens.FinishSignUpScreen
import com.devinetech.mizu.ui.screens.GuestWarningDialog
import com.devinetech.mizu.ui.screens.GuideScreen
import com.devinetech.mizu.ui.screens.HomeActions
import com.devinetech.mizu.ui.screens.HomeScreen
import com.devinetech.mizu.ui.screens.LeaderboardScreen
import com.devinetech.mizu.ui.screens.LockedDojo
import com.devinetech.mizu.ui.screens.LoginScreen
import com.devinetech.mizu.ui.screens.MealsScreen
import com.devinetech.mizu.ui.screens.MenuDrawer
import com.devinetech.mizu.ui.screens.NudgeDialog
import com.devinetech.mizu.ui.screens.Page
import com.devinetech.mizu.ui.screens.Paywall
import com.devinetech.mizu.ui.screens.PremiumNeedsAccountDialog
import com.devinetech.mizu.ui.screens.PremiumScreen
import com.devinetech.mizu.ui.screens.ProfileFlow
import com.devinetech.mizu.ui.screens.ProfileScreen
import com.devinetech.mizu.ui.screens.RanksScreen
import com.devinetech.mizu.ui.screens.ReminderIntro
import com.devinetech.mizu.ui.screens.RemindersScreen
import com.devinetech.mizu.ui.screens.SettingsScreen
import com.devinetech.mizu.ui.screens.SignUpFlow
import com.devinetech.mizu.ui.screens.SplashOverlay
import com.devinetech.mizu.ui.screens.UpdatesSheet
import com.devinetech.mizu.ui.screens.UpgradeFlow
import com.devinetech.mizu.ui.screens.WaterPromptDialog
import com.devinetech.mizu.ui.screens.WelcomeFlow
import com.devinetech.mizu.ui.screens.rememberNotificationAccess
import com.devinetech.mizu.ui.theme.MizuColors
import com.devinetech.mizu.widget.MizuWidget
import java.time.Duration
import java.time.LocalDateTime
import java.time.ZonedDateTime
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun MizuApp(vm: MizuViewModel, showSplash: Boolean = false) {
    var splash by rememberSaveable { mutableStateOf(showSplash) }
    var paywall by rememberSaveable { mutableStateOf(false) }
    var codeEntry by rememberSaveable { mutableStateOf(false) }
    var accountInfo by rememberSaveable { mutableStateOf(false) }
    var backUpPage by rememberSaveable { mutableStateOf(BackUpPage.NONE) }
    var backUpEmail by rememberSaveable { mutableStateOf("") }
    var premiumNeedsAccount by rememberSaveable { mutableStateOf(false) }
    var nudge by rememberSaveable { mutableStateOf<Nudge?>(null) }
    var nudged by rememberSaveable { mutableStateOf(false) } // at most one each time the app opens
    var pageRequest by rememberSaveable { mutableStateOf<Page?>(null) }
    // "View in Crew" after a Drop Legend unlocks: the Crew tab, with that legend's showroom.
    var crewRequest by rememberSaveable { mutableStateOf<String?>(null) }
    val state by vm.data.collectAsStateWithLifecycle()

    val openBackUp: (BackUpPage) -> Unit = { page ->
        paywall = false
        premiumNeedsAccount = false
        nudge = null
        vm.clearAccountResult()
        if (page == BackUpPage.NONE || vm.cloudConfigured) backUpPage = page else accountInfo = true
    }
    // Backs up a guest's progress, from wherever they choose to.
    val backUp: () -> Unit = {
        backUpEmail = ""
        openBackUp(BackUpPage.CREATE)
    }
    // Otherwise the page would open again after logging out and becoming a guest.
    val hasAccount = state?.hasAccount == true
    LaunchedEffect(hasAccount) { if (hasAccount) backUpPage = BackUpPage.NONE }

    CompositionLocalProvider(LocalGoldenSkins provides (state?.premium?.legendPerks == true)) {
        Surface(Modifier.fillMaxSize().mizuBackdrop(), color = Color.Transparent, contentColor = MizuColors.Text) {
            val d = state
            if (d == null) HomeSkeleton(Modifier.systemBarsPadding())
            else when (d.startStep) {
                StartStep.WELCOME -> NewUser(d.introSeen, vm, onUnavailable = { accountInfo = true })
                StartStep.FINISH_SIGN_UP -> {
                    val work by vm.accountWork.collectAsStateWithLifecycle()
                    FinishSignUpScreen(
                        work, vm::retryProfile,
                        onCancel = {
                            backUpPage = BackUpPage.NONE
                            vm.cancelSignUp()
                        },
                        hasProgress = d.profile != null
                    )
                }
                StartStep.COMPLETE_PROFILE -> {
                    val work by vm.accountWork.collectAsStateWithLifecycle()
                    ProfileFlow(
                        work, forAccount = true, onSubmit = vm::completeProfile,
                        onTooYoung = vm::deleteUnfinished, onClose = vm::leaveUnfinished, onLook = vm::chooseLook,
                        startStyle = vm.introStyle
                    )
                }
                StartStep.BACKED_UP -> BackedUpScreen(onContinue = vm::backedUpSeen)
                StartStep.PROFILE -> ProfileFlow(
                    AccountWork.Idle, forAccount = false, onSubmit = vm::saveProfile,
                    onTooYoung = {}, onClose = vm::backToWelcome, onLook = vm::chooseLook,
                    startStyle = vm.introStyle
                )
                StartStep.CHOOSE_MODE, StartStep.HOME -> {
                    val work by vm.accountWork.collectAsStateWithLifecycle()
                    // Keeps the open tab and pages for when they come back.
                    val saved = rememberSaveableStateHolder()
                    AnimatedContent(
                        targetState = if (d.canCreateAccount) backUpPage else BackUpPage.NONE,
                        transitionSpec = { slidePage(forward = targetState > initialState) },
                        label = "backUp"
                    ) { page ->
                        val profile = d.profile
                        when {
                            page == BackUpPage.CREATE && profile != null -> UpgradeFlow(
                                profile, work, vm::signUp, vm::clearAccountResult,
                                onLogin = {
                                    backUpEmail = it
                                    openBackUp(BackUpPage.LOGIN)
                                },
                                onClose = { openBackUp(BackUpPage.NONE) }
                            )
                            page == BackUpPage.LOGIN -> LoginScreen(
                                work, backUpEmail, vm::logIn, vm::resetPassword, vm::clearAccountResult,
                                onSignUp = { openBackUp(BackUpPage.CREATE) },
                                onClose = { openBackUp(BackUpPage.NONE) },
                                hasProgress = true
                            )
                            d.startStep == StartStep.CHOOSE_MODE -> BackUpPromptScreen(
                                d.canCreateAccount,
                                onCreate = backUp,
                                onLogin = {
                                    backUpEmail = ""
                                    openBackUp(BackUpPage.LOGIN)
                                },
                                onGuest = vm::startGuest
                            )
                            else -> saved.SaveableStateProvider("main") {
                                MainShell(
                                    d, vm,
                                    onPro = { paywall = true },
                                    onCode = { if (d.hasAccount) codeEntry = true else premiumNeedsAccount = true },
                                    onBackUp = backUp,
                                    pageRequest = pageRequest,
                                    onPageRequestDone = { pageRequest = null },
                                    crewRequest = crewRequest,
                                    onCrewRequestDone = { crewRequest = null }
                                )
                            }
                        }
                    }
                }
            }
            AnimatedVisibility(
                visible = splash,
                enter = EnterTransition.None,
                exit = fadeOut(tween(380)) + scaleOut(tween(380), targetScale = 1.12f)
            ) { SplashOverlay(onFinished = { splash = false }) }
        }
        if (splash) return@CompositionLocalProvider // dialogs would appear on top of it

        if (accountInfo) CloudNotConfigured { accountInfo = false }

        val d = state
        // Reminders and celebrations wait until Home is open.
        val home = d?.takeIf { it.startStep == StartStep.HOME && backUpPage == BackUpPage.NONE }
        if (home != null && d != null && !d.reminderIntroSeen && d.pendingReveals.isEmpty() && !d.badgesWaiting) {
            val access = rememberNotificationAccess()
            // After a restore, reminders can be on before this phone has permission to show them.
            if (d.reminders.enabled && access.granted) {
                LaunchedEffect(Unit) { vm.reminderIntroShown() }
            } else {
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
            if (paywall) Paywall(
                d, vm,
                onCode = { if (d.hasAccount) codeEntry = true else premiumNeedsAccount = true },
                onClose = { paywall = false },
                onAccountNeeded = { premiumNeedsAccount = true },
                onPromo = {
                    paywall = false
                    if (d.hasAccount) pageRequest = Page.PROMO else premiumNeedsAccount = true
                }
            )
            if (premiumNeedsAccount) PremiumNeedsAccountDialog(
                d.canCreateAccount, onCreate = backUp, onDismiss = { premiumNeedsAccount = false }
            )
            if (codeEntry) CodeEntry(d, vm, onClose = {
                codeEntry = false
                paywall = false
            })
        }
        // A new package can award buddies. They wait until its own celebration has closed.
        if (paywall || codeEntry) return@CompositionLocalProvider

        // Premium just unlocked here (bought, or a promo code redeemed in the Play Store): "Welcome,
        // Legend." comes straight away, before anything else.
        if (d?.profile != null && d.startStep == StartStep.HOME && d.premiumWelcome) {
            PremiumWelcome(onDone = vm::premiumWelcomeSeen)
            return@CompositionLocalProvider
        }

        home?.pendingReveals?.firstOrNull()?.let { id ->
            // Pro celebrates Drop Legends instead: the buddy stays collected, its reveal is passed over.
            if (home.isFocus) LaunchedEffect(home.pendingReveals) { vm.revealsShownQuietly() }
            // The key restarts the animation when several buddies are waiting.
            else key(id, home.pendingReveals.size) {
                BuddyReveal(Buddies.byId(id), home, onDismiss = vm::revealShown)
            }
        }

        // Pro: a Drop Legend unlocked, with its rarity's effect, then its card.
        val dropUnlock = home?.takeIf { it.isFocus && it.pendingReveals.isEmpty() }?.dropToCelebrate()
        if (dropUnlock != null) key(dropUnlock.id) {
            DropUnlock(
                dropUnlock,
                onSetActive = {
                    vm.setActiveDrop(dropUnlock)
                    vm.dropCelebrated(dropUnlock)
                },
                onViewCrew = {
                    vm.dropCelebrated(dropUnlock)
                    crewRequest = dropUnlock.id
                },
                onDone = { vm.dropCelebrated(dropUnlock) }
            )
        }

        // New badges come after the buddies: up to three unlock screens, then one summary for the rest.
        if (home != null && home.pendingReveals.isEmpty() && dropUnlock == null) {
            val badge = home.pendingBadges.firstOrNull()
            if (badge != null) {
                val def = badgeDef(badge)
                if (def == null) LaunchedEffect(badge) { vm.badgeShown(badge) }
                else key(badge) {
                    BadgeUnlockDialog(
                        def, home, celebrate = true, onClose = { vm.badgeShown(badge) },
                        more = home.pendingBadges.size > 1 || home.badgeSummary.isNotEmpty()
                    )
                }
            } else if (home.badgeSummary.isNotEmpty()) {
                BadgeSummaryDialog(home.badgeSummary, home, onClose = vm::badgeSummaryShown)
            }
        }

        // Pro, free: all 20 free legends are in, and the next one waits for Premium. At most once a day.
        val legendsWaiting = home?.takeIf { it.pendingReveals.isEmpty() && dropUnlock == null && !it.badgesWaiting }?.legendsCardToShow()
        if (legendsWaiting != null) {
            val price by vm.lifetimePrice.collectAsStateWithLifecycle()
            LaunchedEffect(Unit) { vm.loadLifetimePrice() }
            LegendsWaitingCard(
                legendsWaiting, price,
                onUnlock = {
                    vm.legendsCardShown()
                    paywall = true
                },
                onNotNow = vm::legendsCardShown
            )
        }

        val next = home?.takeIf { it.reminderIntroSeen && !it.badgesWaiting && legendsWaiting == null }?.nextNudge()
        LaunchedEffect(next) {
            if (next != null && !nudged) {
                nudged = true
                nudge = next
                vm.nudgeSeen(next)
            }
        }
        val showing = nudge
        if (showing != null && d != null && d.canCreateAccount) {
            NudgeDialog(d.nudgeText(showing).text(), onCreate = backUp, onDismiss = { nudge = null })
        }
        // Pro's mood check-in, last of all, once nothing else is showing.
        if (home != null && showing == null && home.pendingReveals.isEmpty() && dropUnlock == null && !home.badgesWaiting && home.asksFeeling()) {
            FeelingSheet(onPick = vm::setFeeling)
        }

        // Mori: a milestone's calm moment, then the coins, once the celebrations are done.
        val calm = home?.takeIf { it.isFocus && showing == null && it.pendingReveals.isEmpty() && dropUnlock == null && !it.badgesWaiting }
        val forest = remember(calm) { calm?.forest() }
        val moment = if (calm != null && forest != null) calm.moriMoment(forest) else null
        if (calm != null && moment != null) MoriMoment(calm, moment, onDone = vm::moriMomentSeen)
        // Coins, after any moment: the one-time summary of past goal days first, then "+1 coin · Goal
        // reached" or "+5 coins · A tree grew". Coins come from coinState (Coins.kt); this only tells.
        val coinState = remember(calm, forest) { if (calm != null && forest != null) calm.coinState(forest = forest) else null }
        val backfill = calm?.coinBackfillToShow ?: 0
        val news = if (calm != null && coinState != null && moment == null) calm.coinNews(coinState) else null
        val toastText = when {
            moment != null || calm == null -> null
            backfill > 0 -> pluralStringResource(R.plurals.coins_backfill, backfill, backfill)
            news != null && !news.isEmpty -> {
                val why = when {
                    news.trees == 0 -> stringResource(R.string.coins_toast_goal)
                    news.goals > 0 -> stringResource(R.string.coins_toast_both)
                    news.trees == 1 -> stringResource(R.string.coins_toast_tree)
                    else -> pluralStringResource(R.plurals.coins_toast_trees, news.trees, news.trees)
                }
                pluralStringResource(R.plurals.coins_toast, news.coins, news.coins, why)
            }
            else -> null
        }
        var toast by remember { mutableStateOf<String?>(null) }
        val haptics = rememberHaptics()
        LaunchedEffect(toastText) {
            if (toastText != null) {
                haptics.tick()
                toast = toastText
                vm.coinsSeen()
            }
        }
        // Its own timer: marking the coins seen clears [toastText], which mustn't cut this short.
        LaunchedEffect(toast) {
            if (toast != null) {
                delay(2800)
                toast = null
            }
        }
        AnimatedVisibility(
            visible = toast != null, enter = fadeIn(tween(300)), exit = fadeOut(tween(300)),
            modifier = Modifier.fillMaxSize().navigationBarsPadding()
        ) {
            Box(Modifier.fillMaxSize().padding(bottom = 92.dp), contentAlignment = Alignment.BottomCenter) {
                toast?.let { CoinToast(it) }
            }
        }
    }
}

/** The pages a guest can back up from. Their order decides which way they slide. */
private enum class BackUpPage { NONE, CREATE, LOGIN }

private enum class NewUserPage { WELCOME, LOGIN, SIGN_UP }

/** The guide and the Welcome screen, with login or sign-up on top of them. */
@Composable
private fun NewUser(introSeen: Boolean, vm: MizuViewModel, onUnavailable: () -> Unit) {
    var page by rememberSaveable { mutableStateOf(NewUserPage.WELCOME) }
    // Carried over when sign-up finds that the email already has an account.
    var email by rememberSaveable { mutableStateOf("") }
    var guestWarning by rememberSaveable { mutableStateOf(false) }
    val work by vm.accountWork.collectAsStateWithLifecycle()

    fun open(next: NewUserPage) {
        vm.clearAccountResult()
        if (next == NewUserPage.WELCOME || vm.cloudConfigured) page = next else onUnavailable()
    }

    AnimatedContent(
        targetState = page,
        transitionSpec = { slidePage(forward = targetState > initialState) },
        label = "newUser"
    ) { shown ->
        when (shown) {
            NewUserPage.SIGN_UP -> SignUpFlow(
                work = work,
                onSubmit = vm::signUp,
                onEdit = vm::clearAccountResult,
                onLogin = {
                    email = it
                    open(NewUserPage.LOGIN)
                },
                onGuest = vm::startGuest,
                onClose = { open(NewUserPage.WELCOME) },
                onLook = vm::chooseLook,
                startStyle = vm.introStyle
            )
            NewUserPage.LOGIN -> LoginScreen(
                work = work,
                startEmail = email,
                onLogin = vm::logIn,
                onForgot = vm::resetPassword,
                onEdit = vm::clearAccountResult,
                onSignUp = { open(NewUserPage.SIGN_UP) },
                onClose = { open(NewUserPage.WELCOME) }
            )
            NewUserPage.WELCOME -> WelcomeFlow(
                introSeen = introSeen,
                onIntroDone = vm::introDone,
                onCreate = { open(NewUserPage.SIGN_UP) },
                onLogin = {
                    email = ""
                    open(NewUserPage.LOGIN)
                },
                onGuest = { guestWarning = true },
                onStyle = { vm.introStyle = it }
            )
        }
    }

    if (guestWarning) {
        GuestWarningDialog(
            canCreate = true, // their age isn't known yet: sign-up checks it
            onCreate = {
                guestWarning = false
                open(NewUserPage.SIGN_UP)
            },
            onGuest = {
                guestWarning = false
                vm.startGuest()
            },
            onDismiss = { guestWarning = false }
        )
    }
}

/** Shown if the app was built without Firebase's file. */
@Composable
private fun CloudNotConfigured(onClose: () -> Unit) = AlertDialog(
    onDismissRequest = onClose,
    containerColor = MizuColors.Sheet,
    title = { Text(translated(CloudError.NOT_CONFIGURED.message)) },
    text = { Text(stringResource(R.string.cloud_nc_text)) },
    confirmButton = { TextButton(onClick = onClose) { Text(stringResource(R.string.got_it), fontWeight = FontWeight.Bold) } }
)

/**
 * The tabs, in the app's language. Pro has five (Today, Stats, Mori, Crew and You); Playful has
 * four (Home, Island, Goals and Profile).
 */
@Composable
private fun tabs(focus: Boolean): List<BottomTab> = if (focus) listOf(
    BottomTab(stringResource(R.string.tab_today), painterResource(R.drawable.sym_home)),
    BottomTab(stringResource(R.string.tab_stats), painterResource(R.drawable.sym_insights)),
    BottomTab(stringResource(R.string.tab_mori), painterResource(R.drawable.sym_forest)),
    BottomTab(stringResource(R.string.tab_crew), painterResource(R.drawable.sym_badge_dojo)),
    BottomTab(stringResource(R.string.tab_me), painterResource(R.drawable.sym_profile))
) else listOf(
    BottomTab(stringResource(R.string.tab_home), Icons.Filled.Home),
    BottomTab(stringResource(R.string.tab_island), Icons.Filled.Place),
    BottomTab(stringResource(R.string.tab_goals), Icons.Filled.Star),
    BottomTab(stringResource(R.string.tab_profile), Icons.Filled.Person)
)

/** The island in Playful, and Insights in Focus. */
private const val ISLAND_TAB = 1

/** Mori, Pro's forest. Playful has no Mori tab. */
private const val MORI_TAB = 2

/** Goals in Playful, Crew in Pro. */
private fun goalsTab(focus: Boolean) = if (focus) 3 else 2

/** The same tab in the other style, after switching: Mori, which Playful hasn't got, goes Home. */
private fun tabAfterSwitch(tab: Int, focus: Boolean): Int =
    if (focus) when (tab) { 2 -> 3; 3 -> 4; else -> tab }
    else when (tab) { MORI_TAB -> 0; 3 -> 2; 4 -> 3; else -> tab }

/** Where the app is: the tabs, or the page on top of them. [depth] decides which way it slides. */
private data class Place(val page: Page?, val depth: Int)

@Composable
private fun MainShell(
    d: AppData, vm: MizuViewModel, onPro: () -> Unit, onCode: () -> Unit, onBackUp: () -> Unit,
    pageRequest: Page? = null, onPageRequestDone: () -> Unit = {},
    crewRequest: String? = null, onCrewRequestDone: () -> Unit = {}
) {
    var tab by rememberSaveable { mutableIntStateOf(0) }
    // Switching style keeps the same place: Pro has a tab (Mori) that Playful hasn't.
    var tabsFocus by rememberSaveable { mutableStateOf(d.isFocus) }
    if (tabsFocus != d.isFocus) {
        tab = tabAfterSwitch(tab, d.isFocus)
        tabsFocus = d.isFocus
    }
    // Pages opened on top of the tabs, newest last. Back closes them one at a time.
    var pages by rememberSaveable { mutableStateOf(arrayListOf<Page>()) }
    var adding by rememberSaveable { mutableStateOf(false) }
    var addingCustom by rememberSaveable { mutableStateOf(false) }
    var showUpdates by rememberSaveable { mutableStateOf(false) }
    val drawer = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val log = d.todayLog()

    val open: (Page) -> Unit = { page -> if (pages.lastOrNull() != page) pages = ArrayList(pages + page) }
    val back: () -> Unit = { pages = ArrayList(pages.dropLast(1)) }
    // A page asked for from outside the tabs, such as "Edit goal" on Pro's celebration.
    // The legend whose showroom Crew opens with, after "View in Crew".
    var crewOpen by rememberSaveable { mutableStateOf<String?>(null) }
    LaunchedEffect(crewRequest) {
        if (crewRequest != null) {
            pages = arrayListOf()
            tab = goalsTab(true)
            crewOpen = crewRequest
            onCrewRequestDone()
        }
    }
    LaunchedEffect(pageRequest) {
        if (pageRequest != null) {
            open(pageRequest)
            onPageRequestDone()
        }
    }

    val widgetShows = remember(d) { widgetState(d, ZonedDateTime.now()) }
    val appContext = LocalContext.current.applicationContext
    LaunchedEffect(widgetShows) { MizuWidget.refresh(appContext) }
    val badgeDay = remember(d) { d.badgeToAnnounce(System.currentTimeMillis()) }
    LaunchedEffect(badgeDay) { if (badgeDay != null) vm.announceBadge() }
    val mealToOpen by vm.mealToOpen.collectAsStateWithLifecycle()
    LaunchedEffect(mealToOpen) { if (mealToOpen != null) open(Page.MEALS) }

    LaunchedEffect(Unit) {
        while (true) {
            val now = LocalDateTime.now()
            val midnight = now.toLocalDate().plusDays(1).atStartOfDay()
            delay(Duration.between(now, midnight).toMillis() + 1000)
            vm.ensureToday()
        }
    }
    LaunchedEffect(log == null) { if (log == null) vm.ensureToday() }

    BackHandler(enabled = tab != 0 && pages.isEmpty()) { tab = 0 }
    BackHandler(enabled = pages.isNotEmpty(), onBack = back)
    BackHandler(enabled = drawer.isOpen) { scope.launch { drawer.close() } }

    ModalNavigationDrawer(
        drawerState = drawer,
        // Swiping to open it would get in the way of the rows and cards that scroll sideways.
        gesturesEnabled = drawer.isOpen,
        scrimColor = MizuColors.Scrim,
        drawerContent = {
            MenuDrawer(d) { page ->
                scope.launch { drawer.close() }
                open(page)
            }
        }
    ) {
        // Remembers each screen's scroll position while another one covers it.
        val saved = rememberSaveableStateHolder()
        AnimatedContent(
            targetState = Place(pages.lastOrNull(), pages.size),
            transitionSpec = { slidePage(forward = targetState.depth > initialState.depth) },
            contentKey = { it.page },
            label = "pages"
        ) { place ->
            saved.SaveableStateProvider(place.page?.name ?: "tabs") {
                if (place.page != null) {
                    PageContent(place.page, d, log, vm, mealToOpen, open, back, onPro, onCode, onBackUp)
                } else {
                    Scaffold(
                        containerColor = Color.Transparent,
                        contentColor = MizuColors.Text,
                        bottomBar = {
                            BottomBar(
                                tabs(d.isFocus), tab, { tab = it }, onAdd = { adding = true },
                                onAddLong = if (d.isFocus) ({
                                    addingCustom = true
                                    adding = true
                                }) else null
                            )
                        }
                    ) { padding ->
                        val actions = HomeActions(
                            onMenu = { scope.launch { drawer.open() } },
                            onBell = { showUpdates = true },
                            onMeals = { open(Page.MEALS) },
                            onGoals = { tab = goalsTab(d.isFocus) },
                            onMori = { tab = MORI_TAB },
                            onDropHeroShown = vm::dropHeroShown,
                            onCoins = { open(Page.COINS) },
                            onIsland = { tab = ISLAND_TAB },
                            onAdd = { drink, ml -> vm.addWater(drink, ml) },
                            onUndo = vm::undoWater,
                            onMealAdd = { type, name, kcal, protein -> vm.addMeal(type, name, kcal, protein) },
                            onMealRemove = { vm.removeMeal(it) },
                            onComebackSeen = vm::comebackSeen,
                            onWidgetPromptSeen = vm::widgetPromptSeen,
                            onSecret = vm::foundSecret,
                            onCustomAdd = {
                                addingCustom = true
                                adding = true
                            },
                            onTryFocus = { vm.setStyle(AppStyle.FOCUS) },
                            onKeepPlayful = vm::keepPlayful,
                            onStreak = { open(Page.CALENDAR) },
                            onTryStyle = vm::setStyle,
                            onStyleNoteClosed = vm::closeStyleNote
                        )
                        val islandActions = remember(vm) { IslandActions(vm::setIslandCrew, vm::islandGrowthSeen, vm::islandStorySeen) }
                        val crewActions = remember(vm) {
                            CrewActions(
                                vm::setActiveVessel, onSeen = vm::crewSeen, onLeague = { open(Page.DOJO) },
                                onSetDrop = vm::setActiveDrop, onDropSeen = vm::dropSeen
                            )
                        }
                        val moriActions = remember(vm) {
                            MoriActions(
                                onShop = { open(Page.MORI_SHOP) },
                                onCoins = { open(Page.COINS) },
                                onName = {
                                    vm.moriNaming = it
                                    open(Page.MORI_NAME)
                                },
                                onHomeLand = vm::setHomeLand,
                                onTipSeen = vm::moriTipSeen
                            )
                        }
                        Tabs(tab, d, log, actions, islandActions, crewActions, moriActions, open, onPro, padding, crewOpen)
                    }
                }
            }
        }
    }

    if (adding) AddWaterSheet(
        onAdd = { drink, ml -> vm.addWater(drink, ml) },
        onDismiss = {
            adding = false
            addingCustom = false
        },
        focusAmount = addingCustom
    )
    if (showUpdates) UpdatesSheet(
        updates = d.updates(),
        onOpen = { kind ->
            showUpdates = false
            when (kind) {
                UpdateKind.GOAL -> adding = true
                UpdateKind.STREAK -> tab = goalsTab(d.isFocus)
                UpdateKind.MEALS -> open(Page.MEALS)
                UpdateKind.REMINDERS -> open(Page.REMINDERS)
            }
        },
        onDismiss = { showUpdates = false }
    )
}

@Composable
private fun Tabs(
    tab: Int, d: AppData, log: DayLog?, actions: HomeActions, islandActions: IslandActions, crewActions: CrewActions,
    moriActions: MoriActions, onPage: (Page) -> Unit, onPro: () -> Unit, padding: PaddingValues, crewOpen: String? = null
) {
    val saved = rememberSaveableStateHolder()
    AnimatedContent(
        targetState = tab,
        // Tabs slide the way you move along the bar.
        transitionSpec = { slidePage(forward = targetState > initialState) },
        modifier = Modifier.fillMaxSize(),
        label = "tabs"
    ) { shown ->
        saved.SaveableStateProvider(shown) {
            when (shown) {
                0 -> Box(Modifier.fillMaxSize().padding(padding)) {
                    when {
                        log == null -> HomeSkeleton()
                        d.isFocus -> FocusHome(d, log, actions)
                        else -> HomeScreen(d, log, actions)
                    }
                }
                ISLAND_TAB -> if (d.isFocus) {
                    Box(Modifier.fillMaxSize().padding(padding)) { FocusInsights(d, onCalendar = { onPage(Page.CALENDAR) }, onPro = onPro) }
                } else {
                    // Edge to edge: the island is drawn behind the status bar, its chips above the nav bar.
                    IslandScreen(d, islandActions, bottom = PaddingValues(bottom = padding.calculateBottomPadding()))
                }
                MORI_TAB -> Box(Modifier.fillMaxSize().padding(padding)) {
                    if (d.isFocus) MoriScreen(d, moriActions) else RanksScreen(d, onPro)
                }
                3 -> Box(Modifier.fillMaxSize().padding(padding)) {
                    if (d.isFocus) key(crewOpen) { FocusGoals(d, crewActions, startDrop = crewOpen) } else ProfileScreen(d, onPage)
                }
                else -> Box(Modifier.fillMaxSize().padding(padding)) { ProfileScreen(d, onPage) }
            }
        }
    }
}

@Composable
private fun PageContent(
    page: Page, d: AppData, log: DayLog?, vm: MizuViewModel, mealToOpen: MealType?,
    onPage: (Page) -> Unit, onBack: () -> Unit, onPro: () -> Unit, onCode: () -> Unit, onBackUp: () -> Unit
) {
    when (page) {
        Page.MEALS -> {
            val profile = d.profile
            if (log == null || profile == null) HomeSkeleton(Modifier.systemBarsPadding())
            else MealsScreen(profile, log, vm, mealToOpen, vm::mealOpened, onBack)
        }
        Page.CREW -> CrewScreen(d, onPro, onBack)
        Page.DOJO -> if (d.hasAccount) {
            val work by vm.boardWork.collectAsStateWithLifecycle()
            LeaderboardScreen(
                d, work, BoardActions(vm::refreshBoard, vm::setNickname, vm::hideFromBoard), onBack
            )
        } else LockedDojo(d.canCreateAccount, onBackUp, onBack)
        Page.REMINDERS -> RemindersScreen(
            settings = d.reminders,
            buddy = d.todayBuddy(),
            plan = d.premium,
            onPro = onPro,
            onChange = vm::setReminders,
            onTest = vm::sendTestReminder,
            onBack = onBack
        )
        Page.PREMIUM -> {
            var restoreNote by remember { mutableStateOf<String?>(null) }
            val restored = stringResource(R.string.pay_restored)
            val nothing = stringResource(R.string.pay_restore_nothing)
            val noPlay = stringResource(R.string.pay_play_unavailable)
            PremiumScreen(
                d.premium, vm.usesCodes, onCode, onPro, onBack,
                onRestore = {
                    vm.restorePurchases { result ->
                        restoreNote = when (result) {
                            com.devinetech.mizu.billing.RestoreResult.RESTORED -> restored
                            com.devinetech.mizu.billing.RestoreResult.NOTHING -> nothing
                            com.devinetech.mizu.billing.RestoreResult.UNAVAILABLE -> noPlay
                        }
                    }
                },
                restoreNote = restoreNote,
                // Like codes, promo codes need an account, so the package is never lost with the phone.
                onPromo = { if (d.hasAccount) onPage(Page.PROMO) else onCode() }
            )
        }
        Page.SETTINGS -> {
            val sync by vm.syncStatus.collectAsStateWithLifecycle()
            SettingsScreen(d, vm, onBack, onPage, onPro, onBackUp, sync)
        }
        Page.APPEARANCE -> AppearanceScreen(d, vm, onBack, onPro)
        Page.ISLAND -> IslandSettingsScreen(
            d, IslandSettingsActions(vm::setIslandName, vm::setIslandGentle, vm::setIslandNotify), onBack
        )
        Page.CALENDAR -> StreakCalendarScreen(d, CalendarActions(onBack, vm::setShowQuotes))
        Page.MORI_SHOP -> MoriShopScreen(d, MoriShopActions(vm::buyMoriLand, { onPage(Page.COINS) }, vm::buyMoriTree, vm::setMoriTree, onBack, onPremium = onPro))
        Page.COINS -> com.devinetech.mizu.ui.coins.CoinHistoryScreen(d, onBack)
        Page.PROMO -> com.devinetech.mizu.ui.screens.PromoCodeScreen(onBack)
        Page.MORI_NAME -> MoriNameScreen(d, vm.moriNaming, onSave = { vm.setPlotName(vm.moriNaming, it) }, onBack = onBack)
        Page.GUIDE -> GuideScreen(stringResource(R.string.guide_close), stringResource(R.string.guide_done), onClose = onBack)
        Page.ACCOUNT -> {
            val work by vm.accountWork.collectAsStateWithLifecycle()
            val sync by vm.syncStatus.collectAsStateWithLifecycle()
            val actions = AccountActions(
                vm::saveProfile, vm::changePassword, vm::logOut, vm::deleteAccount, vm::clearAccountResult, onBackUp,
                vm::syncNow, vm::reconnect
            )
            AccountScreen(d, work, actions, onBack, sync)
        }
    }
}
