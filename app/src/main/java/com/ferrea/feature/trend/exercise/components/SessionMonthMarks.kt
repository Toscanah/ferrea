package com.ferrea.feature.trend.exercise.components

import com.ferrea.feature.trend.general.components.TickKind
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/**
 * A faint vertical mark where a calendar period starts. The graph spaces sessions evenly, not by date, so a mark
 * sits in the gap before session [index] (the first one on or after [millis]).
 */
internal data class MonthMark(val millis: Long, val kind: TickKind, val index: Int)

/** The most marks drawn: a few that orient the eye, not a grid. */
internal const val MAX_MONTH_MARKS = 4

private val MONTH_STEPS = listOf(1, 3, 6, 12, 24, 60)

/**
 * Where the month marks go for sessions at [timestamps] (oldest first). They follow the calendar: every month,
 * or every third, sixth or twelfth as the history gets longer, whichever is the finest that gives at most
 * [MAX_MONTH_MARKS]. A January reads as its year. Two marks in one gap (a break) keep the earlier January or,
 * failing that, the earlier mark.
 */
internal fun sessionMonthMarks(timestamps: List<Long>, zone: ZoneId): List<MonthMark> {
    if (timestamps.size < 2) return emptyList()
    val first = Instant.ofEpochMilli(timestamps.first()).atZone(zone).toLocalDate()
    val last = Instant.ofEpochMilli(timestamps.last()).atZone(zone).toLocalDate()

    fun marksEvery(step: Int): List<MonthMark> {
        val starts = generateSequence(first.withDayOfMonth(1).plusMonths(1)) { it.plusMonths(1) }
            .takeWhile { !it.isAfter(last) }
            .filter { (it.year * 12 + it.monthValue - 1) % step == 0 }
            .toList()
        val byIndex = linkedMapOf<Int, MonthMark>()
        starts.forEach { date: LocalDate ->
            val millis = date.atStartOfDay(zone).toInstant().toEpochMilli()
            val index = timestamps.indexOfFirst { it >= millis }
            if (index <= 0) return@forEach
            val kind = if (date.monthValue == 1) TickKind.JANUARY else TickKind.MONTH
            val existing = byIndex[index]
            if (existing == null || (kind == TickKind.JANUARY && existing.kind != TickKind.JANUARY)) {
                byIndex[index] = MonthMark(millis, kind, index)
            }
        }
        return byIndex.values.toList()
    }

    return MONTH_STEPS.firstNotNullOfOrNull { step -> marksEvery(step).takeIf { it.size <= MAX_MONTH_MARKS } }
        ?: marksEvery(MONTH_STEPS.last()).take(MAX_MONTH_MARKS)
}
