package com.ferrea.domain.search

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ExerciseSearchTest {

    private fun matches(name: String, query: String) = ExerciseSearch.matches(name, query)

    @Test
    fun blankQueryMatchesEverything() {
        assertTrue(matches("Barbell Bench Press", ""))
        assertTrue(matches("Barbell Bench Press", "   "))
    }

    @Test
    fun trailingAndExtraSpacesDoNotBreakTheSearch() {
        assertTrue(matches("Barbell Bench Press", "bench "))
        assertTrue(matches("Barbell Bench Press", " bench"))
        assertTrue(matches("Barbell Bench Press", "bench   press "))
    }

    @Test
    fun caseAndAccentsAreIgnored() {
        assertTrue(matches("Barbell Bench Press", "BENCH"))
        assertTrue(matches("Pull-up", "pull up"))
        assertTrue(matches("Crème Curl", "creme"))
    }

    @Test
    fun wordsCanComeInAnyOrder() {
        assertTrue(matches("Barbell Bench Press", "press bench"))
        assertTrue(matches("Machine Leg Extension", "extension machine"))
    }

    @Test
    fun everyWordMustMatch() {
        assertFalse(matches("Barbell Bench Press", "bench squat"))
    }

    @Test
    fun aSmallTypoStillFindsTheExercise() {
        assertTrue(matches("Barbell Bench Press", "benhc"))
        assertTrue(matches("Barbell Bench Press", "bnch"))
        assertTrue(matches("Barbell Bench Press", "barbel"))
        assertTrue(matches("Dumbbell Romanian Deadlift", "romainan"))
        assertTrue(matches("Machine Leg Extension", "legg extention"))
    }

    @Test
    fun aHalfTypedWordWithATypoStillMatches() {
        assertTrue(matches("Dumbbell Romanian Deadlift", "romaina"))
    }

    @Test
    fun shortWordsMustMatchExactly() {
        assertFalse(matches("Barbell Bench Press", "bnh"))
        assertFalse(matches("Machine Leg Extension", "lag"))
    }

    @Test
    fun unrelatedWordsDoNotMatch() {
        assertFalse(matches("Barbell Bench Press", "squat"))
        assertFalse(matches("Machine Leg Extension", "curl"))
    }

    @Test
    fun distanceCountsASwapAsOneEdit() {
        assertEquals(1, ExerciseSearch.distance("bench", "benhc"))
        assertEquals(1, ExerciseSearch.distance("press", "pres"))
        assertEquals(2, ExerciseSearch.distance("press", "prssx"))
    }
}
