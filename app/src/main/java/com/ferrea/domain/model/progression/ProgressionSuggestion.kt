package com.ferrea.domain.model.progression

/** What the single number of a [ProgressionSuggestion.SingleMetric] counts. */
enum class MetricUnit { REPS, SECONDS }

/** Why a single-number exercise has its target; every number is in the exercise's [MetricUnit]. */
sealed interface MetricReason {
    data object FirstSession : MetricReason
    /**
     * The target for the next session. [held] is true when the last session missed the previous target,
     * so the target stays where it was and is above [lastBest] by more than one step.
     */
    data class Target(val target: Int, val lastBest: Int, val held: Boolean = false) : MetricReason
    data class Remaining(val target: Int, val repsLeft: Int) : MetricReason
    data class GoalReached(val cleared: Int, val nextTarget: Int) : MetricReason
    data class AtCeiling(val ceiling: Int) : MetricReason
}

sealed interface ProgressionSuggestion {
    data class StartTracking(val targetReps: Int) : ProgressionSuggestion
    data class OverloadReady(
        val targetReps: Int,
        val nextWeight: Float,
        val lighterSessionSkipped: Boolean = false
    ) :
        ProgressionSuggestion

    data class GoalReached(val nextWeight: Float, val targetReps: Int, val weight: Float) : ProgressionSuggestion
    data class BuildVolume(
        val reason: VolumeReason,
        val lighterSessionSkipped: Boolean = false
    ) : ProgressionSuggestion
    /** Progression of an exercise that has one number to beat: reps (reps only) or seconds (timed). */
    data class SingleMetric(val reason: MetricReason, val unit: MetricUnit = MetricUnit.REPS) : ProgressionSuggestion

    sealed interface VolumeReason {
        data class Overshoot(val targetReps: Int, val nextWeight: Float) : VolumeReason
        data class RepsRemaining(val repsLeft: Int, val targetReps: Int, val weight: Float) : VolumeReason
        /** Same weight as the last session today, but fewer reps so far. */
        data class ShortOnReps(val repsShort: Int, val targetReps: Int, val nextWeight: Float) : VolumeReason
        data class StandardTarget(val targetReps: Int, val nextWeight: Float) : VolumeReason
    }
}
