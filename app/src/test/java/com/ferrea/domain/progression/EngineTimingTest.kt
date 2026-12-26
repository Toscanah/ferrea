package com.ferrea.domain.progression

import com.ferrea.domain.model.ExerciseSet
import com.ferrea.domain.model.backup.BackupExportDto
import com.ferrea.domain.search.ExerciseSearch
import java.io.File
import java.time.Instant
import java.time.ZoneId
import kotlinx.serialization.json.Json
import org.junit.Assume.assumeTrue
import org.junit.Test

/**
 * Personal curiosity, not a regression test: times the engines over the real history in the debug
 * backup and writes the numbers to `build/engine_timing.txt`. Runs only when BANNER_REPLAY is set.
 * These are laptop JVM timings, a rough order of magnitude for a phone, not phone measurements.
 */
class EngineTimingTest {

    private val json = Json { ignoreUnknownKeys = true }

    private val zone = ZoneId.of("Europe/Rome")

    private fun micros(block: () -> Unit, runs: Int): Pair<Double, Double> {
        val t = LongArray(runs)
        repeat(runs) { i ->
            val s = System.nanoTime(); block(); t[i] = System.nanoTime() - s
        }
        t.sort()
        return t[runs / 2] / 1000.0 to t.average() / 1000.0
    }

    @Test
    fun timeTheEngines() {
        assumeTrue(System.getenv("BANNER_REPLAY") != null)
        val file = File("src/debug/assets/ferrea_backup.json")
        assumeTrue(file.exists())

        val t0 = System.nanoTime()
        val dto = json.decodeFromString(BackupExportDto.serializer(), file.readText())
        val parseMs = (System.nanoTime() - t0) / 1e6
        val sets = dto.sets.mapIndexed { i, s ->
            ExerciseSet(
                id = i + 1L, exerciseId = s.exerciseId, reps = s.reps, weight = s.weight.toFloat(), note = s.note,
                timestamp = s.timestamp, isWarmup = s.isWarmup, durationSeconds = s.durationSeconds
            )
        }.filter { !it.isWarmup }.sortedBy { it.timestamp }
        val targets = dto.exercises.associate { it.id to it.preferredTargetReps }
        val last = Instant.ofEpochMilli(sets.last().timestamp).atZone(zone).toLocalDate()
        val now = last.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli() - 1
        val f = OneRepMaxFormula.EPLEY
        val out = StringBuilder()
        out.appendLine("sets=${sets.size} exercises=${dto.exercises.size} backupJsonBytes=${file.length()} parseAndDecodeMs=${"%.1f".format(parseMs)}")

        val cold = System.nanoTime().let { s -> TrendEngine.analyze(sets, f, now, zone, targets); (System.nanoTime() - s) / 1000.0 }
        out.appendLine("TrendEngine first call (cold JIT): ${"%.0f".format(cold)} us")
        val b = TrendEngine.analyze(sets, f, now, zone, targets)
        val pairs = b.lifts.sumOf { l -> val n = l.points.size; n * (n - 1) / 2 }
        out.appendLine("usedSets=${b.usedSetCount} lifts=${b.lifts.size} counted=${b.liftsCounted} sessions=${b.lifts.sumOf { it.points.size }} pairSlopes=$pairs")

        repeat(300) { TrendEngine.analyze(sets, f, now, zone, targets) }
        val (tm, ta) = micros({ TrendEngine.analyze(sets, f, now, zone, targets) }, 500)
        out.appendLine("TrendEngine warm: median ${"%.0f".format(tm)} us, mean ${"%.0f".format(ta)} us")

        val desc = sets.sortedByDescending { it.timestamp }
        val (gm, _) = micros({ desc.groupIntoSessions(EngineDefaults.SESSION_THRESHOLD_MS) }, 500)
        out.appendLine("groupIntoSessions over all ${sets.size} sets: median ${"%.0f".format(gm)} us")

        val rs = System.nanoTime()
        var d = Instant.ofEpochMilli(sets.first().timestamp).atZone(zone).toLocalDate()
        var days = 0
        while (!d.isAfter(last)) {
            val n = d.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli() - 1
            val known = sets.filter { it.timestamp <= n }
            TrendEngine.analyze(known, f, n, zone, targets)
            days++; d = d.plusDays(1)
        }
        out.appendLine("Replay: $days banners over the whole history in ${"%.0f".format((System.nanoTime() - rs) / 1e6)} ms")

        val names = dto.exercises.map { it.name }
        for (q in listOf("bnch prss", "romainan dedlift", "leg ")) {
            val (sm, _) = micros({ names.count { ExerciseSearch.matches(it, q) } }, 2000)
            out.appendLine("ExerciseSearch '$q' over ${names.size} names: median ${"%.1f".format(sm)} us")
        }
        File("build/engine_timing.txt").writeText(out.toString())
    }
}
