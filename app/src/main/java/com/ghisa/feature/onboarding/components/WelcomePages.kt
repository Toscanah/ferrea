package com.ghisa.feature.onboarding.components

import com.ghisa.domain.TimeUnits
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.ghisa.domain.units.UnitSystem
import com.ghisa.domain.model.ExerciseSet
import com.ghisa.domain.model.progression.ProgressionCategory
import com.ghisa.domain.model.progression.ProgressionState
import com.ghisa.domain.model.progression.ProgressionSuggestion
import com.ghisa.domain.model.progression.TargetOption
import com.ghisa.domain.progression.WorkoutMathEngine
import com.ghisa.domain.units.label
import com.ghisa.feature.logging.components.ExerciseSuggestion

@Composable
fun WelcomePageIntro() {
    OnboardingPage(
        title = "Hit the target, add weight",
        body = "Each exercise has a rep target. Reach it with your heaviest set and your target weight goes up. Miss it and you stay at the same weight until you get there. Lighter back-off sets never change your target, and neither does a heavy single: it stays in your History and records."
    )
}

@Composable
fun WelcomePageTarget(unitSystem: UnitSystem) {
    val isKg = unitSystem == UnitSystem.METRIC
    val unitLabel = unitSystem.label()

    val targetReps = 10
    val lastReps = 8
    val lighterW = if (isKg) 47.5f else 105f
    val targetW = if (isKg) 50f else 110f
    val heavierW = if (isKg) 52.5f else 115f

    val tStr = WorkoutMathEngine.formatWeight(targetW)
    val hStr = WorkoutMathEngine.formatWeight(heavierW)

    val mockProgression = remember(unitSystem) {
        val target1RM = targetW * (1f + targetReps / 30f)
        fun option(weight: Float) = TargetOption(
            weight = weight,
            reps = if (weight == targetW) targetReps
            else WorkoutMathEngine.calculateIntensityMatch(target1RM, weight, targetReps)
        )

        val lastSet = ExerciseSet(
            id = 1L,
            exerciseId = "mock",
            reps = lastReps,
            weight = targetW,
            note = "",
            timestamp = System.currentTimeMillis() - TimeUnits.DAY_MS
        )

        ProgressionState(
            category = ProgressionCategory.BUILD_VOLUME,
            latestWeight = targetW,
            latestReps = lastReps,
            latest1RM = 0f,
            previousWeight = targetW,
            previousReps = lastReps,
            previous1RM = 0f,
            previousSessionSets = listOf(lastSet),
            nextWeight = targetW,
            progressionSuggestion = ProgressionSuggestion.BuildVolume(
                ProgressionSuggestion.VolumeReason.RepsRemaining(
                    repsLeft = targetReps - lastReps,
                    targetReps = targetReps,
                    weight = targetW
                )
            ),
            daysCount = 1,
            bestWeight = targetW,
            bestReps = lastReps,
            targetMatrix = listOf(option(lighterW), option(targetW), option(heavierW))
        )
    }

    val bodyText =
        "Cleared $tStr$unitLabel × $targetReps? The target moves to $hStr$unitLabel. Going again today or next session both work.\n\nBefore your first set, LIGHTER and HEAVIER show equivalent options if the equipment is taken. After it, you get a back-off suggestion instead. Ferrea suggests, you decide."

    OnboardingPage(
        title = "Reading your target",
        body = bodyText,
        extraAbove = {
            ExerciseSuggestion(
                progressionState = mockProgression,
                unitSystem = unitSystem,
                isInteractive = false
            )
            Spacer(modifier = Modifier.height(16.dp))
        }
    )
}

@Composable
fun WelcomePageSettings() {
    // \n\Ferrea is free, with no ads. Tips are optional and live in the sidebar.
    OnboardingPage(
        title = "Where things are",
        body = "Log, History and Stats are the three tabs. The sidebar holds your exercises library and Settings (units, date format).\n\nThere's no start button: sets logged within a few hours of each other count as one session.\n\nYou can reread this guide anytime from 'How Ferrea works' in the sidebar."
    )
}
