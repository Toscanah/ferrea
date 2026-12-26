package com.ferrea.feature.trend.general.components

import com.ferrea.core.ui.utils.GraphMathHelper
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.TemporalAdjusters

/** What a date mark under the Typical lift chart says: a day, a month, or a January shown as its year. */
internal enum class TickKind { DAY, MONTH, JANUARY }

internal data class DateTick(val millis: Long, val kind: TickKind)

private const val DAY_MS = 24L * 60 * 60 * 1000

/** From this length the first date of the axis reads as a month and year, not a day. */
private const val YEAR_LONG_DAYS = 365L

internal fun spansAYear(startMillis: Long, endMillis: Long): Boolean =
    (endMillis - startMillis) / DAY_MS >= YEAR_LONG_DAYS

/**
 * Which date labels are drawn, as indexes into [spans] (each label's left and right edge). Januaries take their
 * room first, because they carry the year; the other dates fill what is left, [gap] apart and inside [room].
 */
internal fun fittingLabels(
    spans: List<ClosedFloatingPointRange<Float>>,
    kinds: List<TickKind>,
    room: ClosedFloatingPointRange<Float>,
    gap: Float
): List<Int> {
    val taken = mutableListOf<Int>()
    spans.indices.sortedBy { if (kinds[it] == TickKind.JANUARY) 0 else 1 }.forEach { index ->
        val span = spans[index]
        val inside = span.start >= room.start && span.endInclusive <= room.endInclusive
        val clear = taken.all {
            span.start >= spans[it].endInclusive + gap || span.endInclusive + gap <= spans[it].start
        }
        if (inside && clear) taken += index
    }
    return taken.sorted()
}

/** The axis always reaches at least this far either side of zero, so a flat curve is not magnified into noise. */
private const val MIN_AXIS_PERCENT = 3f
private const val PERCENT_INTERVALS = 5

/**
 * The vertical axis for [percents]. It aims for finer steps than the other graphs (25% is allowed), because
 * a curve that dips just under zero would otherwise leave a whole empty step of 50% below it.
 */
internal fun strengthAxisBounds(percents: List<Float>): GraphMathHelper.AxisBounds {
    val points = percents + listOf(-MIN_AXIS_PERCENT, MIN_AXIS_PERCENT)
    // Under 10% a step stays a whole number, so no label reads "2.5%".
    val smallSteps = (points.max() - points.min()) / PERCENT_INTERVALS < 10f
    return GraphMathHelper.calculateAxisBounds(points, isIntegerMode = smallSteps, targetIntervals = PERCENT_INTERVALS)
}

/**
 * Where the vertical date marks go. They are anchored to the calendar, not to the range, so they stay where
 * they are when another range is picked: every second Monday up to about four months, then the first of the
 * month, thinned to every third month and then to every January as the chart gets longer. Only dates strictly
 * between the first and last week are returned: those two carry their own labels.
 */
internal fun dateTicks(startMillis: Long, endMillis: Long, zone: ZoneId): List<DateTick> {
    if (endMillis <= startMillis) return emptyList()
    val days = (endMillis - startMillis) / DAY_MS
    val first = Instant.ofEpochMilli(startMillis).atZone(zone).toLocalDate()
    val last = Instant.ofEpochMilli(endMillis).atZone(zone).toLocalDate()

    val dates: List<Pair<LocalDate, TickKind>> = if (days <= WEEKLY_UP_TO_DAYS) {
        // Mondays with an even week count since the epoch (a Monday's epoch day leaves 4 when divided by 7).
        generateSequence(first.with(TemporalAdjusters.nextOrSame(DayOfWeek.MONDAY))) { it.plusWeeks(1) }
            .takeWhile { !it.isAfter(last) }
            .filter { Math.floorDiv(it.toEpochDay() - 4, 7L) % 2L == 0L }
            .map { it to TickKind.DAY }
            .toList()
    } else {
        val monthStep = when {
            days <= MONTHLY_UP_TO_DAYS -> 1
            days <= QUARTERLY_UP_TO_DAYS -> 3
            else -> 12
        }
        generateSequence(first.withDayOfMonth(1).let { if (it.isBefore(first)) it.plusMonths(1) else it }) {
            it.plusMonths(1)
        }
            .takeWhile { !it.isAfter(last) }
            .filter { (it.monthValue - 1) % monthStep == 0 }
            .map { it to if (it.monthValue == 1) TickKind.JANUARY else TickKind.MONTH }
            .toList()
    }

    return dates
        .map { (date, kind) -> DateTick(date.atStartOfDay(zone).toInstant().toEpochMilli(), kind) }
        .filter { it.millis > startMillis && it.millis < endMillis }
}

private const val WEEKLY_UP_TO_DAYS = 120L
private const val MONTHLY_UP_TO_DAYS = 430L
private const val QUARTERLY_UP_TO_DAYS = 1500L
