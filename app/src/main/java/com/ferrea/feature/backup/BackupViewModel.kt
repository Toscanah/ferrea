package com.ferrea.feature.backup

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.net.toUri
import android.widget.Toast
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ferrea.app.di.IoDispatcher
import com.ferrea.app.di.MainDispatcher
import com.ferrea.data.local.datastore.AppStateStore
import com.ferrea.data.local.datastore.SettingsStore
import com.ferrea.domain.importer.StrongCsvParser
import com.ferrea.domain.importer.StrongImportPlan
import com.ferrea.domain.importer.StrongImportPlanner
import com.ferrea.domain.importer.StrongParseResult
import com.ferrea.domain.model.Exercise
import com.ferrea.domain.model.ExerciseSet
import com.ferrea.domain.repository.TransactionRunner
import com.ferrea.domain.units.UnitSystem
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import com.ferrea.domain.repository.ExerciseRepository
import com.ferrea.domain.repository.SetRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.ferrea.R
import com.ferrea.core.locale.appString
import com.ferrea.core.locale.appPlural

/** What the Backup screen shows about the automatic backup. */
data class AutoBackupUiState(
    val intervalDays: Int = 0,
    val hasFolder: Boolean = false,
    /** Null when a folder is set but can no longer be read. */
    val folderName: String? = null,
    val lastBackupAt: Long = 0L,
    val failed: Boolean = false
)

/** What the Strong import sheet shows: the file's contents and what importing would change. */
data class StrongImportUiState(
    val unit: UnitSystem,
    val plan: StrongImportPlan,
    val setCountInFile: Int,
    val workoutCount: Int,
    val skippedCount: Int
)

