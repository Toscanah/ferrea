package com.ferrea.domain.mappers

import com.ferrea.useEnglishText
import com.ferrea.domain.formatter.FerreaGrammarFormatter
import com.ferrea.domain.units.UnitSystem
import com.ferrea.domain.model.StepScale
import com.ferrea.domain.model.StepTier
import com.ferrea.domain.model.progression.ProgressionCategory
import com.ferrea.domain.model.progression.ProgressionState
import com.ferrea.domain.model.progression.ProgressionSuggestion
import com.ferrea.domain.model.progression.MetricReason
import org.junit.Assert.assertEquals
import org.junit.Test

class ProgressionCategoryMapperTest {
    init {
        useEnglishText()
    }

    @Test
    fun testRepsOnlyReadyListText() {
        assertEquals("15 reps to" to "16 reps", MetricReason.Target(target = 16, lastBest = 15).toReadyListText())
        assertEquals("16 reps to" to "17 reps", MetricReason.GoalReached(cleared = 16, nextTarget = 17).toReadyListText())
        assertEquals("At ceiling" to "20 reps", MetricReason.AtCeiling(20).toReadyListText())
        assertEquals("1 rep to" to "2 reps", MetricReason.Target(target = 2, lastBest = 1).toReadyListText())
    }

    @Test
    fun testRepsOnlyBuildListText() {
        assertEquals("3 left" to "to 16 reps", MetricReason.Remaining(target = 16, repsLeft = 3).toBuildListText())
        assertEquals("1 left" to "to 13 reps", MetricReason.Target(target = 13, lastBest = 12).toBuildListText())
        assertEquals(3, MetricReason.Remaining(target = 16, repsLeft = 3).repsLeft())
    }

    private fun weightState(
        previous: Float = 60f,
        previousReps: Int = 8,
        next: Float = 60f,
        setsToday: Int = 0,
        repsAtNext: Int = 0,
        latest: Float = previous,
        suggestion: ProgressionSuggestion = ProgressionSuggestion.StartTracking(10)
    ) = ProgressionState(
        category = ProgressionCategory.BUILD_VOLUME,
        latestWeight = latest, latestReps = 12, latest1RM = 0f,
        previousWeight = previous, previousReps = previousReps, previous1RM = 0f,
        nextWeight = next, progressionSuggestion = suggestion,
        setsToday = setsToday, repsAtNextWeight = repsAtNext,
        daysCount = 2, bestWeight = 0f, bestReps = 0
    )

    @Test
    fun repsLeftCountAtTheNextWeightAndNeverGoNegative() {
        assertEquals(2, weightState().repsToTarget(10))
        // Mid-workout, a lighter set with 12 reps does not count toward 60kg.
        assertEquals(2, weightState(setsToday = 1, latest = 55f).repsToTarget(10))
        assertEquals(1, weightState(setsToday = 2, repsAtNext = 9).repsToTarget(10))
        // The target moved to a weight nothing has been logged at yet.
        assertEquals(10, weightState(previous = 57.5f, next = 60f).repsToTarget(10))
        assertEquals(0, weightState(setsToday = 1, repsAtNext = 12).repsToTarget(10))
    }

    @Test
    fun weightListTextsNeverStartFromZero() {
        assertEquals("60kg to" to "62.5kg", weightState(next = 62.5f).toWeightReadyListText(10, UnitSystem.METRIC))
        assertEquals(
            "60kg to" to "62.5kg",
            weightState(previous = 0f, next = 62.5f, latest = 60f).toWeightReadyListText(10, UnitSystem.METRIC)
        )
        val unweighted = weightState(previous = 0f, next = 0f)
        assertEquals("Target" to "10 reps", unweighted.toWeightReadyListText(10, UnitSystem.METRIC))
        assertEquals("2 left" to "to 10 reps", unweighted.toWeightBuildListText(10, UnitSystem.METRIC))
        assertEquals("2 left" to "at 60kg", weightState().toWeightBuildListText(10, UnitSystem.METRIC))
    }

