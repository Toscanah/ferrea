package com.ferrea.domain.importer

import com.ferrea.domain.model.Category
import com.ferrea.domain.model.Equipment
import com.ferrea.domain.model.Exercise
import com.ferrea.domain.model.ExerciseSet
import com.ferrea.domain.model.ProgressionMode
import com.ferrea.domain.units.KG_PER_LB
import com.ferrea.domain.units.UnitSystem
import java.time.LocalDateTime
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class StrongImportTest {
    private val zone = ZoneId.of("Europe/Rome")
    private val header = "Date,Workout Name,Duration,Exercise Name,Set Order,Weight,Reps,Distance,Seconds,Notes,Workout Notes,RPE"

    private fun parse(vararg lines: String, delimiter: String = ","): StrongParseResult {
        val text = (listOf(header) + lines).joinToString("\n").let {
            if (delimiter == ",") it else it.replace(",", delimiter)
        }
        return StrongCsvParser.parse(text, zone)
    }

    private fun success(vararg lines: String): StrongParseResult.Success =
        parse(*lines) as StrongParseResult.Success

    private fun millis(day: Int, hour: Int, minute: Int = 0): Long =
        LocalDateTime.of(2026, 6, day, hour, minute).atZone(zone).toInstant().toEpochMilli()

    private fun exercise(id: String, name: String, equipment: Equipment = Equipment.BARBELL) =
        Exercise(id = id, name = name, category = Category.CHEST, equipment = equipment, preferredTargetReps = 8)

    // --- Parser ---

    @Test
    fun readsSetsInTheOrderTheyWereDone() {
        val result = success(
            "2026-06-15 18:30:00,Push,1h,Bench Press (Barbell),1,60,10,0,0,,,",
            "2026-06-15 18:30:00,Push,1h,Bench Press (Barbell),2,60,8,0,0,,,",
            "2026-06-15 18:30:00,Push,1h,Overhead Press (Barbell),1,40,10,0,0,,,"
        )
        assertEquals(3, result.sets.size)
        assertEquals(1, result.workoutCount)
        assertEquals(listOf(0, 1, 2), result.sets.map { it.indexInWorkout })
        assertEquals(millis(15, 18, 30), result.sets.first().startMillis)
    }

    @Test
    fun warmUpSetsAreFlagged() {
        val result = success(
            "2026-06-15 18:30:00,Push,1h,Bench Press (Barbell),W,20,10,0,0,,,",
            "2026-06-15 18:30:00,Push,1h,Bench Press (Barbell),1,60,10,0,0,,,"
        )
        assertEquals(listOf(true, false), result.sets.map { it.isWarmup })
    }

    @Test
    fun timedAssistedAndBrokenRowsAreSkippedAndCounted() {
        val result = success(
            "2026-06-15 18:30:00,Push,1h,Plank,1,0,0,0,60,,,",
            "2026-06-15 18:30:00,Push,1h,Pull Up (Assisted),1,30,8,0,0,,,",
            "not a date,Push,1h,Bench Press (Barbell),1,60,10,0,0,,,",
            "2026-06-15 18:30:00,Push,1h,Bench Press (Barbell),1,60,10,0,0,,,"
        )
        assertEquals(1, result.sets.size)
        assertEquals(3, result.skippedCount)
    }

    @Test
    fun detectsSemicolonDelimitedFilesWithCommaDecimals() {
        val text = listOf(
            header.replace(",", ";"),
            "2026-06-15 18:30:00;Push;1h;Bench Press (Barbell);1;62,5;10;0;0;;;"
        ).joinToString("\n")
        val result = StrongCsvParser.parse(text, zone) as StrongParseResult.Success
        assertEquals(62.5, result.sets.single().weight, 0.0001)
    }

    @Test
    fun quotedFieldsMayContainDelimitersAndNewlines() {
        val result = success(
            "2026-06-15 18:30:00,Push,1h,\"Curl, Cable\",1,20,12,0,0,\"felt good,\nslow reps\",,"
        )
        assertEquals("Curl, Cable", result.sets.single().exerciseName)
        assertEquals("felt good,\nslow reps", result.sets.single().note)
    }

    @Test
    fun otherFilesAreNotSupported() {
        assertTrue(StrongCsvParser.parse("name,age\nAnna,31", zone) is StrongParseResult.Unsupported)
        assertTrue(StrongCsvParser.parse("", zone) is StrongParseResult.Unsupported)
    }

    @Test
    fun byteOrderMarkAndWindowsLineEndingsAreHandled() {
        val text = "\uFEFF" + header + "\r\n2026-06-15 18:30:00,Push,1h,Bench Press (Barbell),1,60,10,0,0,,,\r\n"
        val result = StrongCsvParser.parse(text, zone) as StrongParseResult.Success
        assertEquals(1, result.sets.size)
    }

    // --- Name matching ---

    @Test
    fun equipmentInBracketsBecomesAPrefix() {
        assertEquals("Barbell Bench Press", ExerciseNameMatcher.ferreaName("Bench Press (Barbell)"))
        assertEquals("Smith Machine Squat", ExerciseNameMatcher.ferreaName("Squat (Smith Machine)"))
        assertEquals("EZ Bar Curl", ExerciseNameMatcher.ferreaName("Curl (EZ Bar)"))
        assertEquals("Pull Up", ExerciseNameMatcher.ferreaName("Pull Up (Bodyweight)"))
        assertEquals("Plank", ExerciseNameMatcher.ferreaName("Plank"))
    }

    @Test
    fun sameWordsInAnyOrderMatch() {
        assertEquals(
            ExerciseNameMatcher.matchKey("Bench Press (Barbell)"),
            ExerciseNameMatcher.matchKeyOfExisting("Barbell Bench Press")
        )
        assertEquals(
            ExerciseNameMatcher.matchKey("Pull-Up (Bodyweight)"),
            ExerciseNameMatcher.matchKeyOfExisting("Pull Up")
        )
    }

    @Test
    fun bodyweightExercisesMatchFerreasBodyweightNames() {
        // Ferrea names them "Bodyweight Pull-Up"; other apps write "Pull Up" with or without brackets.
        val existing = ExerciseNameMatcher.matchKeyOfExisting("Bodyweight Pull-Up")
        assertEquals(existing, ExerciseNameMatcher.matchKey("Pull Up"))
        assertEquals(existing, ExerciseNameMatcher.matchKey("Pull Up (Bodyweight)"))
    }

    @Test
    fun differentEquipmentDoesNotMatch() {
        assertFalse(
            ExerciseNameMatcher.matchKey("Bench Press (Dumbbell)") ==
                ExerciseNameMatcher.matchKeyOfExisting("Barbell Bench Press")
        )
    }

    @Test
    fun categoryGuessesAreConservative() {
        assertEquals(Category.CHEST, ExerciseNameMatcher.categoryFor("Bench Press (Barbell)"))
        assertEquals(Category.SHOULDERS, ExerciseNameMatcher.categoryFor("Overhead Press (Barbell)"))
        assertEquals(Category.SHOULDERS, ExerciseNameMatcher.categoryFor("Upright Row (Barbell)"))
        assertEquals(Category.BACK, ExerciseNameMatcher.categoryFor("Bent Over Row (Barbell)"))
        assertEquals(Category.LEGS, ExerciseNameMatcher.categoryFor("Romanian Deadlift (Barbell)"))
        assertEquals(Category.CORE, ExerciseNameMatcher.categoryFor("Hanging Leg Raise"))
        assertEquals(Category.ARMS, ExerciseNameMatcher.categoryFor("Triceps Pushdown (Cable)"))
        assertEquals(Category.OTHER, ExerciseNameMatcher.categoryFor("Mystery Move"))
    }

    // --- Planning ---

    private fun plan(
        parsed: StrongParseResult.Success,
        existingExercises: List<Exercise> = emptyList(),
        existingSets: List<ExerciseSet> = emptyList(),
        unit: UnitSystem = UnitSystem.METRIC
    ): StrongImportPlan {
        var counter = 0
        return StrongImportPlanner.plan(parsed, existingExercises, existingSets, unit, now = 0L) { "new${counter++}" }
    }

    @Test
    fun setsGoToTheExerciseFerreaAlreadyHas() {
        val parsed = success("2026-06-15 18:30:00,Push,1h,Bench Press (Barbell),1,60,10,0,0,,,")
        val result = plan(parsed, listOf(exercise("32", "Barbell Bench Press")))

        assertFalse(result.exercises.single().isNew)
        assertEquals("32", result.setsToInsert.single().exerciseId)
        assertTrue(result.newExercises.isEmpty())
    }

    @Test
    fun unknownNamesBecomeNewExercisesInFerreasConvention() {
        val parsed = success("2026-06-15 18:30:00,Push,1h,Squat (Barbell),1,100,5,0,0,,,")
        val result = plan(parsed)

        val created = result.newExercises.single()
        assertEquals("Barbell Squat", created.name)
        assertEquals(Equipment.BARBELL, created.equipment)
        assertEquals(Category.LEGS, created.category)
        assertEquals(ProgressionMode.WEIGHT_REPS, created.progressionMode)
        assertEquals(created.id, result.setsToInsert.single().exerciseId)
    }

    @Test
    fun anExerciseOnlyEverLoggedWithoutWeightIsRepsOnly() {
        val parsed = success("2026-06-15 18:30:00,Push,1h,Pull Up,1,0,8,0,0,,,")
        assertEquals(ProgressionMode.REPS_ONLY, plan(parsed).newExercises.single().progressionMode)
    }

    @Test
    fun poundsAreConvertedToKilograms() {
        val parsed = success("2026-06-15 18:30:00,Push,1h,Bench Press (Barbell),1,135,5,0,0,,,")
        val set = plan(parsed, unit = UnitSystem.IMPERIAL).setsToInsert.single()
        assertEquals(135 * KG_PER_LB, set.weight.toDouble(), 0.001)
    }

    @Test
    fun timestampsKeepTheOrderOfTheWorkout() {
        val parsed = success(
            "2026-06-15 18:30:00,Push,1h,Bench Press (Barbell),1,60,10,0,0,,,",
            "2026-06-15 18:30:00,Push,1h,Bench Press (Barbell),2,60,9,0,0,,,"
        )
        val timestamps = plan(parsed).setsToInsert.map { it.timestamp }
        assertEquals(millis(15, 18, 30), timestamps[0])
        assertEquals(millis(15, 18, 31), timestamps[1])
    }

    @Test
    fun importingTheSameFileTwiceAddsNothing() {
        val parsed = success(
            "2026-06-15 18:30:00,Push,1h,Bench Press (Barbell),1,60,10,0,0,,,",
            "2026-06-15 18:30:00,Push,1h,Bench Press (Barbell),2,60,9,0,0,,,"
        )
        val first = plan(parsed)
        val existingExercise = first.newExercises
        val second = plan(parsed, existingExercise, first.setsToInsert)

        assertTrue(second.setsToInsert.isEmpty())
        assertEquals(2, second.duplicateCount)
        assertNotNull(second.exercises.singleOrNull())
    }

    @Test
    fun warmUpsAndNotesCarryOver() {
        val parsed = success("2026-06-15 18:30:00,Push,1h,Bench Press (Barbell),W,20,10,0,0,easy,,")
        val set = plan(parsed).setsToInsert.single()
        assertTrue(set.isWarmup)
        assertEquals("easy", set.note)
    }
}
