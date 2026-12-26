package com.ferrea.domain.stats

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class TargetSharesTest {

    @Test
    fun theSharesAreOutOfBothCardsTogether() {
        assertEquals(TargetShares(19, 81, 21), targetShares(4, 17))
    }

    @Test
    fun roundingNeverAddsUpToMoreThanAHundred() {
        // 12.5% and 87.5% would both round up.
        assertEquals(TargetShares(13, 87, 8), targetShares(1, 7))
    }

    @Test
    fun noListedExerciseHasNoShare() {
        assertNull(targetShares(0, 0))
    }
}