    @Test
    fun aTargetClearedTodayStartsFromTheWeightClearedToday() {
        // Last session's reference was 210kg; today 215kg cleared the target, so 220kg is next.
        val cleared = weightState(
            previous = 210f, next = 220f, setsToday = 2, latest = 215f,
            suggestion = ProgressionSuggestion.GoalReached(nextWeight = 220f, targetReps = 10, weight = 215f)
        )
        assertEquals("215kg to" to "220kg", cleared.toWeightReadyListText(10, UnitSystem.METRIC))

        // Once the session ends, the same state reads from the reference as before.
        val finished = weightState(previous = 215f, next = 220f)
        assertEquals("215kg to" to "220kg", finished.toWeightReadyListText(10, UnitSystem.METRIC))
    }

    @Test
    fun testLibrarySummaryForRepsOnly() {
        assertEquals(
            "Reps only",
            FerreaGrammarFormatter.formatLibrarySummary(15, StepScale(base = 0f), UnitSystem.METRIC, isRepsOnly = true)
        )
    }

    @Test
    fun testLibrarySummaryWithOneStep() {
        assertEquals(
            "10 reps · 2.5kg step",
            FerreaGrammarFormatter.formatLibrarySummary(10, StepScale(base = 2.5f), UnitSystem.METRIC)
        )
        assertEquals(
            "1 rep · 5lb step",
            FerreaGrammarFormatter.formatLibrarySummary(1, StepScale(base = 5f), UnitSystem.IMPERIAL)
        )
    }

    @Test
    fun testLibrarySummaryWithOneStepChange() {
        assertEquals(
            "12 reps · 2kg step, then 2.5kg from 20kg",
            FerreaGrammarFormatter.formatLibrarySummary(
                12,
                StepScale(base = 2f, tiers = listOf(StepTier(from = 20f, step = 2.5f))),
                UnitSystem.METRIC
            )
        )
    }

    @Test
    fun testLibrarySummaryWithSeveralStepChanges() {
        assertEquals(
            "12 reps · step varies by weight",
            FerreaGrammarFormatter.formatLibrarySummary(
                12,
                StepScale(base = 2f, tiers = listOf(StepTier(20f, 2.5f), StepTier(40f, 5f))),
                UnitSystem.METRIC
            )
        )
    }

    @Test
    fun testLibrarySummaryIgnoresTiersThatDoNotChangeTheStep() {
        assertEquals(
            "10 reps · 2.5kg step",
            FerreaGrammarFormatter.formatLibrarySummary(
                10,
                StepScale(base = 2.5f, tiers = listOf(StepTier(from = 30f, step = 2.5f))),
                UnitSystem.METRIC
            )
        )
    }

    @Test
    fun testLibrarySummaryTierFromZeroReplacesTheBase() {
        assertEquals(
            "10 reps · 1kg step",
            FerreaGrammarFormatter.formatLibrarySummary(
                10,
                StepScale(base = 2.5f, tiers = listOf(StepTier(from = 0f, step = 1f))),
                UnitSystem.METRIC
            )
        )
    }

    @Test
    fun testStartTracking() {
        val suggestion = ProgressionSuggestion.StartTracking(targetReps = 10)
        val (title, body) = suggestion.toDisplayMessage(UnitSystem.METRIC)
        assertEquals("FIRST SESSION", title)
        assertEquals("Target: any weight × 10", body)
    }

    @Test
    fun testOverloadReady_MetricAndImperial() {
        val suggestion = ProgressionSuggestion.OverloadReady(targetReps = 8, nextWeight = 82.5f)
        val (titleMetric, bodyMetric) = suggestion.toDisplayMessage(UnitSystem.METRIC)
        assertEquals("NEW TARGET", titleMetric)
        assertEquals("Target: 82.5kg × 8", bodyMetric)

        val (titleImperial, bodyImperial) = suggestion.toDisplayMessage(UnitSystem.IMPERIAL)
        assertEquals("NEW TARGET", titleImperial)
        assertEquals("Target: 82.5lb × 8", bodyImperial)
    }

