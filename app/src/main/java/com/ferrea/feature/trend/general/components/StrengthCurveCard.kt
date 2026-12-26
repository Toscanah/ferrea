package com.ferrea.feature.trend.general.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.layout.LastBaseline
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import com.ferrea.core.datetime.LocalAppDateFormatter
import com.ferrea.core.designsystem.AppAlpha
import com.ferrea.core.designsystem.AppSpacing
import com.ferrea.core.designsystem.AppTextSizes
import com.ferrea.core.designsystem.shapes.SegmentedShapes
import com.ferrea.core.ui.components.ChartChips
import com.ferrea.core.ui.utils.AppMotion
import com.ferrea.core.ui.utils.GraphMathHelper
import com.ferrea.core.ui.utils.withCappedFontScale
import com.ferrea.domain.formatter.FerreaGrammarFormatter
import com.ferrea.domain.progression.EngineDefaults
import com.ferrea.domain.progression.StrengthCurve
import com.ferrea.domain.progression.StrengthRange
import com.ferrea.domain.progression.StrengthWeek
import com.ferrea.feature.trend.exercise.components.AXIS_SLIDE_DP
import com.ferrea.feature.trend.exercise.components.AxisSpec
import com.ferrea.feature.trend.exercise.components.GraphArea
import com.ferrea.feature.trend.exercise.components.drawGraphAxis
import com.ferrea.feature.trend.exercise.components.drawGraphDates
import com.ferrea.feature.trend.exercise.components.drawGraphLine
import java.time.ZoneId
import kotlin.math.abs
import kotlin.math.roundToInt
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.pluralStringResource
import com.ferrea.R
import com.ferrea.core.ui.utils.rememberCurrentDay
import com.ferrea.core.locale.appString

// The same fixed heights as the By exercise graph.
private val CHART_HEIGHT = 128.dp
private val DATE_LABEL_AREA = 25.dp

/** Where the date labels start under the plot, and the least room kept between two of them. */
private val DATE_LABEL_TOP = 6.dp
private val TICK_LABEL_GAP = 8.dp

/** The whole percentage shown for [change]. */
internal fun shownPercent(change: Float): Int = (change * 100f).roundToInt()

private fun formatPercent(percent: Int): String = if (percent > 0) "+$percent%" else "$percent%"

/** "+12%", "-3%" or "0%". */
internal fun formatStrengthChange(change: Float): String = formatPercent(shownPercent(change))

internal fun spokenChange(change: Float): String {
    val percent = (change * 100f).roundToInt()
    return when {
        percent > 0 -> appString(R.string.strength_up, percent)
        percent < 0 -> appString(R.string.strength_down, abs(percent))
        else -> appString(R.string.strength_flat)
    }
}

private fun StrengthRange.label(): String = when (this) {
    StrengthRange.ALL -> appString(R.string.strength_range_all)
    StrengthRange.SIX_MONTHS -> appString(R.string.strength_range_six_months)
    StrengthRange.EIGHT_WEEKS -> appString(R.string.strength_range_weeks, EngineDefaults.STRENGTH_SHORT_RANGE_WEEKS)
}

/** The range actually shown: [picked], or all of it while [picked] is not on offer. */
internal fun StrengthCurve.shownRange(picked: StrengthRange): StrengthRange =
    if (picked in ranges) picked else StrengthRange.ALL

/**
 * Stats > Overview: how much more or less weight a typical lift takes for the same reps, over the picked
 * range. Tapping opens [StrengthDetailScreen], which explains it and lists the lifts then and now.
 */
@Composable
fun StrengthCurveCard(
    curve: StrengthCurve,
    range: StrengthRange,
    onRangeSelected: (StrengthRange) -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val weeks = remember(curve, range) { curve.weeksIn(range) }
    val shape = SegmentedShapes.segmentedShape(allExposed = true)

    // Its own layout, not a TrendCard: the section header names it, so the card opens with the number.
    Surface(
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier.padding(AppSpacing.Lg),
            verticalArrangement = Arrangement.spacedBy(AppSpacing.Lg)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                // The big number and its caption stand on one baseline; the chevron stays centered on the row.
                // The number sits in an animated block that passes no baseline on, so it reports its own.
                var numberBaseline by remember { mutableIntStateOf(0) }
                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(AppSpacing.Md),
                    verticalAlignment = Alignment.Top
                ) {
                    StrengthChangeNumber(
                        change = weeks.last().change,
                        onBaseline = { numberBaseline = it },
                        modifier = Modifier.alignBy { numberBaseline }
                    )
                    // No date here: the chart's first date is where the number counts from.
                    Text(
                        text = stringResource(R.string.strength_same_reps),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .weight(1f)
                            .alignBy(LastBaseline)
                    )
                }
                Icon(
                    imageVector = Icons.Default.ChevronRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = AppAlpha.Muted),
                    modifier = Modifier.size(20.dp)
                )
            }
            StrengthChartWithRanges(curve, range, onRangeSelected)
        }
    }
}

