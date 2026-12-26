package com.ferrea.domain.backup

import java.time.Instant
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import com.ferrea.domain.text.Words
import com.ferrea.domain.text.Phrase

/**
 * When an automatic backup is due. Pure, so it is unit tested.
 *
 * Counted in calendar days, not in 24-hour spans: "every day" means once per day however the
 * training times drift, and a backup taken at 18:05 does not make one at 17:55 the next day wait.
 */
object AutoBackupSchedule {
    /** Interval choices in days; 0 is off. */
    val IntervalOptionsDays = listOf(0, 1, 3, 5, 7)

    /** Backups kept in the folder; the oldest ones are deleted. */
    const val KeepCount = 7

    const val FilePrefix = "ferrea_auto_backup_"

    fun isDue(
        lastBackupAt: Long,
        now: Long,
        intervalDays: Int,
        zone: ZoneId = ZoneId.systemDefault()
    ): Boolean {
        if (intervalDays <= 0) return false
        if (lastBackupAt <= 0L) return true
        val lastDay = Instant.ofEpochMilli(lastBackupAt).atZone(zone).toLocalDate()
        val today = Instant.ofEpochMilli(now).atZone(zone).toLocalDate()
        return ChronoUnit.DAYS.between(lastDay, today) >= intervalDays
    }

    /** File name for a backup made on [now]'s day. One per day: a second backup the same day replaces it. */
    fun fileName(now: Long, zone: ZoneId = ZoneId.systemDefault()): String {
        val date = Instant.ofEpochMilli(now).atZone(zone).toLocalDate()
        return "$FilePrefix${date.year}_%02d_%02d.json".format(date.monthValue, date.dayOfMonth)
    }

    /** Names to delete so that only the newest [KeepCount] remain. File names sort by date. */
    fun namesToPrune(existing: List<String>): List<String> =
        existing.filter { it.startsWith(FilePrefix) }
            .sortedDescending()
            .drop(KeepCount)

    fun intervalLabel(days: Int): String = when (days) {
        0 -> Words(Phrase.BACKUP_OFF)
        1 -> Words(Phrase.BACKUP_DAILY)
        7 -> Words(Phrase.BACKUP_WEEKLY)
        else -> Words(Phrase.BACKUP_EVERY_DAYS, days)
    }
}
