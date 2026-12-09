package com.ghisa.feature.history.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import com.ghisa.core.datetime.LocalAppDateFormatter
import com.ghisa.core.ui.components.sheets.JsonExportSheet
import com.ghisa.domain.units.label
import com.ghisa.domain.units.UnitSystem
import com.ghisa.feature.history.DailyExportGenerator
import com.ghisa.feature.history.WorkoutSession
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import androidx.compose.ui.res.stringResource
import com.ghisa.R

/** History's export for one day: the shared JSON export sheet with the day report. */
@Composable
fun ExportOptionsSheet(
    dateMillis: Long,
    sessions: List<WorkoutSession>,
    unitSystem: UnitSystem,
    onDismiss: () -> Unit
) {
    val report = remember(dateMillis, sessions, unitSystem) {
        DailyExportGenerator.generateDailyReport(dateMillis = dateMillis, sessions = sessions, unitSystem = unitSystem)
    }
    val date = Instant.ofEpochMilli(dateMillis).atZone(ZoneId.systemDefault()).toLocalDate()
        .format(DateTimeFormatter.ISO_LOCAL_DATE)

    JsonExportSheet(
        title = stringResource(R.string.history_export_title),
        description = stringResource(
            R.string.history_export_desc,
            LocalAppDateFormatter.current.dateLong(dateMillis),
            unitSystem.label()
        ),
        report = report,
        fileName = "ferrea_export_$date.json",
        onDismiss = onDismiss
    )
}
