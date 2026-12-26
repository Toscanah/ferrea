package com.ferrea.domain.progression

import com.ferrea.useEnglishText
import com.ferrea.data.local.datastore.AppSettings
import com.ferrea.domain.formatter.FerreaGrammarFormatter
import com.ferrea.domain.mappers.toDisplayMessage
import com.ferrea.domain.model.Category
import com.ferrea.domain.model.Equipment
import com.ferrea.domain.model.Exercise
import com.ferrea.domain.model.ExerciseSet
import com.ferrea.domain.model.ProgressionMode
import com.ferrea.domain.model.buildLoggedSet
import com.ferrea.domain.model.progression.MetricReason
import com.ferrea.domain.model.progression.MetricUnit
import com.ferrea.domain.model.progression.ProgressionCategory
import com.ferrea.domain.model.progression.ProgressionSuggestion
import com.ferrea.domain.model.singleMetricCeiling
import com.ferrea.domain.model.singleMetricUnit
import com.ferrea.domain.units.UnitSystem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Timed exercises (plank, dead hang): the same engine as reps-only, counting seconds in their own column. */
class SingleMetricEngineTimedTest {
    init {
        useEnglishText()
    }

    private val settings = AppSettings()
    private val thresholdMs = EngineDefaults.SESSION_THRESHOLD_MS
    private val now = 10_000_000_000L

    /** A timed set. Its reps are deliberately noisy: the engine must read the seconds. */
    private fun hold(seconds: Int, offsetMs: Long = 0, reps: Int = 99): ExerciseSet = ExerciseSet(
        id = now + offsetMs,
        exerciseId = "plank",
        reps = reps,
        weight = 0f,
        note = "",
        timestamp = now + offsetMs,
        durationSeconds = seconds
    )

    private fun progression(sets: List<ExerciseSet>, ceiling: Int = 120) =
        WorkoutEngine.calculateSingleMetricProgression(
            sets = sets,
            ceiling = ceiling,
            unit = MetricUnit.SECONDS,
            relativeTime = now,
            settings = settings
        )

    private fun reasonOf(state: com.ferrea.domain.model.progression.ProgressionState): MetricReason {
        val suggestion = state.progressionSuggestion as ProgressionSuggestion.SingleMetric
        assertEquals(MetricUnit.SECONDS, suggestion.unit)
        return suggestion.reason
    }

    @Test
    fun noSetsIsTheFirstSession() {
        assertEquals(MetricReason.FirstSession, reasonOf(progression(emptyList())))
    }

    @Test
    fun firstHoldSetsTheTargetFiveSecondsHigher() {
        val state = progression(listOf(hold(30)))
        assertEquals(ProgressionCategory.BUILD_VOLUME, state.category)
        assertEquals(MetricReason.Target(target = 35, lastBest = 30), reasonOf(state))
    }

    @Test
    fun nextSessionTargetsLastBestPlusFive() {
        val state = progression(listOf(hold(40, -thresholdMs - 1000)))
        assertEquals(ProgressionCategory.READY_TO_OVERLOAD, state.category)
        assertEquals(MetricReason.Target(target = 45, lastBest = 40), reasonOf(state))
        assertEquals(40, state.previousReps)
    }

    @Test
    fun clearingTheTargetMovesItUpAgain() {
        val state = progression(listOf(hold(40, -thresholdMs - 1000), hold(45)))
        assertEquals(ProgressionCategory.GOAL_REACHED, state.category)
        assertEquals(MetricReason.GoalReached(cleared = 45, nextTarget = 50), reasonOf(state))
    }

    @Test
    fun aShorterHoldLeavesTheRemainingSeconds() {
        val state = progression(listOf(hold(40, -thresholdMs - 1000), hold(30)))
        assertEquals(ProgressionCategory.BUILD_VOLUME, state.category)
        assertEquals(MetricReason.Remaining(target = 45, repsLeft = 15), reasonOf(state))
    }

    @Test
    fun theTargetStopsAtTheCeiling() {
        val nearCeiling = progression(listOf(hold(118, -thresholdMs - 1000)))
        assertEquals(MetricReason.Target(target = 120, lastBest = 118), reasonOf(nearCeiling))

        val atCeiling = progression(listOf(hold(120, -thresholdMs - 1000)))
        assertEquals(MetricReason.AtCeiling(120), reasonOf(atCeiling))
    }

    @Test
    fun theLongestHoldOfASessionCounts() {
        val state = progression(listOf(hold(30, -thresholdMs - 3000), hold(50, -thresholdMs - 2000), hold(40, -thresholdMs - 1000)))
        assertEquals(MetricReason.Target(target = 55, lastBest = 50), reasonOf(state))
    }

    @Test
    fun aLongerHoldIsARecord() {
        val sets = listOf(hold(30, -3000), hold(45, -2000), hold(45, -1000), hold(40, 0))
        val records = PersonalRecords.history(
            sets, repsOnly = true, formula = settings.formulaModel, metric = { it.durationSeconds ?: 0 }
        )
        // A tie never counts, so the record keeps its first date.
        assertEquals(listOf(30, 45), records.map { it.durationSeconds })
    }

