package com.ferrea.domain.stats

import com.ferrea.domain.model.Category
import com.ferrea.domain.model.Equipment
import com.ferrea.domain.model.Exercise
import com.ferrea.domain.model.ExerciseSet
import com.ferrea.domain.model.progression.ProgressionCategory
import com.ferrea.domain.model.progression.ProgressionState
import com.ferrea.domain.model.progression.ProgressionSuggestion
import com.ferrea.domain.progression.OneRepMaxFormula
import com.ferrea.domain.progression.WorkoutMathEngine
import com.ferrea.domain.units.UnitSystem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.ZonedDateTime
import kotlin.math.roundToInt

class StatsSummaryBuilderTest {

    private val zone = ZoneOffset.UTC
    // Tuesday 10 November 2026, noon UTC.
    private val now = ZonedDateTime.of(2026, 11, 10, 12, 0, 0, 0, zone).toInstant().toEpochMilli()
    private val day = 24 * 60 * 60 * 1000L

    private val squat = Exercise("squat", "Barbell Squat", Category.LEGS, Equipment.BARBELL, preferredTargetReps = 8)
    private val curl = Exercise("curl", "Dumbbell Curl", Category.ARMS, Equipment.DUMBBELL, preferredTargetReps = 10)
    private val oldPress = Exercise("press", "Old Press", Category.CHEST, Equipment.MACHINE, preferredTargetReps = 10, isArchived = true)

    private var nextId = 1L
    private fun set(exercise: Exercise, weight: Float, reps: Int, at: Long, warmup: Boolean = false) =
        ExerciseSet(id = nextId++, exerciseId = exercise.id, reps = reps, weight = weight, note = "", timestamp = at, isWarmup = warmup)

    private val sets = listOf(
        set(squat, 100f, 8, now - 91 * day),
        set(squat, 105f, 8, now - 35 * day),
        set(squat, 60f, 10, now - 2 * day - 600_000, warmup = true),
        set(squat, 110f, 6, now - 2 * day),
        set(squat, 110f, 5, now - 2 * day + 300_000),
        set(curl, 20f, 10, now - 1 * day),
        set(oldPress, 50f, 10, now - 1 * day + 600_000),
    )

    private fun state(category: ProgressionCategory, nextWeight: Float, stale: Int, daysSincePr: Int = 2) = ProgressionState(
        category = category,
        latestWeight = 0f, latestReps = 0, latest1RM = 0f,
        previousWeight = 0f, previousReps = 0, previous1RM = 0f,
        nextWeight = nextWeight,
        progressionSuggestion = ProgressionSuggestion.StartTracking(8),
        daysCount = 0, bestWeight = 0f, bestReps = 0,
        staleSessionsCount = stale,
        daysSinceLastPR = daysSincePr,
    )

    private fun build(unit: UnitSystem = UnitSystem.METRIC) = StatsSummaryBuilder.build(
        exercises = listOf(squat, curl, oldPress),
        sets = sets,
        unit = unit,
        progressionOf = { ex ->
            when (ex.id) {
                "squat" -> state(ProgressionCategory.BUILD_VOLUME, 110f, stale = 5)
                "curl" -> state(ProgressionCategory.READY_TO_OVERLOAD, 22f, stale = 0)
                else -> state(ProgressionCategory.BUILD_VOLUME, 50f, stale = 9)
            }
        },
        plateauThreshold = 4,
        formula = OneRepMaxFormula.EPLEY,
        now = now,
        zone = zone,
    )

    @Test
    fun lastSessionTopSet_isAWorkingSetNotAHeavySingle() {
        val session = listOf(
            set(squat, 80f, 8, now - 2 * day),
            set(squat, 80f, 6, now - 2 * day + 300_000),
            set(squat, 90f, 1, now - 2 * day + 600_000),
        )
        val summary = StatsSummaryBuilder.build(
            exercises = listOf(squat),
            sets = session,
            unit = UnitSystem.METRIC,
            progressionOf = { state(ProgressionCategory.BUILD_VOLUME, 82.5f, stale = 0) },
            plateauThreshold = 4,
            formula = OneRepMaxFormula.EPLEY,
            now = now,
            zone = zone,
        )
        val top = summary.exercises.single().lastSessionTopSet
        assertEquals(80f, top.weight, 0.001f)
        assertEquals(8, top.reps)
        // The single still counts as a record.
        assertEquals(90f, summary.exercises.single().allTimeBest.weight, 0.001f)
    }

