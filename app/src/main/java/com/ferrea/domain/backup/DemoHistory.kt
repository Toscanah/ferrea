package com.ferrea.domain.backup

import com.ferrea.domain.model.backup.BackupExportDto
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.temporal.ChronoUnit

/**
 * The invented history of the demo build, moved so its last session was the day before [today].
 * A fixed history would go stale: after 90 days nothing would count as a current target.
 *
 * The file's timestamps are wall-clock times written as UTC, so a workout at 18:00 is at 18:00 in
 * [zone], whichever that is, and a clock change in between does not move it.
 */
fun BackupExportDto.endingTheDayBefore(today: LocalDate, zone: ZoneId): BackupExportDto {
    fun wallClock(timestamp: Long) = Instant.ofEpochMilli(timestamp).atZone(ZoneOffset.UTC).toLocalDateTime()

    val lastDay = sets.maxOfOrNull { it.timestamp }?.let { wallClock(it).toLocalDate() } ?: return this
    val days = ChronoUnit.DAYS.between(lastDay, today.minusDays(1))
    return copy(
        sets = sets.map { set ->
            set.copy(timestamp = wallClock(set.timestamp).plusDays(days).atZone(zone).toInstant().toEpochMilli())
        }
    )
}
