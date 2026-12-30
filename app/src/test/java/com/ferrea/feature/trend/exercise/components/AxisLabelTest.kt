package com.ferrea.feature.trend.exercise.components

import com.ferrea.domain.text.Words
import java.util.Locale
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

class AxisLabelTest {
    private val previousLocale = Words.numberLocale

    @Before
    fun useEnglishNumbers() {
        Words.numberLocale = { Locale.US }
    }

    @After
    fun restoreLocale() {
        Words.numberLocale = previousLocale
    }

    @Test
    fun `a line between whole numbers keeps its decimals`() {
        assertEquals("62.5kg", formatAxisLabel(62.5f, "kg"))
        assertEquals("65kg", formatAxisLabel(65f, "kg"))
        assertEquals("0.5kg", formatAxisLabel(0.5f, "kg"))
    }

    @Test
    fun `thousands are shortened without losing digits`() {
        assertEquals("1k kg", formatAxisLabel(1000f, "kg"))
        assertEquals("1.25k kg", formatAxisLabel(1250f, "kg"))
        assertEquals("1.5k", formatAxisLabel(1500f, ""))
    }

    @Test
    fun `decimals use the phone's separator`() {
        Words.numberLocale = { Locale.ITALY }
        assertEquals("62,5kg", formatAxisLabel(62.5f, "kg"))
        assertEquals("1,5k kg", formatAxisLabel(1500f, "kg"))
    }
}
