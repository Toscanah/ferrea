package com.ferrea.core.ui.components

import com.ferrea.core.designsystem.AppSpacing
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.remember
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.SearchOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.ferrea.core.designsystem.ScreenPadding
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.ferrea.domain.units.UnitSystem
import com.ferrea.domain.model.Category
import com.ferrea.domain.model.Exercise
import com.ferrea.domain.search.ExerciseSearch
import androidx.compose.ui.res.stringResource
import com.ferrea.R

@Composable
fun ExerciseLibraryContent(
    exercises: List<Exercise>,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    selectedCategory: Category?,
    unitSystem: UnitSystem,
    collapsedCategories: Set<Category>,
    onCategoryHeaderClick: (Category) -> Unit,
    onExerciseClick: (Exercise) -> Unit,
    itemContainerColor: Color,
    headerContainerColor: Color,
    modifier: Modifier = Modifier,
    listState: LazyListState = rememberLazyListState(),
    searchPlaceholder: String = stringResource(R.string.list_search),
    onCategorySelected: ((Category?) -> Unit)? = null,
    header: (@Composable () -> Unit)? = null,
    emptyContent: (@Composable () -> Unit)? = null,
    /** Extra room at the end of the list: the system gesture bar it runs behind, plus any button over it. */
    bottomPadding: Dp = 0.dp
) {
    if (exercises.isEmpty() && emptyContent != null && searchQuery.isEmpty() && selectedCategory == null) {
        emptyContent()
        return
    }

    val categories = remember(exercises) {
        exercises.map { it.category }.distinct().sortedBy { it.name }
    }

    val filtered = exercises
        .filter { selectedCategory == null || it.category == selectedCategory }
        .filter { ExerciseSearch.matches(it.name, searchQuery) }

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, top = 0.dp, end = 16.dp, bottom = ScreenPadding.ListBottom + bottomPadding),
            verticalArrangement = Arrangement.spacedBy(AppSpacing.RowGap),
        ) {
            if (header != null) {
                item {
                    header()
                }
            }

            item {
                ExerciseSearchField(
                    query = searchQuery,
                    onQueryChange = onSearchQueryChange,
                    placeholder = searchPlaceholder,
                    modifier = Modifier.padding(vertical = 8.dp)
                )
            }

            if (onCategorySelected != null) {
                item {
                    CategoryFilterChips(
                        categories = categories,
                        selected = selectedCategory,
                        onSelected = onCategorySelected
                    )
                }
            }

            if (filtered.isEmpty() && (searchQuery.isNotEmpty() || selectedCategory != null)) {
                item {
                    EmptyStatePlaceholder(
                        title = stringResource(R.string.list_no_match_title),
                        subtitle = stringResource(R.string.list_no_match_body),
                        icon = Icons.Outlined.SearchOff,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = ScreenPadding.PlaceholderVertical)
                    )
                }
            } else {
                exerciseGroupedItems(
                    exercises = filtered,
                    searchQuery = searchQuery,
                    selectedCategory = selectedCategory,
                    unitSystem = unitSystem,
                    collapsedCategories = collapsedCategories,
                    onCategoryHeaderClick = onCategoryHeaderClick,
                    onExerciseClick = onExerciseClick,
                    itemContainerColor = itemContainerColor,
                    headerContainerColor = headerContainerColor,
                    showChevron = true
                )
            }
        }
        ListScrollbar(
            state = listState,
            contentPadding = PaddingValues(bottom = ScreenPadding.ListBottom + bottomPadding)
        )
    }
}
