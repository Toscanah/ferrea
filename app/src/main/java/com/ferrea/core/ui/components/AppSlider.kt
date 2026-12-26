package com.ferrea.core.ui.components

import androidx.compose.material3.Slider
import androidx.compose.material3.SliderColors
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.rememberSliderState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier

/**
 * A slider driven by the caller's [value], as the old `Slider(value, onValueChange)` was. The current
 * `Slider` works on a `SliderState` that keeps its own value, so this follows the caller's value when
 * it changes from somewhere else (a reset, say) and reports every change back. Every slider in the app
 * goes through here, so the library's slider API is used in this one place.
 *
 * [valueRange] and [steps] are read once, when the slider first appears.
 */
@Composable
fun AppSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    steps: Int = 0,
    onValueChangeFinished: (() -> Unit)? = null,
    colors: SliderColors = SliderDefaults.colors()
) {
    val state = rememberSliderState(value = value, steps = steps, trackRange = valueRange)
    LaunchedEffect(value) {
        if (state.value != value) state.value = value
    }
    Slider(
        state = state,
        onValueChange = {
            state.value = it
            onValueChange(it)
        },
        modifier = modifier,
        enabled = enabled,
        onValueChangeFinished = onValueChangeFinished,
        colors = colors
    )
}
