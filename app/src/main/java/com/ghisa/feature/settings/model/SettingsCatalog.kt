package com.ghisa.feature.settings.model

import com.ghisa.domain.formatter.GhisaGrammarFormatter
import com.ghisa.core.datetime.AppDateTimeFormatter
import com.ghisa.data.local.datastore.NEUTRAL_THEME_SEED
import com.ghisa.data.local.datastore.DateFormatOption
import com.ghisa.domain.progression.OneRepMaxFormula
import com.ghisa.data.local.datastore.SettingsLimits
import com.ghisa.data.local.datastore.ThemeMode
import com.ghisa.data.local.datastore.TimeFormatOption
import com.ghisa.domain.units.UnitSystem

private fun blocks(
    what: String,
    why: String? = null,
    example: String? = null,
    whenToChange: String? = null,
) = buildList {
    add(ExplanationBlock.Collapsible("What it changes", what, initiallyExpanded = true))
    why?.let { add(ExplanationBlock.Collapsible("Why it matters", it)) }
    whenToChange?.let { add(ExplanationBlock.Collapsible("When to change it", it)) }
    example?.let { add(ExplanationBlock.Collapsible("Example", it)) }
}

val settingsCatalog: List<SettingsSection> = listOf(
    SettingsSection(
        title = "General",
        settings = listOf(
            Setting.ChoiceSetting(
                id = SettingId.THEME,
                title = "Theme",
                options = ThemeMode.entries,
                label = { mode, _ -> mode.name.lowercase().replaceFirstChar { it.uppercase() } },
                getValue = { it.themeMode },
                transform = { s, v -> s.copy(themeMode = v) }
            ),
            Setting.ActionSetting(
                id = SettingId.THEME_COLORS,
                title = "Theme colors",
                description = "System colors or a color you pick.",
                label = { s ->
                    when {
                        s.useDynamicColors -> "System"
                        s.themeSeedColor == NEUTRAL_THEME_SEED -> "Neutral"
                        else -> "Custom"
                    }
                }
            ),
            Setting.ChoiceSetting(
                id = SettingId.UNITS,
                title = "Weight unit",
                options = UnitSystem.entries,
                label = { unit, _ -> if (unit == UnitSystem.METRIC) "Kilograms (kg)" else "Pounds (lb)" },
                getValue = { it.unitSystem },
                transform = { s, v -> s.copy(unitSystem = v) }
            ),
            Setting.ChoiceSetting(
                id = SettingId.DATE_FORMAT,
                title = "Date format",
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
                title = "Time format",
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
                title = "Active session notification",
                description = "Shows a persistent notification with the target for the current exercise.",
                explanationBlocks = blocks(
                    "Creates an ongoing notification that tracks your currently selected exercise in the Log tab.",
                    "This allows you to see your next target weight and reps directly from your lock screen without opening the app."
                ),
                getValue = { it.activeSessionNotification },
                transform = { s, v -> s.copy(activeSessionNotification = v) }
            )
        )
    ),
    SettingsSection(
        title = "Advanced",
        settings = listOf(
            Setting.ChoiceSetting(
                id = SettingId.ONE_RM_FORMULA,
                title = "1RM formula",
                description = "Formula used for estimated 1RM and back-off weights.",
                options = OneRepMaxFormula.entries,
                label = { formula, _ -> formula.displayName },
                getValue = { it.formulaModel },
                transform = { s, v -> s.copy(formulaModel = v) },
                explanationBlocks = blocks(
                    "Selects the mathematical formula used to estimate your 1RM, personal records, and strength progression trends across the app.",
                    "The formula does not alter your calculated next target weight or reps; it only controls how historical 1RM estimations are computed.",
                    whenToChange = "Epley is the default and recommended for general lifting. Brzycki is ideal for low-rep powerlifting. Lander provides a linear scaling curve."
                )
            ),
            Setting.IntSliderSetting(
                id = SettingId.PLATEAU_THRESHOLD,
                title = "Plateau threshold",
                description = "Sessions without progress before an exercise is marked stale.",
                range = SettingsLimits.plateauThreshold,
                label = { GhisaGrammarFormatter.formatCount(it, "session") },
                getValue = { it.plateauThreshold },
                transform = { s, v -> s.copy(plateauThreshold = v) },
                explanationBlocks = blocks(
                    "Sets how many sessions without progress are needed before an exercise is marked stale.",
                    "Lower values react sooner; higher values avoid flagging short-term stagnation.",
                    whenToChange = "Increase it if stale status is flagged too quickly. Decrease it if stalled progress is detected too late."
                )
            ),
            Setting.IntSliderSetting(
                id = SettingId.MATRIX_SPREAD,
                title = "Lighter and heavier options",
                description = "Weight steps shown around the target before your first set.",
                range = SettingsLimits.matrixSpread,
                label = { "± ${GhisaGrammarFormatter.formatCount(it, "step")}" },
                getValue = { it.matrixSpread },
                transform = { s, v -> s.copy(matrixSpread = v) },
                explanationBlocks = blocks(
                    "Controls how many lighter and heavier weight steps are generated around the target weight on the exercise card.",
                    "After your first set of a session, the card shows a back-off option instead.",
                    whenToChange = "Keep the default unless you want more or fewer weight step options."
                )
            ),
            Setting.IntSliderSetting(
                id = SettingId.GRAPH_DEPTH,
                title = "Graph depth",
                description = "How much workout history appears in Stats.",
                range = SettingsLimits.graphDepth,
                label = { GhisaGrammarFormatter.formatCount(it, "session") },
                getValue = { it.graphDepth },
                transform = { s, v -> s.copy(graphDepth = v) }
            ),
            Setting.IntSliderSetting(
                id = SettingId.SUGGESTED_LIMIT,
                title = "Suggested exercise limit",
                description = "Maximum exercises shown in recommendations.",
                range = SettingsLimits.suggestedLimit,
                label = { GhisaGrammarFormatter.formatCount(it, "exercise") },
                getValue = { it.suggestedLimit },
                transform = { s, v -> s.copy(suggestedLimit = v) }
            ),
            Setting.ActionSetting(
                id = SettingId.RESET_ADVANCED,
                title = "Reset advanced settings",
                description = "Resets all advanced settings to their defaults.",
                label = { "Reset" }
            )
        )
    )
)
