package com.devinetech.mizu.data

import androidx.annotation.StringRes
import com.devinetech.mizu.R

/** A rank's description. Rank names stay as they are: the leaderboard and its rules use them. */
@StringRes
fun rankPerk(rank: Rank): Int? = if (rank.minStreak == 0) R.string.rank_perk_first else null
