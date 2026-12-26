package com.ferrea.feature.workout

import com.ferrea.domain.units.UnitSystem
import com.ferrea.domain.mappers.toChipText
import com.ferrea.domain.mappers.toDisplayMessage
import com.ferrea.domain.model.Exercise
import com.ferrea.domain.model.progression.ProgressionState
import com.ferrea.domain.model.progression.ProgressionSuggestion
import com.ferrea.domain.formatter.FerreaGrammarFormatter
import com.ferrea.domain.model.progression.MetricReason
import com.ferrea.domain.model.progression.MetricUnit
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class WorkoutNotificationController @Inject constructor(
    private val notificationManager: WorkoutNotificationManager
) {
    private var currentRestTimerStart: Long = 0L

    fun updateNotification(
        exercise: Exercise?,
        progressionState: ProgressionState,
        unit: UnitSystem,
        isNotificationEnabled: Boolean,
        isSetJustAdded: Boolean = false,
        setTimestamp: Long = System.currentTimeMillis()
    ) {
        if (exercise == null || exercise.id == "-1" || !isNotificationEnabled) {
            currentRestTimerStart = 0L
            notificationManager.cancelNotification()
            return
        }

        if (isSetJustAdded) {
            currentRestTimerStart = setTimestamp
        }

        val (_, defaultMessage) = progressionState.progressionSuggestion.toDisplayMessage(
            unit, progressionState.repsAtNextWeight, includeLighterNote = false
        )

        var maxProgress = 0
        var currentProgress = 0
        var targetReps = exercise.preferredTargetReps
        var targetText = defaultMessage
        var chipText = progressionState.progressionSuggestion.toChipText(unit, progressionState.repsAtNextWeight)

        when (val suggestion = progressionState.progressionSuggestion) {
            is ProgressionSuggestion.StartTracking -> {
                targetReps = suggestion.targetReps
            }

            is ProgressionSuggestion.OverloadReady -> {
                targetReps = suggestion.targetReps
            }

            is ProgressionSuggestion.GoalReached -> {
                targetReps = suggestion.targetReps
                if (progressionState.repsAtNextWeight > 0) {
                    maxProgress = targetReps
                    currentProgress = progressionState.repsAtNextWeight
                }
            }

            is ProgressionSuggestion.BuildVolume -> {
                when (val reason = suggestion.reason) {
                    is ProgressionSuggestion.VolumeReason.Overshoot -> {
                        targetReps = reason.targetReps
                        maxProgress = 0
                    }
                    is ProgressionSuggestion.VolumeReason.RepsRemaining -> {
                        targetReps = reason.targetReps
                        maxProgress = targetReps
                        currentProgress = (maxProgress - reason.repsLeft).coerceAtLeast(0)
                    }
                    is ProgressionSuggestion.VolumeReason.StandardTarget -> {
                        targetReps = reason.targetReps
                    }
                    is ProgressionSuggestion.VolumeReason.ShortOnReps -> {
                        targetReps = reason.targetReps
                    }
                }
            }

            is ProgressionSuggestion.SingleMetric -> {
                when (val reason = suggestion.reason) {
                    is MetricReason.Remaining -> {
                        targetReps = reason.target
                        if (suggestion.unit == MetricUnit.SECONDS) {
                            // Seconds do not make a "6/8" count, so a hold shows its target time instead.
                            chipText = FerreaGrammarFormatter.formatDuration(reason.target)
                        } else {
                            maxProgress = reason.target
                            currentProgress = (reason.target - reason.repsLeft).coerceAtLeast(0)
                        }
                    }
                    is MetricReason.GoalReached -> {
                        targetReps = reason.nextTarget
                    }
                    is MetricReason.Target -> {
                        targetReps = reason.target
                    }
                    is MetricReason.AtCeiling -> {
                        targetReps = reason.ceiling
                    }
                    is MetricReason.FirstSession -> {
                        targetReps = exercise.preferredTargetReps
                    }
                }
            }
        }

        notificationManager.showActiveExerciseNotification(
            exerciseName = exercise.name,
            targetText = targetText,
            progress = currentProgress,
            maxProgress = maxProgress,
            targetReps = targetReps,
            restTimerStart = currentRestTimerStart,
            chipText = chipText,
        )
    }

    fun cancelNotification() {
        currentRestTimerStart = 0L
        notificationManager.cancelNotification()
    }
}
