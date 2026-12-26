package com.ferrea.domain.stats

import com.ferrea.data.local.datastore.AppSettings
import com.ferrea.domain.TimeUnits
import com.ferrea.domain.model.ExerciseSet
import com.ferrea.domain.model.StepScale
import com.ferrea.domain.model.progression.ProgressionCategory
import com.ferrea.domain.progression.EngineDefaults
import com.ferrea.domain.progression.WorkoutEngine
import java.time.LocalDate
import java.time.ZoneId
import java.util.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The consistency grid judges each session with only the sets around it for weight exercises. That is
 * an optimisation, so it must give exactly the same verdicts as judging with the whole history before
 * the session. These tests build awkward histories (deload weeks, long breaks, two sessions in a day)
 * and compare every single verdict.
 */
class TrainingDaysWindowTest {

    private val zone = ZoneId.of("Europe/Rome")
    private val settings = AppSettings()
    private val targets = mapOf("a" to 8, "b" to 10, "c" to 12, "d" to 15, "e" to 6)

    private fun history(seed: Long): List<ExerciseSet> {
        val rnd = Random(seed)
        val sets = ArrayList<ExerciseSet>()
        var id = 1L
        val start = LocalDate.of(2023, 1, 2)
        for (offset in 0 until 3 * 365) {
            val date = start.plusDays(offset.toLong())
            // A 60-day break in the second year; otherwise four days a week with a few skipped.
            if (offset in 400..460) continue
            if (date.dayOfWeek.value !in listOf(1, 2, 4, 5) || rnd.nextDouble() < 0.1) continue
            val deload = (offset / 7) % 8 == 7
            val sessionsToday = if (rnd.nextDouble() < 0.08) 2 else 1
            repeat(sessionsToday) { part ->
                val t0 = date.atTime(if (part == 0) 9 else 19, 0).atZone(zone).toInstant().toEpochMilli()
                targets.forEach { (ex, target) ->
                    if (rnd.nextDouble() < 0.35) return@forEach
                    val base = 40f + ex[0].code % 10 * 10f
                    val level = base * (1f + 0.25f * (offset / (3f * 365f)))
                    val weight = Math.round(level * (if (deload) 0.6f else 1f) / 2.5f) * 2.5f
                    repeat(3) { s ->
                        val reps = (target + rnd.nextInt(4) - 2).coerceAtLeast(3)
                        sets += ExerciseSet(id++, ex, reps, weight, "", t0 + s * 150_000L + ex[0].code * 600_000L)
                    }
                }
            }
        }
        return sets
    }

    private fun verdicts(sets: List<ExerciseSet>, windowed: Boolean): Pair<Map<LocalDate, TrainingDay>, Map<String, ProgressionCategory>> {
        val seen = LinkedHashMap<String, ProgressionCategory>()
        val days = trainingDays(sets, zone, windowed = { windowed }) { exerciseId, upTo, time ->
            val category = WorkoutEngine.calculateProgressionOfExercise(
                upTo, targets.getValue(exerciseId), StepScale.uniform(2.5f), time, settings = settings
            ).category
            seen["$exerciseId@$time"] = category
            category == ProgressionCategory.GOAL_REACHED
        }
        return days to seen
    }

    @Test
    fun windowedJudgementsMatchTheFullHistoryOnAwkwardHistories() {
        for (seed in listOf(1L, 2L, 3L)) {
            val sets = history(seed)
            val (fullDays, fullSeen) = verdicts(sets, windowed = false)
            val (windowDays, windowSeen) = verdicts(sets, windowed = true)
            assertTrue("history $seed should have many judgements", fullSeen.size > 500)
            assertEquals("verdict for every session, history $seed", fullSeen, windowSeen)
            assertEquals("grid days, history $seed", fullDays, windowDays)
        }
    }

    @Test
    fun theContextStopsJustBeyondTheLighterSessionWindow() {
        val day = TimeUnits.DAY_MS
        val now = 100 * day
        fun session(daysAgo: Long) = listOf(
            ExerciseSet(daysAgo, "a", 8, 50f, "", now - daysAgo * day)
        )
        // Newest first: sessions 1, 3, 5, 10, 13, 15, 20, 40 and 60 days before the evaluation.
        val sessions = listOf(1L, 3L, 5L, 10L, 13L, 15L, 20L, 40L, 60L).map(::session)
        val context = contextSets(sessions, 0, now)
        // 15 days is the first one beyond the 14-day window; nothing older is needed.
        assertEquals(listOf(1L, 3L, 5L, 10L, 13L, 15L), context.map { it.id })
        assertEquals(14 * day, EngineDefaults.LIGHTER_SESSION_WINDOW_MS)
    }

    @Test
    fun aJudgementKeepsAtLeastThreeSessionsEvenWhenTheyAreOld() {
        val day = TimeUnits.DAY_MS
        val now = 500 * day
        val sessions = listOf(200L, 210L, 220L, 230L).map {
            listOf(ExerciseSet(it, "a", 8, 50f, "", now - it * day))
        }
        assertEquals(3, contextSets(sessions, 0, now).size)
    }
}
