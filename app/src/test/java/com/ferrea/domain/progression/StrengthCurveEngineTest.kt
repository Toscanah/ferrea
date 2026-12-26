package com.ferrea.domain.progression

import com.ferrea.domain.model.ExerciseSet
import java.time.LocalDate
import java.time.ZoneOffset
import kotlin.math.abs
import kotlin.math.pow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class StrengthCurveEngineTest {

    private val zone = ZoneOffset.UTC

    /** A Monday, so week 0 until [LAST] + 1 below are all finished weeks before it. */
    private val today = LocalDate.of(2026, 11, 30)
    private val LAST = 19
    private var nextId = 1L

    private fun monday(week: Int): LocalDate = today.minusWeeks((LAST + 1 - week).toLong())

    private fun set(exercise: String, week: Int, weight: Float, reps: Int = 8, day: Int = 1) = ExerciseSet(
        id = nextId++, exerciseId = exercise, reps = reps, weight = weight, note = "",
        timestamp = monday(week).plusDays(day.toLong()).atTime(12, 0).toInstant(zone).toEpochMilli()
    )

    /** One session a week of each lift over [weeks], at the weight [weight] gives. */
    private fun program(
        weeks: IntRange,
        lifts: List<String> = listOf("a", "b", "c", "d"),
        weight: (lift: String, week: Int) -> Float = { _, _ -> 100f }
    ): List<ExerciseSet> = lifts.flatMap { lift -> weeks.map { set(lift, it, weight(lift, it)) } }

    private fun build(sets: List<ExerciseSet>, day: LocalDate = today): StrengthCurve? =
        StrengthCurveEngine.build(sets, OneRepMaxFormula.EPLEY, emptyMap(), day, zone)

    private fun assertFlat(curve: StrengthCurve, tolerance: Float = 0.001f) {
        curve.weeks.forEach { assertEquals("week ${it.weekStart}", 0f, it.change, tolerance) }
    }

    @Test
    fun nothingLoggedGivesNoCurve() {
        assertNull(build(emptyList()))
    }

    @Test
    fun fewerThanEightWeeksGivesNoCurve() {
        assertNull(build(program(13..19)))
        assertNotNull(build(program(12..19)))
    }

    @Test
    fun fewerThanThreeLiftsGivesNoCurve() {
        assertNull(build(program(0..19, lifts = listOf("a", "b"))))
        assertNotNull(build(program(0..19, lifts = listOf("a", "b", "c"))))
    }

    @Test
    fun unchangedWeightsReadAsZero() {
        val curve = build(program(0..19))!!

        assertEquals(20, curve.weeks.size)
        assertFlat(curve)
    }

    @Test
    fun aSteadyRiseIsRecovered() {
        val curve = build(program(0..11) { _, week -> 100f * 1.01f.pow(week) })!!

        // Measured from the first three weeks, whose middle is week 1, to week 11.
        assertEquals(1.01f.pow(10) - 1f, curve.change, 0.015f)
        assertEquals(curve.weeks.sortedBy { it.weekStart }, curve.weeks)
    }

    @Test
    fun liftsKeepTheirOwnLevelSoANewHeavierOneDoesNotMoveTheCurve() {
        val sets = program(0..19, lifts = listOf("a", "b", "c")) { _, _ -> 40f } +
            program(10..19, lifts = listOf("heavy")) { _, _ -> 200f }

        assertFlat(build(sets)!!)
    }

    @Test
    fun aBreakFollowedByLowerWeightsReadsAsADrop() {
        val sets = program(0..7) + program(14..19) { _, _ -> 90f }
        val curve = build(sets)!!

        assertEquals(-0.10f, curve.change, 0.015f)
        val back = curve.weeks.single { it.followsGap }
        assertEquals(monday(14), back.weekStart)
        assertTrue(back.nothingLoggedBefore)
    }

    @Test
    fun aPauseRunsFromTheLastSetBeforeItToTheFirstSetAfterIt() {
        val sets = program(0..7) + program(14..19)
        val pause = build(sets)!!.weeks.single { it.followsGap }.pauseBefore!!

        assertEquals(program(0..7).maxOf { it.timestamp }, pause.lastSetBefore)
        assertEquals(program(14..19).minOf { it.timestamp }, pause.firstSetAfter)
    }

    @Test
    fun aGapWithUncountedSetsIsNotCalledEmpty() {
        // A single in the middle of the gap: logged, but it says nothing about strength.
        val sets = program(0..7) + program(14..19) + set("a", 10, 150f, reps = 1)
        val back = build(sets)!!.weeks.single { it.followsGap }

        assertFalse(back.nothingLoggedBefore)
    }

    @Test
    fun oneOddSessionBarelyMovesTheCurve() {
        val sets = program(0..19, lifts = listOf("a", "b", "c", "d", "e")) + set("a", 19, 130f, day = 4)

        assertTrue(abs(build(sets)!!.change) < 0.02f)
    }

    @Test
    fun theCurrentWeekAppearsOnlyOnceItEnds() {
        // Week 20 is the week of `today`: a big jump there changes nothing until the next Monday.
        val sets = program(0..19) + program(20..20) { _, _ -> 130f }

        val during = build(sets, today.plusDays(4))!!
        assertEquals(monday(19), during.weeks.last().weekStart)
        assertFlat(during)

        val after = build(sets, today.plusWeeks(1))!!
        assertEquals(monday(20), after.weeks.last().weekStart)
        assertTrue(after.change > 0.1f)
    }

    @Test
    fun theCurveCountsFromTheFirstSet() {
        val curve = build(program(-60..19) { _, week -> if (week < -10) 50f else 100f })!!

        assertEquals(monday(-60), curve.weeks.first().weekStart)
        assertEquals(80, curve.weeks.size)
        assertEquals(1f, curve.change, 0.03f)
    }

    // A week with little in it is not a break in the chain.

    private val five = listOf("a", "b", "c", "d", "e")

    @Test
    fun aLatestWeekWithFewLiftsDoesNotHideTheCurve() {
        val curve = build(program(0..18, five) + program(19..19, listOf("a", "b")))!!

        assertEquals(monday(0), curve.weeks.first().weekStart)
        assertEquals(monday(19), curve.weeks.last().weekStart)
    }

    @Test
    fun aLatestWeekOfMostlyNewLiftsDoesNotHideTheCurve() {
        val curve = build(program(0..18, five) + program(19..19, listOf("a", "w", "x", "y", "z")))!!

        assertEquals(monday(0), curve.weeks.first().weekStart)
        assertEquals(monday(19), curve.weeks.last().weekStart)
    }

    @Test
    fun aFewWeeksOfOnlyTwoLiftsDoNotRestartTheCurve() {
        val curve = build(program(0..15, five) + program(16..19, listOf("a", "b")))!!

        assertEquals(monday(0), curve.weeks.first().weekStart)
        assertEquals(20, curve.weeks.size)
    }

    @Test
    fun aCompleteChangeOfProgramRestartsTheCurveOnceTheNewLiftsCount() {
        val old = program(0..18, listOf("a", "b", "c"))
        val new = listOf("x", "y", "z")

        // Two weeks of the new program are too few sessions for a lift, so the old curve stays.
        assertEquals(monday(18), build(old + program(19..20, new), today.plusWeeks(1))!!.weeks.last().weekStart)
        // Three weeks: the new lifts count, from the change, which is too little to show yet.
        assertNull(build(old + program(19..21, new), today.plusWeeks(2)))
        // Eight weeks: shown again, from the change.
        assertEquals(monday(19), build(old + program(19..26, new), today.plusWeeks(7))!!.weeks.first().weekStart)
    }

    // Ranges: the last weeks of the curve, counted from their first one.

    @Test
    fun aShorterRangeIsOfferedOnlyWhenItLeavesSomethingOut() {
        assertEquals(listOf(StrengthRange.ALL), build(program(12..19))!!.ranges)
        assertEquals(listOf(StrengthRange.ALL, StrengthRange.EIGHT_WEEKS), build(program(0..19))!!.ranges)
        // Exactly 26 weeks hold nothing older than six months; one more does.
        assertEquals(listOf(StrengthRange.ALL, StrengthRange.EIGHT_WEEKS), build(program(-6..19))!!.ranges)
        assertEquals(StrengthRange.entries.toList(), build(program(-7..19))!!.ranges)
    }

    @Test
    fun aShorterRangeNeedsFiveWeeks() {
        val four = build(program(0..9) + program(16..19))!!
        val five = build(program(0..9) + program(15..19))!!

        assertFalse(StrengthRange.EIGHT_WEEKS in four.ranges)
        assertTrue(StrengthRange.EIGHT_WEEKS in five.ranges)
    }

    @Test
    fun aRangeCountsFromItsFirstWeek() {
        val curve = build(program(0..19) { _, week -> 100f * 1.01f.pow(week) })!!
        val shown = curve.weeksIn(StrengthRange.EIGHT_WEEKS)
        val full = curve.weeks.takeLast(8)

        assertEquals(full.map { it.weekStart }, shown.map { it.weekStart })
        assertEquals(monday(12), shown.first().weekStart)
        assertEquals(0f, shown.first().change, 0.0001f)
        assertEquals((1 + full.last().change) / (1 + full.first().change) - 1, shown.last().change, 0.0001f)
        assertEquals(1.01f.pow(7) - 1f, shown.last().change, 0.015f)
    }

    @Test
    fun aRangeDrawsNoGapAheadOfItsFirstWeek() {
        val curve = build(program(0..7) + program(12..19))!!
        val first = curve.weeksIn(StrengthRange.EIGHT_WEEKS).first()

        assertEquals(monday(12), first.weekStart)
        assertFalse(first.followsGap)
        assertNull(first.pauseBefore)
        assertTrue(curve.weeksIn(StrengthRange.ALL).single { it.weekStart == monday(12) }.followsGap)
    }

    @Test
    fun aRangeThatIsNotOfferedGivesEveryWeek() {
        val curve = build(program(0..19))!!

        assertEquals(curve.weeksIn(StrengthRange.ALL), curve.weeksIn(StrengthRange.SIX_MONTHS))
        assertEquals(curve.weeks.last(), curve.weeksIn(StrengthRange.ALL).last())
    }

    @Test
    fun allStartsAtZeroWithTheFirstThreeWeeksAsOnePoint() {
        val curve = build(program(0..19) { _, week -> 100f * 1.01f.pow(week) })!!
        val shown = curve.weeksIn(StrengthRange.ALL)

        assertEquals(curve.weeks.size - 2, shown.size)
        assertEquals(monday(0), shown.first().weekStart)
        assertEquals(curve.weeks.first().timestamp, shown.first().timestamp)
        assertEquals(0f, shown.first().change, 0.0001f)
        // Everything after it is the same line, still measured against those three weeks.
        assertEquals(curve.weeks.drop(3), shown.drop(1))
    }

    @Test
    fun singlesAndSetsWithoutWeightDoNotCount() {
        val sets = program(0..19) +
            set("a", 19, 300f, reps = 1, day = 4) +
            program(0..19, lifts = listOf("pushups")) { _, week -> if (week == 19) 0f else 0f }
        val curve = build(sets)!!

        assertFlat(curve)
        assertEquals(setOf("a", "b", "c", "d"), curve.lifts.map { it.exerciseId }.toSet())
    }

    @Test
    fun theUnitDoesNotMatter() {
        val kg = program(0..19) { lift, week -> 60f + week + lift[0].code % 5 }
        val lb = kg.map { it.copy(weight = it.weight * 2.2046226f) }

        build(kg)!!.weeks.zip(build(lb)!!.weeks).forEach { (a, b) -> assertEquals(a.change, b.change, 0.0005f) }
    }

    @Test
    fun theCurveStartsWhereThreeLiftsConnectItToToday() {
        // Two programs sharing a single lift: the earlier one cannot be compared with the later one.
        val separate = program(0..9, lifts = listOf("a", "b", "shared")) +
            program(10..19, lifts = listOf("c", "d", "shared"))
        assertEquals(monday(10), build(separate)!!.weeks.first().weekStart)

        val connected = program(0..9, lifts = listOf("a", "s1", "s2", "s3")) +
            program(10..19, lifts = listOf("c", "s1", "s2", "s3"))
        assertEquals(monday(0), build(connected)!!.weeks.first().weekStart)
    }

    @Test
    fun eachLiftShowsItsBestSetThenAndNow() {
        val sets = program(0..19) { _, week -> 100f + week } + set("a", 1, 101f, reps = 10, day = 4)
        val a = build(sets)!!.lifts.single { it.exerciseId == "a" }

        // Then: weeks 0 to 2, where 101 x 10 is the best estimate. Now: weeks 17 to 19, so 119 x 8.
        assertEquals(101f, a.then!!.weight, 0.001f)
        assertEquals(10, a.then.reps)
        assertEquals(119f, a.now!!.weight, 0.001f)
        assertEquals((119f * (1 + 8 / 30f)) / (101f * (1 + 10 / 30f)) - 1f, a.change!!, 0.0001f)
    }

    @Test
    fun afterABreakNowHoldsOnlyWhatCameAfterIt() {
        val sets = program(0..13) + program(19..19) { _, _ -> 80f }
        val lift = build(sets)!!.lifts.first()

        assertEquals(80f, lift.now!!.weight, 0.001f)
        assertEquals(-0.2f, lift.change!!, 0.001f)
    }

    @Test
    fun aLiftTooNewToCompareIsCountedWithoutAComparisonAndListedLast() {
        val sets = program(0..19) + program(15..19, lifts = listOf("new"))
        val lifts = build(sets)!!.lifts

        // Its first three weeks (15 to 17) would overlap the latest three (17 to 19).
        assertEquals("new", lifts.last().exerciseId)
        assertNull(lifts.last().change)
        assertNull(lifts.last().then)
    }

    @Test
    fun aLiftStartedLaterIsComparedFromItsOwnStart() {
        val sets = program(0..19) + program(10..19, lifts = listOf("late")) { _, week -> 100f + week }
        val late = build(sets)!!.lifts.single { it.exerciseId == "late" }

        // Its own first three weeks are 10 to 12, so 112 is its best then; now is 119.
        assertEquals(112f, late.then!!.weight, 0.001f)
        assertEquals(119f, late.now!!.weight, 0.001f)
        assertNotNull(late.change)
    }

    @Test
    fun aLiftNotLoggedInTheLatestWeeksHasNoComparison() {
        val sets = program(0..19) + program(2..12, lifts = listOf("dropped"))
        val dropped = build(sets)!!.lifts.single { it.exerciseId == "dropped" }

        assertNull(dropped.change)
    }

    // The lift rows follow the range, comparing its first weeks with its latest.

    @Test
    fun theRowsFollowTheRange() {
        val curve = build(program(0..19) { _, week -> 100f + week })!!
        val all = curve.liftsIn(StrengthRange.ALL).first { it.exerciseId == "a" }
        val short = curve.liftsIn(StrengthRange.EIGHT_WEEKS).first { it.exerciseId == "a" }

        // All: weeks 0 to 2 against 17 to 19. Eight weeks: 12 to 14 against 17 to 19.
        assertEquals(102f, all.then!!.weight, 0.001f)
        assertEquals(114f, short.then!!.weight, 0.001f)
        assertEquals(119f, short.now!!.weight, 0.001f)
        assertTrue(short.change!! < all.change!!)
        assertEquals(3, curve.comparedWeeks(StrengthRange.ALL))
        assertEquals(3, curve.comparedWeeks(StrengthRange.EIGHT_WEEKS))
    }

    @Test
    fun aShortRangeComparesTwoWeeksAtEachEndSoTheyNeverOverlap() {
        val curve = build(program(0..9) + program(15..19) { _, week -> 100f + week })!!

        assertEquals(listOf(StrengthRange.ALL, StrengthRange.EIGHT_WEEKS), curve.ranges)
        assertEquals(2, curve.comparedWeeks(StrengthRange.EIGHT_WEEKS))
        val row = curve.liftsIn(StrengthRange.EIGHT_WEEKS).first { it.exerciseId == "a" }
        assertEquals(116f, row.then!!.weight, 0.001f)
        assertEquals(119f, row.now!!.weight, 0.001f)
    }

    @Test
    fun aLiftNotLoggedInTheRangeIsLeftOutOfItsRows() {
        val curve = build(program(0..19) + program(0..9, lifts = listOf("old")))!!

        assertTrue(curve.liftsIn(StrengthRange.ALL).any { it.exerciseId == "old" })
        assertFalse(curve.liftsIn(StrengthRange.EIGHT_WEEKS).any { it.exerciseId == "old" })
    }

    @Test
    fun aRangeThatIsNotOfferedGivesTheRowsOfAll() {
        val curve = build(program(0..19))!!

        assertEquals(curve.lifts, curve.liftsIn(StrengthRange.SIX_MONTHS))
    }

    @Test
    fun aLiftNeedsThreeSessionsOverTwoWeeks() {
        val sets = program(0..19) +
            program(18..19, lifts = listOf("twice")) +
            listOf(set("bunched", 19, 80f, day = 0), set("bunched", 19, 80f, day = 2), set("bunched", 19, 80f, day = 4))
        val counted = build(sets)!!.lifts.map { it.exerciseId }

        assertFalse("twice" in counted)
        assertFalse("bunched" in counted)
    }
}
