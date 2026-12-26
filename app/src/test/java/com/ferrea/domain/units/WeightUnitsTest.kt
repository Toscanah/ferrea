package com.ferrea.domain.units

import com.ferrea.domain.model.Category
import com.ferrea.domain.model.Equipment
import com.ferrea.domain.model.Exercise
import org.junit.Assert.assertEquals
import org.junit.Test

class WeightUnitsTest {

    @Test
    fun testImperialRoundTripExactForIncrements() {
        var x = 0f
        while (x <= 1000f) {
            val kg: Float = UnitSystem.IMPERIAL.toKg(x)
            val resultLb: Float = UnitSystem.IMPERIAL.fromKg(kg)
            assertEquals("Failed for lb = $x", x, resultLb, 0.0f)
            x += 0.25f
        }
    }

    @Test
    fun testHundredKgToPounds() {
        val lbs = UnitSystem.IMPERIAL.fromKg(100f)
        assertEquals(220.46f, lbs, 0.0f)
    }

    @Test
    fun testMetricIdentityBothWays() {
        val testValues = listOf(0f, 10f, 61.23f, 100f, 250.5f)
        for (v in testValues) {
            assertEquals(v, UnitSystem.METRIC.fromKg(v), 0.0f)
            assertEquals(v, UnitSystem.METRIC.toKg(v), 0.0f)
            assertEquals(v, UnitSystem.METRIC.fromKg(UnitSystem.METRIC.toKg(v)), 0.0f)
        }
    }

    @Test
    fun testPoundsAdditionAfterKgRoundTrip() {
        val startLb = 135f
        val stepLb = 5f

        val startKg = UnitSystem.IMPERIAL.toKg(startLb)
        val stepKg = UnitSystem.IMPERIAL.toKg(stepLb)
        val nextKg = startKg + stepKg

        val resultLb = UnitSystem.IMPERIAL.fromKg(nextKg)
        assertEquals(140f, resultLb, 0.0f)
    }

    @Test
    fun testExerciseStepFor() {
        val exercise = Exercise(
            id = "e1",
            name = "Bench Press",
            category = Category.CHEST,
            equipment = Equipment.BARBELL,
            preferredTargetReps = 10,
            weightStepKg = 2.5f,
            weightStepLb = 5f
        )

        assertEquals(2.5f, exercise.stepFor(UnitSystem.METRIC), 0.0f)
        assertEquals(5f, exercise.stepFor(UnitSystem.IMPERIAL), 0.0f)
    }
}
