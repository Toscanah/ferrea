package com.ferrea.core.validation

import com.ferrea.domain.progression.WorkoutMathEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.util.Locale

class InputValidationTest {

    @Test
    fun testValidRepsInput() {
        assertEquals("0", InputValidation.validateRepsInput("0"))
        assertEquals("8", InputValidation.validateRepsInput("8"))
        assertEquals("12", InputValidation.validateRepsInput("12"))
        assertEquals("", InputValidation.validateRepsInput(""))
    }

    @Test
    fun testNonNumericRepsInputFiltered() {
        assertEquals("8", InputValidation.validateRepsInput("8reps"))
        assertEquals("5", InputValidation.validateRepsInput("-5"))
    }

    @Test
    fun testExcessiveRepsInputRejected() {
        assertNull(InputValidation.validateRepsInput("100"))
        assertNull(InputValidation.validateRepsInput("999"))
        assertNull(InputValidation.validateRepsInput("12.5"))
    }

    @Test
    fun testValidWeightInput() {
        assertEquals("0", InputValidation.validateWeightInput("0"))
        assertEquals("22.5", InputValidation.validateWeightInput("22.5"))
        assertEquals("100", InputValidation.validateWeightInput("100"))
        assertEquals("999.999", InputValidation.validateWeightInput("999.999"))
        assertEquals("", InputValidation.validateWeightInput(""))
        assertEquals(".", InputValidation.validateWeightInput("."))
    }

    @Test
    fun testNonNumericWeightInputFiltered() {
        assertEquals("100", InputValidation.validateWeightInput("100kg"))
        assertEquals("50.5", InputValidation.validateWeightInput("$50.5"))
    }

    @Test
    fun testCommaWeightInputBecomesDot() {
        assertEquals("2.5", InputValidation.validateWeightInput("2,5"))
        assertNull(InputValidation.validateWeightInput("1,2.3"))
    }

    @Test
    fun testParseDecimalInputAcceptsBothSeparators() {
        assertEquals(2.5f, parseDecimalInput("2,5"))
        assertEquals(2.5f, parseDecimalInput("2.5"))
        assertNull(parseDecimalInput("abc"))
    }

    @Test
    fun testWeightInputFormatIgnoresLocale() {
        val original = Locale.getDefault()
        Locale.setDefault(Locale.ITALY)
        try {
            assertEquals("2,5", WorkoutMathEngine.formatWeight(2.5f))
            assertEquals("2.5", WorkoutMathEngine.formatWeightInput(2.5f))
        } finally {
            Locale.setDefault(original)
        }
    }

    @Test
    fun testMultipleDecimalsWeightInputRejected() {
        assertNull(InputValidation.validateWeightInput("12.3.4"))
        assertNull(InputValidation.validateWeightInput("10..5"))
    }

    @Test
    fun testFourDigitIntegerWeightInputRejected() {
        assertNull(InputValidation.validateWeightInput("1000"))
        assertNull(InputValidation.validateWeightInput("1234.5"))
    }

    @Test
    fun testParseDecimalInput() {
        assertEquals(62.5f, parseDecimalInput("62,5")!!, 0.001f)
        assertEquals(62.5f, parseDecimalInput("62.5")!!, 0.001f)
        assertNull(parseDecimalInput(""))
        assertNull(parseDecimalInput("abc"))
    }
}
