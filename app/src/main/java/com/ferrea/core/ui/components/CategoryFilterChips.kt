package com.ferrea.core.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.ferrea.domain.model.Category
import com.ferrea.domain.model.displayLabel
import androidx.compose.ui.res.stringResource
import com.ferrea.R

/** "All" plus one chip per category. Tapping the selected category clears it. */
@Composable
fun CategoryFilterChips(
    categories: List<Category>,
    selected: Category?,
    onSelected: (Category?) -> Unit,
    modifier: Modifier = Modifier,
    /** Side padding inside the scrolling row, so chips slide to the screen edge instead of clipping early. */
    horizontalPadding: Dp = 0.dp,
) {
    LazyRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        contentPadding = PaddingValues(horizontal = horizontalPadding, vertical = 8.dp)
    ) {
        item {
            CategoryChip(label = stringResource(R.string.list_all), selected = selected == null, onClick = { onSelected(null) })
        }

        items(categories) { category ->
            CategoryChip(
                label = category.displayLabel(),
                selected = selected == category,
                onClick = { onSelected(if (selected == category) null else category) }
            )
        }
    }
}

/** A filled chip with no outline: a quiet fill when off, a stronger one when selected. */
@Composable
private fun CategoryChip(label: String, selected: Boolean, onClick: () -> Unit) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text(label) },
        shape = CircleShape,
        colors = FilterChipDefaults.filterChipColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
            selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
            selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer
        ),
        border = FilterChipDefaults.filterChipBorder(
            enabled = true,
            selected = selected,
            borderColor = Color.Transparent,
            selectedBorderColor = Color.Transparent
        )
    )
}
