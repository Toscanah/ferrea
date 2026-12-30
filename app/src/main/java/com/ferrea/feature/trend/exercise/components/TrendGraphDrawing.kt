package com.ferrea.feature.trend.exercise.components

import com.ferrea.core.designsystem.AppSpacing
import com.ferrea.core.designsystem.AppAlpha
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.unit.dp
import com.ferrea.core.ui.utils.GraphMathHelper
import com.ferrea.domain.formatter.FerreaGrammarFormatter
import com.ferrea.domain.model.progression.MetricUnit
import com.ferrea.domain.model.progression.ProgressionCategory
import com.ferrea.domain.model.progression.SessionTrend
import com.ferrea.domain.progression.WorkoutMathEngine
import com.ferrea.domain.progression.WorkoutMathEngine.formatEstimate
import com.ferrea.domain.units.UnitSystem
import com.ferrea.R
import com.ferrea.feature.trend.general.components.fittingLabels
import com.ferrea.core.locale.appString
import com.ferrea.core.locale.appPlural

internal data class AxisSpec(val bounds: GraphMathHelper.AxisBounds, val unit: String)

internal data class GraphColors(
    val line: Color,
    val surface: Color,
    val axis: Color,
    val tooltipBackground: Color,
)

internal data class GraphTextStyles(
    val label: TextStyle,
    val tooltipTitle: TextStyle,
    val tooltipBody: TextStyle,
    /** The date line of the tooltip: on the inverse surface, so it needs an inverse color, not [label]'s. */
    val tooltipDate: TextStyle,
)

/** Where the plot sits inside the canvas, leaving room for the axis labels. */
internal data class GraphArea(val left: Float, val width: Float, val height: Float)

internal data class TooltipText(val date: String, val title: String, val body: String)

/** The value of a grid line as every other weight is written: its decimals kept, with the phone's separator. */
internal fun formatAxisLabel(value: Float, unit: String): String =
    if (value >= 1000f) {
        "${WorkoutMathEngine.formatWeight(value / 1000f)}k${if (unit.isEmpty()) "" else " $unit"}"
    } else {
        "${WorkoutMathEngine.formatWeight(value)}$unit"
    }

internal fun graphPoints(
    dataPoints: List<Float>,
    bounds: GraphMathHelper.AxisBounds,
    area: GraphArea,
): List<Offset> {
    val stepX = if (dataPoints.size > 1) area.width / (dataPoints.size - 1) else 0f

    return dataPoints.mapIndexed { index, value ->
        val y = if (bounds.max > bounds.min) {
            area.height - ((value - bounds.min) / (bounds.max - bounds.min) * area.height)
        } else {
            area.height
        }
        Offset(area.left + index * stepX, y)
    }
}

internal fun DrawScope.drawGraphAxis(
    spec: AxisSpec,
    alpha: Float,
    slideY: Float,
    area: GraphArea,
    color: Color,
    textMeasurer: TextMeasurer,
    labelStyle: TextStyle,
) {
    val bounds = spec.bounds
    val fadedStyle = labelStyle.copy(color = labelStyle.color.copy(alpha = labelStyle.color.alpha * alpha))

    for (i in 0..bounds.stepsCount) {
        val fraction = if (bounds.stepsCount > 0) i / bounds.stepsCount.toFloat() else 0f
        val y = area.height * (1f - fraction)
        val value = bounds.min + (i * bounds.step)

        drawLine(
            color = color,
            start = Offset(area.left, y),
            end = Offset(size.width, y),
            strokeWidth = 1.dp.toPx(),
            alpha = alpha
        )

        // A long label ("102.5kg" with large text) shrinks to its column instead of running into the lines.
        val label = formatAxisLabel(value, spec.unit)
        val labelRoom = area.left - AppSpacing.Xs.toPx()
        val fullSize = textMeasurer.measure(label, fadedStyle, maxLines = 1)
        val layout = if (fullSize.size.width <= labelRoom) fullSize else textMeasurer.measure(
            label, fadedStyle.copy(fontSize = fadedStyle.fontSize * (labelRoom / fullSize.size.width)), maxLines = 1
        )
        drawText(textLayoutResult = layout, topLeft = Offset(0f, y - 10.dp.toPx() + slideY))
    }
}

