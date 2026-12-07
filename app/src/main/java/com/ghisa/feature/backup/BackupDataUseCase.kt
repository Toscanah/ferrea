package com.ghisa.feature.backup

import com.ghisa.domain.formatter.GhisaGrammarFormatter
import android.content.Context
import android.net.Uri
import com.ghisa.domain.model.Exercise
import com.ghisa.domain.model.ExerciseSet
import com.ghisa.domain.repository.BackupImportResult
import com.ghisa.domain.repository.BackupRepository
import javax.inject.Inject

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
                ?: return "Export error: cannot open file"
            outputStream.use { stream ->
                val result = backupRepository.exportData(
                    outputStream = stream,
                    exercises = exercises,
                    sets = sets
                )
                if (result.isSuccess) "Backup completed" else "Export error"
            }
        } catch (e: Exception) {
            "Export error"
        }
    }

    suspend fun importData(context: Context, uri: Uri): String {
        return try {
            val inputStream = context.contentResolver.openInputStream(uri)
                ?: return "Import error: cannot open file"
            val result = inputStream.use { stream ->
                backupRepository.importData(stream)
            }
            when (result) {
                is BackupImportResult.Success -> {
                    if (result.skippedCount > 0) {
                        "Import completed: ${GhisaGrammarFormatter.formatCount(result.importedCount, "set")}, ${result.skippedCount} skipped"
                    } else {
                        "Import completed: ${GhisaGrammarFormatter.formatCount(result.importedCount, "set")}"
                    }
                }

                is BackupImportResult.NoExercisesFound -> "Import error: no exercises found"
                is BackupImportResult.InvalidFormat -> "Import error: invalid format"
                is BackupImportResult.VersionTooNew -> "This backup was created by a newer version of Ferrea"
                is BackupImportResult.Error -> "Import error"
            }
        } catch (e: Exception) {
            "Import error"
        }
    }
}
