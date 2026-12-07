package com.devinetech.mizu.notifications

import androidx.annotation.StringRes
import com.devinetech.mizu.R
import com.devinetech.mizu.data.MizuMood
import com.devinetech.mizu.data.ReminderVoice

/** Each kind of reminder has its own titles and lines. */
enum class LineKind {
    CHEERFUL, PLEADING, DRAMATIC, STREAK, NEW_STREAK, BREAKFAST, LUNCH, DINNER,

    // Mizu's moods. Water reminders use these when Mizu is in one of them.
    GRUMPY, THIRSTY, DRYING, FADED, EVAPORATED
}

/**
 * The titles and lines for one kind of reminder, in [voice]. English is in strings.xml, and
 * the others are in reminders_<voice>.xml.
 */
fun reminderArrays(voice: ReminderVoice, kind: LineKind): Pair<Int, Int> = when (voice) {
    ReminderVoice.ENGLISH -> when (kind) {
        LineKind.CHEERFUL -> R.array.titles_cheerful to R.array.lines_cheerful
        LineKind.PLEADING -> R.array.titles_pleading to R.array.lines_pleading
        LineKind.DRAMATIC -> R.array.titles_dramatic to R.array.lines_dramatic
        LineKind.STREAK -> R.array.titles_streak to R.array.lines_streak
        LineKind.NEW_STREAK -> R.array.titles_new_streak to R.array.lines_new_streak
        LineKind.BREAKFAST -> R.array.titles_breakfast to R.array.lines_breakfast
        LineKind.LUNCH -> R.array.titles_lunch to R.array.lines_lunch
        LineKind.DINNER -> R.array.titles_dinner to R.array.lines_dinner
        LineKind.GRUMPY -> R.array.titles_mood_grumpy to R.array.lines_mood_grumpy
        LineKind.THIRSTY -> R.array.titles_mood_thirsty to R.array.lines_mood_thirsty
        LineKind.DRYING -> R.array.titles_mood_drying to R.array.lines_mood_drying
        LineKind.FADED -> R.array.titles_mood_faded to R.array.lines_mood_faded
        LineKind.EVAPORATED -> R.array.titles_mood_evaporated to R.array.lines_mood_evaporated
    }
    ReminderVoice.HINGLISH -> when (kind) {
        LineKind.CHEERFUL -> R.array.titles_cheerful_hinglish to R.array.lines_cheerful_hinglish
        LineKind.PLEADING -> R.array.titles_pleading_hinglish to R.array.lines_pleading_hinglish
        LineKind.DRAMATIC -> R.array.titles_dramatic_hinglish to R.array.lines_dramatic_hinglish
        LineKind.STREAK -> R.array.titles_streak_hinglish to R.array.lines_streak_hinglish
        LineKind.NEW_STREAK -> R.array.titles_new_streak_hinglish to R.array.lines_new_streak_hinglish
        LineKind.BREAKFAST -> R.array.titles_breakfast_hinglish to R.array.lines_breakfast_hinglish
        LineKind.LUNCH -> R.array.titles_lunch_hinglish to R.array.lines_lunch_hinglish
        LineKind.DINNER -> R.array.titles_dinner_hinglish to R.array.lines_dinner_hinglish
        LineKind.GRUMPY -> R.array.titles_mood_grumpy_hinglish to R.array.lines_mood_grumpy_hinglish
        LineKind.THIRSTY -> R.array.titles_mood_thirsty_hinglish to R.array.lines_mood_thirsty_hinglish
        LineKind.DRYING -> R.array.titles_mood_drying_hinglish to R.array.lines_mood_drying_hinglish
        LineKind.FADED -> R.array.titles_mood_faded_hinglish to R.array.lines_mood_faded_hinglish
        LineKind.EVAPORATED -> R.array.titles_mood_evaporated_hinglish to R.array.lines_mood_evaporated_hinglish
    }
    ReminderVoice.HINDI -> when (kind) {
        LineKind.CHEERFUL -> R.array.titles_cheerful_hindi to R.array.lines_cheerful_hindi
        LineKind.PLEADING -> R.array.titles_pleading_hindi to R.array.lines_pleading_hindi
        LineKind.DRAMATIC -> R.array.titles_dramatic_hindi to R.array.lines_dramatic_hindi
        LineKind.STREAK -> R.array.titles_streak_hindi to R.array.lines_streak_hindi
        LineKind.NEW_STREAK -> R.array.titles_new_streak_hindi to R.array.lines_new_streak_hindi
        LineKind.BREAKFAST -> R.array.titles_breakfast_hindi to R.array.lines_breakfast_hindi
        LineKind.LUNCH -> R.array.titles_lunch_hindi to R.array.lines_lunch_hindi
        LineKind.DINNER -> R.array.titles_dinner_hindi to R.array.lines_dinner_hindi
        LineKind.GRUMPY -> R.array.titles_mood_grumpy_hindi to R.array.lines_mood_grumpy_hindi
        LineKind.THIRSTY -> R.array.titles_mood_thirsty_hindi to R.array.lines_mood_thirsty_hindi
        LineKind.DRYING -> R.array.titles_mood_drying_hindi to R.array.lines_mood_drying_hindi
        LineKind.FADED -> R.array.titles_mood_faded_hindi to R.array.lines_mood_faded_hindi
        LineKind.EVAPORATED -> R.array.titles_mood_evaporated_hindi to R.array.lines_mood_evaporated_hindi
    }
    ReminderVoice.COACH -> when (kind) {
        LineKind.CHEERFUL -> R.array.titles_cheerful_coach to R.array.lines_cheerful_coach
        LineKind.PLEADING -> R.array.titles_pleading_coach to R.array.lines_pleading_coach
        LineKind.DRAMATIC -> R.array.titles_dramatic_coach to R.array.lines_dramatic_coach
        LineKind.STREAK -> R.array.titles_streak_coach to R.array.lines_streak_coach
        LineKind.NEW_STREAK -> R.array.titles_new_streak_coach to R.array.lines_new_streak_coach
        LineKind.BREAKFAST -> R.array.titles_breakfast_coach to R.array.lines_breakfast_coach
        LineKind.LUNCH -> R.array.titles_lunch_coach to R.array.lines_lunch_coach
        LineKind.DINNER -> R.array.titles_dinner_coach to R.array.lines_dinner_coach
        LineKind.GRUMPY -> R.array.titles_mood_grumpy_coach to R.array.lines_mood_grumpy_coach
        LineKind.THIRSTY -> R.array.titles_mood_thirsty_coach to R.array.lines_mood_thirsty_coach
        LineKind.DRYING -> R.array.titles_mood_drying_coach to R.array.lines_mood_drying_coach
        LineKind.FADED -> R.array.titles_mood_faded_coach to R.array.lines_mood_faded_coach
        LineKind.EVAPORATED -> R.array.titles_mood_evaporated_coach to R.array.lines_mood_evaporated_coach
    }
    ReminderVoice.MARATHI -> when (kind) {
        LineKind.CHEERFUL -> R.array.titles_cheerful_marathi to R.array.lines_cheerful_marathi
        LineKind.PLEADING -> R.array.titles_pleading_marathi to R.array.lines_pleading_marathi
        LineKind.DRAMATIC -> R.array.titles_dramatic_marathi to R.array.lines_dramatic_marathi
        LineKind.STREAK -> R.array.titles_streak_marathi to R.array.lines_streak_marathi
        LineKind.NEW_STREAK -> R.array.titles_new_streak_marathi to R.array.lines_new_streak_marathi
        LineKind.BREAKFAST -> R.array.titles_breakfast_marathi to R.array.lines_breakfast_marathi
        LineKind.LUNCH -> R.array.titles_lunch_marathi to R.array.lines_lunch_marathi
        LineKind.DINNER -> R.array.titles_dinner_marathi to R.array.lines_dinner_marathi
        LineKind.GRUMPY -> R.array.titles_mood_grumpy_marathi to R.array.lines_mood_grumpy_marathi
        LineKind.THIRSTY -> R.array.titles_mood_thirsty_marathi to R.array.lines_mood_thirsty_marathi
        LineKind.DRYING -> R.array.titles_mood_drying_marathi to R.array.lines_mood_drying_marathi
        LineKind.FADED -> R.array.titles_mood_faded_marathi to R.array.lines_mood_faded_marathi
        LineKind.EVAPORATED -> R.array.titles_mood_evaporated_marathi to R.array.lines_mood_evaporated_marathi
    }
}

/** "To finish: {left} ml of water.", added to the streak saver. */
@StringRes
fun missingWaterLine(voice: ReminderVoice): Int = when (voice) {
    ReminderVoice.ENGLISH -> R.string.missing_water
    ReminderVoice.HINGLISH -> R.string.missing_water_hinglish
    ReminderVoice.HINDI -> R.string.missing_water_hindi
    ReminderVoice.MARATHI -> R.string.missing_water_marathi
    ReminderVoice.COACH -> R.string.missing_water_coach
}

/** The mood's own reminder lines, or null if Mizu is fine or happy and the usual lines fit. */
fun moodLines(mood: MizuMood): LineKind? = when (mood) {
    MizuMood.GRUMPY -> LineKind.GRUMPY
    MizuMood.THIRSTY -> LineKind.THIRSTY
    MizuMood.DRYING -> LineKind.DRYING
    MizuMood.FADED -> LineKind.FADED
    MizuMood.EVAPORATED -> LineKind.EVAPORATED
    MizuMood.FINE, MizuMood.HAPPY, MizuMood.OVERJOYED -> null
}
