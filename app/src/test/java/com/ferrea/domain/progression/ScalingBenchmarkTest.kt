package com.ferrea.domain.progression

import com.ferrea.data.local.datastore.AppSettings
import com.ferrea.domain.model.Category
import com.ferrea.domain.model.Equipment
import com.ferrea.domain.model.Exercise
import com.ferrea.domain.model.ExerciseSet
import com.ferrea.domain.model.backup.BackupExerciseDto
import com.ferrea.domain.model.backup.BackupExportDto
import com.ferrea.domain.model.backup.BackupSetDto
import com.ferrea.domain.model.progression.ProgressionCategory
import com.ferrea.domain.model.stepScaleFor
import com.ferrea.domain.stats.StatsSummaryBuilder
import com.ferrea.domain.stats.trainingDays
import com.ferrea.domain.units.UnitSystem
import com.ferrea.domain.units.fromKg
import java.io.File
import java.time.LocalDate
import java.time.ZoneId
import java.util.Locale
import java.util.Random
import kotlin.math.exp
import kotlinx.serialization.json.Json
import org.junit.Assume.assumeTrue
import org.junit.Test

/**
 * Personal curiosity, not a regression test: how the heavier calculations grow when the history gets
 * much longer. Builds synthetic training histories (4 days a week, about 6 exercises a day, 3 working
 * sets each, slow progression), times the banner, the consistency-grid judgement, the stats export and
 * the JSON backup, and writes `build/scaling_benchmark.txt`. Runs only when BANNER_REPLAY is set.
 * Laptop JVM timings: the shape of the growth is real, the absolute numbers are not phone numbers.
 */
class ScalingBenchmarkTest {

    private val zone = ZoneId.of("Europe/Rome")
    private val settings = AppSettings()

    private val exercises = (0 until 25).map {
        Exercise(
            id = "e$it", name = "Exercise $it", category = Category.OTHER, equipment = Equipment.BARBELL,
            preferredTargetReps = listOf(8, 10, 12, 15)[it % 4]
        )
    }

    private fun generate(years: Double, end: LocalDate): List<ExerciseSet> {
        val rnd = Random(42)
        val days = (years * 365).toInt()
        val sets = ArrayList<ExerciseSet>()
        var id = 1L
        var trainingDay = 0
        for (offset in days downTo 0) {
            val date = end.minusDays(offset.toLong())
            val dow = date.dayOfWeek.value
            if (dow != 1 && dow != 2 && dow != 4 && dow != 5) continue
            if (rnd.nextDouble() < 0.08) continue
            val progress = 1.0 - offset / 365.0 / 2.0
            val split = trainingDay % 4
            trainingDay++
            val start = date.atTime(18, 0).atZone(zone).toInstant().toEpochMilli()
            exercises.forEachIndexed { idx, ex ->
                if (idx % 4 != split) return@forEachIndexed
                val base = 20f + (idx * 7) % 120
                val level = base * (1f + 0.4f * (1f - exp(-(years - offset / 365.0).coerceAtLeast(0.0) / 2.0)).toFloat())
                val weight = Math.round(level / 2.5f) * 2.5f
                val t0 = start + idx * 8 * 60_000L
                if (rnd.nextBoolean()) {
                    sets += ExerciseSet(id++, ex.id, ex.preferredTargetReps, weight * 0.6f, "", t0 - 150_000L, isWarmup = true)
                }
                repeat(3) { s ->
                    val reps = (ex.preferredTargetReps + rnd.nextInt(4) - 2).coerceAtLeast(3)
                    sets += ExerciseSet(id++, ex.id, reps, weight, "", t0 + s * 150_000L)
                }
            }
            if (progress.isNaN()) return emptyList()
        }
        return sets
    }

    private fun progression(ex: Exercise, upTo: List<ExerciseSet>, time: Long) =
        WorkoutEngine.calculateProgressionOfExercise(
            upTo.filter { !it.isWarmup }.map { it.copy(weight = UnitSystem.METRIC.fromKg(it.weight)) },
            ex.preferredTargetReps, ex.stepScaleFor(UnitSystem.METRIC), time, settings = settings
        )

    private fun medianMs(runs: Int, block: () -> Unit): Double {
        val t = DoubleArray(runs)
        repeat(runs) { i -> val s = System.nanoTime(); block(); t[i] = (System.nanoTime() - s) / 1e6 }
        t.sort()
        return t[runs / 2]
    }

    @Test
    fun scaleTheHistory() {
        assumeTrue(System.getenv("BANNER_REPLAY") != null)
        val end = LocalDate.of(2026, 11, 22)
        val now = end.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli() - 1
        val byId = exercises.associateBy { it.id }
        val json = Json { ignoreUnknownKeys = true }
        val out = StringBuilder()
        out.appendLine("years | working sets | banner ms | grid ms (per logged set) | stats export ms | backup json: size, encode+decode ms")

        // Warm the JIT on a small history first, so the first rows are not dominated by cold code.
        generate(1.0, end).let { s ->
            TrendEngine.analyze(s, OneRepMaxFormula.EPLEY, now, zone)
            trainingDays(s, zone, windowed = { true }) { id, up, t -> progression(byId.getValue(id), up, t).category == ProgressionCategory.GOAL_REACHED }
        }

        for (years in listOf(0.6, 2.0, 5.0, 10.0, 20.0)) {
            val all = generate(years, end)
            val working = all.filter { !it.isWarmup }
            val runs = if (years <= 2.0) 5 else if (years <= 5.0) 3 else 1
            val banner = medianMs(runs) {
                TrendEngine.analyze(working, OneRepMaxFormula.EPLEY, now, zone)
            }
            val grid = medianMs(runs) {
                trainingDays(all, zone, windowed = { true }) { id, up, t -> progression(byId.getValue(id), up, t).category == ProgressionCategory.GOAL_REACHED }
            }
            if (years <= 2.0) {
                val full = trainingDays(all, zone) { id, up, t -> progression(byId.getValue(id), up, t).category == ProgressionCategory.GOAL_REACHED }
                val windowed = trainingDays(all, zone, windowed = { true }) { id, up, t -> progression(byId.getValue(id), up, t).category == ProgressionCategory.GOAL_REACHED }
                out.appendLine("   (identical to the full-history grid: ${full == windowed})")
            }
            val export = medianMs(runs) {
                StatsSummaryBuilder.build(
                    exercises, all, UnitSystem.METRIC, { ex -> progression(ex, all.filter { it.exerciseId == ex.id }, now) },
                    4, OneRepMaxFormula.EPLEY, now, zone
                )
            }
            val dto = BackupExportDto(
                exercises = exercises.map { BackupExerciseDto(id = it.id, name = it.name) },
                sets = all.map { BackupSetDto(it.exerciseId, it.reps, it.weight.toDouble(), it.note, it.timestamp, isWarmup = it.isWarmup) }
            )
            var bytes = 0
            val backup = medianMs(runs) {
                val text = json.encodeToString(BackupExportDto.serializer(), dto)
                bytes = text.length
                json.decodeFromString(BackupExportDto.serializer(), text)
            }
            out.appendLine(
                String.format(
                    Locale.US, "%5.1f | %6d | %8.1f | %9.1f | %9.1f | %6.1f MB, %7.1f ms",
                    years, working.size, banner, grid, export, bytes / 1e6, backup
                )
            )
            File("build/scaling_benchmark.txt").writeText(out.toString())
        }
    }
}
