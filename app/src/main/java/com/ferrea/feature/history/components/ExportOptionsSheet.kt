package com.ferrea.feature.history.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import com.ferrea.core.datetime.LocalAppDateFormatter
import com.ferrea.core.ui.components.sheets.JsonExportSheet
import com.ferrea.domain.units.label
import com.ferrea.domain.units.UnitSystem
import com.ferrea.feature.history.DailyExportGenerator
import com.ferrea.feature.history.WorkoutSession
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import androidx.compose.ui.res.stringResource
import com.ferrea.R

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
