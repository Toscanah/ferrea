package com.ghisa.feature.backup

import com.ghisa.core.ui.components.AppPrimaryButton
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.ghisa.core.designsystem.AppSpacing
import com.ghisa.core.ui.components.AppSegmentedControl
import com.ghisa.core.ui.components.rows.SegmentedRowContent
import com.ghisa.core.ui.components.rows.SegmentedRowSurface
import com.ghisa.core.ui.components.rows.segmentedRowPosition
import com.ghisa.core.ui.components.sheets.AppModalSheet
import com.ghisa.domain.formatter.GhisaGrammarFormatter
import com.ghisa.domain.units.UnitSystem
import com.ghisa.domain.units.label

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
        title = "Import from Strong",
        actions = {
            AppPrimaryButton(
                text = if (newSets > 0) "Import ${GhisaGrammarFormatter.formatCount(newSets, "set")}" else "Nothing new to import",
                onClick = onConfirm,
                enabled = newSets > 0
            )
            TextButton(onClick = onDismiss, modifier = Modifier.fillMaxWidth()) {
                Text("Cancel")
            }
        }
    ) {
        Text(
            text = "${GhisaGrammarFormatter.formatCount(state.setCountInFile, "set")} in " +
                "${GhisaGrammarFormatter.formatCount(state.workoutCount, "workout")}.",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface
        )

        Column(verticalArrangement = Arrangement.spacedBy(AppSpacing.Sm)) {
            Text(
                text = "Weight unit in the file",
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
                text = "Strong's export does not say which unit it used. Weights are saved in kg.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(AppSpacing.RowGap)) {
            Text(
                text = "Exercises",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(bottom = AppSpacing.Sm)
            )
            state.plan.exercises.forEachIndexed { index, exercisePlan ->
                SegmentedRowSurface(position = segmentedRowPosition(index, state.plan.exercises.size)) {
                    val sets = GhisaGrammarFormatter.formatCount(exercisePlan.setCount, "set")
                    SegmentedRowContent(
                        title = exercisePlan.importedName,
                        description = if (exercisePlan.isNew) {
                            "Added as ${exercisePlan.target.name}. $sets."
                        } else {
                            "Matches ${exercisePlan.target.name}. $sets."
                        }
                    )
                }
            }
        }

        if (state.skippedCount > 0) {
            Text(
                text = "${GhisaGrammarFormatter.formatCount(state.skippedCount, "row")} skipped: timed, assisted or empty sets.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        if (state.plan.duplicateCount > 0) {
            Text(
                text = "${GhisaGrammarFormatter.formatCount(state.plan.duplicateCount, "set")} already in Ferrea, not added again.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
