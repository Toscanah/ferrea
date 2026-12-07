package com.ghisa.feature.backup

import com.ghisa.core.ui.components.AppLoadingIndicator
import com.ghisa.core.designsystem.AppSpacing
import com.ghisa.core.designsystem.ScreenPadding
import androidx.compose.material.icons.filled.Backup
import com.ghisa.core.ui.components.ScreenIntro
import com.ghisa.core.ui.components.SectionHeader
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.ghisa.core.datetime.LocalAppDateFormatter
import com.ghisa.core.ui.components.FullscreenScaffold
import com.ghisa.domain.backup.AutoBackupSchedule
import com.ghisa.feature.settings.components.SettingDropdownRow
import com.ghisa.core.ui.components.rows.SegmentedRowContent
import com.ghisa.core.ui.components.rows.SegmentedRowPosition
import com.ghisa.core.ui.components.rows.SegmentedRowSurface
import java.time.LocalDate
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BackupScreen(
    onBack: () -> Unit,
    viewModel: BackupViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val isProcessing by viewModel.isProcessing.collectAsStateWithLifecycle()
    val scrollState = rememberScrollState()

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        uri?.let { viewModel.importData(context, it) }
    }

    val strongImport by viewModel.strongImport.collectAsStateWithLifecycle()
    val strongLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        uri?.let { viewModel.startStrongImport(context, it) }
    }

    strongImport?.let { state ->
        StrongImportSheet(
            state = state,
            onUnitChange = viewModel::setStrongImportUnit,
            onConfirm = { viewModel.confirmStrongImport(context) },
            onDismiss = viewModel::dismissStrongImport
        )
    }

    val autoBackup by viewModel.autoBackup.collectAsStateWithLifecycle()
    val folderLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        uri?.let { viewModel.setAutoBackupFolder(context, it) }
    }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        uri?.let { viewModel.exportData(context, it) }
    }

    if (isProcessing) {
        AlertDialog(
            onDismissRequest = { },
            confirmButton = { },
            title = {
                Text("Working on your backup", style = MaterialTheme.typography.titleMedium)
            },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    AppLoadingIndicator()
                }
            }
        )
    }

    FullscreenScaffold(
        title = "Backup",
        onBack = onBack,
        scrollState = scrollState
    ) { bottomInset ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(16.dp)
                .padding(bottom = bottomInset),
            verticalArrangement = Arrangement.spacedBy(AppSpacing.RowGap)
        ) {
            ScreenIntro(
                title = "Backup files",
                description = "They hold your exercises and sets. Weights are saved in kg. Settings are not included."
            )

            SectionHeader(title = "Your data")

            SegmentedRowSurface(
                position = SegmentedRowPosition.FIRST,
                onClick = {
                    val date = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyy_MM_dd"))
                    exportLauncher.launch("ferrea_backup_$date.json")
                }
            ) {
                SegmentedRowContent(
                    title = "Export data",
                    description = "Saves a backup file to your device."
                )
            }

            SegmentedRowSurface(
                position = SegmentedRowPosition.LAST,
                onClick = { importLauncher.launch(arrayOf("application/json")) }
            ) {
                SegmentedRowContent(
                    title = "Import data",
                    description = "Replaces all logged sets with the ones in the file."
                )
            }

            SectionHeader(title = "Automatic backup")

            SettingDropdownRow(
                title = "Frequency",
                description = "Saves a backup file in your folder when you leave the app.",
                selectedOption = AutoBackupSchedule.intervalLabel(autoBackup.intervalDays),
                options = AutoBackupSchedule.IntervalOptionsDays,
                labelForOption = AutoBackupSchedule::intervalLabel,
                onOptionSelected = viewModel::setAutoBackupInterval,
                position = SegmentedRowPosition.FIRST
            )

            val dateFormatter = LocalAppDateFormatter.current
            SegmentedRowSurface(
                position = SegmentedRowPosition.LAST,
                onClick = { folderLauncher.launch(null) }
            ) {
                SegmentedRowContent(
                    title = "Backup folder",
                    description = when {
                        autoBackup.failed -> "The last backup failed. Choose the folder again."
                        !autoBackup.hasFolder -> "Choose where the backups are saved. The last 7 are kept."
                        autoBackup.folderName == null -> "This folder can no longer be read. Choose it again."
                        autoBackup.lastBackupAt == 0L -> "Saves to ${autoBackup.folderName}. No backup yet."
                        else -> "Saves to ${autoBackup.folderName}. Last backup: ${dateFormatter.dateTime(autoBackup.lastBackupAt)}."
                    }
                )
            }

            // One row per supported app, so another app is one more row here.
            SectionHeader(title = "Import from other apps")

            SegmentedRowSurface(
                position = SegmentedRowPosition.SINGLE,
                // Some phones label a CSV as plain text, so the picker is not limited to one type.
                onClick = { strongLauncher.launch(arrayOf("text/csv", "text/comma-separated-values", "text/plain", "application/octet-stream")) }
            ) {
                SegmentedRowContent(
                    title = "Strong",
                    description = "Adds sets from a Strong CSV export. Your logged sets stay."
                )
            }
        }
    }
}
