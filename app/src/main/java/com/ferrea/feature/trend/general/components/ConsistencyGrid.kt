package com.ferrea.feature.trend.general.components

import com.ferrea.core.designsystem.AppTextSizes
import com.ferrea.core.ui.utils.AppMotion
import com.ferrea.core.ui.utils.rememberCurrentDay
import androidx.compose.runtime.getValue
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.fadeOut
import androidx.compose.animation.fadeIn
import androidx.compose.animation.togetherWith
import androidx.compose.animation.AnimatedContent
import com.ferrea.core.ui.components.ChartLegendItem
import com.ferrea.core.ui.components.ChartLegend
import com.ferrea.domain.stats.ConsistencyWindow
import com.ferrea.domain.stats.TrainingDayLevel
import com.ferrea.domain.stats.TrainingDay
import java.util.Locale
import com.ferrea.domain.formatter.FerreaGrammarFormatter
import com.ferrea.core.designsystem.AppAlpha
import com.ferrea.core.ui.utils.withCappedFontScale
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ferrea.core.datetime.LocalAppDateFormatter
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.TextStyle
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.pluralStringResource
import com.ferrea.R
import com.ferrea.core.locale.appString
import com.ferrea.domain.text.Words

/** Square colors: one meaning each. */
private enum class DayState { FUTURE, REST, TRAINED, SOME_CLEARED, MOST_CLEARED }

/** Days still to come: fainter than the lowest shared level, so they read as empty next to rest days. */
private const val FutureDayAlpha = 0.03f

/** A trained day with no target cleared: the lowest step of the primary ramp (then half, then full). */
private const val TrainedDayAlpha = 0.25f

/** Height of the month label row, which the weekday labels skip so the rows line up. */
private val MonthRowHeight = 14.dp
private val MonthRowGap = 4.dp

/** Extra space, on top of the normal week gap, before the first week of each month. */
private val MonthExtraGap = 6.dp

/**
 * Twelve weeks of training days, graded by progress in one hue: faint primary when no target was
 * cleared, light primary when some were, full primary when half or more of the day's exercises
 * cleared one ([TrainingDay.MOST_CLEARED_SHARE]). Rest days stay grey, so a run of faint squares
 * reads as showing up without progressing.
 * Months are labeled above the columns; tapping a trained day opens it in History.
 */
