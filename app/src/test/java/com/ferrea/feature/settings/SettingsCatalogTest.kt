package com.ferrea.feature.settings

import com.ferrea.data.local.datastore.AppSettings
import com.ferrea.data.local.datastore.DateFormatOption
import com.ferrea.domain.progression.BackOffLevel
import com.ferrea.domain.progression.OneRepMaxFormula
import com.ferrea.data.local.datastore.SettingsLimits
import com.ferrea.data.local.datastore.ThemeMode
import com.ferrea.data.local.datastore.TimeFormatOption
import com.ferrea.domain.units.UnitSystem
import com.ferrea.feature.settings.model.Setting
import com.ferrea.feature.settings.model.SettingId
import com.ferrea.feature.settings.model.settingsCatalog
import org.junit.Assert.assertEquals
import org.junit.Test

class SettingsCatalogTest {

    @Test
    fun testAllSettingIdsAreUnique() {
        val allSettings = settingsCatalog.flatMap { it.settings }
        val ids = allSettings.map { it.id }
        assertEquals("Duplicate SettingIds found in settingsCatalog", ids.size, ids.toSet().size)
    }

    @Test
    fun testSliderRangesAndDerivedSteps() {
        val allSettings = settingsCatalog.flatMap { it.settings }
        val sliders = allSettings.filterIsInstance<Setting.IntSliderSetting>()

        val plateauSlider = sliders.first { it.id == SettingId.PLATEAU_THRESHOLD }
        assertEquals(SettingsLimits.plateauThreshold, plateauSlider.range)
        assertEquals((SettingsLimits.plateauThreshold.last - SettingsLimits.plateauThreshold.first) - 1, plateauSlider.steps)

        val matrixSlider = sliders.first { it.id == SettingId.MATRIX_SPREAD }
        assertEquals(SettingsLimits.matrixSpread, matrixSlider.range)
        assertEquals((SettingsLimits.matrixSpread.last - SettingsLimits.matrixSpread.first) - 1, matrixSlider.steps)

        val graphSlider = sliders.first { it.id == SettingId.GRAPH_DEPTH }
        assertEquals(SettingsLimits.graphDepth, graphSlider.range)
        assertEquals((SettingsLimits.graphDepth.last - SettingsLimits.graphDepth.first) - 1, graphSlider.steps)

        val suggestedSlider = sliders.first { it.id == SettingId.SUGGESTED_LIMIT }
        assertEquals(SettingsLimits.suggestedLimit, suggestedSlider.range)
        assertEquals((SettingsLimits.suggestedLimit.last - SettingsLimits.suggestedLimit.first) - 1, suggestedSlider.steps)
    }

    @Test
    fun testChoiceSettingOptionsAreUnique() {
        val allSettings = settingsCatalog.flatMap { it.settings }
        val choices = allSettings.filterIsInstance<Setting.ChoiceSetting<*>>()

        for (choice in choices) {
            val options = choice.options
            assertEquals(
                "Duplicate choice options found for setting ${choice.id}",
                options.size,
                options.toSet().size
            )
        }
    }

