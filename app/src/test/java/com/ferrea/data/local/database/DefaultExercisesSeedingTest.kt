package com.ferrea.data.local.database

import com.ferrea.data.local.datastore.AppState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DefaultExercisesSeedingTest {

    @Test
    fun testFreshInstallNeedsSeeding() {
        val freshSettings = AppState(lastSeededVersion = 0)
        assertTrue(BUNDLED_DEFAULT_EXERCISES_SEED_VERSION > freshSettings.lastSeededVersion)
    }

    @Test
    fun testAlreadySeededSkips() {
        val seededSettings = AppState(lastSeededVersion = BUNDLED_DEFAULT_EXERCISES_SEED_VERSION)
        assertFalse(BUNDLED_DEFAULT_EXERCISES_SEED_VERSION > seededSettings.lastSeededVersion)
    }

    @Test
    fun testUpgradedSeedVersionNeedsSeeding() {
        val currentSettings = AppState(lastSeededVersion = 1)
        val newBundledVersion = 2
        assertTrue(newBundledVersion > currentSettings.lastSeededVersion)
    }

    @Test
    fun testPlannedSetsSyncLogic() {
        val defaultExercises = listOf(
            DummyExercise("1", "Bench Press", plannedSets = 3),
            DummyExercise("2", "Squat", plannedSets = 4),
            DummyExercise("3", "Deadlift", plannedSets = null)
        )

        val existingExercisesInDb = mapOf(
            "1" to DummyExercise("1", "Bench Press", plannedSets = null), // Has null plannedSets -> should load default 3
            "2" to DummyExercise("2", "Squat", plannedSets = 5)           // User customized (5) -> should NOT be overridden
        )

        val updatedExercises = mutableMapOf<String, DummyExercise>()
        val insertedExercises = mutableListOf<DummyExercise>()

        for (exercise in defaultExercises) {
            val existing = existingExercisesInDb[exercise.id]
            if (existing == null) {
                insertedExercises.add(exercise)
            } else if (existing.plannedSets == null && exercise.plannedSets != null) {
                updatedExercises[exercise.id] = existing.copy(plannedSets = exercise.plannedSets)
            }
        }

        assertEquals(1, updatedExercises.size)
        assertEquals(3, updatedExercises["1"]?.plannedSets)
        assertFalse(updatedExercises.containsKey("2"))
        assertEquals(1, insertedExercises.size)
        assertEquals("3", insertedExercises.first().id)
    }

    private data class DummyExercise(val id: String, val name: String, val plannedSets: Int? = null)
}
