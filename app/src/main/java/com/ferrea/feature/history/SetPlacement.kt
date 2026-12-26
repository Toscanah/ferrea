package com.ferrea.feature.history

import com.ferrea.domain.TimeUnits
import com.ferrea.domain.progression.EngineDefaults

/**
 * Where in a day a set that was logged late should go. Pure and stateless.
 *
 * Someone adding a forgotten set remembers where it fell ("between my second and third"), not the
 * clock time, so the position is the input and the time is derived from the neighbouring sets.
 * Existing sets are never moved.
 */
object SetPlacement {

    /** What a time does to the day's sessions, when it is worth telling. */
    enum class SessionEffect {
        /** Further than the session gap from every other set. */
        STARTS_NEW,

        /** Within the session gap of sets on both sides, which until now were separate sessions. */
        JOINS_TWO
    }

    /**
     * A time for a new set placed in [slot] among the exercise's sets of the day ([sortedTimes], oldest
     * first): slot 0 is before all of them, slot n after n of them. Strictly between its neighbours,
     * rounded to the minute when there is room; after the last set it is one minute later, never past
     * [now] or the end of the day.
     */
    fun timeForSlot(sortedTimes: List<Long>, slot: Int, dayStart: Long, dayEnd: Long, now: Long): Long {
        val count = sortedTimes.size
        if (count == 0) return minOf(dayStart + 12 * TimeUnits.HOUR_MS, now)
        val position = slot.coerceIn(0, count)
        return when (position) {
            count -> {
                val last = sortedTimes.last()
                (last + TimeUnits.MINUTE_MS).coerceAtMost(dayEnd - TimeUnits.MINUTE_MS).coerceAtMost(now).coerceAtLeast(last)
            }

            0 -> {
                val first = sortedTimes.first()
                val earlier = (first - TimeUnits.MINUTE_MS).coerceAtLeast(dayStart)
                if (earlier < first) earlier else first - TimeUnits.SECOND_MS
            }

            else -> between(sortedTimes[position - 1], sortedTimes[position])
        }
    }

    private fun between(earlier: Long, later: Long): Long {
        val middle = earlier + (later - earlier) / 2
        val rounded = middle - middle % TimeUnits.MINUTE_MS
        return if (rounded > earlier && rounded < later) rounded else middle
    }

    /** The slot a time falls in: how many of the exercise's sets come before it. */
    fun slotOf(sortedTimes: List<Long>, time: Long): Int = sortedTimes.count { it < time }

    /**
     * A time that is not in the future and does not equal one already taken by the exercise, so two
     * sets never tie and keep a stable order. A tie moves by seconds, which the clock never shows.
     */
    fun resolve(time: Long, takenTimes: List<Long>, now: Long): Long {
        var result = minOf(time, now)
        val step = if (result + TimeUnits.SECOND_MS <= now) TimeUnits.SECOND_MS else -TimeUnits.SECOND_MS
        val taken = takenTimes.toHashSet()
        while (result in taken) result += step
        return result
    }

    /**
     * What adding a set at [time] does to the sessions formed by [otherTimes] (every set of the
     * user, any day). Null when it simply sits inside or at the edge of a session.
     */
    fun sessionEffect(otherTimes: List<Long>, time: Long): SessionEffect? {
        val gap = EngineDefaults.SESSION_THRESHOLD_MS
        val previous = otherTimes.filter { it < time }.maxOrNull()
        val next = otherTimes.filter { it > time }.minOrNull()
        val nearPrevious = previous != null && time - previous < gap
        val nearNext = next != null && next - time < gap
        return when {
            !nearPrevious && !nearNext -> SessionEffect.STARTS_NEW
            nearPrevious && nearNext && next - previous >= gap -> SessionEffect.JOINS_TWO
            else -> null
        }
    }
}
