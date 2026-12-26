package com.ferrea.feature.settings.components

import com.ferrea.core.ui.components.AppSlider
import com.ferrea.core.designsystem.AppSpacing
import com.ferrea.core.ui.utils.AppMotion
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.animation.animateContentSize
import com.ferrea.core.ui.components.rows.SegmentedRowPosition
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.ui.semantics.Role
import com.ferrea.core.ui.components.rows.SegmentedRowSurface
import com.ferrea.core.ui.components.rows.segmentedRowPosition
import com.ferrea.core.ui.components.rows.segmentedRowShape
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.ferrea.core.ui.components.sheets.AppModalSheet
import com.ferrea.data.local.datastore.AppSettings
import com.ferrea.domain.progression.OneRepMaxFormula
import com.ferrea.feature.settings.model.ExplanationBlock
import com.ferrea.feature.settings.model.LabelContext
import com.ferrea.feature.settings.model.Setting
import kotlin.math.roundToInt
import androidx.compose.ui.res.stringResource
import com.ferrea.R

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingDetailSheet(
    setting: Setting,
    settings: AppSettings,
    onUpdate: ((AppSettings) -> AppSettings) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val now = remember { System.currentTimeMillis() }
    val labelContext = remember(context, now) { LabelContext(context, now) }

    AppModalSheet(
        title = stringResource(setting.title),
        onDismissRequest = onDismiss
    ) {
        if (setting.explanationBlocks.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(AppSpacing.RowGap)) {
                setting.explanationBlocks.forEachIndexed { index, block ->
                    when (block) {
                        is ExplanationBlock.Collapsible -> CollapsibleRow(
                            block = block,
                            position = segmentedRowPosition(index, setting.explanationBlocks.size)
                        )
                    }
                }
            }
        }

        when (setting) {
            is Setting.ChoiceSetting<*> -> {
                @Suppress("UNCHECKED_CAST")
                val choiceSetting = setting as Setting.ChoiceSetting<Any>
                val currentOption = choiceSetting.getValue(settings)

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp)
                        .selectableGroup(),
                    verticalArrangement = Arrangement.spacedBy(AppSpacing.RowGap)
                ) {
                    choiceSetting.options.forEachIndexed { index, option ->
                        val isSelected = option == currentOption
                        val optionLabel = choiceSetting.label(option, labelContext)
                        val position = segmentedRowPosition(index, choiceSetting.options.size)
                        val formulaDetails = when (option) {
                            OneRepMaxFormula.EPLEY -> stringResource(R.string.formula_epley_details)
                            OneRepMaxFormula.BRZYCKI -> stringResource(R.string.formula_brzycki_details)
                            OneRepMaxFormula.LANDER -> stringResource(R.string.formula_lander_details)
                            else -> null
                        }

                        SegmentedRowSurface(
                            position = position,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(segmentedRowShape(position))
                                .selectable(
                                    selected = isSelected,
                                    role = Role.RadioButton,
                                    onClick = { onUpdate { choiceSetting.transform(it, option) } }
                                )
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                RadioButton(
                                    selected = isSelected,
                                    onClick = null
                                )
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = optionLabel,
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    if (formulaDetails != null) {
                                        Text(
                                            text = formulaDetails,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
            is Setting.IntSliderSetting -> {
                val currentValue = setting.getValue(settings)
                val range = setting.range
                val haptic = LocalHapticFeedback.current
                
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = setting.label(currentValue, labelContext),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(bottom = 16.dp)
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        FilledIconButton(
                            onClick = {
                                val newVal = (currentValue - 1).coerceAtLeast(range.first)
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onUpdate { setting.transform(it, newVal) }
                            },
                            enabled = currentValue > range.first,
                            colors = IconButtonDefaults.filledIconButtonColors(
                                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        ) {
                            Icon(Icons.Default.Remove, contentDescription = stringResource(R.string.common_decrease))
                        }

                        Spacer(modifier = Modifier.width(16.dp))

                        Box(modifier = Modifier.weight(1f)) {
                            AppSlider(
                                value = currentValue.toFloat(),
                                onValueChange = { newVal ->
                                    val rounded = newVal.roundToInt()
                                    if (rounded != currentValue) {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onUpdate { setting.transform(it, rounded) }
                                    }
                                },
                                valueRange = range.first.toFloat()..range.last.toFloat(),
                                steps = setting.steps
                            )
                        }

                        Spacer(modifier = Modifier.width(16.dp))

                        FilledIconButton(
                            onClick = {
                                val newVal = (currentValue + 1).coerceAtMost(range.last)
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onUpdate { setting.transform(it, newVal) }
                            },
                            enabled = currentValue < range.last,
                            colors = IconButtonDefaults.filledIconButtonColors(
                                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        ) {
                            Icon(Icons.Default.Add, contentDescription = stringResource(R.string.common_increase))
                        }
                    }
                }
            }
            else -> {}
        }
    }
}

@Composable
private fun CollapsibleRow(block: ExplanationBlock.Collapsible, position: SegmentedRowPosition) {
    var expanded by remember { mutableStateOf(block.initiallyExpanded) }

    SegmentedRowSurface(position = position, modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.animateContentSize(animationSpec = AppMotion.mediumSpec())) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expanded = !expanded }
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(block.title),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Icon(
                    imageVector = if (expanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                    contentDescription = stringResource(
                        if (expanded) R.string.explain_collapse else R.string.explain_expand
                    ),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (expanded) {
                Text(
                    text = stringResource(block.body),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 16.dp)
                )
            }
        }
    }
}
