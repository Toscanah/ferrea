package com.ferrea.core.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.CheckableDropdownMenuItem
import androidx.compose.material3.DropdownMenuGroup
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.DropdownMenuPopup
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import com.ferrea.R

/** One row of an [AppDropdownMenu]. [isDestructive] draws it in the error color. */
data class AppMenuItem(
    val text: String,
    val onClick: () -> Unit,
    val icon: ImageVector? = null,
    val isDestructive: Boolean = false
)

/**
 * The app's menu for actions: the Material 3 expressive menu (`DropdownMenuPopup` with one
 * `DropdownMenuGroup`, rounded group, segmented items). Every action menu goes through here, so the
 * library's menu API is used in two places only: this file's two functions.
 *
 * It is data-driven because the expressive items take their corner shape from their position in the
 * group (outer corners on the first and last item), so the menu has to know how many items it has.
 */
@Composable
fun AppDropdownMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    items: List<AppMenuItem>,
    modifier: Modifier = Modifier
) {
    DropdownMenuPopup(
        expanded = expanded,
        onDismissRequest = onDismissRequest,
        modifier = modifier
    ) {
        DropdownMenuGroup(shapes = MenuDefaults.groupShape(0, 1)) {
            items.forEachIndexed { index, item ->
                val error = MaterialTheme.colorScheme.error
                DropdownMenuItem(
                    onClick = item.onClick,
                    text = { Text(item.text) },
                    shape = itemShapeAt(index, items.size),
                    leadingIcon = item.icon?.let { icon ->
                        {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = if (item.isDestructive) error else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    },
                    colors = if (item.isDestructive) {
                        MenuDefaults.itemColors(textColor = error)
                    } else {
                        MenuDefaults.itemColors()
                    }
                )
            }
        }
    }
}

/**
 * A menu to pick one value from a list. The current value is checked, so it is visible without
 * relying on color alone. [selectedLabel] is the label of the current option.
 */
@Composable
fun <T> AppChoiceMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    options: List<T>,
    selectedLabel: String,
    labelFor: (T) -> String,
    onSelected: (T) -> Unit,
    modifier: Modifier = Modifier
) {
    DropdownMenuPopup(
        expanded = expanded,
        onDismissRequest = onDismissRequest,
        modifier = modifier
    ) {
        DropdownMenuGroup(shapes = MenuDefaults.groupShape(0, 1)) {
            options.forEachIndexed { index, option ->
                CheckableDropdownMenuItem(
                    checked = labelFor(option) == selectedLabel,
                    onCheckedChange = { onSelected(option) },
                    text = { Text(labelFor(option)) },
                    shapes = MenuDefaults.itemShape(index, options.size),
                    checkedLeadingIcon = {
                        Icon(imageVector = Icons.Default.Check, contentDescription = stringResource(R.string.list_selected))
                    }
                )
            }
        }
    }
}

/** The corner shape of the item at [index] in a group of [count], as the expressive menu defines it. */
@Composable
private fun itemShapeAt(index: Int, count: Int): Shape = when {
    count == 1 -> MenuDefaults.standaloneItemShape
    index == 0 -> MenuDefaults.leadingItemShape
    index == count - 1 -> MenuDefaults.trailingItemShape
    else -> MenuDefaults.middleItemShape
}
