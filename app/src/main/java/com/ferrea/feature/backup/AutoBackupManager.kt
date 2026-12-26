package com.ferrea.feature.backup

import android.content.Context
import android.net.Uri
import androidx.core.net.toUri
import android.provider.DocumentsContract
import com.ferrea.app.di.IoDispatcher
import com.ferrea.data.local.datastore.AppStateStore
import com.ferrea.domain.backup.AutoBackupSchedule
import com.ferrea.domain.repository.BackupRepository
import com.ferrea.domain.repository.ExerciseRepository
import com.ferrea.domain.repository.SetRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Writes the automatic backups into the folder the user chose (a Storage Access Framework tree,
 * so no storage permission is needed).
 *
 * It runs when the app leaves the foreground, not on a background timer: the data only changes
 * while the app is open, so that is the moment a backup has something new in it. Its own scope
 * outlives the activity, so a backup started as the user closes the app still finishes.
 */
@Singleton
class AutoBackupManager @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val appStateStore: AppStateStore,
    private val exerciseRepository: ExerciseRepository,
    private val setRepository: SetRepository,
    private val backupRepository: BackupRepository,
    @IoDispatcher ioDispatcher: CoroutineDispatcher
) {
    private val scope = CoroutineScope(SupervisorJob() + ioDispatcher)
    private val mutex = Mutex()

    /** Backs up when the chosen interval has passed. Cheap when nothing is due. */
    fun runIfDue() {
        scope.launch { runBackup(onlyIfDue = true) }
    }

    /** Backs up now, for when the user has just chosen a folder or an interval. */
    fun runNow() {
        scope.launch { runBackup(onlyIfDue = false) }
    }

    private suspend fun runBackup(onlyIfDue: Boolean) = mutex.withLock {
        val state = appStateStore.state.first() ?: return@withLock
        val folder = state.autoBackupFolderUri ?: return@withLock
        if (state.autoBackupIntervalDays <= 0) return@withLock

        val now = System.currentTimeMillis()
        if (onlyIfDue && !AutoBackupSchedule.isDue(state.lastAutoBackupAt, now, state.autoBackupIntervalDays)) {
            return@withLock
        }

        val succeeded = runCatching { writeBackup(folder.toUri(), now) }.isSuccess
        appStateStore.updateState {
            it.copy(
                lastAutoBackupAt = if (succeeded) now else it.lastAutoBackupAt,
                autoBackupFailed = !succeeded
            )
        }
    }

    private suspend fun writeBackup(tree: Uri, now: Long) {
        val resolver = context.contentResolver
        val parent = DocumentsContract.buildDocumentUriUsingTree(tree, DocumentsContract.getTreeDocumentId(tree))
        val name = AutoBackupSchedule.fileName(now)

        // A second backup on the same day replaces the first instead of becoming "name (1)".
        listChildren(tree).filter { it.name == name }.forEach { DocumentsContract.deleteDocument(resolver, it.uri) }

        val document = DocumentsContract.createDocument(resolver, parent, "application/json", name)
            ?: error("Could not create the backup file")
        val exercises = exerciseRepository.allExercises.first()
        val sets = setRepository.allSets.first()
        val output = resolver.openOutputStream(document, "wt") ?: error("Could not open the backup file")
        output.use { backupRepository.exportData(it, exercises, sets).getOrThrow() }

        val children = listChildren(tree)
        AutoBackupSchedule.namesToPrune(children.map { it.name }).forEach { stale ->
            children.filter { it.name == stale }.forEach { DocumentsContract.deleteDocument(resolver, it.uri) }
        }
    }

    private class Child(val name: String, val uri: Uri)

    private fun listChildren(tree: Uri): List<Child> {
        val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(tree, DocumentsContract.getTreeDocumentId(tree))
        val columns = arrayOf(DocumentsContract.Document.COLUMN_DOCUMENT_ID, DocumentsContract.Document.COLUMN_DISPLAY_NAME)
        val result = mutableListOf<Child>()
        context.contentResolver.query(childrenUri, columns, null, null, null)?.use { cursor ->
            while (cursor.moveToNext()) {
                result += Child(
                    name = cursor.getString(1),
                    uri = DocumentsContract.buildDocumentUriUsingTree(tree, cursor.getString(0))
                )
            }
        }
        return result
    }

    /** The folder's display name for the Backup screen, or null when it can no longer be read. */
    fun folderName(folderUri: String): String? = runCatching {
        val tree = folderUri.toUri()
        val document = DocumentsContract.buildDocumentUriUsingTree(tree, DocumentsContract.getTreeDocumentId(tree))
        context.contentResolver.query(
            document,
            arrayOf(DocumentsContract.Document.COLUMN_DISPLAY_NAME),
            null, null, null
        )?.use { if (it.moveToFirst()) it.getString(0) else null }
    }.getOrNull()
}
