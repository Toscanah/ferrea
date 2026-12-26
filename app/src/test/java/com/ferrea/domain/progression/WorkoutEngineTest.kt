package com.ferrea.domain.progression

import com.ferrea.useEnglishText
import com.ferrea.data.local.datastore.AppSettings
import com.ferrea.domain.mappers.toChipText
import com.ferrea.domain.mappers.toDisplayMessage
import com.ferrea.domain.model.ExerciseSet
import com.ferrea.domain.model.StepScale
import com.ferrea.domain.model.StepTier
import com.ferrea.domain.model.progression.ProgressionCategory
import com.ferrea.domain.model.progression.ProgressionSuggestion
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class WorkoutEngineTest {
    init {
        useEnglishText()
    }

    private val settings = AppSettings()
    private val thresholdMs = EngineDefaults.SESSION_THRESHOLD_MS
    private val defaultTarget = 10
    private val defaultStep = 2.5f

    private fun createSet(weight: Float, reps: Int, timestampOffsetMs: Long = 0): ExerciseSet {
        return ExerciseSet(
            id = System.currentTimeMillis() + timestampOffsetMs,
            exerciseId = "ex1",
            reps = reps,
            weight = weight,
            note = "",
            timestamp = System.currentTimeMillis() + timestampOffsetMs
        )
    }

    private fun calculate(sets: List<ExerciseSet>, targetReps: Int = defaultTarget, weightStep: Float = defaultStep) =
        WorkoutEngine.calculateProgressionOfExercise(
            sets = sets,
            targetReps = targetReps,
            weightStep = weightStep,
            relativeTime = System.currentTimeMillis(),
            settings = settings
        )

    @Test
    fun testSessionGrouping_3HoursApart_SameSession() {
        val set1 = createSet(20f, 10, -3 * 3600_000L)
        val set2 = createSet(20f, 10, 0)
        val sessions = listOf(set2, set1).groupIntoSessions(EngineDefaults.SESSION_THRESHOLD_MS)
        assertEquals(1, sessions.size)
        assertEquals(2, sessions[0].size)
    }

    @Test
    fun testSessionGrouping_5HoursApart_DifferentSessions() {
        val set1 = createSet(20f, 10, -5 * 3600_000L)
        val set2 = createSet(20f, 10, 0)
        val sessions = listOf(set2, set1).groupIntoSessions(EngineDefaults.SESSION_THRESHOLD_MS)
        assertEquals(2, sessions.size)
    }

    @Test
    fun testSessionGrouping_MorningAndEvening_TwoSessions() {
        // Morning workout (8h ago) and Evening workout (now) -> 8 hours apart (> 4h threshold)
        val morningSet = createSet(20f, 10, -8 * 3600_000L)
        val eveningSet = createSet(22.5f, 10, 0)
        val sessions = listOf(eveningSet, morningSet).groupIntoSessions(EngineDefaults.SESSION_THRESHOLD_MS)
        assertEquals(2, sessions.size)
    }

    @Test
    fun testNoHistory_StartTracking() {
        val state = calculate(emptyList())

        assertEquals(ProgressionCategory.OTHER, state.category)
        assert(state.progressionSuggestion is ProgressionSuggestion.StartTracking)
        val (title, body) = state.progressionSuggestion.toDisplayMessage()
        assertEquals("FIRST SESSION", title)
        assertEquals("Target: any weight × 10", body)
    }

    @Test
    fun testFirstSession_UnderTarget_StandardTarget() {
        // Today, under target
        val sets = listOf(createSet(20f, 8))
        val state = calculate(sets)

        assertEquals(ProgressionCategory.BUILD_VOLUME, state.category)
        assert(state.progressionSuggestion is ProgressionSuggestion.BuildVolume)
        // Since we logged a set today but missed the target, the engine calculates RepsRemaining
        assert((state.progressionSuggestion as ProgressionSuggestion.BuildVolume).reason is ProgressionSuggestion.VolumeReason.RepsRemaining)
        val (title, body) = state.progressionSuggestion.toDisplayMessage()
        assertEquals("SAME TARGET", title)
        assertEquals("Best: 20kg × 8 · Target: 10 reps (2 remaining)", body)
    }

    @Test
    fun testFirstSession_GoalReached() {
        // Today, hit target exactly
        val sets = listOf(createSet(20f, 10))
        val state = calculate(sets)

        assertEquals(ProgressionCategory.GOAL_REACHED, state.category)
        assert(state.progressionSuggestion is ProgressionSuggestion.GoalReached)
        val (title, body) = state.progressionSuggestion.toDisplayMessage()
        assertEquals("GOAL REACHED", title)
        assertEquals("Cleared 20kg × 10 · Next 22.5kg × 10", body)

        // Assert mathematical properties
        val suggestion = state.progressionSuggestion as ProgressionSuggestion.GoalReached
        assertEquals(22.5f, suggestion.nextWeight, 0.001f)
        assertEquals(20f, suggestion.weight, 0.001f)

        // setsToday correctly reports the current active session set count
        assertEquals(1, state.setsToday)
    }

    @Test
    fun testFirstSession_WarmupSet_IgnoresIt_NoChangeToSetsToday() {
        val warmupSets = listOf(createSet(10f, 15).copy(isWarmup = true))
        // Calling with only warmups should be identical to emptyList() behavior because they are stripped out by the VM boundary
        // We'll mimic the view model boundary stripping
        val workingSets = warmupSets.filter { !it.isWarmup }
        val state = calculate(workingSets)

        assertEquals(ProgressionCategory.OTHER, state.category)
        assertEquals(0, state.setsToday)
    }

    @Test
    fun testFirstSession_GoalReached_WithWarmups() {
        val sets = listOf(
            createSet(10f, 15).copy(isWarmup = true),
            createSet(20f, 10)
        )
        val state = calculate(sets.filter { !it.isWarmup })

        assertEquals(ProgressionCategory.GOAL_REACHED, state.category)
        assertEquals(1, state.setsToday) // warmups don't count towards setsToday
    }

    @Test
    fun testNextSession_ReadyToOverload() {
        // Yesterday we hit target. Today we just opened the app.
        val sets = listOf(createSet(20f, 10, -thresholdMs - 1000))
        val state = calculate(sets)

        assertEquals(ProgressionCategory.READY_TO_OVERLOAD, state.category)
        assert(state.progressionSuggestion is ProgressionSuggestion.OverloadReady)
        val (title, body) = state.progressionSuggestion.toDisplayMessage()
        assertEquals("NEW TARGET", title)
        assertEquals("Target: 22.5kg × 10", body)
    }

    @Test
    fun testNextSession_UnderTarget_StandardTarget() {
        // Yesterday we missed target. Today we just opened the app.
        val sets = listOf(createSet(20f, 8, -thresholdMs - 1000))
        val state = calculate(sets)

        assertEquals(ProgressionCategory.BUILD_VOLUME, state.category)
        assert(state.progressionSuggestion is ProgressionSuggestion.BuildVolume)
        // Since yesterday was under target and no sets today, the app tells us how many reps are left based on yesterday's performance
        assert((state.progressionSuggestion as ProgressionSuggestion.BuildVolume).reason is ProgressionSuggestion.VolumeReason.RepsRemaining)
        val (title, body) = state.progressionSuggestion.toDisplayMessage()
        assertEquals("SAME TARGET", title)
        assertEquals("Best: 20kg × 8 · Target: 10 reps (2 remaining)", body)
    }

    @Test
    fun testActiveSession_RepsRemaining_NextWeight() {
        // Yesterday we cleared 20x10. Next weight is 22.5.
        // Today we do 22.5x6
        val yesterdaySet = createSet(20f, 10, -thresholdMs - 1000)
        val todaySet = createSet(22.5f, 6, 0)
        val state = calculate(listOf(yesterdaySet, todaySet))

        assertEquals(ProgressionCategory.BUILD_VOLUME, state.category)
        assert(state.progressionSuggestion is ProgressionSuggestion.BuildVolume)
        assert((state.progressionSuggestion as ProgressionSuggestion.BuildVolume).reason is ProgressionSuggestion.VolumeReason.RepsRemaining)
        val (title, body) = state.progressionSuggestion.toDisplayMessage()
        assertEquals("SAME TARGET", title)
        assertEquals("Best: 22.5kg × 6 · Target: 10 reps (4 remaining)", body)
        assertEquals(6, state.repsAtNextWeight)
    }

    @Test
    fun testActiveSession_ShortOnReps() {
        // Yesterday we cleared 20x10. Next weight is 22.5.
        // Today we do 20x6. We went lighter than the next weight and performed worse than yesterday.
        val yesterdaySet = createSet(20f, 10, -thresholdMs - 1000)
        val todaySet = createSet(20f, 6, 0)
        val state = calculate(listOf(yesterdaySet, todaySet))

        assertEquals(ProgressionCategory.BUILD_VOLUME, state.category)
        assert(state.progressionSuggestion is ProgressionSuggestion.BuildVolume)
        assert((state.progressionSuggestion as ProgressionSuggestion.BuildVolume).reason is ProgressionSuggestion.VolumeReason.ShortOnReps)
        val (title, body) = state.progressionSuggestion.toDisplayMessage()
        assertEquals("SAME TARGET", title)
        assertEquals("4 reps short of last session · Target: 22.5kg × 10", body)
    }

    @Test
    fun testActiveSession_GoalReached() {
        // Yesterday we hit 20x10. Today we hit 22.5x10.
        val yesterdaySet = createSet(20f, 10, -thresholdMs - 1000)
        val todaySet = createSet(22.5f, 10, 0)
        val state = calculate(listOf(yesterdaySet, todaySet))

        assertEquals(ProgressionCategory.GOAL_REACHED, state.category)
        assert(state.progressionSuggestion is ProgressionSuggestion.GoalReached)
        val (title, body) = state.progressionSuggestion.toDisplayMessage()
        assertEquals("GOAL REACHED", title)
        assertEquals("Cleared 22.5kg × 10 · Next 25kg × 10", body)
        // With current logic, repsAtNextWeight relies on sets >= effectiveNextWeight.
        // effectiveNextWeight becomes 25. There are no sets at 25. repsAtNextWeight is 0.
        assertEquals(0, state.repsAtNextWeight)
    }

    @Test
    fun testActiveSession_MiracleSet() {
        // Yesterday we hit 20x10. Today we decide to do 30x10 directly.
        val yesterdaySet = createSet(20f, 10, -thresholdMs - 1000)
        val todaySet = createSet(30f, 10, 0)
        val state = calculate(listOf(yesterdaySet, todaySet))

        assertEquals(ProgressionCategory.GOAL_REACHED, state.category)
        assert(state.progressionSuggestion is ProgressionSuggestion.GoalReached)
        val (title, body) = state.progressionSuggestion.toDisplayMessage()
        assertEquals("GOAL REACHED", title)
        assertEquals("Cleared 30kg × 10 · Next 32.5kg × 10", body)

        // Matrix should center on 32.5kg
        val matrix = state.targetMatrix
        assert(matrix.isNotEmpty())
        val middleIndex = matrix.size / 2
        assertEquals(32.5f, matrix[middleIndex].weight, 0.001f)
    }

    @Test
    fun testBodyweight_UnderTarget() {
        val sets = listOf(createSet(0f, 8))
        val state = calculate(sets)

        assertEquals(ProgressionCategory.BUILD_VOLUME, state.category)
        val (title, body) = state.progressionSuggestion.toDisplayMessage()
        assertEquals("SAME TARGET", title)
        assertEquals("Target: 10 reps", body)
    }

    @Test
    fun testBodyweight_GoalReachedIsAlwaysBuildVolume() {
        // Since we explicitly guard `weight > 0f` for Goal Reached, bodyweight 0kg never hits GOAL_REACHED.
        val sets = listOf(createSet(0f, 15))
        val state = calculate(sets, targetReps = 10)

        // It should stay in BUILD_VOLUME because hitGoalToday requires weight > 0f
        assertEquals(ProgressionCategory.BUILD_VOLUME, state.category)
        val (title, body) = state.progressionSuggestion.toDisplayMessage()
        assertEquals("SAME TARGET", title)
        assertEquals("Target: 10 reps", body)
    }

    @Test
    fun testActiveSession_Overshoot() {
        // Yesterday 20x8 (target 20). Today 30x6: heavier, and 6 reps is enough to count.
        val yesterdaySet = createSet(20f, 8, -thresholdMs - 1000)
        val todaySet = createSet(30f, 6, 0)
        val state = calculate(listOf(yesterdaySet, todaySet))

        assertEquals(ProgressionCategory.BUILD_VOLUME, state.category)
        assertEquals(30f, state.nextWeight, 0.001f)
        assert((state.progressionSuggestion as ProgressionSuggestion.BuildVolume).reason is ProgressionSuggestion.VolumeReason.Overshoot)
        val (title, body) = state.progressionSuggestion.toDisplayMessage()
        assertEquals("SAME TARGET", title)
        assertEquals("Heavier weight kept · Target: 30kg × 10", body)
    }

    @Test
    fun testActiveSession_GoalReached_ThenLighterSet() {
        // This validates what happens if you hit your goal, and then do a backoff set
        val yesterdaySet = createSet(20f, 10, -thresholdMs - 1000)
        val todaySet1 = createSet(22.5f, 10, -5000) // Hit goal today!
        val todaySet2 = createSet(15f, 8, 0) // Backoff set

        val state = calculate(listOf(yesterdaySet, todaySet1, todaySet2))

        assertEquals(ProgressionCategory.GOAL_REACHED, state.category)
        val (title, body) = state.progressionSuggestion.toDisplayMessage()
        assertEquals("GOAL REACHED", title)
        assertEquals("Cleared 22.5kg × 10 · Next 25kg × 10", body)
    }

    @Test
    fun testDumbbellScaleClearingAndMatrix() {
        val dumbbellScale = StepScale(base = 2f, tiers = listOf(StepTier(from = 20f, step = 5f)))

        val set18 = createSet(18f, 8, -thresholdMs - 1000)
        val state1 = WorkoutEngine.calculateProgressionOfExercise(
            sets = listOf(set18),
            targetReps = 8,
            stepScale = dumbbellScale,
            relativeTime = System.currentTimeMillis(),
            settings = settings
        )
        assertEquals(20f, state1.nextWeight, 0.001f)
        val matrix1 = state1.targetMatrix.map { it.weight }
        assertEquals(listOf(18f, 20f, 25f), matrix1)

        val set20 = createSet(20f, 8, -thresholdMs - 1000)
        val state2 = WorkoutEngine.calculateProgressionOfExercise(
            sets = listOf(set20),
            targetReps = 8,
            stepScale = dumbbellScale,
            relativeTime = System.currentTimeMillis(),
            settings = settings
        )
        assertEquals(25f, state2.nextWeight, 0.001f)
        val matrix2 = state2.targetMatrix.map { it.weight }
        assertEquals(listOf(20f, 25f, 30f), matrix2)
    }

    @Test
    fun testStackScaleClearing() {
        val stackScale = StepScale(base = 5f, tiers = listOf(StepTier(from = 50f, step = 2f)))

        val state45 = WorkoutEngine.calculateProgressionOfExercise(
            sets = listOf(createSet(45f, 8, -thresholdMs - 1000)),
            targetReps = 8,
            stepScale = stackScale,
            relativeTime = System.currentTimeMillis(),
            settings = settings
        )
        assertEquals(50f, state45.nextWeight, 0.001f)

        val state50 = WorkoutEngine.calculateProgressionOfExercise(
            sets = listOf(createSet(50f, 8, -thresholdMs - 1000)),
            targetReps = 8,
            stepScale = stackScale,
            relativeTime = System.currentTimeMillis(),
            settings = settings
        )
        assertEquals(52f, state50.nextWeight, 0.001f)

        val state52 = WorkoutEngine.calculateProgressionOfExercise(
            sets = listOf(createSet(52f, 8, -thresholdMs - 1000)),
            targetReps = 8,
            stepScale = stackScale,
            relativeTime = System.currentTimeMillis(),
            settings = settings
        )
        assertEquals(54f, state52.nextWeight, 0.001f)
    }

    @Test
    fun testMultipleGoalsInOneSessionAcrossBoundary() {
        val dumbbellScale = StepScale(base = 2f, tiers = listOf(StepTier(from = 20f, step = 5f)))

        val now = System.currentTimeMillis()
        val set18 = createSet(18f, 8, -3000)
        val set20 = createSet(20f, 8, -2000)
        val set25 = createSet(25f, 8, -1000)

        val state1 = WorkoutEngine.calculateProgressionOfExercise(
            sets = listOf(set18),
            targetReps = 8,
            stepScale = dumbbellScale,
            relativeTime = now,
            settings = settings
        )
        assertEquals(20f, state1.nextWeight, 0.001f)

        val state2 = WorkoutEngine.calculateProgressionOfExercise(
            sets = listOf(set18, set20),
            targetReps = 8,
            stepScale = dumbbellScale,
            relativeTime = now,
            settings = settings
        )
        assertEquals(25f, state2.nextWeight, 0.001f)

        val state3 = WorkoutEngine.calculateProgressionOfExercise(
            sets = listOf(set18, set20, set25),
            targetReps = 8,
            stepScale = dumbbellScale,
            relativeTime = now,
            settings = settings
        )
        assertEquals(30f, state3.nextWeight, 0.001f)
    }

    @Test
    fun testBestRecentWeight_HybridLogic() {
        val now = System.currentTimeMillis()
        val oldHeavy = createSet(100f, 5, -100 * 24 * 3600_000L) // 100 days ago
        val recentHeavy = createSet(100f, 5, -20 * 24 * 3600_000L) // 20 days ago
        val recentLight = createSet(80f, 12, -10 * 24 * 3600_000L) // 10 days ago (higher 1RM than 100x5)
        val recentPoorQuality = createSet(105f, 1, -5 * 24 * 3600_000L) // 5 days ago (below targetReps/2 = 4)
        val recentTie = createSet(100f, 8, -2 * 24 * 3600_000L) // Tie on weight, wins on reps

        // Test 1: 100 days ago is outside the window, so it is shown as the last one, with its date
        val state1 = WorkoutEngine.calculateProgressionOfExercise(
            sets = listOf(oldHeavy),
            targetReps = 8,
            stepScale = StepScale.uniform(2.5f),
            relativeTime = now,
            settings = settings
        )
        assertEquals(100f, state1.bestWeight, 0f)
        assertEquals(5, state1.bestReps)
        assertEquals(oldHeavy.timestamp, state1.olderBestAt)

        // Test 2 & 4: 20 days ago (100x5) beats 10 days ago (80x12) due to absolute weight, but recentTie (100x8) wins overall
        val state2 = WorkoutEngine.calculateProgressionOfExercise(
            sets = listOf(recentHeavy, recentLight, recentTie),
            targetReps = 8,
            stepScale = StepScale.uniform(2.5f),
            relativeTime = now,
            settings = settings
        )
        assertEquals(100f, state2.bestWeight, 0f)
        assertEquals(8, state2.bestReps)

        // Test 3: Poor quality (1 rep when target is 8) is ignored even if it's the absolute heaviest (105)
        val state3 = WorkoutEngine.calculateProgressionOfExercise(
            sets = listOf(recentLight, recentPoorQuality),
            targetReps = 8,
            stepScale = StepScale.uniform(2.5f),
            relativeTime = now,
            settings = settings
        )
        assertEquals(80f, state3.bestWeight, 0f)
        assertEquals(12, state3.bestReps)

        // Test 5: No sets at all returns 0
        val state5 = WorkoutEngine.calculateProgressionOfExercise(
            sets = emptyList(),
            targetReps = 8,
            stepScale = StepScale.uniform(2.5f),
            relativeTime = now,
            settings = settings
        )
        assertEquals(0f, state5.bestWeight, 0f)
        assertEquals(0, state5.bestReps)
    }

    @Test
    fun testUniformScaleMatchesWeightStepOverload() {
        val set1 = createSet(20f, 10, -thresholdMs - 1000)
        val set2 = createSet(22.5f, 10, 0)
        val sets = listOf(set1, set2)

        val stateFloat = WorkoutEngine.calculateProgressionOfExercise(
            sets = sets,
            targetReps = 10,
            weightStep = 2.5f,
            relativeTime = System.currentTimeMillis(),
            settings = settings
        )

        val stateScale = WorkoutEngine.calculateProgressionOfExercise(
            sets = sets,
            targetReps = 10,
            stepScale = StepScale.uniform(2.5f),
            relativeTime = System.currentTimeMillis(),
            settings = settings
        )

        assertEquals(stateFloat.nextWeight, stateScale.nextWeight, 0.001f)
        assertEquals(stateFloat.category, stateScale.category)
        assertEquals(stateFloat.targetMatrix.map { it.weight }, stateScale.targetMatrix.map { it.weight })
    }

    @Test
    fun testWeightMigrationWithoutRepLoss() {
        val yesterdaySet = createSet(29f, 8, -thresholdMs - 1000)
        val todaySet = createSet(30f, 8, 0)
        val state = calculate(listOf(yesterdaySet, todaySet), targetReps = 12, weightStep = 5f)

        assertEquals(ProgressionCategory.BUILD_VOLUME, state.category)
        assertEquals(30f, state.nextWeight, 0.001f)
        assertEquals(8, state.repsAtNextWeight)

        val matrix = state.targetMatrix
        assert(matrix.isNotEmpty())
        val middleIndex = matrix.size / 2
        assertEquals(30f, matrix[middleIndex].weight, 0.001f)

        assert(state.progressionSuggestion is ProgressionSuggestion.BuildVolume)
        val reason = (state.progressionSuggestion as ProgressionSuggestion.BuildVolume).reason
        assert(reason is ProgressionSuggestion.VolumeReason.RepsRemaining)
        val repsRemaining = reason as ProgressionSuggestion.VolumeReason.RepsRemaining
        assertEquals(4, repsRemaining.repsLeft)
        assertEquals(12, repsRemaining.targetReps)
        assertEquals(30f, repsRemaining.weight, 0.001f)
    }

    @Test
    fun testHeavierSetTooShortToCount_TargetStays() {
        // Target 29 x 12. 35 x 5 is heavier, but 5 reps is below half the target (6), so it doesn't count.
        val yesterdaySet = createSet(29f, 8, -thresholdMs - 1000)
        val todaySet = createSet(35f, 5, 0)
        val state = calculate(listOf(yesterdaySet, todaySet), targetReps = 12, weightStep = 5f)

        assertEquals(ProgressionCategory.BUILD_VOLUME, state.category)
        assertEquals(29f, state.nextWeight, 0.001f)
        val reason = (state.progressionSuggestion as ProgressionSuggestion.BuildVolume).reason
        assert(reason is ProgressionSuggestion.VolumeReason.StandardTarget)
        assertEquals("Target: 29kg × 12", state.progressionSuggestion.toDisplayMessage().second)
    }

    @Test
    fun testOvershootWhenReadyToOverload() {
        val yesterdaySet = createSet(80f, 8, -thresholdMs - 1000)
        val todaySet = createSet(85f, 6, 0)
        val state = calculate(listOf(yesterdaySet, todaySet), targetReps = 8, weightStep = 2.5f)

        // Target was 82.5 x 8; 85 x 6 counts, so the target follows it now, as it would next session.
        assertEquals(ProgressionCategory.BUILD_VOLUME, state.category)
        assertEquals(85f, state.nextWeight, 0.001f)
        val reason = (state.progressionSuggestion as ProgressionSuggestion.BuildVolume).reason
        assert(reason is ProgressionSuggestion.VolumeReason.Overshoot)
        val overshoot = reason as ProgressionSuggestion.VolumeReason.Overshoot
        assertEquals(8, overshoot.targetReps)
        assertEquals(85f, overshoot.nextWeight, 0.001f)
    }

    @Test
    fun testLightFinisherThenHeavierSetToday_TargetFollowsTodaysSet() {
        // Normal 65 x 8, then a light finisher session at 55 x 8 (only 15% lighter, so not a deload). Its
        // lower weight missed the target and is the first one, so it is held and the target stays at 65:
        // today's 65 x 7 is simply the target weight, with 3 reps to go.
        val day = 24 * 60 * 60 * 1000L
        val normal = createSet(65f, 8, -3 * day)
        val finisher = createSet(55f, 8, -1 * day)
        val today = createSet(65f, 7, 0)
        val state = calculate(listOf(normal, finisher, today), targetReps = 10, weightStep = 2.5f)

        assertEquals(65f, state.nextWeight, 0.001f)
        val (title, body) = state.progressionSuggestion.toDisplayMessage()
        assertEquals("SAME TARGET", title)
        assertEquals("Best: 65kg × 7 · Target: 10 reps (3 remaining)", body)
    }

    @Test
    fun testTopSetPlusLighterBackOffSetIgnored() {
        val yesterdaySet = createSet(80f, 6, -thresholdMs - 1000)
        val todaySet1 = createSet(80f, 6, -1000)
        val todaySet2 = createSet(75f, 8, 0)
        val state = calculate(listOf(yesterdaySet, todaySet1, todaySet2), targetReps = 8)

        assertEquals(ProgressionCategory.BUILD_VOLUME, state.category)

        assert(state.progressionSuggestion is ProgressionSuggestion.BuildVolume)
        val reason = (state.progressionSuggestion as ProgressionSuggestion.BuildVolume).reason
        assert(reason is ProgressionSuggestion.VolumeReason.RepsRemaining)
        val repsRemaining = reason as ProgressionSuggestion.VolumeReason.RepsRemaining
        assertEquals(2, repsRemaining.repsLeft)
        assertEquals(8, repsRemaining.targetReps)
        assertEquals(80f, repsRemaining.weight, 0.001f)
    }

    @Test
    fun testDaysSinceLastPR_RespectsRelativeTime() {
        val simulatedNow = 1700000000000L
        val setTimestamp = simulatedNow - (10L * 24L * 60L * 60L * 1000L)
        val set = createSet(100f, 5, timestampOffsetMs = 0).copy(timestamp = setTimestamp)

        val state = WorkoutEngine.calculateProgressionOfExercise(
            sets = listOf(set),
            targetReps = 10,
            stepScale = StepScale.uniform(2.5f),
            relativeTime = simulatedNow,
            settings = settings
        )

        assertEquals(10, state.daysSinceLastPR)
    }

    @Test
    fun testEngine_NoSetsToday_BackOffNull() {
        val state = calculate(emptyList())
        assertNull(state.backOff)
    }

    @Test
    fun testEngine_UnflaggedWarmupFarBelowTarget_NoBackOff() {
        // Calf raise case: the target is 95kg and a 50kg warm-up was logged as a normal set.
        val yesterday = createSet(90f, 10, -thresholdMs - 1000)
        val warmup = createSet(50f, 8, 0)
        val state = calculate(listOf(yesterday, warmup), targetReps = 10, weightStep = 5f)
        assertNull(state.backOff)
    }

    @Test
    fun testEngine_LightSetAfterRealSet_StillBacksOff() {
        val yesterday = createSet(90f, 10, -thresholdMs - 1000)
        val top = createSet(95f, 6, -60_000)
        val light = createSet(50f, 8, 0)
        val state = calculate(listOf(yesterday, top, light), targetReps = 10, weightStep = 5f)
        assertNotNull(state.backOff)
    }

    @Test
    fun testDaysSinceLastPR_HeavierWeightWithLowerEst1RmCounts() {
        val now = 1700000000000L
        val day = 24L * 60L * 60L * 1000L
        val old = createSet(120f, 10).copy(timestamp = now - 14 * day)
        val heavier = createSet(125f, 7).copy(timestamp = now)
        val state = WorkoutEngine.calculateProgressionOfExercise(
            sets = listOf(heavier, old),
            targetReps = 8,
            stepScale = StepScale.uniform(2.5f),
            relativeTime = now,
            settings = settings
        )
        assertEquals(0, state.daysSinceLastPR)
    }

    @Test
    fun testEngine_BackOffLevelChangesOnlyTheBackOffWeight() {
        val sets = listOf(createSet(80f, 6, -thresholdMs - 1000), createSet(80f, 6, 0))
        fun state(level: BackOffLevel) = WorkoutEngine.calculateProgressionOfExercise(
            sets = sets,
            targetReps = 8,
            weightStep = 2.5f,
            relativeTime = System.currentTimeMillis(),
            settings = settings.copy(backOffLevel = level)
        )

        // Same set as above: 75.8kg for 8 reps is the ideal at 100%.
        assertEquals(62.5f, state(BackOffLevel.LIGHTER).backOff!!.weight, 0.001f)
        assertEquals(67.5f, state(BackOffLevel.STANDARD).backOff!!.weight, 0.001f)
        assertEquals(70f, state(BackOffLevel.HEAVIER).backOff!!.weight, 0.001f)

        val standard = state(BackOffLevel.STANDARD)
        val heavier = state(BackOffLevel.HEAVIER)
        assertEquals(standard.category, heavier.category)
        assertEquals(standard.nextWeight, heavier.nextWeight, 0.001f)
        assertEquals(standard.targetMatrix.map { it.weight }, heavier.targetMatrix.map { it.weight })
    }

    @Test
    fun testEngine_After80x6_BackOff65x8() {
        val yesterdaySet = createSet(80f, 6, -thresholdMs - 1000)
        val stateBefore = calculate(listOf(yesterdaySet), targetReps = 8, weightStep = 2.5f)

        val todaySet = createSet(80f, 6, 0)
        val stateAfter = calculate(listOf(yesterdaySet, todaySet), targetReps = 8, weightStep = 2.5f)

        assertNotNull(stateAfter.backOff)
        // 80 x 6 is about 96kg by Epley; the same effort for 8 reps is 75.8kg, 90% of it 68.2kg, which
        // rounds down to 67.5 on the 2.5kg ladder (the Epley option used to compute Brzycki, which gave 65).
        assertEquals(67.5f, stateAfter.backOff!!.weight, 0.001f)
        assertEquals(8, stateAfter.backOff.reps)

        // Category, nextWeight and matrix are unchanged from before
        assertEquals(stateBefore.category, stateAfter.category)
        assertEquals(stateBefore.nextWeight, stateAfter.nextWeight, 0.001f)
        assertEquals(stateBefore.targetMatrix.map { it.weight }, stateAfter.targetMatrix.map { it.weight })
    }

    @Test
    fun testEngine_SessionLastSet_IsNewestSetOfActiveSession() {
        val yesterdaySet = createSet(75f, 8, -thresholdMs - 1000)
        val todaySet1 = createSet(80f, 8, -1000)
        val todaySet2 = createSet(72.5f, 10, 0)
        val state = calculate(listOf(yesterdaySet, todaySet1, todaySet2), targetReps = 8, weightStep = 2.5f)

        assertEquals(72.5f, state.sessionLastWeight, 0.001f)
        assertEquals(10, state.sessionLastReps)
        assertEquals(75f, state.previousWeight, 0.001f)
    }

    @Test
    fun testEngine_NoActiveSession_SessionLastIsEmpty() {
        val yesterdaySet = createSet(75f, 8, -thresholdMs - 1000)
        val state = calculate(listOf(yesterdaySet), targetReps = 8, weightStep = 2.5f)

        assertEquals(0, state.sessionLastReps)
    }

    @Test
    fun testEngine_After80x8_GoalReached_BackOff70x8() {
        val yesterdaySet = createSet(80f, 7, -thresholdMs - 1000)
        val todaySet = createSet(80f, 8, 0)
        val state = calculate(listOf(yesterdaySet, todaySet), targetReps = 8, weightStep = 2.5f)

        assertEquals(ProgressionCategory.GOAL_REACHED, state.category)
        assertEquals(82.5f, state.nextWeight, 0.001f)
        assertNotNull(state.backOff)
        assertEquals(70f, state.backOff!!.weight, 0.001f)
        assertEquals(8, state.backOff.reps)
    }

    @Test
    fun testEngine_After80x6_Then72_5x8_BackOffFollowsLatestSet() {
        val yesterdaySet = createSet(80f, 6, -thresholdMs - 1000)
        val todaySet1 = createSet(80f, 6, -1000)
        val todaySet2 = createSet(72.5f, 8, 0)
        val state = calculate(listOf(yesterdaySet, todaySet1, todaySet2), targetReps = 8, weightStep = 2.5f)

        assertNotNull(state.backOff)
        assertEquals(65.0f, state.backOff!!.weight, 0.001f)
        assertEquals(8, state.backOff.reps)

        assert(state.progressionSuggestion is ProgressionSuggestion.BuildVolume)
        val reason = (state.progressionSuggestion as ProgressionSuggestion.BuildVolume).reason
        assert(reason is ProgressionSuggestion.VolumeReason.RepsRemaining)
        val repsRemaining = reason as ProgressionSuggestion.VolumeReason.RepsRemaining
        assertEquals(2, repsRemaining.repsLeft)
        assertEquals(8, repsRemaining.targetReps)
        assertEquals(80f, repsRemaining.weight, 0.001f)
    }

    @Test
    fun testEngine_RepsOnlyExercise_BackOffNull() {
        val set = createSet(0f, 8, 0)
        val state = WorkoutEngine.calculateSingleMetricProgression(listOf(set))
        assertNull(state.backOff)
    }

    @Test
    fun testStaleSessionsCount_AccumulatesAndResets() {
        val gap = 2 * thresholdMs
        val sess1 = createSet(80f, 6, -3 * gap)
        val sess2 = createSet(80f, 6, -2 * gap)
        val sess3 = createSet(80f, 7, -1 * gap)

        // Active session today with 3 completed stale sessions prior
        val activeSet = createSet(80f, 5, 0)
        val state3Stale = calculate(listOf(sess1, sess2, sess3, activeSet), targetReps = 8)
        assertEquals(3, state3Stale.staleSessionsCount)

        // If sess1 was cleared (80x8), the streak from active session looking backwards is 2 (sess3 & sess2)
        val sess1Cleared = createSet(80f, 8, -3 * gap)
        val state2Stale = calculate(listOf(sess1Cleared, sess2, sess3, activeSet), targetReps = 8)
        assertEquals(2, state2Stale.staleSessionsCount)
    }

    @Test
    fun testFindGoalClearedSetIds_WarmupsAndWeightThresholds() {
        val warmup = createSet(40f, 10, -3000).copy(isWarmup = true)
        val set1BelowReps = createSet(80f, 6, -2000)
        val set2Cleared = createSet(80f, 8, -1000)
        val set3LighterClearedReps = createSet(70f, 8, 0)

        val sets = listOf(warmup, set1BelowReps, set2Cleared, set3LighterClearedReps)
        val clearedIds = WorkoutEngine.findGoalClearedSetIds(
            sets = sets,
            targetReps = 8,
            initialTargetWeight = 80f
        )

        assertEquals(setOf(set2Cleared.id), clearedIds)
    }

    @Test
    fun testWeightMigration_SameRepsOnHeavierWeightOffFailedSession() {
        // Yesterday failed target: 80kg x 6 (target 8)
        val yesterdaySet = createSet(80f, 6, -thresholdMs - 1000)
        // Today user attempts heavier weight 82.5kg and achieves equal reps (6)
        val todaySet = createSet(82.5f, 6, 0)

        val state = calculate(listOf(yesterdaySet, todaySet), targetReps = 8, weightStep = 2.5f)

        // Migration condition triggers: todayMaxReps (6) >= refReps (6) and todayWeight (82.5) > refWeight (80)
        assertEquals(ProgressionCategory.BUILD_VOLUME, state.category)
        assertEquals(82.5f, state.nextWeight, 0.001f)

        assert(state.progressionSuggestion is ProgressionSuggestion.BuildVolume)
        val reason = (state.progressionSuggestion as ProgressionSuggestion.BuildVolume).reason
        assert(reason is ProgressionSuggestion.VolumeReason.RepsRemaining)
        val repsRemaining = reason as ProgressionSuggestion.VolumeReason.RepsRemaining
        assertEquals(2, repsRemaining.repsLeft)
        assertEquals(8, repsRemaining.targetReps)
        assertEquals(82.5f, repsRemaining.weight, 0.001f)
    }
}
