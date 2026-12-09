package com.devinetech.mizu.data

import java.time.LocalDate

/*
 * Pro's optional mood check-in: after the third drink of the day, a small sheet asks "How are you
 * feeling?". It's off until turned on (AppData.feelingCheckIn), asks at most once a day, and is kept
 * on the phone only: AppData.feelings is never sent to the cloud (it isn't in Sync.kt's parts or
 * CloudMapping), and the daily log, which is synced, doesn't hold it.
 */

/** The four faces, happiest first. Saved by name, so never rename one. */
enum class Feeling { GREAT, GOOD, OKAY, LOW }

/** Saved for a day when the sheet was closed without an answer, so it isn't asked again that day. */
const val FEELING_SKIPPED = "SKIP"

/** How many drinks today before the check-in is offered. */
const val FEELING_AFTER_DRINKS = 3

/** What someone said they felt on [date], or null (not asked, or skipped). */
fun AppData.feelingOn(date: LocalDate): Feeling? =
    feelings[date.toString()]?.let { name -> Feeling.entries.firstOrNull { it.name == name } }

/** Whether to ask now: Pro, turned on, the third drink is in, and today hasn't been asked yet. */
fun AppData.asksFeeling(): Boolean =
    feelingCheckIn && isFocus && (todayLog()?.water?.size ?: 0) >= FEELING_AFTER_DRINKS && todayKey() !in feelings

/** Today's answer, or [FEELING_SKIPPED] for a closed sheet. Only today's entry changes. */
fun AppData.withFeeling(feeling: Feeling?): AppData =
    copy(feelings = feelings + (todayKey() to (feeling?.name ?: FEELING_SKIPPED)))