/** First and last session dates under the plot. */
internal fun DrawScope.drawGraphDates(
    first: String,
    last: String,
    area: GraphArea,
    textMeasurer: TextMeasurer,
    labelStyle: TextStyle,
) {
    val firstLayout = textMeasurer.measure(first, labelStyle)
    val lastLayout = textMeasurer.measure(last, labelStyle)
    val top = area.height + 6.dp.toPx()

    drawText(textLayoutResult = firstLayout, topLeft = Offset(area.left, top))
    drawText(textLayoutResult = lastLayout, topLeft = Offset(size.width - lastLayout.size.width, top))
}

internal fun DrawScope.drawGraphLine(
    points: List<Offset>,
    progress: Float,
    color: Color,
    pathMeasure: PathMeasure,
) {
    val path = Path()
    points.forEachIndexed { index, point ->
        if (index == 0) path.moveTo(point.x, point.y) else path.lineTo(point.x, point.y)
    }

    pathMeasure.setPath(path, false)
    val animatedPath = Path()
    pathMeasure.getSegment(0f, pathMeasure.length * progress, animatedPath)

    drawPath(
        animatedPath,
        color,
        style = Stroke(2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
    )
}

/**
 * Faint vertical lines at the month [marks] with their [labels] under the plot, each kept only if its label fits
 * between the first and last date. See [sessionMonthMarks].
 */
internal fun DrawScope.drawMonthMarks(
    marks: List<MonthMark>,
    labels: List<String>,
    points: List<Offset>,
    area: GraphArea,
    firstDate: String,
    lastDate: String,
    color: Color,
    textMeasurer: TextMeasurer,
    labelStyle: TextStyle,
) {
    if (marks.isEmpty() || points.size < 2) return
    val gap = 8.dp.toPx()
    // Between the last session of one month and the first of the next.
    val xs = marks.map { (points[it.index - 1].x + points[it.index].x) / 2f }
    val layouts = labels.map { textMeasurer.measure(it, labelStyle) }
    val spans = xs.zip(layouts) { x, layout ->
        val start = (x - layout.size.width / 2f).coerceIn(area.left, size.width - layout.size.width)
        start..(start + layout.size.width)
    }
    val room = (area.left + textMeasurer.measure(firstDate, labelStyle).size.width + gap)..
        (size.width - textMeasurer.measure(lastDate, labelStyle).size.width - gap)
    fittingLabels(spans, marks.map { it.kind }, room, gap).forEach { i ->
        drawLine(color = color, start = Offset(xs[i], 0f), end = Offset(xs[i], area.height), strokeWidth = 1.dp.toPx())
        drawText(textLayoutResult = layouts[i], topLeft = Offset(spans[i].start, area.height + 6.dp.toPx()))
    }
}

/**
 * The line through [points], with the segments flagged in [dashed] drawn dashed: those that touch a point of
 * another kind (a diamond), which would otherwise read as a normal step. The draw-in animation reveals it from
 * the left, up to [revealX].
 */
internal fun DrawScope.drawGraphSegments(
    points: List<Offset>,
    dashed: List<Boolean>,
    revealX: Float,
    color: Color,
) {
    if (points.size < 2) return
    val width = 2.dp.toPx()
    val dash = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 5.dp.toPx()))

    clipRect(left = 0f, top = 0f, right = revealX, bottom = size.height) {
        var start = 0
        while (start < points.size - 1) {
            var end = start + 1
            while (end < points.size - 1 && dashed[end] == dashed[start]) end++
            val path = Path().apply {
                moveTo(points[start].x, points[start].y)
                for (i in start + 1..end) lineTo(points[i].x, points[i].y)
            }
            drawPath(
                path,
                color,
                style = if (dashed[start]) {
                    Stroke(width, cap = StrokeCap.Butt, join = StrokeJoin.Round, pathEffect = dash)
                } else {
                    Stroke(width, cap = StrokeCap.Round, join = StrokeJoin.Round)
                }
            )
            start = end
        }
    }
}

/**
 * On Max weight, a hollow diamond above a session's working-set point at the weight of a heavier single logged
 * that day, so a max attempt shows without the line chasing it. [weights] is per point, null for none.
 */
