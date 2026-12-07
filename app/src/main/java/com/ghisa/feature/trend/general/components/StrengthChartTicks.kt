package com.ghisa.feature.trend.general.components

import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.TemporalAdjusters

/** What a date mark under the Typical lift chart says: a day, a month, or a January with its year. */
internal enum class TickKind { DAY, MONTH, JANUARY }

internal data class DateTick(val millis: Long, val kind: TickKind)

private const val DAY_MS = 24L * 60 * 60 * 1000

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
