package com.devinetech.mizu.ui

import com.devinetech.mizu.data.CrewAvatar
import com.devinetech.mizu.data.withCrewDay
import com.devinetech.mizu.data.withMoriStart
import com.devinetech.mizu.data.DropLegend
import com.devinetech.mizu.data.withActiveDrop
import com.devinetech.mizu.data.withDropCelebrated
import com.devinetech.mizu.data.withDropSeen
import com.devinetech.mizu.data.withDropsStart
import com.devinetech.mizu.data.withCoinsStart
import com.devinetech.mizu.data.withCoinsSeen
import com.devinetech.mizu.data.coinState
import com.devinetech.mizu.data.MoriLand
import com.devinetech.mizu.data.MoriSpecies
import com.devinetech.mizu.data.buyMori
import com.devinetech.mizu.data.withMoriMomentsSeen
import com.devinetech.mizu.data.withMoriSpecies
import com.devinetech.mizu.data.withMoriTreesSeen
import com.devinetech.mizu.data.withPlotName
import com.devinetech.mizu.data.withHomeLand
import com.devinetech.mizu.data.withFreezeStart
import com.devinetech.mizu.data.withLegendsKept
import com.devinetech.mizu.data.withPremiumWelcomeSeen
import com.devinetech.mizu.data.withLegendsCardShown
import com.devinetech.mizu.data.withMoriTipSeen
import com.devinetech.mizu.data.withCrewSeen
import com.devinetech.mizu.data.Feeling
import com.devinetech.mizu.data.withFeeling
import com.devinetech.mizu.data.LookChoice
import com.devinetech.mizu.data.withLook
import com.devinetech.mizu.data.withStylesTried
import com.devinetech.mizu.data.keepingPlayful
import com.devinetech.mizu.data.withoutTestTools
import android.app.Activity
import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.devinetech.mizu.billing.CodeRedeemer
import com.devinetech.mizu.billing.PurchaseResult
import com.devinetech.mizu.billing.RestoreResult
import com.devinetech.mizu.billing.createEntitlements
import com.devinetech.mizu.cloud.AccountManager
import com.devinetech.mizu.cloud.CloudError
import com.devinetech.mizu.cloud.CloudException
import com.devinetech.mizu.cloud.Clouds
import com.devinetech.mizu.cloud.SyncEngine
import com.devinetech.mizu.cloud.SyncScheduler
import com.devinetech.mizu.cloud.SyncState
import com.devinetech.mizu.cloud.SyncStatus
import com.devinetech.mizu.cloud.syncStatus
import com.devinetech.mizu.data.AppData
import com.devinetech.mizu.data.AppStyle
import com.devinetech.mizu.data.Vessel
import com.devinetech.mizu.data.withActiveVessel
import com.devinetech.mizu.data.withStyle
import com.devinetech.mizu.data.AppIcon
import com.devinetech.mizu.data.AppMode
import com.devinetech.mizu.data.AppTheme
import com.devinetech.mizu.data.Drink
import com.devinetech.mizu.data.FillTheme
import com.devinetech.mizu.data.IslandRules
import com.devinetech.mizu.data.LivingState
import com.devinetech.mizu.data.MealType
import com.devinetech.mizu.data.MizuRepository
import com.devinetech.mizu.data.Nudge
import com.devinetech.mizu.data.Premium
import com.devinetech.mizu.data.Profile
import com.devinetech.mizu.data.RedeemResult
import com.devinetech.mizu.data.ReminderSettings
import com.devinetech.mizu.data.WaterCheck
import com.devinetech.mizu.data.WaterResult
import com.devinetech.mizu.data.afterReset
import com.devinetech.mizu.data.asGuest
import com.devinetech.mizu.data.backToWelcome
import com.devinetech.mizu.data.logMeal
import com.devinetech.mizu.data.needsSync
import com.devinetech.mizu.data.removeMeal
import com.devinetech.mizu.data.todayLog
import com.devinetech.mizu.data.tryLogWater
import com.devinetech.mizu.data.undoWater
import com.devinetech.mizu.data.withHidden
import com.devinetech.mizu.data.withBadgeShown
import com.devinetech.mizu.data.withNewBadges
import com.devinetech.mizu.data.withNickname
import com.devinetech.mizu.data.withNudgeSeen
import com.devinetech.mizu.data.withProfile
import com.devinetech.mizu.data.withStorySeen
import com.devinetech.mizu.data.withToday
import com.devinetech.mizu.data.withUnlocks
import com.devinetech.mizu.icons.IconWorker
import com.devinetech.mizu.icons.LivingIconWorker
import com.devinetech.mizu.icons.LivingIcons
import com.devinetech.mizu.notifications.IslandWorker
import com.devinetech.mizu.notifications.Notifier
import com.devinetech.mizu.notifications.ReminderScheduler
import com.devinetech.mizu.ui.screens.WaterPrompt
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** What's happening with the account, for the screens that use it. */
sealed interface AccountWork {
    data object Idle : AccountWork
    data object Working : AccountWork

