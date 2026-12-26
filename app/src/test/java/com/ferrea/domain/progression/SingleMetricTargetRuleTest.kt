package com.ferrea.domain.progression

import com.ferrea.data.local.datastore.AppSettings
import com.ferrea.domain.model.ExerciseSet
import com.ferrea.domain.model.progression.MetricReason
import com.ferrea.domain.model.progression.MetricUnit
import com.ferrea.domain.model.progression.ProgressionCategory
import com.ferrea.domain.model.progression.ProgressionState
import com.ferrea.domain.model.progression.ProgressionSuggestion
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Reps-only and timed targets follow the same rule as weight: reaching the target raises it, missing it
 * leaves it where it was. A bad day does not pull the target down to "last best plus one".
 */
class SingleMetricTargetRuleTest {

    private val now = 10_000_000_000L
    private val day = 2 * EngineDefaults.SESSION_THRESHOLD_MS

    /** One session of two sets: the best reps, and a lighter second set. */
    private fun repsSession(best: Int, daysAgo: Int, extra: Int = 0): List<ExerciseSet> = listOf(
        ExerciseSet(
            id = (daysAgo * 10).toLong(), exerciseId = "leg_raise", reps = best, weight = 0f, note = "",
            timestamp = now - daysAgo * day
        ),
        ExerciseSet(
            id = (daysAgo * 10 + 1).toLong(), exerciseId = "leg_raise", reps = (best - 3 - extra).coerceAtLeast(1),
            weight = 0f, note = "", timestamp = now - daysAgo * day + 60_000L
        )
    )

    private fun progression(bests: List<Int>, ceiling: Int = 25, todayBest: Int? = null): ProgressionState {
        val sets = bests.reversed().flatMapIndexed { index, best -> repsSession(best, daysAgo = index + 2) }
        val withToday = if (todayBest != null) {
            sets + ExerciseSet(
                id = 999, exerciseId = "leg_raise", reps = todayBest, weight = 0f, note = "", timestamp = now - 60_000L
            )
        } else sets
        return WorkoutEngine.calculateSingleMetricProgression(
            sets = withToday, ceiling = ceiling, relativeTime = now, settings = AppSettings()
        )
    }

    private fun reason(state: ProgressionState) = (state.progressionSuggestion as ProgressionSuggestion.SingleMetric).reason

    @Test
    fun clearingTheTargetEachSessionRaisesItByOne() {
        val state = progression(listOf(20, 21, 22, 23))
        assertEquals(ProgressionCategory.READY_TO_OVERLOAD, state.category)
        assertEquals(MetricReason.Target(target = 24, lastBest = 23), reason(state))
    }

    @Test
    fun aBadSessionLeavesTheTargetWhereItWas() {
        // 20, 21, 22, 23 set the target to 24; an 18 misses it, so the target stays at 24.
        val state = progression(listOf(20, 21, 22, 23, 18))
        assertEquals(ProgressionCategory.BUILD_VOLUME, state.category)
        assertEquals(MetricReason.Target(target = 24, lastBest = 18, held = true), reason(state))
        // The header still shows the real last session.
        assertEquals(18, state.previousReps)
    }

    @Test
    fun theTargetRisesAgainOnceItIsReached() {
        val state = progression(listOf(20, 21, 22, 23, 18, 24))
        assertEquals(ProgressionCategory.READY_TO_OVERLOAD, state.category)
        assertEquals(MetricReason.Target(target = 25, lastBest = 24), reason(state))
    }

    @Test
    fun twoMissesInARowKeepTheSameTarget() {
        val state = progression(listOf(20, 22, 15, 17))
        assertEquals(MetricReason.Target(target = 23, lastBest = 17, held = true), reason(state))
        assertEquals(ProgressionCategory.BUILD_VOLUME, state.category)
    }

    @Test
    fun threeMissesInARowRebaseTheTargetToTheirBestPlusOne() {
        // 22 set 23; 15, 17 and 16 all miss it, so the lasting drop becomes the baseline: 17 + 1.
        val state = progression(listOf(20, 22, 15, 17, 16))
        assertEquals(ProgressionCategory.READY_TO_OVERLOAD, state.category)
        assertEquals(MetricReason.Target(target = 18, lastBest = 16), reason(state))
    }

    @Test
    fun afterARebaseTheCountStartsAgain() {
        // Rebased to 18 after 15, 17 and 16; a 14 is the first miss of a new count, so 18 holds.
        val state = progression(listOf(20, 22, 15, 17, 16, 14))
        assertEquals(ProgressionCategory.BUILD_VOLUME, state.category)
        assertEquals(MetricReason.Target(target = 18, lastBest = 14, held = true), reason(state))
    }

    @Test
    fun aClearedSessionResetsTheMissCount() {
        // 15 and 17 miss 23, then a 23 clears it (target 24); two more misses are not three in a row.
        val state = progression(listOf(20, 22, 15, 17, 23, 10, 12))
        assertEquals(MetricReason.Target(target = 24, lastBest = 12, held = true), reason(state))
        assertEquals(ProgressionCategory.BUILD_VOLUME, state.category)
    }

