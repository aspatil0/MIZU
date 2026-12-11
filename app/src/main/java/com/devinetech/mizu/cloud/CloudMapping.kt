package com.devinetech.mizu.cloud

import com.devinetech.mizu.data.joinCrewDays
import com.devinetech.mizu.data.Mori
import com.devinetech.mizu.data.Drops
import com.devinetech.mizu.data.Coins
import com.devinetech.mizu.data.coinState
import com.devinetech.mizu.data.joinedWith
import com.devinetech.mizu.data.Island
import com.devinetech.mizu.data.Account
import com.devinetech.mizu.data.Activity
import com.devinetech.mizu.data.AppData
import com.devinetech.mizu.data.AppStyle
import com.devinetech.mizu.data.Vessels
import com.devinetech.mizu.data.BoardEntry
import com.devinetech.mizu.data.Climate
import com.devinetech.mizu.data.DayLog
import com.devinetech.mizu.data.Goal
import com.devinetech.mizu.data.MAX_WEEKLY_POINTS
import com.devinetech.mizu.data.Premium
import com.devinetech.mizu.data.PremiumGrant
import com.devinetech.mizu.data.grants
import com.devinetech.mizu.data.joinGrants
import com.devinetech.mizu.data.withGrants
import com.devinetech.mizu.data.withUnexplained
import com.devinetech.mizu.data.Profile
import com.devinetech.mizu.data.RANKS
import com.devinetech.mizu.data.ReminderSettings
import com.devinetech.mizu.data.Sex
import com.devinetech.mizu.data.bestStreak
import com.devinetech.mizu.data.hydrationMl
import com.devinetech.mizu.data.isDone
import com.devinetech.mizu.data.isNickname
import com.devinetech.mizu.data.mergeDates
import com.devinetech.mizu.data.mergedWith
import com.devinetech.mizu.data.points
import com.devinetech.mizu.data.streak
import com.devinetech.mizu.data.todayBuddy
import com.devinetech.mizu.data.withAccount
import kotlin.math.abs
import kotlinx.serialization.KSerializer
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.longOrNull

/*
 * How data looks in Firestore. Like saved data, it has to keep loading in every later version:
 * only ever add fields, and never rename, remove or change the type of one. firestore.rules
 * checks some of these names, so keep the two the same.
 */

/** Goes up only if the format changes in a way older versions can't read. */
const val CLOUD_SCHEMA = 1

/** The first version of users/{uid}. */
internal fun newUserDoc(user: CloudUser, profile: Profile, createdAt: Long): Map<String, Any> = mapOf(
    "schema" to CLOUD_SCHEMA,
    "profile" to profile.toCloud(user.email, createdAt)
)

internal fun Profile.toCloud(email: String, createdAt: Long): Map<String, Any> = mapOf(
    "name" to name,
    "email" to email,
    "age" to age,
    "sex" to sex.name,
    "heightCm" to heightCm,
    "weightKg" to weightKg.toDouble(),
    "targetWeightKg" to targetWeightKg.toDouble(),
    "goal" to goal.name,
    "activity" to activity.name,
    "climate" to climate.name,
    "createdAt" to createdAt
)

/** Null if the basics are missing. Numbers can come back from Firestore as Long or Double. */
internal fun profileFromCloud(doc: Map<String, Any?>): CloudProfile? {
    val p = doc["profile"] as? Map<*, *> ?: return null
    val weight = (p["weightKg"] as? Number)?.toFloat() ?: return null
    val profile = Profile(
        name = p["name"] as? String ?: return null,
        age = (p["age"] as? Number)?.toInt() ?: return null,
        sex = choice(p["sex"], Sex.MALE),
        heightCm = (p["heightCm"] as? Number)?.toInt() ?: return null,
        weightKg = weight,
        targetWeightKg = (p["targetWeightKg"] as? Number)?.toFloat() ?: weight,
        goal = choice(p["goal"], Goal.MAINTAIN),
        activity = choice(p["activity"], Activity.MODERATE),
        climate = choice(p["climate"], Climate.HOT)
    )
    return CloudProfile(profile, (p["createdAt"] as? Number)?.toLong() ?: 0L)
}

