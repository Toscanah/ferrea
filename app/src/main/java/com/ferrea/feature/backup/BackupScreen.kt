package com.ferrea.feature.backup

import com.ferrea.core.ui.components.AppLoadingIndicator
import com.ferrea.core.designsystem.AppSpacing
import com.ferrea.core.designsystem.ScreenPadding
import androidx.compose.material.icons.filled.Backup
import com.ferrea.core.ui.components.ScreenIntro
import com.ferrea.core.ui.components.SectionHeader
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
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.ferrea.core.datetime.LocalAppDateFormatter
import com.ferrea.core.ui.components.FullscreenScaffold
import com.ferrea.domain.backup.AutoBackupSchedule
import com.ferrea.feature.settings.components.SettingDropdownRow
import com.ferrea.core.ui.components.rows.SegmentedRowContent
import com.ferrea.core.ui.components.rows.SegmentedRowPosition
import com.ferrea.core.ui.components.rows.SegmentedRowSurface
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import androidx.compose.ui.res.stringResource
import com.ferrea.R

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
                Text(stringResource(R.string.backup_working), style = MaterialTheme.typography.titleMedium)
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
        title = stringResource(R.string.sidebar_backup),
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
                title = stringResource(R.string.backup_files_title),
                description = stringResource(R.string.backup_files_body)
            )

            SectionHeader(title = stringResource(R.string.backup_your_data))

            SegmentedRowSurface(
                position = SegmentedRowPosition.FIRST,
                onClick = {
                    val date = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyy_MM_dd"))
                    exportLauncher.launch("ferrea_backup_$date.json")
                }
            ) {
                SegmentedRowContent(
                    title = stringResource(R.string.backup_export_title),
                    description = stringResource(R.string.backup_export_desc)
                )
            }

            SegmentedRowSurface(
                position = SegmentedRowPosition.LAST,
                onClick = { importLauncher.launch(arrayOf("application/json")) }
            ) {
                SegmentedRowContent(
                    title = stringResource(R.string.backup_import_title),
                    description = stringResource(R.string.backup_import_desc)
                )
            }

            SectionHeader(title = stringResource(R.string.backup_auto))

            SettingDropdownRow(
                title = stringResource(R.string.backup_frequency),
                description = stringResource(R.string.backup_frequency_desc),
                selectedOption = AutoBackupSchedule.intervalLabel(autoBackup.intervalDays),
                options = AutoBackupSchedule.IntervalOptionsDays,
                labelForOption = AutoBackupSchedule::intervalLabel,
                onOptionSelected = viewModel::setAutoBackupInterval,
                position = SegmentedRowPosition.FIRST
            )

            val dateFormatter = LocalAppDateFormatter.current
            val folderName = autoBackup.folderName
            SegmentedRowSurface(
                position = SegmentedRowPosition.LAST,
                onClick = { folderLauncher.launch(null) }
            ) {
                SegmentedRowContent(
                    title = stringResource(R.string.backup_folder),
                    description = when {
                        autoBackup.failed -> stringResource(R.string.backup_folder_failed)
                        !autoBackup.hasFolder -> stringResource(R.string.backup_folder_choose)
                        folderName == null -> stringResource(R.string.backup_folder_unreadable)
                        autoBackup.lastBackupAt == 0L -> stringResource(R.string.backup_folder_empty, folderName)
                        else -> stringResource(R.string.backup_folder_last, folderName, dateFormatter.dateTime(autoBackup.lastBackupAt))
                    }
                )
            }

            // One row per supported app, so another app is one more row here.
            SectionHeader(title = stringResource(R.string.backup_other_apps))

            SegmentedRowSurface(
                position = SegmentedRowPosition.SINGLE,
                // Some phones label a CSV as plain text, so the picker is not limited to one type.
                onClick = { strongLauncher.launch(arrayOf("text/csv", "text/comma-separated-values", "text/plain", "application/octet-stream")) }
            ) {
                SegmentedRowContent(
                    title = "Strong",
                    description = stringResource(R.string.backup_strong_desc)
                )
            }
        }
    }
}
