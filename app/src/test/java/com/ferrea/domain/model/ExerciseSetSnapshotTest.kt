package com.ferrea.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class ExerciseSetSnapshotTest {

    @Test
    fun testDefaultSnapshotFields() {
        val set = ExerciseSet(
            id = 1L,
            exerciseId = "ex1",
            reps = 10,
            weight = 50.0f,
            note = "",
            timestamp = 1000L
        )

        assertNull(set.targetRepsAtLog)
        assertNull(set.stepKgAtLog)
        assertNull(set.stepLbAtLog)
        assertNull(set.plannedSetsAtLog)
        assertEquals(false, set.isWarmup)
        assertNotNull(set.createdAt)
        assertNotNull(set.updatedAt)
    }

    @Test
    fun testPopulatedSnapshotFields() {
        val exercise = Exercise(
            id = "ex1",
            name = "Bench Press",
            category = Category.CHEST,
            equipment = Equipment.BARBELL,
            preferredTargetReps = 8,
            weightStepKg = 2.5f,
            weightStepLb = 5.0f
        )

        val now = 1700000000000L
        val set = ExerciseSet(
            id = 1L,
            exerciseId = exercise.id,
            reps = 8,
            weight = 60.0f,
            note = "Solid set",
            timestamp = now,
            targetRepsAtLog = exercise.preferredTargetReps,
            stepKgAtLog = exercise.weightStepKg,
            stepLbAtLog = exercise.weightStepLb,
            plannedSetsAtLog = 3,
            isWarmup = true,
            createdAt = now,
            updatedAt = now
        )

        assertEquals(8, set.targetRepsAtLog)
        assertEquals(2.5f, set.stepKgAtLog)
        assertEquals(5.0f, set.stepLbAtLog)
        assertEquals(3, set.plannedSetsAtLog)
        assertEquals(true, set.isWarmup)
        assertEquals(now, set.createdAt)
        assertEquals(now, set.updatedAt)
    }

    @Test
    fun testEditingSetPreservesSnapshotAndCreatedAt() {
        val initialCreated = 1000L
        val initialSet = ExerciseSet(
            id = 1L,
            exerciseId = "ex1",
            reps = 8,
            weight = 60.0f,
            note = "",
            timestamp = 1000L,
            targetRepsAtLog = 8,
            stepKgAtLog = 2.5f,
            stepLbAtLog = 5.0f,
            plannedSetsAtLog = 2,
            isWarmup = false,
            createdAt = initialCreated,
            updatedAt = initialCreated
        )

        val editedTime = 2000L
        val updatedSet = initialSet.copy(
            reps = 10,
            weight = 62.5f,
            isWarmup = true,
            updatedAt = editedTime
        )

        assertEquals(10, updatedSet.reps)
        assertEquals(62.5f, updatedSet.weight, 0.0f)
        assertEquals(8, updatedSet.targetRepsAtLog)
        assertEquals(2.5f, updatedSet.stepKgAtLog)
        assertEquals(5.0f, updatedSet.stepLbAtLog)
        assertEquals(2, updatedSet.plannedSetsAtLog)
        assertEquals(true, updatedSet.isWarmup)
        assertEquals(initialCreated, updatedSet.createdAt)
        assertEquals(editedTime, updatedSet.updatedAt)
    }
}
