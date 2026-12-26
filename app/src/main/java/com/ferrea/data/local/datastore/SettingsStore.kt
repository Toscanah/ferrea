package com.ferrea.data.local.datastore

import com.ferrea.domain.progression.BackOffLevel
import com.ferrea.domain.progression.OneRepMaxFormula
import com.ferrea.domain.units.UnitSystem
import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import com.ferrea.app.di.IoDispatcher
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import androidx.core.app.LocaleManagerCompat
import javax.inject.Inject
import javax.inject.Singleton

val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

// The phone's region, not the app language: choosing English must not switch anyone's unit.
private fun isDeviceImperial(context: Context): Boolean {
    val country = LocaleManagerCompat.getSystemLocales(context)[0]?.country
    return country == "US" || country == "MM" || country == "LR"
}
enum class ThemeMode { SYSTEM, LIGHT, DARK }
enum class DateFormatOption { SYSTEM, DMY, MDY, YMD }
enum class TimeFormatOption { SYSTEM, H12, H24 }

object SettingsLimits {
    val plateauThreshold = 1..12
    // 0 would make Lighter and Heavier the same weight as the target, so the options would be useless.
    val matrixSpread = 1..5
    val graphDepth = 1..100
    val suggestedLimit = 1..20
}

/** The default theme: a greyscale scheme. The app draws it with a monochrome palette, not as a tint. */
const val NEUTRAL_THEME_SEED: Long = 0xFF6E6E6E

data class AppSettings(
    val unitSystem: UnitSystem = UnitSystem.METRIC,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val useDynamicColors: Boolean = false,
    val themeSeedColor: Long = NEUTRAL_THEME_SEED,
    val dateFormat: DateFormatOption = DateFormatOption.SYSTEM,
    val timeFormat: TimeFormatOption = TimeFormatOption.SYSTEM,
    val plateauThreshold: Int = 4,
    val matrixSpread: Int = 1,
    val graphDepth: Int = 10,
    val suggestedLimit: Int = 4,
    val formulaModel: OneRepMaxFormula = OneRepMaxFormula.EPLEY,
    val backOffLevel: BackOffLevel = BackOffLevel.STANDARD,
    val activeSessionNotification: Boolean = true
)

private val DefaultSettings = AppSettings()

fun AppSettings.constrained(): AppSettings = copy(
    plateauThreshold = plateauThreshold.coerceIn(SettingsLimits.plateauThreshold),
    matrixSpread = matrixSpread.coerceIn(SettingsLimits.matrixSpread),
    graphDepth = graphDepth.coerceIn(SettingsLimits.graphDepth),
    suggestedLimit = suggestedLimit.coerceIn(SettingsLimits.suggestedLimit),
)

