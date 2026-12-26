package com.ferrea.domain.progression

import com.ferrea.data.local.datastore.AppSettings
import com.ferrea.domain.model.Category
import com.ferrea.domain.model.Equipment
import com.ferrea.domain.model.Exercise
import com.ferrea.domain.model.ExerciseSet
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WorkoutRecommendationEngineTest {
    private val day = 24L * 60 * 60 * 1000
    private val now = 2_000_000_000_000L
    private var nextId = 1L

    private fun exercise(id: String, archived: Boolean = false) = Exercise(
        id = id, name = id, category = Category.CHEST, equipment = Equipment.BARBELL,
        preferredTargetReps = 8, isArchived = archived
    )

    /** One session [daysAgo] days back, with the exercises in the order given, a few minutes apart. */
    private fun session(daysAgo: Int, vararg ids: String): List<ExerciseSet> =
        ids.mapIndexed { i, id ->
            ExerciseSet(id = nextId++, exerciseId = id, reps = 8, weight = 50f, note = "",
                timestamp = now - daysAgo * day + i * 10 * 60_000L)
        }

    private fun suggest(sets: List<ExerciseSet>, exercises: List<Exercise>, limit: Int = 3): List<String> =
        WorkoutRecommendationEngine.getSuggestedExercises(
            sets, exercises, now, AppSettings(suggestedLimit = limit)
        ).map { it.id }

    private val all = listOf("a", "b", "c", "d").map { exercise(it) }

    @Test
    fun noHistoryGivesNoSuggestions() {
        assertTrue(suggest(emptyList(), all).isEmpty())
    }

    @Test
    fun newSessionSuggestsTheUsualStarter() {
        val sets = session(10, "a", "b") + session(7, "a", "c") + session(3, "b", "a")
        assertEquals("a", suggest(sets, all).first())
    }

    @Test
    fun aRecentRoutineChangeOutweighsAnOlderHabit() {
        // Five old sessions started with "a"; the last four started with "b". Plain counts would say "a".
        val old = (20..40 step 5).flatMap { session(it, "a", "c") }
        val recent = (1..4).flatMap { session(it, "b", "c") }
        assertEquals("b", suggest(old + recent, all).first())
    }

    @Test
    fun activeSessionSuggestsWhatFollowedInThePast() {
        val sets = session(10, "a", "b", "c") + session(6, "a", "b", "c") + session(2, "a", "d", "c") +
            // today: "a" then "b" so far (active: last set a few minutes ago)
            listOf(
                ExerciseSet(id = nextId++, exerciseId = "a", reps = 8, weight = 50f, note = "", timestamp = now - 40 * 60_000L),
                ExerciseSet(id = nextId++, exerciseId = "b", reps = 8, weight = 50f, note = "", timestamp = now - 20 * 60_000L)
            )
        val result = suggest(sets, all)
        assertEquals("c", result.first())
        assertTrue("a" !in result && "b" !in result)
    }

    @Test
    fun archivedExercisesAreNeverSuggested() {
        val exercises = listOf(exercise("a", archived = true), exercise("b"), exercise("c"))
        val sets = session(10, "a", "b") + session(7, "a", "c") + session(3, "a", "b")
        assertTrue("a" !in suggest(sets, exercises))
    }

    @Test
    fun archivedExercisesDoNotTakeASlotFromTheLimit() {
        // "a" and "b" are the top two starters, but archived: the limit of 2 is still filled from the rest.
        val exercises = listOf(exercise("a", true), exercise("b", true), exercise("c"), exercise("d"))
        val sets = session(12, "a") + session(10, "a") + session(8, "b") + session(6, "b") + session(4, "c") + session(2, "d")
        assertEquals(listOf("c", "d").toSet(), suggest(sets, exercises, limit = 2).toSet())
    }

    @Test
    fun aRotationSuggestsTheNextDayOfTheCycle() {
        // a, b, a, b ... newest is "a" (a push day): plain frequency says "a" again, the rotation says "b".
        val sets = listOf("b", "a", "b", "a", "b", "a", "b", "a").withIndex().flatMap { (i, starter) ->
            session(8 - i + 1, starter, "c")
        }
        assertEquals("b", suggest(sets, all).first())
    }

    // An exercise with no history counts as one step of unknown content: the suggestions look one further.

    private val gym = listOf("shrugs", "close", "wide", "pushdown", "fly", "squat", "abs").map { exercise(it) }

    /** Three arm days, and more frequent leg days that would win on counts alone. */
    private fun habit(): List<ExerciseSet> =
        (1..3).flatMap { session(it * 7, "shrugs", "close", "pushdown", "fly") } +
            (1..6).flatMap { session(it, "squat", "abs") }

    /** The session in progress: its last set was a few minutes ago. */
    private fun today(vararg ids: String): List<ExerciseSet> = ids.mapIndexed { i, id ->
        ExerciseSet(id = nextId++, exerciseId = id, reps = 8, weight = 50f, note = "",
            timestamp = now - (ids.size - i) * 10 * 60_000L)
    }

    @Test
    fun afterANewExerciseTheOneTwoStepsOnComesFirst() {
        val result = suggest(habit() + today("shrugs", "wide"), gym)

        // The usual one for the skipped step stays second.
        assertEquals(listOf("pushdown", "close"), result.take(2))
    }

    @Test
    fun theKindOfTheNewExerciseDoesNotMatter() {
        val legs = gym.map { if (it.id == "wide") it.copy(category = Category.LEGS) else it }

        assertEquals("pushdown", suggest(habit() + today("shrugs", "wide"), legs).first())
    }

    @Test
    fun theSessionGoesOnMatchingAfterTheNewExercise() {
        val result = suggest(habit() + today("shrugs", "wide", "pushdown"), gym)

        assertEquals("fly", result.first())
    }

    @Test
    fun aNewExerciseThatOpensASessionLooksAtWhatCameSecond() {
        val sets = (1..3).flatMap { session(it * 7, "close", "pushdown") } + today("wide")

        assertEquals(listOf("pushdown", "close"), suggest(sets, gym).take(2))
    }
}