    @Test
    fun repsOnlyStillCountsReps() {
        val repsSet = ExerciseSet(
            id = 1, exerciseId = "pushup", reps = 12, weight = 0f, note = "",
            timestamp = now - thresholdMs - 1000, durationSeconds = null
        )
        val state = WorkoutEngine.calculateSingleMetricProgression(
            sets = listOf(repsSet), ceiling = 20, relativeTime = now, settings = settings
        )
        val suggestion = state.progressionSuggestion as ProgressionSuggestion.SingleMetric
        assertEquals(MetricUnit.REPS, suggestion.unit)
        assertEquals(MetricReason.Target(target = 13, lastBest = 12), suggestion.reason)
    }

    // --- Messages ---

    @Test
    fun messagesSayTheUnitOfAHold() {
        fun message(reason: MetricReason) =
            ProgressionSuggestion.SingleMetric(reason, MetricUnit.SECONDS).toDisplayMessage(UnitSystem.METRIC)

        assertEquals("FIRST SESSION" to "Target: as long as you can", message(MetricReason.FirstSession))
        assertEquals("NEW TARGET" to "Best: 40s · Target: 45s", message(MetricReason.Target(45, 40)))
        assertEquals("SAME TARGET" to "Target: 1m 05s (15s remaining)", message(MetricReason.Remaining(65, 15)))
        assertEquals("GOAL REACHED" to "Cleared 45s · Next 50s", message(MetricReason.GoalReached(45, 50)))
        assertEquals("AT CEILING" to "Target stays at 2m", message(MetricReason.AtCeiling(120)))
    }

    @Test
    fun durationsReadShortAndSpelledOut() {
        assertEquals("45s", FerreaGrammarFormatter.formatDuration(45))
        assertEquals("1m", FerreaGrammarFormatter.formatDuration(60))
        assertEquals("1m 05s", FerreaGrammarFormatter.formatDuration(65))
        assertEquals("1 second", FerreaGrammarFormatter.describeDuration(1))
        assertEquals("45 seconds", FerreaGrammarFormatter.describeDuration(45))
        assertEquals("1 minute 5 seconds", FerreaGrammarFormatter.describeDuration(65))
        assertEquals("2 minutes", FerreaGrammarFormatter.describeDuration(120))
        assertEquals("45s", FerreaGrammarFormatter.formatSetCompact(0f, 0, UnitSystem.METRIC, durationSeconds = 45))
    }

    // --- Exercise helpers and logged sets ---

    private fun plank(ceiling: Int? = null) = Exercise(
        id = "plank", name = "Bodyweight Plank", category = Category.CORE, equipment = Equipment.BODYWEIGHT,
        preferredTargetReps = 1, progressionMode = ProgressionMode.TIMED, durationCeilingSeconds = ceiling
    )

    @Test
    fun anExerciseSaysWhichNumberCounts() {
        assertEquals(MetricUnit.SECONDS, plank().singleMetricUnit())
        assertEquals(120, plank().singleMetricCeiling())
        assertEquals(90, plank(ceiling = 90).singleMetricCeiling())
        assertNull(plank().copy(progressionMode = ProgressionMode.WEIGHT_REPS).singleMetricUnit())
        assertEquals(MetricUnit.REPS, plank().copy(progressionMode = ProgressionMode.REPS_ONLY).singleMetricUnit())
        assertEquals(20, plank().copy(progressionMode = ProgressionMode.REPS_ONLY).singleMetricCeiling())
    }

    @Test
    fun aLoggedHoldStoresSecondsAndNoRepsOrWeight() {
        val set = buildLoggedSet(
            exerciseId = "plank", exercise = plank(), reps = 12, weight = 80f, unit = UnitSystem.METRIC,
            timestamp = now, isWarmup = false, targetRepsAtLog = 8, now = now, durationSeconds = 45
        )
        assertEquals(0, set.reps)
        assertEquals(0f, set.weight, 0f)
        assertEquals(45, set.durationSeconds)
        assertNull(set.targetRepsAtLog)
        assertNull(set.stepKgAtLog)
    }

    @Test
    fun otherExercisesNeverStoreADuration() {
        val set = buildLoggedSet(
            exerciseId = "bench", exercise = plank().copy(progressionMode = ProgressionMode.WEIGHT_REPS),
            reps = 8, weight = 60f, unit = UnitSystem.METRIC, timestamp = now, isWarmup = false,
            targetRepsAtLog = 8, now = now, durationSeconds = 45
        )
        assertEquals(8, set.reps)
        assertNull(set.durationSeconds)
    }

    @Test
    fun sessionsStillSplitAtFourHoursForHolds() {
        val state = progression(listOf(hold(40, -thresholdMs - 1000), hold(40, -2 * thresholdMs - 1000)))
        assertEquals(2, state.daysCount)
        // The first hold set the target (45); the second, 40, missed it, so it is the same target.
        assertTrue(state.category == ProgressionCategory.BUILD_VOLUME)
    }
}
