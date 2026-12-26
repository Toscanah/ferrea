package com.ferrea.feature.trend.exercise.components

import com.ferrea.core.designsystem.AppTextSizes
import com.ferrea.core.ui.components.ChartLegendItem
import com.ferrea.core.ui.components.ChartChips
import com.ferrea.core.ui.components.ChartLegend
import com.ferrea.domain.formatter.FerreaGrammarFormatter
import com.ferrea.core.designsystem.AppAlpha
import androidx.compose.foundation.layout.height
import com.ferrea.core.ui.utils.withCappedFontScale
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ShowChart
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ferrea.core.designsystem.shapes.SegmentedShapes
import com.ferrea.core.datetime.LocalAppDateFormatter
import com.ferrea.core.ui.components.EmptyStatePlaceholder
import com.ferrea.core.ui.utils.AppMotion
import com.ferrea.core.ui.utils.GraphMathHelper
import com.ferrea.core.ui.utils.rememberCurrentDay
import com.ferrea.domain.units.UnitSystem
import com.ferrea.domain.model.progression.MetricUnit
import com.ferrea.domain.model.progression.ProgressionCategory
import com.ferrea.domain.model.progression.SessionTrend
import com.ferrea.domain.progression.WorkoutMathEngine.formatEstimate
import com.ferrea.domain.units.label
import androidx.annotation.StringRes
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.pluralStringResource
import com.ferrea.R
import com.ferrea.feature.trend.general.components.TickKind
import java.time.ZoneId
import com.ferrea.core.locale.appString

enum class TrendMetric(@get:StringRes val label: Int) {
    ONE_RM(R.string.metric_1rm),
    MAX_WEIGHT(R.string.metric_max_weight),
    VOLUME(R.string.metric_volume),
    BEST_REPS(R.string.metric_best_reps),
    TOTAL_REPS(R.string.metric_total_reps);

    /** The chip text; a timed exercise counts seconds, so its two rep metrics read as time. */
    fun labelFor(unit: MetricUnit): String = when {
        unit == MetricUnit.SECONDS && this == BEST_REPS -> appString(R.string.metric_best_time)
        unit == MetricUnit.SECONDS && this == TOTAL_REPS -> appString(R.string.metric_total_time)
        else -> appString(label)
    }
}

/**
 * Whether the point of this metric comes from a low-rep set, which the graph draws as a diamond. On Max weight
 * that is a session with no working set: its diamond sits at the heavy single and the line goes past it.
 */
internal fun SessionTrend.isLowRepFor(metric: TrendMetric): Boolean = when (metric) {
    TrendMetric.ONE_RM -> max1RMLowRep
    TrendMetric.MAX_WEIGHT -> maxWeightLowRep
    else -> false
}

/**
 * Whether the session has a low-rep mark on this metric: its point, or on Max weight also a heavier single
 * drawn above a working-set point.
 */
internal fun SessionTrend.hasLowRepMarkFor(metric: TrendMetric): Boolean =
    isLowRepFor(metric) || (metric == TrendMetric.MAX_WEIGHT && heaviestLowRepSet != null)

/** How far the axis labels slide while they fade, shared with the Typical lift chart. */
internal const val AXIS_SLIDE_DP = 6f

