package com.ferrea.feature.history

import com.ferrea.useEnglishText
import com.ferrea.data.local.datastore.AppSettings
import com.ferrea.domain.progression.WorkoutEngine
import com.ferrea.domain.units.UnitSystem
import com.ferrea.domain.model.Category
import com.ferrea.domain.model.Equipment
import com.ferrea.domain.model.Exercise
import com.ferrea.domain.model.ExerciseSet
import com.ferrea.domain.model.progression.ProgressionCategory
import com.ferrea.domain.model.progression.ProgressionState
import com.ferrea.domain.model.progression.ProgressionSuggestion
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDateTime
import java.time.ZoneId

class HistoryDayBuilderTest {
    init {
        useEnglishText()
    }

    private val zone = ZoneId.of("UTC")

    private val dummyProgression = ProgressionState(
        category = ProgressionCategory.OTHER,
        latestWeight = 0f,
        latestReps = 0,
        latest1RM = 0f,
        previousWeight = 0f,
        previousReps = 0,
        previous1RM = 0f,
        nextWeight = 0f,
        progressionSuggestion = ProgressionSuggestion.StartTracking(10),
        daysCount = 0,
        bestWeight = 0f,
        bestReps = 0
    )

    private fun toMillis(year: Int, month: Int, day: Int, hour: Int = 0, minute: Int = 0): Long {
        return LocalDateTime.of(year, month, day, hour, minute)
            .atZone(zone)
            .toInstant()
            .toEpochMilli()
    }

    private fun createExercise(id: String, name: String): Exercise {
        return Exercise(
            id = id,
            name = name,
            category = Category.CHEST,
            equipment = Equipment.BARBELL,
            preferredTargetReps = 10,
            weightStepKg = 2.5f,
            weightStepLb = 5f
        )
    }

    private fun createSet(id: Long, exerciseId: String, weight: Float, reps: Int, timestamp: Long): ExerciseSet {
        return ExerciseSet(
            id = id,
            exerciseId = exerciseId,
            reps = reps,
            weight = weight,
            note = "",
            timestamp = timestamp
        )
    }

    @Test
    fun testTwoSessionsOnOneDay() {
        val dayMillis = toMillis(2025, 1, 15, 0, 0)
        val set1 = createSet(1, "ex1", 100f, 10, toMillis(2025, 1, 15, 8, 0))
        val set2 = createSet(2, "ex1", 100f, 10, toMillis(2025, 1, 15, 8, 30))
        // Gap > 4h
        val set3 = createSet(3, "ex2", 80f, 8, toMillis(2025, 1, 15, 18, 0))
        val set4 = createSet(4, "ex2", 80f, 8, toMillis(2025, 1, 15, 18, 30))

        val allSets = listOf(set1, set2, set3, set4)
        val exercises = mapOf(
            "ex1" to createExercise("ex1", "Bench Press"),
            "ex2" to createExercise("ex2", "Squat")
        )

        val sessions = buildHistoryDay(
            allSets = allSets,
            exercisesById = exercises,
            selectedDayMillis = dayMillis,
            zone = zone,
            progressionFor = { _, _, _ -> dummyProgression }
        )

        assertEquals(2, sessions.size)
        // Sessions chronologically ordered (8:00 session first, 18:00 session second)
        assertEquals(toMillis(2025, 1, 15, 8, 0), sessions[0].startMillis)
        assertEquals(toMillis(2025, 1, 15, 8, 30), sessions[0].endMillis)
        assertEquals(toMillis(2025, 1, 15, 18, 0), sessions[1].startMillis)
        assertEquals(toMillis(2025, 1, 15, 18, 30), sessions[1].endMillis)

        assertEquals("Bench Press", sessions[0].exercises[0].name)
        assertEquals("Squat", sessions[1].exercises[0].name)
    }

