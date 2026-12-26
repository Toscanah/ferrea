package com.ferrea.feature.logging.components

import com.ferrea.core.designsystem.AppSpacing
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.History
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.ferrea.core.ui.components.EmptyStatePlaceholder
import com.ferrea.core.ui.components.sheets.AppModalSheet
import com.ferrea.domain.units.UnitSystem
import com.ferrea.domain.model.ExerciseSet
import com.ferrea.domain.model.StepScale
import com.ferrea.domain.progression.WorkoutEngine
import com.ferrea.domain.units.label
import com.ferrea.feature.logging.components.form.LoggedSetRow
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.pluralStringResource
import com.ferrea.R
import com.ferrea.core.locale.appString

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecentSessionsBottomSheet(
    sets: List<ExerciseSet>,
    unitSystem: UnitSystem = UnitSystem.METRIC,
    unitLabel: String = unitSystem.label(),
    targetReps: Int = 8,
    initialTargetWeight: Float = 0f,
    stepScale: StepScale = StepScale.uniform(2.5f),
    onDismissRequest: () -> Unit
) {
    val totalSets = sets.size
    val sheetTitle = if (sets.isEmpty()) {
        stringResource(R.string.sheet_last_session)
    } else {
        stringResource(R.string.sheet_last_session_count, pluralStringResource(R.plurals.sets, totalSets, totalSets))
    }

    AppModalSheet(
        title = sheetTitle,
        onDismissRequest = onDismissRequest
    ) {
        if (sets.isEmpty()) {
            EmptyStatePlaceholder(
                title = stringResource(R.string.sheet_no_previous_title),
                subtitle = stringResource(R.string.sheet_no_previous_body),
                icon = Icons.Outlined.History,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 16.dp)
            )
        } else {
            val goalClearedSetIds = remember(sets, targetReps, initialTargetWeight, stepScale) {
                WorkoutEngine.findGoalClearedSetIds(
                    sets = sets,
                    targetReps = targetReps,
                    initialTargetWeight = initialTargetWeight,
                    stepScale = stepScale
                )
            }

            val setDisplayLabels = remember(sets) {
                var setCount = 0
                buildMap {
                    sets.forEach { set ->
                        if (!set.isWarmup) {
                            setCount++
                            put(set.id, appString(R.string.log_set_number, setCount))
                        }
                    }
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(MaterialTheme.shapes.large)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surfaceContainerLow),
                    verticalArrangement = Arrangement.spacedBy(AppSpacing.RowGap)
                ) {
                    sets.forEachIndexed { index, set ->
                        val isFirst = index == 0
                        val isLast = index == sets.size - 1
                        val setLabel = setDisplayLabels[set.id]
                        val isGoalCleared = set.id in goalClearedSetIds
                        val displayTextColor = if (isGoalCleared) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        }

                        LoggedSetRow(
                            set = set,
                            setLabel = setLabel,
                            unitSystem = unitSystem,
                            isFirst = isFirst,
                            isLast = isLast,
                            displayTextColor = displayTextColor
                        )
                    }
                }
            }
        }
    }
}
