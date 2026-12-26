package com.ferrea.feature.history

import com.ferrea.domain.progression.EngineDefaults
import com.ferrea.domain.model.Equipment
import com.ferrea.domain.model.Exercise
import com.ferrea.domain.model.ExerciseSet
import com.ferrea.domain.model.ProgressionMode
import com.ferrea.domain.model.progression.ProgressionCategory
import com.ferrea.domain.model.progression.ProgressionState
import com.ferrea.feature.history.ExerciseStatus
import com.ferrea.domain.progression.WorkoutEngine
import com.ferrea.domain.progression.groupIntoSessions
import java.time.Instant
import java.time.ZoneId
import com.ferrea.domain.text.Words
import com.ferrea.domain.text.Phrase

fun buildHistoryDay(
    allSets: List<ExerciseSet>,
    exercisesById: Map<String, Exercise>,
    selectedDayMillis: Long,
    zone: ZoneId = ZoneId.systemDefault(),
    progressionFor: (exerciseId: String, sets: List<ExerciseSet>, evaluationTime: Long) -> ProgressionState
): List<WorkoutSession> {
    if (allSets.isEmpty()) return emptyList()

    val sortedNewestFirst = allSets.sortedByDescending { it.timestamp }
    val rawSessions = sortedNewestFirst.groupIntoSessions(EngineDefaults.SESSION_THRESHOLD_MS)

    val selectedLocalDate = Instant.ofEpochMilli(selectedDayMillis).atZone(zone).toLocalDate()

    val matchingSessions = rawSessions.filter { rawSession ->
        val startMillis = rawSession.minOf { it.timestamp }
        val sessionStartDate = Instant.ofEpochMilli(startMillis).atZone(zone).toLocalDate()
        sessionStartDate == selectedLocalDate
    }

    val orderedSessions = matchingSessions.sortedBy { rawSession -> rawSession.minOf { it.timestamp } }

    return orderedSessions.map { rawSession ->
        val sessionStartMillis = rawSession.minOf { it.timestamp }
        val sessionEndMillis = rawSession.maxOf { it.timestamp }

        val exercisesInSession = rawSession
            .groupBy { it.exerciseId }
            .entries
            .sortedByDescending { (_, exerciseSets) -> exerciseSets.minOf { it.timestamp } }
            .map { (exerciseId, exerciseSetsInSession) ->
                val sortedSets = exerciseSetsInSession.sortedBy { it.timestamp }
                val lastSetOfExerciseTimestamp = sortedSets.last().timestamp
                val evaluationTime = lastSetOfExerciseTimestamp + 1000L

                val evaluationSets = allSets.filter { set ->
                    set.exerciseId == exerciseId && set.timestamp <= sessionEndMillis
                }

                val progressionState = progressionFor(exerciseId, evaluationSets, evaluationTime)

                val status = when (progressionState.category) {
                    ProgressionCategory.GOAL_REACHED -> ExerciseStatus.TARGET_CLEARED
                    ProgressionCategory.BUILD_VOLUME -> ExerciseStatus.SAME_TARGET
                    else -> ExerciseStatus.NONE
                }

                val exercise = exercisesById[exerciseId]
                val name = exercise?.name ?: Words(Phrase.UNKNOWN_EXERCISE)
                val equipment = exercise?.equipment ?: Equipment.OTHER
                val progressionMode = exercise?.progressionMode ?: ProgressionMode.WEIGHT_REPS
                val targetReps = exercise?.preferredTargetReps ?: 10
                val weightStep = exercise?.weightStepKg ?: 2.5f

                SessionExercise(
                    exerciseId = exerciseId,
                    name = name,
                    equipment = equipment,
                    progressionMode = progressionMode,
                    targetReps = targetReps,
                    weightStep = weightStep,
                    weightStepLb = exercise?.weightStepLb ?: 5f,
                    sets = sortedSets,
                    status = status,
                    progressionState = progressionState
                )
            }

        WorkoutSession(
            startMillis = sessionStartMillis,
            endMillis = sessionEndMillis,
            exercises = exercisesInSession
        )
    }
}
