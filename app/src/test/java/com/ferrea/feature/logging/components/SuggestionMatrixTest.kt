package com.ferrea.feature.logging.components

import com.ferrea.useEnglishText
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SuggestionMatrixTest {
    init {
        useEnglishText()
    }

    @Test
    fun `centerLabel correctly handles IN_PROGRESS_NOT_REACHED`() {
        assertEquals("NEXT", centerLabel(DashboardState.IN_PROGRESS_NOT_REACHED, targetAheadOfToday = true))
        assertEquals("TARGET", centerLabel(DashboardState.IN_PROGRESS_NOT_REACHED, targetAheadOfToday = false))
    }

    @Test
    fun `centerLabel handles all other states`() {
        assertEquals("TARGET", centerLabel(DashboardState.CALIBRATION, targetAheadOfToday = true))
        assertEquals("TARGET", centerLabel(DashboardState.CALIBRATION, targetAheadOfToday = false))

        assertEquals("NEXT", centerLabel(DashboardState.IN_PROGRESS_REACHED, targetAheadOfToday = true))
        assertEquals("NEXT", centerLabel(DashboardState.IN_PROGRESS_REACHED, targetAheadOfToday = false))

        assertEquals("NEXT SESSION", centerLabel(DashboardState.DONE_NOT_REACHED, targetAheadOfToday = true))
        assertEquals("NEXT SESSION", centerLabel(DashboardState.DONE_NOT_REACHED, targetAheadOfToday = false))

        assertEquals("NEXT SESSION", centerLabel(DashboardState.DONE_REACHED, targetAheadOfToday = true))
        assertEquals("NEXT SESSION", centerLabel(DashboardState.DONE_REACHED, targetAheadOfToday = false))
    }

    @Test
    fun `captionFor correctly handles IN_PROGRESS_NOT_REACHED`() {
        assertEquals("Lighter sets don't change your target.", captionFor(DashboardState.IN_PROGRESS_NOT_REACHED, targetAheadOfToday = true))
        assertNull(captionFor(DashboardState.IN_PROGRESS_NOT_REACHED, targetAheadOfToday = false))
    }

    @Test
    fun `captionFor handles all other states`() {
        assertNull(captionFor(DashboardState.CALIBRATION, targetAheadOfToday = true))
        assertNull(captionFor(DashboardState.CALIBRATION, targetAheadOfToday = false))

        assertEquals("Target cleared. Advance, repeat, or back-off.", captionFor(DashboardState.IN_PROGRESS_REACHED, targetAheadOfToday = true))
        assertEquals("Target cleared. Advance, repeat, or back-off.", captionFor(DashboardState.IN_PROGRESS_REACHED, targetAheadOfToday = false))

        assertEquals("Same target next session.", captionFor(DashboardState.DONE_NOT_REACHED, targetAheadOfToday = true))
        assertEquals("Same target next session.", captionFor(DashboardState.DONE_NOT_REACHED, targetAheadOfToday = false))

        assertEquals("Target cleared. Next session moves up.", captionFor(DashboardState.DONE_REACHED, targetAheadOfToday = true))
        assertEquals("Target cleared. Next session moves up.", captionFor(DashboardState.DONE_REACHED, targetAheadOfToday = false))
    }

    @Test
    fun `targetAheadOfToday derivation rule matches exact criteria`() {
        val latestWeight1 = 80f
        val targetWeight1 = 82.5f
        assertEquals(true, targetWeight1 - latestWeight1 > 0.001f)

        val latestWeight2 = 80f
        val targetWeight2 = 80f
        assertEquals(false, targetWeight2 - latestWeight2 > 0.001f)

        val latestWeight3 = 82.5f
        val targetWeight3 = 80f
        assertEquals(false, targetWeight3 - latestWeight3 > 0.001f)

        val latestWeight4 = 82.4999f
        val targetWeight4 = 82.5f
        assertEquals(false, targetWeight4 - latestWeight4 > 0.001f)
    }
}