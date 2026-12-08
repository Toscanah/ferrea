package com.ghisa.core.locale

import android.content.Context
import androidx.annotation.PluralsRes
import androidx.annotation.StringRes
import com.ghisa.R
import com.ghisa.domain.text.Count
import com.ghisa.domain.text.Phrase
import com.ghisa.domain.text.PhraseSource

/** The app's [PhraseSource]. The `when` blocks make the compiler check that every entry has a resource. */
class ResourcePhraseSource(private val context: () -> Context) : PhraseSource {
    override fun text(phrase: Phrase, args: Array<out Any>): String =
        if (args.isEmpty()) context().getString(phrase.resource())
        else context().getString(phrase.resource(), *args)

    override fun quantity(count: Count, quantity: Int): String =
        context().resources.getQuantityString(count.resource(), quantity, quantity)
}

@StringRes
private fun Phrase.resource(): Int = when (this) {
    Phrase.LABEL_FIRST_SESSION -> R.string.label_first_session
    Phrase.LABEL_NEW_TARGET -> R.string.label_new_target
    Phrase.LABEL_GOAL_REACHED -> R.string.label_goal_reached
    Phrase.LABEL_SAME_TARGET -> R.string.label_same_target
    Phrase.LABEL_AT_CEILING -> R.string.label_at_ceiling
    Phrase.PROG_FIRST_TARGET -> R.string.prog_first_target
    Phrase.PROG_TARGET -> R.string.prog_target
    Phrase.PROG_WITH_REMAINING -> R.string.prog_with_remaining
    Phrase.PROG_HEAVIER_KEPT -> R.string.prog_heavier_kept
    Phrase.PROG_BEST_TARGET -> R.string.prog_best_target
    Phrase.PROG_SHORT_OF_LAST -> R.string.prog_short_of_last
    Phrase.PROG_AS_LONG -> R.string.prog_as_long
    Phrase.PROG_AS_MANY -> R.string.prog_as_many
    Phrase.PROG_CLEARED_NEXT -> R.string.prog_cleared_next
    Phrase.PROG_CEILING -> R.string.prog_ceiling
    Phrase.PROG_MAX_TIME -> R.string.prog_max_time
    Phrase.PROG_MAX_REPS -> R.string.prog_max_reps
    Phrase.PROG_LIGHTER_NOTE -> R.string.prog_lighter_note
    Phrase.PROG_LIST_TARGET -> R.string.prog_list_target
    Phrase.PROG_LIST_FROM -> R.string.prog_list_from
    Phrase.PROG_LIST_TO -> R.string.prog_list_to
    Phrase.PROG_LIST_AT -> R.string.prog_list_at
    Phrase.PROG_LIST_LEFT -> R.string.prog_list_left
    Phrase.PROG_LIST_AT_CEILING -> R.string.prog_list_at_ceiling
    Phrase.PROG_FIRST_SESSION -> R.string.prog_first_session
    Phrase.SPOKEN_SET -> R.string.spoken_set
    Phrase.SPOKEN_WARMUP -> R.string.spoken_warmup
    Phrase.UNIT_KILOGRAMS -> R.string.unit_kilograms
    Phrase.UNIT_POUNDS -> R.string.unit_pounds
    Phrase.LAST_SESSION_VALUE -> R.string.last_session_value
    Phrase.ANY_WEIGHT_TARGET -> R.string.any_weight_target
    Phrase.SUMMARY_TIMED -> R.string.summary_timed
    Phrase.SUMMARY_REPS_ONLY -> R.string.summary_reps_only
    Phrase.SUMMARY_STEP -> R.string.summary_step
    Phrase.SUMMARY_STEP_THEN -> R.string.summary_step_then
    Phrase.SUMMARY_STEP_VARIES -> R.string.summary_step_varies
    Phrase.CARD_TARGET -> R.string.card_target
    Phrase.CARD_NEXT -> R.string.card_next
    Phrase.CARD_NEXT_SESSION -> R.string.card_next_session
    Phrase.CAPTION_LIGHTER_KEPT -> R.string.caption_lighter_kept
    Phrase.CAPTION_LIGHTER_SETS -> R.string.caption_lighter_sets
    Phrase.CAPTION_CLEARED_NOW -> R.string.caption_cleared_now
    Phrase.CAPTION_SAME_NEXT -> R.string.caption_same_next
    Phrase.CAPTION_MOVES_UP -> R.string.caption_moves_up
    Phrase.DAY_TODAY -> R.string.day_today
    Phrase.DAY_YESTERDAY -> R.string.day_yesterday
    Phrase.OPTION_SYSTEM_DEFAULT -> R.string.option_system_default
    Phrase.DATE_FORMAT_DMY -> R.string.date_format_dmy
    Phrase.DATE_FORMAT_MDY -> R.string.date_format_mdy
    Phrase.DATE_FORMAT_YMD -> R.string.date_format_ymd
    Phrase.TIME_FORMAT_12 -> R.string.time_format_12
    Phrase.TIME_FORMAT_24 -> R.string.time_format_24
    Phrase.BACKUP_OFF -> R.string.backup_off
    Phrase.BACKUP_DAILY -> R.string.backup_daily
    Phrase.BACKUP_WEEKLY -> R.string.backup_weekly
    Phrase.BACKUP_EVERY_DAYS -> R.string.backup_every_days
    Phrase.CATEGORY_CHEST -> R.string.category_chest
    Phrase.CATEGORY_BACK -> R.string.category_back
    Phrase.CATEGORY_LEGS -> R.string.category_legs
    Phrase.CATEGORY_SHOULDERS -> R.string.category_shoulders
    Phrase.CATEGORY_ARMS -> R.string.category_arms
    Phrase.CATEGORY_CORE -> R.string.category_core
    Phrase.CATEGORY_OTHER -> R.string.category_other
    Phrase.EQUIPMENT_MACHINE -> R.string.equipment_machine
    Phrase.EQUIPMENT_SMITH_MACHINE -> R.string.equipment_smith_machine
    Phrase.EQUIPMENT_DUMBBELL -> R.string.equipment_dumbbell
    Phrase.EQUIPMENT_BARBELL -> R.string.equipment_barbell
    Phrase.EQUIPMENT_EZ_BAR -> R.string.equipment_ez_bar
    Phrase.EQUIPMENT_KETTLEBELL -> R.string.equipment_kettlebell
    Phrase.EQUIPMENT_CABLE -> R.string.equipment_cable
    Phrase.EQUIPMENT_RESISTANCE_BAND -> R.string.equipment_resistance_band
    Phrase.EQUIPMENT_BODYWEIGHT -> R.string.equipment_bodyweight
    Phrase.EQUIPMENT_OTHER -> R.string.equipment_other
    Phrase.TREND_RESTING -> R.string.trend_resting
    Phrase.TREND_BUILDING -> R.string.trend_building
    Phrase.TREND_DECREASING -> R.string.trend_decreasing
    Phrase.TREND_SLIGHT_DECREASE -> R.string.trend_slight_decrease
    Phrase.TREND_STABLE -> R.string.trend_stable
    Phrase.TREND_INCREASING -> R.string.trend_increasing
    Phrase.TREND_STRONG_PROGRESS -> R.string.trend_strong_progress
    Phrase.TREND_LARGE_INCREASE -> R.string.trend_large_increase
    Phrase.UNKNOWN_EXERCISE -> R.string.unknown_exercise
    Phrase.STATUS_NEW_TARGET -> R.string.status_new_target
    Phrase.STATUS_SAME_TARGET -> R.string.status_same_target
    Phrase.STATUS_NEXT_TARGET -> R.string.status_next_target
    Phrase.STATUS_CLEARED_TODAY -> R.string.status_cleared_today
    Phrase.STATUS_ANY_WEIGHT -> R.string.status_any_weight
    Phrase.STATUS_LIGHTER -> R.string.status_lighter
    Phrase.CARD_TO_GO -> R.string.card_to_go
}

@PluralsRes
private fun Count.resource(): Int = when (this) {
    Count.REPS -> R.plurals.reps
    Count.REPS_SPOKEN -> R.plurals.reps_spoken
    Count.SECONDS -> R.plurals.seconds
    Count.MINUTES -> R.plurals.minutes
    Count.SETS -> R.plurals.sets
    Count.SESSIONS -> R.plurals.sessions
    Count.STEPS -> R.plurals.steps
    Count.EXERCISES -> R.plurals.exercises
    Count.WORKOUTS -> R.plurals.workouts
    Count.TRAINING_DAYS -> R.plurals.training_days
    Count.WEEKS -> R.plurals.weeks
    Count.ROWS -> R.plurals.rows
    Count.LIFTS -> R.plurals.lifts
}
