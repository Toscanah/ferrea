package com.ghisa.feature.trend

import com.ghisa.domain.model.Exercise
import com.ghisa.domain.model.progression.ProgressionState
import com.ghisa.domain.progression.StrengthCurve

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
