package com.ferrea.core.ui.formatter

import com.ferrea.useEnglishText
import com.ferrea.core.datetime.AppDateFormatter
import com.ferrea.data.local.datastore.DateFormatOption
import com.ferrea.data.local.datastore.TimeFormatOption
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.ZoneId
import java.time.ZonedDateTime
import java.util.Locale

class AppDateFormatterTest {
    init {
        useEnglishText()
    }

    private val zoneUtc = ZoneId.of("UTC")
    private val zoneRome = ZoneId.of("Europe/Rome")

    private val timestampUtc: Long = ZonedDateTime.of(2026, 10, 20, 14, 30, 0, 0, zoneUtc)
        .toInstant()
        .toEpochMilli()

    @Test
    fun testAllDateFormatOptionsInUSLocale() {
        val locale = Locale.US
        for (option in DateFormatOption.entries) {
            val formatter = AppDateFormatter(dateFormat = option, zoneId = zoneUtc, locale = locale)

            val dateStr = formatter.date(timestampUtc)
            val dateLongStr = formatter.dateLong(timestampUtc)
            val dateShortStr = formatter.dateShort(timestampUtc)
            val monthYearStr = formatter.monthYear(timestampUtc)

            when (option) {
                DateFormatOption.DMY -> {
                    assertEquals("20/10/2026", dateStr)
                    assertEquals("20 Oct 2026", dateLongStr)
                    assertEquals("20 Oct", dateShortStr)
                    assertEquals("Oct 2026", monthYearStr)
                }
                DateFormatOption.MDY -> {
                    assertEquals("10/20/2026", dateStr)
                    assertEquals("Oct 20, 2026", dateLongStr)
                    assertEquals("Oct 20", dateShortStr)
                    assertEquals("Oct 2026", monthYearStr)
                }
                DateFormatOption.YMD -> {
                    assertEquals("2026-10-20", dateStr)
                    assertEquals("2026-10-20", dateLongStr)
                    assertEquals("10-20", dateShortStr)
                    assertEquals("2026-10", monthYearStr)
                }
                DateFormatOption.SYSTEM -> {
                    assertTrue(dateStr.contains("20"))
                    assertTrue(dateLongStr.contains("2026"))
                    assertTrue(dateShortStr.contains("20") || dateShortStr.contains("Oct"))
                    assertTrue(monthYearStr.contains("2026"))
                }
            }
        }
    }

    @Test
    fun testAllDateFormatOptionsInItalianLocale() {
        val locale = Locale.ITALY
        for (option in DateFormatOption.entries) {
            val formatter = AppDateFormatter(dateFormat = option, zoneId = zoneUtc, locale = locale)

            val dateStr = formatter.date(timestampUtc)
            val dateLongStr = formatter.dateLong(timestampUtc)
            val dateShortStr = formatter.dateShort(timestampUtc)
            val monthYearStr = formatter.monthYear(timestampUtc)

            when (option) {
                DateFormatOption.DMY -> {
                    assertEquals("20/10/2026", dateStr)
                    assertTrue("Expected Italian short month in '$dateLongStr'", dateLongStr.contains("2026") && dateLongStr.contains("20"))
                    assertTrue("Expected Italian short month in '$dateShortStr'", dateShortStr.contains("20"))
                    assertTrue("Expected Italian short month in '$monthYearStr'", monthYearStr.contains("2026"))
                }
                DateFormatOption.MDY -> {
                    assertEquals("10/20/2026", dateStr)
                }
                DateFormatOption.YMD -> {
                    assertEquals("2026-10-20", dateStr)
                    assertEquals("2026-10", monthYearStr)
                }
                DateFormatOption.SYSTEM -> {
                    assertTrue(dateStr.contains("20"))
                }
            }
        }
    }

