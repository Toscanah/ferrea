package com.ferrea.domain.stats

import com.ferrea.domain.TimeUnits
import com.ferrea.domain.model.Exercise
import com.ferrea.domain.model.progression.ProgressionState
import com.ferrea.domain.progression.EngineDefaults
import kotlin.math.roundToInt

/**
 * Whether an exercise belongs in New targets and Same target, on Stats and in the export: not archived,
 * logged in the last [EngineDefaults.RECENT_WINDOW_DAYS] days, and past its first session, which has
 * nothing yet to be new or the same against.
 */
fun isListedInProgress(exercise: Exercise, state: ProgressionState, lastWorkingSetAt: Long, now: Long): Boolean =
    !exercise.isArchived &&
        now - lastWorkingSetAt <= EngineDefaults.RECENT_WINDOW_DAYS * TimeUnits.DAY_MS &&
        !(state.daysCount == 1 && state.setsToday > 0)

/** The whole percentages the New targets and Same target cards show, and how many exercises they are out of. */
data class TargetShares(val newPercent: Int, val samePercent: Int, val total: Int)

/** Null with no listed exercise. The second percentage is the remainder, so rounding never adds up to 101. */
fun targetShares(newCount: Int, sameCount: Int): TargetShares? {
    val total = newCount + sameCount
    if (total == 0) return null
    val newPercent = (newCount * 100f / total).roundToInt()
    return TargetShares(newPercent, 100 - newPercent, total)
}
