package com.ghisa.feature.trend.exercise.components

import com.ghisa.domain.formatter.GhisaGrammarFormatter
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.ghisa.core.datetime.LocalAppDateFormatter
import com.ghisa.core.designsystem.shapes.SegmentedShapes
import com.ghisa.domain.units.UnitSystem
import com.ghisa.domain.model.ExerciseSet
import com.ghisa.domain.model.progression.MetricUnit
import com.ghisa.domain.progression.WorkoutMathEngine.formatWeight
import com.ghisa.domain.units.fromKg
import com.ghisa.domain.units.label
import com.ghisa.feature.trend.TrendCard

@Composable
fun BestRecentPerformance(
    bestWeight: Float,
    bestReps: Int,
    allTimeMaxWeightSet: ExerciseSet? = null,
    unitSystem: UnitSystem = UnitSystem.METRIC,
    unitLabel: String = unitSystem.label(),
    isRepsOnly: Boolean = false,
    metricUnit: MetricUnit = MetricUnit.REPS,
    /** Set when nothing is recent and the best shown comes from an earlier session, logged then. */
    olderBestAt: Long? = null
) {
    val displayValue = if (bestWeight <= 0f) {
        GhisaGrammarFormatter.formatMetric(bestReps, metricUnit)
    } else {
        "${formatWeight(bestWeight)}$unitLabel × $bestReps"
    }

    val allTimeText = if (allTimeMaxWeightSet != null) {
        if (allTimeMaxWeightSet.weight <= 0f) {
            "All-time max: ${GhisaGrammarFormatter.formatReps(allTimeMaxWeightSet.reps)}"
        } else {
            "All-time max: ${formatWeight(allTimeMaxWeightSet.weight)}$unitLabel × ${allTimeMaxWeightSet.reps}"
        }
    } else null

    val dateFormatter = LocalAppDateFormatter.current
    val earlierText = olderBestAt?.let { "On ${dateFormatter.dateLong(it)}" }
    val secondaryText = listOfNotNull(earlierText, allTimeText).joinToString(" · ").ifEmpty { null }

    val noun = when {
        metricUnit == MetricUnit.SECONDS -> "time"
        isRepsOnly || bestWeight <= 0f -> "reps"
        else -> "weight"
    }
    val titleText = if (olderBestAt == null) "Best recent $noun" else "Last best $noun"

    TrendCard(
        title = titleText,
        value = displayValue,
        secondaryText = secondaryText,
        modifier = Modifier
            .fillMaxWidth()
            .fillMaxHeight(),
        shape = SegmentedShapes.segmentedShape(
            exposedTop = true,
            exposedRight = true,
            exposedLeft = true,
        )
    )
}
