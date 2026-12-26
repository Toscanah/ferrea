package com.ferrea.domain.stats

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** The guide at the top of the export: it says what the app does, with the app's own numbers. */
class StatsExportGuideTest {

    private val text = StatsExportGuide.howFerreaWorks.joinToString("\n")

    @Test
    fun theRulesQuoteTheEnginesOwnNumbers() {
        val rules = StatsExportGuide.rules()
        assertEquals(4L, rules["session_gap_hours"])
        assertEquals(25, rules["deload_skip_drop_percent"])
        assertEquals(14L, rules["deload_skip_window_days"])
        assertEquals(5, rules["timed_step_seconds"])
        assertEquals(120, rules["default_timed_ceiling_seconds"])
        assertEquals("max(target_reps / 2, 3)", rules["working_set_min_reps"])
    }

    @Test
    fun theTextCoversEveryModeAndTheKeyRules() {
        listOf("WEIGHT_REPS", "REPS_ONLY", "TIMED", "duration_seconds", "never prescribes",
            "heavy single", "NEW_TARGET", "SAME_TARGET", "TARGET_CLEARED_TODAY", "deload", "Warm-up",
            "plateau_threshold_sessions", "partial").forEach {
            assertTrue("missing: $it", text.contains(it))
        }
        assertTrue(text.contains("4 hours"))
        assertTrue(text.contains("25%"))
        assertTrue(text.contains("14 days"))
    }

    @Test
    fun theFieldGuideNamesTheNonObviousFields() {
        listOf("set", "status", "current_target", "est_1rm_now", "is_plateau", "all_time_best", "lifetime_tonnage")
            .forEach { assertTrue("missing field: $it", it in StatsExportGuide.fieldGuide) }
    }

    @Test
    fun noLineIsBlank() {
        assertTrue(StatsExportGuide.howFerreaWorks.all { it.isNotBlank() })
        assertTrue(StatsExportGuide.fieldGuide.values.all { it.isNotBlank() })
    }
}
