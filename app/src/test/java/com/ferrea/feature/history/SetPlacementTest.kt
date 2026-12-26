package com.ferrea.feature.history

import com.ferrea.domain.progression.EngineDefaults
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SetPlacementTest {

    private val minute = 60_000L
    private val hour = 60 * minute
    private val dayStart = 0L
    private val dayEnd = 24 * hour
    private val farFuture = Long.MAX_VALUE / 2

    private fun slotTime(times: List<Long>, slot: Int, now: Long = farFuture) =
        SetPlacement.timeForSlot(times, slot, dayStart, dayEnd, now)

    @Test
    fun slotAfterLast_isOneMinuteLater() {
        val times = listOf(10 * hour, 10 * hour + 5 * minute)
        assertEquals(10 * hour + 6 * minute, slotTime(times, 2))
    }

    @Test
    fun slotAfterLast_neverPastNow() {
        val last = 10 * hour
        val now = last + 30_000L
        val time = slotTime(listOf(last), 1, now)
        assertTrue(time <= now)
        assertTrue(time >= last)
    }

    @Test
    fun slotBetween_isTheMiddleRoundedToTheMinute() {
        val times = listOf(10 * hour, 10 * hour + 10 * minute)
        assertEquals(10 * hour + 5 * minute, slotTime(times, 1))
    }

    @Test
    fun slotBetween_staysStrictlyBetweenWhenSetsAreSeconds_apart() {
        val a = 10 * hour + 20_000L
        val b = 10 * hour + 50_000L
        val time = slotTime(listOf(a, b), 1)
        assertTrue(time > a && time < b)
    }

    @Test
    fun slotBeforeFirst_isOneMinuteEarlier() {
        assertEquals(10 * hour - minute, slotTime(listOf(10 * hour), 0))
    }

    @Test
    fun slotBeforeFirst_atMidnight_stillComesBefore() {
        val time = slotTime(listOf(dayStart), 0)
        assertTrue(time < dayStart)
    }

    @Test
    fun slotIsClampedIntoRange() {
        val times = listOf(10 * hour)
        assertEquals(slotTime(times, 1), slotTime(times, 99))
        assertEquals(slotTime(times, 0), slotTime(times, -3))
    }

    @Test
    fun slotOf_countsSetsBeforeTheTime() {
        val times = listOf(10 * hour, 11 * hour, 12 * hour)
        assertEquals(0, SetPlacement.slotOf(times, 9 * hour))
        assertEquals(2, SetPlacement.slotOf(times, 11 * hour + minute))
        assertEquals(3, SetPlacement.slotOf(times, 13 * hour))
    }

    @Test
    fun resolve_leavesAFreeTimeAlone() {
        assertEquals(10 * hour, SetPlacement.resolve(10 * hour, listOf(11 * hour), farFuture))
    }

    @Test
    fun resolve_movesOffATakenTime() {
        val taken = 10 * hour
        val time = SetPlacement.resolve(taken, listOf(taken), farFuture)
        assertTrue(time != taken)
        assertTrue(kotlin.math.abs(time - taken) <= 2_000L)
    }

    @Test
    fun resolve_neverPastNow() {
        val now = 10 * hour
        assertEquals(now, SetPlacement.resolve(now + hour, emptyList(), now))
        val time = SetPlacement.resolve(now, listOf(now), now)
        assertTrue(time < now)
    }

    @Test
    fun sessionEffect_farFromEverything_startsANewSession() {
        val others = listOf(8 * hour, 8 * hour + 20 * minute)
        assertEquals(SetPlacement.SessionEffect.STARTS_NEW, SetPlacement.sessionEffect(others, 20 * hour))
    }

    @Test
    fun sessionEffect_insideASession_isNull() {
        val others = listOf(10 * hour, 10 * hour + 20 * minute)
        assertNull(SetPlacement.sessionEffect(others, 10 * hour + 10 * minute))
    }

    @Test
    fun sessionEffect_closeToOneSide_extendsItsSession() {
        val others = listOf(10 * hour)
        assertNull(SetPlacement.sessionEffect(others, 10 * hour + 2 * hour))
    }

    @Test
    fun sessionEffect_bridgingTwoSessions_joinsThem() {
        val threshold = EngineDefaults.SESSION_THRESHOLD_MS
        val before = 10 * hour
        val after = before + threshold + hour
        val between = before + threshold / 2 + 10 * minute
        // Closer than the threshold to both sides, yet the two sides are not one session.
        assertEquals(SetPlacement.SessionEffect.JOINS_TWO, SetPlacement.sessionEffect(listOf(before, after), between))
    }

    @Test
    fun sessionEffect_noOtherSets_startsANewSession() {
        assertEquals(SetPlacement.SessionEffect.STARTS_NEW, SetPlacement.sessionEffect(emptyList(), 10 * hour))
    }
}
