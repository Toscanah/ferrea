package com.ferrea.feature.logging.components.form

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.ferrea.core.ui.components.form.BasePickerRow as SharedBasePickerRow
import com.ferrea.core.ui.components.form.RepsPickerRow as SharedRepsPickerRow
import com.ferrea.core.ui.components.form.WeightPickerRow as SharedWeightPickerRow
import com.ferrea.domain.model.StepScale

@Composable
fun BasePickerRow(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    onDecrease: () -> Unit,
    onIncrease: () -> Unit,
    decreaseEnabled: Boolean,
    modifier: Modifier = Modifier,
    placeholderText: String
) {
    SharedBasePickerRow(
        label = label,
        value = value,
        onValueChange = onValueChange,
        onDecrease = onDecrease,
        onIncrease = onIncrease,
        decreaseEnabled = decreaseEnabled,
        modifier = modifier,
        placeholderText = placeholderText
    )
}

@Composable
fun RepsPickerRow(
    reps: String,
    onRepsChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    SharedRepsPickerRow(
        reps = reps,
        onRepsChange = onRepsChange,
        modifier = modifier
    )
}

@Composable
fun WeightPickerRow(
    weight: String,
    onWeightChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    stepScale: StepScale = StepScale.uniform(2.5f),
    unitLabel: String = "kg"
) {
    SharedWeightPickerRow(
        weight = weight,
        onWeightChange = onWeightChange,
        modifier = modifier,
        stepScale = stepScale,
        unitLabel = unitLabel
    )
}
