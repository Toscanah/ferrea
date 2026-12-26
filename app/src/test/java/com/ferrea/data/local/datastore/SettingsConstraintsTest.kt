package com.ferrea.data.local.datastore

import com.ferrea.domain.progression.OneRepMaxFormula
import org.junit.Assert.assertEquals
import org.junit.Test

class SettingsConstraintsTest {

    @Test
    fun testValidSettingsUnchanged() {
        val validSettings = AppSettings(
            plateauThreshold = 4,
            matrixSpread = 1,
            graphDepth = 10,
            suggestedLimit = 4,
            formulaModel = OneRepMaxFormula.EPLEY
        )

        val constrained = validSettings.constrained()
        assertEquals(validSettings, constrained)
    }

    @Test
    fun testBelowMinimumConstraintsCoerced() {
        val invalidSettings = AppSettings(
            plateauThreshold = -5,
            matrixSpread = -1,
            graphDepth = 0,
            suggestedLimit = -2,
            formulaModel = OneRepMaxFormula.EPLEY
        )

        val constrained = invalidSettings.constrained()

        assertEquals(SettingsLimits.plateauThreshold.first, constrained.plateauThreshold)
        assertEquals(SettingsLimits.matrixSpread.first, constrained.matrixSpread)
        assertEquals(SettingsLimits.graphDepth.first, constrained.graphDepth)
        assertEquals(SettingsLimits.suggestedLimit.first, constrained.suggestedLimit)
        assertEquals(OneRepMaxFormula.EPLEY, constrained.formulaModel)
    }

    @Test
    fun testAboveMaximumConstraintsCoerced() {
        val invalidSettings = AppSettings(
            plateauThreshold = 999,
            matrixSpread = 50,
            graphDepth = 500,
            suggestedLimit = 100
        )

        val constrained = invalidSettings.constrained()

        assertEquals(SettingsLimits.plateauThreshold.last, constrained.plateauThreshold)
        assertEquals(SettingsLimits.matrixSpread.last, constrained.matrixSpread)
        assertEquals(SettingsLimits.graphDepth.last, constrained.graphDepth)
        assertEquals(SettingsLimits.suggestedLimit.last, constrained.suggestedLimit)
    }

    @Test
    fun testOneRepMaxFormulaFromStringMigration() {
        assertEquals(OneRepMaxFormula.EPLEY, OneRepMaxFormula.fromString("EPLEY"))
        assertEquals(OneRepMaxFormula.BRZYCKI, OneRepMaxFormula.fromString("BRZYCKI"))
        assertEquals(OneRepMaxFormula.LANDER, OneRepMaxFormula.fromString("LANDER"))

        assertEquals(OneRepMaxFormula.EPLEY, OneRepMaxFormula.fromString("Epley"))
        assertEquals(OneRepMaxFormula.BRZYCKI, OneRepMaxFormula.fromString("Brzycki"))
        assertEquals(OneRepMaxFormula.LANDER, OneRepMaxFormula.fromString("Lander"))

        assertEquals(OneRepMaxFormula.EPLEY, OneRepMaxFormula.fromString(null))
        assertEquals(OneRepMaxFormula.EPLEY, OneRepMaxFormula.fromString("Unknown"))
    }
}