@HiltViewModel
class BackupViewModel @Inject constructor(
    private val exerciseRepository: ExerciseRepository,
    private val setRepository: SetRepository,
    private val transactionRunner: TransactionRunner,
    private val settingsStore: SettingsStore,
    private val backupDataUseCase: BackupDataUseCase,
    private val appStateStore: AppStateStore,
    private val autoBackupManager: AutoBackupManager,
    @param:IoDispatcher private val ioDispatcher: CoroutineDispatcher,
    @param:MainDispatcher private val mainDispatcher: CoroutineDispatcher
) : ViewModel() {

    private val _isProcessing = MutableStateFlow(false)
    val isProcessing: StateFlow<Boolean> = _isProcessing.asStateFlow()

    val autoBackup: StateFlow<AutoBackupUiState> = appStateStore.state
        .filterNotNull()
        .map { state ->
            AutoBackupUiState(
                intervalDays = state.autoBackupIntervalDays,
                hasFolder = state.autoBackupFolderUri != null,
                folderName = state.autoBackupFolderUri?.let(autoBackupManager::folderName),
                lastBackupAt = state.lastAutoBackupAt,
                failed = state.autoBackupFailed
            )
        }
        .flowOn(ioDispatcher)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AutoBackupUiState())

    fun setAutoBackupInterval(days: Int) {
        viewModelScope.launch {
            appStateStore.updateState { it.copy(autoBackupIntervalDays = days) }
            if (days > 0) autoBackupManager.runIfDue()
        }
    }

    /** Remembers the chosen folder across restarts, then makes the first backup into it. */
    fun setAutoBackupFolder(context: Context, uri: Uri) {
        viewModelScope.launch(ioDispatcher) {
            val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
            val previous = appStateStore.state.first()?.autoBackupFolderUri
            runCatching { context.contentResolver.takePersistableUriPermission(uri, flags) }
            if (previous != null && previous != uri.toString()) {
                runCatching { context.contentResolver.releasePersistableUriPermission(previous.toUri(), flags) }
            }
            appStateStore.updateState {
                it.copy(autoBackupFolderUri = uri.toString(), autoBackupFailed = false)
            }
            if (appStateStore.state.first()?.autoBackupIntervalDays.orZero() > 0) autoBackupManager.runNow()
        }
    }

    private fun Int?.orZero(): Int = this ?: 0

    // --- Import from Strong ---

    private val _strongImport = MutableStateFlow<StrongImportUiState?>(null)
    val strongImport: StateFlow<StrongImportUiState?> = _strongImport.asStateFlow()

    private var pendingParsed: StrongParseResult.Success? = null
    private var pendingExercises: List<Exercise> = emptyList()
    private var pendingSets: List<ExerciseSet> = emptyList()

    /** Reads the file and shows what importing it would do. Nothing is written yet. */
    fun startStrongImport(context: Context, uri: Uri) {
        viewModelScope.launch(ioDispatcher) {
            _isProcessing.value = true
            try {
                val text = runCatching {
                    context.contentResolver.openInputStream(uri)?.use { it.bufferedReader().readText() }
                }.getOrNull()
                if (text == null) {
                    showToast(context, appString(R.string.backup_import_cannot_open))
                    return@launch
                }
                when (val parsed = StrongCsvParser.parse(text)) {
                    is StrongParseResult.Unsupported -> showToast(context, appString(R.string.strong_not_export))
                    is StrongParseResult.Success -> {
                        if (parsed.sets.isEmpty()) {
                            showToast(context, appString(R.string.strong_no_sets))
                            return@launch
                        }
                        pendingParsed = parsed
                        pendingExercises = exerciseRepository.allExercises.first()
                        pendingSets = setRepository.allSets.first()
                        val unit = settingsStore.settings.first().unitSystem
                        _strongImport.value = buildStrongImportState(parsed, unit)
                    }
                }
            } finally {
                _isProcessing.value = false
            }
        }
    }

    fun setStrongImportUnit(unit: UnitSystem) {
        val parsed = pendingParsed ?: return
        _strongImport.value = buildStrongImportState(parsed, unit)
    }

    fun dismissStrongImport() {
        _strongImport.value = null
        pendingParsed = null
        pendingExercises = emptyList()
        pendingSets = emptyList()
    }

    fun confirmStrongImport(context: Context) {
        val state = _strongImport.value ?: return
        dismissStrongImport()
        viewModelScope.launch(ioDispatcher) {
            _isProcessing.value = true
            try {
                // One transaction: a failure leaves the log exactly as it was.
                transactionRunner.run {
                    state.plan.newExercises.forEach { exerciseRepository.insert(it) }
                    setRepository.insertSets(state.plan.setsToInsert)
                }
                showToast(context, appString(R.string.backup_import_done, appPlural(R.plurals.sets, state.plan.setsToInsert.size, state.plan.setsToInsert.size)))
            } catch (e: Exception) {
                showToast(context, appString(R.string.backup_import_error))
            } finally {
                _isProcessing.value = false
            }
        }
    }

    private fun buildStrongImportState(parsed: StrongParseResult.Success, unit: UnitSystem) = StrongImportUiState(
        unit = unit,
        plan = StrongImportPlanner.plan(parsed, pendingExercises, pendingSets, unit),
        setCountInFile = parsed.sets.size,
        workoutCount = parsed.workoutCount,
        skippedCount = parsed.skippedCount
    )

    fun exportData(context: Context, uri: Uri) {
        viewModelScope.launch(ioDispatcher) {
            _isProcessing.value = true
            try {
                val exercises = exerciseRepository.allExercises.first()
                val sets = setRepository.allSets.first()
                val message = backupDataUseCase.exportData(
                    context = context,
                    uri = uri,
                    exercises = exercises,
                    sets = sets
                )
                showToast(context, message)
            } finally {
                _isProcessing.value = false
            }
        }
    }

    fun importData(context: Context, uri: Uri) {
        viewModelScope.launch(ioDispatcher) {
            _isProcessing.value = true
            try {
                val message = backupDataUseCase.importData(context, uri)
                showToast(context, message)
            } finally {
                _isProcessing.value = false
            }
        }
    }

    private suspend fun showToast(context: Context, message: String) {
        withContext(mainDispatcher) {
            Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
        }
    }
}
