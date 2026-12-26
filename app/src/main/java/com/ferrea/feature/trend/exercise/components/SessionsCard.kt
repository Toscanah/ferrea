package com.ferrea.feature.trend.exercise.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.ferrea.R
import com.ferrea.core.datetime.LocalAppDateFormatter
import com.ferrea.core.designsystem.shapes.SegmentedShapes
import com.ferrea.core.ui.utils.rememberCurrentDay
import com.ferrea.domain.model.ExerciseSet
import com.ferrea.domain.stats.countWorkingSessions
import com.ferrea.feature.trend.TrendCard

/**
 * How many sessions of this exercise there are, counting only those with a working set, since when, and the
 * sets in them.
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
            val setCount = counted.sessions.sumOf { session -> session.size }
            stringResource(
                R.string.exstats_since_sets,
                dateFormatter.dateShortOrLong(it, today),
                pluralStringResource(R.plurals.sets, setCount, setCount)
            )
        },
        modifier = Modifier.fillMaxWidth(),
        shape = SegmentedShapes.segmentedShape(exposedBottom = true, exposedLeft = true, exposedRight = true)
    )
}
