package com.ferrea.feature.trend.general.components

import com.ferrea.core.designsystem.AppSpacing
import com.ferrea.core.ui.components.ListScrollbar
import androidx.compose.foundation.layout.Box
import com.ferrea.core.designsystem.ScreenPadding
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ferrea.domain.progression.EngineDefaults
import com.ferrea.core.ui.components.LoadingContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import com.ferrea.core.ui.components.EmptyStatePlaceholder
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.ferrea.domain.mappers.repsLeft
import com.ferrea.domain.mappers.repsToTarget
import com.ferrea.domain.mappers.toWeightBuildListText
import com.ferrea.domain.mappers.toWeightReadyListText
import com.ferrea.domain.mappers.toBuildListText
import com.ferrea.domain.mappers.toReadyListText
import com.ferrea.domain.model.progression.ProgressionSuggestion
import com.ferrea.domain.model.progression.MetricReason
import com.ferrea.domain.model.progression.MetricUnit
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.ferrea.core.ui.components.ExerciseListItem
import com.ferrea.core.ui.components.ScreenFooter
import com.ferrea.core.ui.components.ScreenIntro
import com.ferrea.core.ui.components.SectionHeader
import com.ferrea.core.ui.utils.rememberFadeSwap
import com.ferrea.domain.formatter.FerreaGrammarFormatter
import com.ferrea.core.ui.components.FullscreenScaffold
import com.ferrea.domain.model.progression.ProgressionCategory
import com.ferrea.feature.trend.ExerciseProgression
import com.ferrea.feature.trend.TrendViewModel
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.pluralStringResource
import com.ferrea.R

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProgressionDetailScreen(
    category: ProgressionCategory,
    onBackClick: () -> Unit,
    onExerciseClick: (String) -> Unit,
    viewModel: TrendViewModel = hiltViewModel()
) {
    val byCategory by viewModel.progressionByCategory.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()

    var isAscending by remember { mutableStateOf(true) }
    // The rows fade out and in while the order flips; the icon answers at once.
    val fade = rememberFadeSwap(isAscending)

    val isDataLoaded by viewModel.isDataLoaded.collectAsStateWithLifecycle()

    val categoryExercises = remember(byCategory, fade.shown) {
        val baseList = byCategory[category] ?: emptyList()

        val sortedList = when (category) {
            ProgressionCategory.READY_TO_OVERLOAD -> {
                baseList.sortedBy { it.progression.nextWeight }.reversed()
            }

            ProgressionCategory.BUILD_VOLUME -> {
                baseList.sortedBy {
                    it.repsOnlyReason()?.repsLeft()
                        ?: it.progression.repsToTarget(it.exercise.preferredTargetReps)
                }
            }

            else -> baseList
        }

        if (fade.shown) sortedList else sortedList.reversed()
    }

    // On the same target for as many sessions as the plateau setting: listed first, under their own title.
    val (stalled, others) = remember(categoryExercises, category, settings.plateauThreshold) {
        categoryExercises.partition {
            category == ProgressionCategory.BUILD_VOLUME &&
                it.progression.staleSessionsCount >= settings.plateauThreshold
        }
    }

    val title =
        if (category == ProgressionCategory.READY_TO_OVERLOAD) stringResource(R.string.stats_new_targets)
        else stringResource(R.string.stats_same_target)

    val introTitle = pluralStringResource(R.plurals.exercises, categoryExercises.size, categoryExercises.size)
    val introDescription =
        if (category == ProgressionCategory.READY_TO_OVERLOAD) stringResource(R.string.stats_ready_intro)
        else stringResource(R.string.stats_more_reps_intro)

    val listState = rememberLazyListState()

    FullscreenScaffold(
        title = title,
        onBack = onBackClick,
        scrollState = listState,
        modifier = Modifier.fillMaxSize(),
        actions = {
            IconButton(onClick = { isAscending = !isAscending }) {
                val rotationAngle = when (category) {
                    ProgressionCategory.BUILD_VOLUME -> {
                        if (isAscending) 180f else 0f
                    }

                    ProgressionCategory.READY_TO_OVERLOAD -> {
                        if (isAscending) 0f else 180f
                    }

                    else -> 0f
                }

                Icon(
                    imageVector = Icons.Default.FilterList,
                    contentDescription = stringResource(R.string.stats_sort_list),
                    modifier = Modifier.rotate(rotationAngle)
                )
            }
        }
    ) { bottomInset ->
        LoadingContent(isLoaded = isDataLoaded) {
            Box(modifier = Modifier.fillMaxSize()) {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = ScreenPadding.ListBottom + bottomInset),
                    verticalArrangement = Arrangement.spacedBy(AppSpacing.RowGap)
                ) {
                    if (categoryExercises.isEmpty()) {
                        item {
                            EmptyStatePlaceholder(
                                title = stringResource(R.string.stats_no_exercises),
                                subtitle = stringResource(
                                    if (category == ProgressionCategory.READY_TO_OVERLOAD) R.string.stats_ready_empty
                                    else R.string.stats_building_empty,
                                    EngineDefaults.RECENT_WINDOW_DAYS
                                ),
                                icon = Icons.Outlined.FitnessCenter,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = ScreenPadding.PlaceholderVertical)
                            )
                        }
                    } else {
                        item {
                            ScreenIntro(title = introTitle, description = introDescription)

                            // A section title brings its own space.
                            if (stalled.isEmpty()) Spacer(modifier = Modifier.height(16.dp))
                        }
                    }

                    fun rows(list: List<ExerciseProgression>, showSessions: Boolean) {
                        itemsIndexed(list) { index, item ->
                            ExerciseListItem(
                                modifier = Modifier.graphicsLayer { alpha = fade.alpha },
                                exercise = item.exercise,
                                unitSystem = settings.unitSystem,
                                onClick = { onExerciseClick(item.exercise.id) },
                                isFirst = index == 0,
                                isLast = index == list.lastIndex,
                                trailingContent = {
                                    val repsReason = item.repsOnlyReason()
                                    when (category) {
                                        ProgressionCategory.READY_TO_OVERLOAD -> {
                                            val (from, to) = repsReason?.toReadyListText(item.metricUnit())
                                                ?: item.progression.toWeightReadyListText(
                                                    item.exercise.preferredTargetReps, settings.unitSystem
                                                )
                                            JumpTrailing(from = from, to = to)
                                        }

                                        ProgressionCategory.BUILD_VOLUME -> {
                                            val (left, detail) = repsReason?.toBuildListText(item.metricUnit())
                                                ?: item.progression.toWeightBuildListText(
                                                    item.exercise.preferredTargetReps, settings.unitSystem
                                                )
                                            val sessions = item.progression.staleSessionsCount
                                            ProgressTrailing(
                                                left = left,
                                                detail = detail,
                                                sessions = if (showSessions) {
                                                    pluralStringResource(R.plurals.sessions, sessions, sessions)
                                                } else null
                                            )
                                        }

                                        else -> {}
                                    }
                                }
                            )
                        }
                    }

                    if (stalled.isNotEmpty()) {
                        item { SectionHeader(stringResource(R.string.stats_plateau_count, stalled.size)) }
                        rows(stalled, showSessions = true)
                        if (others.isNotEmpty()) {
                            item { SectionHeader(stringResource(R.string.stats_other_exercises)) }
                        }
                    }
                    rows(others, showSessions = false)

                    // An exercise that is missing has a reason; the empty state gives its own.
                    if (categoryExercises.isNotEmpty()) {
                        item {
                            ScreenFooter(
                                listOf(stringResource(R.string.stats_listed_help, EngineDefaults.RECENT_WINDOW_DAYS))
                            )
                        }
                    }
                }
                ListScrollbar(
                    state = listState,
                    contentPadding = PaddingValues(bottom = ScreenPadding.ListBottom + bottomInset)
                )
            }
        }
    }
}

private fun ExerciseProgression.repsOnlyReason(): MetricReason? =
    (progression.progressionSuggestion as? ProgressionSuggestion.SingleMetric)?.reason

private fun ExerciseProgression.metricUnit(): MetricUnit =
    (progression.progressionSuggestion as? ProgressionSuggestion.SingleMetric)?.unit ?: MetricUnit.REPS

@Composable
private fun JumpTrailing(from: String, to: String) {
    Column(horizontalAlignment = Alignment.End) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = from,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Text(
            text = to,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.Medium
        )
    }
}

@Composable
private fun ProgressTrailing(left: String, detail: String, sessions: String? = null) {
    Column(horizontalAlignment = Alignment.End) {
        Text(
            text = left,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.Medium
        )
        Text(
            text = detail,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (sessions != null) {
            Text(
                text = sessions,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