internal fun DrawScope.drawAttemptDiamonds(
    points: List<Offset>,
    weights: List<Float?>,
    bounds: GraphMathHelper.AxisBounds,
    area: GraphArea,
    selectedIndex: Int?,
    progress: Float,
    colors: GraphColors,
) {
    val count = points.size
    weights.forEachIndexed { index, weight ->
        if (weight == null || index !in points.indices) return@forEachIndexed
        val threshold = if (count > 1) (index / (count - 1).toFloat()) * 0.85f else 0f
        val scale = ((progress - threshold) / 0.15f).coerceIn(0f, 1f)
        if (scale <= 0f) return@forEachIndexed

        val y = if (bounds.max > bounds.min) {
            area.height - ((weight - bounds.min) / (bounds.max - bounds.min) * area.height)
        } else {
            area.height
        }
        val isSelected = selectedIndex == index
        val reach = (if (isSelected) 6.dp.toPx() else 4.dp.toPx()) * 1.2f * scale
        val x = points[index].x
        val diamond = Path().apply {
            moveTo(x, y - reach)
            lineTo(x + reach, y)
            lineTo(x, y + reach)
            lineTo(x - reach, y)
            close()
        }
        drawPath(diamond, colors.surface)
        drawPath(
            diamond,
            if (isSelected) colors.tooltipBackground else colors.line,
            style = Stroke(width = 2.dp.toPx() * scale, join = StrokeJoin.Round)
        )
    }
}

internal fun DrawScope.drawGraphDots(
    points: List<Offset>,
    trends: List<SessionTrend>,
    selectedIndex: Int?,
    progress: Float,
    colors: GraphColors,
    metric: TrendMetric,
) {
    val count = points.size

    points.forEachIndexed { index, center ->
        val threshold = if (count > 1) (index / (count - 1).toFloat()) * 0.85f else 0f
        val dotScale = ((progress - threshold) / 0.15f).coerceIn(0f, 1f)
        if (dotScale <= 0f) return@forEachIndexed

        val isSelected = selectedIndex == index
        val radius = if (isSelected) 6.dp.toPx() else 4.dp.toPx()
        val isCleared = trends[index].category == ProgressionCategory.GOAL_REACHED

        // A point built from a low-rep set (a single, say) is a diamond, so it reads as a max attempt and
        // not as a standard session. Filled means target cleared, as with the circles.
        if (trends[index].isLowRepFor(metric)) {
            val reach = radius * 1.2f * dotScale
            val diamond = Path().apply {
                moveTo(center.x, center.y - reach)
                lineTo(center.x + reach, center.y)
                lineTo(center.x, center.y + reach)
                lineTo(center.x - reach, center.y)
                close()
            }
            val ink = if (isSelected) colors.tooltipBackground else colors.line
            if (isCleared) {
                drawPath(diamond, ink)
            } else {
                drawPath(diamond, colors.surface)
                drawPath(diamond, ink, style = Stroke(width = 2.dp.toPx() * dotScale, join = StrokeJoin.Round))
            }
            if (isSelected) drawCircle(color = colors.line, radius = 2.dp.toPx() * dotScale, center = center)
            return@forEachIndexed
        }

        if (isCleared) {
            drawCircle(
                color = if (isSelected) colors.tooltipBackground else colors.line,
                radius = radius * dotScale,
                center = center
            )
            if (isSelected) {
                drawCircle(color = colors.line, radius = 3.dp.toPx() * dotScale, center = center)
            }
        } else {
            drawCircle(color = colors.surface, radius = radius * dotScale, center = center)
            drawCircle(
                color = if (isSelected) colors.tooltipBackground else colors.line,
                radius = radius * dotScale,
                center = center,
                style = Stroke(width = 2.dp.toPx() * dotScale)
            )
            if (isSelected) {
                drawCircle(color = colors.line, radius = 2.dp.toPx() * dotScale, center = center)
            }
        }
    }
}

