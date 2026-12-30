package com.ferrea.feature.settings.components

import com.ferrea.core.ui.components.AppSlider
import com.ferrea.core.ui.utils.AppMotion
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.SliderDefaults
import androidx.compose.runtime.LaunchedEffect
import android.os.Build
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.material3.ripple
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.ferrea.core.ui.components.sheets.AppModalSheet
import com.ferrea.data.local.datastore.AppSettings
import com.ferrea.core.designsystem.AppSizes
import com.ferrea.feature.settings.model.THEME_PRESETS
import androidx.compose.ui.res.stringResource
import com.ferrea.R

private fun colorToHsv(color: Color): FloatArray {
    val hsv = FloatArray(3)
    android.graphics.Color.colorToHSV(color.toArgb(), hsv)
    return hsv
}

private fun hsvToColor(hue: Float, saturation: Float, value: Float): Color {
    val hsv = floatArrayOf(
        hue.coerceIn(0f, 360f),
        saturation.coerceIn(0f, 1f),
        value.coerceIn(0f, 1f)
    )
    return Color(android.graphics.Color.HSVToColor(hsv))
}

private val SwatchSize = 42.dp

/**
 * One color of the row. The swatches share the row's width, and the whole cell takes the touch, so
 * the target is taller and wider than the circle; the ripple stays inside the circle.
 */
