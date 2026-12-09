package com.ghisa.feature.trend.exercise.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.ghisa.R
import com.ghisa.core.datetime.LocalAppDateFormatter
import com.ghisa.core.designsystem.shapes.SegmentedShapes
import com.ghisa.core.ui.utils.rememberCurrentDay
import com.ghisa.domain.model.ExerciseSet
import com.ghisa.domain.stats.countWorkingSessions
import com.ghisa.feature.trend.TrendCard

/**
 * How many sessions of this exercise there are, counting only those with a working set, and since when.
 * [sets] are the exercise's sets without warm-ups.
 */
@Composable
fun SessionsCard(sets: List<ExerciseSet>, targetReps: Int, repsOnly: Boolean) {
    val counted = remember(sets, targetReps, repsOnly) { countWorkingSessions(sets, targetReps, repsOnly) }
    val dateFormatter = LocalAppDateFormatter.current
    val today by rememberCurrentDay()

    TrendCard(
        title = stringResource(R.string.exstats_sessions),
        value = counted.count.toString(),
        secondaryText = counted.firstStartedAt?.let {
            stringResource(R.string.exstats_since, dateFormatter.dateShortOrLong(it, today))
        },
        modifier = Modifier.fillMaxWidth(),
        shape = SegmentedShapes.segmentedShape(exposedBottom = true, exposedLeft = true, exposedRight = true)
    )
}
