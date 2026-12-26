package com.ferrea.feature.logging.components

import com.ferrea.core.designsystem.AppSizes
import com.ferrea.core.designsystem.AppSpacing
import androidx.compose.ui.graphics.Color
import com.ferrea.domain.model.progression.TargetOption
import com.ferrea.domain.progression.WorkoutMathEngine
import com.ferrea.core.designsystem.AppAlpha
import com.ferrea.core.ui.utils.AppMotion
import com.ferrea.core.ui.components.StatusLabel
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.ferrea.domain.formatter.FerreaGrammarFormatter
import com.ferrea.domain.units.UnitSystem
import com.ferrea.domain.mappers.toDisplayMessage
import com.ferrea.domain.model.progression.ProgressionCategory
import com.ferrea.domain.model.progression.ProgressionState
import com.ferrea.domain.model.progression.ProgressionSuggestion
import com.ferrea.domain.model.progression.MetricReason
import com.ferrea.domain.model.progression.MetricUnit
import com.ferrea.domain.units.label
import androidx.compose.ui.res.stringResource
import com.ferrea.R
import com.ferrea.core.locale.appString
import com.ferrea.domain.text.Count

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExerciseSuggestion(
    selectedExerciseId: String = "-1",
    progressionState: ProgressionState,
    unitSystem: UnitSystem = UnitSystem.METRIC,
    plannedSets: Int? = null,
    isInteractive: Boolean = true,
    modifier: Modifier = Modifier
) {
    val hasHistory = progressionState.daysCount != 0
    val haptic = LocalHapticFeedback.current

    var showRecentSessions by rememberSaveable { mutableStateOf(false) }
    if (showRecentSessions) {
        RecentSessionsBottomSheet(
            sets = progressionState.previousSessionSets,
            unitSystem = unitSystem,
            initialTargetWeight = progressionState.previousWeight,
            onDismissRequest = { showRecentSessions = false }
        )
    }

    val isGoalReachedState = progressionState.category == ProgressionCategory.GOAL_REACHED
    val isRepsOnly = progressionState.progressionSuggestion is ProgressionSuggestion.SingleMetric

    val currentNextValueKey = remember(progressionState.progressionSuggestion) {
        when (val suggestion = progressionState.progressionSuggestion) {
            is ProgressionSuggestion.GoalReached -> "${suggestion.nextWeight}_${suggestion.targetReps}"
            is ProgressionSuggestion.SingleMetric -> {
                (suggestion.reason as? MetricReason.GoalReached)?.nextTarget?.toString() ?: ""
            }
            else -> ""
        }
    }

    var previousState by remember(selectedExerciseId) {
        mutableStateOf<Pair<ProgressionCategory, String>?>(null)
    }

    LaunchedEffect(selectedExerciseId, progressionState.category, currentNextValueKey) {
        if (previousState != null) {
            val wasGoalReached = previousState?.first == ProgressionCategory.GOAL_REACHED
            val nextValueChanged = previousState?.second != currentNextValueKey
            val isLiveTransition = isGoalReachedState && (!wasGoalReached || nextValueChanged)

            if (isLiveTransition) {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            }
        }
        previousState = progressionState.category to currentNextValueKey
    }

    if (!hasHistory) {
        FirstSessionCard(
            suggestion = progressionState.progressionSuggestion,
            modifier = modifier
        )
    } else {
        TrackedExerciseCard(
            selectedExerciseId = selectedExerciseId,
            progressionState = progressionState,
            unitSystem = unitSystem,
            plannedSets = plannedSets,
            isInteractive = isInteractive,
            onShowRecentSessions = { showRecentSessions = true },
            modifier = modifier
        )
    }
}

