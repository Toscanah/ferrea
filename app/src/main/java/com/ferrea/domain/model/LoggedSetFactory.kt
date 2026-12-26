package com.ferrea.domain.model

import com.ferrea.domain.units.UnitSystem
import com.ferrea.domain.units.fromKg
import com.ferrea.domain.units.toKg

/**
 * Builds a new set with its log-time snapshots, the same way whether it is logged now or added
 * to a past day. [weight] is in the display unit; it is stored in kg.
 *
 * A set of a timed exercise keeps its seconds in [durationSeconds] and stores 0 reps and 0 weight.
 * A reps-only set stores 0 weight.
 */
fun buildLoggedSet(
    exerciseId: String,
    exercise: Exercise?,
    reps: Int,
    weight: Float,
    unit: UnitSystem,
    timestamp: Long,
    isWarmup: Boolean,
    targetRepsAtLog: Int?,
    now: Long,
    note: String = "",
    durationSeconds: Int? = null,
): ExerciseSet {
    val isTimed = exercise?.progressionMode == ProgressionMode.TIMED
    val hasNoWeight = isTimed || exercise?.progressionMode == ProgressionMode.REPS_ONLY
    val weightKg = if (hasNoWeight) 0f else unit.toKg(weight)
    val weightLb = if (hasNoWeight) 0f else UnitSystem.IMPERIAL.fromKg(weightKg)

    return ExerciseSet(
        exerciseId = exerciseId,
        reps = if (isTimed) 0 else reps,
        weight = weightKg,
        note = note,
        timestamp = timestamp,
        targetRepsAtLog = if (isTimed) null else targetRepsAtLog,
        stepKgAtLog = if (hasNoWeight) null else exercise?.stepScaleFor(UnitSystem.METRIC)?.stepUp(weightKg),
        stepLbAtLog = if (hasNoWeight) null else exercise?.stepScaleFor(UnitSystem.IMPERIAL)?.stepUp(weightLb),
        plannedSetsAtLog = exercise?.plannedSets,
        isWarmup = isWarmup,
        createdAt = now,
        updatedAt = now,
        durationSeconds = if (isTimed) durationSeconds else null
    )
}
