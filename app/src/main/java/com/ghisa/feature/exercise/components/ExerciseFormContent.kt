package com.ghisa.feature.exercise.components

import com.ghisa.core.designsystem.AppTextSizes
import com.ghisa.core.designsystem.AppSizes
import com.ghisa.core.ui.components.AppSegmentedControl
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import com.ghisa.core.ui.components.getEquipmentIcon
import com.ghisa.core.designsystem.AppAlpha
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.LocalTextStyle
import androidx.compose.ui.unit.sp
import com.ghisa.domain.model.DEFAULT_DURATION_CEILING_SECONDS
import com.ghisa.domain.model.ProgressionMode
import com.ghisa.domain.model.displayLabel
import com.ghisa.domain.progression.EngineDefaults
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
import com.ghisa.core.ui.components.sheets.AppModalSheet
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
import com.ghisa.domain.model.Category
import com.ghisa.domain.model.Equipment
import com.ghisa.feature.exercise.ExerciseFormState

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
                        ProgressionMode.WEIGHT_REPS -> "Weight & reps"
                        ProgressionMode.REPS_ONLY -> "Reps only"
                        ProgressionMode.TIMED -> "Timed"
                    }
                }
            )

            if (form.hasExistingSets) {
                Text(
                    "Switching mode doesn't change logged sets.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(start = 12.dp, top = 8.dp)
                )
            }

            val explanation = if (form.isTimed) {
                "For holds such as a plank. Your next target is last session's best time plus ${EngineDefaults.TIMED_STEP_SECONDS} seconds."
            } else if (form.isRepsOnly) {
                "For exercises without weight. Your next target will automatically be last session's best reps + 1."
            } else {
                "For standard weighted exercises. Your next target weight is calculated based on cleared sets. Log dumbbells per hand or as a total, and keep it the same."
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
            label = { Text("Exercise name") },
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
            "Category",
            Category.entries.map { it to it.label() },
            form.category,
            actions.onCategoryChange
        )

        BottomSheetSelector(
            "Equipment",
            Equipment.entries.map { it to it.label() },
            form.equipment,
            actions.onEquipmentChange,
            iconFor = ::getEquipmentIcon
        )

        OutlinedTextField(
            value = form.plannedSets,
            onValueChange = actions.onPlannedSetsChange,
            label = { Text("Planned sets (optional)") },
            isError = form.plannedSetsError != null,
            supportingText = {
                Text(
                    text = form.plannedSetsError
                        ?: "Shown as a reminder while you log. It never changes your targets.",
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
                label = { Text("Time ceiling (seconds)") },
                isError = form.durationCeilingError != null,
                supportingText = {
                    Text(
                        form.durationCeilingError
                            ?: "Target stops increasing at this time (default $DEFAULT_DURATION_CEILING_SECONDS seconds)"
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
                label = { Text("Rep ceiling") },
                isError = form.repsCeilingError != null,
                supportingText = {
                    Text(
                        form.repsCeilingError
                            ?: "Target stops increasing at this value (default 20)"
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
                label = { Text("Target reps") },
                isError = form.targetRepsError != null,
                supportingText = {
                    Text(
                        form.targetRepsError
                            ?: "Low targets add weight more often. High targets build reps first."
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
