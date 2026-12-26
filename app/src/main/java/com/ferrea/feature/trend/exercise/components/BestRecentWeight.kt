package com.ferrea.feature.trend.exercise.components

import com.ferrea.domain.formatter.FerreaGrammarFormatter
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.ferrea.core.datetime.LocalAppDateFormatter
import com.ferrea.core.designsystem.shapes.SegmentedShapes
import com.ferrea.domain.units.UnitSystem
import com.ferrea.domain.model.ExerciseSet
import com.ferrea.domain.model.progression.MetricUnit
import com.ferrea.domain.progression.WorkoutMathEngine.formatWeight
import com.ferrea.domain.units.fromKg
import com.ferrea.domain.units.label
import com.ferrea.feature.trend.TrendCard
import androidx.compose.ui.res.stringResource
import com.ferrea.R
import com.ferrea.core.locale.appString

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
        FerreaGrammarFormatter.formatMetric(bestReps, metricUnit)
    } else {
        "${formatWeight(bestWeight)}$unitLabel × $bestReps"
    }

    val allTimeText = if (allTimeMaxWeightSet != null) {
        if (allTimeMaxWeightSet.weight <= 0f) {
            stringResource(R.string.exstats_alltime_value, FerreaGrammarFormatter.formatReps(allTimeMaxWeightSet.reps))
        } else {
            stringResource(R.string.exstats_alltime_value, "${formatWeight(allTimeMaxWeightSet.weight)}$unitLabel × ${allTimeMaxWeightSet.reps}")
        }
    } else null

    val dateFormatter = LocalAppDateFormatter.current
    val earlierText = olderBestAt?.let { appString(R.string.exstats_on_date, dateFormatter.dateLong(it)) }
    val secondaryText = listOfNotNull(earlierText, allTimeText).joinToString(" · ").ifEmpty { null }

    val isRecent = olderBestAt == null
    val titleText = stringResource(
        when {
            metricUnit == MetricUnit.SECONDS ->
                if (isRecent) R.string.exstats_best_recent_time else R.string.exstats_last_best_time
            isRepsOnly || bestWeight <= 0f ->
                if (isRecent) R.string.exstats_best_recent_reps else R.string.exstats_last_best_reps
            else -> if (isRecent) R.string.exstats_best_recent_weight else R.string.exstats_last_best_weight
        }
    )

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
