package com.ferrea.core.ui.components

import com.ferrea.core.designsystem.AppSizes
import com.ferrea.core.ui.utils.AppMotion
import androidx.compose.ui.draw.clip
import com.ferrea.domain.model.displayLabel
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.History
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.ferrea.domain.units.UnitSystem
import com.ferrea.domain.model.Category
import com.ferrea.domain.model.Exercise
import com.ferrea.domain.search.ExerciseSearch
import androidx.compose.ui.res.stringResource
import com.ferrea.R

fun LazyListScope.exerciseGroupedItems(
    exercises: List<Exercise>,
    searchQuery: String,
    onExerciseClick: (Exercise) -> Unit,
    unitSystem: UnitSystem = UnitSystem.METRIC,
    suggestedExercises: List<Exercise> = emptyList(),
    showSuggested: Boolean = false,
    suggestedLimit: Int = Int.MAX_VALUE,
    selectedCategory: Category? = null,
    collapsedCategories: Set<Category> = emptySet(),
    onCategoryHeaderClick: ((Category) -> Unit)? = null,
    itemContainerColor: Color = Color.Transparent,
    headerContainerColor: Color = Color.Transparent,
    showChevron: Boolean = false
) {
    val filteredSuggestions = suggestedExercises
        .filter {
            (selectedCategory == null || it.category == selectedCategory) &&
                    ExerciseSearch.matches(it.name, searchQuery)
        }
        .take(suggestedLimit)

    val actualHeaderContainerColor =
        if (headerContainerColor == Color.Unspecified) Color.Transparent else headerContainerColor

    if (filteredSuggestions.isNotEmpty() && selectedCategory == null && showSuggested) {
        stickyHeader {
            ExerciseGroupHeader(
                title = stringResource(R.string.list_suggested),
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Black,
                containerColor = actualHeaderContainerColor
            )
        }

        itemsIndexed(
            filteredSuggestions,
            key = { _, exercise -> "suggested-${exercise.id}" }) { index, exercise ->
            ExerciseListItem(
                exercise = exercise,
                onClick = { onExerciseClick(exercise) },
                unitSystem = unitSystem,
                isFirst = index == 0,
                isLast = index == filteredSuggestions.lastIndex,
                containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                trailingContent = {
                    Icon(
                        imageVector = Icons.Default.History,
                        contentDescription = stringResource(R.string.list_suggested_exercise),
                        modifier = Modifier
                            .padding(end = 8.dp)
                            .size(AppSizes.IconInline),
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            )
        }
    }

    val filteredExercises = exercises
        .filter { selectedCategory == null || it.category == selectedCategory }
        .groupBy { it.category }

    filteredExercises.forEach { (category, categoryExercises) ->
        val matchingExercises = categoryExercises
            .filter { ExerciseSearch.matches(it.name, searchQuery) }
            .sortedBy { it.name.lowercase() }

        if (matchingExercises.isNotEmpty()) {
            stickyHeader {
                ExerciseGroupHeader(
                    title = category.displayLabel(),
                    color = MaterialTheme.colorScheme.secondary,
                    onClick = onCategoryHeaderClick?.let { { it(category) } },
                    containerColor = actualHeaderContainerColor
                )
            }

            if (category !in collapsedCategories) {
                itemsIndexed(
                    matchingExercises,
                    key = { _, exercise -> exercise.id }) { index, exercise ->
                    ExerciseListItem(
                        modifier = Modifier.animateItem(
                            fadeInSpec = AppMotion.mediumSpec(),
                            placementSpec = AppMotion.mediumSpec(),
                            fadeOutSpec = AppMotion.mediumSpec()
                        ),
                        exercise = exercise,
                        onClick = { onExerciseClick(exercise) },
                        unitSystem = unitSystem,
                        isFirst = index == 0,
                        isLast = index == matchingExercises.lastIndex,
                        showChevron = showChevron
                    )
                }
            }
        }
    }
}

@Composable
private fun ExerciseGroupHeader(
    title: String,
    color: Color,
    fontWeight: FontWeight = FontWeight.Normal,
    icon: ImageVector? = null,
    onClick: (() -> Unit)? = null,
    containerColor: Color = Color.Transparent
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = containerColor,
    ) {
        Row(
            modifier = Modifier
                .clip(MaterialTheme.shapes.small)
                .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = color,
                    modifier = Modifier
                        .padding(end = 6.dp)
                        .size(AppSizes.IconInline)
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                color = color,
                fontWeight = fontWeight
            )
        }
    }
}
