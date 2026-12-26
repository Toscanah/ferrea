package com.ferrea.feature.settings.components

import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import com.ferrea.core.ui.components.AppChoiceMenu
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.ferrea.core.ui.components.rows.SegmentedRowContent
import com.ferrea.core.ui.components.rows.SegmentedRowPosition
import com.ferrea.core.ui.components.rows.SegmentedRowSurface
import androidx.compose.ui.res.stringResource
import com.ferrea.R

// Leaves room for the title at large font sizes.
private val MAX_DROPDOWN_VALUE_WIDTH = 160.dp

@Composable
fun <T> SettingDropdownRow(
    title: String,
    description: String?,
    selectedOption: String,
    options: List<T>,
    labelForOption: (T) -> String,
    onOptionSelected: (T) -> Unit,
    modifier: Modifier = Modifier,
    position: SegmentedRowPosition = SegmentedRowPosition.SINGLE,
) {
    var expanded by remember { mutableStateOf(false) }

    SegmentedRowSurface(position = position, modifier = modifier, onClick = { expanded = true }) {
        SegmentedRowContent(
            title = title,
            description = description,
            trailingContent = {
                Box(contentAlignment = Alignment.Center) {
                    TextButton(
                        onClick = { expanded = true },
                        modifier = Modifier.widthIn(max = MAX_DROPDOWN_VALUE_WIDTH)
                    ) {
                        Text(selectedOption, textAlign = TextAlign.End)
                    }
                    AppChoiceMenu(
                        expanded = expanded,
                        onDismissRequest = { expanded = false },
                        options = options,
                        selectedLabel = selectedOption,
                        labelFor = labelForOption,
                        onSelected = {
                            onOptionSelected(it)
                            expanded = false
                        }
                    )
                }
            }
        )
    }
}

@Composable
fun SettingSwitchRow(
    title: String,
    description: String?,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    position: SegmentedRowPosition = SegmentedRowPosition.SINGLE,
) {
    SegmentedRowSurface(
        position = position,
        modifier = modifier,
        onClick = { onCheckedChange(!checked) },
    ) {
        SegmentedRowContent(
            title = title,
            description = description,
            trailingContent = {
                Switch(checked = checked, onCheckedChange = onCheckedChange)
            }
        )
    }
}

@Composable
fun SettingExplainedRow(
    title: String,
    description: String?,
    value: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    position: SegmentedRowPosition = SegmentedRowPosition.SINGLE,
) {
    SegmentedRowSurface(position = position, modifier = modifier, onClick = onClick) {
        SegmentedRowContent(
            title = title,
            description = description,
            trailingContent = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    // Same color as the menu rows' value button, so both kinds of row read alike.
                    Text(
                        value,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Icon(Icons.Default.ChevronRight, contentDescription = stringResource(R.string.settings_open_row, title))
                }
            }
        )
    }
}

@Composable
fun SettingActionRow(
    title: String,
    description: String?,
    actionLabel: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    position: SegmentedRowPosition = SegmentedRowPosition.SINGLE,
) {
    SegmentedRowSurface(position = position, modifier = modifier, onClick = onClick) {
        SegmentedRowContent(
            title = title,
            description = description,
            trailingContent = {
                TextButton(onClick = onClick) {
                    Text(actionLabel)
                }
            }
        )
    }
}

@Composable
fun SettingButtonRow(
    title: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    position: SegmentedRowPosition = SegmentedRowPosition.SINGLE,
) {
    SegmentedRowSurface(position = position, modifier = modifier, onClick = onClick) {
        SegmentedRowContent(
            title = title,
            titleColor = MaterialTheme.colorScheme.error,
        )
    }
}