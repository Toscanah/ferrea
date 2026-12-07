package com.ghisa.feature.trend.general.components

import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class StrengthChartTicksTest {
    private val zone = ZoneId.of("Europe/Rome")

    private fun millis(date: String) = LocalDate.parse(date).atStartOfDay(zone).toInstant().toEpochMilli()
    private fun dateOf(tick: DateTick) = Instant.ofEpochMilli(tick.millis).atZone(zone).toLocalDate()

    @Test
    fun aShortRangeGetsEverySecondMonday() {
        val ticks = dateTicks(millis("2026-10-08"), millis("2026-12-03"), zone)

        assertTrue(ticks.isNotEmpty())
        assertTrue(ticks.all { dateOf(it).dayOfWeek == DayOfWeek.MONDAY && it.kind == TickKind.DAY })
        // Two weeks apart, every time.
        ticks.zipWithNext().forEach { (a, b) -> assertEquals(14L, dateOf(b).toEpochDay() - dateOf(a).toEpochDay()) }
    }

    @Test
    fun theSameMondaysAppearWhateverTheStart() {
        val long = dateTicks(millis("2026-09-01"), millis("2026-12-03"), zone).map { it.millis }
        val short = dateTicks(millis("2026-10-08"), millis("2026-12-03"), zone).map { it.millis }

        assertTrue(long.containsAll(short))
    }

    @Test
    fun aLongerRangeGetsTheFirstOfEachMonth() {
        val ticks = dateTicks(millis("2026-04-18"), millis("2026-12-03"), zone)

        assertEquals(
            listOf("2026-05-01", "2026-06-01", "2026-07-01", "2026-08-01", "2026-09-01", "2026-10-01", "2026-11-01", "2026-12-01"),
            ticks.map { dateOf(it).toString() }
        )
        assertTrue(ticks.all { it.kind == TickKind.MONTH })
    }

    @Test
    fun januaryCarriesItsYear() {
        val ticks = dateTicks(millis("2026-10-10"), millis("2027-03-20"), zone)

        val january = ticks.single { dateOf(it).monthValue == 1 }
        assertEquals(TickKind.JANUARY, january.kind)
    }

    @Test
    fun yearsApartThinToQuartersThenYears() {
        val quarters = dateTicks(millis("2024-02-10"), millis("2026-12-03"), zone)
        assertTrue(quarters.all { dateOf(it).monthValue in listOf(1, 4, 7, 10) })

        val years = dateTicks(millis("2020-02-10"), millis("2026-12-03"), zone)
        assertTrue(years.all { dateOf(it).monthValue == 1 && it.kind == TickKind.JANUARY })
    }

    @Test
    fun theEndsAreNeverTicks() {
        val start = millis("2026-05-01")
        val end = millis("2026-12-01")
        val ticks = dateTicks(start, end, zone)

        assertTrue(ticks.none { it.millis == start || it.millis == end })
    }

    @Test
    fun anEmptyRangeHasNoTicks() {
        assertTrue(dateTicks(millis("2026-05-01"), millis("2026-05-01"), zone).isEmpty())
    }
}
