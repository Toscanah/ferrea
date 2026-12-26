package com.ferrea.domain.stats

import com.ferrea.domain.model.ExerciseSet
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.ZonedDateTime

class TrainingDaysTest {

    private val zone = ZoneOffset.UTC
    private fun at(day: Int, hour: Int, minute: Int = 0) =
        ZonedDateTime.of(2026, 11, day, hour, minute, 0, 0, zone).toInstant().toEpochMilli()

    private var id = 1L
    private fun set(ex: String, reps: Int, time: Long, warmup: Boolean = false) =
        ExerciseSet(id = id++, exerciseId = ex, reps = reps, weight = 50f, note = "", timestamp = time, isWarmup = warmup)

    // A fake judge: a session "clears" when its last set has 10 or more reps.
    private val judge: (String, List<ExerciseSet>, Long) -> Boolean = { _, upTo, _ -> upTo.maxBy { it.timestamp }.reps >= 10 }

    @Test
    fun countsExercisesAndClearedTargetsPerDay() {
        val sets = listOf(
            set("a", 8, at(2, 18)),                 // trained, not cleared
            set("a", 10, at(4, 18)),                // cleared
            set("b", 6, at(4, 18, 30)),             // same day, other exercise, not cleared
            set("c", 6, at(4, 18, 45)),             // same day, not cleared
            set("a", 12, at(6, 18), warmup = true), // warm-up only: not a training day
        )
        val days = trainingDays(sets, zone, judge)
        assertEquals(
            mapOf(LocalDate.of(2026, 11, 2) to TrainingDay(1, 0), LocalDate.of(2026, 11, 4) to TrainingDay(3, 1)),
            days
        )
    }

    @Test
    fun levels_followTheShareOfClearedExercises() {
        assertEquals(TrainingDayLevel.TRAINED, TrainingDay(exercises = 5, cleared = 0).level)
        assertEquals(TrainingDayLevel.SOME_CLEARED, TrainingDay(exercises = 5, cleared = 2).level)
        assertEquals(TrainingDayLevel.MOST_CLEARED, TrainingDay(exercises = 5, cleared = 3).level)
        assertEquals(TrainingDayLevel.MOST_CLEARED, TrainingDay(exercises = 4, cleared = 2).level) // exactly half
        assertEquals(TrainingDayLevel.MOST_CLEARED, TrainingDay(exercises = 1, cleared = 1).level)
    }

    @Test
    fun sessionAcrossMidnightBelongsToItsStartDay() {
        val sets = listOf(set("a", 8, at(9, 23, 30)), set("a", 10, at(10, 0, 30)))
        val days = trainingDays(sets, zone, judge)
        assertEquals(mapOf(LocalDate.of(2026, 11, 9) to TrainingDay(1, 1)), days)
    }

    @Test
    fun judgeSeesOnlySetsUpToTheSession() {
        val seen = mutableListOf<Int>()
        val sets = listOf(set("a", 8, at(2, 18)), set("a", 9, at(4, 18)), set("a", 10, at(6, 18)))
        trainingDays(sets, zone) { _, upTo, _ -> seen += upTo.size; false }
        assertEquals(listOf(3, 2, 1), seen) // newest session first, each with its own history
    }
}
