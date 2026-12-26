package com.ferrea.feature.settings.model

import android.content.Context
import androidx.annotation.StringRes
import com.ferrea.core.locale.AppLanguage
import com.ferrea.data.local.datastore.AppSettings

enum class SettingId {
    LANGUAGE,
    THEME,
    THEME_COLORS,
    UNITS,
    DATE_FORMAT,
    TIME_FORMAT,
    ACTIVE_SESSION_NOTIFICATION,
    ONE_RM_FORMULA,
    PLATEAU_THRESHOLD,
    MATRIX_SPREAD,
    BACK_OFF_LEVEL,
    GRAPH_DEPTH,
    SUGGESTED_LIMIT,
    RESET_ADVANCED
}

sealed interface ExplanationBlock {
    @get:StringRes val title: Int
    @get:StringRes val body: Int

    data class Collapsible(
        override val title: Int,
        override val body: Int,
        val initiallyExpanded: Boolean = false,
    ) : ExplanationBlock
}

class LabelContext(val context: Context, val now: Long)

sealed interface Setting {
    val id: SettingId
    @get:StringRes val title: Int
    @get:StringRes val description: Int?
    val explanationBlocks: List<ExplanationBlock>

    data class ToggleSetting(
        override val id: SettingId,
        override val title: Int,
        override val description: Int? = null,
        override val explanationBlocks: List<ExplanationBlock> = emptyList(),
        val getValue: (AppSettings) -> Boolean,
        val transform: (AppSettings, Boolean) -> AppSettings
    ) : Setting

    data class ChoiceSetting<T>(
        override val id: SettingId,
        override val title: Int,
        override val description: Int? = null,
        override val explanationBlocks: List<ExplanationBlock> = emptyList(),
        val options: List<T>,
        val label: (T, LabelContext) -> String,
        val getValue: (AppSettings) -> T,
        val transform: (AppSettings, T) -> AppSettings
    ) : Setting

    data class IntSliderSetting(
        override val id: SettingId,
        override val title: Int,
        override val description: Int? = null,
        override val explanationBlocks: List<ExplanationBlock> = emptyList(),
        val range: IntRange,
        val label: (Int, LabelContext) -> String,
        val getValue: (AppSettings) -> Int,
        val transform: (AppSettings, Int) -> AppSettings
    ) : Setting {
        val steps: Int = (range.last - range.first) - 1
    }

    data class ActionSetting(
        override val id: SettingId,
        override val title: Int,
        override val description: Int? = null,
        override val explanationBlocks: List<ExplanationBlock> = emptyList(),
        val label: (AppSettings, LabelContext) -> String
    ) : Setting

    /** The one choice that is not part of AppSettings: AppCompat and Android store the language. */
    data class LanguageSetting(
        override val id: SettingId,
        override val title: Int,
        override val description: Int? = null,
        override val explanationBlocks: List<ExplanationBlock> = emptyList(),
        val options: List<AppLanguage>,
        val label: (AppLanguage, LabelContext) -> String
    ) : Setting
}

data class SettingsSection(
    @get:StringRes val title: Int,
    val settings: List<Setting>
)
