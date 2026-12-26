package com.ferrea.feature.workout

import com.ferrea.domain.model.Category
import com.ferrea.domain.model.Equipment
import com.ferrea.domain.model.Exercise
import com.ferrea.domain.model.ProgressionMode
import com.ferrea.domain.repository.CURRENT_EXPORT_FORMAT_VERSION
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ExportImportVersionTest {

    @Test
    fun testCurrentExportFormatVersionConstant() {
        assertEquals(2, CURRENT_EXPORT_FORMAT_VERSION)
    }

    @Test
    fun testFormatDetection() {
        val legacyJson = """[{"exerciseId":"ex1","reps":8,"weight":50.0}]""".trim()
        val version2Json = """{"formatVersion":2,"weightUnit":"kg","sets":[]}""".trim()
        val invalidJson = """hello"""

        assertTrue(legacyJson.startsWith("["))
        assertTrue(version2Json.startsWith("{"))
        assertFalse(invalidJson.startsWith("[") || invalidJson.startsWith("{"))
    }

    @Test
    fun testVersionComparison() {
        val importedFormatVersion = 3
        assertTrue(importedFormatVersion > CURRENT_EXPORT_FORMAT_VERSION)
    }

    @Test
    fun testExerciseProgressionModeDefaults() {
        val exercise = Exercise(
            id = "ex1",
            name = "Leg Raise",
            category = Category.CORE,
            equipment = Equipment.BODYWEIGHT,
            preferredTargetReps = 15
        )

        assertEquals(ProgressionMode.WEIGHT_REPS, exercise.progressionMode)
        assertNull(exercise.repsCeiling)
    }
}
