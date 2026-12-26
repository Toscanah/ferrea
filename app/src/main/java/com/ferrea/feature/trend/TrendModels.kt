package com.ferrea.feature.trend

import com.ferrea.domain.model.Exercise
import com.ferrea.domain.model.progression.ProgressionState
import com.ferrea.domain.progression.StrengthCurve

/** A worked-out strength curve. [curve] is null while there is too little to draw. */
data class StrengthResult(val curve: StrengthCurve?)

data class ExerciseProgression(
    val exercise: Exercise,
    val progression: ProgressionState
)

data class ExerciseTonnage(
    val exercise: Exercise,
    val totalTonnage: Float
)
