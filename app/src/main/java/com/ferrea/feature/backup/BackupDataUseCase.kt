package com.ferrea.feature.backup

import android.content.Context
import android.net.Uri
import com.ferrea.domain.model.Exercise
import com.ferrea.domain.model.ExerciseSet
import com.ferrea.domain.repository.BackupImportResult
import com.ferrea.domain.repository.BackupRepository
import javax.inject.Inject
import com.ferrea.R
import com.ferrea.core.locale.appString
import com.ferrea.core.locale.appPlural

class BackupDataUseCase @Inject constructor(
    private val backupRepository: BackupRepository
) {
    suspend fun exportData(
        context: Context,
        uri: Uri,
        exercises: List<Exercise>,
        sets: List<ExerciseSet>
    ): String {
        return try {
            val outputStream = context.contentResolver.openOutputStream(uri)
                ?: return appString(R.string.backup_export_cannot_open)
            outputStream.use { stream ->
                val result = backupRepository.exportData(
                    outputStream = stream,
                    exercises = exercises,
                    sets = sets
                )
                appString(if (result.isSuccess) R.string.backup_completed else R.string.backup_export_error)
            }
        } catch (e: Exception) {
            appString(R.string.backup_export_error)
        }
    }

    suspend fun importData(context: Context, uri: Uri): String {
        return try {
            val inputStream = context.contentResolver.openInputStream(uri)
                ?: return appString(R.string.backup_import_cannot_open)
            val result = inputStream.use { stream ->
                backupRepository.importData(stream)
            }
            when (result) {
                is BackupImportResult.Success -> {
                    if (result.skippedCount > 0) {
                        appString(
                            R.string.backup_import_done_skipped,
                            appPlural(R.plurals.sets, result.importedCount, result.importedCount),
                            result.skippedCount
                        )
                    } else {
                        appString(R.string.backup_import_done, appPlural(R.plurals.sets, result.importedCount, result.importedCount))
                    }
                }

                is BackupImportResult.NoExercisesFound -> appString(R.string.backup_import_no_exercises)
                is BackupImportResult.InvalidFormat -> appString(R.string.backup_import_invalid)
                is BackupImportResult.VersionTooNew -> appString(R.string.backup_import_too_new)
                is BackupImportResult.Error -> appString(R.string.backup_import_error)
            }
        } catch (e: Exception) {
            appString(R.string.backup_import_error)
        }
    }
}