    @Test
    fun testTimeFormatsH12VsH24() {
        val h12Formatter = AppDateFormatter(timeFormat = TimeFormatOption.H12, zoneId = zoneUtc, locale = Locale.US)
        val h24Formatter = AppDateFormatter(timeFormat = TimeFormatOption.H24, zoneId = zoneUtc, locale = Locale.US)
        val sys24Formatter = AppDateFormatter(timeFormat = TimeFormatOption.SYSTEM, zoneId = zoneUtc, locale = Locale.US, is24HourSystem = true)
        val sys12Formatter = AppDateFormatter(timeFormat = TimeFormatOption.SYSTEM, zoneId = zoneUtc, locale = Locale.US, is24HourSystem = false)

        assertEquals("2:30 PM", h12Formatter.time(timestampUtc))
        assertEquals("14:30", h24Formatter.time(timestampUtc))
        assertEquals("14:30", sys24Formatter.time(timestampUtc))
        assertEquals("2:30 PM", sys12Formatter.time(timestampUtc))
    }

    @Test
    fun testSystemFallbackWithInjectedPatternProvider() {
        val patternProvider: (String, Locale) -> String? = { skeleton, _ ->
            when (skeleton) {
                "yMd" -> "yyyy/MM/dd"
                "yMMMd" -> "dd-MMM-yyyy"
                "MMMd" -> "MMM.dd"
                "yMMM" -> "yyyy/MMM"
                else -> null
            }
        }

        val formatter = AppDateFormatter(
            dateFormat = DateFormatOption.SYSTEM,
            zoneId = zoneUtc,
            locale = Locale.US,
            patternProvider = patternProvider
        )

        assertEquals("2026/10/20", formatter.date(timestampUtc))
        assertEquals("20-Oct-2026", formatter.dateLong(timestampUtc))
        assertEquals("Oct.20", formatter.dateShort(timestampUtc))
        assertEquals("2026/Oct", formatter.monthYear(timestampUtc))
    }

    @Test
    fun onlyADateFromAnotherYearSaysItsYear() {
        val formatter = AppDateFormatter(dateFormat = DateFormatOption.DMY, zoneId = zoneUtc, locale = Locale.US)

        assertEquals("20 Oct", formatter.dateShortOrLong(timestampUtc, java.time.LocalDate.of(2026, 12, 8)))
        assertEquals("20 Oct 2026", formatter.dateShortOrLong(timestampUtc, java.time.LocalDate.of(2027, 1, 2)))
        assertEquals("2026", formatter.year(timestampUtc))
    }

    @Test
    fun testRelativeDayAcrossMidnight() {
        val formatter = AppDateFormatter(dateFormat = DateFormatOption.DMY, zoneId = zoneRome, locale = Locale.ITALY)

        val nowMillis = ZonedDateTime.of(2026, 10, 20, 0, 5, 0, 0, zoneRome)
            .toInstant()
            .toEpochMilli()

        val todayMillis = ZonedDateTime.of(2026, 10, 20, 23, 55, 0, 0, zoneRome)
            .toInstant()
            .toEpochMilli()

        val yesterdayMillis = ZonedDateTime.of(2026, 10, 19, 23, 55, 0, 0, zoneRome)
            .toInstant()
            .toEpochMilli()

        val olderMillis = ZonedDateTime.of(2026, 10, 18, 12, 0, 0, 0, zoneRome)
            .toInstant()
            .toEpochMilli()

        assertEquals("Today", formatter.relativeDay(todayMillis, nowMillis))
        assertEquals("Yesterday", formatter.relativeDay(yesterdayMillis, nowMillis))
        assertTrue(formatter.relativeDay(olderMillis, nowMillis).contains("18"))
    }

    @Test
    fun testRelativeDayAcrossDstTransitionInRome() {
        val formatter = AppDateFormatter(dateFormat = DateFormatOption.DMY, zoneId = zoneRome, locale = Locale.ITALY)

        val nowMillis = ZonedDateTime.of(2026, 10, 25, 10, 0, 0, 0, zoneRome)
            .toInstant()
            .toEpochMilli()

        val yesterdayMillis = ZonedDateTime.of(2026, 10, 24, 10, 0, 0, 0, zoneRome)
            .toInstant()
            .toEpochMilli()

        assertEquals("Yesterday", formatter.relativeDay(yesterdayMillis, nowMillis))
    }
}
