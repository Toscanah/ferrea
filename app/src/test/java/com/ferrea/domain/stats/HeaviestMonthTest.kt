package com.ferrea.domain.stats

import com.ferrea.domain.model.ExerciseSet
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId

class HeaviestMonthTest {
    private val zone = ZoneId.of("UTC")
    private fun millis(date: LocalDate) = date.atStartOfDay(zone).toInstant().toEpochMilli()
    private val now = millis(LocalDate.of(2026, 12, 9))

    private fun set(date: LocalDate, weight: Float, reps: Int, warmup: Boolean = false) = ExerciseSet(
        exerciseId = "bench", reps = reps, weight = weight, note = "", timestamp = millis(date), isWarmup = warmup
    )

    @Test
    fun nothingLoggedSaysNothing() {
        assertNull(heaviestMonthComparison(emptyList(), zone, now))
    }

    @Test
    fun tooLittleHistoryFallsBack() {
        val sets = listOf(set(LocalDate.of(2026, 10, 1), 100f, 10), set(LocalDate.of(2026, 11, 1), 100f, 10))
        assertNull(heaviestMonthComparison(sets, zone, now))
    }

    @Test
    fun countsLifetimeInHeaviestMonths() {
        val sets = listOf(
            set(LocalDate.of(2026, 1, 5), 100f, 10),
            set(LocalDate.of(2026, 2, 5), 100f, 10),
            set(LocalDate.of(2026, 3, 5), 100f, 20),
            set(LocalDate.of(2026, 4, 5), 100f, 10)
        )
        val result = heaviestMonthComparison(sets, zone, now)
        assertNotNull(result)
        assertEquals(YearMonth.of(2026, 3), result!!.month)
        assertEquals(2000f, result.tonnageKg, 0.01f)
        assertEquals(2.5f, result.times, 0.001f)
    }

    @Test
    fun warmupsDoNotCount() {
        val sets = listOf(
            set(LocalDate.of(2026, 1, 5), 100f, 10),
            set(LocalDate.of(2026, 2, 5), 100f, 10),
            set(LocalDate.of(2026, 2, 5), 500f, 50, warmup = true)
        )
        val result = heaviestMonthComparison(sets, zone, now)
        assertEquals(1000f, result!!.tonnageKg, 0.01f)
    }

    @Test
    fun aSingleBigMonthFallsBack() {
        val sets = listOf(set(LocalDate.of(2026, 1, 5), 100f, 10), set(LocalDate.of(2026, 2, 5), 10f, 10))
        assertNull(heaviestMonthComparison(sets, zone, now))
    }
}
