package com.ferrea.domain.model.backup

import com.ferrea.domain.model.ProgressionMode
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** The backup keeps a timed set's seconds and an exercise's ceiling, and older files still read. */
class BackupTimedFormatTest {
    private val json = Json {
        ignoreUnknownKeys = true
        explicitNulls = false
        encodeDefaults = true
    }

    @Test
    fun timedDataRoundTrips() {
        val dto = BackupExportDto(
            exercises = listOf(
                BackupExerciseDto(
                    id = "plank",
                    name = "Bodyweight Plank",
                    progressionMode = ProgressionMode.TIMED.name,
                    durationCeilingSeconds = 90
                )
            ),
            sets = listOf(BackupSetDto(exerciseId = "plank", timestamp = 1000L, durationSeconds = 45))
        )

        val decoded = json.decodeFromString(BackupExportDto.serializer(), json.encodeToString(BackupExportDto.serializer(), dto))

        assertEquals(90, decoded.exercises.single().durationCeilingSeconds)
        assertEquals(ProgressionMode.TIMED.name, decoded.exercises.single().progressionMode)
        assertEquals(45, decoded.sets.single().durationSeconds)
        assertEquals(0, decoded.sets.single().reps)
    }

    @Test
    fun backupsFromBeforeTimedExercisesStillRead() {
        val old = """
            {"formatVersion":2,"weightUnit":"kg","exercises":[{"id":"1","name":"Bench"}],
             "sets":[{"exerciseId":"1","reps":8,"weight":60.0,"timestamp":5}]}
        """.trimIndent()

        val decoded = json.decodeFromString(BackupExportDto.serializer(), old)

        assertNull(decoded.exercises.single().durationCeilingSeconds)
        assertNull(decoded.sets.single().durationSeconds)
        assertEquals(8, decoded.sets.single().reps)
    }
}