    /** Logged in, and downloading everything. [days] is how many so far. */
    data class Restoring(val days: Int) : AccountWork

    data class Failed(val error: CloudError) : AccountWork
    data class Done(val message: String) : AccountWork
}

/** True while something is happening that mustn't be interrupted. */
val AccountWork.isBusy: Boolean get() = this is AccountWork.Working || this is AccountWork.Restoring

private fun syncStatusOf(data: AppData, state: SyncState): SyncStatus? = syncStatus(data, state)

class MizuViewModel(app: Application) : AndroidViewModel(app) {

    private val repo = MizuRepository(app)
    private val entitlements = createEntitlements(app, repo)
    private val cloud = Clouds.create(app)
    private val accounts = AccountManager(repo, cloud)

    /** null while the first read from disk is in flight. */
    val data: StateFlow<AppData?> = repo.data.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    init { ensureToday() }

    /** Call on resume too, so a new day starts after midnight. */
    fun ensureToday() = update { it.withoutTestTools().withToday().withUnlocks().withCrewDay().withMoriStart().withDropsStart().withLegendsKept().withCoinsStart().withFreezeStart() }

    /** A crew avatar was seen (its tile, showroom or unlock): its "New" dot goes. */
    fun crewSeen(avatar: CrewAvatar) = update { it.withCrewSeen(avatar) }

    fun introDone() = update { it.copy(introSeen = true) }

    /**
     * The style picked on the intro's second page, so the sign-up's look step starts on it. Kept in
     * memory only: nothing tried in the intro is saved.
     */
    var introStyle: AppStyle = AppStyle.FOCUS

    fun startGuest() = update { it.asGuest() }

    fun backToWelcome() = update { it.backToWelcome() }

    fun nudgeSeen(nudge: Nudge) = update { it.withNudgeSeen(nudge) }

    fun backedUpSeen() = update { it.copy(showBackedUp = false) }

    /** False if the app was built without Firebase's file. Checking doesn't start Firebase. */
    val cloudConfigured: Boolean by lazy { cloud.isConfigured }

    // ---- Account ----

    private val _accountWork = MutableStateFlow<AccountWork>(AccountWork.Idle)
    val accountWork: StateFlow<AccountWork> = _accountWork

    /**
     * Runs one thing at a time, and ignores extra taps.
     *
     * @param done shown if it works.
     */
    private fun account(done: String? = null, work: suspend () -> CloudError?) {
        if (_accountWork.value.isBusy) return
        _accountWork.value = AccountWork.Working
        viewModelScope.launch {
            val error = work()
            _accountWork.value = when {
                error != null -> AccountWork.Failed(error)
                done != null -> AccountWork.Done(done)
                else -> AccountWork.Idle
            }
        }
    }

    // Must come after _accountWork, which it uses. Properties are set up from top to bottom.
    init {
        viewModelScope.launch {
            if (repo.data.first().pendingSignUp != null) account { accounts.resumeSignUp() }
        }
    }

    fun signUp(email: String, password: String, profile: Profile) =
        account { accounts.signUp(email, password, profile) }

    fun retryProfile() = account { accounts.retryProfile() }

    fun cancelSignUp() = account { accounts.cancelSignUp() }

    fun logIn(email: String, password: String) = account {
        accounts.logIn(email, password) { days -> _accountWork.value = AccountWork.Restoring(days) }
            // The reminder times came back too, so they have to be scheduled on this phone.
            .also { if (it == null) ReminderScheduler.sync(getApplication(), repo.data.first(), restartWater = true) }
            // The package came back with the account; this phone's Play account may own one too.
            .also { if (it == null) viewModelScope.launch { checkPurchases() } }
    }

    fun completeProfile(profile: Profile) = account { accounts.completeProfile(profile) }

    fun leaveUnfinished() = account { accounts.leaveUnfinished() }

    fun deleteUnfinished() = account { accounts.deleteUnfinished() }