@Composable
private fun RowScope.ColorSwatch(
    name: String,
    interactionSource: MutableInteractionSource,
    touchModifier: Modifier,
    circleModifier: Modifier,
    icon: @Composable () -> Unit
) {
    Box(
        modifier = Modifier
            .weight(1f)
            .heightIn(min = AppSizes.MinTouchTarget)
            .then(touchModifier)
            .semantics { contentDescription = name },
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .widthIn(max = SwatchSize)
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(CircleShape)
                .then(circleModifier)
                .indication(interactionSource, ripple()),
            contentAlignment = Alignment.Center
        ) {
            icon()
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ThemeColorSheet(
    settings: AppSettings,
    onSettingsChange: (AppSettings) -> Unit,
    onDismissRequest: () -> Unit
) {
    val supportsDynamicColor = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val isPreset = remember(settings.themeSeedColor) {
        THEME_PRESETS.any { it.color == settings.themeSeedColor }
    }

    var isCustomPickerExpanded by rememberSaveable { mutableStateOf(!isPreset) }

    AppModalSheet(
        title = stringResource(R.string.settings_theme_colors),
        onDismissRequest = onDismissRequest
    ) {
        // The whole row toggles, not just the switch; the switch itself is only the visual state.
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(MaterialTheme.shapes.medium)
                .toggleable(
                    value = supportsDynamicColor && settings.useDynamicColors,
                    enabled = supportsDynamicColor,
                    role = Role.Switch,
                    onValueChange = { onSettingsChange(settings.copy(useDynamicColors = it)) }
                )
                .padding(vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.colors_dynamic),
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium
                )
                Text(
                    text = if (supportsDynamicColor) {
                        stringResource(R.string.colors_dynamic_desc)
                    } else {
                        stringResource(R.string.colors_dynamic_unavailable)
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Switch(
                checked = supportsDynamicColor && settings.useDynamicColors,
                enabled = supportsDynamicColor,
                onCheckedChange = null
            )
        }

        if (!supportsDynamicColor || !settings.useDynamicColors) {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Text(
                    text = stringResource(R.string.colors_accent),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    THEME_PRESETS.forEach { preset ->
                        val isSelected = settings.themeSeedColor == preset.color
                        val swatchColor = Color(preset.color)
                        val checkTint = if (swatchColor.luminance() > 0.5f) Color.Black else Color.White

                        val interactionSource = remember { MutableInteractionSource() }

                        ColorSwatch(
                            name = stringResource(preset.name),
                            interactionSource = interactionSource,
                            touchModifier = Modifier.selectable(
                                selected = isSelected,
                                interactionSource = interactionSource,
                                indication = null,
                                role = Role.RadioButton,
                                onClick = {
                                    onSettingsChange(settings.copy(themeSeedColor = preset.color))
                                }
                            ),
                            circleModifier = Modifier.background(swatchColor)
                        ) {
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = null,
                                    tint = checkTint
                                )
                            }
                        }
                    }

                    val isCustomSelected = !isPreset
                    val customColor = Color(settings.themeSeedColor)
                    val customIconTint = if (isCustomSelected && customColor.luminance() > 0.5f) Color.Black else Color.White

                    val customInteractionSource = remember { MutableInteractionSource() }

                    ColorSwatch(
                        name = stringResource(R.string.colors_custom_picker),
                        interactionSource = customInteractionSource,
                        touchModifier = Modifier
                            .clickable(
                                interactionSource = customInteractionSource,
                                indication = null,
                                role = Role.Button
                            ) {
                                isCustomPickerExpanded = !isCustomPickerExpanded
                            }
                            .semantics { selected = isCustomSelected },
                        circleModifier = Modifier
                            .background(if (isCustomSelected) customColor else MaterialTheme.colorScheme.surfaceContainerHigh)
                            .border(
                                width = 1.dp,
                                color = if (isCustomSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                shape = CircleShape
                            )
                    ) {
                        Icon(
                            imageVector = if (isCustomSelected) Icons.Default.Check else Icons.Default.Palette,
                            contentDescription = null,
                            tint = if (isCustomSelected) customIconTint else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                AnimatedVisibility(
                    visible = isCustomPickerExpanded,
                    enter = AppMotion.ExpandVerticallyEnter,
                    exit = AppMotion.ShrinkVerticallyExit
                ) {
                    val currentSeedColor = Color(settings.themeSeedColor)

                    var hue by remember { mutableFloatStateOf(colorToHsv(currentSeedColor)[0]) }
                    var saturation by remember { mutableFloatStateOf(colorToHsv(currentSeedColor)[1]) }
                    var brightness by remember { mutableFloatStateOf(colorToHsv(currentSeedColor)[2]) }

                    LaunchedEffect(settings.themeSeedColor) {
                        val sliderColor = hsvToColor(hue, saturation, brightness)
                        if (currentSeedColor.toArgb() != sliderColor.toArgb()) {
                            val hsv = colorToHsv(currentSeedColor)
                            hue = hsv[0]
                            saturation = hsv[1]
                            brightness = hsv[2]
                        }
                    }

                    fun applyHsvChange(h: Float, s: Float, v: Float) {
                        val newColor = hsvToColor(h, s, v)
                        val colorLong = newColor.toArgb().toLong() and 0xFFFFFFFFL
                        onSettingsChange(settings.copy(themeSeedColor = colorLong))
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = stringResource(R.string.colors_custom_picker),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(currentSeedColor)
                                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape)
                            )
                        }

                        Column {
                            Text(
                                stringResource(R.string.colors_hue),
                                style = MaterialTheme.typography.labelMedium,
                                modifier = Modifier.padding(bottom = 8.dp)
                            )
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxWidth()) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp)
                                        .height(12.dp)
                                        .clip(CircleShape)
                                        .background(
                                            Brush.horizontalGradient(
                                                listOf(
                                                    Color.Red,
                                                    Color.Yellow,
                                                    Color.Green,
                                                    Color.Cyan,
                                                    Color.Blue,
                                                    Color.Magenta,
                                                    Color.Red
                                                )
                                            )
                                        )
                                )
                                AppSlider(
                                    value = hue,
                                    onValueChange = {
                                        hue = it
                                        applyHsvChange(hue, saturation, brightness)
                                    },
                                    valueRange = 0f..360f,
                                    colors = SliderDefaults.colors(
                                        activeTrackColor = Color.Transparent,
                                        inactiveTrackColor = Color.Transparent
                                    ),
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }

                        Column {
                            Text(
                                stringResource(R.string.colors_saturation),
                                style = MaterialTheme.typography.labelMedium,
                                modifier = Modifier.padding(bottom = 8.dp)
                            )
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxWidth()) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp)
                                        .height(12.dp)
                                        .clip(CircleShape)
                                        .background(
                                            Brush.horizontalGradient(
                                                listOf(
                                                    hsvToColor(hue, 0f, brightness),
                                                    hsvToColor(hue, 1f, brightness)
                                                )
                                            )
                                        )
                                )
                                AppSlider(
                                    value = saturation,
                                    onValueChange = {
                                        saturation = it
                                        applyHsvChange(hue, saturation, brightness)
                                    },
                                    valueRange = 0f..1f,
                                    colors = SliderDefaults.colors(
                                        activeTrackColor = Color.Transparent,
                                        inactiveTrackColor = Color.Transparent
                                    ),
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }

                        Column {
                            Text(
                                stringResource(R.string.colors_brightness),
                                style = MaterialTheme.typography.labelMedium,
                                modifier = Modifier.padding(bottom = 8.dp)
                            )
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxWidth()) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp)
                                        .height(12.dp)
                                        .clip(CircleShape)
                                        .background(
                                            Brush.horizontalGradient(
                                                listOf(
                                                    Color.Black,
                                                    hsvToColor(hue, saturation, 1f)
                                                )
                                            )
                                        )
                                )
                                AppSlider(
                                    value = brightness,
                                    onValueChange = {
                                        brightness = it
                                        applyHsvChange(hue, saturation, brightness)
                                    },
                                    valueRange = 0f..1f,
                                    colors = SliderDefaults.colors(
                                        activeTrackColor = Color.Transparent,
                                        inactiveTrackColor = Color.Transparent
                                    ),
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
