package com.devinetech.mizu.cloud

import com.devinetech.mizu.data.Profile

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
