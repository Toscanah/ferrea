package com.ferrea.feature.settings.model

import androidx.annotation.StringRes
import com.ferrea.R
import com.ferrea.core.datetime.AppDateTimeFormatter
import com.ferrea.core.locale.AppLanguage
import com.ferrea.data.local.datastore.DateFormatOption
import com.ferrea.data.local.datastore.NEUTRAL_THEME_SEED
import com.ferrea.data.local.datastore.SettingsLimits
import com.ferrea.data.local.datastore.ThemeMode
import com.ferrea.data.local.datastore.TimeFormatOption
import com.ferrea.domain.progression.BackOffLevel
import com.ferrea.domain.progression.OneRepMaxFormula
import com.ferrea.domain.units.UnitSystem

private fun blocks(
    @StringRes what: Int,
    @StringRes why: Int? = null,
    @StringRes whenToChange: Int? = null,
) = buildList {
    add(ExplanationBlock.Collapsible(R.string.explain_what, what, initiallyExpanded = true))
    why?.let { add(ExplanationBlock.Collapsible(R.string.explain_why, it)) }
    whenToChange?.let { add(ExplanationBlock.Collapsible(R.string.explain_when, it)) }
}

val settingsCatalog: List<SettingsSection> = listOf(
    SettingsSection(
        title = R.string.settings_section_general,
        settings = listOf(
            Setting.LanguageSetting(
                id = SettingId.LANGUAGE,
                title = R.string.settings_language,
                options = AppLanguage.entries,
                label = { language, ctx ->
                    ctx.context.getString(
                        when (language) {
                            AppLanguage.SYSTEM -> R.string.option_system
                            AppLanguage.ENGLISH -> R.string.language_english
                            AppLanguage.ITALIAN -> R.string.language_italian
                        }
                    )
                }
            ),
            Setting.ChoiceSetting(
                id = SettingId.THEME,
                title = R.string.settings_theme,
                options = ThemeMode.entries,
                label = { mode, ctx ->
                    ctx.context.getString(
                        when (mode) {
                            ThemeMode.SYSTEM -> R.string.option_system
                            ThemeMode.LIGHT -> R.string.theme_light
                            ThemeMode.DARK -> R.string.theme_dark
                        }
                    )
                },
                getValue = { it.themeMode },
                transform = { s, v -> s.copy(themeMode = v) }
            ),
            Setting.ActionSetting(
                id = SettingId.THEME_COLORS,
                title = R.string.settings_theme_colors,
                description = R.string.settings_theme_colors_desc,
                label = { s, ctx ->
                    ctx.context.getString(
                        when {
                            s.useDynamicColors -> R.string.option_system
                            s.themeSeedColor == NEUTRAL_THEME_SEED -> R.string.color_neutral
                            else -> R.string.theme_colors_custom
                        }
                    )
                }
            ),
            Setting.ChoiceSetting(
                id = SettingId.UNITS,
                title = R.string.settings_weight_unit,
                options = UnitSystem.entries,
                label = { unit, ctx ->
                    ctx.context.getString(
                        if (unit == UnitSystem.METRIC) R.string.unit_option_kg else R.string.unit_option_lb
                    )
                },
                getValue = { it.unitSystem },
                transform = { s, v -> s.copy(unitSystem = v) }
            ),
            Setting.ChoiceSetting(
                id = SettingId.DATE_FORMAT,
                title = R.string.settings_date_format,
                options = DateFormatOption.entries,
                label = { option, ctx ->
                    AppDateTimeFormatter.formatDateFormatOptionLabel(
                        option,
                        ctx.context,
                        ctx.now
                    )
                },
                getValue = { it.dateFormat },
                transform = { s, v -> s.copy(dateFormat = v) }
            ),
            Setting.ChoiceSetting(
                id = SettingId.TIME_FORMAT,
                title = R.string.settings_time_format,
                options = TimeFormatOption.entries,
                label = { option, ctx ->
                    AppDateTimeFormatter.formatTimeFormatOptionLabel(
                        option,
                        ctx.context,
                        ctx.now
                    )
                },
                getValue = { it.timeFormat },
                transform = { s, v -> s.copy(timeFormat = v) }
            ),
            Setting.ToggleSetting(
                id = SettingId.ACTIVE_SESSION_NOTIFICATION,
                title = R.string.settings_notification,
                description = R.string.settings_notification_desc,
                explanationBlocks = blocks(
                    R.string.settings_notification_what,
                    R.string.settings_notification_why
                ),
                getValue = { it.activeSessionNotification },
                transform = { s, v -> s.copy(activeSessionNotification = v) }
            )
        )
    ),
    SettingsSection(
        title = R.string.settings_section_advanced,
        settings = listOf(
            Setting.ChoiceSetting(
                id = SettingId.ONE_RM_FORMULA,
                title = R.string.settings_formula,
                description = R.string.settings_formula_desc,
                options = OneRepMaxFormula.entries,
                label = { formula, _ -> formula.displayName },
                getValue = { it.formulaModel },
                transform = { s, v -> s.copy(formulaModel = v) },
                explanationBlocks = blocks(
                    R.string.settings_formula_what,
                    R.string.settings_formula_why,
                    whenToChange = R.string.settings_formula_when
                )
            ),
            Setting.IntSliderSetting(
                id = SettingId.PLATEAU_THRESHOLD,
                title = R.string.settings_plateau,
                description = R.string.settings_plateau_desc,
                range = SettingsLimits.plateauThreshold,
                label = { value, ctx -> ctx.context.resources.getQuantityString(R.plurals.sessions, value, value) },
                getValue = { it.plateauThreshold },
                transform = { s, v -> s.copy(plateauThreshold = v) },
                explanationBlocks = blocks(
                    R.string.settings_plateau_what,
                    R.string.settings_plateau_why,
                    whenToChange = R.string.settings_plateau_when
                )
            ),
            Setting.IntSliderSetting(
                id = SettingId.MATRIX_SPREAD,
                title = R.string.settings_spread,
                description = R.string.settings_spread_desc,
                range = SettingsLimits.matrixSpread,
                label = { value, ctx -> "± " + ctx.context.resources.getQuantityString(R.plurals.steps, value, value) },
                getValue = { it.matrixSpread },
                transform = { s, v -> s.copy(matrixSpread = v) },
                explanationBlocks = blocks(
                    R.string.settings_spread_what,
                    R.string.settings_spread_why,
                    whenToChange = R.string.settings_spread_when
                )
            ),
            Setting.ChoiceSetting(
                id = SettingId.BACK_OFF_LEVEL,
                title = R.string.settings_back_off,
                description = R.string.settings_back_off_desc,
                options = BackOffLevel.entries,
                label = { level, ctx ->
                    ctx.context.getString(
                        when (level) {
                            BackOffLevel.LIGHTER -> R.string.back_off_lighter
                            BackOffLevel.STANDARD -> R.string.back_off_standard
                            BackOffLevel.HEAVIER -> R.string.back_off_heavier
                        }
                    )
                },
                getValue = { it.backOffLevel },
                transform = { s, v -> s.copy(backOffLevel = v) },
                explanationBlocks = blocks(
                    R.string.settings_back_off_what,
                    R.string.settings_back_off_why,
                    whenToChange = R.string.settings_back_off_when
                )
            ),
            Setting.IntSliderSetting(
                id = SettingId.GRAPH_DEPTH,
                title = R.string.settings_graph_depth,
                description = R.string.settings_graph_depth_desc,
                range = SettingsLimits.graphDepth,
                label = { value, ctx -> ctx.context.resources.getQuantityString(R.plurals.sessions, value, value) },
                getValue = { it.graphDepth },
                transform = { s, v -> s.copy(graphDepth = v) }
            ),
            Setting.IntSliderSetting(
                id = SettingId.SUGGESTED_LIMIT,
                title = R.string.settings_suggested_limit,
                description = R.string.settings_suggested_limit_desc,
                range = SettingsLimits.suggestedLimit,
                label = { value, ctx -> ctx.context.resources.getQuantityString(R.plurals.exercises, value, value) },
                getValue = { it.suggestedLimit },
                transform = { s, v -> s.copy(suggestedLimit = v) }
            ),
            Setting.ActionSetting(
                id = SettingId.RESET_ADVANCED,
                title = R.string.settings_reset,
                description = R.string.settings_reset_desc,
                label = { _, ctx -> ctx.context.getString(R.string.settings_reset_action) }
            )
        )
    )
)