    @Test
    fun overview_countsWorkingSetsOnly() {
        val o = build().overview
        // 800 + 840 + 660 + 550 + 200 + 500; the 60 x 10 warm-up is excluded.
        assertEquals(3550, o.lifetimeTonnage)
        assertEquals(4, o.daysTrained)
        assertEquals(4, o.totalSessions) // 91 days, 35 days, 2 days and 1 day ago
        assertEquals(LocalDate.of(2026, 8, 11), o.firstTrainingDate)
        assertEquals(LocalDate.of(2026, 11, 9), o.lastTrainingDate)
        assertEquals(0.5f, o.sessionsPerWeekLast4Weeks, 0.001f)   // 2 sessions / 4 weeks
        assertEquals(0.3f, o.sessionsPerWeekLast12Weeks, 0.001f)  // 3 sessions / 12 weeks, rounded
        assertEquals(1, o.exercisesAtNewTarget)
        assertEquals(1, o.exercisesAtSameTarget) // the archived exercise does not count
    }

    @Test
    fun exercise_trendsAndRecords() {
        val s = build().exercises.first { it.name == "Barbell Squat" }
        assertEquals("SAME_TARGET", s.status)
        assertEquals(110f, s.currentTargetWeight!!, 0.001f)
        assertEquals(8, s.currentTargetReps)
        assertEquals(SetSummary(110f, 6), s.lastSessionTopSet)
        assertEquals(3, s.totalSessions)
        assertEquals(1.3f, s.avgWorkingSetsPerSession, 0.001f) // 4 working sets / 3 sessions

        // Three sessions in 91 days: too few inside the 4 and 12 week windows for a trend line.
        assertNull(s.est1RmChangePct4Weeks)
        assertNull(s.est1RmChangePct12Weeks)

        // 100 x 8, then 105 x 8, then 110 x 6; 110 x 5 is not a record.
        assertEquals(listOf(SetSummary(100f, 8), SetSummary(105f, 8), SetSummary(110f, 6)), s.prHistory.map { it.set })
        assertEquals(SetSummary(110f, 6), s.allTimeBest)
        assertTrue(s.isPlateau)
    }

    private fun buildFor(exercise: Exercise, exerciseSets: List<ExerciseSet>) = StatsSummaryBuilder.build(
        exercises = listOf(exercise),
        sets = exerciseSets,
        unit = UnitSystem.METRIC,
        progressionOf = { state(ProgressionCategory.BUILD_VOLUME, 100f, stale = 0) },
        plateauThreshold = 4,
        formula = OneRepMaxFormula.EPLEY,
        now = now,
        zone = zone,
    ).exercises.single()

    /** Weekly sessions for ten weeks, 100 x 8 rising 2.5kg a session, the last one 2 days ago. */
    private fun weeklyRise() = (0 until 10).map { i ->
        set(squat, 100f + 2.5f * i, 8, now - 2 * day - (9 - i) * 7 * day)
    }

    @Test
    fun est1RmChange_followsTheTrendLineOverTheWindow() {
        val s = buildFor(squat, weeklyRise())
        // Last four weeks: five sessions, each one a 2.5kg step up. The line is close to the real gain.
        val real4 = WorkoutMathEngine.calculateOneRepMax(122.5f, 8, OneRepMaxFormula.EPLEY) /
            WorkoutMathEngine.calculateOneRepMax(112.5f, 8, OneRepMaxFormula.EPLEY) - 1f
        assertEquals(real4 * 100f, s.est1RmChangePct4Weeks!!, 1.0f)
        assertTrue(s.est1RmChangePct12Weeks!! > s.est1RmChangePct4Weeks)
    }

    @Test
    fun est1RmChange_ignoresOneOddSessionAndHeavySingles() {
        val clean = buildFor(squat, weeklyRise()).est1RmChangePct12Weeks!!
        // A heavy single and one light session do not tilt the line.
        val noisy = weeklyRise() + set(squat, 150f, 1, now - 2 * day + 600_000) +
            set(squat, 60f, 8, now - 3 * 7 * day - day)
        val withNoise = buildFor(squat, noisy).est1RmChangePct12Weeks!!
        assertEquals(clean, withNoise, clean * 0.15f)
    }

    @Test
    fun exercise_withoutOlderSessions_hasNoTrend() {
        val c = build().exercises.first { it.name == "Dumbbell Curl" }
        assertNull(c.est1RmChangePct4Weeks)
        assertNull(c.est1RmChangePct12Weeks)
        assertEquals("NEW_TARGET", c.status)
    }

    @Test
    fun weeklyTonnage_isMondayBasedWithCurrentWeekLast() {
        val weeks = build().weeklyTonnage
        assertEquals(12, weeks.size)
        assertEquals(LocalDate.of(2026, 11, 9), weeks.last().weekStart)
        assertEquals(700, weeks.last().tonnage)              // Monday: curl 200 + press 500
        assertEquals(1210, weeks[weeks.size - 2].tonnage)    // Sunday 8 Nov: squat 660 + 550
    }

