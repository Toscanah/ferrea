package com.ferrea.feature.logging.components.form

import androidx.compose.ui.unit.Dp
import com.ferrea.core.designsystem.AppSizes
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.draw.alpha
import androidx.compose.foundation.layout.RowScope
import com.ferrea.domain.formatter.FerreaGrammarFormatter
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.material3.Text
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.expandHorizontally
import com.ferrea.core.designsystem.AppAlpha
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.ui.graphics.vector.ImageVector
import com.ferrea.core.ui.utils.AppMotion
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.ferrea.domain.units.UnitSystem
import com.ferrea.domain.model.ExerciseSet
import com.ferrea.domain.model.StepScale
import com.ferrea.domain.progression.WorkoutEngine
import kotlinx.coroutines.launch
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.pluralStringResource
import com.ferrea.R
import com.ferrea.core.locale.appString

@Composable
fun PlannedSetsProgressBar(
    plannedSets: Int,
    setsForDay: List<ExerciseSet>,
    modifier: Modifier = Modifier
) {
    if (plannedSets <= 0) return

    val workingSetsCount = remember(setsForDay) { setsForDay.count { !it.isWarmup } }
    // The bar is the plan: it never grows past the planned sets. Sets beyond it show as "+N".
    val extraSets = (workingSetsCount - plannedSets).coerceAtLeast(0)
    val description = stringResource(
        R.string.log_planned_progress,
        pluralStringResource(R.plurals.sets, workingSetsCount, workingSetsCount),
        plannedSets
    )

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp)
            .clearAndSetSemantics { contentDescription = description },
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // An invisible twin of the "+N" label on the left keeps the bar centered under the timer.
        ExtraSetsLabel(extraSets = extraSets, modifier = Modifier.alpha(0f))

        for (segmentIndex in 0 until plannedSets) {
            val isFilled = segmentIndex < workingSetsCount

            val targetColor = when {
                !isFilled -> MaterialTheme.colorScheme.surfaceContainerHigh
                else -> MaterialTheme.colorScheme.onSurface
            }

            val segmentColor by animateColorAsState(
                targetValue = targetColor,
                animationSpec = AppMotion.longSpec(),
                label = "SegmentColor_$segmentIndex"
            )

            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(segmentColor)
            )
        }

        ExtraSetsLabel(extraSets = extraSets)
    }
}

