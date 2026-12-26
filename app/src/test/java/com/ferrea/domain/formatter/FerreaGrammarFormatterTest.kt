package com.ferrea.domain.formatter

import com.ferrea.useEnglishText
import com.ferrea.domain.text.Count
import com.ferrea.domain.units.UnitSystem
import org.junit.Assert.assertEquals
import org.junit.Test

class FerreaGrammarFormatterTest {
    init {
        useEnglishText()
    }

    @Test
    fun `reps use the singular for one`() {
        assertEquals("1 rep", FerreaGrammarFormatter.formatReps(1))
        assertEquals("8 reps", FerreaGrammarFormatter.formatReps(8))
        assertEquals("0 reps", FerreaGrammarFormatter.formatReps(0))
    }

    @Test
    fun `counts use the singular for one`() {
        assertEquals("1 set", FerreaGrammarFormatter.formatCount(1, Count.SETS))
        assertEquals("3 sets", FerreaGrammarFormatter.formatCount(3, Count.SETS))
        assertEquals("1 session", FerreaGrammarFormatter.formatCount(1, Count.SESSIONS))
    }

    @Test
    fun `weightless single rep reads correctly everywhere`() {
        assertEquals("1 rep", FerreaGrammarFormatter.formatSetCompact(0f, 1, UnitSystem.METRIC))
        assertEquals("Set 2, 1 rep", FerreaGrammarFormatter.describeSet(0f, 1, UnitSystem.METRIC, 2))
        assertEquals(
            "Last: 1 rep",
            FerreaGrammarFormatter.formatLastSessionHeader(
                hasHistory = true,
                weight = 0f,
                reps = 1,
                unit = UnitSystem.METRIC,
                isRepsOnly = true
            )
        )
    }
}
