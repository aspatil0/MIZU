package com.devinetech.mizu.cloud

import com.devinetech.mizu.data.Activity
import com.devinetech.mizu.data.Climate
import com.devinetech.mizu.data.Goal
import com.devinetech.mizu.data.Profile
import com.devinetech.mizu.data.Sex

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
