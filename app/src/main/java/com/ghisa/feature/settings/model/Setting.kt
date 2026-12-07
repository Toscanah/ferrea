package com.ghisa.feature.settings.model

import android.content.Context
import com.ghisa.data.local.datastore.AppSettings

enum class SettingId {
    THEME,
    THEME_COLORS,
    UNITS,
    DATE_FORMAT,
    TIME_FORMAT,
    ACTIVE_SESSION_NOTIFICATION,
    ONE_RM_FORMULA,
    PLATEAU_THRESHOLD,
    MATRIX_SPREAD,
    GRAPH_DEPTH,
    SUGGESTED_LIMIT,
    RESET_ADVANCED
}

sealed interface ExplanationBlock {
    val title: String
    val body: String

    data class Collapsible(
        override val title: String,
        override val body: String,
        val initiallyExpanded: Boolean = false,
    ) : ExplanationBlock
}

class LabelContext(val context: Context, val now: Long)

sealed interface Setting {
    val id: SettingId
    val title: String
    val description: String?
    val explanationBlocks: List<ExplanationBlock>

    data class ToggleSetting(
        override val id: SettingId,
        override val title: String,
        override val description: String? = null,
        override val explanationBlocks: List<ExplanationBlock> = emptyList(),
        val getValue: (AppSettings) -> Boolean,
        val transform: (AppSettings, Boolean) -> AppSettings
    ) : Setting

    data class ChoiceSetting<T>(
        override val id: SettingId,
        override val title: String,
        override val description: String? = null,
        override val explanationBlocks: List<ExplanationBlock> = emptyList(),
        val options: List<T>,
        val label: (T, LabelContext) -> String,
        val getValue: (AppSettings) -> T,
        val transform: (AppSettings, T) -> AppSettings
    ) : Setting

    data class IntSliderSetting(
        override val id: SettingId,
        override val title: String,
        override val description: String? = null,
        override val explanationBlocks: List<ExplanationBlock> = emptyList(),
        val range: IntRange,
        val label: (Int) -> String,
        val getValue: (AppSettings) -> Int,
        val transform: (AppSettings, Int) -> AppSettings
    ) : Setting {
        val steps: Int = (range.last - range.first) - 1
    }

    data class ActionSetting(
        override val id: SettingId,
        override val title: String,
        override val description: String? = null,
        override val explanationBlocks: List<ExplanationBlock> = emptyList(),
        val label: (AppSettings) -> String
    ) : Setting
}

data class SettingsSection(
    val title: String,
    val settings: List<Setting>
)
