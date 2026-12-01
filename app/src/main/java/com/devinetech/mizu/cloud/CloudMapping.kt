package com.devinetech.mizu.cloud

import com.devinetech.mizu.data.Activity
import com.devinetech.mizu.data.AppData
import com.devinetech.mizu.data.Climate
import com.devinetech.mizu.data.DayLog
import com.devinetech.mizu.data.Goal
import com.devinetech.mizu.data.Profile
import com.devinetech.mizu.data.ReminderSettings
import com.devinetech.mizu.data.Sex
import com.devinetech.mizu.data.bestStreak
import com.devinetech.mizu.data.hydrationMl
import com.devinetech.mizu.data.isDone
import com.devinetech.mizu.data.points
import com.devinetech.mizu.data.streak
import com.devinetech.mizu.data.todayBuddy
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
        "appTheme" to appTheme.name
    ),
    "premium" to premium.name,
    "stats" to mapOf(
        "currentStreak" to streak().days.toLong(),
        "bestStreak" to bestStreak().toLong(),
        "totalMl" to days.values.sumOf { it.hydrationMl.toLong() }
    ),
    "collected" to collected,
    "buddyDates" to buddyDates,
    "badges" to badgeDates,
    "currentBuddy" to todayBuddy().id,
    "lastSyncAt" to now
)