    fun resetPassword(email: String) = account(
        "Check your inbox! If that email has an account, we've sent a link to reset its password."
    ) { accounts.resetPassword(email) }

    fun changePassword(current: String, new: String) =
        account("Your password has been changed ✓") { accounts.changePassword(current, new) }

    /** Logs in again after the login stopped working, then uploads what's been waiting. */
    fun reconnect(password: String) = account("You're logged in again ✓") {
        accounts.reconnect(password).also { if (it == null) syncNow() }
    }

    /** @param force logs out even if something couldn't be uploaded, and loses it. */
    fun logOut(force: Boolean) = account { accounts.logOut(force).also { if (it == null) stopReminders() } }

    fun deleteAccount(password: String) =
        account { accounts.deleteAccount(password).also { if (it == null) stopReminders() } }

    /** Forgets the last result, because it no longer applies. */
    fun clearAccountResult() {
        if (!_accountWork.value.isBusy) _accountWork.value = AccountWork.Idle
    }

    private suspend fun stopReminders() {
        SyncScheduler.cancel(getApplication())
        ReminderScheduler.sync(getApplication(), repo.data.first(), restartWater = false)
        Notifier(getApplication(), repo).cancelAll()
    }

    // ---- Sync ----

    private val syncEngine = SyncEngine(repo, cloud)

