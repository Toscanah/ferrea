package com.ferrea.feature.exercise.components

import com.ferrea.core.designsystem.AppTextSizes
import com.ferrea.core.designsystem.AppSizes
import com.ferrea.core.ui.components.AppSegmentedControl
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import com.ferrea.core.ui.components.getEquipmentIcon
import com.ferrea.core.designsystem.AppAlpha
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.LocalTextStyle
import androidx.compose.ui.unit.sp
import com.ferrea.domain.model.DEFAULT_DURATION_CEILING_SECONDS
import com.ferrea.domain.model.ProgressionMode
import com.ferrea.domain.model.displayLabel
import com.ferrea.domain.progression.EngineDefaults
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.UnfoldMore
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import com.ferrea.core.ui.components.sheets.AppModalSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.ferrea.domain.model.Category
import com.ferrea.domain.model.Equipment
import com.ferrea.feature.exercise.ExerciseFormState
import androidx.compose.ui.res.stringResource
import com.ferrea.R
import com.ferrea.core.locale.appString

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun <T> BottomSheetSelector(
    label: String,
    values: List<Pair<T, String>>,
    selected: T,
    onSelected: (T) -> Unit,
    modifier: Modifier = Modifier,
    iconFor: ((T) -> ImageVector)? = null,
) {
    var showBottomSheet by rememberSaveable { mutableStateOf(false) }
    val selectedText = values.find { it.first == selected }?.second.orEmpty()
    val interactionSource = remember { MutableInteractionSource() }
    val focusManager = LocalFocusManager.current
    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(interactionSource) {
        interactionSource.interactions.collect {
            if (it is PressInteraction.Release) {
                showBottomSheet = true
            }
        }
    }

    LaunchedEffect(showBottomSheet) {
        if (showBottomSheet) {
            focusRequester.requestFocus()
        } else {
            focusManager.clearFocus()
        }
    }

    OutlinedTextField(
        value = selectedText,
        onValueChange = {},
        readOnly = true,
        label = { Text(label) },
        leadingIcon = iconFor?.let { { Icon(it(selected), contentDescription = null) } },
        trailingIcon = { Icon(Icons.Default.UnfoldMore, contentDescription = null) },
        interactionSource = interactionSource,
        modifier = modifier
            .fillMaxWidth()
            .focusRequester(focusRequester),
    )

    if (showBottomSheet) {
        AppModalSheet(
            title = label,
            onDismissRequest = {
                showBottomSheet = false
            }
        ) {
            values.forEach { (value, text) ->
                ListItem(
                    colors = ListItemDefaults.colors(
                        containerColor = Color.Transparent,
                    ),
                    content = { Text(text) },
                    leadingContent = iconFor?.let {
                        {
                            Icon(
                                it(value),
                                contentDescription = null
                            )
                        }
                    },
                    trailingContent = if (value == selected) {
                        {
                            Icon(
                                Icons.Default.Check,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                            )
                        }
                    } else null,
                    modifier = Modifier
                        .clip(MaterialTheme.shapes.medium)
                        .clickable {
                            onSelected(value)
                            showBottomSheet = false
                        },
                )
            }
        }
    }
}

private fun Category.label(): String = name.lowercase().replaceFirstChar { it.uppercase() }

/** Everything the exercise form can ask its screen to do. */
class ExerciseFormActions(
    val onModeChange: (ProgressionMode) -> Unit,
    val onNameChange: (String) -> Unit,
    val onCategoryChange: (Category) -> Unit,
    val onEquipmentChange: (Equipment) -> Unit,
    val onPlannedSetsChange: (String) -> Unit,
    val onRepsCeilingChange: (String) -> Unit,
    val onDurationCeilingChange: (String) -> Unit,
    val onTargetRepsChange: (String) -> Unit,
    val onWeightStepChange: (String) -> Unit,
    val onAddTier: () -> Unit,
    val onRemoveTier: (Int) -> Unit,
    val onTierFromChange: (Int, String) -> Unit,
    val onTierStepChange: (Int, String) -> Unit,
)

