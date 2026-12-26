package com.ferrea.domain.progression

import com.ferrea.useEnglishText
import com.ferrea.data.local.datastore.AppSettings
import com.ferrea.domain.mappers.toDisplayMessage
import com.ferrea.domain.model.ExerciseSet
import com.ferrea.domain.model.progression.ProgressionCategory
import com.ferrea.domain.model.progression.ProgressionState
import com.ferrea.domain.units.UnitSystem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class LighterSessionTest {
    init {
        useEnglishText()
    }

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

    private fun calculate(sets: List<ExerciseSet>, target: Int = 8, step: Float = 2.5f): ProgressionState =
        WorkoutEngine.calculateProgressionOfExercise(sets, target, step, now, AppSettings())

    @Test
    fun deloadKeepsTheTarget() {
        val state = calculate(listOf(set(100f, 8, 8), set(60f, 8, 3)))

        assertEquals(102.5f, state.nextWeight, 0.001f)
        assertEquals(ProgressionCategory.READY_TO_OVERLOAD, state.category)
        assertEquals(100f, state.previousWeight, 0.001f)
        assertEquals(60f, state.lighterSession!!.weight, 0.001f)
        assertEquals(8, state.lighterSession.reps)
        assertEquals(60f, state.previousSessionSets.single().weight, 0.001f)
    }

    @Test
    fun missedTargetStaysAfterDeload() {
        val state = calculate(listOf(set(100f, 7, 8), set(60f, 8, 3)))

        assertEquals(100f, state.nextWeight, 0.001f)
        assertEquals(ProgressionCategory.BUILD_VOLUME, state.category)
        assertNotNull(state.lighterSession)
    }

    @Test
    fun twoLightSessionsInOneDeloadWeekAreBothSkipped() {
        val state = calculate(listOf(set(100f, 8, 10), set(60f, 8, 6), set(60f, 8, 3)))

        assertEquals(102.5f, state.nextWeight, 0.001f)
        assertNotNull(state.lighterSession)
    }

    @Test
    fun exactlyTwentyFivePercentLighterIsSkipped() {
        val state = calculate(listOf(set(100f, 8, 8), set(75f, 8, 3)))

        assertEquals(102.5f, state.nextWeight, 0.001f)
    }

    @Test
    fun twentyPercentLighterCounts() {
        val state = calculate(listOf(set(100f, 8, 8), set(80f, 8, 3)))

        assertEquals(82.5f, state.nextWeight, 0.001f)
        assertNull(state.lighterSession)
    }

    @Test
    fun oneStepBackOnALightExerciseCountsFromTheSecondSession() {
        // A first session one step lower that missed waits (HeldDropTest); the second one makes it real.
        val state = calculate(listOf(set(12f, 6, 11), set(10f, 10, 7), set(10f, 10, 3)), target = 12, step = 2f)

        assertEquals(10f, state.nextWeight, 0.001f)
        assertNull(state.lighterSession)
    }

    @Test
    fun beyondTheWindowTheLightSessionCounts() {
        val state = calculate(listOf(set(100f, 8, 15), set(60f, 8, 3)))

        assertEquals(62.5f, state.nextWeight, 0.001f)
        assertNull(state.lighterSession)
    }

    @Test
    fun layoffLowersTheTarget() {
        val state = calculate(listOf(set(100f, 8, 70), set(60f, 6, 3)))

        assertEquals(60f, state.nextWeight, 0.001f)
        assertNull(state.lighterSession)
    }

    @Test
    fun rampingBackUpUsesTheNewestSession() {
        val state = calculate(listOf(set(100f, 8, 12), set(60f, 8, 8), set(80f, 8, 3)))

        assertEquals(82.5f, state.nextWeight, 0.001f)
        assertNull(state.lighterSession)
    }

    @Test
    fun liftingNormallyAfterDeloadClearsAsUsual() {
        val state = calculate(listOf(set(100f, 8, 8), set(60f, 8, 3), set(102.5f, 8, 0)))

        assertEquals(ProgressionCategory.GOAL_REACHED, state.category)
        assertEquals(105f, state.nextWeight, 0.001f)
    }

    @Test
    fun messageKeepsTheTargetFirst() {
        val state = calculate(listOf(set(100f, 8, 8), set(60f, 8, 3)))
        val (_, message) = state.progressionSuggestion.toDisplayMessage(UnitSystem.METRIC)

        assertEquals("Target: 102.5kg × 8 · Last session was lighter, target kept", message)
    }
}
