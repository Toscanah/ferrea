package com.ferrea.app

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ferrea.BuildConfig
import com.ferrea.app.di.IoDispatcher
import com.ferrea.data.local.datastore.AppState
import com.ferrea.data.local.datastore.AppStateStore
import com.ferrea.data.local.datastore.AppSettings
import com.ferrea.data.local.datastore.SettingsStore
import com.ferrea.data.billing.BillingManager
import com.ferrea.domain.repository.BackupRepository
import com.ferrea.domain.units.UnitSystem
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@HiltViewModel
class MainViewModel @Inject constructor(
    private val settingsStore: SettingsStore,
    private val appStateStore: AppStateStore,
    private val backupRepository: BackupRepository,
    billingManager: BillingManager,
    @param:ApplicationContext private val context: Context,
    @param:IoDispatcher private val ioDispatcher: CoroutineDispatcher
) : ViewModel() {

    val isSupporter: StateFlow<Boolean> = billingManager.isSupporter

    private val _isSettingsLoaded = MutableStateFlow(false)
    val isSettingsLoaded: StateFlow<Boolean> = _isSettingsLoaded.asStateFlow()

    val settings: StateFlow<AppSettings> = settingsStore.settings
        .onEach { _isSettingsLoaded.value = true }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = AppSettings()
        )

    val appState: StateFlow<AppState?> = appStateStore.state.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = null
    )

    init {
        if (BuildConfig.DEMO) {
            viewModelScope.launch(ioDispatcher) { loadDemoHistory() }
        }
        if (DevFlags.AUTO_LOAD_BACKUP) {
            viewModelScope.launch(ioDispatcher) {
                try {
                    context.assets.open("ferrea_backup.json").use { inputStream ->
                        backupRepository.importData(inputStream)
                    }
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }
        }
    }

    /** Demo build only: fills the app once, before the welcome sheet is closed for the first time. */
    private suspend fun loadDemoHistory() {
        // The sets need the default exercises, which are added when the database first opens.
        backupRepository.openDatabase()
        val state = appStateStore.state.first { it != null && it.lastSeededVersion > 0 }
        if (state?.hasCompletedOnboarding == true) return
        // The history is in round kilograms; a US phone would open it as 181.88lb.
        settingsStore.updateSettings { it.copy(unitSystem = UnitSystem.METRIC) }
        context.assets.open("demo_history.json").use { backupRepository.importDemo(it) }
    }

    fun updateAppState(transform: (AppState) -> AppState) {
        viewModelScope.launch {
            appStateStore.updateState(transform)
        }
    }

    fun updateSettings(transform: (AppSettings) -> AppSettings) {
        viewModelScope.launch {
            settingsStore.updateSettings(transform)
        }
    }
}
