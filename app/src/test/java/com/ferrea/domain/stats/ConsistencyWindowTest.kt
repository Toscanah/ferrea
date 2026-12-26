package com.ferrea.domain.stats

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ConsistencyWindowTest {

    /** A Tuesday; its week starts on 30 November. */
    private val today = LocalDate.of(2026, 12, 1)
    private val current = LocalDate.of(2026, 9, 14)

    /** Two spells of training with eight months between them. */
    private val days = setOf(
        LocalDate.of(2026, 1, 6), LocalDate.of(2026, 1, 20),
        LocalDate.of(2026, 10, 5), LocalDate.of(2026, 11, 30)
    )

    private fun inside(start: LocalDate, day: LocalDate) = !day.isBefore(start) && !day.isAfter(ConsistencyWindow.end(start))

    @Test
    fun theWindowEndsWithThisWeek() {
        assertEquals(current, ConsistencyWindow.current(today))
        assertEquals(LocalDate.of(2026, 12, 6), ConsistencyWindow.end(current))
    }

    @Test
    fun itStepsBackFourWeeksWhereThereIsSomethingToShow() {
        assertEquals(current.minusWeeks(4), ConsistencyWindow.previous(current, days))
    }

    @Test
    fun pagingBackCrossesALongBreakAndReachesEveryDay() {
        val seen = mutableSetOf<LocalDate>()
        var start: LocalDate? = current
        var steps = 0
        while (start != null) {
            val shown = start
            seen += days.filter { inside(shown, it) }
            start = ConsistencyWindow.previous(shown, days)
            assertTrue(++steps < 40)
        }

        assertEquals(days, seen)
    }

    @Test
    fun pagingForwardEndsAtThisWeek() {
        var start = LocalDate.of(2025, 10, 27)
        var steps = 0
        while (true) {
            start = ConsistencyWindow.next(start, days, today) ?: break
            assertTrue(++steps < 40)
        }

        assertEquals(current, start)
        assertNull(ConsistencyWindow.next(current, days, today))
    }

    @Test
    fun afterALongAbsenceOneStepBackReachesTheLastWorkouts() {
        val old = setOf(LocalDate.of(2026, 1, 6))
        val previous = ConsistencyWindow.previous(current, old)!!

        assertTrue(inside(previous, old.single()))
        assertNull(ConsistencyWindow.previous(previous, old))
    }

    @Test
    fun theWeeklyPaceCountsOnlyWeeksSinceTheFirstWorkout() {
        val firstWeek = setOf(LocalDate.of(2026, 11, 30), today)

        assertEquals(2f, ConsistencyWindow.perWeek(current, firstWeek, today), 0.001f)
    }

    @Test
    fun aFullWindowDividesByTwelve() {
        // Four days in the window (5 October, 30 November) of a history that began in January.
        assertEquals(2 / 12f, ConsistencyWindow.perWeek(current, days, today), 0.001f)
    }

    @Test
    fun nothingLoggedMeansNoPace() {
        assertEquals(0f, ConsistencyWindow.perWeek(current, emptySet(), today), 0f)
        assertNull(ConsistencyWindow.previous(current, emptySet()))
    }
}
