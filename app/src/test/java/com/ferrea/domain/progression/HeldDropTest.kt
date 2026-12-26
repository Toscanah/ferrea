package com.ferrea.domain.progression

import com.ferrea.data.local.datastore.AppSettings
import com.ferrea.domain.model.ExerciseSet
import com.ferrea.domain.model.progression.ProgressionCategory
import com.ferrea.domain.model.progression.ProgressionState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

/** A lower weight that missed the target needs a second session before it becomes the target. */
class HeldDropTest {
    private val day = 24L * 60 * 60 * 1000
    private val now = 2_000_000_000_000L
    private var nextId = 1L

    private fun set(weight: Float, reps: Int, daysAgo: Int) = ExerciseSet(
        id = nextId++,
        exerciseId = "ex1",
        reps = reps,
        weight = weight,
        note = "",
        timestamp = now - daysAgo * day
    )

    private fun calculate(sets: List<ExerciseSet>, target: Int = 12, step: Float = 5f): ProgressionState =
        WorkoutEngine.calculateProgressionOfExercise(sets, target, step, now, AppSettings())

    @Test
    fun oneBadDayAfterAClearedTargetKeepsTheNextWeight() {
        // 40 x 12 cleared, then a single 35 x 6 on a rough day.
        val state = calculate(listOf(set(40f, 12, 14), set(35f, 6, 8)))

        assertEquals(45f, state.nextWeight, 0.001f)
        assertEquals(ProgressionCategory.READY_TO_OVERLOAD, state.category)
        assertEquals(40f, state.previousWeight, 0.001f)
        assertNotNull(state.lighterSession)
    }

    @Test
    fun oneBadDayAfterAMissedTargetKeepsTheWeight() {
        val state = calculate(listOf(set(45f, 8, 14), set(40f, 6, 8)))

        assertEquals(45f, state.nextWeight, 0.001f)
        assertEquals(ProgressionCategory.BUILD_VOLUME, state.category)
    }

    @Test
    fun aSecondSessionAtTheLowerWeightMakesItReal() {
        val state = calculate(listOf(set(40f, 12, 21), set(35f, 6, 14), set(35f, 8, 7)))

        assertEquals(35f, state.nextWeight, 0.001f)
        assertNull(state.lighterSession)
    }

    @Test
    fun aDropOfTwoSessionsInARowFollowsTheNewestOne() {
        val state = calculate(listOf(set(40f, 12, 21), set(35f, 6, 14), set(30f, 8, 7)))

        // The newest is lower than the one before it and missed, so it waits for another session.
        assertEquals(35f, state.nextWeight, 0.001f)
    }

    @Test
    fun goingBackUpAfterTheBadDayUsesTheHeavySession() {
        val state = calculate(listOf(set(40f, 12, 21), set(35f, 6, 14), set(40f, 9, 7)))

        assertEquals(40f, state.nextWeight, 0.001f)
        assertNull(state.lighterSession)
    }

    @Test
    fun aLowerWeightThatClearedItsTargetIsNotHeld() {
        val state = calculate(listOf(set(40f, 12, 14), set(35f, 12, 8)))

        assertEquals(40f, state.nextWeight, 0.001f)
        assertNull(state.lighterSession)
    }

    @Test
    fun aDropAfterALongBreakIsNotHeld() {
        val state = calculate(listOf(set(40f, 12, 60), set(35f, 6, 8)))

        assertEquals(35f, state.nextWeight, 0.001f)
        assertNull(state.lighterSession)
    }

    @Test
    fun theHeldSessionDoesNotCountAsStalled() {
        val state = calculate(listOf(set(40f, 12, 14), set(35f, 6, 8)))

        assertEquals(0, state.staleSessionsCount)
    }

    @Test
    fun theSameSessionTodayDoesNotChangeWhatIsHeld() {
        // Logging today at 35 after the bad day: the reference is still the 40 session while today runs.
        val state = calculate(listOf(set(40f, 12, 14), set(35f, 6, 8), set(35f, 8, 0)))

        assertEquals(45f, state.nextWeight, 0.001f)
    }
}
