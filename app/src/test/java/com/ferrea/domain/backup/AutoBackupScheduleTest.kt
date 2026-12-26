package com.ferrea.domain.backup

import com.ferrea.useEnglishText
import java.time.LocalDateTime
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AutoBackupScheduleTest {
    init {
        useEnglishText()
    }

    private val zone = ZoneId.of("Europe/Rome")

    private fun millis(year: Int, month: Int, day: Int, hour: Int, minute: Int = 0): Long =
        LocalDateTime.of(year, month, day, hour, minute).atZone(zone).toInstant().toEpochMilli()

    @Test
    fun offIsNeverDue() {
        assertFalse(AutoBackupSchedule.isDue(0L, millis(2026, 11, 16, 12), 0, zone))
    }

    @Test
    fun firstBackupIsDueImmediately() {
        assertTrue(AutoBackupSchedule.isDue(0L, millis(2026, 11, 16, 12), 1, zone))
    }

    @Test
    fun dailyIsOncePerCalendarDay() {
        val last = millis(2026, 11, 16, 18, 5)
        assertFalse(AutoBackupSchedule.isDue(last, millis(2026, 11, 16, 23, 59), 1, zone))
        // The next morning is due even though fewer than 24 hours passed.
        assertTrue(AutoBackupSchedule.isDue(last, millis(2026, 11, 17, 7, 0), 1, zone))
    }

    @Test
    fun threeDaysWaitsThreeCalendarDays() {
        val last = millis(2026, 11, 16, 20)
        assertFalse(AutoBackupSchedule.isDue(last, millis(2026, 11, 18, 21), 3, zone))
        assertTrue(AutoBackupSchedule.isDue(last, millis(2026, 11, 19, 6), 3, zone))
    }

    @Test
    fun fileNameHasOneEntryPerDay() {
        assertEquals("ferrea_auto_backup_2026_11_06.json", AutoBackupSchedule.fileName(millis(2026, 11, 6, 9), zone))
    }

    @Test
    fun pruningKeepsTheNewestAndIgnoresOtherFiles() {
        val names = (1..9).map { "ferrea_auto_backup_2026_11_%02d.json".format(it) } + "holiday_photo.jpg"
        val pruned = AutoBackupSchedule.namesToPrune(names)
        assertEquals(
            listOf("ferrea_auto_backup_2026_11_02.json", "ferrea_auto_backup_2026_11_01.json"),
            pruned
        )
    }

    @Test
    fun labels() {
        assertEquals("Off", AutoBackupSchedule.intervalLabel(0))
        assertEquals("Every day", AutoBackupSchedule.intervalLabel(1))
        assertEquals("Every 3 days", AutoBackupSchedule.intervalLabel(3))
        assertEquals("Every week", AutoBackupSchedule.intervalLabel(7))
    }
}
