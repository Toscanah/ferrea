package com.ferrea.domain.repository

import com.ferrea.domain.model.Category
import com.ferrea.domain.model.Equipment
import com.ferrea.domain.model.Exercise
import com.ferrea.domain.model.ExerciseSet
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream

class BackupRepositoryTest {

    private class FakeExerciseRepository : ExerciseRepository {
        val storedExercises = mutableMapOf<String, Exercise>()

        override val allExercises: Flow<List<Exercise>> get() = flowOf(storedExercises.values.toList())
        override val activeExercises: Flow<List<Exercise>> get() = flowOf(storedExercises.values.filter { !it.isArchived })

        override suspend fun insert(exercise: Exercise) { storedExercises[exercise.id] = exercise }
        override suspend fun update(exercise: Exercise) { storedExercises[exercise.id] = exercise }
        override suspend fun archive(id: String) { storedExercises[id]?.let { storedExercises[id] = it.copy(isArchived = true) } }
        override suspend fun deleteExercise(id: String) { storedExercises.remove(id) }
        override suspend fun getExerciseById(id: String): Exercise? = storedExercises[id]
        override suspend fun getAllExerciseIds(): Set<String> = storedExercises.keys.toSet()
    }

    private class FakeSetRepository : SetRepository {
        val storedSets = mutableListOf<ExerciseSet>()

        override val allSets: Flow<List<ExerciseSet>> get() = flowOf(storedSets)
        override fun getSetsForExercise(exerciseId: String): Flow<List<ExerciseSet>> = flowOf(storedSets.filter { it.exerciseId == exerciseId })
        override suspend fun getSetCountForExercise(exerciseId: String): Int = storedSets.count { it.exerciseId == exerciseId }
        override suspend fun insert(set: ExerciseSet) { storedSets.add(set) }
        override suspend fun insertSets(sets: List<ExerciseSet>) { storedSets.addAll(sets) }
        override suspend fun update(set: ExerciseSet) {
            val idx = storedSets.indexOfFirst { it.id == set.id }
            if (idx >= 0) storedSets[idx] = set
        }
        override suspend fun delete(set: ExerciseSet) { storedSets.remove(set) }
        override suspend fun deleteSetsByIds(ids: List<Long>) { storedSets.removeAll { it.id in ids } }
        override suspend fun deleteSetsByExerciseAndDay(exerciseId: String, startTime: Long, endTime: Long) {
            storedSets.removeAll { it.exerciseId == exerciseId && it.timestamp in startTime..endTime }
        }
        override suspend fun deleteAllSets() { storedSets.clear() }
    }

    private class FakeTransactionRunner : TransactionRunner {
        var isActive = false
        var failure: Throwable? = null

        override suspend fun <T> run(block: suspend () -> T): T {
            isActive = true
            try {
                return block()
            } catch (t: Throwable) {
                failure = t
                throw t
            } finally {
                isActive = false
            }
        }
    }

    @Test
    fun testImportFailureReachesTheTransaction() = runBlocking {
        val runner = FakeTransactionRunner()
        val writesInTransaction = mutableListOf<Boolean>()
        val failingSets = object : SetRepository by FakeSetRepository() {
            override suspend fun deleteAllSets() {
                writesInTransaction += runner.isActive
            }
            override suspend fun insertSets(sets: List<ExerciseSet>) {
                writesInTransaction += runner.isActive
                error("Simulated insert failure")
            }
        }
        val backupRepo = BackupRepository(FakeExerciseRepository(), failingSets, runner)
        val backup = "{\"formatVersion\":2,\"weightUnit\":\"kg\",\"exportedAt\":1," +
            "\"exercises\":[{\"id\":\"ex1\",\"name\":\"Bench\",\"category\":\"CHEST\"," +
            "\"equipment\":\"BARBELL\",\"preferredTargetReps\":8}]," +
            "\"sets\":[{\"exerciseId\":\"ex1\",\"reps\":8,\"weight\":80.0,\"note\":\"\",\"timestamp\":1000}]}"

        val result = backupRepo.importData(ByteArrayInputStream(backup.toByteArray()))

        assertTrue(result is BackupImportResult.Error)
        assertEquals(listOf(true, true), writesInTransaction)
        assertTrue(runner.failure != null)
    }

    @Test
    fun testExportFormatVersionConstant() {
        assertEquals(2, CURRENT_EXPORT_FORMAT_VERSION)
    }

