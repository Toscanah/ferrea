package com.ferrea.domain.stats

import com.ferrea.domain.model.ExerciseSet
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SessionCountTest {
    private val hour = 3_600_000L
    private val day = 24 * hour

    private fun set(at: Long, reps: Int, targetAtLog: Int? = null) = ExerciseSet(
        exerciseId = "x", reps = reps, weight = 20f, note = "", timestamp = at, targetRepsAtLog = targetAtLog
    )

    @Test
    fun noSetsIsNoSessions() {
        val result = countWorkingSessions(emptyList(), 10, repsOnly = false)
        assertEquals(0, result.count)
        assertNull(result.firstStartedAt)
    }

    @Test
    fun oneSetAtOrAboveTheFloorCounts() {
        assertEquals(1, countWorkingSessions(listOf(set(day, 5)), 10, repsOnly = false).count)
    }

    @Test
    fun aStraySetBelowTheFloorDoesNot() {
        // Target 10: the floor is 5, so 2 reps is not a working set.
        assertEquals(0, countWorkingSessions(listOf(set(day, 2)), 10, repsOnly = false).count)
    }

    @Test
    fun theFloorNeverGoesUnderTheQualityFloor() {
        // Target 4 would give 2, but the quality floor is 3.
        assertEquals(0, countWorkingSessions(listOf(set(day, 2)), 4, repsOnly = false).count)
        assertEquals(1, countWorkingSessions(listOf(set(day, 3)), 4, repsOnly = false).count)
    }

    @Test
    fun aSessionNeedsOnlyOneWorkingSet() {
        val sets = listOf(set(day, 2), set(day + 5 * 60_000, 9), set(day + 10 * 60_000, 2))
        assertEquals(1, countWorkingSessions(sets, 10, repsOnly = false).count)
    }

    @Test
    fun sessionsAreSplitAtFourHours() {
        val sets = listOf(set(day, 8), set(day + 5 * hour, 8), set(day + 2 * day, 8))
        val result = countWorkingSessions(sets, 10, repsOnly = false)
        assertEquals(3, result.count)
        assertEquals(day, result.firstStartedAt)
    }

    @Test
    fun theTargetItWasLoggedWithJudgesAnOldSession() {
        // Logged at target 10 (floor 5): 6 reps counted then, and still counts after the target moves to 20.
        val sets = listOf(set(day, 6, targetAtLog = 10))
        assertEquals(1, countWorkingSessions(sets, 20, repsOnly = false).count)
    }

    @Test
    fun repsOnlyCountsEverySession() {
        val sets = listOf(set(day, 1), set(3 * day, 2))
        assertEquals(2, countWorkingSessions(sets, 20, repsOnly = true).count)
    }

    @Test
    fun theFirstSessionDateIsTheOldestCountedStart() {
        // The oldest session only has a single, so it does not count and does not set the date.
        val sets = listOf(set(day, 1), set(5 * day, 8), set(7 * day, 8))
        assertEquals(5 * day, countWorkingSessions(sets, 10, repsOnly = false).firstStartedAt)
    }
}
