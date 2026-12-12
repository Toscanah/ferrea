package com.ghisa.feature.trend.exercise.components

import com.ghisa.core.designsystem.AppSpacing
import com.ghisa.domain.formatter.GhisaGrammarFormatter
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.ghisa.core.designsystem.shapes.SegmentedShapes
import com.ghisa.core.datetime.DateUtils
import com.ghisa.core.datetime.LocalAppDateFormatter
import com.ghisa.core.ui.utils.rememberCurrentDay
import com.ghisa.domain.units.UnitSystem
import com.ghisa.domain.model.ExerciseSet
import com.ghisa.domain.model.progression.ProgressionState
import com.ghisa.domain.progression.EngineDefaults
import com.ghisa.domain.progression.groupIntoSessions
import com.ghisa.domain.progression.WorkoutMathEngine.formatWeight
import com.ghisa.domain.progression.WorkoutMathEngine.formatEstimate
import com.ghisa.domain.units.fromKg
import com.ghisa.domain.units.label
import com.ghisa.feature.trend.TrendCard
import java.time.ZoneId
import androidx.compose.ui.res.stringResource
import com.ghisa.R
import com.ghisa.core.locale.appString

@Composable
fun OneRMHighlights(
    progressionState: ProgressionState,
    allSets: List<ExerciseSet>,
    selectedExerciseId: String,
    modifier: Modifier = Modifier,
    unitSystem: UnitSystem = UnitSystem.METRIC,
    isRepsOnly: Boolean = false,
    /** Whether the row ends the list, so its bottom corners are round; false when a card follows it. */
    isLast: Boolean = true
) {
    val unitLabel = unitSystem.label()
    val dateFormatter = LocalAppDateFormatter.current
    val bestSessionMillis = progressionState.lastPrSet?.timestamp

    // In a first session every set is a record with nothing to beat, so the count waits for the second.
    val isFirstSession = remember(allSets, selectedExerciseId) {
        allSets.filter { it.exerciseId == selectedExerciseId && !it.isWarmup }
            .sortedByDescending { it.timestamp }
            .groupIntoSessions(EngineDefaults.SESSION_THRESHOLD_MS)
            .size == 1
    }

    // Counted from the current day, which moves on at midnight.
    val today by rememberCurrentDay()
    val daysSincePr = remember(bestSessionMillis, today, isFirstSession) {
        if (bestSessionMillis == null || isFirstSession) "-"
        else DateUtils.daysBetween(
            bestSessionMillis,
            today.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
        ).coerceAtLeast(0).toString()
    }
    // A history without weight, or only very high reps, has nothing to estimate from.
    val hasEstimate = !isRepsOnly && progressionState.allTimeBest1RM > 0f

    val firstSessionNote = stringResource(R.string.exstats_days_since_pr_first)
    val formattedPrDate = remember(bestSessionMillis, dateFormatter, isFirstSession) {
        when {
            bestSessionMillis == null -> ""
            isFirstSession -> firstSessionNote
            else -> dateFormatter.dateLong(bestSessionMillis)
        }
    }

    val peakSourceText = remember(progressionState.allTimeBestSet, unitSystem) {
        val peakSet = progressionState.allTimeBestSet
        if (peakSet != null && peakSet.weight > 0f) {
            appString(R.string.exstats_from, "${formatWeight(peakSet.weight)}$unitLabel × ${peakSet.reps}")
        } else if (peakSet?.durationSeconds != null) {
            appString(R.string.exstats_from, GhisaGrammarFormatter.formatDuration(peakSet.durationSeconds))
        } else if (peakSet != null && peakSet.reps > 0) {
            appString(R.string.exstats_from, GhisaGrammarFormatter.formatReps(peakSet.reps))
        } else null
    }

    Row(
        horizontalArrangement = Arrangement.spacedBy(AppSpacing.RowGap),
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
    ) {
        if (hasEstimate) {
            TrendCard(
                title = stringResource(R.string.exstats_est_1rm),
                value = "${formatEstimate(progressionState.allTimeBest1RM)}$unitLabel",
                secondaryText = peakSourceText,
                modifier = Modifier
                    .weight(1f).fillMaxHeight(),
                shape = SegmentedShapes.segmentedShape(
                    exposedBottom = isLast,
                    exposedLeft = true,
                    exposedRight = false
                )
            )
        }

        TrendCard(
            title = stringResource(R.string.exstats_days_since_pr),
            value = daysSincePr,
            modifier = Modifier.weight(1f),
            secondaryText = formattedPrDate,
            shape = SegmentedShapes.segmentedShape(
                exposedBottom = isLast,
                exposedRight = true,
                exposedLeft = !hasEstimate
            )
        )
    }
}
