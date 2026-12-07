package com.ghisa.feature.history

import com.ghisa.domain.formatter.GhisaGrammarFormatter
import com.ghisa.domain.units.UnitSystem
import com.ghisa.domain.model.Equipment
import com.ghisa.domain.model.ExerciseSet
import com.ghisa.domain.model.ProgressionMode
import com.ghisa.domain.model.progression.ProgressionState
import com.ghisa.feature.history.ExerciseStatus
import com.ghisa.domain.units.fromKg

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
    return GhisaGrammarFormatter.formatSetCompact(weightInUnit, set.reps, unit, set.durationSeconds)
}

fun describeSet(set: ExerciseSet, unit: UnitSystem, index: Int): String {
    val weightInUnit = unit.fromKg(set.weight)
    return GhisaGrammarFormatter.describeSet(weightInUnit, set.reps, unit, index, set.isWarmup, set.durationSeconds)
}