// Fixed so that larger text around the graph cannot squeeze it.
private val GRAPH_HEIGHT = 128.dp
private val DATE_LABEL_AREA = 25.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExerciseTrendGraph(
    allSessionTrends: List<SessionTrend>,
    isRepsOnly: Boolean,
    title: String = stringResource(R.string.graph_title),
    unitSystem: UnitSystem = UnitSystem.METRIC,
    metricUnit: MetricUnit = MetricUnit.REPS
) {
    val unitLabel = unitSystem.label()
    val surfaceColor = MaterialTheme.colorScheme.surfaceContainerHigh
    val colors = GraphColors(
        line = MaterialTheme.colorScheme.primary,
        surface = surfaceColor,
        axis = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = AppAlpha.Disabled),
        tooltipBackground = MaterialTheme.colorScheme.inverseSurface,
    )

    val options = if (isRepsOnly) {
        listOf(TrendMetric.BEST_REPS, TrendMetric.TOTAL_REPS)
    } else {
        listOf(TrendMetric.ONE_RM, TrendMetric.MAX_WEIGHT, TrendMetric.VOLUME)
    }

    var selectedMetric by remember(isRepsOnly) { mutableStateOf(options.first()) }
    var selectedIndex by remember { mutableStateOf<Int?>(null) }

    val sessionTrends = allSessionTrends

    val dataPoints = remember(sessionTrends, selectedMetric) {
        sessionTrends.map { trend ->
            when (selectedMetric) {
                TrendMetric.ONE_RM -> trend.max1RMValue
                TrendMetric.MAX_WEIGHT -> trend.maxWeightValue
                TrendMetric.VOLUME -> trend.totalVolume
                TrendMetric.BEST_REPS -> trend.bestReps.toFloat()
                TrendMetric.TOTAL_REPS -> trend.totalReps.toFloat()
            }
        }
    }

    val textMeasurer = rememberTextMeasurer()
    val styles = GraphTextStyles(
        label = MaterialTheme.typography.labelSmall.copy(
            fontSize = AppTextSizes.Micro,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        ).withCappedFontScale(),
        tooltipTitle = MaterialTheme.typography.labelMedium.copy(
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.inverseOnSurface
        ).withCappedFontScale(),
        tooltipBody = MaterialTheme.typography.bodySmall.copy(
            color = MaterialTheme.colorScheme.inverseOnSurface.copy(alpha = AppAlpha.Muted)
        ).withCappedFontScale(),
        tooltipDate = MaterialTheme.typography.labelSmall.copy(
            fontSize = AppTextSizes.Micro,
            color = MaterialTheme.colorScheme.inverseOnSurface.copy(alpha = AppAlpha.Muted)
        ).withCappedFontScale(),
    )

    val dateFormatter = LocalAppDateFormatter.current
    val today by rememberCurrentDay()
    // The ends of the axis and the tooltip: an exercise last trained in an earlier year says so.
    val dateStrings = remember(sessionTrends, dateFormatter, today) {
        sessionTrends.map { dateFormatter.dateShortOrLong(it.timestamp, today) }
    }

    // Which points the line passes through. On Max weight it follows working sets only: a heavy single is a
    // diamond beside it, and the line goes past it, so the next working session is not read as a drop.
    // Elsewhere a diamond is on the line, and the segments touching it are dashed: a point of another kind
    // should not read as a normal step.
    val lineIndices = remember(sessionTrends, selectedMetric) {
        if (selectedMetric == TrendMetric.MAX_WEIGHT) sessionTrends.indices.filter { !sessionTrends[it].maxWeightLowRep }
        else sessionTrends.indices.toList()
    }
    val dashedSegments = remember(sessionTrends, selectedMetric, lineIndices) {
        if (selectedMetric == TrendMetric.MAX_WEIGHT) {
            List(maxOf(lineIndices.size - 1, 0)) { false }
        } else {
            val low = sessionTrends.map { it.isLowRepFor(selectedMetric) }
            List(maxOf(low.size - 1, 0)) { low[it] || low[it + 1] }
        }
    }
    // The weight of a heavier single logged beside a working-set point, per session, on Max weight.
    val attemptWeights = remember(sessionTrends, selectedMetric) {
        sessionTrends.map { if (selectedMetric == TrendMetric.MAX_WEIGHT) it.heaviestLowRepSet?.weight else null }
    }

    // A few faint lines where a month starts, so the gaps between sessions have a scale.
    val monthMarks = remember(sessionTrends) {
        sessionMonthMarks(sessionTrends.map { it.timestamp }, ZoneId.systemDefault())
    }
    val monthMarkLabels = remember(monthMarks, dateFormatter) {
        monthMarks.map {
            if (it.kind == TickKind.JANUARY) dateFormatter.year(it.millis) else dateFormatter.monthShort(it.millis)
        }
    }

    val animatable = remember(selectedMetric) { Animatable(0f) }

    LaunchedEffect(dataPoints, selectedMetric) {
        selectedIndex = null
        animatable.snapTo(0f)
        animatable.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = AppMotion.DurationGraphDraw, easing = LinearOutSlowInEasing)
        )
    }

    val isIntegerMode =
        isRepsOnly || selectedMetric == TrendMetric.TOTAL_REPS || selectedMetric == TrendMetric.BEST_REPS
    val axis = remember(dataPoints, attemptWeights, isIntegerMode, unitLabel) {
        AxisSpec(
            bounds = GraphMathHelper.calculateAxisBounds(dataPoints + attemptWeights.filterNotNull(), isIntegerMode),
            unit = if (metricUnit == MetricUnit.SECONDS) "s" else if (isIntegerMode) "" else unitLabel
        )
    }
    var visibleAxis by remember { mutableStateOf(axis) }
    var outgoingAxis by remember { mutableStateOf<AxisSpec?>(null) }
    val axisFade = remember { Animatable(1f) }

    LaunchedEffect(axis) {
        if (axis == visibleAxis) return@LaunchedEffect
        axisFade.snapTo(0f)
        outgoingAxis = visibleAxis
        visibleAxis = axis
        axisFade.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = AppMotion.DurationGraphAxis, easing = LinearOutSlowInEasing)
        )
        outgoingAxis = null
    }

    val minPoint = dataPoints.minOrNull() ?: 0f
    val maxPoint = dataPoints.maxOrNull() ?: 0f
    val unitSpelledOut =
        if (metricUnit == MetricUnit.SECONDS) {
            appString(R.string.graph_unit_seconds)
        } else if (isIntegerMode) {
            appString(R.string.graph_unit_reps)
        } else {
            FerreaGrammarFormatter.spokenUnit(unitSystem)
        }
    val clearedCount = sessionTrends.count { it.category == ProgressionCategory.GOAL_REACHED }
    val contentDesc = stringResource(
        R.string.graph_spoken,
        selectedMetric.labelFor(metricUnit),
        pluralStringResource(R.plurals.sessions, dataPoints.size, dataPoints.size),
        clearedCount,
        formatEstimate(minPoint),
        formatEstimate(maxPoint),
        unitSpelledOut,
        formatEstimate(dataPoints.lastOrNull() ?: 0f)
    )

    Surface(
        shape = SegmentedShapes.segmentedShape(),
        color = surfaceColor,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 280.dp)
            .semantics {
                contentDescription = contentDesc
            }
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = FontWeight.Medium
                )
            }



            if (dataPoints.isEmpty()) {
                EmptyStatePlaceholder(
                    title = stringResource(R.string.graph_empty_title),
                    subtitle = stringResource(R.string.graph_empty_none),
                    icon = Icons.AutoMirrored.Outlined.ShowChart,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 16.dp)
                )
            } else {
                // The tooltip sits beside the touched point, on the side away from the thumb's
                // half of the graph, and glides across when the touch crosses the middle.
                var tooltipOnLeft by remember { mutableStateOf(false) }
                selectedIndex?.let {
                    tooltipOnLeft = dataPoints.size > 1 && it * 2 > dataPoints.size - 1
                }
                val tooltipSide by animateFloatAsState(
                    targetValue = if (tooltipOnLeft) 1f else 0f,
                    animationSpec = AppMotion.fastSpec(),
                    label = "tooltipSide"
                )
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(GRAPH_HEIGHT)
                        .selectGraphPoints(dataPoints.size) { selectedIndex = it }
                ) {
                    val progress = animatable.value
                    val labelPaddingX =
                        (GraphMathHelper.LABEL_WIDTH_DP + GraphMathHelper.LABEL_GAP_DP).dp.toPx()
                    val area = GraphArea(
                        left = labelPaddingX,
                        width = size.width - labelPaddingX,
                        height = size.height - DATE_LABEL_AREA.toPx()
                    )

                    val fade = axisFade.value
                    val slide = AXIS_SLIDE_DP.dp.toPx()
                    outgoingAxis?.let {
                        drawGraphAxis(
                            it,
                            1f - fade,
                            -slide * fade,
                            area,
                            colors.axis,
                            textMeasurer,
                            styles.label
                        )
                    }
                    drawGraphAxis(
                        visibleAxis,
                        fade,
                        slide * (1f - fade),
                        area,
                        colors.axis,
                        textMeasurer,
                        styles.label
                    )

                    val points = graphPoints(dataPoints, axis.bounds, area)

                    if (points.size >= 2) {
                        drawGraphDates(
                            dateStrings.first(),
                            dateStrings.last(),
                            area,
                            textMeasurer,
                            styles.label
                        )
                        drawMonthMarks(
                            marks = monthMarks,
                            labels = monthMarkLabels,
                            points = points,
                            area = area,
                            firstDate = dateStrings.first(),
                            lastDate = dateStrings.last(),
                            color = colors.axis,
                            textMeasurer = textMeasurer,
                            labelStyle = styles.label
                        )
                        val revealX = points.first().x + (points.last().x - points.first().x) * progress
                        drawGraphSegments(lineIndices.map { points[it] }, dashedSegments, revealX, colors.line)
                    }

                    drawGraphDots(points, sessionTrends, selectedIndex, progress, colors, selectedMetric)
                    drawAttemptDiamonds(points, attemptWeights, axis.bounds, area, selectedIndex, progress, colors)

                    val selected = selectedIndex
                    if (selected != null && selected in sessionTrends.indices && progress >= 1f) {
                        drawGraphTooltip(
                            point = points[selected],
                            text = tooltipTextFor(
                                sessionTrends[selected],
                                dateStrings[selected],
                                selectedMetric,
                                unitSystem,
                                unitLabel,
                                metricUnit
                            ),
                            area = area,
                            colors = colors,
                            styles = styles,
                            textMeasurer = textMeasurer,
                            sideToLeft = tooltipSide
                        )
                    }
                }
            }

            if (sessionTrends.isNotEmpty()) {
                GraphLegend(
                    color = colors.line,
                    showLowRep = sessionTrends.any { it.hasLowRepMarkFor(selectedMetric) }
                )
            }
            // The chips stay while there are sessions, so an empty view can always be left.
            if (allSessionTrends.isNotEmpty()) {
                ChartChips(
                    options = options,
                    selected = selectedMetric,
                    label = { it.labelFor(metricUnit) },
                    onSelected = { selectedMetric = it }
                )
            }
        }
    }
}