@Composable
private fun RowScope.ExtraSetsLabel(extraSets: Int, modifier: Modifier = Modifier) {
    AnimatedVisibility(
        visible = extraSets > 0,
        enter = AppMotion.ExpandHorizontallyEnter,
        exit = AppMotion.ShrinkHorizontallyExit,
        modifier = modifier
    ) {
        Text(
            text = "+$extraSets",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
fun LoggingHistoryList(
    setsForDay: List<ExerciseSet>,
    modifier: Modifier = Modifier,
    unitSystem: UnitSystem = UnitSystem.METRIC,
    targetReps: Int = 8,
    initialTargetWeight: Float = 0f,
    stepScale: StepScale = StepScale.uniform(2.5f)
) {
    if (setsForDay.isEmpty()) return

    val goalClearedSetIds = remember(setsForDay, targetReps, initialTargetWeight, stepScale) {
        WorkoutEngine.findGoalClearedSetIds(
            sets = setsForDay,
            targetReps = targetReps,
            initialTargetWeight = initialTargetWeight,
            stepScale = stepScale
        )
    }

    val setDisplayLabels = remember(setsForDay) {
        var setCount = 0
        buildMap {
            setsForDay.forEach { set ->
                if (!set.isWarmup) {
                    setCount++
                    put(set.id, appString(R.string.log_set_number, setsForDay.size - setCount + 1))
                }
            }
        }
    }

    val rowHeight = 48.dp
    val itemSpacing = 2.dp

    val density = LocalDensity.current
    // The window's height, not the configuration's rounded screen height (which edge-to-edge skews).
    val windowHeightDp = with(density) { LocalWindowInfo.current.containerSize.height.toDp() }

    val maxVisibleItems = remember(windowHeightDp) { LogHistoryDefaults.visibleRows(windowHeightDp) }

    val maxHeight = remember(density, maxVisibleItems) {
        with(density) {
            val rowPx = rowHeight.roundToPx()
            val spacingPx = itemSpacing.roundToPx()
            val totalPx = (rowPx * maxVisibleItems) + (spacingPx * maxOf(0, maxVisibleItems - 1))
            totalPx.toDp()
        }
    }

    val state = rememberLazyListState()
    val snapBehavior = rememberSnapFlingBehavior(lazyListState = state)
    val coroutineScope = rememberCoroutineScope()

    val canScrollDown by remember {
        derivedStateOf { state.canScrollForward }
    }
    val canScrollUp by remember {
        derivedStateOf { state.canScrollBackward }
    }

    val scrollDistancePx = with(density) { (rowHeight + itemSpacing).toPx() }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.large)
    ) {
        LazyColumn(
            state = state,
            flingBehavior = snapBehavior,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = maxHeight)
                .background(MaterialTheme.colorScheme.surfaceContainerLow),
            verticalArrangement = Arrangement.spacedBy(itemSpacing)
        ) {
            itemsIndexed(setsForDay) { index, set ->
                val isFirst = index == 0
                val isLast = index == setsForDay.size - 1
                val setLabel = setDisplayLabels[set.id]
                val isGoalCleared = set.id in goalClearedSetIds
                val displayTextColor = if (isGoalCleared) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurface
                }

                LoggedSetRow(
                    set = set,
                    setLabel = setLabel,
                    unitSystem = unitSystem,
                    isFirst = isFirst,
                    isLast = isLast,
                    displayTextColor = displayTextColor
                )
            }
        }

        ScrollArrow(
            visible = canScrollUp,
            icon = Icons.Default.KeyboardArrowUp,
            contentDescription = stringResource(R.string.log_scroll_top),
            onClick = { coroutineScope.launch { state.animateScrollBy(-scrollDistancePx, AppMotion.longSpec()) } },
            modifier = Modifier.align(Alignment.TopCenter)
        )

        ScrollArrow(
            visible = canScrollDown,
            icon = Icons.Default.KeyboardArrowDown,
            contentDescription = stringResource(R.string.log_scroll_bottom),
            onClick = { coroutineScope.launch { state.animateScrollBy(scrollDistancePx, AppMotion.longSpec()) } },
            modifier = Modifier.align(Alignment.BottomCenter)
        )
    }
}

@Composable
private fun ScrollArrow(
    visible: Boolean,
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    AnimatedVisibility(
        visible = visible,
        enter = AppMotion.FadeInMedium,
        exit = AppMotion.FadeOutMedium,
        modifier = modifier
    ) {
        Surface(
            onClick = onClick,
            color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = AppAlpha.Strong),
            shape = CircleShape,
            shadowElevation = 2.dp
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .padding(2.dp)
                    .size(AppSizes.IconMedium)
            )
        }
    }
}

@Composable
fun LoggingHistory(
    setsForDay: List<ExerciseSet>,
    modifier: Modifier = Modifier,
    unitSystem: UnitSystem = UnitSystem.METRIC,
    plannedSets: Int? = null,
    targetReps: Int = 8,
    initialTargetWeight: Float = 0f,
    stepScale: StepScale = StepScale.uniform(2.5f)
) {
    val hasProgressBar = plannedSets != null && plannedSets > 0
    val hasHistory = setsForDay.isNotEmpty()

    if (!hasProgressBar && !hasHistory) return

    Column(
        // A new set row makes the panel grow smoothly instead of snapping.
        modifier = modifier
            .fillMaxWidth()
            .animateContentSize(animationSpec = AppMotion.mediumSpec()),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (plannedSets != null && plannedSets > 0) {
            PlannedSetsProgressBar(
                plannedSets = plannedSets,
                setsForDay = setsForDay
            )
        }
        if (hasHistory) {
            LoggingHistoryList(
                setsForDay = setsForDay,
                unitSystem = unitSystem,
                targetReps = targetReps,
                initialTargetWeight = initialTargetWeight,
                stepScale = stepScale
            )
        }
    }
}

/** How many logged-set rows the Log history shows before it scrolls, by window height. */
private object LogHistoryDefaults {
    private val TallWindow = 720.dp
    private val MediumWindow = 600.dp

    fun visibleRows(windowHeight: Dp): Int = when {
        windowHeight >= TallWindow -> 3
        windowHeight >= MediumWindow -> 2
        else -> 1
    }
}
