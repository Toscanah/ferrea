package com.ferrea.domain.progression

import com.ferrea.useEnglishText
import com.ferrea.domain.model.ExerciseSet
import com.ferrea.domain.model.backup.BackupExportDto
import com.ferrea.feature.trend.general.adaptationBannerTitle
import java.io.File
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.Locale
import kotlinx.serialization.json.Json
import org.junit.Assume.assumeTrue
import org.junit.Test

/**
 * Personal experiment, not a regression test: replays the overall trend banner day by day over the
 * real training history in the debug backup and writes what it said to `build/banner_replay.txt`.
 * Use it to tune the ladder thresholds against real history. It only runs when the environment
 * variable BANNER_REPLAY is set, so a normal test run skips it.
 */
class BannerReplayTest {
    init {
        useEnglishText()
    }

    private val zone = ZoneId.of("Europe/Rome")

    private data class Day(val date: LocalDate, val title: String, val median: Float?, val lifts: Int)

    @Test
    fun replayTheBannerOverTheBackup() {
        assumeTrue(System.getenv("BANNER_REPLAY") != null)
        val file = File("src/debug/assets/ferrea_backup.json")
        assumeTrue(file.exists())

        val json = Json { ignoreUnknownKeys = true }
        val dto = json.decodeFromString(BackupExportDto.serializer(), file.readText())
        val sets = dto.sets.mapIndexed { i, s ->
            ExerciseSet(
                id = i.toLong() + 1,
                exerciseId = s.exerciseId,
                reps = s.reps,
                weight = s.weight.toFloat(),
                note = s.note,
                timestamp = s.timestamp,
                isWarmup = s.isWarmup,
                durationSeconds = s.durationSeconds
            )
        }.filter { !it.isWarmup }.sortedBy { it.timestamp }

        val first = Instant.ofEpochMilli(sets.first().timestamp).atZone(zone).toLocalDate()
        val last = Instant.ofEpochMilli(sets.last().timestamp).atZone(zone).toLocalDate()
        val names = dto.exercises.associate { it.id to it.name }
        val formula = OneRepMaxFormula.EPLEY
        val targetReps = dto.exercises.associate { it.id to it.preferredTargetReps }

        val days = mutableListOf<Day>()
        var date = first
        while (!date.isAfter(last.plusDays(1))) {
            val now = date.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli() - 1
            val b = TrendEngine.analyze(sets.filter { it.timestamp <= now }, formula, now, zone, targetReps)
            days += Day(date, adaptationBannerTitle(b.activeExercises, b.statusStep), b.medianWeeklyChange, b.liftsCounted)
            date = date.plusDays(1)
        }

        fun pct(f: Float?) = f?.let { String.format(Locale.US, "%+.2f%%", it * 100) } ?: "-"

        val out = StringBuilder()
        out.appendLine("History: $first to $last, ${sets.size} working sets, ${dto.exercises.size} exercises")
        out.appendLine()
        out.appendLine("== Banner as a run of days ==")
        var start = 0
        for (i in 1..days.size) {
            if (i == days.size || days[i].title != days[start].title) {
                val run = days.subList(start, i)
                val medians = run.mapNotNull { it.median }
                val range = if (medians.isEmpty()) "" else "  median ${pct(medians.min())} to ${pct(medians.max())}"
                out.appendLine("${run.first().date} to ${run.last().date}  (${run.size}d)  ${run.first().title}$range")
                start = i
            }
        }
        out.appendLine("Banner changes: ${days.zipWithNext().count { (a, b) -> a.title != b.title }} in ${days.size} days")

        out.appendLine()
        out.appendLine("== Every Sunday ==")
        out.appendLine("date        banner            /week   lifts")
        days.filter { it.date.dayOfWeek == DayOfWeek.SUNDAY }.forEach {
            out.appendLine(String.format(Locale.US, "%s  %-16s %8s %5d", it.date, it.title, pct(it.median), it.lifts))
        }

        val nowEnd = last.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli() - 1
        val latest = TrendEngine.analyze(sets, formula, nowEnd, zone, targetReps)
        out.appendLine()
        out.appendLine("== Latest day, lift by lift (rate per week, weight = sessions up to cap) ==")
        latest.lifts.sortedByDescending { it.cappedWeeklyChange ?: -9f }.forEach { l ->
            out.appendLine(
                String.format(
                    Locale.US, "%-40s %2d sess  %6.1f -> %6.1f  w%d  %s",
                    names[l.exerciseId] ?: l.exerciseId, l.points.size, l.points.first().oneRepMaxKg,
                    l.points.last().oneRepMaxKg, l.weight,
                    l.cappedWeeklyChange?.let { pct(it) + if (it != l.weeklyChange) " (capped)" else "" } ?: "left out: ${l.skipped}"
                )
            )
        }

        File("build/banner_replay.txt").writeText(out.toString())
    }
}
