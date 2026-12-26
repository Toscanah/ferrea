package com.ferrea.domain.model.progression

import com.ferrea.domain.model.ExerciseSet
import java.io.Serializable

data class SessionTrend(
    val timestamp: Long,
    val max1RMSet: ExerciseSet?,
    val max1RMValue: Float,
    val maxWeightSet: ExerciseSet?,
    val maxWeightValue: Float,
    val totalVolume: Float,
    val bestReps: Int,
    val totalReps: Int,
    val setCount: Int,
    val category: ProgressionCategory = ProgressionCategory.OTHER,
    /** The 1RM point comes from a set with too few reps to count as a working set (a single, say). */
    val max1RMLowRep: Boolean = false,
    /** No set of the session reached the working-set floor, so its max weight is a low-rep set. */
    val maxWeightLowRep: Boolean = false,
    /** The session's heaviest set, when it was below the floor and heavier than [maxWeightValue]. */
    val heaviestLowRepSet: ExerciseSet? = null
) : Serializable
