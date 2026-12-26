package com.ferrea.domain.importer

import com.ferrea.domain.model.Exercise
import com.ferrea.domain.model.ExerciseSet
import com.ferrea.domain.model.ProgressionMode
import com.ferrea.domain.units.KG_PER_LB
import com.ferrea.domain.units.UnitSystem
import java.util.UUID
import kotlin.math.roundToLong

/** What happens to one exercise name found in the file. */
data class ExerciseImportPlan(
    val importedName: String,
    val setCount: Int,
    /** The Ferrea exercise the sets go to; a new one when it was not already there. */
    val target: Exercise,
    val isNew: Boolean
)

data class StrongImportPlan(
    val exercises: List<ExerciseImportPlan>,
    val setsToInsert: List<ExerciseSet>,
    /** Sets of the file that Ferrea already has, so a second import adds nothing. */
    val duplicateCount: Int
) {
    /** Two names in the file can lead to one new exercise, so it is listed once. */
    val newExercises: List<Exercise> get() = exercises.filter { it.isNew }.map { it.target }.distinctBy { it.id }
}

/**
 * Turns parsed rows into the exercises and sets to insert. Pure: nothing is written here.
 */
object StrongImportPlanner {
    /** The target reps a new exercise starts with; the user can change it in the library. */
    const val DEFAULT_TARGET_REPS = 8

    fun plan(
        parsed: StrongParseResult.Success,
        existingExercises: List<Exercise>,
        existingSets: List<ExerciseSet>,
        fileUnit: UnitSystem,
        now: Long = System.currentTimeMillis(),
        newId: () -> String = { UUID.randomUUID().toString() }
    ): StrongImportPlan {
        val existingByKey = existingExercises
            .sortedBy { it.isArchived } // An active exercise wins over an archived one with the same words.
            .groupBy { ExerciseNameMatcher.matchKeyOfExisting(it.name) }
            .mapValues { it.value.first() }

        val setsByName = parsed.sets.groupBy { it.exerciseName }
        val exercisePlans = LinkedHashMap<String, ExerciseImportPlan>()
        val newByKey = HashMap<Set<String>, Exercise>()

        for ((name, sets) in setsByName) {
            val key = ExerciseNameMatcher.matchKey(name)
            val matched = existingByKey[key]
            // "Bench Press (Barbell)" and "Bench Press (barbell)" are one new exercise, not two.
            val created = newByKey[key]
            val (target, isNew) = when {
                matched != null -> matched to false
                created != null -> created to true
                else -> newExercise(name, sets, newId).also { newByKey[key] = it } to true
            }
            exercisePlans[name] = ExerciseImportPlan(
                importedName = name,
                setCount = sets.size,
                target = target,
                isNew = isNew
            )
        }

        val existingKeys = existingSets.mapTo(HashSet()) { dedupeKey(it.exerciseId, it.timestamp, it.reps, it.weight) }
        val toInsert = ArrayList<ExerciseSet>()
        var duplicates = 0

        for (imported in parsed.sets) {
            val exercise = exercisePlans.getValue(imported.exerciseName).target
            val timestamp = imported.startMillis + imported.indexInWorkout * StrongCsvParser.SET_SPACING_MS
            val weightKg = when (fileUnit) {
                UnitSystem.METRIC -> imported.weight
                UnitSystem.IMPERIAL -> imported.weight * KG_PER_LB
            }.toFloat()

            // Added to the set as well, so two identical rows of one file are not counted as a repeat.
            if (!existingKeys.add(dedupeKey(exercise.id, timestamp, imported.reps, weightKg))) {
                duplicates++
                continue
            }
            toInsert += ExerciseSet(
                exerciseId = exercise.id,
                reps = imported.reps,
                weight = weightKg,
                note = imported.note,
                timestamp = timestamp,
                isWarmup = imported.isWarmup,
                createdAt = timestamp,
                updatedAt = timestamp
            )
        }

        // Exercises with nothing left to add are not listed as new: they would be created empty.
        val usedExerciseIds = toInsert.mapTo(HashSet()) { it.exerciseId }
        val visiblePlans = exercisePlans.values.filter { !it.isNew || it.target.id in usedExerciseIds }

        return StrongImportPlan(
            exercises = visiblePlans.sortedBy { it.importedName.lowercase() },
            setsToInsert = toInsert,
            duplicateCount = duplicates
        )
    }

    private fun newExercise(rawName: String, sets: List<ImportedSet>, newId: () -> String): Exercise {
        val equipment = ExerciseNameMatcher.equipmentFor(rawName)
        // An exercise that was only ever logged without weight is a reps-only one.
        val repsOnly = sets.all { it.weight <= 0.0 }
        return Exercise(
            id = newId(),
            name = ExerciseNameMatcher.ferreaName(rawName),
            category = ExerciseNameMatcher.categoryFor(rawName),
            equipment = equipment,
            preferredTargetReps = DEFAULT_TARGET_REPS,
            progressionMode = if (repsOnly) ProgressionMode.REPS_ONLY else ProgressionMode.WEIGHT_REPS,
            isUserEdited = true
        )
    }

    /** Weights match to a thousandth of a kilogram, which hides float noise from unit conversion. */
    private fun dedupeKey(exerciseId: String, timestamp: Long, reps: Int, weightKg: Float): String =
        "$exerciseId|$timestamp|$reps|${(weightKg * 1000.0).roundToLong()}"
}
