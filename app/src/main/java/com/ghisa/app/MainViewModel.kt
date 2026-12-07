package com.ghisa.app

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ghisa.app.di.IoDispatcher
import com.ghisa.data.local.datastore.AppState
import com.ghisa.data.local.datastore.AppStateStore
import com.ghisa.data.local.datastore.AppSettings
import com.ghisa.data.local.datastore.SettingsStore
import com.ghisa.data.billing.BillingManager
import com.ghisa.domain.repository.BackupRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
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
        if (DevFlags.AUTO_LOAD_BACKUP) {
            viewModelScope.launch(ioDispatcher) {
                try {
                    context.assets.open("ghisa_backup.json").use { inputStream ->
                        backupRepository.importData(inputStream)
                    }
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }
        }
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