internal fun tooltipTextFor(
    trend: SessionTrend,
    date: String,
    metric: TrendMetric,
    unitSystem: UnitSystem,
    unitLabel: String,
    metricUnit: MetricUnit = MetricUnit.REPS,
): TooltipText {
    val statusSuffix = when (trend.category) {
        ProgressionCategory.GOAL_REACHED -> " · " + appString(R.string.graph_cleared)
        ProgressionCategory.BUILD_VOLUME -> " · " + appString(R.string.graph_same)
        else -> ""
    }

    val (title, body) = when (metric) {
        TrendMetric.ONE_RM -> {
            val set = trend.max1RMSet
            val title = appString(R.string.tooltip_est_1rm, "${formatEstimate(trend.max1RMValue)}$unitLabel")
            if (set != null && set.weight > 0f) {
                val from = appString(R.string.exstats_from, FerreaGrammarFormatter.formatSetCompact(set.weight, set.reps, unitSystem))
                title to if (trend.max1RMLowRep) appString(R.string.tooltip_with_low_rep, from) else from
            } else {
                title to appString(R.string.tooltip_no_weighted)
            }
        }

        TrendMetric.MAX_WEIGHT -> {
            val set = trend.maxWeightSet
            if (set != null && set.weight > 0f) {
                val low = trend.heaviestLowRepSet
                appString(R.string.tooltip_max, FerreaGrammarFormatter.formatSetCompact(set.weight, set.reps, unitSystem)) to when {
                    low != null -> appString(R.string.tooltip_working_only, FerreaGrammarFormatter.formatSetCompact(low.weight, low.reps, unitSystem))
                    trend.maxWeightLowRep -> appString(R.string.graph_low_rep)
                    else -> appString(R.string.tooltip_heaviest)
                }
            } else {
                appString(R.string.tooltip_max_weight, "0$unitLabel") to appString(R.string.tooltip_no_weighted)
            }
        }

        TrendMetric.VOLUME ->
            appString(R.string.tooltip_volume, "${WorkoutMathEngine.formatWeight(trend.totalVolume)}$unitLabel") to
                appString(R.string.tooltip_reps_across, FerreaGrammarFormatter.formatReps(trend.totalReps), appPlural(R.plurals.sets, trend.setCount, trend.setCount))

        TrendMetric.BEST_REPS ->
            appString(R.string.tooltip_best, FerreaGrammarFormatter.formatMetric(trend.bestReps, metricUnit)) to
                appString(
                    if (metricUnit == MetricUnit.SECONDS) R.string.tooltip_longest_hold else R.string.tooltip_most_reps
                )

        TrendMetric.TOTAL_REPS ->
            appString(R.string.tooltip_total, FerreaGrammarFormatter.formatMetric(trend.totalReps, metricUnit)) to
                appString(R.string.tooltip_across, appPlural(R.plurals.sets, trend.setCount, trend.setCount))
    }

    return TooltipText(date = "$date$statusSuffix", title = title, body = body)
}

internal fun DrawScope.drawGraphTooltip(
    point: Offset,
    text: TooltipText,
    area: GraphArea,
    colors: GraphColors,
    styles: GraphTextStyles,
    textMeasurer: TextMeasurer,
    sideToLeft: Float = 0f,
) {
    drawLine(
        color = colors.axis,
        start = Offset(point.x, 0f),
        end = Offset(point.x, area.height),
        strokeWidth = 1.dp.toPx()
    )

    val dateLayout = textMeasurer.measure(text.date, styles.tooltipDate)
    val titleLayout = textMeasurer.measure(text.title, styles.tooltipTitle)
    val bodyLayout = textMeasurer.measure(text.body, styles.tooltipBody)

    val padding = 8.dp.toPx()
    val tooltipWidth = maxOf(dateLayout.size.width, titleLayout.size.width, bodyLayout.size.width) + padding * 2
    val tooltipHeight = dateLayout.size.height + titleLayout.size.height + bodyLayout.size.height + padding * 2 + 4.dp.toPx()

    // Beside the point's guide line, never over it, so the thumb on the point does not hide the
    // text: right of the line (sideToLeft = 0) or left of it (1), gliding in between. Kept inside
    // the plot; above the point, or below it when there is no room above.
    val gap = 14.dp.toPx()
    val rightX = point.x + gap
    val leftX = point.x - gap - tooltipWidth
    var tooltipX = rightX + (leftX - rightX) * sideToLeft
    val minX = area.left + padding
    val maxX = size.width - padding
    if (tooltipX < minX) tooltipX = minX
    if (tooltipX + tooltipWidth > maxX) tooltipX = maxX - tooltipWidth

    var tooltipY = point.y - tooltipHeight - 12.dp.toPx()
    if (tooltipY < 0f) tooltipY = point.y + 12.dp.toPx()

    drawRoundRect(
        color = colors.tooltipBackground,
        topLeft = Offset(tooltipX, tooltipY),
        size = Size(tooltipWidth, tooltipHeight),
        cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx()),
        alpha = AppAlpha.Strong
    )

    val textX = tooltipX + padding
    drawText(textLayoutResult = dateLayout, topLeft = Offset(textX, tooltipY + padding))
    drawText(
        textLayoutResult = titleLayout,
        topLeft = Offset(textX, tooltipY + padding + dateLayout.size.height + 2.dp.toPx())
    )
    drawText(
        textLayoutResult = bodyLayout,
        topLeft = Offset(textX, tooltipY + padding + dateLayout.size.height + titleLayout.size.height + 4.dp.toPx())
    )
}