    @Test
    fun testGoalReached_MetricAndImperial() {
        val suggestion = ProgressionSuggestion.GoalReached(nextWeight = 82.5f, targetReps = 8, weight = 80f)
        val (titleMetric, bodyMetric) = suggestion.toDisplayMessage(UnitSystem.METRIC)
        assertEquals("GOAL REACHED", titleMetric)
        assertEquals("Cleared 80kg × 8 · Next 82.5kg × 8", bodyMetric)

        val (titleImperial, bodyImperial) = suggestion.toDisplayMessage(UnitSystem.IMPERIAL)
        assertEquals("GOAL REACHED", titleImperial)
        assertEquals("Cleared 80lb × 8 · Next 82.5lb × 8", bodyImperial)
    }

    @Test
    fun testBuildVolume_Overshoot() {
        val reason = ProgressionSuggestion.VolumeReason.Overshoot(targetReps = 8, nextWeight = 82.5f)
        val suggestion = ProgressionSuggestion.BuildVolume(reason)
        val (title, body) = suggestion.toDisplayMessage(UnitSystem.METRIC)
        assertEquals("SAME TARGET", title)
        assertEquals("Heavier weight kept · Target: 82.5kg × 8", body)
    }

    @Test
    fun testBuildVolume_RepsRemaining() {
        val reason = ProgressionSuggestion.VolumeReason.RepsRemaining(repsLeft = 2, targetReps = 8, weight = 80f)
        val suggestion = ProgressionSuggestion.BuildVolume(reason)
        val (title, body) = suggestion.toDisplayMessage(UnitSystem.METRIC)
        assertEquals("SAME TARGET", title)
        assertEquals("Best: 80kg × 6 · Target: 8 reps (2 remaining)", body)
    }

    @Test
    fun testBuildVolume_ShortOnReps() {
        val reason = ProgressionSuggestion.VolumeReason.ShortOnReps(repsShort = 2, targetReps = 8, nextWeight = 80f)
        val suggestion = ProgressionSuggestion.BuildVolume(reason)
        val (title, body) = suggestion.toDisplayMessage(UnitSystem.METRIC)
        assertEquals("SAME TARGET", title)
        assertEquals("2 reps short of last session · Target: 80kg × 8", body)
        val single = ProgressionSuggestion.BuildVolume(reason.copy(repsShort = 1)).toDisplayMessage(UnitSystem.IMPERIAL).second
        assertEquals("1 rep short of last session · Target: 80lb × 8", single)
    }

    @Test
    fun testBuildVolume_StandardTarget() {
        val reason = ProgressionSuggestion.VolumeReason.StandardTarget(targetReps = 10, nextWeight = 50f)
        val suggestion = ProgressionSuggestion.BuildVolume(reason)
        val (title, body) = suggestion.toDisplayMessage(UnitSystem.METRIC)
        assertEquals("SAME TARGET", title)
        assertEquals("Target: 50kg × 10", body)
    }

    @Test
    fun testRepsOnly_AllVariants() {
        val firstSession = ProgressionSuggestion.SingleMetric(MetricReason.FirstSession)
        assertEquals("FIRST SESSION" to "Target: as many as you can", firstSession.toDisplayMessage())

        val target = ProgressionSuggestion.SingleMetric(MetricReason.Target(target = 12, lastBest = 10))
        assertEquals("NEW TARGET" to "Best: 10 reps · Target: 12 reps", target.toDisplayMessage())

        val remaining = ProgressionSuggestion.SingleMetric(MetricReason.Remaining(target = 12, repsLeft = 3))
        assertEquals("SAME TARGET" to "Target: 12 reps (3 remaining)", remaining.toDisplayMessage())

        val goalReached = ProgressionSuggestion.SingleMetric(MetricReason.GoalReached(cleared = 12, nextTarget = 15))
        assertEquals("GOAL REACHED" to "Cleared 12 reps · Next 15 reps", goalReached.toDisplayMessage())

        val atCeiling = ProgressionSuggestion.SingleMetric(MetricReason.AtCeiling(ceiling = 20))
        assertEquals("AT CEILING" to "Target stays at 20 reps", atCeiling.toDisplayMessage())
    }

