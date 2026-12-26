package com.ferrea.feature.onboarding.components

import com.ferrea.domain.TimeUnits
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.ferrea.domain.units.UnitSystem
import com.ferrea.domain.model.ExerciseSet
import com.ferrea.domain.model.progression.ProgressionCategory
import com.ferrea.domain.model.progression.ProgressionState
import com.ferrea.domain.model.progression.ProgressionSuggestion
import com.ferrea.domain.model.progression.TargetOption
import com.ferrea.domain.progression.WorkoutMathEngine
import com.ferrea.domain.units.label
import com.ferrea.feature.logging.components.ExerciseSuggestion
import androidx.compose.ui.res.stringResource
import com.ferrea.R

@Composable
fun WelcomePageIntro() {
    OnboardingPage(
        title = stringResource(R.string.welcome_intro_title),
        body = stringResource(R.string.welcome_intro_body)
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
        stringResource(R.string.welcome_target_body, "$tStr$unitLabel", targetReps, "$hStr$unitLabel")

    OnboardingPage(
        title = stringResource(R.string.welcome_target_title),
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
        title = stringResource(R.string.welcome_where_title),
        body = stringResource(R.string.welcome_where_body)
    )
}