@Composable
private fun FirstSessionCard(
    suggestion: ProgressionSuggestion,
    modifier: Modifier = Modifier,
) {
    val isRepsOnly = suggestion is ProgressionSuggestion.SingleMetric
    val isTimed = (suggestion as? ProgressionSuggestion.SingleMetric)?.unit == MetricUnit.SECONDS
    val targetReps = if (suggestion is ProgressionSuggestion.StartTracking) suggestion.targetReps else 10

    ExerciseSuggestionCard(
        modifier = modifier,
        headerLeft = {
            StatusLabel(text = stringResource(R.string.label_first_session), color = MaterialTheme.colorScheme.onSurfaceVariant)
        },
        headerRight = {
            Surface(
                color = MaterialTheme.colorScheme.secondaryContainer,
                shape = MaterialTheme.shapes.extraSmall
            ) {
                Text(
                    text = stringResource(R.string.card_new_exercise),
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                LabeledValue(
                    label = stringResource(R.string.card_target),
                    value = if (isTimed) stringResource(R.string.card_as_long) else if (isRepsOnly) stringResource(R.string.card_as_many) else FerreaGrammarFormatter.formatFirstSessionPlaceholder(targetReps),
                    valueColor = MaterialTheme.colorScheme.secondary
                )
            }

            Text(
                text = stringResource(
                    if (isTimed) R.string.card_first_timed
                    else if (isRepsOnly) R.string.card_first_reps
                    else R.string.card_first_weight
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun TrackedExerciseCard(
    selectedExerciseId: String,
    progressionState: ProgressionState,
    unitSystem: UnitSystem,
    plannedSets: Int?,
    isInteractive: Boolean,
    onShowRecentSessions: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val statusColor = MaterialTheme.colorScheme.primary
    val suggestion = progressionState.progressionSuggestion
    val isGoalReachedState = progressionState.category == ProgressionCategory.GOAL_REACHED
    val isRepsOnly = suggestion is ProgressionSuggestion.SingleMetric
    val metricUnit = (suggestion as? ProgressionSuggestion.SingleMetric)?.unit ?: MetricUnit.REPS
    val isUserDone = plannedSets != null && plannedSets > 0 && progressionState.setsToday >= plannedSets

    val (statusText, statusMessage) = suggestion.toDisplayMessage(unitSystem, progressionState.repsAtNextWeight)
    val displayMatrix = displayMatrixOf(progressionState.targetMatrix, isRepsOnly)
    val repsGoalReason = (suggestion as? ProgressionSuggestion.SingleMetric)?.reason as? MetricReason.GoalReached

    Column(modifier = modifier) {
        ExerciseSuggestionCard(
            headerLeft = {
                CardStatusHeader(
                    text = headerStatusText(
                        suggestion = suggestion,
                        statusText = statusText,
                        isGoalReachedState = isGoalReachedState,
                        isUserDone = isUserDone,
                        unitSystem = unitSystem
                    ),
                    color = statusColor,
                )
            },
            headerRight = {
                LastSessionHeader(
                    progressionState = progressionState,
                    unitSystem = unitSystem,
                    isRepsOnly = isRepsOnly,
                    metricUnit = metricUnit,
                    isInteractive = isInteractive,
                    onClick = onShowRecentSessions
                )
            }
        ) {
            when {
                displayMatrix != null -> MatrixCardContent(
                    displayMatrix = displayMatrix,
                    selectedExerciseId = selectedExerciseId,
                    progressionState = progressionState,
                    isGoalReachedState = isGoalReachedState,
                    isUserDone = isUserDone,
                    statusColor = statusColor,
                    unitSystem = unitSystem,
                )

                isGoalReachedState && repsGoalReason != null -> RepsGoalContent(
                    reason = repsGoalReason,
                    unit = metricUnit,
                    isUserDone = isUserDone,
                    statusColor = statusColor,
                )

                suggestion is ProgressionSuggestion.SingleMetric && suggestion.reason !is MetricReason.FirstSession ->
                    RepsTargetContent(reason = suggestion.reason, unit = metricUnit, statusColor = statusColor)

                else -> Text(
                    text = statusMessage,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}

private fun displayMatrixOf(matrix: List<TargetOption>, isRepsOnly: Boolean): List<TargetOption>? = when {
    isRepsOnly || matrix.isEmpty() -> null
    matrix.size >= 3 -> listOf(matrix.first(), matrix[matrix.size / 2], matrix.last())
    else -> listOf(matrix.first(), matrix.first(), matrix.last())
}

private fun headerStatusText(
    suggestion: ProgressionSuggestion,
    statusText: String,
    isGoalReachedState: Boolean,
    isUserDone: Boolean,
    unitSystem: UnitSystem,
): String {
    val weightGoal = suggestion as? ProgressionSuggestion.GoalReached
    val repsGoal = (suggestion as? ProgressionSuggestion.SingleMetric)?.reason as? MetricReason.GoalReached
    val metricUnit = (suggestion as? ProgressionSuggestion.SingleMetric)?.unit ?: MetricUnit.REPS
    val hasGoalDetails = isGoalReachedState && (weightGoal != null || repsGoal != null)

    return when {
        isUserDone && hasGoalDetails -> appString(R.string.card_done_goal)
        isGoalReachedState && weightGoal != null -> {
            appString(
                R.string.card_goal_value,
                FerreaGrammarFormatter.formatSetCompact(weightGoal.weight, weightGoal.targetReps, unitSystem)
            )
        }
        isGoalReachedState && repsGoal != null ->
            appString(R.string.card_goal_value, FerreaGrammarFormatter.formatMetric(repsGoal.cleared, metricUnit))
        isUserDone -> appString(R.string.card_done)
        else -> statusText
    }
}

@Composable
private fun CardStatusHeader(text: String, color: Color) {
    AnimatedContent(
        targetState = text,
        transitionSpec = {
            fadeIn(animationSpec = AppMotion.longSpec()) togetherWith fadeOut(animationSpec = AppMotion.longSpec())
        },
        label = "HeaderStatusCrossfade"
    ) { current ->
        StatusLabel(text = current, color = color)
    }
}

@Composable
private fun LastSessionHeader(
    progressionState: ProgressionState,
    unitSystem: UnitSystem,
    isRepsOnly: Boolean,
    metricUnit: MetricUnit,
    isInteractive: Boolean,
    onClick: () -> Unit,
) {
    val text = FerreaGrammarFormatter.formatLastSessionHeader(
        hasHistory = progressionState.previousSessionSets.isNotEmpty() || progressionState.previousReps > 0,
        weight = progressionState.lighterSession?.weight ?: progressionState.previousWeight,
        reps = progressionState.lighterSession?.reps ?: progressionState.previousReps,
        unit = unitSystem,
        isRepsOnly = isRepsOnly,
        metricUnit = metricUnit
    )

    // The chip looks the same whether or not it can be tapped (the welcome guide shows the real card, not
    // an interactive one), so the guide matches the card. Only tapping depends on [isInteractive].
    Row(
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .clip(MaterialTheme.shapes.small)
            .background(MaterialTheme.colorScheme.surfaceContainerHighest)
            .then(
                if (isInteractive) {
                    Modifier.clickable(
                        onClickLabel = stringResource(R.string.card_show_recent),
                        role = Role.Button,
                        onClick = onClick
                    )
                } else Modifier
            )
            .padding(start = 8.dp, end = 4.dp, top = 4.dp, bottom = 4.dp)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Icon(
            imageVector = Icons.Default.ChevronRight,
            contentDescription = null,
            modifier = Modifier.size(AppSizes.IconInline),
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun MatrixCardContent(
    displayMatrix: List<TargetOption>,
    selectedExerciseId: String,
    progressionState: ProgressionState,
    isGoalReachedState: Boolean,
    isUserDone: Boolean,
    statusColor: Color,
    unitSystem: UnitSystem,
) {
    val unitWord = FerreaGrammarFormatter.spokenUnit(unitSystem)
    val isPostSet = progressionState.setsToday >= 1

    val dashboardState = when {
        !isPostSet -> DashboardState.CALIBRATION
        isUserDone && isGoalReachedState -> DashboardState.DONE_REACHED
        isUserDone && !isGoalReachedState -> DashboardState.DONE_NOT_REACHED
        !isUserDone && isGoalReachedState -> DashboardState.IN_PROGRESS_REACHED
        else -> DashboardState.IN_PROGRESS_NOT_REACHED
    }

    val centerWeight = displayMatrix.getOrNull(1)?.weight ?: displayMatrix.firstOrNull()?.weight ?: 0f
    val targetAheadOfToday = centerWeight - progressionState.latestWeight > 0.001f

    val matrix = @Composable {
        MatrixDisplayContent(
            dashboardState = dashboardState,
            displayMatrix = displayMatrix,
            backOff = progressionState.backOff,
            statusColor = statusColor,
            unitSystem = unitSystem,
            unitWord = unitWord,
            selectedExerciseId = selectedExerciseId,
            targetAheadOfToday = targetAheadOfToday,
            lighterSessionSkipped = progressionState.lighterSession != null
        )
    }

    if (isGoalReachedState) {
        val goal = progressionState.progressionSuggestion as? ProgressionSuggestion.GoalReached
        val cleared = goal?.weight?.let { WorkoutMathEngine.formatWeight(it) } ?: ""
        val next = goal?.nextWeight?.let { WorkoutMathEngine.formatWeight(it) } ?: ""
        val reps = FerreaGrammarFormatter.formatReps(goal?.targetReps ?: 0)

        val spoken = stringResource(R.string.card_spoken_cleared_weight, cleared, unitWord, reps, next)

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .semantics {
                    liveRegion = LiveRegionMode.Polite
                    contentDescription = spoken
                }
        ) {
            matrix()
        }
    } else {
        matrix()
    }
}

@Composable
private fun RepsGoalContent(
    reason: MetricReason.GoalReached,
    unit: MetricUnit,
    isUserDone: Boolean,
    statusColor: Color,
) {
    val message = if (isUserDone) {
        stringResource(R.string.card_unlocked)
    } else {
        stringResource(R.string.caption_cleared_now)
    }
    val chipLabel = stringResource(if (isUserDone) R.string.card_next_session else R.string.card_next)

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )

        val spokenResult = stringResource(
            R.string.card_spoken_cleared,
            spokenMetric(reason.cleared, unit),
            spokenMetric(reason.nextTarget, unit)
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .semantics {
                    liveRegion = LiveRegionMode.Polite
                    contentDescription = spokenResult
                },
            contentAlignment = Alignment.Center
        ) {
            AnimatedContent(
                targetState = reason.nextTarget,
                transitionSpec = {
                    (slideInVertically(animationSpec = AppMotion.longSpec()) { height -> height } + fadeIn(animationSpec = AppMotion.longSpec())) togetherWith
                            (slideOutVertically(animationSpec = AppMotion.longSpec()) { height -> -height } + fadeOut(animationSpec = AppMotion.longSpec()))
                },
                label = "RepsNextSlide"
            ) { nextReps ->
                LabeledValue(
                    label = chipLabel,
                    value = FerreaGrammarFormatter.formatMetric(nextReps, unit),
                    valueColor = statusColor
                )
            }
                }
    }
}

/**
 * The card body of a reps-only exercise before the target is cleared: TARGET over the rep count,
 * centered like the weight matrix, with a muted caption for the context.
 */
@Composable
private fun RepsTargetContent(reason: MetricReason, unit: MetricUnit, statusColor: Color) {
    val (target, caption) = when (reason) {
        is MetricReason.Target ->
            reason.target to stringResource(R.string.card_last_best, FerreaGrammarFormatter.formatMetric(reason.lastBest, unit))
        is MetricReason.Remaining ->
            reason.target to stringResource(R.string.card_to_go, FerreaGrammarFormatter.formatMetric(reason.repsLeft, unit))
        is MetricReason.AtCeiling ->
            reason.ceiling to stringResource(R.string.card_stays_ceiling)
        else -> return
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(AppSpacing.Md),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        LabeledValue(
            label = stringResource(R.string.card_target),
            value = FerreaGrammarFormatter.formatMetric(target, unit),
            valueColor = statusColor
        )
        Text(
            text = caption,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

/** A single-number value spelled out for screen readers: "8 reps" or "45 seconds". */
private fun spokenMetric(value: Int, unit: MetricUnit): String = when (unit) {
    MetricUnit.REPS -> FerreaGrammarFormatter.formatCount(value, Count.REPS_SPOKEN)
    MetricUnit.SECONDS -> FerreaGrammarFormatter.describeDuration(value)
}

/** A small tonal label above a bold value, such as TARGET over the first session target. */
@Composable
private fun LabeledValue(label: String, value: String, valueColor: Color) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Surface(
            color = MaterialTheme.colorScheme.secondaryContainer,
            shape = MaterialTheme.shapes.small
        ) {
            Text(
                text = label,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold
            )
        }
        Text(
            text = value,
            style = MaterialTheme.typography.bodyLarge,
            color = valueColor,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun ExerciseSuggestionCard(
    modifier: Modifier = Modifier,
    headerLeft: @Composable () -> Unit,
    headerRight: @Composable () -> Unit,
    content: @Composable () -> Unit,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .background(
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                shape = MaterialTheme.shapes.large
            )
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Flows so that large font sizes move the right side to its own line.
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalArrangement = Arrangement.spacedBy(4.dp),
            itemVerticalAlignment = Alignment.CenterVertically
        ) {
            Box(modifier = Modifier.padding(end = 8.dp)) { headerLeft() }
            headerRight()
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = AppAlpha.Divider))

        content()
    }
}