/** A choice this version doesn't know becomes [default], like in saved data. */
internal inline fun <reified T : Enum<T>> choice(value: Any?, default: T): T =
    enumValues<T>().firstOrNull { it.name == value } ?: default

// ---------- Progress ----------

private val json = Json { encodeDefaults = true }

/**
 * Turns saved data into what Firestore stores. Using the same serializers as the phone means
 * that nothing can be left out, including fields added later.
 */
private fun <T> toCloudMap(serializer: KSerializer<T>, value: T): Map<String, Any?> =
    json.encodeToJsonElement(serializer, value).jsonObject.mapValues { it.value.toCloudValue() }

private fun JsonElement.toCloudValue(): Any? = when (this) {
    is JsonNull -> null // must come before JsonPrimitive, which it also is
    is JsonObject -> mapValues { it.value.toCloudValue() }
    is JsonArray -> map { it.toCloudValue() }
    is JsonPrimitive -> if (isString) content else booleanOrNull ?: longOrNull ?: doubleOrNull
}

// Whole numbers are always Long here, because that's how Firestore returns them.

/** One day, with every drink and meal. `goalReached` and `points` are only there to be read. */
internal fun DayLog.toCloud(): Map<String, Any?> =
    toCloudMap(DayLog.serializer(), this) + mapOf("goalReached" to isDone, "points" to points().toLong())

/** Everything in users/{uid} except the profile. */
internal fun AppData.toCloudState(now: Long): Map<String, Any?> = mapOf(
    "settings" to mapOf(
        "reminders" to toCloudMap(ReminderSettings.serializer(), reminders),
        "fillTheme" to fillTheme.name,
        "appTheme" to appTheme.name,
        "nickname" to nickname,
        "hidden" to hideFromBoard,
        "island" to toCloudMap(Island.serializer(), island),
        // Null until chosen, so a phone with an older copy still offers Focus once.
        "style" to style?.name,
        // Pro's chosen vessel, by id; null fills today's.
        "activeVessel" to activeVessel,
        "showQuotes" to showQuotes,
        // Styles tried or turned down (AppStyle names), so the "Try …" note stays gone.
        "triedStyles" to triedStyles
    ),
    "premium" to premium.name,
    // Why there's a package: each Play purchase (a hash of its token) and each code, with when
    // Google Play last said it's owned or gone. Joined, never replaced, so a refund reaches every phone.
    "premiumGrants" to grants.map { toCloudMap(PremiumGrant.serializer(), it) },
    // The day streak freezes started (Premium's first day here): the earliest of any phone's.
    "freezeSince" to freezeSince,
    "stats" to mapOf(
        "currentStreak" to streak().days.toLong(),
        "bestStreak" to bestStreak().toLong(),
        "totalMl" to days.values.sumOf { it.hydrationMl.toLong() }
    ),
    "collected" to collected,
    "buddyDates" to buddyDates,
    // Pro's crew: days each avatar was active, and the ones already seen (no "New" dot).
    "crew" to mapOf("days" to crewDays, "seen" to crewSeen),
    // Pro's forest: only the choices (start, trees and plots picked, purchases, names). The trees
    // themselves are worked out from the days, so a copy can never count one twice.
    "mori" to toCloudMap(Mori.serializer(), mori),
    // Pro's Drop Legends: the start, what carried over, and what's been seen, picked and celebrated.
    // The unlocks come from the days, like the forest.
    "drops" to toCloudMap(Drops.serializer(), drops),
    // Coins: what's saved, plus the balance and the latest history as worked out now (to read only:
    // a join never adds them up, so a coin can't be counted twice).
    "coins" to coinState().let { c ->
        toCloudMap(Coins.serializer(), coins) + mapOf(
            "balance" to c.balance.toLong(), "earned" to c.earned.toLong(), "spent" to c.spent.toLong(),
            "history" to c.history.takeLast(100).map { e ->
                mapOf(
                    "at" to e.at, "date" to e.date.toString(), "reason" to e.reason.name,
                    "amount" to e.amount.toLong(), "item" to e.item, "balance" to e.balance.toLong()
                )
            }
        )
    },
    "badges" to badgeDates,
    "currentBuddy" to todayBuddy().id,
    "lastSyncAt" to now
)

