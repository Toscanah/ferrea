package com.ferrea.feature.trend.general

import com.ferrea.core.designsystem.AppSpacing
import com.ferrea.core.designsystem.ScreenPadding
import com.ferrea.domain.stats.TrainingDay
import java.time.LocalDate
import androidx.compose.foundation.lazy.LazyListState
import com.ferrea.core.ui.components.SectionHeader
import com.ferrea.data.local.datastore.AppSettings
import com.ferrea.domain.model.Exercise
import com.ferrea.domain.model.ExerciseSet
import com.ferrea.domain.model.progression.ProgressionCategory
import com.ferrea.domain.model.progression.ProgressionState
import com.ferrea.core.ui.components.rows.SegmentedRowSurface
import com.ferrea.core.ui.components.rows.SegmentedRowPosition
import com.ferrea.core.ui.components.rows.SegmentedRowContent
import com.ferrea.app.AppFeatures
import com.ferrea.app.DevFlags
import androidx.compose.material3.IconButton
import androidx.compose.material3.Icon
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.ferrea.feature.trend.general.components.ScoreDetailsSheet
import com.ferrea.feature.trend.general.components.StrengthCurveCard
import com.ferrea.domain.progression.StrengthRange
import com.ferrea.feature.trend.StrengthResult
import com.ferrea.feature.trend.general.components.StrengthPendingCard
import com.ferrea.core.ui.components.EmptyStatePlaceholder
import com.ferrea.core.ui.utils.rememberCurrentDay
import com.ferrea.domain.stats.isListedInProgress
import com.ferrea.domain.stats.targetShares
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.Alignment
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.ferrea.core.designsystem.shapes.SegmentedShapes
import com.ferrea.feature.trend.DashboardAction
import com.ferrea.feature.trend.general.components.ActiveOverloads
import com.ferrea.feature.trend.general.components.ConsistencyGrid
import com.ferrea.feature.trend.general.components.LifetimeTonnage
import com.ferrea.feature.trend.general.components.NeedVolume
import androidx.compose.ui.res.stringResource
import com.ferrea.R

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GeneralDashboard(
    allSets: List<ExerciseSet>,
    allExercises: List<Exercise>,
    settings: AppSettings,
    isSupporter: Boolean,
    isSupportCardDismissed: Boolean,
    getProgression: (exerciseId: String, sets: List<ExerciseSet>) -> ProgressionState,
    onDismissSupportCard: () -> Unit,
    onAction: (DashboardAction) -> Unit,
    listState: LazyListState,
    trainingDays: Map<LocalDate, TrainingDay> = emptyMap(),
    /** Null while the strength curve is being worked out. */
    strength: StrengthResult? = null,
    strengthRange: StrengthRange = StrengthRange.ALL,
    onStrengthRangeSelected: (StrengthRange) -> Unit = {},
    contentPadding: PaddingValues = PaddingValues(),
) {
    val filteredSets = remember(allSets) { allSets.filter { !it.isWarmup } }
    val groupedSetsById = remember(filteredSets) { filteredSets.groupBy { it.exerciseId } }
    val today by rememberCurrentDay()
    // The same exercises the two lists behind the cards show.
    val categoryCounts = remember(groupedSetsById, allExercises, settings, today) {
        val byId = allExercises.associateBy { it.id }
        val now = System.currentTimeMillis()
        groupedSetsById
            .mapNotNull { (exerciseId, sets) ->
                val exercise = byId[exerciseId] ?: return@mapNotNull null
                val state = getProgression(exerciseId, sets)
                if (!isListedInProgress(exercise, state, sets.maxOf { it.timestamp }, now)) return@mapNotNull null
                val category = state.category
                if (category == ProgressionCategory.GOAL_REACHED) ProgressionCategory.READY_TO_OVERLOAD else category
            }
            .groupingBy { it }
            .eachCount()
    }
    val showSupportCard = remember(filteredSets, isSupporter, isSupportCardDismissed) {
        AppFeatures.TIPS_ENABLED && (
            DevFlags.FORCE_SUPPORT_CARD ||
                SupportPrompt.shouldShow(filteredSets, isSupporter, isSupportCardDismissed)
            )
    }

    // Nothing to summarize before the first working set: one placeholder instead of empty cards.
    if (filteredSets.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            EmptyStatePlaceholder(
                title = stringResource(R.string.stats_empty_title),
                subtitle = stringResource(R.string.stats_empty_body),
                icon = Icons.Outlined.Analytics
            )
        }
        return
    }

    var showScoreDetails by rememberSaveable { mutableStateOf(false) }
    if (AppFeatures.SCORE_DETAILS_ENABLED && showScoreDetails) {
        ScoreDetailsSheet(
            allSets = allSets,
            allExercises = allExercises,
            settings = settings,
            onDismiss = { showScoreDetails = false }
        )
    }

    Box(modifier = Modifier.fillMaxSize()) {
    LazyColumn(
        state = listState,
        modifier = Modifier
            .fillMaxSize(),
        contentPadding = PaddingValues(
            bottom = contentPadding.calculateBottomPadding() + ScreenPadding.ListBottom
        ),
        verticalArrangement = Arrangement.spacedBy(AppSpacing.RowGap),
    ) {
        item {
            SectionHeader(title = stringResource(R.string.stats_typical_lift), isFirst = true)
        }

        item {
            val curve = strength?.curve
            if (curve != null) {
                StrengthCurveCard(
                    curve = curve,
                    range = strengthRange,
                    onRangeSelected = onStrengthRangeSelected,
                    onClick = { onAction(DashboardAction.OpenStrengthDetail) }
                )
            } else if (strength != null) {
                StrengthPendingCard()
            }
        }

        if (showSupportCard) {
            item {
                // 8dp under the strength card in all: the row gap plus this.
                Spacer(modifier = Modifier.height(AppSpacing.Sm - AppSpacing.RowGap))
                SegmentedRowSurface(
                    position = SegmentedRowPosition.SINGLE,
                    onClick = {
                        onDismissSupportCard()
                        onAction(DashboardAction.OpenSupport)
                    }
                ) {
                    SegmentedRowContent(
                        title = stringResource(R.string.stats_support_title),
                        description = stringResource(R.string.stats_support_body),
                        trailingContent = {
                            IconButton(onClick = onDismissSupportCard) {
                                Icon(Icons.Default.Close, contentDescription = stringResource(R.string.common_dismiss))
                            }
                        }
                    )
                }
            }
        }

        item {
            SectionHeader(title = stringResource(R.string.stats_totals))
        }

        item {
            LifetimeTonnage(
                allSets = filteredSets,
                unitSystem = settings.unitSystem,
                modifier = Modifier.fillMaxWidth(),
                shape = SegmentedShapes.segmentedShape(
                    exposedLeft = true,
                    exposedRight = true,
                    exposedTop = true
                ),
                onAction = onAction
            )
        }

        item {
            val newCount = categoryCounts[ProgressionCategory.READY_TO_OVERLOAD] ?: 0
            val sameCount = categoryCounts[ProgressionCategory.BUILD_VOLUME] ?: 0
            val shares = targetShares(newCount, sameCount)
            Row(
                horizontalArrangement = Arrangement.spacedBy(AppSpacing.RowGap),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Max)
            ) {
                ActiveOverloads(
                    count = newCount,
                    share = shares?.let { stringResource(R.string.stats_target_share, it.newPercent, it.total) },
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    shape = SegmentedShapes.segmentedShape(
                        exposedLeft = true,
                        exposedBottom = true
                    ),
                    onAction = onAction
                )

                NeedVolume(
                    count = sameCount,
                    share = shares?.let { stringResource(R.string.stats_target_share, it.samePercent, it.total) },
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    shape = SegmentedShapes.segmentedShape(
                        exposedRight = true,
                        exposedBottom = true
                    ),
                    onAction = onAction
                )
            }
        }

        item {
            SectionHeader(title = stringResource(R.string.stats_consistency))
        }

        item {
            ConsistencyGrid(
                trainingDays = trainingDays,
                onOpenDay = { onAction(DashboardAction.OpenHistoryDay(it)) }
            )
        }
    }

    // Personal use only, see AppFeatures.SCORE_DETAILS_ENABLED.
    if (AppFeatures.SCORE_DETAILS_ENABLED) {
        SmallFloatingActionButton(
            onClick = { showScoreDetails = true },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = AppSpacing.Lg, bottom = contentPadding.calculateBottomPadding() + AppSpacing.Lg)
        ) {
            Icon(Icons.Outlined.Calculate, contentDescription = "How the banner is scored")
        }
    }
    }
}