@Composable
fun ConsistencyGrid(
    trainingDays: Map<LocalDate, TrainingDay>,
    modifier: Modifier = Modifier,
    onOpenDay: (LocalDate) -> Unit = {}
) {
    val zone = remember { ZoneId.systemDefault() }

    val totalWeeks = ConsistencyWindow.WEEKS
    val today by rememberCurrentDay()
    // The grid opens on the weeks up to today, and "Now" returns there.
    val currentStartWeek = ConsistencyWindow.current(today)

    var windowStartWeek by remember(currentStartWeek) { mutableStateOf(currentStartWeek) }

    val days = trainingDays.keys
    val prevStartWeek = ConsistencyWindow.previous(windowStartWeek, days)
    val nextStartWeek = ConsistencyWindow.next(windowStartWeek, days, today)

    val windowEndWeek = ConsistencyWindow.end(windowStartWeek)

    val dateFormatter = LocalAppDateFormatter.current
    val startMillis = windowStartWeek.atStartOfDay(zone).toInstant().toEpochMilli()
    val endMillis = windowEndWeek.atStartOfDay(zone).toInstant().toEpochMilli()

    // Only spoken now: the card shows months instead of a date range.
    val rangeLabel =
        stringResource(R.string.consistency_range, dateFormatter.dateShort(startMillis), dateFormatter.dateShort(endMillis))
    val isCurrentWindow = windowStartWeek == currentStartWeek

    val daysInWindow = trainingDays.filterKeys { it in windowStartWeek..windowEndWeek }
    val trainedDays = daysInWindow.size
    val progressDays = daysInWindow.count { it.value.cleared > 0 }
    val perWeek = String.format(
        Words.numberLocale(), "%.1f", ConsistencyWindow.perWeek(windowStartWeek, days, today)
    )
    // "Workouts", not "days": a count of days reads like a streak.
    val trainedText = pluralStringResource(R.plurals.workouts, trainedDays, trainedDays)
    val gridDescription = stringResource(
        R.string.consistency_spoken,
        pluralStringResource(R.plurals.training_days, trainedDays, trainedDays),
        rangeLabel,
        progressDays
    )

    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = modifier.fillMaxWidth()
    ) {
        BoxWithConstraints(
            modifier = Modifier.padding(
                top = 8.dp,
                bottom = 16.dp,
                start = 16.dp,
                end = 16.dp
            )
        ) {
            val weekGap = 2.dp
            val verticalGap = 2.dp

            val weekdayLabelWidth = 20.dp
            val weekdaySpacer = 8.dp

            val availableGridWidth = maxWidth - weekdayLabelWidth - weekdaySpacer

            // Twelve weeks cross two or three month starts; room is kept for three.
            val cellSize =
                ((availableGridWidth - weekGap * (totalWeeks - 1) - MonthExtraGap * 3) / totalWeeks.toFloat())
                    .coerceAtLeast(8.dp)

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    // One figure up front, the pace as muted support.
                    val headline = buildAnnotatedString {
                        withStyle(SpanStyle(color = MaterialTheme.colorScheme.onSurface)) {
                            append(trainedText)
                        }
                        withStyle(SpanStyle(color = MaterialTheme.colorScheme.onSurfaceVariant)) {
                            append(appString(R.string.consistency_per_week, perWeek))
                        }
                    }
                    AnimatedContent(
                        targetState = headline,
                        transitionSpec = { AppMotion.FadeInMedium togetherWith AppMotion.FadeOutMedium },
                        label = "ConsistencySummary"
                    ) { text ->
                        Text(
                            text = text,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        IconButton(
                            onClick = { prevStartWeek?.let { windowStartWeek = it } },
                            enabled = prevStartWeek != null,
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                                contentDescription = stringResource(R.string.consistency_earlier)
                            )
                        }

                        TextButton(
                            onClick = {
                                windowStartWeek = currentStartWeek
                            },
                            enabled = !isCurrentWindow
                        ) {
                            Text(stringResource(R.string.consistency_now))
                        }

                        IconButton(
                            onClick = { nextStartWeek?.let { windowStartWeek = it } },
                            enabled = nextStartWeek != null,
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                contentDescription = stringResource(R.string.consistency_later)
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp)
                        .clearAndSetSemantics { contentDescription = gridDescription }
                ) {
                    WeekdayLabels(
                        cellSize = cellSize,
                        verticalGap = verticalGap,
                        modifier = Modifier
                            .width(weekdayLabelWidth)
                            .padding(top = MonthRowHeight + MonthRowGap)
                    )

                    Spacer(modifier = Modifier.width(weekdaySpacer))

                    // Paging slides the weeks in the direction of travel: older weeks come in
                    // from the left, newer ones from the right. The weekday labels stay put.
                    AnimatedContent(
                        targetState = windowStartWeek,
                        modifier = Modifier.clipToBounds(),
                        transitionSpec = {
                            val forward = targetState.isAfter(initialState)
                            val enter = slideInHorizontally(AppMotion.mediumSpec()) { w -> if (forward) w / 3 else -w / 3 } +
                                fadeIn(AppMotion.mediumSpec())
                            val exit = slideOutHorizontally(AppMotion.mediumSpec()) { w -> if (forward) -w / 3 else w / 3 } +
                                fadeOut(AppMotion.mediumSpec())
                            enter togetherWith exit
                        },
                        label = "ConsistencyWindow"
                    ) { startWeek ->
                        Column(verticalArrangement = Arrangement.spacedBy(MonthRowGap)) {
                            MonthLabels(
                                startWeek = startWeek,
                                cellSize = cellSize,
                                weekGap = weekGap
                            )
                            val monthStarts = monthStartFlags(startWeek, totalWeeks)
                            Row {
                                repeat(totalWeeks) { weekIndex ->
                                    if (weekIndex > 0) {
                                        Spacer(
                                            modifier = Modifier.width(
                                                if (monthStarts[weekIndex]) weekGap + MonthExtraGap else weekGap
                                            )
                                        )
                                    }
                                    WeekColumn(
                                        weekStart = startWeek.plusWeeks(weekIndex.toLong()),
                                        cellSize = cellSize,
                                        verticalGap = verticalGap,
                                        trainingDays = trainingDays,
                                        today = today,
                                        onOpenDay = onOpenDay
                                    )
                                }
                            }
                        }
                    }
                }

                Legend()
            }
        }
    }
}

private data class MonthLabel(val weekIndex: Int, val text: String)

/** A week belongs to the month most of it falls in. */
private fun weekMonth(startWeek: LocalDate, index: Int): YearMonth =
    YearMonth.from(startWeek.plusWeeks(index.toLong()).plusDays(3))

/** True for each week that opens a new month: the grid leaves a gap before it, the label sits on it. */
private fun monthStartFlags(startWeek: LocalDate, weeks: Int): List<Boolean> =
    (0 until weeks).map { it > 0 && weekMonth(startWeek, it) != weekMonth(startWeek, it - 1) }

/**
 * A label above the first column of each month. A label too close to the next one is dropped,
 * so the row never crowds.
 */
