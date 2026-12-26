package com.ferrea.domain.progression

import com.ferrea.data.local.datastore.AppSettings
import com.ferrea.domain.model.ExerciseSet
import com.ferrea.domain.model.progression.ProgressionCategory
import com.ferrea.domain.model.progression.ProgressionState
import org.junit.Assert.assertEquals
import org.junit.Test

/** A session of heavy singles (a max test) must not become the reference; a plain bad day must still count. */
class MaxTestSessionTest {
    private val day = 24L * 60 * 60 * 1000
    private val now = 2_000_000_000_000L
    private var nextId = 1L

    private fun set(weight: Float, reps: Int, daysAgo: Int) = ExerciseSet(
        id = nextId++, exerciseId = "ex1", reps = reps, weight = weight, note = "",
        timestamp = now - daysAgo * day
    )

    private fun calculate(sets: List<ExerciseSet>): ProgressionState =
        WorkoutEngine.calculateProgressionOfExercise(sets, 8, 2.5f, now, AppSettings())

    @Test
    fun aSingleOnlyMaxTestDoesNotRaiseTheTarget() {
        // 80 x 8 cleared, then a day of only 100 x 1: the target is the 82.5 that 80 x 8 earned, not 100.
        val state = calculate(listOf(set(80f, 8, 10), set(100f, 1, 3)))

        assertEquals(82.5f, state.nextWeight, 0.001f)
        assertEquals(80f, state.previousWeight, 0.001f)
        assertEquals(ProgressionCategory.READY_TO_OVERLOAD, state.category)
    }

    @Test
    fun aBadDayAtTheSameWeightStillKeepsTheTarget() {
        // 80 x 8 cleared, then 80 x 3 only: reference is the bad day, so the target stays at 80.
        val state = calculate(listOf(set(80f, 8, 10), set(80f, 3, 3)))

        assertEquals(80f, state.nextWeight, 0.001f)
        assertEquals(ProgressionCategory.BUILD_VOLUME, state.category)
    }

    @Test
    fun aSingleOnlyFirstSessionIsStillTheOnlyReference() {
        // Nothing older to compare with, so it is used as before.
        val state = calculate(listOf(set(100f, 1, 3)))

        assertEquals(100f, state.nextWeight, 0.001f)
    }
}
