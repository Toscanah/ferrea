package com.ferrea.core.ui.components.form

import com.ferrea.core.ui.utils.DecimalSeparatorTransformation
import androidx.compose.foundation.shape.CircleShape
import com.ferrea.core.designsystem.AppAlpha
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import com.ferrea.core.ui.components.RepeatingIconButton
import com.ferrea.core.validation.InputValidation
import com.ferrea.core.validation.parseDecimalInput
import com.ferrea.domain.model.StepScale
import com.ferrea.domain.progression.EngineDefaults
import com.ferrea.domain.progression.WorkoutMathEngine
import androidx.compose.ui.res.stringResource
import com.ferrea.R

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
    val haptic = LocalHapticFeedback.current
    // Long values such as "121.25" do not fit the field at the full size.
    val valueStyle = when {
        value.length <= 5 -> MaterialTheme.typography.headlineMedium
        value.length == 6 -> MaterialTheme.typography.titleLarge
        else -> MaterialTheme.typography.titleMedium
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .padding(vertical = 12.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontWeight = FontWeight.Bold
        )

        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            RepeatingIconButton(
                enabled = decreaseEnabled,
                containerColor = Color.Transparent,
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onDecrease()
                },
                shape = CircleShape
            ) {
                Icon(
                    Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                    contentDescription = stringResource(R.string.common_decrease),
                    modifier = Modifier.padding(8.dp)
                )
            }

            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.Center
            ) {
                BasicTextField(
                    value = value,
                    onValueChange = onValueChange,
                    singleLine = true,
                    visualTransformation = DecimalSeparatorTransformation,
                    decorationBox = { innerTextField ->
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            if (value.isEmpty()) {
                                Text(
                                    text = placeholderText,
                                    style = valueStyle.copy(
                                        textAlign = TextAlign.Center,
                                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = AppAlpha.Disabled),
                                        fontWeight = FontWeight.Bold
                                    )
                                )
                            }
                            innerTextField()
                        }
                    },
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Decimal,
                        imeAction = ImeAction.Next
                    ),
                    textStyle = valueStyle.copy(
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.Bold
                    )
                )
            }

            RepeatingIconButton(
                containerColor = Color.Transparent,
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onIncrease()
                },
                shape = CircleShape
            ) {
                Icon(
                    Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = stringResource(R.string.common_increase),
                    modifier = Modifier.padding(8.dp)
                )
            }
        }
    }
}

private fun adjustValue(currentValue: String, amount: Float): String {
    val current = parseDecimalInput(currentValue) ?: 0f
    val next = current + amount
    if (next <= 0f) return ""
    return WorkoutMathEngine.formatWeightInput(next)
}

@Composable
fun RepsPickerRow(
    reps: String,
    onRepsChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    BasePickerRow(
        label = stringResource(R.string.stepper_reps),
        value = reps,
        onValueChange = { newValue ->
            if (newValue.isEmpty()) onRepsChange("")
            else InputValidation.validateRepsInput(newValue)?.let { onRepsChange(it) }
        },
        onDecrease = {
            onRepsChange(adjustValue(reps, -1f))
        },
        onIncrease = {
            onRepsChange(adjustValue(reps, 1f))
        },
        decreaseEnabled = reps.isNotEmpty(),
        modifier = modifier,
        placeholderText = "0"
    )
}

/** The time of a hold, in seconds, stepping by [EngineDefaults.TIMED_STEP_SECONDS]. */
@Composable
fun DurationPickerRow(
    seconds: String,
    onSecondsChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val step = EngineDefaults.TIMED_STEP_SECONDS.toFloat()
    BasePickerRow(
        label = stringResource(R.string.stepper_seconds),
        value = seconds,
        onValueChange = { newValue ->
            if (newValue.isEmpty()) onSecondsChange("")
            else InputValidation.validateSecondsInput(newValue)?.let { onSecondsChange(it) }
        },
        onDecrease = { onSecondsChange(adjustValue(seconds, -step)) },
        onIncrease = { onSecondsChange(adjustValue(seconds, step)) },
        decreaseEnabled = seconds.isNotEmpty(),
        modifier = modifier,
        placeholderText = "0"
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
    BasePickerRow(
        label = stringResource(R.string.stepper_weight, unitLabel.uppercase()),
        value = weight,
        onValueChange = { newValue ->
            if (newValue.isEmpty()) onWeightChange("")
            else InputValidation.validateWeightInput(newValue)?.let { onWeightChange(it) }
        },
        onDecrease = {
            val current = parseDecimalInput(weight) ?: 0f
            if (current <= 0f) {
                onWeightChange("")
            } else {
                val prev = stepScale.previous(current)
                if (prev == current) {
                    onWeightChange("")
                } else {
                    onWeightChange(WorkoutMathEngine.formatWeightInput(prev))
                }
            }
        },
        onIncrease = {
            val current = parseDecimalInput(weight) ?: 0f
            val next = if (current <= 0f) stepScale.base else stepScale.next(current)
            onWeightChange(WorkoutMathEngine.formatWeightInput(next))
        },
        decreaseEnabled = weight.isNotEmpty(),
        modifier = modifier,
        placeholderText = "0"
    )
}
