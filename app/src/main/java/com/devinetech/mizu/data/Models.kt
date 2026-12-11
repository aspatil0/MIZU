package com.devinetech.mizu.data

import kotlinx.serialization.Serializable

@Serializable
enum class Sex(val label: String) { MALE("Male"), FEMALE("Female") }

@Serializable
enum class Goal(val label: String) { LOSE("Lose fat"), MAINTAIN("Stay fit"), BUILD("Gain muscle") }

@Serializable
enum class Activity(val label: String, val sub: String, val factor: Double, val extraWaterMl: Int) {
    LIGHT("Light", "Desk job, little exercise", 1.375, 0),
    MODERATE("Moderate", "Workout 3–4× a week", 1.55, 400),
    INTENSE("Intense", "Daily training or manual work", 1.725, 750)
}

@Serializable
enum class Climate(val label: String, val extraWaterMl: Int) { MILD("Mild", 0), HOT("Hot / humid", 500) }

@Serializable
data class Profile(
    val name: String,
    val age: Int,
    val sex: Sex,
    val heightCm: Int,
    val weightKg: Float,
    val targetWeightKg: Float,
    val goal: Goal,
    val activity: Activity,
    val climate: Climate
)

@Serializable
data class WaterEntry(
    val id: Long,
    val time: Long,
    val drinkId: String,
    val ml: Int,
    val hydrationMl: Int
)

@Serializable
enum class MealType(val label: String) {
    BREAKFAST("Breakfast"), LUNCH("Lunch"), SNACKS("Snacks"), DINNER("Dinner")
}

@Serializable
data class MealEntry(
    val id: Long,
    val time: Long,
    val type: MealType,
    val name: String,
    val kcal: Int,
    val proteinG: Int
)

/** One calendar day. [characterId] is the buddy being filled that day. */
@Serializable
data class DayLog(
    val date: String,                 // ISO yyyy-MM-dd
    val characterId: String,
    val waterGoalMl: Int,
    val kcalGoal: Int,
    val water: List<WaterEntry> = emptyList(),
    val meals: List<MealEntry> = emptyList(),
    /** When the water goal was reached. Cleared if undoing takes the day back below the goal. */
    val goalReachedAt: Long? = null,
    /** The day's buddy has been awarded, so reaching the goal again doesn't celebrate twice. */
    val rewarded: Boolean = false,
    /** Drinks undone in a row since the last one was added. */
    val undosUsed: Int = 0,
    /** Ids of drinks and meals that were undone or removed, so joining copies can't bring them back. */
    val removed: List<Long> = emptyList()
)

/** What fills up on the Today screen. */
@Serializable
enum class FillTheme(val label: String, val sub: String) {
    BUDDY("Buddy", "Fill today's buddy"),
    TREE("Tree", "Grow a sapling"),
    BODY("Body", "Fill like a glass")
}

/** Times are minutes after midnight. [quietDays] uses 1 = Monday to 7 = Sunday. */
@Serializable
data class ReminderSettings(
    val enabled: Boolean = false,
    val intervalMin: Int = 60,
    val startMin: Int = 8 * 60,
    val endMin: Int = 22 * 60,
    val quietDays: List<Int> = emptyList(),
    val mealsEnabled: Boolean = true,
    val breakfastMin: Int = 8 * 60 + 30,
    val lunchMin: Int = 13 * 60,
    val dinnerMin: Int = 19 * 60 + 30,
    val streakSaver: Boolean = true,
    val voice: ReminderVoice = ReminderVoice.ENGLISH
)

/**
 * The language of reminder lines, separate from the app's own language. The lines are in
 * res/values/strings.xml and reminders_<voice>.xml. Never rename a constant: it's saved.
 */