@Composable
fun ExerciseFormContent(
    form: ExerciseFormState,
    unitLabel: String,
    actions: ExerciseFormActions,
    modifier: Modifier = Modifier
) {
    val focusManager = LocalFocusManager.current

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Column {
            AppSegmentedControl(
                options = listOf(ProgressionMode.WEIGHT_REPS, ProgressionMode.REPS_ONLY, ProgressionMode.TIMED),
                selected = form.mode,
                onSelected = {
                    focusManager.clearFocus()
                    actions.onModeChange(it)
                },
                labelFor = {
                    when (it) {
                        ProgressionMode.WEIGHT_REPS -> appString(R.string.mode_weight_reps)
                        ProgressionMode.REPS_ONLY -> appString(R.string.mode_reps_only)
                        ProgressionMode.TIMED -> appString(R.string.mode_timed)
                    }
                }
            )

            if (form.hasExistingSets) {
                Text(
                    stringResource(R.string.mode_switch_note),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(start = 12.dp, top = 8.dp)
                )
            }

            val explanation = if (form.isTimed) {
                stringResource(R.string.mode_timed_help, EngineDefaults.TIMED_STEP_SECONDS)
            } else if (form.isRepsOnly) {
                stringResource(R.string.mode_reps_help)
            } else {
                stringResource(R.string.mode_weight_help)
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Outlined.Info,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(AppSizes.IconMedium)
                )
                Spacer(Modifier.width(12.dp))
                Text(
                    text = explanation,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        OutlinedTextField(
            value = form.name,
            onValueChange = actions.onNameChange,
            label = { Text(stringResource(R.string.exercise_name)) },
            isError = form.nameError != null,
            supportingText = form.nameError?.let { error ->
                { Text(text = error) }
            },
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Text,
                imeAction = ImeAction.Done
            ),
            keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )

        BottomSheetSelector(
            stringResource(R.string.exercise_category),
            Category.entries.map { it to it.label() },
            form.category,
            actions.onCategoryChange
        )

        BottomSheetSelector(
            stringResource(R.string.exercise_equipment),
            Equipment.entries.map { it to it.label() },
            form.equipment,
            actions.onEquipmentChange,
            iconFor = ::getEquipmentIcon
        )

        OutlinedTextField(
            value = form.plannedSets,
            onValueChange = actions.onPlannedSetsChange,
            label = { Text(stringResource(R.string.exercise_planned_sets)) },
            isError = form.plannedSetsError != null,
            supportingText = {
                Text(
                    text = form.plannedSetsError
                        ?: stringResource(R.string.exercise_planned_help),
                    color = if (form.plannedSetsError != null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant.copy(
                        alpha = AppAlpha.Strong
                    )
                )
            },
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Number,
                imeAction = ImeAction.Next
            ),
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )

        if (form.isTimed) {
            OutlinedTextField(
                value = form.durationCeiling,
                onValueChange = actions.onDurationCeilingChange,
                label = { Text(stringResource(R.string.exercise_time_ceiling)) },
                isError = form.durationCeilingError != null,
                supportingText = {
                    Text(
                        form.durationCeilingError
                            ?: stringResource(R.string.exercise_time_ceiling_help, DEFAULT_DURATION_CEILING_SECONDS)
                    )
                },
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Number,
                    imeAction = ImeAction.Done
                ),
                keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        } else if (form.isRepsOnly) {
            OutlinedTextField(
                value = form.repsCeiling,
                onValueChange = actions.onRepsCeilingChange,
                label = { Text(stringResource(R.string.exercise_rep_ceiling)) },
                isError = form.repsCeilingError != null,
                supportingText = {
                    Text(
                        form.repsCeilingError
                            ?: stringResource(R.string.exercise_rep_ceiling_help)
                    )
                },
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Number,
                    imeAction = ImeAction.Done
                ),
                keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        } else {
            OutlinedTextField(
                value = form.targetReps,
                onValueChange = actions.onTargetRepsChange,
                label = { Text(stringResource(R.string.exercise_target_reps)) },
                isError = form.targetRepsError != null,
                supportingText = {
                    Text(
                        form.targetRepsError
                            ?: stringResource(R.string.exercise_target_help)
                    )
                },
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Number,
                    imeAction = ImeAction.Done
                ),
                keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            StepTiersEditor(
                weightStep = form.weightStep,
                weightStepError = form.weightStepError,
                onWeightStepChange = actions.onWeightStepChange,
                tiers = form.tiers,
                onAddTier = actions.onAddTier,
                onRemoveTier = actions.onRemoveTier,
                onTierFromChange = actions.onTierFromChange,
                onTierStepChange = actions.onTierStepChange,
                unitLabel = unitLabel
            )
        }
    }
}

private fun Equipment.label(): String =
    displayLabel()
