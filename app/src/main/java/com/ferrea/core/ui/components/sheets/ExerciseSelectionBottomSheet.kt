package com.ferrea.core.ui.components.sheets

import com.ferrea.core.ui.components.sheets.rememberAppSheetState
import com.ferrea.core.designsystem.ScreenPadding
import com.ferrea.core.designsystem.AppSpacing
import com.ferrea.core.ui.components.CategoryFilterChips
import com.ferrea.core.ui.components.ExerciseSearchField
import com.ferrea.core.ui.components.ListScrollbar
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.lazy.rememberLazyListState
import com.ferrea.data.local.datastore.AppSettings
import com.ferrea.domain.model.Exercise
import com.ferrea.domain.model.ExerciseSet
import androidx.compose.material3.Button
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.SearchOff
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SearchBar
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.ferrea.core.ui.components.EmptyStatePlaceholder
import com.ferrea.core.ui.components.exerciseGroupedItems
import com.ferrea.domain.model.Category
import com.ferrea.domain.search.ExerciseSearch
import com.ferrea.domain.progression.WorkoutEngine
import androidx.compose.ui.res.stringResource
import com.ferrea.R

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun ExerciseSelectionBottomSheet(
    exercises: List<Exercise>,
    allSets: List<ExerciseSet>,
    settings: AppSettings,
    onDismissRequest: () -> Unit,
    onExerciseSelected: (String) -> Unit,
    onNavigateToLibrary: () -> Unit = {},
    showSuggested: Boolean = true,
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf<Category?>(null) }

    val sheetContainerColor = BottomSheetDefaults.ContainerColor
    val itemContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh

    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = rememberAppSheetState(skipPartiallyExpanded = true),
        containerColor = sheetContainerColor,
        dragHandle = { BottomSheetDefaults.DragHandle() }
    ) {
        // No side padding on the column: the list pads its own content, so the scrollbar can sit
        // on the sheet's right edge instead of over the rows.
        Column(modifier = Modifier.fillMaxSize()) {
            val filteredExercises = remember(exercises, searchQuery, selectedCategory) {
                exercises
                    .filter { selectedCategory == null || it.category == selectedCategory }
                    .filter { ExerciseSearch.matches(it.name, searchQuery) }
            }

            val listState = rememberLazyListState()
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(AppSpacing.RowGap)
                ) {
                    if (filteredExercises.isEmpty()) {
                        item {
                            EmptyStatePlaceholder(
                                title = stringResource(R.string.picker_none_title),
                                subtitle = stringResource(
                        if (searchQuery.isNotEmpty()) R.string.picker_none_search else R.string.picker_none_category
                    ),
                                icon = if (searchQuery.isNotEmpty()) Icons.Outlined.SearchOff else Icons.Outlined.FitnessCenter,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = ScreenPadding.PlaceholderVertical),
                                action = {
                                    Button(
                                        onClick = {
                                            onDismissRequest()
                                            onNavigateToLibrary()
                                        }
                                    ) {
                                        Text(stringResource(R.string.picker_create))
                                    }
                                }
                            )
                        }
                    } else {
                        val suggestedExercises = WorkoutEngine.getSuggestedExercises(
                            allSets,
                            exercises,
                            settings = settings
                        )

                        exerciseGroupedItems(
                            exercises = exercises,
                            searchQuery = searchQuery,
                            selectedCategory = selectedCategory,
                            unitSystem = settings.unitSystem,
                            suggestedExercises = suggestedExercises,
                            showSuggested = showSuggested,
                            suggestedLimit = settings.suggestedLimit,
                            itemContainerColor = itemContainerColor,
                            headerContainerColor = sheetContainerColor,
                            onExerciseClick = {
                                onExerciseSelected(it.id)
                                onDismissRequest()
                            }
                        )
                    }
                }
                ListScrollbar(state = listState, contentPadding = PaddingValues(bottom = 8.dp))
            }

            val categories = remember(exercises) {
                exercises.map { it.category }.distinct().sortedBy { it.name }
            }

            CategoryFilterChips(
                categories = categories,
                selected = selectedCategory,
                onSelected = { selectedCategory = it },
                horizontalPadding = 16.dp
            )

            ExerciseSearchField(
                query = searchQuery,
                onQueryChange = { searchQuery = it },
                modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 16.dp)
            )
        }
    }
}
