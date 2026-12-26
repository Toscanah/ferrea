package com.ferrea.domain.progression

import com.ferrea.domain.model.StepScale
import com.ferrea.domain.model.StepTier
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * Back-off = about 90% of the weight the last set implies at the target reps (via the 1RM
 * formula), rounded down to the step ladder, and always at least two steps below that set.
 */
class BackOffTest {

    @Test
    fun testSetAtTargetReps_RoundsDown() {
        // 80 x 8 at target 8: ideal 72 -> 70 (72.5 is above the ideal).
        val result = BackOff.calculate(topWeight = 80f, topReps = 8, stepScale = StepScale.uniform(2.5f), targetReps = 8)
        assertNotNull(result)
        assertEquals(70f, result!!.weight, 0.001f)
        assertEquals(8, result.reps)
    }

    @Test
    fun testFewerRepsThanTarget_GoesLower() {
        // 65 x 7 at target 10: about 60 for 10 reps, 90% is 54.1 -> 52.5 (55 is above it).
        val result = BackOff.calculate(topWeight = 65f, topReps = 7, stepScale = StepScale.uniform(2.5f), targetReps = 10)
        assertEquals(52.5f, result!!.weight, 0.001f)
        assertEquals(10, result.reps)
    }

    @Test
    fun testHardSetAt75_Step5_IsAtLeastTwoStepsDown() {
        // 75 x 8 at target 10: ideal 62.8 -> 60, never 70.
        val result = BackOff.calculate(topWeight = 75f, topReps = 8, stepScale = StepScale.uniform(5f), targetReps = 10)
        assertEquals(60f, result!!.weight, 0.001f)
    }

    @Test
    fun testTwoStepMinimumBeatsTheIdeal() {
        // 50 x 8 at target 8: ideal 45 is only one step down, so it goes to 40.
        val result = BackOff.calculate(topWeight = 50f, topReps = 8, stepScale = StepScale.uniform(5f), targetReps = 8)
        assertEquals(40f, result!!.weight, 0.001f)
    }

    @Test
    fun testOddStep_RoundsDown() {
        // 30 x 8, step 2: ideal 27 -> 26.
        val result = BackOff.calculate(topWeight = 30f, topReps = 8, stepScale = StepScale.uniform(2f), targetReps = 8)
        assertEquals(26f, result!!.weight, 0.001f)
    }

    @Test
    fun testTiers_Base2_Tier20Step5_Top25() {
        // Ladder below 25: 20, 18, 16... Two steps down is 18, which is under the ideal of 22.5.
        val scale = StepScale(base = 2f, tiers = listOf(StepTier(from = 20f, step = 5f)))
        val result = BackOff.calculate(topWeight = 25f, topReps = 8, stepScale = scale, targetReps = 8)
        assertEquals(18f, result!!.weight, 0.001f)
    }

    @Test
    fun testLevels_MoveTheIdealAndRoundDown() {
        // 65 x 7 at target 10: 60.1kg for 10 reps. 85% is 51.1 -> 50, 90% is 54.1 -> 52.5, 95% is 57.1 -> 55.
        val scale = StepScale.uniform(2.5f)
        fun at(level: BackOffLevel) =
            BackOff.calculate(topWeight = 65f, topReps = 7, stepScale = scale, targetReps = 10, level = level)!!.weight
        assertEquals(50f, at(BackOffLevel.LIGHTER), 0.001f)
        assertEquals(52.5f, at(BackOffLevel.STANDARD), 0.001f)
        assertEquals(55f, at(BackOffLevel.HEAVIER), 0.001f)
    }

    @Test
    fun testHeavier_AllowsOneStepDown_OthersKeepTwo() {
        // 50 x 8 at target 8, 5kg steps: 95% of 50 is 47.5, so one step down (45). The other levels need two (40).
        fun at(level: BackOffLevel) = BackOff.calculate(
            topWeight = 50f, topReps = 8, stepScale = StepScale.uniform(5f), targetReps = 8, level = level
        )!!.weight
        assertEquals(45f, at(BackOffLevel.HEAVIER), 0.001f)
        assertEquals(40f, at(BackOffLevel.STANDARD), 0.001f)
        assertEquals(40f, at(BackOffLevel.LIGHTER), 0.001f)
    }

    @Test
    fun testHeavier_HardSetStillGoesFurtherThanOneStep() {
        // 75 x 8 at target 10, 5kg steps: 71.3 for 10 reps * 95% = 67.7 -> 65, though 70 is one step down.
        val result = BackOff.calculate(
            topWeight = 75f, topReps = 8, stepScale = StepScale.uniform(5f), targetReps = 10, level = BackOffLevel.HEAVIER
        )
        assertEquals(65f, result!!.weight, 0.001f)
    }

    @Test
    fun testUnknownStoredLevel_FallsBackToStandard() {
        assertEquals(BackOffLevel.STANDARD, BackOffLevel.fromString(null))
        assertEquals(BackOffLevel.STANDARD, BackOffLevel.fromString("nonsense"))
        assertEquals(BackOffLevel.HEAVIER, BackOffLevel.fromString("heavier"))
    }

    @Test
    fun testOnlyOneStepAvailable_UsesIt() {
        val result = BackOff.calculate(topWeight = 5f, topReps = 8, stepScale = StepScale.uniform(2.5f), targetReps = 8)
        assertEquals(2.5f, result!!.weight, 0.001f)
    }

    @Test
    fun testTopEqualToBaseStep_ReturnsNull() {
        val result = BackOff.calculate(topWeight = 2.5f, topReps = 8, stepScale = StepScale.uniform(2.5f), targetReps = 8)
        assertNull(result)
    }

    @Test
    fun testTopZero_ReturnsNull() {
        val result = BackOff.calculate(topWeight = 0f, topReps = 8, stepScale = StepScale.uniform(2.5f), targetReps = 8)
        assertNull(result)
    }
}
