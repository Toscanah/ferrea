package com.ghisa.domain.stats

import com.ghisa.domain.TimeUnits
import com.ghisa.domain.model.Category
import com.ghisa.domain.model.Equipment
import com.ghisa.domain.model.Exercise
import com.ghisa.domain.model.progression.ProgressionCategory
import com.ghisa.domain.model.progression.ProgressionState
import com.ghisa.domain.model.progression.ProgressionSuggestion
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ProgressListingTest {

    private val now = 100_000 * TimeUnits.DAY_MS
    private val bench = Exercise("bench", "Bench", Category.CHEST, Equipment.BARBELL, preferredTargetReps = 8)

    private fun state(sessions: Int = 5, setsToday: Int = 0) = ProgressionState(
        category = ProgressionCategory.BUILD_VOLUME,
        latestWeight = 0f, latestReps = 0, latest1RM = 0f,
        previousWeight = 0f, previousReps = 0, previous1RM = 0f,
        nextWeight = 0f, progressionSuggestion = ProgressionSuggestion.StartTracking(10),
        daysCount = sessions, setsToday = setsToday, bestWeight = 0f, bestReps = 0
    )

    private fun listed(daysAgo: Int, exercise: Exercise = bench, state: ProgressionState = state()) =
        isListedInProgress(exercise, state, now - daysAgo * TimeUnits.DAY_MS, now)

    @Test
    fun anExerciseLoggedInTheLastNinetyDaysIsListed() {
        assertTrue(listed(daysAgo = 0))
        assertTrue(listed(daysAgo = 90))
        assertFalse(listed(daysAgo = 91))
    }

    @Test
    fun anArchivedExerciseIsNot() {
        assertFalse(listed(daysAgo = 1, exercise = bench.copy(isArchived = true)))
    }

    @Test
    fun aFirstSessionStillRunningIsNotListedYet() {
        assertFalse(listed(daysAgo = 0, state = state(sessions = 1, setsToday = 2)))
        assertTrue(listed(daysAgo = 2, state = state(sessions = 1, setsToday = 0)))
        assertTrue(listed(daysAgo = 0, state = state(sessions = 2, setsToday = 2)))
    }
}
