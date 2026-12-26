package com.ferrea.domain.progression

import com.ferrea.domain.model.ExerciseSet
import kotlin.math.abs

/**
 * The one definition of a personal record, shared by the Stats cards and the Stats export.
 *
 * A set is a record when it is a heavier weight than any before, or more reps at the heaviest
 * weight so far, or a higher estimated 1RM than any before. Reps-only exercises: more reps than
 * any before. A tie never counts, so a record keeps the date it was first set.
 */
object PersonalRecords {


    /** The record-setting sets, oldest first. [sets] may be in any order and must exclude warm-ups. */
    fun history(
        sets: List<ExerciseSet>,
        repsOnly: Boolean,
        formula: OneRepMaxFormula,
        /** The number that counts when [repsOnly]: the reps, or the seconds of a timed set. */
        metric: (ExerciseSet) -> Int = { it.reps }
    ): List<ExerciseSet> {
        var bestWeight = -1f
        var bestReps = -1
        var bestOneRepMax = -1f
        val records = mutableListOf<ExerciseSet>()
        for (set in sets.sortedBy { it.timestamp }) {
            val oneRepMax = if (repsOnly) 0f else WorkoutMathEngine.calculateOneRepMax(set.weight, set.reps, formula)
            val isRecord = if (repsOnly) {
                metric(set) > bestReps
            } else {
                set.weight > bestWeight + EngineDefaults.WEIGHT_EPSILON ||
                    (abs(set.weight - bestWeight) < EngineDefaults.WEIGHT_EPSILON && set.reps > bestReps) ||
                    oneRepMax > bestOneRepMax + EngineDefaults.WEIGHT_EPSILON
            }
            if (isRecord) records += set
            if (repsOnly || set.weight > bestWeight + EngineDefaults.WEIGHT_EPSILON) {
                bestWeight = set.weight
                bestReps = if (repsOnly) metric(set) else set.reps
            } else if (abs(set.weight - bestWeight) < EngineDefaults.WEIGHT_EPSILON && set.reps > bestReps) {
                bestReps = set.reps
            }
            if (oneRepMax > bestOneRepMax) bestOneRepMax = oneRepMax
        }
        return records
    }

    fun latest(
        sets: List<ExerciseSet>,
        repsOnly: Boolean,
        formula: OneRepMaxFormula,
        metric: (ExerciseSet) -> Int = { it.reps }
    ): ExerciseSet? = history(sets, repsOnly, formula, metric).lastOrNull()
}