    @Test
    fun testFourHourBoundary() {
        val dayMillis = toMillis(2025, 1, 15, 0, 0)

        // Set 1 and Set 2 separated by 3h 59m -> Same session
        val set1 = createSet(1, "ex1", 50f, 10, toMillis(2025, 1, 15, 10, 0))
        val set2 = createSet(2, "ex1", 50f, 10, toMillis(2025, 1, 15, 13, 59))

        // Set 3 separated by exactly 4h from set2 -> New session
        val set3 = createSet(3, "ex1", 50f, 10, toMillis(2025, 1, 15, 17, 59))

        val sessions = buildHistoryDay(
            allSets = listOf(set1, set2, set3),
            exercisesById = emptyMap(),
            selectedDayMillis = dayMillis,
            zone = zone,
            progressionFor = { _, _, _ -> dummyProgression }
        )

        assertEquals(2, sessions.size)
        assertEquals(2, sessions[0].exercises[0].sets.size)
        assertEquals(1, sessions[1].exercises[0].sets.size)
    }

    @Test
    fun testSessionCrossingMidnight() {
        val day1Millis = toMillis(2025, 1, 15, 0, 0)
        val day2Millis = toMillis(2025, 1, 16, 0, 0)

        // Starts at 23:30 on Day 1, finishes at 00:30 on Day 2 (< 4h gap)
        val set1 = createSet(1, "ex1", 60f, 10, toMillis(2025, 1, 15, 23, 30))
        val set2 = createSet(2, "ex1", 60f, 10, toMillis(2025, 1, 16, 0, 30))

        val allSets = listOf(set1, set2)

        // Belongs to Day 1
        val day1Sessions = buildHistoryDay(
            allSets = allSets,
            exercisesById = emptyMap(),
            selectedDayMillis = day1Millis,
            zone = zone,
            progressionFor = { _, _, _ -> dummyProgression }
        )
        assertEquals(1, day1Sessions.size)
        assertEquals(2, day1Sessions[0].exercises[0].sets.size)

        // Does NOT appear on Day 2
        val day2Sessions = buildHistoryDay(
            allSets = allSets,
            exercisesById = emptyMap(),
            selectedDayMillis = day2Millis,
            zone = zone,
            progressionFor = { _, _, _ -> dummyProgression }
        )
        assertTrue(day2Sessions.isEmpty())
    }

    @Test
    fun testUnsortedInputDoesNotBreakSessionGrouping() {
        val dayMillis = toMillis(2025, 1, 15, 0, 0)

        val set1 = createSet(1, "ex1", 50f, 10, toMillis(2025, 1, 15, 10, 0))
        val set2 = createSet(2, "ex1", 50f, 10, toMillis(2025, 1, 15, 10, 15))
        val set3 = createSet(3, "ex1", 50f, 10, toMillis(2025, 1, 15, 16, 0)) // 5h45m later -> 2nd session

        // Pass sets in random/wrong sort order
        val scrambledSets = listOf(set2, set3, set1)

        val sessions = buildHistoryDay(
            allSets = scrambledSets,
            exercisesById = emptyMap(),
            selectedDayMillis = dayMillis,
            zone = zone,
            progressionFor = { _, _, _ -> dummyProgression }
        )

        assertEquals(2, sessions.size)
        assertEquals(2, sessions[0].exercises[0].sets.size)
        assertEquals(1, sessions[1].exercises[0].sets.size)
    }