    @Test
    fun theRebaseNeverMovesAboveTheCeiling() {
        val state = progression(listOf(24, 10, 12, 11), ceiling = 25)
        // 24 set 25 (the ceiling); 10, 12 and 11 rebase to 12 + 1.
        assertEquals(MetricReason.Target(target = 13, lastBest = 11), reason(state))
    }

    @Test
    fun aSessionBeyondTheTargetJumpsTheTargetToItsBestPlusOne() {
        // The target was 21 after the first session; a 24 clears it and sets 25.
        val state = progression(listOf(20, 24), ceiling = 30)
        assertEquals(MetricReason.Target(target = 25, lastBest = 24), reason(state))
    }

    @Test
    fun theTargetStopsAtTheCeiling() {
        val state = progression(listOf(23, 25), ceiling = 25)
        assertEquals(MetricReason.AtCeiling(25), reason(state))
    }

    @Test
    fun todayIsMeasuredAgainstTheHeldTarget() {
        // The target is 24 (held after the 18); 20 today leaves 4 to go.
        val state = progression(listOf(20, 21, 22, 23, 18), todayBest = 20)
        assertEquals(ProgressionCategory.BUILD_VOLUME, state.category)
        assertEquals(MetricReason.Remaining(target = 24, repsLeft = 4), reason(state))
    }

    @Test
    fun clearingTheHeldTargetTodayRaisesIt() {
        val state = progression(listOf(20, 21, 22, 23, 18), todayBest = 24)
        assertEquals(ProgressionCategory.GOAL_REACHED, state.category)
        assertEquals(MetricReason.GoalReached(cleared = 24, nextTarget = 25), reason(state))
    }

    @Test
    fun firstSessionStillSetsTheTargetFromItself() {
        val state = progression(emptyList(), todayBest = 12)
        assertEquals(MetricReason.Target(target = 13, lastBest = 12), reason(state))
    }

    // --- Sessions without progress (the plateau count) ---

    @Test
    fun noMissMeansNoStalledSessions() {
        assertEquals(0, progression(listOf(20, 21, 22, 23)).staleSessionsCount)
    }

    @Test
    fun everyMissInARowCounts() {
        // 23 sets the target to 24; then 18 and 17 miss it.
        assertEquals(1, progression(listOf(20, 21, 22, 23, 18)).staleSessionsCount)
        assertEquals(2, progression(listOf(20, 21, 22, 23, 18, 17)).staleSessionsCount)
    }

    @Test
    fun reachingTheTargetEndsTheCount() {
        assertEquals(0, progression(listOf(20, 21, 22, 23, 18, 17, 24)).staleSessionsCount)
    }

    @Test
    fun aRebaseDoesNotRestartTheCount() {
        // Three misses rebase the target to 20; the plateau count keeps going as long as no target is reached.
        assertEquals(3, progression(listOf(20, 21, 22, 23, 18, 17, 19)).staleSessionsCount)
        assertEquals(4, progression(listOf(20, 21, 22, 23, 18, 17, 19, 18)).staleSessionsCount)
        assertEquals(0, progression(listOf(20, 21, 22, 23, 18, 17, 19, 20)).staleSessionsCount)
    }

    @Test
    fun todaysSessionIsNotCountedWhileItIsRunning() {
        assertEquals(1, progression(listOf(20, 21, 22, 23, 18), todayBest = 10).staleSessionsCount)
    }

    // --- Timed: the same rule, in seconds ---

    @Test
    fun missedHoldsCountAsStalledSessions() {
        val sets = listOf(40, 45, 30, 35).reversed().mapIndexed { index, seconds ->
            val daysAgo = index + 2
            ExerciseSet(
                id = daysAgo.toLong(), exerciseId = "plank", reps = 0, weight = 0f, note = "",
                timestamp = now - daysAgo * day, durationSeconds = seconds
            )
        }
        val state = WorkoutEngine.calculateSingleMetricProgression(
            sets = sets, ceiling = 120, unit = MetricUnit.SECONDS, relativeTime = now, settings = AppSettings()
        )
        // 40 sets 45; 45 reaches it and sets 50; 30 and 35 both miss 50.
        assertEquals(2, state.staleSessionsCount)
    }

    @Test
    fun aShortHoldLeavesTheTimedTargetWhereItWas() {
        val sets = listOf(40, 45, 30).reversed().flatMapIndexed { index, seconds ->
            val daysAgo = index + 2
            listOf(
                ExerciseSet(
                    id = daysAgo.toLong(), exerciseId = "plank", reps = 0, weight = 0f, note = "",
                    timestamp = now - daysAgo * day, durationSeconds = seconds
                )
            )
        }
        val state = WorkoutEngine.calculateSingleMetricProgression(
            sets = sets, ceiling = 120, unit = MetricUnit.SECONDS, relativeTime = now, settings = AppSettings()
        )
        // 40 sets 45; 45 reaches it and sets 50; 30 misses 50, so 50 stays.
        assertEquals(ProgressionCategory.BUILD_VOLUME, state.category)
        assertEquals(MetricReason.Target(target = 50, lastBest = 30, held = true), reason(state))
    }
}
