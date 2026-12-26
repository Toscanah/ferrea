package com.ferrea.domain.progression

import com.ferrea.data.local.datastore.AppSettings
import com.ferrea.domain.model.ExerciseSet
import com.ferrea.domain.model.StepScale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** A heavy single must not turn the next normal session into a drop on the Max weight line. */
class TrendLowRepTest {
    private val now = 10_000_000_000L
    private val day = EngineDefaults.SESSION_THRESHOLD_MS * 2

    private fun set(weight: Float, reps: Int, daysAgo: Int, minute: Int = 0) = ExerciseSet(
        id = (daysAgo * 100 + minute).toLong(),
        exerciseId = "bench",
        reps = reps,
        weight = weight,
        note = "",
        timestamp = now - daysAgo * day + minute * 60_000L
    )

    private fun trends(vararg sets: ExerciseSet) = WorkoutEngine.calculateProgressionOfExercise(
        sets = sets.sortedByDescending { it.timestamp },
        targetReps = 8,
        stepScale = StepScale.uniform(2.5f),
        relativeTime = now,
        settings = AppSettings()
    ).sessionTrends

    @Test
    fun maxWeightFollowsWorkingSetsNotTheSingle() {
        val sessions = trends(
            set(80f, 8, daysAgo = 3),
            set(90f, 1, daysAgo = 2, minute = 0),
            set(70f, 8, daysAgo = 2, minute = 5),
            set(80f, 8, daysAgo = 1)
        )

        assertEquals(listOf(80f, 70f, 80f), sessions.map { it.maxWeightValue })
        val withSingle = sessions[1]
        assertEquals(90f, withSingle.heaviestLowRepSet?.weight)
        assertFalse(withSingle.maxWeightLowRep)
    }

    @Test
    fun tiedWeightsShowTheSetWithMoreReps() {
        // Logged 80 x 8 first and 80 x 6 after: the session's max weight set is 80 x 8, whatever the order.
        val session = trends(set(80f, 8, daysAgo = 2, minute = 0), set(80f, 6, daysAgo = 2, minute = 5))[0]
        assertEquals(8, session.maxWeightSet?.reps)
    }

    @Test
    fun theSingleStillSetsTheOneRepMaxPoint() {
        val withSingle = trends(set(90f, 1, daysAgo = 2), set(70f, 8, daysAgo = 2, minute = 5))[0]
        assertEquals(90f, withSingle.max1RMSet?.weight)
        assertTrue(withSingle.max1RMLowRep)
    }

    @Test
    fun aSessionOfOnlySinglesKeepsItsHeaviestAndIsMarked() {
        val session = trends(set(100f, 1, daysAgo = 2), set(95f, 2, daysAgo = 2, minute = 5))[0]
        assertEquals(100f, session.maxWeightValue)
        assertTrue(session.maxWeightLowRep)
        assertNull(session.heaviestLowRepSet)
    }

    @Test
    fun normalSessionsAreUnmarked() {
        val session = trends(set(80f, 8, daysAgo = 2), set(80f, 6, daysAgo = 2, minute = 5))[0]
        assertFalse(session.max1RMLowRep)
        assertFalse(session.maxWeightLowRep)
        assertNull(session.heaviestLowRepSet)
    }
}
