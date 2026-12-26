package com.ferrea.feature.exercise.archived

import com.ferrea.core.ui.components.ScreenIntro
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ferrea.feature.exercise.components.DeleteExerciseDialog
import com.ferrea.domain.model.displayLabel
import android.widget.Toast
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.ferrea.core.ui.components.EmptyStatePlaceholder
import com.ferrea.core.ui.components.ExerciseLibraryContent
import com.ferrea.core.ui.components.FullscreenScaffold
import com.ferrea.core.ui.components.sheets.AppModalSheet
import androidx.compose.ui.res.stringResource
import com.ferrea.R

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ArchivedExercisesScreen(
    onBack: () -> Unit,
    viewModel: ArchivedExercisesViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val exercises by viewModel.archivedExercises.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val context = LocalContext.current

    val selectedExercise = remember(state.selectedIdToUnarchive, exercises) {
        exercises.find { it.id == state.selectedIdToUnarchive }
    }

    var exerciseToDelete by remember { mutableStateOf<String?>(null) }

    if (selectedExercise != null) {
        AppModalSheet(
            title = selectedExercise.name,
            titleCentered = true,
            onDismissRequest = { viewModel.selectForUnarchive(null) },
            actions = {
                Button(
                    onClick = {
                        viewModel.unarchive(selectedExercise.id)
                        viewModel.selectForUnarchive(null)
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(stringResource(R.string.exercise_unarchive))
                }

                TextButton(
                    onClick = {
                        exerciseToDelete = selectedExercise.id
                        viewModel.selectForUnarchive(null)
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(stringResource(R.string.exercise_delete_permanently))
                }

                TextButton(
                    onClick = { viewModel.selectForUnarchive(null) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(stringResource(R.string.common_cancel))
                }
            }
        ) {
            Text(
                text = "${selectedExercise.category.displayLabel()} · ${selectedExercise.equipment.displayLabel()}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Text(
                text = stringResource(R.string.exercise_restore_body),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }

    if (exerciseToDelete != null) {
        DeleteExerciseDialog(
            onConfirm = {
                val id = exerciseToDelete!!
                exerciseToDelete = null
                viewModel.deleteExercise(id) {
                    Toast.makeText(context, R.string.exercise_deleted, Toast.LENGTH_SHORT).show()
                }
            },
            onDismiss = { exerciseToDelete = null }
        )
    }

    val listState = rememberLazyListState()

    FullscreenScaffold(
        title = stringResource(R.string.exercise_archived_title),
        onBack = onBack,
        scrollState = listState,
        raisedOnScroll = false
    ) { bottomInset ->
        ExerciseLibraryContent(
            listState = listState,
            bottomPadding = bottomInset,
            exercises = exercises,
            searchQuery = state.searchQuery,
            onSearchQueryChange = viewModel::setSearchQuery,
            selectedCategory = null,
            unitSystem = settings.unitSystem,
            collapsedCategories = state.collapsedCategories,
            onCategoryHeaderClick = viewModel::toggleCategory,
            onExerciseClick = { viewModel.selectForUnarchive(it.id) },
            itemContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            headerContainerColor = MaterialTheme.colorScheme.background,
            searchPlaceholder = stringResource(R.string.exercise_search_archived),
            header = {
                ScreenIntro(
                    title = stringResource(R.string.exercise_hidden_title),
                    description = stringResource(R.string.exercise_hidden_body),
                    modifier = Modifier.padding(top = 8.dp, bottom = 8.dp)
                )
            },
            emptyContent = {
                EmptyStatePlaceholder(
                    title = stringResource(R.string.exercise_no_archived_title),
                    subtitle = stringResource(R.string.exercise_no_archived_body),
                    icon = Icons.Outlined.Archive,
                    modifier = Modifier.fillMaxHeight()
                )
            }
        )
    }
}
