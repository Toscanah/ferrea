package com.ferrea.feature.trend.exercise.components

import com.ferrea.feature.trend.general.components.TickKind
import java.time.LocalDate
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SessionMonthMarksTest {
    private val zone = ZoneId.of("Europe/Rome")
    private fun millis(date: String) = LocalDate.parse(date).atStartOfDay(zone).toInstant().toEpochMilli()
    private fun marks(vararg dates: String) = sessionMonthMarks(dates.map(::millis), zone)

    @Test
    fun fewerThanTwoSessionsHaveNoMarks() {
        assertTrue(marks().isEmpty())
        assertTrue(marks("2026-10-05").isEmpty())
    }

    @Test
    fun sessionsInOneMonthHaveNoMarks() {
        assertTrue(marks("2026-10-05", "2026-10-12", "2026-10-26").isEmpty())
    }

    @Test
    fun aMarkSitsBeforeTheFirstSessionOfANewMonth() {
        val result = marks("2026-10-05", "2026-10-26", "2026-11-03", "2026-11-10")
        assertEquals(listOf(2), result.map { it.index })
        assertEquals(TickKind.MONTH, result.single().kind)
    }

    @Test
    fun aBreakGivesOneMarkNotOnePerEmptyMonth() {
        val result = marks("2026-05-05", "2026-05-12", "2026-09-01", "2026-09-08")
        assertEquals(1, result.size)
        assertEquals(2, result.single().index)
    }

    @Test
    fun neverMoreThanAFewMarks() {
        val dates = (0 until 40).map { LocalDate.of(2024, 1, 10).plusDays(it * 20L).toString() }
        val result = sessionMonthMarks(dates.map(::millis), zone)
        assertTrue(result.size <= MAX_MONTH_MARKS)
        assertTrue(result.isNotEmpty())
    }

    @Test
    fun aJanuaryIsMarkedAsItsYear() {
        val dates = (0 until 14).map { LocalDate.of(2025, 11, 1).plusDays(it * 20L).toString() }
        val result = sessionMonthMarks(dates.map(::millis), zone)
        assertTrue(result.any { it.kind == TickKind.JANUARY })
    }

    @Test
    fun marksAreDedupedPerGapAndInOrder() {
        val dates = (0 until 40).map { LocalDate.of(2023, 1, 10).plusDays(it * 25L).toString() }
        val result = sessionMonthMarks(dates.map(::millis), zone)
        assertEquals(result.map { it.index }.distinct().sorted(), result.map { it.index })
        assertTrue(result.all { it.index > 0 })
    }
}
