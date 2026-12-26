package com.ferrea.domain.backup

import com.ferrea.domain.model.backup.BackupExportDto
import com.ferrea.domain.model.backup.BackupSetDto
import java.io.File
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DemoHistoryTest {
    private val rome = ZoneId.of("Europe/Rome")
    private val utc = ZoneId.of("UTC")

    private fun at(day: String, hour: Int) = BackupSetDto(
        exerciseId = "32", reps = 8, weight = 50.0,
        timestamp = LocalDate.parse(day).atTime(hour, 0).atZone(utc).toInstant().toEpochMilli()
    )

    private fun BackupSetDto.local(zone: ZoneId): ZonedDateTime = Instant.ofEpochMilli(timestamp).atZone(zone)

    @Test
    fun `the last session was yesterday and the spacing stays`() {
        val moved = BackupExportDto(sets = listOf(at("2025-01-06", 18), at("2025-01-08", 18)))
            .endingTheDayBefore(LocalDate.parse("2027-03-10"), rome).sets
        assertEquals(LocalDate.parse("2027-03-09"), moved.last().local(rome).toLocalDate())
        assertEquals(LocalDate.parse("2027-03-07"), moved.first().local(rome).toLocalDate())
    }

    @Test
    fun `the hour is the same in every zone and across a clock change`() {
        val history = BackupExportDto(sets = listOf(at("2025-01-01", 18), at("2025-02-01", 18)))
        listOf(rome, ZoneId.of("America/Los_Angeles"), ZoneId.of("Asia/Tokyo")).forEach { zone ->
            // Italy and California both change their clocks inside this month.
            val moved = history.endingTheDayBefore(LocalDate.parse("2027-04-10"), zone).sets
            moved.forEach { assertEquals(18, it.local(zone).hour) }
        }
    }

    @Test
    fun `an empty history stays empty`() {
        assertEquals(0, BackupExportDto().endingTheDayBefore(LocalDate.parse("2027-01-01"), rome).sets.size)
    }

    @Test
    fun `the bundled history only uses default exercises`() {
        // Sets of an unknown exercise are skipped on import, so a renamed id would thin the demo silently.
        val history = Json.decodeFromString(
            BackupExportDto.serializer(), File("src/demo/assets/demo_history.json").readText()
        )
        val defaults = Regex("\"id\"\\s*:\\s*\"([^\"]+)\"")
            .findAll(File("src/main/assets/default_exercises.json").readText()).map { it.groupValues[1] }.toSet()
        assertTrue(history.sets.size > 1000)
        assertEquals(emptySet<String>(), history.sets.map { it.exerciseId }.toSet() - defaults)
    }
}
