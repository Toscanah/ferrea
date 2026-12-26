package com.ferrea.domain.mappers

import com.ferrea.XmlPhrases
import com.ferrea.domain.model.progression.MetricReason
import com.ferrea.domain.model.progression.MetricUnit
import com.ferrea.domain.model.progression.ProgressionSuggestion
import com.ferrea.domain.model.progression.ProgressionSuggestion.BuildVolume
import com.ferrea.domain.model.progression.ProgressionSuggestion.SingleMetric
import com.ferrea.domain.model.progression.ProgressionSuggestion.VolumeReason
import com.ferrea.domain.text.Words
import com.ferrea.domain.units.UnitSystem
import com.ferrea.useEnglishText
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

class StatusCardTextTest {

    @Before
    fun english() = useEnglishText()

    @After
    fun backToEnglish() = useEnglishText()

    private fun ProgressionSuggestion.card() = toStatusCard(UnitSystem.METRIC)

    @Test
    fun `a weight exercise shows its target as the value`() {
        assertEquals(
            StatusCardText("First session", "12 reps", "With any weight."),
            ProgressionSuggestion.StartTracking(12).card()
        )
        assertEquals(
            StatusCardText("New target", "45kg × 12"),
            ProgressionSuggestion.OverloadReady(targetReps = 12, nextWeight = 45f).card()
        )
        assertEquals(
            StatusCardText("Same target", "45kg × 12"),
            BuildVolume(VolumeReason.StandardTarget(12, 45f)).card()
        )
    }

    @Test
    fun `reasons that matter while training stay off the card`() {
        val same = StatusCardText("Same target", "45kg × 12")
        assertEquals(same, BuildVolume(VolumeReason.Overshoot(12, 45f)).card())
        assertEquals(same, BuildVolume(VolumeReason.ShortOnReps(repsShort = 2, targetReps = 12, nextWeight = 45f)).card())
    }

    @Test
    fun `reps still missing and a lighter session are the only extra lines`() {
        assertEquals(
            StatusCardText("Same target", "45kg × 12", "2 reps to go."),
            BuildVolume(VolumeReason.RepsRemaining(repsLeft = 2, targetReps = 12, weight = 45f)).card()
        )
        assertEquals(
            StatusCardText("New target", "45kg × 12", "Last session was lighter."),
            ProgressionSuggestion.OverloadReady(12, 45f, lighterSessionSkipped = true).card()
        )
        assertEquals(
            StatusCardText("Same target", "45kg × 12", "Last session was lighter."),
            BuildVolume(VolumeReason.StandardTarget(12, 45f), lighterSessionSkipped = true).card()
        )
    }

    @Test
    fun `after a cleared target the value is the next one and the title says so`() {
        assertEquals(
            StatusCardText("Next target", "47.5kg × 12", "Cleared today."),
            ProgressionSuggestion.GoalReached(nextWeight = 47.5f, targetReps = 12, weight = 45f).card()
        )
        assertEquals(
            StatusCardText("Next target", "15 reps", "Cleared today."),
            SingleMetric(MetricReason.GoalReached(cleared = 14, nextTarget = 15)).card()
        )
    }

    @Test
    fun `reps-only and timed exercises`() {
        assertEquals(StatusCardText("First session", "Max reps"), SingleMetric(MetricReason.FirstSession).card())
        assertEquals(
            StatusCardText("First session", "Max time"),
            SingleMetric(MetricReason.FirstSession, MetricUnit.SECONDS).card()
        )
        assertEquals(StatusCardText("New target", "13 reps"), SingleMetric(MetricReason.Target(13, 12)).card())
        assertEquals(
            StatusCardText("Same target", "13 reps"),
            SingleMetric(MetricReason.Target(13, 11, held = true)).card()
        )
        assertEquals(
            StatusCardText("Same target", "1m", "10s to go."),
            SingleMetric(MetricReason.Remaining(target = 60, repsLeft = 10), MetricUnit.SECONDS).card()
        )
        assertEquals(StatusCardText("At ceiling", "20 reps"), SingleMetric(MetricReason.AtCeiling(20)).card())
    }

    @Test
    fun `the card reads in Italian`() {
        Words.source = XmlPhrases("values-it")
        assertEquals(
            StatusCardText("Nuovo obiettivo", "45kg × 12", "Ultima sessione più leggera."),
            ProgressionSuggestion.OverloadReady(12, 45f, lighterSessionSkipped = true).card()
        )
        assertEquals(
            StatusCardText("Prossimo obiettivo", "15 rip.", "Obiettivo raggiunto oggi."),
            SingleMetric(MetricReason.GoalReached(14, 15)).card()
        )
        assertEquals(
            StatusCardText("Stesso obiettivo", "13 rip.", "Ancora 1 rip. da fare."),
            SingleMetric(MetricReason.Remaining(target = 13, repsLeft = 1)).card()
        )
    }
}
