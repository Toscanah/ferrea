package com.ferrea.feature.backup

import com.ferrea.core.ui.components.AppPrimaryButton
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.ferrea.core.designsystem.AppSpacing
import com.ferrea.core.ui.components.AppSegmentedControl
import com.ferrea.core.ui.components.rows.SegmentedRowContent
import com.ferrea.core.ui.components.rows.SegmentedRowSurface
import com.ferrea.core.ui.components.rows.segmentedRowPosition
import com.ferrea.core.ui.components.sheets.AppModalSheet
import com.ferrea.domain.units.UnitSystem
import com.ferrea.domain.units.label
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.pluralStringResource
import com.ferrea.R

/**
 * Shows what a Strong export holds and what importing it would change, before anything is written.
 * The file does not say which weight unit it used, so the user picks it here.
 */
@Composable
fun StrongImportSheet(
    state: StrongImportUiState,
    onUnitChange: (UnitSystem) -> Unit,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    val newSets = state.plan.setsToInsert.size

    AppModalSheet(
        onDismissRequest = onDismiss,
        title = stringResource(R.string.strong_title),
        actions = {
            AppPrimaryButton(
                text = if (newSets > 0) {
                    stringResource(R.string.strong_import_action, pluralStringResource(R.plurals.sets, newSets, newSets))
                } else {
                    stringResource(R.string.strong_nothing_new)
                },
                onClick = onConfirm,
                enabled = newSets > 0
            )
            TextButton(onClick = onDismiss, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.common_cancel))
            }
        }
    ) {
        Text(
            text = stringResource(
                R.string.strong_summary,
                pluralStringResource(R.plurals.sets, state.setCountInFile, state.setCountInFile),
                pluralStringResource(R.plurals.workouts, state.workoutCount, state.workoutCount)
            ),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface
        )

        Column(verticalArrangement = Arrangement.spacedBy(AppSpacing.Sm)) {
            Text(
                text = stringResource(R.string.strong_unit),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary
            )
            AppSegmentedControl(
                options = UnitSystem.entries,
                selected = state.unit,
                onSelected = onUnitChange,
                labelFor = { it.label() }
            )
            Text(
                text = stringResource(R.string.strong_unit_help),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(AppSpacing.RowGap)) {
            Text(
                text = stringResource(R.string.strong_exercises),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(bottom = AppSpacing.Sm)
            )
            state.plan.exercises.forEachIndexed { index, exercisePlan ->
                SegmentedRowSurface(position = segmentedRowPosition(index, state.plan.exercises.size)) {
                    val sets = pluralStringResource(R.plurals.sets, exercisePlan.setCount, exercisePlan.setCount)
                    SegmentedRowContent(
                        title = exercisePlan.importedName,
                        description = if (exercisePlan.isNew) {
                            stringResource(R.string.strong_added_as, exercisePlan.target.name, sets)
                        } else {
                            stringResource(R.string.strong_matches, exercisePlan.target.name, sets)
                        }
                    )
                }
            }
        }

        if (state.skippedCount > 0) {
            Text(
                text = stringResource(
                    R.string.strong_skipped,
                    pluralStringResource(R.plurals.rows, state.skippedCount, state.skippedCount)
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        if (state.plan.duplicateCount > 0) {
            Text(
                text = stringResource(
                    R.string.strong_duplicates,
                    pluralStringResource(R.plurals.sets, state.plan.duplicateCount, state.plan.duplicateCount)
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
