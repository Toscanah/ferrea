package com.ferrea.core.ui.utils

import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.log10
import kotlin.math.pow
import kotlin.math.roundToInt

object GraphMathHelper {
    const val LABEL_WIDTH_DP = 40f
    const val LABEL_GAP_DP = 8f
    const val TAP_TOLERANCE_DP = 40f

    fun getPointIndexAtX(
        x: Float,
        totalWidth: Float,
        dataSize: Int,
        density: Density,
        checkTolerance: Boolean
    ): Int? {
        with(density) {
            val labelPaddingX = LABEL_WIDTH_DP.dp.toPx() + LABEL_GAP_DP.dp.toPx()
            val graphWidth = totalWidth - labelPaddingX

            if (checkTolerance && x < labelPaddingX) return null

            val stepX = if (dataSize > 1) graphWidth / (dataSize - 1) else 0f
            val relativeX = x - labelPaddingX
            val index = if (stepX > 0) (relativeX / stepX).roundToInt() else 0
            val clampedIndex = index.coerceIn(0, maxOf(0, dataSize - 1))

            if (checkTolerance) {
                val pointX = labelPaddingX + (clampedIndex * stepX)
                if (abs(x - pointX) >= TAP_TOLERANCE_DP.dp.toPx()) {
                    return null
                }
            }

            return clampedIndex
        }
    }

    fun calculateNiceStep(range: Float, targetIntervals: Int = 4, isInteger: Boolean = false): Float {
        if (range <= 0f) return 1f
        val roughStep = range / targetIntervals
        val log = log10(roughStep)
        val k = floor(log)
        val pow10 = 10f.pow(k)
        val mantissa = roughStep / pow10

        val niceMantissa = when {
            mantissa <= 1f -> 1f
            mantissa <= 2f -> 2f
            mantissa <= 2.5f && !isInteger -> 2.5f
            mantissa <= 5f -> 5f
            else -> 10f
        }

        return niceMantissa * pow10
    }

    data class AxisBounds(
        val min: Float,
        val max: Float,
        val step: Float,
        val stepsCount: Int
    )

    fun calculateAxisBounds(
        dataPoints: List<Float>,
        isIntegerMode: Boolean,
        targetIntervals: Int = 4
    ): AxisBounds {
        val rawMax = dataPoints.maxOrNull() ?: 1f
        val rawMin = dataPoints.minOrNull() ?: 0f

        val range = rawMax - rawMin
        val step = calculateNiceStep(if (range == 0f) 1f else range, targetIntervals, isIntegerMode)

        var axisMin = floor(rawMin / step) * step
        var axisMax = ceil(rawMax / step) * step

        if (rawMin - axisMin < 0.1f * step) axisMin -= step
        if (axisMax - rawMax < 0.1f * step) axisMax += step
        // Weights, reps and volume are never negative, so neither is their axis.
        if (rawMin >= 0f && axisMin < 0f) axisMin = 0f

        if (axisMin == axisMax) {
            axisMin -= step
            axisMax += step
        }

        val stepsCount = ((axisMax - axisMin) / step).roundToInt()

        return AxisBounds(axisMin, axisMax, step, stepsCount)
    }
}
