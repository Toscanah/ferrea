package com.ferrea.feature.trend.exercise.components

import com.ferrea.core.designsystem.AppSpacing
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.ferrea.core.designsystem.shapes.SegmentedShapes
import com.ferrea.data.local.datastore.AppSettings
import com.ferrea.domain.mappers.toStatusCard
import com.ferrea.domain.model.progression.ProgressionSuggestion
import com.ferrea.feature.trend.TrendCard
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.pluralStringResource
import com.ferrea.R

@Composable
fun ExerciseStatus(
    progressionSuggestion: ProgressionSuggestion,
    staleSessionsCount: Int,
    staleThreshold: Int = 4,
    settings: AppSettings = AppSettings()
) {
    val isStale = staleSessionsCount >= staleThreshold
    val status = progressionSuggestion.toStatusCard(settings.unitSystem)

    Row(
        horizontalArrangement = Arrangement.spacedBy(AppSpacing.RowGap),
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
    ) {
        TrendCard(
            title = status.title,
            value = status.value,
            secondaryText = status.note,
            shape = if (isStale) {
                SegmentedShapes.segmentedShape(
                    exposedTop = true,
                    exposedBottom = true,
                    exposedLeft = true
                )
            } else {
                MaterialTheme.shapes.large
            },
            modifier = if (isStale) {
                Modifier.weight(1f).fillMaxHeight()
            } else {
                Modifier.fillMaxWidth()
            }
        )

        if (isStale) {
            TrendCard(
                title = stringResource(R.string.exstats_plateau),
                value = "$staleSessionsCount",
                secondaryText = pluralStringResource(R.plurals.sessions_without_progress, staleSessionsCount),
                modifier = Modifier.weight(1f).fillMaxHeight(),
                shape = SegmentedShapes.segmentedShape(
                    exposedTop = true,
                    exposedBottom = true,
                    exposedRight = true
                )
            )
        }
    }
}
