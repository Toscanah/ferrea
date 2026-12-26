package com.ferrea.core.ui.utils

import androidx.compose.ui.unit.Density
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import com.ferrea.domain.progression.WorkoutMathEngine

class GraphMathHelperTest {

    @Test
    fun `nice ticks - normal range 77_4 to 96_2`() {
        val data = listOf(77.4f, 96.2f)
        val bounds = GraphMathHelper.calculateAxisBounds(data, isIntegerMode = false)
        // Range is 96.2 - 77.4 = 18.8
        // rough step = 18.8 / 4 = 4.7. nice mantissa for 4.7 is 5. pow10 is 1. step = 5f
        // axisMin = floor(77.4/5)*5 = 75f
        // axisMax = ceil(96.2/5)*5 = 100f
        // rawMin - axisMin = 77.4 - 75 = 2.4. (2.4 < 0.5) is false.
        // axisMax - rawMax = 100 - 96.2 = 3.8. (3.8 < 0.5) is false.
        assertEquals(5f, bounds.step, 0.001f)
        assertEquals(75f, bounds.min, 0.001f)
        assertEquals(100f, bounds.max, 0.001f)
        assertEquals(5, bounds.stepsCount)
    }

    @Test
    fun `nice ticks - flat series`() {
        val data = listOf(100f, 100f)
        val bounds = GraphMathHelper.calculateAxisBounds(data, isIntegerMode = false)
        // Range 0. step defaults to 1f (since range == 0 passed as 1f, roughStep = 1/4 = 0.25 -> step = 0.25 but wait, let's see)
        // if range 1f: 1/4 = 0.25 -> k=-1, pow10=0.1, mantissa=2.5 -> step = 0.25
        // axisMin = floor(100/0.25)*0.25 = 100
        // axisMax = ceil(100/0.25)*0.25 = 100
        // rawMin - axisMin = 0 < 0.025 -> axisMin -= 0.25 = 99.75
        // axisMax - rawMax = 0 < 0.025 -> axisMax += 0.25 = 100.25
        assertEquals(0.25f, bounds.step, 0.001f)
        assertEquals(99.75f, bounds.min, 0.001f)
        assertEquals(100.25f, bounds.max, 0.001f)
    }

    @Test
    fun `nice ticks - small reps range 6 to 12`() {
        val data = listOf(6f, 12f)
        val bounds = GraphMathHelper.calculateAxisBounds(data, isIntegerMode = true)
        // Range 6. rough step = 6/4 = 1.5. isIntegerMode = true, so mantissa 1.5 goes to 2f. step = 2f
        // axisMin = floor(6/2)*2 = 6f
        // axisMax = ceil(12/2)*2 = 12f
        // rawMin - axisMin = 0 < 0.2 -> axisMin -= 2f = 4f
        // axisMax - rawMax = 0 < 0.2 -> axisMax += 2f = 14f
        assertEquals(2f, bounds.step, 0.001f)
        assertEquals(4f, bounds.min, 0.001f)
        assertEquals(14f, bounds.max, 0.001f)
    }

    @Test
    fun `nice ticks - large volume 4200 to 9800`() {
        val data = listOf(4200f, 9800f)
        val bounds = GraphMathHelper.calculateAxisBounds(data, isIntegerMode = false)
        // Range 5600. rough = 1400. log=3, k=3, pow10=1000. mantissa=1.4 -> 2. step = 2000
        // min = 4000
        // max = 10000
        assertEquals(2000f, bounds.step, 0.001f)
        assertEquals(4000f, bounds.min, 0.001f)
        assertEquals(10000f, bounds.max, 0.001f)
    }

    @Test
    fun `nice ticks - values that are never negative get no negative axis`() {
        val flat = GraphMathHelper.calculateAxisBounds(listOf(0f, 0f), isIntegerMode = false)
        assertEquals(0f, flat.min, 0f)
        assertEquals(0.25f, flat.max, 0.001f)
        assertEquals(1, flat.stepsCount)

        val rising = GraphMathHelper.calculateAxisBounds(listOf(0f, 100f), isIntegerMode = false)
        assertEquals(0f, rising.min, 0f)

        // Negative values still get room below them.
        assertEquals(-4f, GraphMathHelper.calculateAxisBounds(listOf(-3f, 3f), isIntegerMode = true).min, 0.001f)
    }

    @Test
    fun `index at x helper - inside bounds`() {
        val density = Density(1f) // 1dp = 1px
        // labelWidth = 40, gap = 8 -> padding = 48
        // totalWidth = 148 -> graphWidth = 100
        // dataSize = 3 -> stepX = 50
        // Point 0 = 48
        // Point 1 = 98
        // Point 2 = 148

        // Near Point 1
        val indexTap = GraphMathHelper.getPointIndexAtX(100f, 148f, 3, density, true)
        assertEquals(1, indexTap)

        // Drag out of bounds (left)
        val indexDragLeft = GraphMathHelper.getPointIndexAtX(10f, 148f, 3, density, false)
        assertEquals(0, indexDragLeft)

        // Tap out of bounds (left)
        val indexTapLeft = GraphMathHelper.getPointIndexAtX(10f, 148f, 3, density, true)
        assertNull(indexTapLeft)

        // Drag out of bounds (right)
        val indexDragRight = GraphMathHelper.getPointIndexAtX(200f, 148f, 3, density, false)
        assertEquals(2, indexDragRight)
    }

    @Test
    fun `formatEstimate formatting`() {
        assertEquals("96.2", WorkoutMathEngine.formatEstimate(96.225f))
        assertEquals("100", WorkoutMathEngine.formatEstimate(100.0f))
        assertEquals("0", WorkoutMathEngine.formatEstimate(0.04f))
    }
}
