package com.ferrea.feature.exercise

import com.ferrea.core.designsystem.ScreenPadding
import androidx.compose.material.icons.filled.MoreVert
import com.ferrea.core.ui.components.AppDropdownMenu
import com.ferrea.core.ui.components.AppMenuItem
import androidx.compose.material3.Text
import com.ferrea.feature.exercise.components.ExerciseFormActions
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ferrea.feature.exercise.components.DeleteExerciseDialog
import android.widget.Toast
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.DeleteForever
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.ferrea.core.ui.components.FullscreenScaffold
import com.ferrea.domain.units.label
import com.ferrea.feature.exercise.components.ExerciseFormContent
import androidx.compose.ui.res.stringResource
import com.ferrea.R

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExerciseEditScreen(
    exerciseId: String?,
    onBack: () -> Unit,
    onArchived: (String) -> Unit,
    viewModel: ExerciseLibraryViewModel = hiltViewModel(),
) {
    val form by viewModel.formState.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val unitSystem = settings.unitSystem
    val context = LocalContext.current

    var showDeleteDialog by remember { mutableStateOf(false) }
    var showMenu by remember { mutableStateOf(false) }

    LaunchedEffect(exerciseId, unitSystem) {
        viewModel.loadExercise(exerciseId?.let { viewModel.getExercise(it) }, unitSystem)
    }

    val scrollState = rememberScrollState()
    val formActions = remember(viewModel) {
        ExerciseFormActions(
            onModeChange = viewModel::updateMode,
            onNameChange = viewModel::updateName,
            onCategoryChange = viewModel::updateCategory,
            onEquipmentChange = viewModel::updateEquipment,
            onPlannedSetsChange = viewModel::updatePlannedSets,
            onRepsCeilingChange = viewModel::updateRepsCeiling,
            onDurationCeilingChange = viewModel::updateDurationCeiling,
            onTargetRepsChange = viewModel::updateTargetReps,
            onWeightStepChange = viewModel::updateWeightStep,
            onAddTier = viewModel::addTier,
            onRemoveTier = viewModel::removeTier,
            onTierFromChange = viewModel::updateTierFrom,
            onTierStepChange = viewModel::updateTierStep,
        )
    }

    FullscreenScaffold(
        title = stringResource(if (exerciseId == null) R.string.exercise_add else R.string.exercise_edit),
        onBack = onBack,
        scrollState = scrollState,
        actions = {
            IconButton(
                onClick = {
                    viewModel.save(
                        exerciseId,
                        unitSystem
                    ) {
                        val msg = if (exerciseId == null) R.string.exercise_created else R.string.exercise_saved
                        Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                        onBack()
                    }
                }
            ) {
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = stringResource(R.string.exercise_save),
                    tint = MaterialTheme.colorScheme.primary
                )
            }
            if (exerciseId != null) {
                IconButton(onClick = { showMenu = true }) {
                    Icon(Icons.Default.MoreVert, contentDescription = stringResource(R.string.common_more_options))
                }
                AppDropdownMenu(
                    expanded = showMenu,
                    onDismissRequest = { showMenu = false },
                    items = listOf(
                        AppMenuItem(
                            text = stringResource(R.string.exercise_archive),
                            icon = Icons.Outlined.Archive,
                            onClick = {
                                showMenu = false
                                viewModel.archive(exerciseId) { onArchived(exerciseId) }
                            }
                        ),
                        AppMenuItem(
                            text = stringResource(R.string.exercise_delete_with_history),
                            icon = Icons.Outlined.DeleteForever,
                            isDestructive = true,
                            onClick = {
                                showMenu = false
                                showDeleteDialog = true
                            }
                        )
                    )
                )
            }
        }
    ) { bottomInset ->
        ExerciseFormContent(
            form = form,
            unitLabel = unitSystem.label(),
            actions = formActions,
            modifier = Modifier
                .fillMaxSize()
                .imePadding()
                .verticalScroll(scrollState)
                .padding(16.dp)
                .padding(bottom = bottomInset),
        )
    }

    if (showDeleteDialog) {
        DeleteExerciseDialog(
            onConfirm = {
                showDeleteDialog = false
                viewModel.deleteExercise(exerciseId!!) {
                    Toast.makeText(context, R.string.exercise_deleted, Toast.LENGTH_SHORT).show()
                    onBack()
                }
            },
            onDismiss = { showDeleteDialog = false }
        )
    }
}
