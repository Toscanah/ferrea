package com.ferrea.domain.stats

import com.ferrea.domain.model.DEFAULT_DURATION_CEILING_SECONDS
import com.ferrea.domain.model.DEFAULT_REPS_CEILING
import com.ferrea.domain.progression.EngineDefaults
import com.ferrea.domain.TimeUnits

/**
 * The text and numbers at the top of the Stats export that tell an AI how to read the rest of the
 * file. Pure Kotlin, so it is unit tested; `StatsExport` writes it as JSON.
 *
 * Numbers are taken from the engine's own constants and never retyped, so the guide cannot drift
 * from what the app does. Everything here is meta text for a reader that has never seen Ferrea:
 * say what a field means, what the fixed rules are, and what must not be concluded.
 */
object StatsExportGuide {

    /** Read first, in order. One idea per line. */
    val howFerreaWorks: List<String> = listOf(
        "Ferrea is a gym log that suggests the next target for each exercise. It never prescribes: the user decides what to lift, and every target is a suggestion.",
        "Each exercise has one rep target (target_reps). Sets less than ${EngineDefaults.SESSION_THRESHOLD_MS / TimeUnits.HOUR_MS} hours apart form one session, and a session belongs to the day it started.",
        "Only the top set of a session decides progression. The top set is the heaviest working set, ties broken by reps. A working set has at least max(target_reps / 2, ${EngineDefaults.QUALITY_FLOOR}) reps. A set below that, such as a heavy single, never changes a target and is never the top set; it still counts for records, est. 1RM and tonnage.",
        "When the top set reaches target_reps, the target weight moves up one step for the next session (status NEW_TARGET); otherwise the target stays (SAME_TARGET). Clearing the target during a session raises it again at once (TARGET_CLEARED_TODAY). SAME_TARGET is normal progress at a weight, not a failure.",
        "A session at least ${percent(EngineDefaults.LIGHTER_SESSION_DROP)}% lighter than the last normal session, within ${EngineDefaults.LIGHTER_SESSION_WINDOW_MS / TimeUnits.DAY_MS} days of it, is skipped as the reference, so a deload or a light day does not move a target.",
        "progression_mode is WEIGHT_REPS (weight and reps), REPS_ONLY (no weight; the target rises to the session's best reps plus 1 when a session reaches it and stays when it misses, up to a ceiling; after ${EngineDefaults.REBASE_AFTER_MISSED_SESSIONS} sessions in a row below it, it resets to the best of those sessions plus 1) or TIMED (a hold such as a plank: no weight and no reps, the numbers are duration_seconds; the target rises to the longest hold plus ${EngineDefaults.TIMED_STEP_SECONDS} seconds when reached and stays when missed, up to a ceiling).",
        "Warm-up sets are excluded from every number in this file.",
        "sessions_without_progress counts consecutive recent sessions that missed the target they were logged with, so changing target_reps does not turn past sessions into misses; is_plateau means it reached plateau_threshold_sessions (see settings).",
        "A personal record is a heavier weight, more reps at the heaviest weight so far, or a higher estimated 1RM (more reps for REPS_ONLY, a longer hold for TIMED). all_time_best is the latest record, and days_since_last_pr counts from the first time it was set.",
        "est_1rm_change_pct_4_weeks and est_1rm_change_pct_12_weeks are the change over the last 4 or 12 weeks along a trend line through the lift's session-best estimated 1RMs (working sets of a reliable rep range only; the line is the median slope over every pair of sessions, so one odd session cannot move it). They are null when the window holds fewer than ${EngineDefaults.TREND_MIN_SESSIONS} sessions or they span less than ${EngineDefaults.TREND_MIN_SPAN_DAYS} days. weekly_tonnage_last_12_weeks covers 12 Monday-based weeks, the last one partial. working_sets_per_week_by_muscle_group averages the last 4 weeks. Nothing before first_training_date is known, and the history may be partial (imported or backfilled).",
    )

    /** Fixed rules of the app, as numbers, so they can be quoted exactly. */
    fun rules(): Map<String, Any> = linkedMapOf(
        "session_gap_hours" to EngineDefaults.SESSION_THRESHOLD_MS / TimeUnits.HOUR_MS,
        "working_set_min_reps" to "max(target_reps / 2, ${EngineDefaults.QUALITY_FLOOR})",
        "deload_skip_drop_percent" to percent(EngineDefaults.LIGHTER_SESSION_DROP),
        "deload_skip_window_days" to EngineDefaults.LIGHTER_SESSION_WINDOW_MS / TimeUnits.DAY_MS,
        "reps_only_step_reps" to 1,
        "default_reps_only_ceiling_reps" to DEFAULT_REPS_CEILING,
        "timed_step_seconds" to EngineDefaults.TIMED_STEP_SECONDS,
        "default_timed_ceiling_seconds" to DEFAULT_DURATION_CEILING_SECONDS,
        "recent_window_weeks" to StatsSummaryBuilder.RECENT_WEEKS,
        "trend_window_weeks" to StatsSummaryBuilder.TREND_WEEKS,
    )

    /** What each field of the exercise entries and the overview means. */
    val fieldGuide: Map<String, String> = linkedMapOf(
        "set" to "A set is {weight, reps}, or {duration_seconds} for a TIMED exercise. Weights are in weight_unit; a REPS_ONLY set has weight 0.",
        "status" to "NEW_TARGET: the last session cleared its target, so the target moved up. SAME_TARGET: the target stays at the same weight. TARGET_CLEARED_TODAY: cleared during the current session. NO_DATA: not enough history.",
        "current_target" to "What Ferrea shows the user to aim for next: {weight, reps}, or {duration_seconds} for TIMED. Null when there is no target yet.",
        "last_session" to "The latest session of the exercise and its top set, as defined above.",
        "est_1rm_now" to "Estimated one-rep max of the latest session, using settings.one_rep_max_formula. Null for REPS_ONLY and TIMED.",
        "sessions_without_progress" to "Consecutive recent sessions that missed the target of their time.",
        "is_plateau" to "True when sessions_without_progress reached settings.plateau_threshold_sessions.",
        "days_since_last_pr" to "Days from the date the latest record was first set to the date of this export.",
        "all_time_best" to "The latest personal record and the date it was first set.",
        "pr_history" to "Every personal record, oldest first. A tie never counts, so a record keeps its first date.",
        "total_sessions" to "Sessions with at least one working set for this exercise (or sessions of any exercise, in the overview).",
        "avg_working_sets_per_session" to "Working sets (non-warm-up) per session of this exercise.",
        "lifetime_tonnage" to "Sum of weight times reps over every working set, in weight_unit. TIMED and REPS_ONLY sets add 0.",
        "stalled_exercises" to "Active exercises where is_plateau is true.",
        "active_exercises" to "Not archived, logged in the last ${EngineDefaults.RECENT_WINDOW_DAYS} days and past their first session. exercises_at_new_target, exercises_at_same_target and stalled_exercises cover only these; the exercises list holds every exercise with sets.",
    )

    private fun percent(fraction: Float): Int = Math.round(fraction * 100f)
}
