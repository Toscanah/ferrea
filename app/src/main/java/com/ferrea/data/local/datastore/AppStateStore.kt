package com.ferrea.data.local.datastore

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
import javax.inject.Inject
import javax.inject.Singleton

val Context.appStateDataStore: DataStore<Preferences> by preferencesDataStore(name = "app_state")

data class AppState(
    val hasCompletedOnboarding: Boolean = false,
    val hasSeenWarmupHint: Boolean = false,
    val hasRequestedNotificationPermission: Boolean = false,
    val hasDismissedSupportCard: Boolean = false,
    val lastSeededVersion: Int = 0,
    val isSupporter: Boolean = false, // Stores restored purchase state
    /** Days between automatic backups; 0 means off. Lives here because the Backup screen owns it. */
    val autoBackupIntervalDays: Int = 0,
    /** Persisted tree URI of the folder the automatic backups go to, or null when none is chosen. */
    val autoBackupFolderUri: String? = null,
    /** Epoch millis of the last successful automatic backup; 0 when there has been none. */
    val lastAutoBackupAt: Long = 0L,
    /** True when the last automatic backup attempt failed (folder gone, permission lost). */
    val autoBackupFailed: Boolean = false
)

@Singleton
class AppStateStore @Inject constructor(
    @param:ApplicationContext private val context: Context,
    @param:IoDispatcher private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO
) {
    private object Keys {
        val HAS_COMPLETED_ONBOARDING = booleanPreferencesKey("has_completed_onboarding")
        val HAS_SEEN_WARMUP_HINT = booleanPreferencesKey("has_seen_warmup_hint")
        val HAS_REQUESTED_NOTIFICATION_PERMISSION = booleanPreferencesKey("has_requested_notification_permission")
        val HAS_DISMISSED_SUPPORT_CARD = booleanPreferencesKey("has_dismissed_support_card")
        val LAST_SEEDED_VERSION = intPreferencesKey("last_seeded_version")
        val IS_SUPPORTER = booleanPreferencesKey("is_supporter")
        val AUTO_BACKUP_INTERVAL_DAYS = intPreferencesKey("auto_backup_interval_days")
        val AUTO_BACKUP_FOLDER_URI = stringPreferencesKey("auto_backup_folder_uri")
        val LAST_AUTO_BACKUP_AT = longPreferencesKey("last_auto_backup_at")
        val AUTO_BACKUP_FAILED = booleanPreferencesKey("auto_backup_failed")
    }

    private fun Preferences.toAppState(): AppState {
        return AppState(
            hasCompletedOnboarding = this[Keys.HAS_COMPLETED_ONBOARDING] ?: false,
            hasSeenWarmupHint = this[Keys.HAS_SEEN_WARMUP_HINT] ?: false,
            hasRequestedNotificationPermission = this[Keys.HAS_REQUESTED_NOTIFICATION_PERMISSION] ?: false,
            hasDismissedSupportCard = this[Keys.HAS_DISMISSED_SUPPORT_CARD] ?: false,
            lastSeededVersion = this[Keys.LAST_SEEDED_VERSION] ?: 0,
            isSupporter = this[Keys.IS_SUPPORTER] ?: false,
            autoBackupIntervalDays = this[Keys.AUTO_BACKUP_INTERVAL_DAYS] ?: 0,
            autoBackupFolderUri = this[Keys.AUTO_BACKUP_FOLDER_URI],
            lastAutoBackupAt = this[Keys.LAST_AUTO_BACKUP_AT] ?: 0L,
            autoBackupFailed = this[Keys.AUTO_BACKUP_FAILED] ?: false
        )
    }

    val state: Flow<AppState?> = context.appStateDataStore.data
        .map { it.toAppState() }
        .flowOn(ioDispatcher)

    suspend fun updateState(transform: (AppState) -> AppState) = withContext(ioDispatcher) {
        context.appStateDataStore.edit { prefs ->
            val current = prefs.toAppState()
            val updated = transform(current)

            prefs[Keys.HAS_COMPLETED_ONBOARDING] = updated.hasCompletedOnboarding
            prefs[Keys.HAS_SEEN_WARMUP_HINT] = updated.hasSeenWarmupHint
            prefs[Keys.HAS_REQUESTED_NOTIFICATION_PERMISSION] = updated.hasRequestedNotificationPermission
            prefs[Keys.HAS_DISMISSED_SUPPORT_CARD] = updated.hasDismissedSupportCard
            prefs[Keys.LAST_SEEDED_VERSION] = updated.lastSeededVersion
            prefs[Keys.IS_SUPPORTER] = updated.isSupporter
            prefs[Keys.AUTO_BACKUP_INTERVAL_DAYS] = updated.autoBackupIntervalDays
            val folder = updated.autoBackupFolderUri
            if (folder != null) prefs[Keys.AUTO_BACKUP_FOLDER_URI] = folder else prefs.remove(Keys.AUTO_BACKUP_FOLDER_URI)
            prefs[Keys.LAST_AUTO_BACKUP_AT] = updated.lastAutoBackupAt
            prefs[Keys.AUTO_BACKUP_FAILED] = updated.autoBackupFailed
        }
    }
}
