package com.ferrea.feature.exercise

import com.ferrea.core.designsystem.ScreenPadding
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material3.Button
import com.ferrea.core.ui.components.AppDropdownMenu
import com.ferrea.core.ui.components.AppMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.ferrea.core.ui.components.EmptyStatePlaceholder
import com.ferrea.core.ui.components.ExerciseLibraryContent
import com.ferrea.core.ui.components.FullscreenScaffold
import androidx.compose.ui.res.stringResource
import com.ferrea.R
import com.ferrea.core.locale.appString

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExerciseLibraryScreen(
    onBack: () -> Unit,
    onAdd: () -> Unit,
    onEdit: (String) -> Unit,
    onOpenArchived: () -> Unit,
    archivedExerciseId: String? = null,
    onArchiveHandled: () -> Unit = {},
    viewModel: ExerciseLibraryViewModel = hiltViewModel(),
) {
    val state by viewModel.libraryState.collectAsStateWithLifecycle()
    val exercises by viewModel.exercises.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()

    var showMenu by rememberSaveable { mutableStateOf(false) }

    val itemContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh
    val headerContainerColor = MaterialTheme.colorScheme.background

    val listState = rememberLazyListState()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(archivedExerciseId) {
        val id = archivedExerciseId ?: return@LaunchedEffect
        val result = snackbarHostState.showSnackbar(
            message = appString(R.string.exercise_archived),
            actionLabel = appString(R.string.common_undo),
            duration = SnackbarDuration.Short
        )
        if (result == SnackbarResult.ActionPerformed) viewModel.unarchive(id)
        onArchiveHandled()
    }

    FullscreenScaffold(
        title = stringResource(R.string.sidebar_library),
        onBack = onBack,
        scrollState = listState,
        raisedOnScroll = false,
        actions = {
            IconButton(onClick = { showMenu = true }) {
                Icon(Icons.Default.MoreVert, contentDescription = stringResource(R.string.common_more_options))
            }
            AppDropdownMenu(
                expanded = showMenu,
                onDismissRequest = { showMenu = false },
                items = listOf(
                    AppMenuItem(
                        text = stringResource(R.string.exercise_archived_title),
                        onClick = {
                            showMenu = false
                            onOpenArchived()
                        }
                    )
                )
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        floatingActionButton = {
            FloatingActionButton(onClick = onAdd) {
                Icon(Icons.Default.Add, contentDescription = stringResource(R.string.exercise_add))
            }
        }
    ) { bottomInset ->
        ExerciseLibraryContent(
            listState = listState,
            // The gesture bar, plus room so the last row can scroll clear of the + button.
            bottomPadding = bottomInset + ScreenPadding.FabClearance,
            exercises = exercises,
            searchQuery = state.searchQuery,
            onSearchQueryChange = viewModel::setSearchQuery,
            selectedCategory = state.selectedCategory,
            onCategorySelected = viewModel::setCategory,
            unitSystem = settings.unitSystem,
            collapsedCategories = state.collapsedCategories,
            onCategoryHeaderClick = viewModel::toggleCategory,
            onExerciseClick = { onEdit(it.id) },
            itemContainerColor = itemContainerColor,
            headerContainerColor = headerContainerColor,
            emptyContent = {
                EmptyStatePlaceholder(
                    title = stringResource(R.string.exercise_none_title),
                    subtitle = stringResource(R.string.exercise_none_body),
                    icon = Icons.Outlined.FitnessCenter,
                    modifier = Modifier.fillMaxSize(),
                    action = {
                        Button(onClick = onAdd) {
                            Icon(Icons.Default.Add, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text(stringResource(R.string.exercise_add))
                        }
                    }
                )
            }
        )
    }
}
