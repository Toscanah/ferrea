package com.ferrea.domain.progression

import com.ferrea.domain.model.StepScale
import com.ferrea.domain.model.progression.TargetOption
import kotlin.math.abs

object TargetMatrixCalculator {
    private data class MatrixCandidate(
        val offset: Int,
        val option: TargetOption
    )

    fun calculateMatrix(
        effectiveNextWeight: Float,
        todayWeight: Float,
        refWeight: Float,
        today1RM: Float,
        targetReps: Int,
        stepScale: StepScale,
        matrixSpread: Int
    ): List<TargetOption> {
        val baseReps = targetReps

        val matrixCenterWeight = when {
            effectiveNextWeight > 0f -> effectiveNextWeight
            todayWeight > 0f -> todayWeight
            refWeight > 0f -> refWeight
            stepScale.base > 0f -> stepScale.base
            else -> 0f
        }

        val matrixTarget1RM = when {
            effectiveNextWeight > 0f -> effectiveNextWeight * (1f + baseReps / 30f)
            today1RM > 0f -> today1RM
            matrixCenterWeight > 0f -> matrixCenterWeight * (1f + baseReps / 30f)
            else -> 0f
        }

        val candidatesList = mutableListOf<MatrixCandidate>()

        candidatesList.add(
            MatrixCandidate(
                offset = 0,
                option = TargetOption(matrixCenterWeight, baseReps)
            )
        )

        var currUp = matrixCenterWeight
        for (offset in 1..matrixSpread) {
            currUp = maxOf(stepScale.base, stepScale.next(currUp))
            val reps = WorkoutMathEngine.calculateIntensityMatch(
                matrixTarget1RM,
                currUp,
                targetReps = baseReps
            )
            candidatesList.add(MatrixCandidate(offset = offset, option = TargetOption(currUp, reps)))
        }

        var currDown = matrixCenterWeight
        for (offset in 1..matrixSpread) {
            currDown = maxOf(stepScale.base, stepScale.previous(currDown))
            val reps = WorkoutMathEngine.calculateIntensityMatch(
                matrixTarget1RM,
                currDown,
                targetReps = baseReps
            )
            candidatesList.add(MatrixCandidate(offset = -offset, option = TargetOption(currDown, reps)))
        }

        return candidatesList
            .groupBy { it.option.weight }
            .values
            .mapNotNull { candidates ->
                candidates.minWithOrNull(
                    compareBy<MatrixCandidate> { abs(it.offset) }
                        .thenByDescending { if (it.offset == 0) 1 else 0 }
                )?.option
            }
            .sortedBy { it.weight }
    }
}
