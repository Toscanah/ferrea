package com.ferrea.domain.progression

import com.ferrea.domain.model.StepScale
import com.ferrea.domain.model.progression.TargetOption

/**
 * The lighter set suggested after a working set. Display only; it never changes progression.
 *
 * It is based on effort, not on weight alone: the weight the last set implies at the target reps
 * (through the 1RM formula), times the [BackOffLevel] fraction (90% by default), rounded DOWN to the
 * step ladder, and never less than [BackOffLevel.minSteps] steps below the last set (two, one for Heavier).
 * So 65kg × 7 at a 10-rep target suggests 52.5kg (2.5kg steps), and a hard 75kg set never
 * suggests 70kg with 5kg steps. Repeating it keeps stepping down, like a drop set.
 */
object BackOff {
    fun calculate(
        topWeight: Float,
        topReps: Int,
        stepScale: StepScale,
        targetReps: Int,
        formula: OneRepMaxFormula = OneRepMaxFormula.EPLEY,
        level: BackOffLevel = BackOffLevel.STANDARD
    ): TargetOption? {
        if (topWeight <= 0f) return null

        // Weights below the set on the step ladder, heaviest first.
        val ladder = mutableListOf<Float>()
        var curr = topWeight
        while (true) {
            val prev = stepScale.previous(curr)
            if (prev >= curr || prev < stepScale.base || prev >= topWeight) break
            ladder.add(prev)
            curr = prev
        }
        if (ladder.isEmpty()) return null

        val ideal = equivalentWeight(topWeight, topReps, targetReps, formula) * level.fraction
        // Skip the first steps down; with only one step available, use it.
        val allowed = ladder.drop(level.minSteps - 1).ifEmpty { ladder }
        val weight = allowed.firstOrNull { it <= ideal + EngineDefaults.WEIGHT_EPSILON } ?: allowed.last()

        return TargetOption(weight, targetReps)
    }

    /** The weight that takes the same effort for [toReps] as [weight] did for [fromReps]. */
    private fun equivalentWeight(weight: Float, fromReps: Int, toReps: Int, formula: OneRepMaxFormula): Float {
        val oneRepMax = WorkoutMathEngine.calculateOneRepMax(weight, fromReps, formula)
        val perKg = WorkoutMathEngine.calculateOneRepMax(1f, toReps, formula)
        return if (oneRepMax <= 0f || perKg <= 0f) weight else oneRepMax / perKg
    }

}
