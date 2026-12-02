package com.devinetech.mizu.data

import com.devinetech.mizu.R
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.IsoFields
import java.util.Locale
import kotlin.random.Random

/*
 * The Dojo's leaderboard. Only account users are on it, and only after choosing a nickname.
 * Nothing else about them is public except their rank, streak and weekly points.
 */

/**
 * The most weekly points anyone can show, so that a cheater can't go higher. firestore.rules has
 * the same limit. The app stops at it too, or the rules would refuse an active user's score.
 */
const val MAX_WEEKLY_POINTS = 2000

const val BOARD_SIZE = 20

/** How long the downloaded leaderboard is used for. */
const val BOARD_CACHE_MS = 60 * 60_000L

// ---------- Points ----------

/** Monday to Sunday, such as "2026-W49". Everyone starts again on Monday. */
fun weekId(date: LocalDate): String = String.format(
    Locale.US, "%d-W%02d", date.get(IsoFields.WEEK_BASED_YEAR), date.get(IsoFields.WEEK_OF_WEEK_BASED_YEAR)
)

/** This week's points so far, from Monday. */
fun AppData.weeklyPoints(today: LocalDate = today()): Int {
    val monday = today.with(DayOfWeek.MONDAY)
    val total = (0L..6L).map { monday.plusDays(it) }
        .filter { it <= today } // the date-jump tool can leave days in the future
        .sumOf { days[it.toString()]?.points() ?: 0 }
    return total.coerceAtMost(MAX_WEEKLY_POINTS)
}

// ---------- Nicknames ----------

/*
 * People choose from these words instead of typing. That keeps real names, phone numbers and
 * insults off the leaderboard. firestore.rules allows only these words, so keep the two the
 * same. Only ever add words, because people's saved nicknames use them.
 */
val NICKNAME_FIRST = listOf(
    "Splashy", "Bubbly", "Breezy", "Sunny", "Lucky", "Happy", "Jolly", "Speedy", "Mighty", "Cosmic",
    "Misty", "Rainy", "Frosty", "Golden", "Sparkly", "Brave", "Calm", "Clever", "Gentle", "Swift"
)
val NICKNAME_SECOND = listOf(
    "Panda", "Otter", "Dolphin", "Turtle", "Koala", "Fox", "Tiger", "Falcon", "Penguin", "Whale",
    "Dragon", "Phoenix", "Comet", "River", "Ocean", "Cloud", "Lotus", "Bamboo", "Pebble", "Wave"
)

private val NICKNAME =
    Regex("(${NICKNAME_FIRST.joinToString("|")}) (${NICKNAME_SECOND.joinToString("|")}) [1-9][0-9]")

fun isNickname(text: String): Boolean = NICKNAME.matches(text)

/** True if a nickname has part of someone's real name in it: Sunny and Lucky are names too. */
fun nicknameShowsName(nickname: String, realName: String): Boolean {
    val words = nickname.lowercase().split(" ")
    return realName.lowercase().split(Regex("[^\\p{L}]+")).any { it.length > 1 && it in words }
}

/** Some different nicknames to choose from. None of them has part of [realName] in it. */
fun nicknameIdeas(realName: String, random: Random, count: Int = 4): List<String> =
    generateSequence { "${NICKNAME_FIRST.random(random)} ${NICKNAME_SECOND.random(random)} ${random.nextInt(10, 100)}" }
        .filterNot { nicknameShowsName(it, realName) }
        .distinct()
        .take(count)
        .toList()

/** Joins the leaderboard, or changes the nickname on it. */
fun AppData.withNickname(nickname: String): AppData =
    if (!isNickname(nickname) || nicknameShowsName(nickname, profile?.name.orEmpty())) this
    else copy(nickname = nickname).withHidden(false)

/**
 * Hiding always deletes the entry, even if this phone doesn't know about one: another phone, or
 * this one before a reinstall, could have added it.
 */
fun AppData.withHidden(hide: Boolean): AppData = copy(hideFromBoard = hide, removeEntry = hide)

// ---------- What's public ----------

/** This user's public entry, or null if they shouldn't be on the leaderboard. */
fun AppData.boardEntry(): BoardEntry? {
    val uid = account?.uid
    if (!canSync || uid == null || hideFromBoard || !isNickname(nickname)) return null
    return BoardEntry(uid, nickname, rankFor(bestStreak()).name, streak().days, weeklyPoints(), weekId(today()))
}

// ---------- The downloaded leaderboard ----------

/** False if it's from another week, or more than an hour old. */
fun AppData.isBoardFresh(now: Long): Boolean =
    // A time in the future means the clock was moved back, so download it again.
    board?.let { it.weekId == weekId(today()) && now - it.fetchedAt in 0 until BOARD_CACHE_MS } == true

/** "Updated 5 min ago", or null if this week's leaderboard hasn't been downloaded. */
fun AppData.boardUpdated(now: Long): Txt? {
    val at = board?.takeIf { it.weekId == weekId(today()) }?.fetchedAt ?: return null
    return when (val minutes = ((now - at) / 60_000).coerceAtLeast(0)) {
        0L -> Txt(R.string.board_just_now)
        in 1L..59L -> Txt(R.string.board_minutes, minutes.toInt())
        else -> Txt(R.string.board_hour)
    }
}

/** @property legend shows the Legend badge. It isn't public, so only users see it on their own row. */
data class Player(
    val id: String, val name: String, val points: Int, val rank: String, val streak: Int,
    val isYou: Boolean, val legend: Boolean = false
)

/**
 * @property top the best players, highest first.
 * @property you set only if this user is on the leaderboard, but not in [top].
 */
data class BoardView(val top: List<Player>, val you: Player?)

/**
 * This user's own row always has their latest points, even if the rest is up to an hour old.
 * It's empty until this week's leaderboard is downloaded, or they'd seem to be in first place.
 */
fun AppData.boardView(): BoardView {
    val current = board?.takeIf { it.weekId == weekId(today()) } ?: return BoardView(emptyList(), null)
    val mine = boardEntry()
    val others = current.entries.filter { it.uid != account?.uid }
    val ranked = (others + listOfNotNull(mine))
        .sortedWith(compareByDescending<BoardEntry> { it.weeklyPoints }.thenBy { it.name })
        .map {
            val isYou = it.uid == mine?.uid
            Player(
                it.uid, it.name, it.weeklyPoints, it.rank, it.streak, isYou,
                legend = isYou && premium.legendPerks
            )
        }
    val top = ranked.take(BOARD_SIZE)
    return BoardView(top, ranked.drop(BOARD_SIZE).firstOrNull { it.isYou })
}
