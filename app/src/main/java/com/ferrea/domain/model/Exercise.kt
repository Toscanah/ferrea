package com.ferrea.domain.model

import com.ferrea.domain.model.progression.MetricUnit
import com.ferrea.domain.units.UnitSystem
import com.ferrea.domain.units.stepFor

data class Exercise(
    val id: String,
    val name: String,
    val category: Category,
    val equipment: Equipment,
    val preferredTargetReps: Int,
    val weightStepKg: Float = 2.5f,
    val weightStepLb: Float = 5f,
    val stepTiersKg: List<StepTier>? = null,
    val stepTiersLb: List<StepTier>? = null,
    val progressionMode: ProgressionMode = ProgressionMode.WEIGHT_REPS,
    val repsCeiling: Int? = null,
    /** Ceiling in seconds for a timed exercise. NULL means [DEFAULT_DURATION_CEILING_SECONDS]. */
    val durationCeilingSeconds: Int? = null,
    /**
     * Optional planned number of sets for this exercise (valid range 1..10).
     * NULL means off/disabled.
     */
    val plannedSets: Int? = null,
    val isUserEdited: Boolean = false,
    val isArchived: Boolean = false
) {
    val weightStep: Float get() = weightStepKg
}

/** What the single number of this exercise counts, or null for an exercise that has weight and reps. */
fun Exercise.singleMetricUnit(): MetricUnit? = when (progressionMode) {
    ProgressionMode.WEIGHT_REPS -> null
    ProgressionMode.REPS_ONLY -> MetricUnit.REPS
    ProgressionMode.TIMED -> MetricUnit.SECONDS
}

/** Where the target of a single-number exercise stops rising, in its own unit. */
fun Exercise.singleMetricCeiling(): Int = when (progressionMode) {
    ProgressionMode.TIMED -> durationCeilingSeconds ?: DEFAULT_DURATION_CEILING_SECONDS
    else -> repsCeiling ?: DEFAULT_REPS_CEILING
}

fun Exercise.stepScaleFor(unit: UnitSystem): StepScale {
    val base = stepFor(unit)
    val tiers = when (unit) {
        UnitSystem.METRIC -> stepTiersKg
        UnitSystem.IMPERIAL -> stepTiersLb
    } ?: emptyList()
    return StepScale(base = base, tiers = tiers)
}
