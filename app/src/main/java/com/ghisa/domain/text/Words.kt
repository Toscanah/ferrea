package com.ghisa.domain.text

import java.util.Locale

/**
 * Sentences that code outside composables has to build. Each entry is the string resource of the
 * same name in lower case, so `values/strings.xml` stays the only place where the wording lives.
 */
enum class Phrase {
    LABEL_FIRST_SESSION, LABEL_NEW_TARGET, LABEL_GOAL_REACHED, LABEL_SAME_TARGET, LABEL_AT_CEILING,
    PROG_FIRST_TARGET, PROG_TARGET, PROG_WITH_REMAINING, PROG_HEAVIER_KEPT, PROG_BEST_TARGET,
    PROG_SHORT_OF_LAST, PROG_AS_LONG, PROG_AS_MANY, PROG_CLEARED_NEXT, PROG_CEILING, PROG_MAX_TIME,
    PROG_MAX_REPS, PROG_LIGHTER_NOTE, PROG_LIST_TARGET, PROG_LIST_FROM, PROG_LIST_TO, PROG_LIST_AT,
    PROG_LIST_LEFT, PROG_LIST_AT_CEILING, PROG_FIRST_SESSION, SPOKEN_SET, SPOKEN_WARMUP,
    UNIT_KILOGRAMS, UNIT_POUNDS, LAST_SESSION_VALUE, ANY_WEIGHT_TARGET, SUMMARY_TIMED,
    SUMMARY_REPS_ONLY, SUMMARY_STEP, SUMMARY_STEP_THEN, SUMMARY_STEP_VARIES, CARD_TARGET, CARD_NEXT,
    CARD_NEXT_SESSION, CAPTION_LIGHTER_KEPT, CAPTION_LIGHTER_SETS, CAPTION_CLEARED_NOW,
    CAPTION_SAME_NEXT, CAPTION_MOVES_UP, DAY_TODAY, DAY_YESTERDAY, OPTION_SYSTEM_DEFAULT,
    DATE_FORMAT_DMY, DATE_FORMAT_MDY, DATE_FORMAT_YMD, TIME_FORMAT_12, TIME_FORMAT_24, BACKUP_OFF,
    BACKUP_DAILY, BACKUP_WEEKLY, BACKUP_EVERY_DAYS, CATEGORY_CHEST, CATEGORY_BACK, CATEGORY_LEGS,
    CATEGORY_SHOULDERS, CATEGORY_ARMS, CATEGORY_CORE, CATEGORY_OTHER, EQUIPMENT_MACHINE,
    EQUIPMENT_SMITH_MACHINE, EQUIPMENT_DUMBBELL, EQUIPMENT_BARBELL, EQUIPMENT_EZ_BAR,
    EQUIPMENT_KETTLEBELL, EQUIPMENT_CABLE, EQUIPMENT_RESISTANCE_BAND, EQUIPMENT_BODYWEIGHT,
    EQUIPMENT_OTHER, TREND_RESTING, TREND_BUILDING, TREND_DECREASING, TREND_SLIGHT_DECREASE,
    TREND_STABLE, TREND_INCREASING, TREND_STRONG_PROGRESS, TREND_LARGE_INCREASE, UNKNOWN_EXERCISE,
    STATUS_NEW_TARGET, STATUS_SAME_TARGET, STATUS_NEXT_TARGET, STATUS_CLEARED_TODAY, STATUS_ANY_WEIGHT,
    STATUS_LIGHTER, CARD_TO_GO
}

/** Plural resources, by the same naming rule as [Phrase]. */
enum class Count {
    REPS, REPS_SPOKEN, SECONDS, MINUTES, SETS, SESSIONS, STEPS, EXERCISES, WORKOUTS, TRAINING_DAYS,
    WEEKS, ROWS, LIFTS
}

/** Where the words come from: Android resources in the app, the same XML files in unit tests. */
interface PhraseSource {
    fun text(phrase: Phrase, args: Array<out Any>): String
    fun quantity(count: Count, quantity: Int): String
}

/** Keeps `domain` free of Android: the app plugs in [source] at start. */
object Words {
    @Volatile
    lateinit var source: PhraseSource

    /** How numbers are written. The app sets the phone's locale, whatever language the app is in. */
    @Volatile
    var numberLocale: () -> Locale = { Locale.getDefault() }

    operator fun invoke(phrase: Phrase, vararg args: Any): String = source.text(phrase, args)

    fun count(count: Count, quantity: Int): String = source.quantity(count, quantity)
}
