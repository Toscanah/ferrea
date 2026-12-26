package com.ferrea.feature.history

import com.ferrea.domain.formatter.FerreaGrammarFormatter
import com.ferrea.domain.units.UnitSystem
import com.ferrea.domain.model.Equipment
import com.ferrea.domain.model.ExerciseSet
import com.ferrea.domain.model.ProgressionMode
import com.ferrea.domain.model.progression.ProgressionState
import com.ferrea.feature.history.ExerciseStatus
import com.ferrea.domain.units.fromKg

data class SessionExercise(
    val exerciseId: String,
    val name: String,
    val equipment: Equipment,
    val progressionMode: ProgressionMode,
    val targetReps: Int,
    val weightStep: Float,
    val weightStepLb: Float = 5f,
    val sets: List<ExerciseSet>,
    val status: ExerciseStatus,
    val progressionState: ProgressionState
)

data class WorkoutSession(
    val startMillis: Long,
    val endMillis: Long,
    val exercises: List<SessionExercise>
) {
    val summary: SessionSummary
        get() = SessionSummary(
            targetsCleared = exercises.count { it.status == ExerciseStatus.TARGET_CLEARED },
            volumeBuilt = exercises.count { it.status == ExerciseStatus.SAME_TARGET },
            exerciseCount = exercises.size
        )
}

data class SessionSummary(
    val targetsCleared: Int,
    val volumeBuilt: Int,
    val exerciseCount: Int
)

data class HistorySummaryState(
    val overloadedToday: List<String>,
    val volumeToday: List<String>,
    val exercisesDoneTodayCount: Int
)

fun formatSet(set: ExerciseSet, unit: UnitSystem): String {
    val weightInUnit = unit.fromKg(set.weight)
    return FerreaGrammarFormatter.formatSetCompact(weightInUnit, set.reps, unit, set.durationSeconds)
}

fun describeSet(set: ExerciseSet, unit: UnitSystem, index: Int): String {
    val weightInUnit = unit.fromKg(set.weight)
    return FerreaGrammarFormatter.describeSet(weightInUnit, set.reps, unit, index, set.isWarmup, set.durationSeconds)
}
