package com.ferrea.domain.progression

import com.ferrea.data.local.datastore.AppSettings
import com.ferrea.domain.model.Category
import com.ferrea.domain.model.Equipment
import com.ferrea.domain.model.Exercise
import com.ferrea.domain.model.ExerciseSet
import com.ferrea.domain.model.progression.ProgressionCategory
import com.ferrea.domain.model.progression.ProgressionState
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

    @Test
    fun aSetThatWasAWorkingSetIsNotALowRepDiamondAfterRaisingTheTarget() {
        // 12kg x 6 was a working set at target 12 (floor 6); at target 14 the floor is 7.
        val state = calculate(listOf(set(12f, 6, 20, 12), set(10f, 8, 20, 12)), target = 14)

        val trend = state.sessionTrends.single()
        assertEquals(false, trend.max1RMLowRep)
        assertEquals(false, trend.maxWeightLowRep)
        assertEquals(12f, trend.maxWeightValue, 0.001f)
    }

    @Test
    fun aSetBelowTheFloorItWasLoggedWithStillIsALowRepDiamond() {
        val state = calculate(listOf(set(12f, 6, 20, 14), set(10f, 6, 20, 14)), target = 12)

        assertEquals(true, state.sessionTrends.single().max1RMLowRep)
    }

    @Test
    fun aHeavierSessionThatWasWorkingAtItsTargetIsNotSkippedAsAMaxTest() {
        // 14 x 6 was a working set at target 12. After raising it to 14 it must stay the reference, not be
        // taken for a day of heavy singles and skipped.
        val state = calculate(listOf(set(10f, 8, 30, 12), set(14f, 6, 20, 12)), target = 14)

        assertEquals(14f, state.nextWeight, 0.001f)
    }

    @Test
    fun aLowerSessionThatClearedItsOwnTargetIsNotHeld() {
        // 45 x 9 cleared its own target of 8. Judged by today's 12 it would look like one bad day and be held.
        val state = calculate(listOf(set(50f, 12, 16, 8), set(45f, 9, 9, 8)), target = 12)

        assertEquals(45f, state.nextWeight, 0.001f)
    }

    @Test
    fun bestRecentKeepsAWorkingSetOfItsOwnTarget() {
        val state = calculate(listOf(set(12f, 6, 20, 12)), target = 14)

        assertEquals(12f, state.bestWeight, 0.001f)
    }

    @Test
    fun theTrendUsesTheTargetASetWasLoggedWith() {
        val loggedAt12 = set(12f, 6, 20, 12)
        val noSnapshot = set(12f, 6, 20, null)

        // Today's target is 14, so the floor is 7: only the set that remembers its own 12 still counts.
        assertEquals(true, TrendEngine.isUsable(loggedAt12, 14))
        assertEquals(false, TrendEngine.isUsable(noSnapshot, 14))
    }
}