/** All of users/{uid}. */
internal fun AppData.toUserDoc(account: Account, now: Long): Map<String, Any?> = mapOf(
    "schema" to CLOUD_SCHEMA.toLong(),
    "profile" to requireNotNull(profile) { "Account users always have a profile" }
        .toCloud(account.email, account.createdAt),
    "profileAt" to profileAt,
    "settingsAt" to settingsAt
) + toCloudState(now)

// ---------- Reading it back ----------

private val lenientJson = Json {
    ignoreUnknownKeys = true
    coerceInputValues = true
}

private fun Any?.toJson(): JsonElement = when (this) {
    null -> JsonNull
    is String -> JsonPrimitive(this)
    is Boolean -> JsonPrimitive(this)
    // Firestore can return a whole number as a double, for example if it was edited by hand.
    is Double -> if (this % 1.0 == 0.0 && abs(this) < 1e15) JsonPrimitive(toLong()) else JsonPrimitive(this)
    is Number -> JsonPrimitive(this)
    is Map<*, *> -> JsonObject(entries.associate { (key, value) -> key.toString() to value.toJson() })
    is List<*> -> JsonArray(map { it.toJson() })
    else -> JsonNull
}

private fun <T> fromCloud(serializer: KSerializer<T>, value: Any?): T? =
    runCatching { lenientJson.decodeFromJsonElement(serializer, value.toJson()) }.getOrNull()

/** Null if it can't be read, or isn't for [date]. */
internal fun dayFromCloud(date: String, doc: Map<String, Any?>): DayLog? =
    fromCloud(DayLog.serializer(), doc)?.takeIf { it.date == date }

private fun Map<String, Any?>.number(key: String): Long = (this[key] as? Number)?.toLong() ?: 0L

/** The crew's day counts from users/{uid}.crew.days; anything unreadable is left out. */
private fun crewDaysFromCloud(value: Any?): Map<String, Int> {
    val days = (value as? Map<*, *>)?.get("days") as? Map<*, *> ?: return emptyMap()
    return days.entries.mapNotNull { (k, v) -> if (k is String && v is Number) k to v.toInt() else null }.toMap()
}

private fun datesFromCloud(value: Any?): Map<String, Long> {
    if (value !is Map<*, *>) return emptyMap()
    val dates = mutableMapOf<String, Long>()
    for ((id, at) in value) if (id is String && at is Number) dates[id] = at.toLong()
    return dates
}

/** Stops an older app from reading or changing a format it doesn't understand. */
internal fun checkSchema(doc: Map<String, Any?>) {
    if (doc.number("schema") > CLOUD_SCHEMA) throw CloudException(CloudError.UPDATE_NEEDED)
}

/**
 * Adds what's in users/{uid} to this data. Buddies, dates and packages are joined, so none is
 * ever lost. For the profile and settings, the newest wins. When restoring, [preferCloud] always
 * uses the cloud's instead.
 */
