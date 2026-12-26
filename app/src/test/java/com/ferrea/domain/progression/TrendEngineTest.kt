package com.ferrea.domain.progression

import com.ferrea.domain.TimeUnits
import com.ferrea.domain.model.ExerciseSet
import java.time.LocalDateTime
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TrendEngineTest {

    private val zone = ZoneId.of("Europe/Rome")
    private val now = LocalDateTime.of(2026, 10, 29, 12, 0).atZone(zone).toInstant().toEpochMilli()
    private val formula = OneRepMaxFormula.EPLEY
    private var nextId = 1L

    private fun set(exerciseId: String, weight: Float, reps: Int, daysAgo: Long, offsetHours: Long = 0) = ExerciseSet(
        id = nextId++,
        exerciseId = exerciseId,
        reps = reps,
        weight = weight,
        note = "",
        timestamp = now - daysAgo * TimeUnits.DAY_MS + offsetHours * TimeUnits.HOUR_MS
    )

    /** A lift trained every 4 days for 7 sessions, ending 2 days ago, rising by [stepKg] each time. */
    private fun liftRising(id: String, start: Float, stepKg: Float, reps: Int = 8): List<ExerciseSet> =
        (0 until 7).map { i -> set(id, start + stepKg * i, reps, daysAgo = 26L - 4 * i) }

    private fun fourLifts(stepKg: Float) = listOf("a", "b", "c", "d").flatMap { liftRising(it, 100f, stepKg) }

    @Test
    fun aRisingTrendReadsAsARise() {
        val b = TrendEngine.analyze(fourLifts(2.5f), formula, now, zone)
        assertEquals(4, b.liftsCounted)
        assertTrue(b.medianWeeklyChange!! > 0.01f)
        assertTrue(b.statusStep!! >= 2)
    }

    @Test
    fun aFlatTrendIsStable() {
        val b = TrendEngine.analyze(fourLifts(0f), formula, now, zone)
        assertEquals(0f, b.medianWeeklyChange!!, 0.0005f)
        assertEquals(0, b.statusStep)
    }

    @Test
    fun aFallingTrendReadsAsADecrease() {
        val b = TrendEngine.analyze(fourLifts(-3f), formula, now, zone)
        assertTrue(b.medianWeeklyChange!! < 0f)
        assertTrue(b.statusStep!! <= -1)
    }

    @Test
    fun oneBadSessionDoesNotTiltTheLine() {
        val steady = liftRising("a", 100f, 2.5f)
        // Replace the last session with a much lighter one: a single odd day.
        val withDip = steady.dropLast(1) + set("a", 60f, 8, daysAgo = 2)
        val clean = TrendEngine.analyze(steady, formula, now, zone).lifts.single().weeklyChange!!
        val dipped = TrendEngine.analyze(withDip, formula, now, zone).lifts.single().weeklyChange!!
        assertTrue("clean=$clean dipped=$dipped", dipped > clean * 0.6f)
    }

    @Test
    fun fewerThanThreeLiftsSaysNothing() {
        val b = TrendEngine.analyze(listOf("a", "b").flatMap { liftRising(it, 100f, 2.5f) }, formula, now, zone)
        assertEquals(2, b.liftsCounted)
        assertNull(b.medianWeeklyChange)
        assertNull(b.statusStep)
    }

    @Test
    fun aLiftNeedsSessionsAndSpan() {
        val few = listOf(set("a", 100f, 8, 20), set("a", 105f, 8, 10))
        assertEquals(TrendSkip.TOO_FEW_SESSIONS, TrendEngine.analyze(few, formula, now, zone).lifts.single().skipped)

        val short = listOf(set("a", 100f, 8, 8), set("a", 102f, 8, 5), set("a", 104f, 8, 2))
        assertEquals(TrendSkip.TOO_SHORT_SPAN, TrendEngine.analyze(short, formula, now, zone).lifts.single().skipped)
    }

    @Test
    fun aLiftNotTrainedRecentlyIsLeftOut() {
        val old = listOf(set("a", 100f, 8, 50), set("a", 105f, 8, 45), set("a", 110f, 8, 40))
        assertEquals(TrendSkip.NO_RECENT_SESSION, TrendEngine.analyze(old, formula, now, zone).lifts.single().skipped)
    }

    @Test
    fun onlyReliableRepRangesCount() {
        val sets = listOf(
            set("a", 150f, 1, 5), set("a", 40f, 20, 5), set("a", 100f, 8, 5),
            set("a", 100f, 0, 5), set("a", 0f, 8, 5)
        )
        val b = TrendEngine.analyze(sets, formula, now, zone)
        assertEquals(1, b.usedSetCount)
        assertEquals(15, EngineDefaults.TREND_MAX_REPS)
        assertEquals(1, TrendEngine.analyze(sets, formula, now, zone, mapOf("a" to 8)).usedSetCount)
        assertEquals(1, TrendEngine.analyze(listOf(set("a", 60f, 15, 5)), formula, now, zone).usedSetCount)
    }

    @Test
    fun activeLiftsAreThoseLoggedInTheLastSevenDays() {
        val sets = listOf(
            set("ex1", 100f, 10, 4), set("ex2", 100f, 10, 5), set("ex3", 100f, 10, 14), set("ex1", 90f, 10, 6)
        )
        assertEquals(2, TrendEngine.activeExercisesCount(sets, now, zone))
        assertEquals(0, TrendEngine.activeExercisesCount(listOf(set("ex3", 100f, 10, 14)), now, zone))
        assertEquals(7L, EngineDefaults.RESTING_WINDOW_DAYS)
    }

    @Test
    fun theRepFloorFollowsTheExercisesTarget() {
        val five = set("a", 100f, 5, 5)
        // A 15-rep lift: half the target is 7, so 5 reps is not a working set. At 8 reps the floor is 4.
        assertEquals(false, TrendEngine.isUsable(five, targetReps = 15))
        assertEquals(true, TrendEngine.isUsable(five, targetReps = 8))
        assertEquals(true, TrendEngine.isUsable(five, targetReps = null))
        // The floor never drops below the global 3, and a high floor still has room above it.
        assertEquals(false, TrendEngine.isUsable(set("a", 100f, 2, 5), targetReps = 4))
        assertEquals(true, TrendEngine.isUsable(set("a", 100f, 20, 5), targetReps = 40))

        val sets = listOf(five, set("a", 100f, 8, 6), set("a", 100f, 10, 7))
        assertEquals(2, TrendEngine.analyze(sets, formula, now, zone, mapOf("a" to 15)).usedSetCount)
        assertEquals(3, TrendEngine.analyze(sets, formula, now, zone, mapOf("a" to 8)).usedSetCount)
    }

    @Test
    fun aFittedChangeNeedsEnoughSessionsInTheWindow() {
        val rising = liftRising("a", 100f, 2.5f)
        val points = TrendEngine.sessionPoints(rising, formula)
        assertEquals(7, points.size)
        assertTrue(TrendEngine.fittedChange(points, 4, now)!! > 0f)
        // Four weeks hold the last 7 sessions; a one-week window holds too few.
        assertNull(TrendEngine.fittedChange(points, 1, now))
        assertNull(TrendEngine.fittedChange(emptyList(), 12, now))
    }

    @Test
    fun setsInTheSameSessionCountOnceAtTheirBest() {
        val sets = listOf(set("a", 100f, 8, 5), set("a", 90f, 10, 5, offsetHours = 1))
        val points = TrendEngine.analyze(sets, formula, now, zone).lifts.single().points
        assertEquals(1, points.size)
        assertEquals(WorkoutMathEngine.calculateOneRepMax(100f, 8, formula), points.single().oneRepMaxKg, 0.01f)
    }

    @Test
    fun theRateIsCapped() {
        val b = TrendEngine.analyze(fourLifts(20f), formula, now, zone)
        val lift = b.lifts.first()
        assertTrue(lift.weeklyChange!! > EngineDefaults.TREND_MAX_WEEKLY_CHANGE)
        assertEquals(EngineDefaults.TREND_MAX_WEEKLY_CHANGE, lift.cappedWeeklyChange!!, 0.0001f)
    }

    @Test
    fun theWeightedMedianFollowsTheLiftsWithMoreSessions() {
        // One heavy-weight lift at +10, two light at 0: the median is 0 only if weights agree.
        assertEquals(0.10f, TrendEngine.weightedMedian(listOf(0.10f to 8, 0f to 2, 0f to 2)), 0f)
        assertEquals(0f, TrendEngine.weightedMedian(listOf(0.10f to 2, 0f to 4, 0f to 4)), 0f)
    }

    @Test
    fun aBreakIsJustARiseWhenYouComeBack() {
        // Trained until 70 days ago, then back for 3 weeks with climbing numbers.
        val before = (0 until 5).map { set("a", 120f, 8, 90L - 4 * it) } +
            (0 until 5).map { set("b", 120f, 8, 90L - 4 * it) } +
            (0 until 5).map { set("c", 120f, 8, 90L - 4 * it) }
        val back = listOf("a", "b", "c").flatMap { id ->
            (0 until 4).map { i -> set(id, 90f + 7f * i, 8, 21L - 6 * i) }
        }
        val b = TrendEngine.analyze(before + back, formula, now, zone)
        assertEquals(3, b.liftsCounted)
        assertTrue(b.statusStep!! >= 2)
        assertNotNull(b.medianWeeklyChange)
    }
}
