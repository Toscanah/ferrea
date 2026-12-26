package com.ferrea.domain.progression

import com.ferrea.data.local.datastore.AppSettings
import com.ferrea.domain.TimeUnits
import com.ferrea.domain.model.Category
import com.ferrea.domain.model.Equipment
import com.ferrea.domain.model.Exercise
import com.ferrea.domain.model.ExerciseSet
import com.ferrea.domain.model.ProgressionMode
import com.ferrea.domain.model.progression.ProgressionCategory
import com.ferrea.domain.units.UnitSystem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** What Stats shows for one exercise when the history is old, unweighted, in pounds or out of order. */
class StatsEdgeCaseTest {

    private val now = 100_000 * TimeUnits.DAY_MS
    private val bench = Exercise("bench", "Bench", Category.CHEST, Equipment.BARBELL, preferredTargetReps = 8)
    private val pullUp = bench.copy(id = "bench", progressionMode = ProgressionMode.REPS_ONLY)
    private var nextId = 1L

    private fun set(weight: Float, reps: Int, daysAgo: Int, minute: Int = 0, warmup: Boolean = false) = ExerciseSet(
        id = nextId++, exerciseId = "bench", reps = reps, weight = weight, note = "",
        timestamp = now - daysAgo * TimeUnits.DAY_MS + minute * TimeUnits.MINUTE_MS, isWarmup = warmup
    )

    private fun stateOf(
        exercise: Exercise,
        vararg sets: ExerciseSet,
        settings: AppSettings = AppSettings()
    ) = ExerciseProgressionCalculator.calculate(exercise, sets.toList(), settings, now, withTrendCategories = true)

    @Test
    fun aGraphPointIsClearedWhenAnyOfItsSetsCleared() {
        val state = stateOf(
            bench,
            set(80f, 8, daysAgo = 4),
            set(82.5f, 6, daysAgo = 2),
            set(82.5f, 8, daysAgo = 2, minute = 5)
        )

        assertEquals(ProgressionCategory.GOAL_REACHED, state.sessionTrends.last().category)
    }

    @Test
    fun aRepsOnlyGraphPointIsJudgedOnTheWholeSessionToo() {
        val state = stateOf(
            pullUp,
            set(0f, 10, daysAgo = 4),
            set(0f, 9, daysAgo = 2),
            set(0f, 12, daysAgo = 2, minute = 5)
        )

        assertEquals(ProgressionCategory.GOAL_REACHED, state.sessionTrends.last().category)
    }

    @Test
    fun inPoundsAGraphPointStillNeedsAWholeStep() {
        val pounds = AppSettings(unitSystem = UnitSystem.IMPERIAL)
        val lb = { value: Float -> value * 0.45359237f }
        // 100lb cleared, so 105lb is next; 102.5lb is heavier but short of the step.
        val state = stateOf(
            bench.copy(weightStepLb = 5f),
            set(lb(100f), 8, daysAgo = 4),
            set(lb(102.5f), 8, daysAgo = 2),
            settings = pounds
        )

        assertEquals(ProgressionCategory.BUILD_VOLUME, state.sessionTrends.last().category)
        assertEquals(102.5f, state.sessionTrends.last().maxWeightValue, 0.01f)
    }

    @Test
    fun aGraphPointIsDatedByTheStartOfItsSession() {
        val first = set(80f, 8, daysAgo = 2)
        val state = stateOf(bench, first, set(80f, 8, daysAgo = 2, minute = 90))

        assertEquals(first.timestamp, state.sessionTrends.single().timestamp)
    }

    @Test
    fun theEstimateComesFromWeightedSetsOnly() {
        val state = stateOf(bench, set(0f, 15, daysAgo = 3), set(10f, 8, daysAgo = 2))

        assertEquals(10f, state.allTimeBestSet!!.weight, 0.001f)
        assertEquals(10f * (1 + 8 / 30f), state.allTimeBest1RM, 0.001f)
    }

    @Test
    fun withoutAnyWeightThereIsNoEstimate() {
        val state = stateOf(bench, set(0f, 15, daysAgo = 2))

        assertNull(state.allTimeBestSet)
        assertEquals(0f, state.allTimeBest1RM, 0f)
    }

    @Test
    fun aRecentBestHasNoEarlierDate() {
        val state = stateOf(bench, set(80f, 8, daysAgo = 2))

        assertEquals(80f, state.bestWeight, 0f)
        assertNull(state.olderBestAt)
    }

    @Test
    fun withNothingRecentTheLastWorkingSessionIsShownWithItsDate() {
        val lastWorking = set(80f, 8, daysAgo = 200)
        val state = stateOf(bench, set(90f, 8, daysAgo = 300), lastWorking, set(120f, 1, daysAgo = 150))

        assertEquals(80f, state.bestWeight, 0f)
        assertEquals(8, state.bestReps)
        assertEquals(lastWorking.timestamp, state.olderBestAt)
    }

    @Test
    fun onlySinglesEverStillShowsTheLastOne() {
        val single = set(120f, 1, daysAgo = 3)
        val state = stateOf(bench, single)

        assertEquals(120f, state.bestWeight, 0f)
        assertEquals(single.timestamp, state.olderBestAt)
    }

    @Test
    fun repsOnlyRecentMeansTheSameNinetyDays() {
        val recent = stateOf(pullUp, set(0f, 20, daysAgo = 100), set(0f, 12, daysAgo = 10))
        assertEquals(12, recent.bestReps)
        assertNull(recent.olderBestAt)

        val lastSet = set(0f, 12, daysAgo = 100)
        val old = stateOf(pullUp, set(0f, 15, daysAgo = 200), lastSet)
        assertEquals(12, old.bestReps)
        assertEquals(lastSet.timestamp, old.olderBestAt)
    }

    @Test
    fun warmUpsNeverCount() {
        val state = stateOf(bench, set(80f, 8, daysAgo = 2), set(100f, 8, daysAgo = 2, minute = 5, warmup = true))

        assertEquals(80f, state.bestWeight, 0f)
    }
}