    @Suppress("UNCHECKED_CAST")
    @Test
    fun testSettingUpdatesRoundTrip() {
        val defaultSettings = AppSettings()

        // 1. Theme
        val themeSetting = settingsCatalog.flatMap { it.settings }
            .first { it.id == SettingId.THEME } as Setting.ChoiceSetting<ThemeMode>
        val updatedTheme = themeSetting.transform(defaultSettings, ThemeMode.DARK)
        assertEquals(ThemeMode.DARK, themeSetting.getValue(updatedTheme))
        assertEquals(defaultSettings.copy(themeMode = ThemeMode.DARK), updatedTheme)

        // 2. Units
        val unitsSetting = settingsCatalog.flatMap { it.settings }
            .first { it.id == SettingId.UNITS } as Setting.ChoiceSetting<UnitSystem>
        val updatedUnits = unitsSetting.transform(defaultSettings, UnitSystem.IMPERIAL)
        assertEquals(UnitSystem.IMPERIAL, unitsSetting.getValue(updatedUnits))
        assertEquals(defaultSettings.copy(unitSystem = UnitSystem.IMPERIAL), updatedUnits)

        // 3. Date Format
        val dateSetting = settingsCatalog.flatMap { it.settings }
            .first { it.id == SettingId.DATE_FORMAT } as Setting.ChoiceSetting<DateFormatOption>
        val updatedDate = dateSetting.transform(defaultSettings, DateFormatOption.DMY)
        assertEquals(DateFormatOption.DMY, dateSetting.getValue(updatedDate))
        assertEquals(defaultSettings.copy(dateFormat = DateFormatOption.DMY), updatedDate)

        // 4. Time Format
        val timeSetting = settingsCatalog.flatMap { it.settings }
            .first { it.id == SettingId.TIME_FORMAT } as Setting.ChoiceSetting<TimeFormatOption>
        val updatedTime = timeSetting.transform(defaultSettings, TimeFormatOption.H24)
        assertEquals(TimeFormatOption.H24, timeSetting.getValue(updatedTime))
        assertEquals(defaultSettings.copy(timeFormat = TimeFormatOption.H24), updatedTime)

        // 5. Active Session Notification
        val notifSetting = settingsCatalog.flatMap { it.settings }
            .first { it.id == SettingId.ACTIVE_SESSION_NOTIFICATION } as Setting.ToggleSetting
        val updatedNotif = notifSetting.transform(defaultSettings, false)
        assertEquals(false, notifSetting.getValue(updatedNotif))
        assertEquals(defaultSettings.copy(activeSessionNotification = false), updatedNotif)

        // 6. 1RM Formula
        val formulaSetting = settingsCatalog.flatMap { it.settings }
            .first { it.id == SettingId.ONE_RM_FORMULA } as Setting.ChoiceSetting<OneRepMaxFormula>
        val updatedFormula = formulaSetting.transform(defaultSettings, OneRepMaxFormula.BRZYCKI)
        assertEquals(OneRepMaxFormula.BRZYCKI, formulaSetting.getValue(updatedFormula))
        assertEquals(defaultSettings.copy(formulaModel = OneRepMaxFormula.BRZYCKI), updatedFormula)

        // 7. Plateau Threshold
        val plateauSetting = settingsCatalog.flatMap { it.settings }
            .first { it.id == SettingId.PLATEAU_THRESHOLD } as Setting.IntSliderSetting
        val updatedPlateau = plateauSetting.transform(defaultSettings, 8)
        assertEquals(8, plateauSetting.getValue(updatedPlateau))
        assertEquals(defaultSettings.copy(plateauThreshold = 8), updatedPlateau)

        // 8. Matrix Spread
        val matrixSetting = settingsCatalog.flatMap { it.settings }
            .first { it.id == SettingId.MATRIX_SPREAD } as Setting.IntSliderSetting
        val updatedMatrix = matrixSetting.transform(defaultSettings, 3)
        assertEquals(3, matrixSetting.getValue(updatedMatrix))
        assertEquals(defaultSettings.copy(matrixSpread = 3), updatedMatrix)

        // 8b. Back-off weight
        val backOffSetting = settingsCatalog.flatMap { it.settings }
            .first { it.id == SettingId.BACK_OFF_LEVEL } as Setting.ChoiceSetting<BackOffLevel>
        assertEquals(BackOffLevel.entries, backOffSetting.options)
        assertEquals(BackOffLevel.STANDARD, backOffSetting.getValue(defaultSettings))
        val updatedBackOff = backOffSetting.transform(defaultSettings, BackOffLevel.HEAVIER)
        assertEquals(BackOffLevel.HEAVIER, backOffSetting.getValue(updatedBackOff))
        assertEquals(defaultSettings.copy(backOffLevel = BackOffLevel.HEAVIER), updatedBackOff)

        // 9. Graph Depth
        val graphSetting = settingsCatalog.flatMap { it.settings }
            .first { it.id == SettingId.GRAPH_DEPTH } as Setting.IntSliderSetting
        val updatedGraph = graphSetting.transform(defaultSettings, 25)
        assertEquals(25, graphSetting.getValue(updatedGraph))
        assertEquals(defaultSettings.copy(graphDepth = 25), updatedGraph)

        // 10. Suggested Limit
        val suggestedSetting = settingsCatalog.flatMap { it.settings }
            .first { it.id == SettingId.SUGGESTED_LIMIT } as Setting.IntSliderSetting
        val updatedSuggested = suggestedSetting.transform(defaultSettings, 12)
        assertEquals(12, suggestedSetting.getValue(updatedSuggested))
        assertEquals(defaultSettings.copy(suggestedLimit = 12), updatedSuggested)
    }
}
