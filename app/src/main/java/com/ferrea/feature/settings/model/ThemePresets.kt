package com.ferrea.feature.settings.model

import androidx.annotation.StringRes
import com.ferrea.R
import com.ferrea.data.local.datastore.NEUTRAL_THEME_SEED

data class ThemePreset(
    val color: Long,
    @get:StringRes val name: Int
)

// Six presets plus the custom swatch fill one row on a phone; Pink made room for Neutral.
val THEME_PRESETS = listOf(
    ThemePreset(NEUTRAL_THEME_SEED, R.string.color_neutral),
    ThemePreset(0xFF2196F3, R.string.color_blue),
    ThemePreset(0xFF4CAF50, R.string.color_green),
    ThemePreset(0xFF9C27B0, R.string.color_purple),
    ThemePreset(0xFFFF9800, R.string.color_orange),
    ThemePreset(0xFFF44336, R.string.color_red),
)

/** The preset's name, or "Custom" for a color made with the picker. */
@StringRes
fun themeColorName(seedColor: Long): Int =
    THEME_PRESETS.firstOrNull { it.color == seedColor }?.name ?: R.string.theme_colors_custom
