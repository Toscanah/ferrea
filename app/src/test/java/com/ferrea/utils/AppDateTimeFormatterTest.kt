package com.ferrea.utils

import com.ferrea.core.datetime.AppDateTimeFormatter
import com.ferrea.data.local.datastore.DateFormatOption
import com.ferrea.data.local.datastore.TimeFormatOption
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.ZoneId
import java.time.ZonedDateTime

class AppDateTimeFormatterTest {

    private val zoneId = ZoneId.of("UTC")
    private val timestamp: Long = ZonedDateTime.of(2026, 10, 20, 14, 30, 0, 0, zoneId)
        .toInstant()
        .toEpochMilli()

    @Test
    fun testDateFormattingOptions() {
        val dmy = AppDateTimeFormatter.formatDate(timestamp, DateFormatOption.DMY)
        val mdy = AppDateTimeFormatter.formatDate(timestamp, DateFormatOption.MDY)
        val ymd = AppDateTimeFormatter.formatDate(timestamp, DateFormatOption.YMD)

        assertTrue("DMY should contain 20/10/2026, got $dmy", dmy.contains("20/10/2026"))
        assertTrue("MDY should contain 10/20/2026, got $mdy", mdy.contains("10/20/2026"))
        assertTrue("YMD should contain 2026-10-20, got $ymd", ymd.contains("2026-10-20"))
    }

    @Test
    fun testTimeFormattingOptions() {
        val h12 = AppDateTimeFormatter.formatTime(timestamp, TimeFormatOption.H12)
        val h24 = AppDateTimeFormatter.formatTime(timestamp, TimeFormatOption.H24)

        assertTrue("H12 should contain :30 and AM/PM, got $h12", h12.contains(":30") && (h12.contains("pm", ignoreCase = true) || h12.contains("am", ignoreCase = true)))
        assertTrue("H24 should contain :30, got $h24", h24.contains(":30"))
    }

    @Test
    fun testOptionLabelWithLiveSample() {
        val labelDmy = AppDateTimeFormatter.formatDateFormatOptionLabel(DateFormatOption.DMY, null, timestamp)
        assertTrue("Label should contain DD/MM/YYYY and sample, got $labelDmy", labelDmy.contains("DD/MM/YYYY") && labelDmy.contains("20/10/2026"))
    }
}
