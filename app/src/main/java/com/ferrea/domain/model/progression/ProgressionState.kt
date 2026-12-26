package com.ferrea.domain.model.progression

import com.ferrea.domain.model.ExerciseSet
import java.io.Serializable

data class TargetOption(
    val weight: Float,
    val reps: Int
) : Serializable

data class ProgressionState(
    val category: ProgressionCategory,
    val latestWeight: Float,
    val latestReps: Int,
    val latest1RM: Float,
    val previousWeight: Float,
    val previousReps: Int,
    val previous1RM: Float,
    val previousSessionSets: List<ExerciseSet> = emptyList(),
    val nextWeight: Float,
    val backOff: TargetOption? = null,
    val progressionSuggestion: ProgressionSuggestion,
    val repsAtNextWeight: Int = 0,
    val daysCount: Int,
    val sessionTrends: List<SessionTrend> = emptyList(),
    val bestWeight: Float,
    val bestReps: Int,
    /**
     * Set when nothing is recent: [bestWeight] and [bestReps] then come from an earlier session, logged at
     * this time.
     */
    val olderBestAt: Long? = null,
    val allTimeBestSet: ExerciseSet? = null,
    val allTimeMaxWeightSet: ExerciseSet? = null,
    /** The set that most recently broke a personal record (see PersonalRecords). */
    val lastPrSet: ExerciseSet? = null,
    val allTimeBest1RM: Float = 0f,
    val daysSinceLastPR: Int = 0,
    val targetMatrix: List<TargetOption> = emptyList(),
    val staleSessionsCount: Int = 0,
    val setsToday: Int = 0,
    /** Most recent working set of the active session; reps are 0 when there is none. */
    val sessionLastWeight: Float = 0f,
    val sessionLastReps: Int = 0,
    /** Top set of the newest session when it was too light to count as the reference. */
    val lighterSession: TargetOption? = null
) : Serializable