/**
 * The card's number: the theme's accent when up, the error color when down, plain at 0%. The sign says
 * the same, so nothing depends on seeing the color. It cross-fades when another range changes it.
 */
@Composable
private fun StrengthChangeNumber(change: Float, onBaseline: (Int) -> Unit, modifier: Modifier = Modifier) {
    AnimatedContent(
        modifier = modifier,
        // The shown number, so that only a visible change animates.
        targetState = shownPercent(change),
        transitionSpec = {
            (AppMotion.FadeInMedium togetherWith AppMotion.FadeOutMedium) using SizeTransform(clip = false)
        },
        label = "StrengthChange"
    ) { percent ->
        Text(
            text = formatPercent(percent),
            style = MaterialTheme.typography.displaySmall,
            fontWeight = FontWeight.Bold,
            color = when {
                percent > 0 -> MaterialTheme.colorScheme.primary
                percent < 0 -> MaterialTheme.colorScheme.error
                else -> MaterialTheme.colorScheme.onSurface
            },
            maxLines = 1,
            softWrap = false,
            onTextLayout = { onBaseline(it.firstBaseline.roundToInt()) }
        )
    }
}

/** Holds the card's place until there is enough to draw. */
@Composable
fun StrengthPendingCard(modifier: Modifier = Modifier) {
    Surface(
        shape = SegmentedShapes.segmentedShape(allExposed = true),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = modifier.fillMaxWidth()
    ) {
        Text(
            text = stringResource(
                R.string.strength_pending,
                EngineDefaults.STRENGTH_MIN_WEEKS,
                EngineDefaults.TREND_MIN_LIFTS
            ),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(AppSpacing.Lg)
        )
    }
}

/** The chart of the picked range, with the range chips under it when there is more than one to pick. */
@Composable
internal fun StrengthChartWithRanges(
    curve: StrengthCurve,
    range: StrengthRange,
    onRangeSelected: (StrengthRange) -> Unit
) {
    val weeks = remember(curve, range) { curve.weeksIn(range) }
    val offered = remember(curve) { curve.ranges }

    Column(verticalArrangement = Arrangement.spacedBy(AppSpacing.Sm)) {
        StrengthChart(weeks)
        if (offered.size > 1) {
            ChartChips(
                options = offered,
                selected = curve.shownRange(range),
                label = { it.label() },
                onSelected = onRangeSelected
            )
        }
    }
}