    @Test
    fun testExportData() = runBlocking {
        val fakeExRepo = FakeExerciseRepository()
        val fakeSetRepo = FakeSetRepository()
        val backupRepo = BackupRepository(fakeExRepo, fakeSetRepo, FakeTransactionRunner())

        val exercises = listOf(
            Exercise("ex1", "Bench Press", Category.CHEST, Equipment.BARBELL, 8)
        )
        val sets = listOf(
            ExerciseSet(id = 1, exerciseId = "ex1", reps = 8, weight = 80f, note = "", timestamp = 1000L)
        )

        val outputStream = ByteArrayOutputStream()
        val result = backupRepo.exportData(outputStream, exercises, sets)

        if (result.isFailure) {
            throw result.exceptionOrNull()!!
        }
        val jsonOutput = outputStream.toString("UTF-8")
        assertTrue(jsonOutput.contains("\"formatVersion\": 2"))
        assertTrue(jsonOutput.contains("Bench Press"))
        assertTrue(jsonOutput.contains("80"))
    }

    @Test
    fun testImportDataVersion2Format() = runBlocking {
        val fakeExRepo = FakeExerciseRepository()
        val fakeSetRepo = FakeSetRepository()
        val backupRepo = BackupRepository(fakeExRepo, fakeSetRepo, FakeTransactionRunner())

        val jsonInput = """
            {
                "formatVersion": 2,
                "exercises": [
                    { "id": "ex1", "name": "Squat", "category": "LEGS", "equipment": "BARBELL", "preferredTargetReps": 5 }
                ],
                "sets": [
                    { "exerciseId": "ex1", "reps": 5, "weight": 100.0, "timestamp": 2000 }
                ]
            }
        """.trimIndent()

        val inputStream = ByteArrayInputStream(jsonInput.toByteArray(Charsets.UTF_8))
        val result = backupRepo.importData(inputStream)

        assertTrue(result is BackupImportResult.Success)
        val success = result as BackupImportResult.Success
        assertEquals(1, success.importedCount)
        assertEquals(0, success.skippedCount)
        assertEquals("Squat", fakeExRepo.storedExercises["ex1"]?.name)
        assertEquals(1, fakeSetRepo.storedSets.size)
    }

    @Test
    fun testImportDataLegacyVersion1Format() = runBlocking {
        val fakeExRepo = FakeExerciseRepository()
        fakeExRepo.insert(Exercise("ex1", "Squat", Category.LEGS, Equipment.BARBELL, 5))
        val fakeSetRepo = FakeSetRepository()
        val backupRepo = BackupRepository(fakeExRepo, fakeSetRepo, FakeTransactionRunner())

        val legacyJsonInput = """
            [
                { "exerciseId": "ex1", "reps": 5, "weight": 100.0, "timestamp": 2000 }
            ]
        """.trimIndent()

        val inputStream = ByteArrayInputStream(legacyJsonInput.toByteArray(Charsets.UTF_8))
        val result = backupRepo.importData(inputStream)

        assertTrue(result is BackupImportResult.Success)
        val success = result as BackupImportResult.Success
        assertEquals(1, success.importedCount)
        assertEquals(1, fakeSetRepo.storedSets.size)
    }

    @Test
    fun testImportDataVersionTooNew() = runBlocking {
        val fakeExRepo = FakeExerciseRepository()
        val fakeSetRepo = FakeSetRepository()
        val backupRepo = BackupRepository(fakeExRepo, fakeSetRepo, FakeTransactionRunner())

        val futureJsonInput = """
            {
                "formatVersion": 99,
                "exercises": [],
                "sets": []
            }
        """.trimIndent()

        val inputStream = ByteArrayInputStream(futureJsonInput.toByteArray(Charsets.UTF_8))
        val result = backupRepo.importData(inputStream)

        assertTrue(result is BackupImportResult.VersionTooNew)
    }

    @Test
    fun testImportDataInvalidFormat() = runBlocking {
        val fakeExRepo = FakeExerciseRepository()
        val fakeSetRepo = FakeSetRepository()
        val backupRepo = BackupRepository(fakeExRepo, fakeSetRepo, FakeTransactionRunner())

        val invalidInput = "not a json string"
        val inputStream = ByteArrayInputStream(invalidInput.toByteArray(Charsets.UTF_8))
        val result = backupRepo.importData(inputStream)

        assertTrue(result is BackupImportResult.InvalidFormat)
    }
}