    @Test
    fun categoriesAndStalledList() {
        val summary = build()
        assertEquals(0.5f, summary.setsPerCategoryPerWeek[Category.LEGS]!!, 0.001f) // 2 sets / 4 weeks
        assertEquals(0.3f, summary.setsPerCategoryPerWeek[Category.ARMS]!!, 0.001f) // 1 set / 4 weeks
        // Archived exercises stay in the export but never in the stalled list.
        assertEquals(listOf("Barbell Squat"), summary.stalledExercises)
        assertTrue(summary.exercises.any { it.archived })
    }

    @Test
    fun anExerciseNotLoggedForNinetyDaysIsExportedButNotCounted() {
        val old = listOf(set(squat, 100f, 8, now - 120 * day))
        val summary = StatsSummaryBuilder.build(
            exercises = listOf(squat),
            sets = old,
            unit = UnitSystem.METRIC,
            progressionOf = { state(ProgressionCategory.BUILD_VOLUME, 100f, stale = 9) },
            plateauThreshold = 4,
            formula = OneRepMaxFormula.EPLEY,
            now = now,
            zone = zone,
        )

        assertEquals(1, summary.exercises.size)
        assertEquals(0, summary.overview.exercisesAtSameTarget)
        assertEquals(emptyList<String>(), summary.stalledExercises)
    }

    private fun buildOne(exercise: Exercise, exSets: List<ExerciseSet>) = StatsSummaryBuilder.build(
        exercises = listOf(exercise),
        sets = exSets,
        unit = UnitSystem.METRIC,
        // The engine's own value must not leak into the export.
        progressionOf = { state(ProgressionCategory.BUILD_VOLUME, 0f, stale = 0, daysSincePr = 999) },
        plateauThreshold = 4,
        formula = OneRepMaxFormula.EPLEY,
        now = now,
        zone = zone,
    ).exercises.single()

    @Test
    fun record_tiedLater_keepsFirstDate() {
        val crunch = Exercise("crunch", "Cable Crunch", Category.CORE, Equipment.CABLE, preferredTargetReps = 10)
        // Newest first, as the database returns them.
        val s = buildOne(crunch, listOf(
            set(crunch, 75f, 9, now - 7 * day),
            set(crunch, 75f, 9, now - 11 * day),
            set(crunch, 70f, 10, now - 20 * day),
        ))
        assertEquals(SetSummary(75f, 9), s.allTimeBest)
        assertEquals(LocalDate.of(2026, 10, 30), s.allTimeBestDate)
        assertEquals(s.prHistory.last().date, s.allTimeBestDate)
        assertEquals(11, s.daysSinceLastPr)
    }

    @Test
    fun lighterSetWithHigherEst1Rm_isARecord() {
        val hip = Exercise("hip", "Barbell Hip Thrust", Category.LEGS, Equipment.BARBELL, preferredTargetReps = 10)
        val s = buildOne(hip, listOf(
            set(hip, 90f, 15, now - 10 * day), // lighter, but a higher est. 1RM: a record
            set(hip, 100f, 8, now - 123 * day),
        ))
        assertEquals(SetSummary(90f, 15), s.allTimeBest)
        assertEquals(10, s.daysSinceLastPr)
    }

    @Test
    fun heavierSetWithLowerEst1Rm_isARecord() {
        val press = Exercise("ipress", "Incline Machine Chest Press", Category.CHEST, Equipment.MACHINE, preferredTargetReps = 8)
        val s = buildOne(press, listOf(
            set(press, 125f, 7, now),            // heaviest ever, est. 1RM lower than 120 x 10
            set(press, 120f, 10, now - 14 * day),
        ))
        assertEquals(SetSummary(125f, 7), s.allTimeBest)
        assertEquals(0, s.daysSinceLastPr)
    }

    @Test
    fun repsOnly_tiedLater_keepsFirstDate() {
        val chair = Exercise(
            "chair", "Captain's Chair", Category.CORE, Equipment.BODYWEIGHT,
            preferredTargetReps = 12, progressionMode = com.ferrea.domain.model.ProgressionMode.REPS_ONLY,
        )
        val s = buildOne(chair, listOf(
            set(chair, 0f, 15, now - 3 * day),
            set(chair, 0f, 15, now - 8 * day),
            set(chair, 0f, 12, now - 15 * day),
        ))
        assertEquals(15, s.allTimeBest.reps)
        assertEquals(LocalDate.of(2026, 11, 2), s.allTimeBestDate)
        assertEquals(8, s.daysSinceLastPr)
    }

    @Test
    fun imperial_convertsWeights() {
        val s = build(UnitSystem.IMPERIAL).exercises.first { it.name == "Barbell Squat" }
        assertEquals(242.51f, s.lastSessionTopSet.weight, 0.01f) // 110 kg
    }
}
