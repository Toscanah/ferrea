package com.ferrea.utils

import com.ferrea.core.datetime.DateUtils
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZonedDateTime

class DateUtilsTest {

    @Test
    fun testDaysBetweenDstSpringForward() {
        val dstZone = ZoneId.of("Europe/Rome")

        val dayBeforeDst = ZonedDateTime.of(
            LocalDateTime.of(2025, 3, 29, 12, 0),
            dstZone
        ).toInstant().toEpochMilli()

        val dayOfDst = ZonedDateTime.of(
            LocalDateTime.of(2025, 3, 30, 12, 0),
            dstZone
        ).toInstant().toEpochMilli()

        val dayAfterDst = ZonedDateTime.of(
            LocalDateTime.of(2025, 3, 31, 12, 0),
            dstZone
        ).toInstant().toEpochMilli()

        val diff1 = DateUtils.daysBetween(dayBeforeDst, dayOfDst, dstZone)
        val diff2 = DateUtils.daysBetween(dayBeforeDst, dayAfterDst, dstZone)

        assertEquals(1, diff1)
        assertEquals(2, diff2)
    }

    @Test
    fun testDaysBetweenDstFallBack() {
        val dstZone = ZoneId.of("Europe/Rome")

        val dayBeforeDst = ZonedDateTime.of(
            LocalDateTime.of(2025, 10, 25, 12, 0),
            dstZone
        ).toInstant().toEpochMilli()

        val dayOfDst = ZonedDateTime.of(
            LocalDateTime.of(2025, 10, 26, 12, 0),
            dstZone
        ).toInstant().toEpochMilli()

        val diff = DateUtils.daysBetween(dayBeforeDst, dayOfDst, dstZone)
        assertEquals(1, diff)
    }
}