internal fun AppData.mergedWithCloud(doc: Map<String, Any?>, preferCloud: Boolean): AppData {
    val cloudProfile = profileFromCloud(doc)?.profile
    val cloudProfileAt = doc.number("profileAt")
    val newerProfile = cloudProfile?.takeIf { preferCloud || cloudProfileAt > profileAt }
    val cloudSettingsAt = doc.number("settingsAt")
    val newerSettings = (doc["settings"] as? Map<*, *>)?.takeIf { preferCloud || cloudSettingsAt > settingsAt }
    val merged = copy(
        profile = newerProfile ?: profile,
        profileAt = if (newerProfile != null) cloudProfileAt else profileAt,
        reminders = newerSettings?.get("reminders")?.let { fromCloud(ReminderSettings.serializer(), it) } ?: reminders,
        fillTheme = if (newerSettings != null) choice(newerSettings["fillTheme"], fillTheme) else fillTheme,
        appTheme = if (newerSettings != null) choice(newerSettings["appTheme"], appTheme) else appTheme,
        // Copies from before styles have none, and one this version doesn't know is ignored.
        style = (newerSettings?.get("style") as? String)?.let { n -> AppStyle.entries.firstOrNull { it.name == n } } ?: style,
        // A newer copy saying null (back to today's) clears it. A copy from before vessels, or an id
        // this version doesn't know, leaves the phone's choice alone.
        activeVessel = when {
            newerSettings == null || !newerSettings.containsKey("activeVessel") -> activeVessel
            else -> when (val id = newerSettings["activeVessel"]) {
                null -> null
                is String -> if (Vessels.byId(id) != null) id else activeVessel
                else -> activeVessel
            }
        },
        nickname = (newerSettings?.get("nickname") as? String)?.takeIf { it.isEmpty() || isNickname(it) } ?: nickname,
        hideFromBoard = newerSettings?.get("hidden") as? Boolean ?: hideFromBoard,
        showQuotes = newerSettings?.get("showQuotes") as? Boolean ?: showQuotes,
        // Joined, whichever copy is newer: a style tried on either phone counts as tried.
        triedStyles = (triedStyles + ((doc["settings"] as? Map<*, *>)?.get("triedStyles") as? List<*>).orEmpty()
            .filterIsInstance<String>()).distinct(),
        // Growth already celebrated is never celebrated again, whichever copy is newer.
        island = newerSettings?.get("island")?.let { fromCloud(Island.serializer(), it) }
            ?.let { it.copy(grownSeen = maxOf(it.grownSeen, island.grownSeen), seen = (island.seen + it.seen).distinct().takeLast(30)) }
            ?: island,
        settingsAt = if (newerSettings != null) cloudSettingsAt else settingsAt,
        collected = ((doc["collected"] as? List<*>).orEmpty().filterIsInstance<String>() + collected).distinct(),
        buddyDates = mergeDates(buddyDates, datesFromCloud(doc["buddyDates"])),
        // Joined whichever copy is newer: the higher day count wins, and seen stays seen.
        crewDays = joinCrewDays(crewDays, crewDaysFromCloud(doc["crew"])),
        crewSeen = (crewSeen + ((doc["crew"] as? Map<*, *>)?.get("seen") as? List<*>).orEmpty().filterIsInstance<String>()).distinct(),
        // Joined whichever copy is newer: every choice, purchase and celebration is kept.
        mori = doc["mori"]?.let { fromCloud(Mori.serializer(), it) }?.let { mori.joinedWith(it) } ?: mori,
        drops = doc["drops"]?.let { fromCloud(Drops.serializer(), it) }?.let { drops.joinedWith(it) } ?: drops,
        coins = doc["coins"]?.let { fromCloud(Coins.serializer(), it) }?.let { coins.joinedWith(it) } ?: coins,
        badgeDates = mergeDates(badgeDates, datesFromCloud(doc["badges"])),
        freezeSince = listOfNotNull(freezeSince, (doc["freezeSince"] as? String)?.takeIf { runCatching { java.time.LocalDate.parse(it) }.isSuccess })
            .minOrNull(),
        datesKept = true
    )
    // The package comes from both copies' grants joined: a purchase or code on either phone
    // counts, and a refund either phone saw ends that purchase everywhere.
    return merged.withGrants(joinGrants(grants, grantsFromCloud(doc)))
}

