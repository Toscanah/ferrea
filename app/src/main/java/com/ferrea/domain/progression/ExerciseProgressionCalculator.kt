package com.ferrea.domain.progression

import com.ferrea.data.local.datastore.AppSettings
import com.ferrea.domain.model.Exercise
import com.ferrea.domain.model.ExerciseSet
import com.ferrea.domain.model.progression.ProgressionCategory
import com.ferrea.domain.model.progression.ProgressionState
import com.ferrea.domain.model.singleMetricCeiling
import com.ferrea.domain.model.singleMetricUnit
import com.ferrea.domain.model.stepScaleFor
import com.ferrea.domain.units.fromKg

/** One exercise's progression, worked out from its sets as they are stored. */
object ExerciseProgressionCalculator {

    /**
     * [sets] are the exercise's own, weights in kg; warm-ups are left out here and weights converted to
     * the display unit once. [withTrendCategories] also judges each graphed session as of its end, which
     * the By exercise graph marks as cleared or not.
     */
    fun calculate(
        exercise: Exercise,
        sets: List<ExerciseSet>,
        settings: AppSettings,
        relativeTime: Long,
        withTrendCategories: Boolean
    ): ProgressionState {
        val working = sets.filter { !it.isWarmup }
        val displayed = if (exercise.singleMetricUnit() != null) {
            working
        } else {
            working.map { it.copy(weight = settings.unitSystem.fromKg(it.weight)) }
        }
        return ofDisplayedSets(exercise, displayed, settings, relativeTime, withTrendCategories)
    }

    /**
     * How a past session turned out: [sets] are the exercise's own up to its end, weights in kg, judged with
     * the rep target they were logged with.
     */
    fun categoryAsOf(
        exercise: Exercise,
        sets: List<ExerciseSet>,
        settings: AppSettings,
        evaluationTime: Long
    ): ProgressionCategory {
        val target = sets.filter { !it.isWarmup }.targetRepsWhenLogged(exercise.preferredTargetReps)
        return calculate(
            exercise.copy(preferredTargetReps = target), sets, settings, evaluationTime, withTrendCategories = false
        ).category
    }

    /** [sets] as the engines take them: working sets, weights already in the display unit. */
    private fun ofDisplayedSets(
        exercise: Exercise,
        sets: List<ExerciseSet>,
        settings: AppSettings,
        relativeTime: Long,
        withTrendCategories: Boolean
    ): ProgressionState {
        // The engine hands back some of the sets it was given, so they are not converted a second time.
        val categoryEvaluator: ((List<ExerciseSet>, Long) -> ProgressionCategory)? = if (withTrendCategories) {
            { upTo, time ->
                val then = exercise.copy(preferredTargetReps = upTo.targetRepsWhenLogged(exercise.preferredTargetReps))
                ofDisplayedSets(then, upTo, settings, time, false).category
            }
        } else {
            null
        }

        val metricUnit = exercise.singleMetricUnit()
        if (metricUnit != null) {
            return WorkoutEngine.calculateSingleMetricProgression(
                sets = sets,
                ceiling = exercise.singleMetricCeiling(),
                unit = metricUnit,
                relativeTime = relativeTime,
                settings = settings,
                categoryEvaluator = categoryEvaluator
            )
        }

        return WorkoutEngine.calculateProgressionOfExercise(
            sets,
            exercise.preferredTargetReps,
            exercise.stepScaleFor(settings.unitSystem),
            relativeTime,
            settings = settings,
            categoryEvaluator = categoryEvaluator
        )
    }
}