@Serializable
enum class ReminderVoice(val label: String, val sample: String) {
    ENGLISH("English", "Psst, {buddy} saved you the first sip. 💧"),
    HINGLISH("Hinglish", "Ek glass aur, phir streak pakki 🔥"),
    HINDI("हिंदी", "बस एक घूँट? {buddy} की प्यारी सी गुज़ारिश है।"),
    MARATHI("मराठी", "थोडं पाणी पी ना 🥺 {buddy} वाट बघतोय"),

    /** Focus's default: short, direct and respectful, with no emojis (reminders_coach.xml). */
    COACH("Coach", "Hydration check: 1,200 ml to go. A glass now keeps you on track.")
}

@Serializable
enum class AppTheme(val label: String) { LIGHT("Light"), DARK("Dark"), SYSTEM("Match phone") }

/**
 * How the app looks. Focus is clean and minimal, and Playful has the buddies, the island and
 * Mizu's moods. Everything below the screens is shared. Never rename a constant: it's saved.
 * See Style.kt.
 */
@Serializable
enum class AppStyle { FOCUS, PLAYFUL }

/**
 * The packages, smallest first. Each one includes everything in the one before.
 *
 * @property buddies how many buddies can be collected, counting from the first.
 * @property mascot the id of the buddy shown next to the package.
 */
@Serializable
enum class Premium(val label: String, val buddies: Int, val mascot: String, val perks: List<String>) {
    NONE("Free", 20, "mizu", listOf("The first 20 buddies", "The Buddy theme", "Standard reminders")),
    STARTER("Starter", 40, "sprout", listOf("Buddies 1–40", "Tree theme")),
    PRO(
        "Pro", 60, "astro",
        listOf("All 60 buddies", "All fill themes", "Custom reminders", "Discipline score")
    ),
    LEGEND(
        "Legend", 60, "mizu_legend",
        listOf("Everything in Pro", "Golden skins for Legendary buddies", "A Legend badge in the Dojo")
    )
}

/**
 * How this phone's data is kept. NONE means nobody has chosen yet, which includes everyone who
 * used Mizu before accounts existed. They may still have data, so never treat NONE as empty.
 */
@Serializable
enum class AppMode { NONE, GUEST, ACCOUNT }

/** The account this phone uses. The password is never saved. */
@Serializable
data class Account(val uid: String, val email: String, val createdAt: Long)

/**
 * A sign-up that isn't finished, kept so it can carry on if the app closes. The password is
 * never part of it.
 *
 * @property uid set once the account exists. Its profile still has to be saved in the cloud.
 */
@Serializable
data class PendingSignUp(
    val email: String, val profile: Profile, val createdAt: Long, val uid: String? = null
)

/** One person's public leaderboard entry. [name] is always a nickname. See Leaderboard.kt. */
@Serializable
data class BoardEntry(
    val uid: String, val name: String, val rank: String, val streak: Int, val weeklyPoints: Int, val weekId: String
)

/** The last leaderboard that was downloaded. */
@Serializable
data class Board(val weekId: String, val fetchedAt: Long, val entries: List<BoardEntry>)