// IMPORTANT: Settings keys must never be renamed or reused for another meaning. New keys always need a default.
@Singleton
class SettingsStore @Inject constructor(
    @param:ApplicationContext private val context: Context,
    @param:IoDispatcher private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO
) {
    private object Keys {
        val UNIT_SYSTEM = stringPreferencesKey("unit_system")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val USE_DYNAMIC_COLORS = booleanPreferencesKey("use_dynamic_colors")
        val THEME_SEED_COLOR = longPreferencesKey("theme_seed_color")
        val DATE_FORMAT = stringPreferencesKey("date_format")
        val TIME_FORMAT = stringPreferencesKey("time_format")
        val PLATEAU_THRESHOLD = intPreferencesKey("plateau_threshold")
        val MATRIX_SPREAD = intPreferencesKey("matrix_spread")
        val GRAPH_DEPTH = intPreferencesKey("graph_depth")
        val SUGGESTED_LIMIT = intPreferencesKey("suggested_limit")
        val FORMULA_MODEL = stringPreferencesKey("formula_model")
        val BACK_OFF_LEVEL = stringPreferencesKey("back_off_level")
        val ACTIVE_SESSION_NOTIFICATION = booleanPreferencesKey("active_session_notification")
    }

    private fun Preferences.toAppSettings(): AppSettings {
        val defaultUnitSystem = if (isDeviceImperial(context)) UnitSystem.IMPERIAL else UnitSystem.METRIC

        return AppSettings(
            unitSystem = runCatching {
                UnitSystem.valueOf(
                    this[Keys.UNIT_SYSTEM] ?: defaultUnitSystem.name
                )
            }.getOrDefault(defaultUnitSystem),
            themeMode = runCatching {
                ThemeMode.valueOf(
                    this[Keys.THEME_MODE] ?: ThemeMode.SYSTEM.name
                )
            }.getOrDefault(ThemeMode.SYSTEM),
            useDynamicColors = this[Keys.USE_DYNAMIC_COLORS] ?: false,
            themeSeedColor = this[Keys.THEME_SEED_COLOR] ?: NEUTRAL_THEME_SEED,
            dateFormat = runCatching {
                DateFormatOption.valueOf(
                    this[Keys.DATE_FORMAT] ?: DateFormatOption.SYSTEM.name
                )
            }.getOrDefault(DateFormatOption.SYSTEM),
            timeFormat = runCatching {
                TimeFormatOption.valueOf(
                    this[Keys.TIME_FORMAT] ?: TimeFormatOption.SYSTEM.name
                )
            }.getOrDefault(TimeFormatOption.SYSTEM),
            plateauThreshold = (this[Keys.PLATEAU_THRESHOLD] ?: DefaultSettings.plateauThreshold).coerceIn(SettingsLimits.plateauThreshold),
            matrixSpread = (this[Keys.MATRIX_SPREAD] ?: DefaultSettings.matrixSpread).coerceIn(SettingsLimits.matrixSpread),
            graphDepth = (this[Keys.GRAPH_DEPTH] ?: DefaultSettings.graphDepth).coerceIn(SettingsLimits.graphDepth),
            suggestedLimit = (this[Keys.SUGGESTED_LIMIT] ?: DefaultSettings.suggestedLimit).coerceIn(SettingsLimits.suggestedLimit),
            formulaModel = OneRepMaxFormula.fromString(this[Keys.FORMULA_MODEL]),
            backOffLevel = BackOffLevel.fromString(this[Keys.BACK_OFF_LEVEL]),
            activeSessionNotification = this[Keys.ACTIVE_SESSION_NOTIFICATION] ?: true
        ).constrained()
    }

    val settings: Flow<AppSettings> = context.dataStore.data
        .map { it.toAppSettings() }
        .flowOn(ioDispatcher)

    suspend fun updateSettings(transform: (AppSettings) -> AppSettings) = withContext(ioDispatcher) {
        context.dataStore.edit { prefs ->
            val current = prefs.toAppSettings()

            val updated = transform(current).constrained()

            prefs[Keys.UNIT_SYSTEM] = updated.unitSystem.name
            prefs[Keys.THEME_MODE] = updated.themeMode.name
            prefs[Keys.USE_DYNAMIC_COLORS] = updated.useDynamicColors
            prefs[Keys.THEME_SEED_COLOR] = updated.themeSeedColor
            prefs[Keys.DATE_FORMAT] = updated.dateFormat.name
            prefs[Keys.TIME_FORMAT] = updated.timeFormat.name
            prefs[Keys.PLATEAU_THRESHOLD] = updated.plateauThreshold
            prefs[Keys.MATRIX_SPREAD] = updated.matrixSpread
            prefs[Keys.GRAPH_DEPTH] = updated.graphDepth
            prefs[Keys.SUGGESTED_LIMIT] = updated.suggestedLimit
            prefs[Keys.FORMULA_MODEL] = updated.formulaModel.name
            prefs[Keys.BACK_OFF_LEVEL] = updated.backOffLevel.name
            prefs[Keys.ACTIVE_SESSION_NOTIFICATION] = updated.activeSessionNotification
        }
    }
}
