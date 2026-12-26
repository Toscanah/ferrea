package com.ferrea.domain.progression

import com.ferrea.data.local.datastore.AppSettings
import com.ferrea.domain.model.ExerciseSet
import com.ferrea.domain.model.progression.ProgressionCategory
import com.ferrea.domain.model.progression.ProgressionSuggestion
import com.ferrea.domain.model.progression.MetricReason
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WorkoutEngineRepsOnlyTest {

    private val settings = AppSettings()
    private val thresholdMs = EngineDefaults.SESSION_THRESHOLD_MS

    private fun createSet(reps: Int, timestampOffsetMs: Long = 0): ExerciseSet {
        return ExerciseSet(
            id = System.currentTimeMillis() + timestampOffsetMs,
            exerciseId = "ex_reps",
            reps = reps,
            weight = 0f,
            note = "",
            timestamp = System.currentTimeMillis() + timestampOffsetMs
        )
    }

    @Test
    fun testCaseA_NoSets_FirstSession() {
        val state = WorkoutEngine.calculateSingleMetricProgression(
            sets = emptyList(),
            ceiling = 20,
            settings = settings
        )

        assertEquals(ProgressionCategory.OTHER, state.category)
        assertTrue(state.progressionSuggestion is ProgressionSuggestion.SingleMetric)
        val reason = (state.progressionSuggestion as ProgressionSuggestion.SingleMetric).reason
        assertEquals(MetricReason.FirstSession, reason)
    }

    @Test
    fun testCaseB_FirstSession_Logged12() {
        val now = System.currentTimeMillis()
        val set12 = createSet(12, 0)
        val state = WorkoutEngine.calculateSingleMetricProgression(
            sets = listOf(set12),
            ceiling = 20,
            relativeTime = now,
            settings = settings
        )

        assertEquals(ProgressionCategory.BUILD_VOLUME, state.category)
        val reason = (state.progressionSuggestion as ProgressionSuggestion.SingleMetric).reason
        assertEquals(MetricReason.Target(target = 13, lastBest = 12), reason)
        assertEquals(1, state.setsToday)
    }

    @Test
    fun testCaseC_NextSession_NoSetsYet() {
        val now = System.currentTimeMillis()
        val prevSet = createSet(12, -thresholdMs - 1000)

        val state = WorkoutEngine.calculateSingleMetricProgression(
            sets = listOf(prevSet),
            ceiling = 20,
            relativeTime = now,
            settings = settings
        )

        assertEquals(ProgressionCategory.READY_TO_OVERLOAD, state.category)
        val reason = (state.progressionSuggestion as ProgressionSuggestion.SingleMetric).reason
        assertEquals(MetricReason.Target(target = 13, lastBest = 12), reason)
    }

    @Test
    fun testCaseD_NextSession_ThenLog10() {
        val now = System.currentTimeMillis()
        val prevSet = createSet(12, -thresholdMs - 1000)
        val todaySet = createSet(10, 0)

        val state = WorkoutEngine.calculateSingleMetricProgression(
            sets = listOf(prevSet, todaySet),
            ceiling = 20,
            relativeTime = now,
            settings = settings
        )

        assertEquals(ProgressionCategory.BUILD_VOLUME, state.category)
        val reason = (state.progressionSuggestion as ProgressionSuggestion.SingleMetric).reason
        assertEquals(MetricReason.Remaining(target = 13, repsLeft = 3), reason)
        assertEquals(1, state.setsToday)
    }

    @Test
    fun testFirstSession_WarmupSet_IgnoresIt_NoChangeToSetsToday() {
        val now = System.currentTimeMillis()
        val prevSet = createSet(12, -thresholdMs - 1000)
        val warmupToday = createSet(10, 0).copy(isWarmup = true)

        val workingSets = listOf(prevSet, warmupToday).filter { !it.isWarmup }

        val state = WorkoutEngine.calculateSingleMetricProgression(
            sets = workingSets,
            ceiling = 20,
            relativeTime = now,
            settings = settings
        )
        
        assertEquals(0, state.setsToday)
    }

    @Test
    fun testCaseE_Log13_ThenLog14() {
        val now = System.currentTimeMillis()
        val prevSet = createSet(12, -thresholdMs - 1000)
        val today13 = createSet(13, -1000)

        val state13 = WorkoutEngine.calculateSingleMetricProgression(
            sets = listOf(prevSet, today13),
            ceiling = 20,
            relativeTime = now,
            settings = settings
        )
        assertEquals(ProgressionCategory.GOAL_REACHED, state13.category)
        val reason13 = (state13.progressionSuggestion as ProgressionSuggestion.SingleMetric).reason
        assertEquals(MetricReason.GoalReached(cleared = 13, nextTarget = 14), reason13)

        val today14 = createSet(14, 0)
        val state14 = WorkoutEngine.calculateSingleMetricProgression(
            sets = listOf(prevSet, today13, today14),
            ceiling = 20,
            relativeTime = now,
            settings = settings
        )
        assertEquals(ProgressionCategory.GOAL_REACHED, state14.category)
        val reason14 = (state14.progressionSuggestion as ProgressionSuggestion.SingleMetric).reason
        assertEquals(MetricReason.GoalReached(cleared = 14, nextTarget = 15), reason14)
    }

    @Test
    fun testCaseF_RefBest19_Ceiling20_Log20_And_Log22() {
        val now = System.currentTimeMillis()
        val prev19 = createSet(19, -thresholdMs - 1000)

        // Log 20 -> AtCeiling(20)
        val today20 = createSet(20, -1000)
        val state20 = WorkoutEngine.calculateSingleMetricProgression(
            sets = listOf(prev19, today20),
            ceiling = 20,
            relativeTime = now,
            settings = settings
        )
        assertEquals(ProgressionCategory.GOAL_REACHED, state20.category)
        val reason20 = (state20.progressionSuggestion as ProgressionSuggestion.SingleMetric).reason
        assertEquals(MetricReason.AtCeiling(20), reason20)

        // Log 22 -> Still AtCeiling(20)
        val today22 = createSet(22, 0)
        val state22 = WorkoutEngine.calculateSingleMetricProgression(
            sets = listOf(prev19, today20, today22),
            ceiling = 20,
            relativeTime = now,
            settings = settings
        )
        assertEquals(ProgressionCategory.GOAL_REACHED, state22.category)
        val reason22 = (state22.progressionSuggestion as ProgressionSuggestion.SingleMetric).reason
        assertEquals(MetricReason.AtCeiling(20), reason22)
    }

    @Test
    fun testCaseG_RefBest20_NoActiveSession() {
        val now = System.currentTimeMillis()
        val prev20 = createSet(20, -thresholdMs - 1000)

        val state = WorkoutEngine.calculateSingleMetricProgression(
            sets = listOf(prev20),
            ceiling = 20,
            relativeTime = now,
            settings = settings
        )

        assertEquals(ProgressionCategory.READY_TO_OVERLOAD, state.category)
        val reason = (state.progressionSuggestion as ProgressionSuggestion.SingleMetric).reason
        assertEquals(MetricReason.AtCeiling(20), reason)
    }

    @Test
    fun testCaseH_WorseReferenceSessionKeepsTheTarget() {
        val now = System.currentTimeMillis()
        val session1 = createSet(18, -2 * thresholdMs - 2000)
        val session2 = createSet(10, -thresholdMs - 1000)

        val state = WorkoutEngine.calculateSingleMetricProgression(
            sets = listOf(session1, session2),
            ceiling = 20,
            relativeTime = now,
            settings = settings
        )

        // Session 2 is the reference session (refBest = 10), and the header still shows it. The target is the one
        // session 1 set (19): a session that misses the target leaves it where it was, like weight does.
        assertEquals(10, state.previousReps)
        val reason = (state.progressionSuggestion as ProgressionSuggestion.SingleMetric).reason
        assertEquals(MetricReason.Target(target = 19, lastBest = 10, held = true), reason)
        assertEquals(ProgressionCategory.BUILD_VOLUME, state.category)
    }

    @Test
    fun testCaseI_SessionBoundariesFollowThreshold() {
        val now = System.currentTimeMillis()

        // 3 hours apart = same session (active)
        val setSameSession1 = createSet(10, -3 * 3600_000L)
        val setSameSession2 = createSet(12, 0)

        val stateSame = WorkoutEngine.calculateSingleMetricProgression(
            sets = listOf(setSameSession1, setSameSession2),
            ceiling = 20,
            relativeTime = now,
            settings = settings
        )
        assertEquals(1, stateSame.daysCount)

        // 5 hours apart = 2 separate sessions
        val setPrevSession = createSet(10, -5 * 3600_000L)
        val setNextSession = createSet(12, 0)

        val stateDiff = WorkoutEngine.calculateSingleMetricProgression(
            sets = listOf(setPrevSession, setNextSession),
            ceiling = 20,
            relativeTime = now,
            settings = settings
        )
        assertEquals(2, stateDiff.daysCount)
    }
}
