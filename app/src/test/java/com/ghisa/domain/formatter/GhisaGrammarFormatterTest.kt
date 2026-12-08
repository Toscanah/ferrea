package com.ghisa.domain.formatter

import com.ghisa.useEnglishText
import com.ghisa.domain.text.Count
import com.ghisa.domain.units.UnitSystem
import org.junit.Assert.assertEquals
import org.junit.Test

class GhisaGrammarFormatterTest {
    init {
        useEnglishText()
    }

    @Test
    fun `reps use the singular for one`() {
        assertEquals("1 rep", GhisaGrammarFormatter.formatReps(1))
        assertEquals("8 reps", GhisaGrammarFormatter.formatReps(8))
        assertEquals("0 reps", GhisaGrammarFormatter.formatReps(0))
    }

    @Test
    fun `counts use the singular for one`() {
        assertEquals("1 set", GhisaGrammarFormatter.formatCount(1, Count.SETS))
        assertEquals("3 sets", GhisaGrammarFormatter.formatCount(3, Count.SETS))
        assertEquals("1 session", GhisaGrammarFormatter.formatCount(1, Count.SESSIONS))
    }

    @Test
    fun `weightless single rep reads correctly everywhere`() {
        assertEquals("1 rep", GhisaGrammarFormatter.formatSetCompact(0f, 1, UnitSystem.METRIC))
        assertEquals("Set 2, 1 rep", GhisaGrammarFormatter.describeSet(0f, 1, UnitSystem.METRIC, 2))
        assertEquals(
            "Last: 1 rep",
            GhisaGrammarFormatter.formatLastSessionHeader(
                hasHistory = true,
                weight = 0f,
                reps = 1,
                unit = UnitSystem.METRIC,
                isRepsOnly = true
            )
        )
    }
}