/** Everything the app stores, saved as one JSON blob on the device. */
@Serializable
data class AppData(
    val profile: Profile? = null,
    val days: Map<String, DayLog> = emptyMap(),
    val collected: List<String> = emptyList(),
    /** Testing only: shifts "today" forward so streaks and unlocks can be tried quickly. */
    val dayOffset: Int = 0,
    /** Buddies collected but not yet celebrated on screen, oldest first. */
    val pendingReveals: List<String> = emptyList(),
    val fillTheme: FillTheme = FillTheme.BUDDY,
    val reminders: ReminderSettings = ReminderSettings(),
    /** Whether the "Can your buddy remind you?" screen has been shown. */
    val reminderIntroSeen: Boolean = false,
    /** The last line used for each kind of reminder, so none repeats twice in a row. */
    val lastReminderLines: Map<String, String> = emptyMap(),
    /** No longer used: the old test switch. Kept so older saves still load. See [premium]. */
    val proUnlocked: Boolean = false,
    /** When the user last answered Yes to "Did you really drink this?". */
    val burstConfirmedAt: Long = 0,
    /** The active package, worked out from [premiumGrants] (Purchases.kt). Only an EntitlementRepository changes it. */
    val premium: Premium = Premium.NONE,
    /** Wrong codes in a row, and when the next code can be tried. */
    val codeFails: Int = 0,
    val codeLockedUntil: Long = 0,
    val appTheme: AppTheme = AppTheme.LIGHT,
    /** Whether a new user has finished the welcome guide. See [startStep]. */
    val introSeen: Boolean = false,
    val mode: AppMode = AppMode.NONE,
    /** Set only when [mode] is ACCOUNT. */
    val account: Account? = null,
    /** See AccountManager. */
    val pendingSignUp: PendingSignUp? = null,
    /** Signed in to an account that has no profile yet. It has to be filled in first. */
    val unfinishedAccount: Account? = null,
    /** Deleting the account has started but isn't finished, so nothing may be uploaded again. */
    val deletingAccount: Boolean = false,
    /** When each buddy and badge was earned, by id. 0 means it isn't known. See withDates. */
    val buddyDates: Map<String, Long> = emptyMap(),
    val badgeDates: Map<String, Long> = emptyMap(),
    /** Whether dates are being kept yet. Anything earned before that has no real date. */
    val datesKept: Boolean = false,
    /** The names of the [Nudge]s already shown. */
    val nudgesSeen: List<String> = emptyList(),
    /** A guest's progress has just been backed up, so say so. */
    val showBackedUp: Boolean = false,
    /** What still has to be uploaded. See Sync.kt. */
    val dirtyDays: Set<String> = emptySet(),
    val dirtyState: Boolean = false,
    /** Goes up with every change that has to be uploaded. */
    val changeCount: Long = 0,
    /** When the profile and settings last changed on any phone. The newest ones win. */
    val profileAt: Long = 0,
    val settingsAt: Long = 0,
    /** When this phone last finished an upload. */
    val lastSyncAt: Long = 0,
    /** The leaderboard nickname. Nobody is on it until they've chosen one. */
    val nickname: String = "",
    val hideFromBoard: Boolean = false,
    val board: Board? = null,
    /** This user's entry as it is in the cloud, or null if there isn't one. */
    val publishedEntry: BoardEntry? = null,
    /** They hid on this phone, and their entry hasn't been deleted yet. See [withHidden]. */
    val removeEntry: Boolean = false,
    /** Settings > Mizu's moods. Off: Mizu never looks sadder than thirsty. See Mood.kt. */
    val showSadMoods: Boolean = true,
    /** The last day a drink brought Mizu back from grey, so it's celebrated once a day at most. */
    val comebackDay: String = "",
    /** That comeback hasn't been shown yet. */
    val pendingComeback: Boolean = false,
    /** "Add Mizu to your home screen" has been shown (it's shown once). */
    val widgetPromptSeen: Boolean = false,
    /** The launcher icon chosen in Settings. See AppIcons.kt. */
    val appIcon: AppIcon = AppIcon.CLASSIC,
    /** Settings > App icon > Mood icon: worried in the evening while the streak is at risk. */
    val moodIcon: Boolean = false,
    /**
     * Settings > App icon > Living icon. Null until someone chooses, so they follow
     * LivingRules.ON_BY_DEFAULT even if that changes in a later version.
     */
    val livingIcon: Boolean? = null,
    /** The badge whose "Mizu is celebrating" notification has been shown. */
    val celebratedBadge: String = "",
    /** Debug builds only (Settings > Testing): shows this Living icon state whatever the time. */
    val livingTest: LivingState? = null,
    /** The island: its name, crew and settings. The island's state itself comes from the day history. */
    val island: Island = Island(),
    /** Found the secret: Mizu tapped 10 times quickly. */
    val secretFound: Boolean = false,
    /** This user's rank on the last leaderboard downloaded each week, by week id. For Podium Splash. */
    val boardRanks: Map<String, Int> = emptyMap(),
    /** Whether the 55 badges have been checked once (existing users get one summary, not a stream of popups). */
    val badgesMigrated: Boolean = false,
    /** Badges earned but not shown on the unlock screen yet, oldest first. */
    val pendingBadges: List<String> = emptyList(),
    /** Badges awarded at the update, for the one-time "You already earned …" screen. */
    val badgeSummary: List<String> = emptyList(),
    /** Focus or Playful. Null until chosen, which includes everyone from before styles. See Style.kt. */
    val style: AppStyle? = null,
    /** Settings > App icon > Progress icon: the icon's ring follows today's water. See AppIcons.kt. */
    val progressIcon: Boolean = false,
    /** Pro's vessel chosen in Crew ("Set as active"), by vessel id. Null fills today's. See ProVessels.kt. */
    val activeVessel: String? = null,
    /** Settings > Appearance > Show discipline quotes (Pro's Streak Calendar). */
    val showQuotes: Boolean = true,
    /**
     * The styles (AppStyle names) someone has used, or turned down when Home suggested them. Home
     * stops suggesting the other style once it's here. Names, so a style from a newer version
     * can't make the save unreadable. See Style.kt.
     */
    val triedStyles: List<String> = emptyList(),
    /**
     * Pro's mood check-in, by day: a Feeling name, or FEELING_SKIPPED. Kept on the phone only:
     * never add it to the cloud copy. See Feelings.kt.
     */
    val feelings: Map<String, String> = emptyMap(),
    /** Settings > Mood check-in. Off until someone turns it on. Phone only, like [feelings]. */
    val feelingCheckIn: Boolean = false,
    /** Pro's crew: how many days each avatar (by id) has been the one Home fills. See CrewProgress.kt. */
    val crewDays: Map<String, Int> = emptyMap(),
    /** Crew avatars (by id) that have been seen since they were collected: no "New" dot. */
    val crewSeen: List<String> = emptyList(),
    /** The last day counted in [crewDays], so a day counts once. Null until the first count. */
    val crewCountedDay: String? = null,
    /**
     * Pro's forest: when it started, and the trees, plots and names chosen. The forest itself is
     * worked out from the day history (see Mori.kt). Syncs as users/{uid}.mori.
     */
    val mori: Mori = Mori(),
    /**
     * Pro's Drop Legends: when they started, what carried over from the old crew, and what's been
     * seen, picked and celebrated. Unlocks come from the day history (see Drops.kt). Syncs as
     * users/{uid}.drops.
     */
    val drops: Drops = Drops(),
    /**
     * Coins (Pro's Today and Mori's shop): what was kept after an undo and what's been announced.
     * The balance comes from goal days, trees and purchases (see Coins.kt). Syncs as users/{uid}.coins.
     */
    val coins: Coins = Coins(),
    /**
     * Why there's a package: each Google Play purchase and each code (see Purchases.kt). [premium]
     * is worked out from these. Syncs as users/{uid}.premiumGrants.
     */
    val premiumGrants: List<PremiumGrant> = emptyList(),
    /**
     * The Play purchases (hashed tokens) this phone's own Play account has shown as owned. Only
     * these can be found refunded here. Stays on this phone: never in the cloud.
     */
    val playSeen: List<String> = emptyList(),
    /**
     * The day (ISO) streak freezes started: the first day Premium was seen. Freezes only apply from
     * here. Syncs as users/{uid}.freezeSince (the earliest wins).
     */
    val freezeSince: String? = null,
    /** The day (ISO) the "Hayate is waiting" card last showed, so it shows at most once a day. Phone only. */
    val legendsCardDay: String? = null,
    /** "Welcome, Legend." is waiting to show: a lifetime purchase (or promo code) just unlocked here. Phone only. */
    val premiumWelcome: Boolean = false
)