private fun Modifier.selectGraphPoints(dataSize: Int, onSelected: (Int?) -> Unit): Modifier = this
    .pointerInput(dataSize) {
        detectTapGestures { offset ->
            onSelected(
                GraphMathHelper.getPointIndexAtX(
                    x = offset.x,
                    totalWidth = size.width.toFloat(),
                    dataSize = dataSize,
                    density = this,
                    checkTolerance = true
                )
            )
        }
    }
    .pointerInput(dataSize) {
        fun selectAt(x: Float) {
            val index = GraphMathHelper.getPointIndexAtX(
                x = x,
                totalWidth = size.width.toFloat(),
                dataSize = dataSize,
                density = this,
                checkTolerance = false
            )
            if (index != null) onSelected(index)
        }

        detectHorizontalDragGestures(
            onDragStart = { selectAt(it.x) },
            onDragEnd = { onSelected(null) },
            onDragCancel = { onSelected(null) }
        ) { change, _ ->
            selectAt(change.position.x)
        }
    }

@Composable
private fun GraphLegend(color: Color, showLowRep: Boolean) {
    ChartLegend(
        items = listOfNotNull(
            ChartLegendItem(stringResource(R.string.graph_cleared)) {
                Canvas(modifier = Modifier.size(8.dp)) {
                    drawCircle(
                        color = color,
                        radius = 4.dp.toPx()
                    )
                }
            },
            ChartLegendItem(stringResource(R.string.graph_same)) {
                Canvas(modifier = Modifier.size(8.dp)) {
                    drawCircle(
                        color = color,
                        radius = 4.dp.toPx(),
                        style = Stroke(width = 2.dp.toPx())
                    )
                }
            },
            if (showLowRep) {
                ChartLegendItem(stringResource(R.string.graph_low_rep)) {
                    Canvas(modifier = Modifier.size(8.dp)) {
                        val reach = 4.dp.toPx()
                        val diamond = Path().apply {
                            moveTo(center.x, center.y - reach)
                            lineTo(center.x + reach, center.y)
                            lineTo(center.x, center.y + reach)
                            lineTo(center.x - reach, center.y)
                            close()
                        }
                        drawPath(diamond, color, style = Stroke(width = 2.dp.toPx()))
                    }
                }
            } else null,
        )
    )
}
