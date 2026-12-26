package com.ferrea.domain.stats

import com.ferrea.domain.TimeUnits
import com.ferrea.domain.model.Category
import com.ferrea.domain.model.Equipment
import com.ferrea.domain.model.Exercise
import com.ferrea.domain.model.progression.ProgressionCategory
import com.ferrea.domain.model.progression.ProgressionState
import com.ferrea.domain.model.progression.ProgressionSuggestion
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
