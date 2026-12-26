package com.ferrea.feature.trend.exercise

import com.ferrea.core.designsystem.ScreenPadding
import androidx.compose.foundation.lazy.LazyListState
import com.ferrea.core.ui.components.SectionHeader
import com.ferrea.data.local.datastore.AppSettings
import com.ferrea.domain.model.Exercise
import com.ferrea.domain.model.ExerciseSet
import com.ferrea.domain.model.progression.MetricUnit
import com.ferrea.domain.model.progression.ProgressionState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.ui.Alignment
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Spacer
import com.ferrea.core.designsystem.AppSpacing
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.ferrea.core.ui.components.EmptyStatePlaceholder
import com.ferrea.domain.model.ProgressionMode
import com.ferrea.feature.trend.exercise.components.BestRecentPerformance
import com.ferrea.feature.trend.exercise.components.ExerciseStatus
import com.ferrea.feature.trend.exercise.components.OneRMHighlights
import com.ferrea.feature.trend.exercise.components.SessionsCard
import com.ferrea.feature.trend.exercise.components.ExerciseTrendGraph
import androidx.compose.ui.res.stringResource
import com.ferrea.R
import com.ferrea.core.locale.appString

@Composable
fun ExerciseDashboard(
    allSets: List<ExerciseSet>,
    allExercises: List<Exercise>,
    settings: AppSettings,
    selectedExerciseId: String,
    getProgression: (exerciseId: String) -> ProgressionState,
    onExerciseSelected: (String) -> Unit,
    listState: LazyListState,
    contentPadding: PaddingValues = PaddingValues()
) {

    val filteredSets = remember(allSets) { allSets.filter { !it.isWarmup } }

    val progressionState = remember(selectedExerciseId, allSets, allExercises, settings) {
        getProgression(selectedExerciseId)
    }

    val emptyTitle: String?
    val emptySubtitle: String?
    when {
        selectedExerciseId == "-1" -> {
            emptyTitle = appString(R.string.common_no_exercise_selected)
            emptySubtitle = appString(R.string.exstats_empty_select)
        }

        // No working set yet: every card would show zeros or dashes, so show one note.
        filteredSets.none { it.exerciseId == selectedExerciseId } -> {
            emptyTitle = appString(R.string.exstats_no_sets_title)
            emptySubtitle = appString(R.string.exstats_no_sets_body)
        }

        else -> {
            emptyTitle = null
            emptySubtitle = null
        }
    }

    // The note is centered in the whole tab, exactly where Overview's is, so switching tabs never
    // shifts it; the selector sits on top of that space.
    if (emptyTitle != null && emptySubtitle != null) {
        Box(modifier = Modifier.fillMaxSize()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                EmptyStatePlaceholder(
                    title = emptyTitle,
                    subtitle = emptySubtitle,
                    icon = Icons.Outlined.Analytics
                )
            }
            Column(modifier = Modifier.fillMaxWidth()) {
                Spacer(modifier = Modifier.height(16.dp))
                ExerciseSelection(
                    exercises = allExercises,
                    allSets = allSets,
                    settings = settings,
                    selectedExerciseId = selectedExerciseId,
                    onExerciseSelected = onExerciseSelected
                )
            }
        }
        return
    }

    LazyColumn(
        state = listState,
        modifier = Modifier
            .fillMaxSize(),
        contentPadding = PaddingValues(
            top = AppSpacing.Lg,
            bottom = contentPadding.calculateBottomPadding() + ScreenPadding.ListBottom
        ),
        verticalArrangement = Arrangement.spacedBy(AppSpacing.RowGap),
    ) {
        item {
            ExerciseSelection(
                exercises = allExercises,
                allSets = allSets,
                settings = settings,
                selectedExerciseId = selectedExerciseId,
                onExerciseSelected = onExerciseSelected
            )
        }

        run {
            val selectedExercise = allExercises.find { it.id == selectedExerciseId }
            val isTimed = selectedExercise?.progressionMode == ProgressionMode.TIMED
            // Reps-only and timed exercises share the layout: one number to beat and no weight.
            val isRepsOnly = selectedExercise?.progressionMode == ProgressionMode.REPS_ONLY || isTimed
            val metricUnit = if (isTimed) MetricUnit.SECONDS else MetricUnit.REPS
            val exerciseSets = filteredSets.filter { it.exerciseId == selectedExerciseId }

            item {
                SectionHeader(title = stringResource(R.string.exstats_status))
            }

            item {
                ExerciseStatus(
                    progressionSuggestion = progressionState.progressionSuggestion,
                    staleSessionsCount = progressionState.staleSessionsCount,
                    staleThreshold = settings.plateauThreshold,
                    settings = settings
                )
            }

            item {
                SectionHeader(title = stringResource(R.string.exstats_progression))
            }

            if (isRepsOnly) {
                item {
                    BestRecentPerformance(
                        bestWeight = progressionState.bestWeight,
                        bestReps = progressionState.bestReps,
                        allTimeMaxWeightSet = progressionState.allTimeMaxWeightSet,
                        unitSystem = settings.unitSystem,
                        isRepsOnly = true,
                        metricUnit = metricUnit,
                        olderBestAt = progressionState.olderBestAt
                    )
                }

                item {
                    ExerciseTrendGraph(
                        allSessionTrends = progressionState.sessionTrends,
                        isRepsOnly = true,
                        metricUnit = metricUnit,
                        title = stringResource(R.string.exstats_performance),
                        unitSystem = settings.unitSystem
                    )
                }
                
                item {
                    OneRMHighlights(
                        progressionState,
                        filteredSets,
                        selectedExerciseId,
                        unitSystem = settings.unitSystem,
                        isRepsOnly = true,
                        isLast = false
                    )
                }

                item {
                    SessionsCard(exerciseSets, selectedExercise?.preferredTargetReps ?: 0, repsOnly = true)
                }
            } else {
                item {
                    BestRecentPerformance(
                        bestWeight = progressionState.bestWeight,
                        bestReps = progressionState.bestReps,
                        allTimeMaxWeightSet = progressionState.allTimeMaxWeightSet,
                        unitSystem = settings.unitSystem,
                        olderBestAt = progressionState.olderBestAt
                    )
                }

                item {
                    ExerciseTrendGraph(
                        allSessionTrends = progressionState.sessionTrends,
                        isRepsOnly = false,
                        title = stringResource(R.string.exstats_performance),
                        unitSystem = settings.unitSystem
                    )
                }

                item {
                    OneRMHighlights(
                        progressionState,
                        filteredSets,
                        selectedExerciseId,
                        unitSystem = settings.unitSystem,
                        isLast = false
                    )
                }

                item {
                    SessionsCard(exerciseSets, selectedExercise?.preferredTargetReps ?: 0, repsOnly = false)
                }
            }
        }
    }
}
