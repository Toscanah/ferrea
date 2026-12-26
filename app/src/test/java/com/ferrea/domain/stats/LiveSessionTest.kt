package com.ferrea.domain.stats

import com.ferrea.data.local.datastore.AppSettings
import com.ferrea.domain.TimeUnits
import com.ferrea.domain.model.Category
import com.ferrea.domain.model.Equipment
import com.ferrea.domain.model.Exercise
import com.ferrea.domain.model.ExerciseSet
import com.ferrea.domain.model.progression.ProgressionCategory
import com.ferrea.domain.progression.ExerciseProgressionCalculator
import com.ferrea.domain.progression.OneRepMaxFormula
import com.ferrea.domain.progression.WorkoutEngine
import com.ferrea.domain.units.UnitSystem
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.ZonedDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * A workout still inside its 4-hour window (so not "finished") shows up on Stats as soon as it is logged:
 * the graph, the records, Best recent, tonnage, the consistency grid, the lists and the export. The only
 * things that wait are listed in the last tests, so this file is the record of what waits and what does not.
 */
class LiveSessionTest {

    private val zone = ZoneOffset.UTC
    // Tuesday 1 December 2026, 21:00 UTC. The workout below ended an hour before.
    private val now = ZonedDateTime.of(2026, 12, 1, 21, 0, 0, 0, zone).toInstant().toEpochMilli()
    private val day = 24 * TimeUnits.HOUR_MS
    private val settings = AppSettings()

    private val bench = Exercise("bench", "Bench", Category.CHEST, Equipment.BARBELL, preferredTargetReps = 8)
    private var nextId = 1L

    private fun set(weight: Float, reps: Int, daysAgo: Int, minutesBefore: Int = 0) = ExerciseSet(
        id = nextId++, exerciseId = "bench", reps = reps, weight = weight, note = "",
        timestamp = now - daysAgo * day - minutesBefore * TimeUnits.MINUTE_MS - 60 * TimeUnits.MINUTE_MS
    )

    private val earlier = listOf(set(80f, 8, daysAgo = 14), set(82.5f, 8, daysAgo = 7))
    private val today = listOf(set(85f, 8, daysAgo = 0, minutesBefore = 10), set(85f, 10, daysAgo = 0))
    private val all = earlier + today

    private fun state(sets: List<ExerciseSet> = all, at: Long = now) =
        ExerciseProgressionCalculator.calculate(bench, sets, settings, at, withTrendCategories = true)

    @Test
    fun theGraphHasTodaysSessionAndMarksItCleared() {
        val trends = state().sessionTrends

        assertEquals(3, trends.size)
        assertEquals(85f, trends.last().maxWeightValue, 0f)
        assertEquals(today.first().timestamp, trends.last().timestamp)
        assertEquals(ProgressionCategory.GOAL_REACHED, trends.last().category)
    }

    @Test
    fun recordsAndTheEstimateCountTodaysSets() {
        val s = state()

        assertEquals(today.last().timestamp, s.lastPrSet!!.timestamp)
        assertEquals(85f * (1 + 10 / 30f), s.allTimeBest1RM, 0.001f)
        assertEquals(85f, s.allTimeMaxWeightSet!!.weight, 0f)
    }

    @Test
    fun bestRecentCountsTodaysSets() {
        val s = state()

        assertEquals(85f, s.bestWeight, 0f)
        assertEquals(10, s.bestReps)
        assertEquals(null, s.olderBestAt)
    }

    @Test
    fun tonnageCountsTodaysSets() {
        val expected = 80f * 8 + 82.5f * 8 + 85f * 8 + 85f * 10
        assertEquals(expected, WorkoutEngine.calculateTonnage(all), 0.01f)

        val summary = StatsSummaryBuilder.build(
            exercises = listOf(bench), sets = all, unit = UnitSystem.METRIC,
            progressionOf = { state() }, plateauThreshold = 4,
            formula = OneRepMaxFormula.EPLEY, now = now, zone = zone
        )
        assertEquals(expected.toInt(), summary.overview.lifetimeTonnage)
        assertEquals(LocalDate.of(2026, 12, 1), summary.overview.lastTrainingDate)
        assertEquals(85f * 8 + 85f * 10, summary.weeklyTonnage.last().tonnage.toFloat(), 0.01f)
    }

    @Test
    fun theConsistencyGridShowsTodayAsClearedAtOnce() {
        val days = trainingDays(all, zone) { _, upTo, at ->
            state(upTo, at).category == ProgressionCategory.GOAL_REACHED
        }

        assertEquals(TrainingDay(exercises = 1, cleared = 1), days[LocalDate.of(2026, 12, 1)])
    }

    @Test
    fun anExerciseWithHistoryIsListedAtOnceUnderNewTargets() {
        val s = state()

        assertEquals(ProgressionCategory.GOAL_REACHED, s.category)
        assertTrue(isListedInProgress(bench, s, today.last().timestamp, now))
    }

    // What does wait.

    @Test
    fun aFirstSessionIsNotListedUntilItEnds() {
        val first = state(today)
        assertFalse(isListedInProgress(bench, first, today.last().timestamp, now))

        // Five hours later the session has ended and the exercise is listed.
        val later = now + 5 * TimeUnits.HOUR_MS
        assertTrue(isListedInProgress(bench, state(today, later), today.last().timestamp, later))
    }

    @Test
    fun thePlateauCountTakesTodayInOnlyOnceItEnds() {
        val missed = listOf(set(80f, 6, daysAgo = 14), set(80f, 7, daysAgo = 7))
        val withToday = missed + set(80f, 7, daysAgo = 0)

        assertEquals(2, state(withToday).staleSessionsCount)
        assertEquals(3, state(withToday, now + 5 * TimeUnits.HOUR_MS).staleSessionsCount)
    }
}
