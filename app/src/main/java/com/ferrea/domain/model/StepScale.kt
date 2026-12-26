package com.ferrea.domain.model

import com.ferrea.domain.progression.EngineDefaults
import kotlinx.serialization.Serializable

@Serializable
data class StepTier(
    val from: Float,
    val step: Float
)

data class StepScale(
    val base: Float,
    val tiers: List<StepTier> = emptyList()
) {
    val sortedTiers: List<StepTier> = tiers.sortedBy { it.from }

    fun stepUp(w: Float): Float {
        val tier = sortedTiers.lastOrNull { it.from <= w + EngineDefaults.WEIGHT_EPSILON }
        return tier?.step ?: base
    }

    fun stepDown(w: Float): Float {
        val tier = sortedTiers.lastOrNull { it.from < w - EngineDefaults.WEIGHT_EPSILON }
        return tier?.step ?: base
    }

    fun next(w: Float): Float {
        return w + stepUp(w)
    }

    fun previous(w: Float): Float {
        val step = stepDown(w)
        return maxOf(base, w - step)
    }

    companion object {

        fun uniform(step: Float): StepScale = StepScale(base = step, tiers = emptyList())
    }
}
