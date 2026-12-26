package com.ferrea.domain.model

import com.ferrea.domain.units.UnitSystem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class StepScaleTest {

    @Test
    fun testUniformScaleBehavesAsBefore() {
        val scale = StepScale.uniform(2.5f)

        assertEquals(2.5f, scale.stepUp(10f), 0.0f)
        assertEquals(2.5f, scale.stepDown(10f), 0.0f)
        assertEquals(12.5f, scale.next(10f), 0.0f)
        assertEquals(10f, scale.previous(12.5f), 0.0f)
        assertEquals(2.5f, scale.previous(2f), 0.0f)
    }

    @Test
    fun testDumbbellExampleBase2Tier20From5() {
        // Dumbbell example: base 2, tier (20, 5)
        val scale = StepScale(base = 2f, tiers = listOf(StepTier(from = 20f, step = 5f)))

        assertEquals(20f, scale.next(18f), 0.0f)
        assertEquals(25f, scale.next(20f), 0.0f)
        assertEquals(20f, scale.previous(25f), 0.0f)
        assertEquals(18f, scale.previous(20f), 0.0f)
    }

    @Test
    fun testStackExampleBase5Tier50From2() {
        // Stack example: base 5, tier (50, 2)
        val scale = StepScale(base = 5f, tiers = listOf(StepTier(from = 50f, step = 2f)))

        assertEquals(50f, scale.next(45f), 0.0f)
        assertEquals(52f, scale.next(50f), 0.0f)
        assertEquals(54f, scale.next(52f), 0.0f)
        assertEquals(50f, scale.previous(52f), 0.0f)
        assertEquals(45f, scale.previous(50f), 0.0f)
    }

    @Test
    fun testScaleWithThreeTiers() {
        // Base 2, tiers: (20, 5), (40, 2.5), (100, 10)
        // Unsorted input to verify sorting on construction
        val scale = StepScale(
            base = 2f,
            tiers = listOf(
                StepTier(from = 100f, step = 10f),
                StepTier(from = 20f, step = 5f),
                StepTier(from = 40f, step = 2.5f)
            )
        )

        // Below first tier
        assertEquals(2f, scale.stepUp(10f), 0.0f)
        assertEquals(12f, scale.next(10f), 0.0f)

        // At first tier boundary (20)
        assertEquals(5f, scale.stepUp(20f), 0.0f)
        assertEquals(25f, scale.next(20f), 0.0f)
        assertEquals(5f, scale.stepDown(25f), 0.0f)
        assertEquals(20f, scale.previous(25f), 0.0f)
        assertEquals(2f, scale.stepDown(20f), 0.0f)
        assertEquals(18f, scale.previous(20f), 0.0f)

        // At second tier boundary (40)
        assertEquals(2.5f, scale.stepUp(40f), 0.0f)
        assertEquals(42.5f, scale.next(40f), 0.0f)
        assertEquals(2.5f, scale.stepDown(42.5f), 0.0f)
        assertEquals(40f, scale.previous(42.5f), 0.0f)
        assertEquals(5f, scale.stepDown(40f), 0.0f)
        assertEquals(35f, scale.previous(40f), 0.0f)

        // At third tier boundary (100)
        assertEquals(10f, scale.stepUp(100f), 0.0f)
        assertEquals(110f, scale.next(100f), 0.0f)
        assertEquals(10f, scale.stepDown(110f), 0.0f)
        assertEquals(100f, scale.previous(110f), 0.0f)
        assertEquals(2.5f, scale.stepDown(100f), 0.0f)
        assertEquals(97.5f, scale.previous(100f), 0.0f)
    }

    @Test
    fun testRoundTripOnTierGrid() {
        val scale = StepScale(base = 2f, tiers = listOf(StepTier(from = 20f, step = 5f)))

        val gridWeights = listOf(2f, 4f, 16f, 18f, 20f, 25f, 30f, 35f, 40f)
        for (w in gridWeights) {
            val nextWeight = scale.next(w)
            val prevWeight = scale.previous(nextWeight)
            assertEquals("Failed round trip for w = $w", w, prevWeight, 0.0001f)
        }
    }

    @Test
    fun testClampAtMinimumBase() {
        val scale = StepScale(base = 5f, tiers = listOf(StepTier(from = 50f, step = 2f)))

        assertEquals(5f, scale.previous(2f), 0.0f)
        assertEquals(5f, scale.previous(0f), 0.0f)
        assertEquals(5f, scale.previous(-10f), 0.0f)
    }

    @Test
    fun testExerciseStepScaleFor() {
        val exerciseWithTiers = Exercise(
            id = "ex1",
            name = "Dumbbell Press",
            category = Category.CHEST,
            equipment = Equipment.DUMBBELL,
            preferredTargetReps = 8,
            weightStepKg = 2.0f,
            weightStepLb = 5.0f,
            stepTiersKg = listOf(StepTier(from = 20.0f, step = 5.0f)),
            stepTiersLb = listOf(StepTier(from = 50.0f, step = 10.0f))
        )

        val kgScale = exerciseWithTiers.stepScaleFor(UnitSystem.METRIC)
        assertEquals(2.0f, kgScale.base, 0.0f)
        assertEquals(1, kgScale.tiers.size)
        assertEquals(20.0f, kgScale.tiers[0].from, 0.0f)
        assertEquals(5.0f, kgScale.tiers[0].step, 0.0f)

        val lbScale = exerciseWithTiers.stepScaleFor(UnitSystem.IMPERIAL)
        assertEquals(5.0f, lbScale.base, 0.0f)
        assertEquals(1, lbScale.tiers.size)
        assertEquals(50.0f, lbScale.tiers[0].from, 0.0f)
        assertEquals(10.0f, lbScale.tiers[0].step, 0.0f)

        val exerciseNoTiers = Exercise(
            id = "ex2",
            name = "Bench Press",
            category = Category.CHEST,
            equipment = Equipment.BARBELL,
            preferredTargetReps = 8,
            weightStepKg = 2.5f,
            weightStepLb = 5.0f
        )
        val uniformKgScale = exerciseNoTiers.stepScaleFor(UnitSystem.METRIC)
        assertEquals(2.5f, uniformKgScale.base, 0.0f)
        assertTrue(uniformKgScale.tiers.isEmpty())
    }
}