/**
 * The cloud copy's grants. A package they don't explain (a copy from before grants were kept, or
 * one an older version of the app wrote) counts as from a code.
 */
internal fun grantsFromCloud(doc: Map<String, Any?>): List<PremiumGrant> = withUnexplained(
    (doc["premiumGrants"] as? List<*>).orEmpty().mapNotNull { fromCloud(PremiumGrant.serializer(), it) },
    choice(doc["premium"], Premium.NONE)
)

/** What to save for a day. If the cloud copy can't be read, it fails rather than replacing it. */
internal fun mergeDay(date: String, local: DayLog, cloud: Map<String, Any?>?): DayLog {
    if (cloud == null) return local
    val other = dayFromCloud(date, cloud) ?: throw CloudException(CloudError.UNKNOWN)
    return local.mergedWith(other)
}

/**
 * What to save in users/{uid}. Account users always have one, so if it's missing, the account
 * was deleted on another phone. This one can stay logged in for a while, but it mustn't bring
 * the data back.
 */
internal fun mergeUser(local: AppData, cloud: Map<String, Any?>?, now: Long): Map<String, Any?> {
    val account = local.account ?: throw CloudException(CloudError.SIGNED_OUT)
    if (cloud == null) throw CloudException(CloudError.SIGNED_OUT)
    checkSchema(cloud)
    return local.mergedWithCloud(cloud, preferCloud = false).toUserDoc(account, now)
}

/**
 * Rebuilds everything from the cloud after logging in. Anything already on the phone is joined
 * with it, then marked to be uploaded.
 */
internal fun AppData.restored(
    account: Account, doc: Map<String, Any?>, cloudDays: Map<String, DayLog>, now: Long
): AppData {
    val profile = profileFromCloud(doc)?.profile ?: throw CloudException(CloudError.UNKNOWN)
    val joined = cloudDays + days.mapValues { (date, day) -> cloudDays[date]?.let { day.mergedWith(it) } ?: day }
    val merged = copy(days = joined).mergedWithCloud(doc, preferCloud = true)
    val next = merged.withAccount(account, profile, now)
    // Opening the account can earn something new, which has to be uploaded too.
    val earned = next.collected != merged.collected || next.buddyDates != merged.buddyDates ||
        next.badgeDates != merged.badgeDates
    return next.copy(
        dirtyDays = next.days.filter { (date, day) -> cloudDays[date] != day }.keys,
        dirtyState = earned || this.profile != null
    )
}

// ---------- Leaderboard ----------

/** Only these five fields are public. firestore.rules refuses any others. */
internal fun BoardEntry.toCloud(): Map<String, Any> = mapOf(
    "name" to name,
    "rank" to rank,
    "streak" to streak.toLong(),
    "weeklyPoints" to weeklyPoints.toLong(),
    "weekId" to weekId
)

/** Null if anything in it isn't allowed, so nothing unexpected is ever shown. */
internal fun boardEntryFromCloud(uid: String, doc: Map<String, Any?>): BoardEntry? {
    val name = (doc["name"] as? String)?.takeIf { isNickname(it) } ?: return null
    val rank = (doc["rank"] as? String)?.takeIf { rank -> RANKS.any { it.name == rank } } ?: return null
    val streak = (doc["streak"] as? Number)?.toInt()?.takeIf { it >= 0 } ?: return null
    val points = (doc["weeklyPoints"] as? Number)?.toInt()?.takeIf { it in 0..MAX_WEEKLY_POINTS } ?: return null
    val week = doc["weekId"] as? String ?: return null
    return BoardEntry(uid, name, rank, streak, points, week)
}

/** Whether users/{uid} says this person is hidden from the leaderboard. */
internal fun isHidden(userDoc: Map<String, Any?>?): Boolean =
    (userDoc?.get("settings") as? Map<*, *>)?.get("hidden") == true
