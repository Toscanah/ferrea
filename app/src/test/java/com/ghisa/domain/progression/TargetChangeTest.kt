package com.ghisa.domain.progression

import com.ghisa.data.local.datastore.AppSettings
import com.ghisa.domain.model.Category
import com.ghisa.domain.model.Equipment
import com.ghisa.domain.model.Exercise
import com.ghisa.domain.model.ExerciseSet
import com.ghisa.domain.model.progression.ProgressionCategory
import com.ghisa.domain.model.progression.ProgressionState
import org.junit.Assert.assertEquals
import org.junit.Test

/** Changing an exercise's rep target must not change what past sessions achieved. */
class TargetChangeTest {

    private val day = 24L * 60 * 60 * 1000
    private val now = 2_000_000_000_000L
    private var nextId = 1L

    private fun set(weight: Float, reps: Int, daysAgo: Int, targetThen: Int?) = ExerciseSet(
        id = nextId++,
        exerciseId = "ex1",
        reps = reps,
        weight = weight,
        note = "",
        timestamp = now - daysAgo * day,
        targetRepsAtLog = targetThen
    )

    private fun calculate(sets: List<ExerciseSet>, target: Int): ProgressionState =
        WorkoutEngine.calculateProgressionOfExercise(sets, target, 2.5f, now, AppSettings())

    private val exercise = Exercise(
        id = "ex1",
        name = "Lift",
        category = Category.LEGS,
        equipment = Equipment.MACHINE,
        preferredTargetReps = 12
    )

    @Test
    fun sessionsThatReachedTheirOwnTargetAreNotAPlateauAfterRaisingIt() {
        val state = calculate(
            listOf(set(50f, 8, 30, 8), set(52.5f, 8, 23, 8), set(55f, 8, 16, 8), set(57.5f, 9, 9, 12)),
            target = 12
        )

        assertEquals(1, state.staleSessionsCount)
        // What to lift next still follows the target of today.
        assertEquals(57.5f, state.nextWeight, 0.001f)
        assertEquals(ProgressionCategory.BUILD_VOLUME, state.category)
    }

    @Test
    fun sessionsThatMissedTheirOwnTargetStillCountAfterLoweringIt() {
        val state = calculate(listOf(set(50f, 10, 16, 12), set(50f, 10, 9, 12)), target = 8)

        assertEquals(2, state.staleSessionsCount)
    }

    @Test
    fun aSetWithoutASavedTargetIsJudgedByTheCurrentOne() {
        val state = calculate(listOf(set(50f, 8, 16, null), set(50f, 8, 9, null)), target = 12)

        assertEquals(2, state.staleSessionsCount)
    }

    @Test
    fun aPastSessionIsJudgedByTheTargetItWasLoggedWith() {
        val upToThen = listOf(set(50f, 8, 30, 8), set(52.5f, 8, 23, 8))

        val category = ExerciseProgressionCalculator.categoryAsOf(
            exercise, upToThen, AppSettings(), evaluationTime = now - 23 * day + 1000
        )

        assertEquals(ProgressionCategory.GOAL_REACHED, category)
    }

    @Test
    fun theGraphMarksStayAfterRaisingTheTarget() {
        val state = ExerciseProgressionCalculator.calculate(
            exercise,
            listOf(set(50f, 8, 30, 8), set(52.5f, 8, 23, 8)),
            AppSettings(),
            now,
            withTrendCategories = true
        )

        assertEquals(ProgressionCategory.GOAL_REACHED, state.sessionTrends.last().category)
    }
}
