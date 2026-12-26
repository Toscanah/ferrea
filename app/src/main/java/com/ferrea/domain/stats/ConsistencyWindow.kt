package com.ferrea.domain.stats

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.time.temporal.TemporalAdjusters

/**
 * The twelve weeks the consistency grid shows, and where paging goes from them. A window is named by the
 * Monday it starts on, and the grid opens on the one that ends with this week.
 */
object ConsistencyWindow {
    const val WEEKS = 12
    private const val PAGE_WEEKS = 4L

    fun current(today: LocalDate): LocalDate = today.monday().minusWeeks(WEEKS - 1L)

    fun end(start: LocalDate): LocalDate = start.plusWeeks(WEEKS - 1L).plusDays(6)

    private fun holdsAny(start: LocalDate, days: Set<LocalDate>): Boolean =
        days.any { !it.isBefore(start) && !it.isAfter(end(start)) }

    /**
     * Four weeks earlier, or straight to the last earlier workouts when those four weeks hold nothing, so
     * a long break cannot stop the paging. Null when nothing is older than [start].
     */
    fun previous(start: LocalDate, days: Set<LocalDate>): LocalDate? {
        val latestOlder = days.filter { it.isBefore(start) }.maxOrNull() ?: return null
        val step = start.minusWeeks(PAGE_WEEKS)
        return if (holdsAny(step, days)) step else current(latestOlder)
    }

    /** Four weeks later, jumping over an empty stretch the same way and never past this week. */
    fun next(start: LocalDate, days: Set<LocalDate>, today: LocalDate): LocalDate? {
        val current = current(today)
        if (!start.isBefore(current)) return null
        val earliestNewer = days.filter { it.isAfter(end(start)) }.minOrNull() ?: return null
        val step = minOf(start.plusWeeks(PAGE_WEEKS), current)
        return if (holdsAny(step, days)) step else minOf(earliestNewer.monday(), current)
    }

    /**
     * Workouts a week in the window, counting only the weeks that could hold one: from the first workout
     * ever logged to this week.
     */
    fun perWeek(start: LocalDate, days: Set<LocalDate>, today: LocalDate): Float {
        val first = days.minOrNull() ?: return 0f
        val from = maxOf(start, first.monday())
        val to = minOf(start.plusWeeks(WEEKS - 1L), today.monday())
        val weeks = (ChronoUnit.WEEKS.between(from, to) + 1).coerceAtLeast(1)
        return days.count { !it.isBefore(start) && !it.isAfter(end(start)) } / weeks.toFloat()
    }

    private fun LocalDate.monday(): LocalDate = with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
}