private fun monthLabels(startWeek: LocalDate, weeks: Int, locale: Locale): List<MonthLabel> {
    val months = (0 until weeks).map { weekMonth(startWeek, it) }
    val starts = months.indices.filter { it == 0 || months[it] != months[it - 1] }
    val kept = starts.filterIndexed { n, index -> n == starts.lastIndex || starts[n + 1] - index >= 3 }
    return kept.map { index ->
        val month = months[index]
        val name = month.month.getDisplayName(TextStyle.SHORT, locale)
        // The year marks each new year; the last column has no room for it.
        val withYear = month.monthValue == 1 && index <= weeks - 2
        MonthLabel(index, if (withYear) "$name ${month.year}" else name)
    }
}

@Composable
private fun MonthLabels(startWeek: LocalDate, cellSize: Dp, weekGap: Dp) {
    val locale = LocalAppDateFormatter.current.locale
    val labels = remember(startWeek, locale) { monthLabels(startWeek, ConsistencyWindow.WEEKS, locale) }
    val monthStarts = remember(startWeek) { monthStartFlags(startWeek, ConsistencyWindow.WEEKS) }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(MonthRowHeight)
    ) {
        labels.forEach { label ->
            // Same spacing as the columns below: every month start before this one adds a gap.
            val gapsBefore = monthStarts.take(label.weekIndex + 1).count { it }
            Text(
                text = label.text,
                style = MaterialTheme.typography.labelSmall
                    .copy(fontSize = AppTextSizes.Micro, fontWeight = FontWeight.Normal)
                    .withCappedFontScale(),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                softWrap = false,
                modifier = Modifier.offset(x = (cellSize + weekGap) * label.weekIndex + MonthExtraGap * gapsBefore)
            )
        }
    }
}

@Composable
private fun WeekdayLabels(
    cellSize: Dp,
    verticalGap: Dp,
    modifier: Modifier = Modifier
) {
    // Monday, Wednesday and Friday are enough to read the rows; blanks keep them aligned.
    val locale = LocalAppDateFormatter.current.locale
    fun letter(day: DayOfWeek) = day.getDisplayName(TextStyle.NARROW, locale)
    val labels = listOf(letter(DayOfWeek.MONDAY), "", letter(DayOfWeek.WEDNESDAY), "", letter(DayOfWeek.FRIDAY), "", "")

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(verticalGap)
    ) {
        labels.forEach { label ->
            Box(
                modifier = Modifier.size(cellSize),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall
                        .copy(fontSize = AppTextSizes.Micro, fontWeight = FontWeight.Normal)
                        .withCappedFontScale(),
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun WeekColumn(
    weekStart: LocalDate,
    cellSize: Dp,
    verticalGap: Dp,
    trainingDays: Map<LocalDate, TrainingDay>,
    today: LocalDate,
    onOpenDay: (LocalDate) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(verticalGap)) {
        repeat(7) { dayOffset ->
            val currentDay = weekStart.plusDays(dayOffset.toLong())
            val day = trainingDays[currentDay]
            val state = when {
                currentDay.isAfter(today) -> DayState.FUTURE
                day == null -> DayState.REST
                else -> when (day.level) {
                    TrainingDayLevel.TRAINED -> DayState.TRAINED
                    TrainingDayLevel.SOME_CLEARED -> DayState.SOME_CLEARED
                    TrainingDayLevel.MOST_CLEARED -> DayState.MOST_CLEARED
                }
            }
            // Only a day with sets has anything to open.
            val isOpenable = day != null && !currentDay.isAfter(today)
            DaySquare(
                state = state,
                size = cellSize,
                onClick = if (isOpenable) ({ onOpenDay(currentDay) }) else null
            )
        }
    }
}

@Composable
private fun DaySquare(state: DayState, size: Dp, onClick: (() -> Unit)? = null) {
    val color = when (state) {
        DayState.FUTURE -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = FutureDayAlpha)
        DayState.REST -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = AppAlpha.Tint)
        DayState.TRAINED -> MaterialTheme.colorScheme.primary.copy(alpha = TrainedDayAlpha)
        DayState.SOME_CLEARED -> MaterialTheme.colorScheme.primary.copy(alpha = AppAlpha.Half)
        DayState.MOST_CLEARED -> MaterialTheme.colorScheme.primary
    }
    val shape = RoundedCornerShape(2.dp)
    Box(
        modifier = Modifier
            .size(size)
            .clip(shape)
            .background(color = color, shape = shape)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
    )
}

/** What the filled colors mean. Decorative for TalkBack; the grid's description says it. */
@Composable
private fun Legend() {
    ChartLegend(
        items = listOf(
            ChartLegendItem(stringResource(R.string.consistency_none)) { DaySquare(DayState.TRAINED, 10.dp) },
            ChartLegendItem(stringResource(R.string.consistency_some)) { DaySquare(DayState.SOME_CLEARED, 10.dp) },
            ChartLegendItem(stringResource(R.string.consistency_most)) { DaySquare(DayState.MOST_CLEARED, 10.dp) },
        ),
        modifier = Modifier.clearAndSetSemantics { }
    )
}
