package com.ferrea.feature.exercise.components

import com.ferrea.core.designsystem.AppSizes
import com.ferrea.core.ui.utils.DecimalSeparatorTransformation
import com.ferrea.core.designsystem.AppAlpha
import com.ferrea.core.ui.components.IconBubble
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import com.ferrea.core.ui.components.sheets.AppModalSheet
import com.ferrea.core.validation.parseDecimalInput
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.ferrea.domain.model.StepTier
import com.ferrea.domain.progression.WorkoutMathEngine
import com.ferrea.feature.exercise.StepTierFormState
import androidx.compose.ui.res.stringResource
import com.ferrea.R
import com.ferrea.core.locale.appString

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StepTiersEditor(
    weightStep: String,
    weightStepError: String?,
    onWeightStepChange: (String) -> Unit,
    tiers: List<StepTierFormState>,
    onAddTier: () -> Unit,
    onRemoveTier: (Int) -> Unit,
    onTierFromChange: (Int, String) -> Unit,
    onTierStepChange: (Int, String) -> Unit,
    unitLabel: String
) {
    val focusManager = LocalFocusManager.current
    var showSheet by rememberSaveable { mutableStateOf(false) }

    val baseVal = parseDecimalInput(weightStep) ?: 0f
    val validTiers = tiers.mapNotNull {
        val f = parseDecimalInput(it.from) ?: return@mapNotNull null
        val s = parseDecimalInput(it.step) ?: return@mapNotNull null
        if (f > 0f && s > 0f) StepTier(f, s) else null
    }

    val summaryText = if (validTiers.isEmpty()) {
        val formattedBase = WorkoutMathEngine.formatWeight(baseVal)
        stringResource(R.string.tiers_standard_jump, "$formattedBase$unitLabel")
    } else {
        formatScalePreview(baseVal, validTiers, unitLabel)
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(24.dp)
    ) {
        OutlinedTextField(
            value = weightStep,
            onValueChange = onWeightStepChange,
            label = { Text(stringResource(R.string.tiers_base_step, unitLabel)) },
            isError = weightStepError != null,
            supportingText = weightStepError?.let { { Text(it) } },
            visualTransformation = DecimalSeparatorTransformation,
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Decimal,
                imeAction = ImeAction.Done
            ),
            keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )

        Surface(
            onClick = { showSheet = true },
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.small,
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
        ) {
            ListItem(
                content = { Text(stringResource(R.string.tiers_open)) },
                supportingContent = { Text(summaryText) },
                leadingContent = {
                    IconBubble(
                        icon = Icons.Default.Tune,
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                },
                trailingContent = {
                    Icon(Icons.Default.ChevronRight, contentDescription = null)
                },
                colors = ListItemDefaults.colors(containerColor = Color.Transparent),
            )
        }
    }

    if (showSheet) {
        AppModalSheet(
            title = stringResource(R.string.tiers_title),
            onDismissRequest = { showSheet = false },
            actions = {
                Button(
                    onClick = {
                        focusManager.clearFocus()
                        showSheet = false
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(stringResource(R.string.common_done))
                }
            }
        ) {
            val exampleBase = if (unitLabel.lowercase() == "lb") "5" else "2"
            val exampleFrom = if (unitLabel.lowercase() == "lb") "50" else "20"
            val exampleStep = if (unitLabel.lowercase() == "lb") "10" else "5"

            Text(
                text = stringResource(R.string.tiers_help, "$exampleBase$unitLabel", "$exampleFrom$unitLabel", "$exampleStep$unitLabel"),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            val previewText = formatScalePreview(baseVal, validTiers, unitLabel)
            Surface(
                color = MaterialTheme.colorScheme.secondaryContainer,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = stringResource(R.string.tiers_preview),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = AppAlpha.Strong)
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = previewText,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }
            }

            tiers.forEachIndexed { index, tierForm ->
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = stringResource(R.string.tiers_change_number, index + 1),
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                            IconButton(
                                onClick = {
                                    focusManager.clearFocus()
                                    onRemoveTier(index)
                                },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Delete,
                                    contentDescription = stringResource(R.string.tiers_remove),
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(AppSizes.IconMedium)
                                )
                            }
                        }
                        
                        Spacer(Modifier.height(12.dp))
                        
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            OutlinedTextField(
                                value = tierForm.from,
                                onValueChange = { onTierFromChange(index, it) },
                                label = { Text(stringResource(R.string.tiers_from, unitLabel)) },
                                isError = tierForm.fromError != null,
                                supportingText = tierForm.fromError?.let { { Text(it) } },
                                visualTransformation = DecimalSeparatorTransformation,
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = KeyboardType.Decimal,
                                    imeAction = ImeAction.Next
                                ),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )

                            OutlinedTextField(
                                value = tierForm.step,
                                onValueChange = { onTierStepChange(index, it) },
                                label = { Text(stringResource(R.string.tiers_step, unitLabel)) },
                                isError = tierForm.stepError != null,
                                supportingText = tierForm.stepError?.let { { Text(it) } },
                                visualTransformation = DecimalSeparatorTransformation,
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = KeyboardType.Decimal,
                                    imeAction = ImeAction.Done
                                ),
                                keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            OutlinedButton(
                onClick = {
                    focusManager.clearFocus()
                    onAddTier()
                },
                modifier = Modifier.fillMaxWidth(),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(AppSizes.IconSmall))
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.tiers_add))
            }
        }
    }
}

private fun formatScalePreview(base: Float, tiers: List<StepTier>, unitLabel: String): String {
    val formattedBase = WorkoutMathEngine.formatWeight(base)
    if (tiers.isEmpty()) return "$formattedBase$unitLabel"

    val sorted = tiers.sortedBy { it.from }
    val sb = StringBuilder("$formattedBase$unitLabel")
    for ((from, step) in sorted) {
        val formattedFrom = WorkoutMathEngine.formatWeight(from)
        val formattedStep = WorkoutMathEngine.formatWeight(step)
        sb.append(appString(R.string.tiers_up_to, "$formattedFrom$unitLabel", "$formattedStep$unitLabel"))
    }
    return sb.toString()
}
