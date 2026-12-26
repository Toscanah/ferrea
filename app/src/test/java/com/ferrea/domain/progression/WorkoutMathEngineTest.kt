package com.ferrea.domain.progression

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class WorkoutMathEngineTest {

    private fun e1rm(weight: Float, reps: Int, formula: OneRepMaxFormula) =
        WorkoutMathEngine.calculateOneRepMax(weight, reps, formula)

    @Test
    fun epleyIsWeightTimesOnePlusRepsOverThirty() {
        assertEquals(100f * (1f + 8f / 30f), e1rm(100f, 8, OneRepMaxFormula.EPLEY), 0.01f)
        assertEquals(126.67f, e1rm(100f, 8, OneRepMaxFormula.EPLEY), 0.01f)
        assertEquals(120f, e1rm(100f, 6, OneRepMaxFormula.EPLEY), 0.01f)
    }

    @Test
    fun brzyckiIsThirtySixOverThirtySevenMinusReps() {
        assertEquals(100f * 36f / 29f, e1rm(100f, 8, OneRepMaxFormula.BRZYCKI), 0.01f)
    }

    @Test
    fun epleyAndBrzyckiAreDifferentFormulas() {
        // They used to be the same equation; at 8 reps Epley is about 2% higher.
        assertNotEquals(e1rm(100f, 8, OneRepMaxFormula.EPLEY), e1rm(100f, 8, OneRepMaxFormula.BRZYCKI), 1f)
    }

    @Test
    fun aSingleIsItsWeightWhateverTheFormula() {
        OneRepMaxFormula.values().forEach { assertEquals(100f, e1rm(100f, 1, it), 0f) }
    }

    @Test
    fun noEstimateWithoutWeightOrBeyondTheTrustedRepRange() {
        OneRepMaxFormula.values().forEach {
            assertEquals(0f, e1rm(0f, 8, it), 0f)
            assertEquals(0f, e1rm(100f, 0, it), 0f)
            assertEquals(0f, e1rm(100f, EngineDefaults.MAX_ESTIMATE_REPS + 1, it), 0f)
        }
    }
}
