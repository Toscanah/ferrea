package com.ferrea.feature.trend.general

import com.ferrea.domain.progression.EngineDefaults
import com.ferrea.domain.model.ExerciseSet
import com.ferrea.domain.progression.WorkoutEngine
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SupportPromptTest {

    private fun sessions(count: Int): List<ExerciseSet> = (0 until count).map { index ->
        ExerciseSet(
            id = index.toLong() + 1,
            exerciseId = "ex1",
            reps = 8,
            weight = 80f,
            note = "",
            timestamp = index * (EngineDefaults.SESSION_THRESHOLD_MS + 1000L)
        )
    }

    @Test
    fun testHiddenBeforeMinimumSessions() {
        assertFalse(SupportPrompt.shouldShow(sessions(SupportPrompt.MIN_SESSIONS - 1), false, false))
    }

    @Test
    fun testShownAtMinimumSessions() {
        assertTrue(SupportPrompt.shouldShow(sessions(SupportPrompt.MIN_SESSIONS), false, false))
    }

    @Test
    fun testHiddenForSupporters() {
        assertFalse(SupportPrompt.shouldShow(sessions(SupportPrompt.MIN_SESSIONS), true, false))
    }

    @Test
    fun testHiddenAfterDismissal() {
        assertFalse(SupportPrompt.shouldShow(sessions(SupportPrompt.MIN_SESSIONS), false, true))
    }

    @Test
    fun testSetsInOneSessionCountOnce() {
        val sets = (0 until 30).map { index ->
            ExerciseSet(id = index.toLong() + 1, exerciseId = "ex1", reps = 8, weight = 80f, note = "", timestamp = index * 1000L)
        }
        assertFalse(SupportPrompt.shouldShow(sets, false, false))
    }
}