    @Test
    fun testChipText_weightStatesCarryTheUnit() {
        val overload = ProgressionSuggestion.OverloadReady(targetReps = 8, nextWeight = 82.5f)
        assertEquals("82.5kg", overload.toChipText(UnitSystem.METRIC))
        assertEquals("82.5lb", overload.toChipText(UnitSystem.IMPERIAL))

        val standard = ProgressionSuggestion.BuildVolume(ProgressionSuggestion.VolumeReason.StandardTarget(10, 50f))
        assertEquals("50kg", standard.toChipText(UnitSystem.METRIC))

        val shortOnReps = ProgressionSuggestion.BuildVolume(ProgressionSuggestion.VolumeReason.ShortOnReps(2, 8, 80f))
        assertEquals("80kg", shortOnReps.toChipText(UnitSystem.METRIC))
    }

    @Test
    fun testChipText_zeroWeightReadsAsReps() {
        val bodyweight = ProgressionSuggestion.BuildVolume(ProgressionSuggestion.VolumeReason.StandardTarget(10, 0f))
        assertEquals("10 reps", bodyweight.toChipText(UnitSystem.METRIC))
    }

    @Test
    fun testChipText_progressStatesLeaveTheDefault() {
        val goal = ProgressionSuggestion.GoalReached(nextWeight = 82.5f, targetReps = 8, weight = 80f)
        assertEquals("82.5kg", goal.toChipText(UnitSystem.METRIC, repsAtNextWeight = 0))
        assertEquals(null, goal.toChipText(UnitSystem.METRIC, repsAtNextWeight = 3))

        val remaining = ProgressionSuggestion.BuildVolume(ProgressionSuggestion.VolumeReason.RepsRemaining(2, 8, 80f))
        assertEquals(null, remaining.toChipText(UnitSystem.METRIC))
        assertEquals(null, ProgressionSuggestion.SingleMetric(MetricReason.Remaining(target = 12, repsLeft = 3)).toChipText(UnitSystem.METRIC))
        assertEquals(null, ProgressionSuggestion.StartTracking(10).toChipText(UnitSystem.METRIC))
    }

    @Test
    fun testChipText_repsOnlyAlwaysSaysReps() {
        assertEquals("15 reps", ProgressionSuggestion.SingleMetric(MetricReason.GoalReached(cleared = 12, nextTarget = 15)).toChipText(UnitSystem.METRIC))
        assertEquals("1 rep", ProgressionSuggestion.SingleMetric(MetricReason.Target(target = 1, lastBest = 0)).toChipText(UnitSystem.METRIC))
        assertEquals("Max reps", ProgressionSuggestion.SingleMetric(MetricReason.FirstSession).toChipText(UnitSystem.METRIC))
    }

    @Test
    fun testGoalReached_countsRepsAtTheNextWeight() {
        val goal = ProgressionSuggestion.GoalReached(nextWeight = 82.5f, targetReps = 8, weight = 80f)
        assertEquals("Cleared 80kg × 8 · Next 82.5kg × 8", goal.toDisplayMessage(UnitSystem.METRIC).second)
        assertEquals("Cleared 80kg × 8 · Next 82.5kg × 8 (5 remaining)", goal.toDisplayMessage(UnitSystem.METRIC, repsAtNextWeight = 3).second)
        assertEquals("Cleared 80kg × 8 · Next 82.5kg × 8", goal.toDisplayMessage(UnitSystem.METRIC, repsAtNextWeight = 8).second)
    }
}
