package com.ferrea.feature.logging.components

import com.ferrea.domain.model.ExerciseSet
import org.junit.Assert.assertEquals
import org.junit.Test

class WorkingSetNumbersTest {
    private fun set(id: Long, isWarmup: Boolean = false) = ExerciseSet(
        id = id, exerciseId = "bench", reps = 8, weight = 60f, note = "", timestamp = id, isWarmup = isWarmup
    )

    @Test
    fun `the first working set after a warm-up is set 1`() {
        assertEquals(mapOf(2L to 1), workingSetNumbers(listOf(set(1, isWarmup = true), set(2))))
    }

    @Test
    fun `a warm-up between working sets does not shift their numbers`() {
        assertEquals(
            mapOf(1L to 1, 3L to 2),
            workingSetNumbers(listOf(set(1), set(2, isWarmup = true), set(3)))
        )
    }

    @Test
    fun `only warm-ups have no numbers`() {
        assertEquals(emptyMap<Long, Int>(), workingSetNumbers(listOf(set(1, isWarmup = true))))
    }
}
