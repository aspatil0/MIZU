package com.devinetech.mizu.data

import androidx.annotation.StringRes
import com.devinetech.mizu.R

/** The badge's name and description in the app's language, or null for a badge without them yet. */
fun badgeText(id: String): Pair<Int, Int>? = when (id) {
    "first_sip" -> R.string.badge_first_sip to R.string.badge_first_sip_desc
    "early_bird" -> R.string.badge_early_bird to R.string.badge_early_bird_desc
    "full_bento" -> R.string.badge_full_bento to R.string.badge_full_bento_desc
    "hydro_hero" -> R.string.badge_hydro_hero to R.string.badge_hydro_hero_desc
    "collector" -> R.string.badge_collector to R.string.badge_collector_desc
    "iron_will" -> R.string.badge_iron_will to R.string.badge_iron_will_desc
    else -> null
}

/** A rank's description. Rank names stay as they are: the leaderboard and its rules use them. */
@StringRes
fun rankPerk(rank: Rank): Int? = if (rank.minStreak == 0) R.string.rank_perk_first else null