    /** Null without an account. */
    val syncStatus: StateFlow<SyncStatus?> = combine(repo.data, syncEngine.state) { data, state -> syncStatusOf(data, state) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    /** Uploads now. If that fails, it's tried again once there's internet, even if the app is closed. */
    fun syncNow() {
        viewModelScope.launch { uploadChanges() }
    }

    // ---- Leaderboard ----

    private val _boardWork = MutableStateFlow<AccountWork>(AccountWork.Idle)
    val boardWork: StateFlow<AccountWork> = _boardWork

    /** Does nothing if the last one is less than an hour old. */
    fun refreshBoard() {
        if (_boardWork.value.isBusy) return
        _boardWork.value = AccountWork.Working
        viewModelScope.launch {
            val error = syncEngine.refreshBoard()
            _boardWork.value = if (error == null) AccountWork.Idle else AccountWork.Failed(error)
        }
    }

    fun setNickname(nickname: String) = changeBoard { it.withNickname(nickname) }

    fun hideFromBoard(hide: Boolean) = changeBoard { it.withHidden(hide) }

    /** Uploads straight away: people expect this to happen at once, especially hiding. */
    private fun changeBoard(transform: (AppData) -> AppData) {
        viewModelScope.launch {
            repo.update(transform)
            uploadChanges()
        }
    }

    private suspend fun uploadChanges() {
        if (!repo.data.first().needsSync) return
        if (syncEngine.sync() != null) SyncScheduler.schedule(getApplication(), repo.data.first())
    }

    /**
     * The app is going to the background. Android can stop it before the upload finishes, so
     * it's also scheduled. If this one finishes first, the other has nothing to do.
     */
    fun onBackground() {
        viewModelScope.launch {
            SyncScheduler.schedule(getApplication(), repo.data.first())
            uploadChanges()
        }
    }

    init { uploadWhenChanged() }

    @OptIn(FlowPreview::class)
    private fun uploadWhenChanged() {
        // A few seconds after the last change, so several changes are saved together.
        viewModelScope.launch {
            repo.data.map { it.changeCount }.distinctUntilChanged().debounce(SyncScheduler.DELAY_MS)
                .collect { uploadChanges() }
        }
        // Straight away when today's goal is reached. The first value is just how the app opened.
        viewModelScope.launch {
            repo.data.map { it.todayLog()?.goalReachedAt }.distinctUntilChanged().drop(1)
                .collect { if (it != null) uploadChanges() }
        }
    }

    // Crash reports are on only while someone uses an account. This never touches the cloud for
    // guests, because it does nothing until there's been an account.
    init {
        viewModelScope.launch {
            var wasAccount = false
            repo.data.map { it.mode == AppMode.ACCOUNT }.distinctUntilChanged().collect { isAccount ->
                if (isAccount || wasAccount) {
                    try {
                        cloud.setCrashReports(isAccount)
                    } catch (_: CloudException) {
                        // Reports just stay as they were.
                    }
                }
                wasAccount = isAccount
            }
        }
    }

    fun saveProfile(p: Profile) = update { it.withProfile(p) }

    private val _waterPrompt = MutableStateFlow<WaterPrompt?>(null)

    /** A question or message about the last add, shown over any screen. */
    val waterPrompt: StateFlow<WaterPrompt?> = _waterPrompt

    fun addWater(drink: Drink, ml: Int, confirmed: Boolean = false) {
        viewModelScope.launch {
            var result: WaterResult? = null
            val data = repo.update { d -> d.tryLogWater(drink, ml, confirmed = confirmed).also { result = it }.data }
            when (result?.check) {
                WaterCheck.OK -> {
                    if (result?.crossedWarning == true) _waterPrompt.value = WaterPrompt.TooMuch
                    ReminderScheduler.restartWaterTimer(getApplication(), data)
                }
                WaterCheck.CONFIRM_BURST -> _waterPrompt.value = WaterPrompt.ConfirmBurst(drink, ml)
                WaterCheck.DAILY_CAP -> _waterPrompt.value = WaterPrompt.DailyCap
                WaterCheck.TOO_FAST, null -> Unit // an accidental double tap
            }
        }
    }

    fun confirmWater(prompt: WaterPrompt.ConfirmBurst) {
        _waterPrompt.value = null
        addWater(prompt.drink, prompt.ml, confirmed = true)
    }

    fun dismissWaterPrompt() { _waterPrompt.value = null }

    fun undoWater() = update { it.undoWater() }

    fun addMeal(type: MealType, name: String, kcal: Int, proteinG: Int) =
        update { it.logMeal(type, name, kcal, proteinG) }

    fun removeMeal(id: Long) = update { it.removeMeal(id) }

    fun setAppTheme(theme: AppTheme) = update { it.copy(appTheme = theme) }

    /** Focus or Playful. Only the look changes: everything saved stays as it is. */
    fun setStyle(style: AppStyle) = update { it.withStyle(style) }

    /** Pro's mood check-in: today's answer, or null for a closed sheet. Kept on the phone only. */
    fun setFeeling(feeling: Feeling?) = update { it.withFeeling(feeling) }

    /** Settings > Mood check-in. */
    fun setFeelingCheckIn(on: Boolean) = update { it.copy(feelingCheckIn = on) }

    /** The one-time Pro offer, answered "Keep Playful". */
    fun keepPlayful() = update { it.keepingPlayful() }

    /** Home's "Try our … style" note was closed: it won't suggest [style] again. */
    fun closeStyleNote(style: AppStyle) = update { it.withStylesTried(listOf(style)) }

    /** Settings > Appearance > Show discipline quotes. */
    fun setShowQuotes(on: Boolean) = update { it.copy(showQuotes = on) }

    /** Pro: the vessel Home fills, chosen in Crew. Null goes back to today's vessel. */
    fun setActiveVessel(vessel: Vessel?) = update { it.withActiveVessel(vessel) }

    // ---------- Mori, Pro's forest ----------

    fun buyMoriLand(land: MoriLand) = update { it.buyMori(land) }
    fun buyMoriTree(species: MoriSpecies) = update { it.buyMori(species) }
    fun setMoriTree(species: MoriSpecies) = update { it.withMoriSpecies(species) }
    fun setHomeLand(land: MoriLand) = update { it.withHomeLand(land) }
    fun moriTipSeen() = update { it.withMoriTipSeen() }
    fun setPlotName(land: MoriLand, name: String) = update { it.withPlotName(land, name) }
    fun moriMomentSeen() = update { it.withMoriMomentsSeen() }
    fun moriTreesSeen(trees: Int) = update { it.withMoriTreesSeen(trees) }

    // ---------- Drop Legends ----------

    fun setActiveDrop(legend: DropLegend) = update { it.withActiveDrop(legend) }
    fun dropSeen(legend: DropLegend) = update { it.withDropSeen(legend) }
    fun dropCelebrated(legend: DropLegend) = update { it.withDropCelebrated(legend) }
    /** Every coin so far has been announced (the toast and the chip's count). */
    fun coinsSeen() = update { it.withCoinsSeen(it.coinState()) }

    fun dropHeroShown() = update { if (it.drops.heroShown) it else it.copy(drops = it.drops.copy(heroShown = true)) }

    /** Pro shows Drop Legends instead of the buddies' reveals: those are marked shown, and stay collected. */
    fun revealsShownQuietly() = update { if (it.pendingReveals.isEmpty()) it else it.copy(pendingReveals = emptyList()) }

    /** The plot the naming page names. In memory only, like [introStyle]; it falls back to the first plot. */
    var moriNaming: MoriLand = MoriLand.HOME

    /** The style chosen while setting up a profile, saved just before the profile itself. */
    /** The sign-up's last step: style, light or dark, and the app icon (switched once the app is left). */
    fun chooseLook(choice: LookChoice) {
        update { it.withLook(choice) }
        bookLivingIcon()
    }

    fun setFillTheme(theme: FillTheme) = update { it.copy(fillTheme = theme) }

    fun setShowSadMoods(on: Boolean) = update { it.copy(showSadMoods = on) }

    fun comebackSeen() = update { it.copy(pendingComeback = false) }

    fun widgetPromptSeen() = update { it.copy(widgetPromptSeen = true) }

    /** The launcher shows the new icon when the app leaves the screen (see AppIconSwitcher). */
    fun setAppIcon(icon: AppIcon) {
        // A fixed icon (Sparkle, Golden) turns the Living icon off.
        update { it.copy(appIcon = icon, livingIcon = if (icon == AppIcon.CLASSIC) it.livingIcon else false) }
        bookLivingIcon()
    }

    /** The Living icon starts from Classic, so turning it on also goes back to Classic. */
    fun setLivingIcon(on: Boolean) {
        update {
            it.copy(livingIcon = on, appIcon = if (on) AppIcon.CLASSIC else it.appIcon, progressIcon = if (on) false else it.progressIcon)
        }
        bookLivingIcon()
    }

    /** The progress icon is the default icon with its ring following today, so it turns the Living icon off. */
    fun setProgressIcon(on: Boolean) {
        update {
            it.copy(progressIcon = on, appIcon = if (on) AppIcon.CLASSIC else it.appIcon, livingIcon = if (on) false else it.livingIcon)
        }
        bookLivingIcon()
        if (on) IconWorker.schedule(getApplication())
    }

    /** Debug builds: show one Living icon state whatever the time, or null for the real one. */
    fun setLivingTest(state: LivingState?) {
        update { it.copy(livingTest = state) }
    }

    private fun bookLivingIcon() {
        viewModelScope.launch { LivingIconWorker.schedule(getApplication(), repo.data.first()) }
    }

    fun setIslandCrew(crew: List<String>) = update { it.copy(island = it.island.copy(crew = crew)) }

    fun setIslandName(name: String) = update { it.copy(island = it.island.copy(name = name.take(IslandRules.NAME_MAX))) }

    fun setIslandGentle(on: Boolean) = update { it.copy(island = it.island.copy(gentle = on)) }

    fun setIslandNotify(on: Boolean) = update { it.copy(island = it.island.copy(notify = on)) }

    /** Growth up to [level] has been celebrated. */
    fun islandGrowthSeen(level: Int) = update { it.copy(island = it.island.copy(grownSeen = maxOf(it.island.grownSeen, level))) }

    fun islandStorySeen(key: String) = update { it.withStorySeen(key) }

    /** Posts a new badge's "Mizu is celebrating" notification, once. */
    fun announceBadge() {
        viewModelScope.launch { LivingIcons.announceBadge(getApplication(), notify = false) }
    }

    fun setMoodIcon(on: Boolean) {
        update { it.copy(moodIcon = on) }
        if (on) IconWorker.schedule(getApplication()) else IconWorker.cancel(getApplication())
    }

    // ---- Mizu Premium ----

    /** False once another EntitlementRepository replaces codes. The code screens then disappear. */
    val usesCodes: Boolean get() = entitlements is CodeRedeemer

    fun purchase(activity: Activity, plan: Premium, onResult: (PurchaseResult) -> Unit) {
        viewModelScope.launch {
            val result = runCatching { entitlements.purchase(activity, plan) }
                .getOrElse { if (it is CancellationException) throw it else PurchaseResult.UNAVAILABLE }
            if (result == PurchaseResult.SUCCESS) applyPremiumToReminders()
            onResult(result)
        }
    }

    /** "Restore purchases": asks Google Play what this Play account owns. */
    fun restorePurchases(onResult: (RestoreResult) -> Unit) {
        viewModelScope.launch {
            val before = repo.data.first().premium
            val result = runCatching { entitlements.restore() }
                .getOrElse { if (it is CancellationException) throw it else RestoreResult.UNAVAILABLE }
            if (repo.data.first().premium != before) applyPremiumToReminders()
            onResult(result)
        }
    }

    /** One check at a time: start, resume and login can come together. */
    private val checking = kotlinx.coroutines.sync.Mutex()

    /**
     * Checks the package with the store, quietly: on app start, on every resume (a promo code may
     * have been redeemed in the Play Store meanwhile) and after logging in.
     */
    private suspend fun checkPurchases() {
        if (!checking.tryLock()) return
        try {
            val before = repo.data.first().premium
            runCatching { entitlements.refresh() }.onFailure { if (it is CancellationException) throw it }
            if (repo.data.first().premium != before) applyPremiumToReminders()
        } finally {
            checking.unlock()
        }
    }

    /** Back in front: asks Google Play again (promo codes redeemed in the Play Store arrive here). */
    fun onResumed() {
        viewModelScope.launch { checkPurchases() }
    }

    fun premiumWelcomeSeen() = update { it.withPremiumWelcomeSeen() }

    fun legendsCardShown() = update { it.withLegendsCardShown() }

    /** The lifetime price as Google Play formats it here, once known. Null: no price is shown. */
    private val _lifetimePrice = MutableStateFlow<String?>(null)
    val lifetimePrice: StateFlow<String?> = _lifetimePrice

    fun loadLifetimePrice() {
        if (_lifetimePrice.value != null) return
        viewModelScope.launch {
            _lifetimePrice.value = runCatching { entitlements.lifetimePrice() }
                .getOrElse { if (it is CancellationException) throw it else null }
        }
    }

    fun redeemCode(code: String, onResult: (RedeemResult) -> Unit) {
        val codes = entitlements as? CodeRedeemer ?: return
        viewModelScope.launch {
            val result = codes.redeem(code)
            if (result is RedeemResult.Unlocked) applyPremiumToReminders()
            onResult(result)
        }
    }

    /** Custom intervals depend on the package, so the water timer may have to change. */
    private suspend fun applyPremiumToReminders() =
        ReminderScheduler.sync(getApplication(), repo.data.first(), restartWater = true)

    // ---- Reminders ----

    fun setReminders(settings: ReminderSettings) {
        viewModelScope.launch {
            val before = data.value?.reminders
            val after = repo.update { it.copy(reminders = settings) }
            val restart = before?.enabled != settings.enabled || before.intervalMin != settings.intervalMin
            ReminderScheduler.sync(getApplication(), after, restartWater = restart)
        }
    }

    /** Checks the package, and makes sure the scheduled jobs match the settings. Call when the app opens. */
    fun onAppOpened() {
        viewModelScope.launch {
            checkPurchases()
            // withNewBadges: the first time after the update, existing users' badges are awarded quietly.
            val data = repo.update { it.withToday().withNewBadges(System.currentTimeMillis()) }
            ReminderScheduler.sync(getApplication(), data, restartWater = false)
            LivingIconWorker.schedule(getApplication(), data)
            IslandWorker.schedule(getApplication())
        }
    }

    fun sendTestReminder() {
        viewModelScope.launch {
            Notifier(getApplication(), repo).showWater(repo.update { it.withToday() })
        }
    }

    fun reminderIntroShown() = update { it.copy(reminderIntroSeen = true) }

    private val _mealToOpen = MutableStateFlow<MealType?>(null)

    /** Set when a notification's "+ Meal" button opened the app. */
    val mealToOpen: StateFlow<MealType?> = _mealToOpen

    fun requestMeal(type: MealType) { _mealToOpen.value = type }
    fun mealOpened() { _mealToOpen.value = null }

    /** The oldest waiting celebration has been shown. */
    fun revealShown() = update { it.copy(pendingReveals = it.pendingReveals.drop(1)) }

    /** A new badge's unlock screen has been shown. */
    fun badgeShown(id: String) = update { it.withBadgeShown(id) }

    /** The "You already earned N badges!" screen has been shown. */
    fun badgeSummaryShown() = update { it.copy(badgeSummary = emptyList()) }

    /** Mizu was tapped ten times in a row on Home: the secret badge. */
    fun foundSecret() = update { if (it.secretFound) it else it.copy(secretFound = true).withNewBadges(System.currentTimeMillis()) }

    // ---- Testing helpers. Settings no longer shows them; ensureToday() undoes them. ----
    fun nextDay() = update { it.copy(dayOffset = it.dayOffset + 1).withToday() }

    fun backToRealDate() = update { it.copy(dayOffset = 0).withToday() }

    fun resetAll() {
        viewModelScope.launch {
            repo.update { it.afterReset() }
            stopReminders()
        }
    }

    private fun update(transform: (AppData) -> AppData) {
        viewModelScope.launch { repo.update(transform) }
    }
}