    @Test
    fun testStatusesViaFakeProgressionFor() {
        val dayMillis = toMillis(2025, 1, 15, 0, 0)
        val set1 = createSet(1, "ex1", 100f, 10, toMillis(2025, 1, 15, 10, 0))
        val set2 = createSet(2, "ex2", 50f, 10, toMillis(2025, 1, 15, 10, 10))
        val set3 = createSet(3, "ex3", 30f, 10, toMillis(2025, 1, 15, 10, 20))

        val exercises = mapOf(
            "ex1" to createExercise("ex1", "Bench"),
            "ex2" to createExercise("ex2", "Fly"),
            "ex3" to createExercise("ex3", "Dip")
        )

        val sessions = buildHistoryDay(
            allSets = listOf(set1, set2, set3),
            exercisesById = exercises,
            selectedDayMillis = dayMillis,
            zone = zone,
            progressionFor = { exerciseId, _, _ ->
                when (exerciseId) {
                    "ex1" -> dummyProgression.copy(category = ProgressionCategory.GOAL_REACHED)
                    "ex2" -> dummyProgression.copy(category = ProgressionCategory.BUILD_VOLUME)
                    else -> dummyProgression.copy(category = ProgressionCategory.OTHER)
                }
            }
        )

        assertEquals(1, sessions.size)
        val session = sessions[0]
        assertEquals(3, session.exercises.size)

        val ex1 = session.exercises.first { it.exerciseId == "ex1" }
        val ex2 = session.exercises.first { it.exerciseId == "ex2" }
        val ex3 = session.exercises.first { it.exerciseId == "ex3" }

        assertEquals(ExerciseStatus.TARGET_CLEARED, ex1.status)
        assertEquals(ExerciseStatus.SAME_TARGET, ex2.status)
        assertEquals(ExerciseStatus.NONE, ex3.status)

        val summary = session.summary
        assertEquals(1, summary.targetsCleared)
        assertEquals(1, summary.volumeBuilt)
        assertEquals(3, summary.exerciseCount)
    }

    @Test
    fun testStatusIsJudgedAtSessionTimeWithRealEngine() {
        val exercises = mapOf(
            "cleared" to createExercise("cleared", "Cleared"),
            "missed" to createExercise("missed", "Missed")
        )
        val lastWeek = toMillis(2026, 10, 29, 17)
        val today = toMillis(2026, 11, 5, 17)
        val sets = listOf(
            createSet(1, "cleared", 75f, 8, lastWeek),
            createSet(2, "missed", 75f, 10, lastWeek + 60_000L),
            createSet(3, "cleared", 75f, 10, today),
            createSet(4, "missed", 80f, 7, today + 60_000L)
        )

        val sessions = buildHistoryDay(
            allSets = sets,
            exercisesById = exercises,
            selectedDayMillis = today,
            zone = zone,
            progressionFor = { _, evaluationSets, evaluationTime ->
                WorkoutEngine.calculateProgressionOfExercise(
                    evaluationSets,
                    10,
                    2.5f,
                    evaluationTime,
                    AppSettings()
                )
            }
        )

        val statuses = sessions.single().exercises.associate { it.exerciseId to it.status }
        assertEquals(ExerciseStatus.TARGET_CLEARED, statuses["cleared"])
        assertEquals(ExerciseStatus.SAME_TARGET, statuses["missed"])
    }

    @Test
    fun testExerciseNameFallback() {
        val dayMillis = toMillis(2025, 1, 15, 0, 0)
        val set = createSet(1, "unknown_id", 50f, 10, toMillis(2025, 1, 15, 10, 0))

        val sessions = buildHistoryDay(
            allSets = listOf(set),
            exercisesById = emptyMap(),
            selectedDayMillis = dayMillis,
            zone = zone,
            progressionFor = { _, _, _ -> dummyProgression }
        )

        assertEquals(1, sessions.size)
        assertEquals("Unknown exercise", sessions[0].exercises[0].name)
    }

    @Test
    fun testFormatSetAndDescribeSet() {
        val metricUnit = UnitSystem.METRIC
        val imperialUnit = UnitSystem.IMPERIAL

        val weightedSet = createSet(1, "ex1", 70f, 10, System.currentTimeMillis())
        val bodyweightSet = createSet(2, "ex1", 0f, 12, System.currentTimeMillis())
        val warmupSet = createSet(3, "ex1", 70f, 10, System.currentTimeMillis()).copy(isWarmup = true)

        assertEquals("70kg × 10", formatSet(weightedSet, metricUnit))
        assertEquals("12 reps", formatSet(bodyweightSet, metricUnit))

        assertEquals("Set 2, 70 kilograms, 10 reps", describeSet(weightedSet, metricUnit, 2))
        assertEquals("Set 1, 12 reps", describeSet(bodyweightSet, metricUnit, 1))
        assertEquals("Set 3, warm-up, 70 kilograms, 10 reps", describeSet(warmupSet, metricUnit, 3))

        assertEquals("Set 2, 154.32 pounds, 10 reps", describeSet(weightedSet, imperialUnit, 2))
    }
}