@Composable
private fun StrengthChart(weeks: List<StrengthWeek>) {
    val lineColor = MaterialTheme.colorScheme.primary
    val axisColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = AppAlpha.Disabled)
    val gapColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = AppAlpha.Muted)
    val labelStyle = MaterialTheme.typography.labelSmall.copy(
        fontSize = AppTextSizes.Micro,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    ).withCappedFontScale()
    val textMeasurer = rememberTextMeasurer()
    val pathMeasure = remember { PathMeasure() }
    val dateFormatter = LocalAppDateFormatter.current
    val today by rememberCurrentDay()
    val firstDate = dateFormatter.dateShortOrLong(weeks.first().timestamp, today)
    val lastDate = dateFormatter.dateShortOrLong(weeks.last().timestamp, today)
    // On the axis, a year or more starts with a month and year: shorter, so the year marks keep their room.
    val axisFirstDate = if (spansAYear(weeks.first().timestamp, weeks.last().timestamp)) {
        dateFormatter.monthYear(weeks.first().timestamp)
    } else {
        dateFormatter.dateShort(weeks.first().timestamp)
    }

    val ticks = remember(weeks) { dateTicks(weeks.first().timestamp, weeks.last().timestamp, ZoneId.systemDefault()) }
    val tickLabel = { tick: DateTick ->
        when (tick.kind) {
            TickKind.DAY -> dateFormatter.dateShort(tick.millis)
            TickKind.MONTH -> dateFormatter.monthShort(tick.millis)
            TickKind.JANUARY -> dateFormatter.year(tick.millis)
        }
    }

    val bounds = remember(weeks) { strengthAxisBounds(weeks.map { it.change * 100f }) }

    // When another range moves the axis, the old labels fade out while the new ones fade in, as on By exercise.
    val axis = remember(bounds) { AxisSpec(bounds, "%") }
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

    // Draws itself again when the range starts somewhere else.
    val progress = remember(weeks.first().weekStart) { Animatable(0f) }
    LaunchedEffect(progress) {
        progress.animateTo(
            1f,
            tween(durationMillis = AppMotion.DurationGraphDraw, easing = LinearOutSlowInEasing)
        )
    }

    val weekCount = pluralStringResource(R.plurals.weeks, weeks.size, weeks.size)
    // The dashed stretch is only drawn, so its dates are said here.
    val pauses = weeks.mapNotNull { it.pauseBefore }.joinToString("") {
        appString(
            R.string.strength_pause_spoken,
            dateFormatter.dateShortOrLong(it.lastSetBefore, today),
            dateFormatter.dateShortOrLong(it.firstSetAfter, today)
        )
    }
    val description = stringResource(
        R.string.strength_chart_spoken,
        weekCount,
        firstDate,
        lastDate,
        spokenChange(weeks.minOf { it.change }),
        spokenChange(weeks.maxOf { it.change }),
        spokenChange(weeks.last().change),
        pauses
    )

    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            // The top axis label sits half above the plot; this keeps it clear of what is over the chart.
            .padding(top = AppSpacing.Sm)
            .height(CHART_HEIGHT)
            .clearAndSetSemantics { contentDescription = description }
    ) {
        val left = (GraphMathHelper.LABEL_WIDTH_DP + GraphMathHelper.LABEL_GAP_DP).dp.toPx()
        val dotRadius = 4.dp.toPx()
        val area = GraphArea(
            left = left,
            width = size.width - left - dotRadius,
            height = size.height - DATE_LABEL_AREA.toPx()
        )

        val fade = axisFade.value
        val slide = AXIS_SLIDE_DP.dp.toPx()
        outgoingAxis?.let {
            drawGraphAxis(it, 1f - fade, -slide * fade, area, axisColor, textMeasurer, labelStyle)
        }
        drawGraphAxis(visibleAxis, fade, slide * (1f - fade), area, axisColor, textMeasurer, labelStyle)
        drawGraphDates(axisFirstDate, lastDate, area, textMeasurer, labelStyle)

        // Placed by date, not by position in the list, so a break takes the room it really took.
        val start = weeks.first().timestamp
        val span = (weeks.last().timestamp - start).coerceAtLeast(1L).toFloat()
        fun pointOf(week: StrengthWeek) = Offset(
            x = area.left + (week.timestamp - start) / span * area.width,
            y = area.height - (week.change * 100f - bounds.min) / (bounds.max - bounds.min) * area.height
        )

        // Vertical date marks, anchored to the calendar. Each one that fits gets a faint line and a label.
        val labelGap = TICK_LABEL_GAP.toPx()
        val room = (area.left + textMeasurer.measure(axisFirstDate, labelStyle).size.width + labelGap)..
            (size.width - textMeasurer.measure(lastDate, labelStyle).size.width - labelGap)
        val xs = ticks.map { area.left + (it.millis - start) / span * area.width }
        val layouts = ticks.map { textMeasurer.measure(tickLabel(it), labelStyle) }
        val spans = xs.zip(layouts) { x, layout ->
            val labelStart = (x - layout.size.width / 2f).coerceIn(area.left, size.width - layout.size.width)
            labelStart..(labelStart + layout.size.width)
        }
        fittingLabels(spans, ticks.map { it.kind }, room, labelGap).forEach { i ->
            drawLine(color = axisColor, start = Offset(xs[i], 0f), end = Offset(xs[i], area.height), strokeWidth = 1.dp.toPx())
            drawText(
                textLayoutResult = layouts[i],
                topLeft = Offset(spans[i].start, area.height + DATE_LABEL_TOP.toPx())
            )
        }

        // Weeks without a gap between them form one solid stretch.
        val stretches = mutableListOf<MutableList<StrengthWeek>>()
        weeks.forEach { week ->
            if (stretches.isEmpty() || week.followsGap) stretches += mutableListOf(week) else stretches.last() += week
        }

        clipRect(
            left = 0f,
            top = -size.height,
            right = size.width * progress.value,
            bottom = size.height
        ) {
            stretches.forEachIndexed { index, stretch ->
                val points = stretch.map(::pointOf)
                if (points.size > 1) {
                    drawGraphLine(points, 1f, lineColor, pathMeasure)
                } else {
                    drawCircle(color = lineColor, radius = dotRadius / 2, center = points.single())
                }

                if (index == 0) return@forEachIndexed
                val from = pointOf(stretches[index - 1].last())
                val to = points.first()
                // The break's two edges, unlabelled here; the screen behind the card gives its dates.
                listOf(from.x, to.x).forEach { x ->
                    drawLine(
                        color = gapColor,
                        start = Offset(x, 0f),
                        end = Offset(x, area.height),
                        strokeWidth = 1.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(2.dp.toPx(), 4.dp.toPx()))
                    )
                }
                drawLine(
                    color = gapColor,
                    start = from,
                    end = to,
                    strokeWidth = 1.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 4.dp.toPx()))
                )
            }
            drawCircle(color = lineColor, radius = dotRadius, center = pointOf(weeks.last()))
        }
    }
}
