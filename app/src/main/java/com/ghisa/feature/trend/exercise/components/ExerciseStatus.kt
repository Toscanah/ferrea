package com.ghisa.feature.trend.exercise.components

import com.ghisa.core.designsystem.AppSpacing
import com.ghisa.domain.progression.WorkoutMathEngine
import com.ghisa.core.designsystem.AppAlpha
import com.ghisa.domain.formatter.GhisaGrammarFormatter
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.ghisa.core.designsystem.shapes.SegmentedShapes
import com.ghisa.core.datetime.LocalAppDateFormatter
import com.ghisa.core.ui.components.sheets.AppModalSheet
import com.ghisa.data.local.datastore.AppSettings
import com.ghisa.domain.mappers.toStatusCard
import com.ghisa.domain.model.ExerciseSet
import com.ghisa.domain.model.progression.ProgressionSuggestion
import com.ghisa.domain.model.progression.ProgressionSuggestion.BuildVolume
import com.ghisa.domain.model.progression.ProgressionSuggestion.OverloadReady
import com.ghisa.domain.progression.EngineDefaults
import com.ghisa.domain.progression.WorkoutEngine
import com.ghisa.domain.progression.WorkoutSessionEngine
import com.ghisa.domain.units.fromKg
import com.ghisa.domain.units.label
import com.ghisa.feature.trend.TrendCard
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.pluralStringResource
import com.ghisa.R

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExerciseStatus(
    progressionSuggestion: ProgressionSuggestion,
    staleSessionsCount: Int,
    allSets: List<ExerciseSet>,
    exerciseId: String,
    staleThreshold: Int = 4,
    settings: AppSettings = AppSettings()
) {
    val isStale = staleSessionsCount >= staleThreshold
    val status = progressionSuggestion.toStatusCard(settings.unitSystem)
    var showSheet by remember { mutableStateOf(false) }

    Row(
        horizontalArrangement = Arrangement.spacedBy(AppSpacing.RowGap),
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
    ) {
        TrendCard(
            title = status.title,
            value = status.value,
            secondaryText = status.note,
            shape = if (isStale) {
                SegmentedShapes.segmentedShape(
                    exposedTop = true,
                    exposedBottom = true,
                    exposedLeft = true
                )
            } else {
                MaterialTheme.shapes.large
            },
            modifier = if (isStale) {
                Modifier.weight(1f).fillMaxHeight()
            } else {
                Modifier.fillMaxWidth()
            }
        )

        if (isStale) {
            TrendCard(
                title = stringResource(R.string.exstats_plateau),
                value = "$staleSessionsCount",
                secondaryText = pluralStringResource(R.plurals.sessions_without_progress, staleSessionsCount),
                modifier = Modifier.weight(1f).fillMaxHeight(),
                shape = SegmentedShapes.segmentedShape(
                    exposedTop = true,
                    exposedBottom = true,
                    exposedRight = true
                )
            )
        }
    }

    if (showSheet) {
        StaleSessionsModal(
            onDismissRequest = { showSheet = false },
            allSets = allSets,
            exerciseId = exerciseId,
            progressionSuggestion = progressionSuggestion,
            staleCount = staleSessionsCount,
            settings = settings
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun StaleSessionsModal(
    onDismissRequest: () -> Unit,
    allSets: List<ExerciseSet>,
    exerciseId: String,
    progressionSuggestion: ProgressionSuggestion,
    staleCount: Int,
    settings: AppSettings
) {
    val sheetData = remember(allSets, exerciseId, progressionSuggestion, staleCount, settings) {
        val setsForExercise = allSets.filter { it.exerciseId == exerciseId }.sortedByDescending { it.timestamp }
        val sessionThresholdMs = EngineDefaults.SESSION_THRESHOLD_MS
        val sessions = WorkoutSessionEngine.groupSetsIntoSessions(setsForExercise, sessionThresholdMs)

        val newestSet = setsForExercise.firstOrNull()
        val isSessionActive = newestSet != null &&
            (System.currentTimeMillis() - newestSet.timestamp) < sessionThresholdMs
        val completedSessions = if (isSessionActive) sessions.drop(1) else sessions

        val targetReps = when (progressionSuggestion) {
            is OverloadReady -> progressionSuggestion.targetReps
            is BuildVolume -> when (val r = progressionSuggestion.reason) {
                is ProgressionSuggestion.VolumeReason.StandardTarget -> r.targetReps
                else -> 0
            }
            else -> 0
        }

        val bestSetSelector = compareBy<ExerciseSet>({ it.weight }, { it.reps })
        val staleSessionsList = mutableListOf<List<ExerciseSet>>()

        for (session in completedSessions) {
            val refBestSet = session
                .filter { it.reps >= (targetReps / 2).coerceAtLeast(EngineDefaults.QUALITY_FLOOR) }
                .ifEmpty { session }
                .maxWithOrNull(bestSetSelector)

            if (refBestSet != null && refBestSet.reps < targetReps) {
                staleSessionsList.add(session)
                if (staleSessionsList.size >= staleCount) break
            } else {
                break
            }
        }

        val bestRepsList = staleSessionsList.map { s ->
            s.filter { it.reps >= (targetReps / 2).coerceAtLeast(EngineDefaults.QUALITY_FLOOR) }
                .ifEmpty { s }
                .maxWithOrNull(bestSetSelector)?.reps ?: 0
        }.reversed()

        val trendLabel = when {
            bestRepsList.isEmpty() -> "-"
            bestRepsList.zipWithNext().all { (a, b) -> b > a } -> "improving"
            bestRepsList.zipWithNext().all { (a, b) -> b < a } -> "worsening"
            else -> "mixed"
        }

        SheetData(targetReps, staleSessionsList, trendLabel, bestSetSelector)
    }

    val dateFormatter = LocalAppDateFormatter.current

    AppModalSheet(
        title = stringResource(R.string.exstats_stale_title, sheetData.sessions.size),
        onDismissRequest = onDismissRequest,
        scrollable = false
    ) {
        if (sheetData.targetReps > 0) {
            Text(
                text = stringResource(R.string.prog_target, GhisaGrammarFormatter.formatReps(sheetData.targetReps)),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = AppAlpha.Muted)
            )
        }

        LazyColumn {
            items(sheetData.sessions) { session ->
                val bestSet = session
                    .filter { it.reps >= (sheetData.targetReps / 2).coerceAtLeast(EngineDefaults.QUALITY_FLOOR) }
                    .ifEmpty { session }
                    .maxWithOrNull(sheetData.selector)

                val ts = session.maxOfOrNull { it.timestamp } ?: 0L
                val dateStr = if (ts > 0L) dateFormatter.dateLong(ts) else "-"

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = dateStr,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    if (bestSet != null) {
                        val delta = if (sheetData.targetReps > 0) bestSet.reps - sheetData.targetReps else 0
                        val deltaStr = if (delta < 0) "$delta" else "+$delta"
                        val unit = settings.unitSystem
                        val displayWeight = unit.fromKg(bestSet.weight)
                        val setLabel = if (bestSet.durationSeconds != null) GhisaGrammarFormatter.formatDuration(bestSet.durationSeconds ?: 0) else if (bestSet.weight <= 0f) "${GhisaGrammarFormatter.formatReps(bestSet.reps)}  ($deltaStr)" else "${WorkoutMathEngine.formatWeight(displayWeight)}${unit.label()} × ${bestSet.reps}  ($deltaStr)"

                        Text(
                            text = setLabel,
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Bold
                        )
                    } else {
                        Text(
                            text = "-",
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

private data class SheetData(
    val targetReps: Int,
    val sessions: List<List<ExerciseSet>>,
    val trendLabel: String,
    val selector: Comparator<ExerciseSet>
)
