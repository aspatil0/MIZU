package com.devinetech.mizu.data

import com.devinetech.mizu.R

/** What Mizu says in each mood, on Home. */
fun MizuMood.line(): Txt = Txt(
    when (this) {
        MizuMood.OVERJOYED -> R.string.mood_overjoyed
        MizuMood.HAPPY -> R.string.mood_happy
        MizuMood.FINE -> R.string.mood_fine
        MizuMood.GRUMPY -> R.string.mood_grumpy
        MizuMood.THIRSTY -> R.string.mood_thirsty
        MizuMood.DRYING -> R.string.mood_drying
        MizuMood.FADED -> R.string.mood_faded
        MizuMood.EVAPORATED -> R.string.mood_evaporated
    }
)
