package com.ghisa.domain.stats

import com.ghisa.domain.TimeUnits
import com.ghisa.domain.model.Exercise
import com.ghisa.domain.model.progression.ProgressionState
import com.ghisa.domain.progression.EngineDefaults

/**
 * Whether an exercise belongs in New targets and Same target, on Stats and in the export: not archived,
 * logged in the last [EngineDefaults.RECENT_WINDOW_DAYS] days, and past its first session, which has
 * nothing yet to be new or the same against.
 */
fun isListedInProgress(exercise: Exercise, state: ProgressionState, lastWorkingSetAt: Long, now: Long): Boolean =
    !exercise.isArchived &&
        now - lastWorkingSetAt <= EngineDefaults.RECENT_WINDOW_DAYS * TimeUnits.DAY_MS &&
        !(state.daysCount == 1 && state.setsToday > 0)
