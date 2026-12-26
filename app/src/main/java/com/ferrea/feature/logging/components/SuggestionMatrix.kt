package com.ferrea.feature.logging.components

import com.ferrea.domain.progression.WorkoutMathEngine
import com.ferrea.core.ui.utils.AppMotion
import com.ferrea.domain.formatter.FerreaGrammarFormatter
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.ferrea.domain.units.UnitSystem
import com.ferrea.domain.model.progression.TargetOption
import com.ferrea.domain.text.Words
import com.ferrea.domain.text.Phrase
import androidx.compose.ui.res.stringResource
import com.ferrea.R
import com.ferrea.domain.text.Count

enum class DashboardState {
    CALIBRATION,
    IN_PROGRESS_NOT_REACHED,
    IN_PROGRESS_REACHED,
    DONE_NOT_REACHED,
    DONE_REACHED
}

data class DashboardLayoutState(
    val state: DashboardState,
    val exerciseId: String
)

@Composable
fun MatrixDisplayContent(
    dashboardState: DashboardState,
    displayMatrix: List<TargetOption>,
    backOff: TargetOption?,
    statusColor: Color,
    unitSystem: UnitSystem,
    unitWord: String,
    selectedExerciseId: String,
    targetAheadOfToday: Boolean = false,
    lighterSessionSkipped: Boolean = false
) {
    val currentCardState = remember(dashboardState, selectedExerciseId) {
        DashboardLayoutState(dashboardState, selectedExerciseId)
    }

    AnimatedContent(
        targetState = currentCardState,
        transitionSpec = {
            if (initialState.exerciseId != targetState.exerciseId) {
                fadeIn(animationSpec = tween(0)) togetherWith fadeOut(animationSpec = tween(0))
            } else {
                fadeIn(animationSpec = AppMotion.mediumSpec()) togetherWith fadeOut(animationSpec = AppMotion.mediumSpec())
            }
        },
        label = "CardLayoutCrossfade"
    ) { cardState ->
        DashboardLayoutContent(
            state = cardState.state,
            displayMatrix = displayMatrix,
            backOff = backOff,
            statusColor = statusColor,
            unitSystem = unitSystem,
            unitWord = unitWord,
            targetAheadOfToday = targetAheadOfToday,
            lighterSessionSkipped = lighterSessionSkipped
        )
    }
}

fun centerLabel(state: DashboardState, targetAheadOfToday: Boolean): String {
    return when (state) {
        DashboardState.CALIBRATION -> Words(Phrase.CARD_TARGET)
        DashboardState.IN_PROGRESS_NOT_REACHED ->
            Words(if (targetAheadOfToday) Phrase.CARD_NEXT else Phrase.CARD_TARGET)
        DashboardState.IN_PROGRESS_REACHED -> Words(Phrase.CARD_NEXT)
        DashboardState.DONE_NOT_REACHED, DashboardState.DONE_REACHED -> Words(Phrase.CARD_NEXT_SESSION)
    }
}

fun captionFor(
    state: DashboardState,
    targetAheadOfToday: Boolean,
    lighterSessionSkipped: Boolean = false
): String? {
    return when (state) {
        DashboardState.CALIBRATION -> if (lighterSessionSkipped) Words(Phrase.CAPTION_LIGHTER_KEPT) else null
        DashboardState.IN_PROGRESS_NOT_REACHED -> if (targetAheadOfToday) Words(Phrase.CAPTION_LIGHTER_SETS) else null
        DashboardState.IN_PROGRESS_REACHED -> Words(Phrase.CAPTION_CLEARED_NOW)
        DashboardState.DONE_NOT_REACHED -> Words(Phrase.CAPTION_SAME_NEXT)
        DashboardState.DONE_REACHED -> Words(Phrase.CAPTION_MOVES_UP)
    }
}

@Composable
fun DashboardLayoutContent(
    state: DashboardState,
    displayMatrix: List<TargetOption>,
    backOff: TargetOption?,
    statusColor: Color,
    unitSystem: UnitSystem,
    unitWord: String,
    targetAheadOfToday: Boolean,
    lighterSessionSkipped: Boolean = false
) {
    val centerItem = displayMatrix.getOrNull(1) ?: displayMatrix.first()

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        val message = captionFor(state, targetAheadOfToday, lighterSessionSkipped)

        if (message != null) {
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            when (state) {
                DashboardState.CALIBRATION -> {
                    TargetMatrixColumn(
                        modifier = Modifier.weight(1f),
                        label = stringResource(R.string.card_lighter),
                        weight = displayMatrix[0].weight,
                        reps = displayMatrix[0].reps,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        unitSystem = unitSystem,
                        isPrimary = false
                    )
                    TargetMatrixColumn(
                        modifier = Modifier.weight(1f),
                        label = centerLabel(state, targetAheadOfToday),
                        weight = centerItem.weight,
                        reps = centerItem.reps,
                        color = statusColor,
                        unitSystem = unitSystem,
                        isPrimary = true
                    )
                    TargetMatrixColumn(
                        modifier = Modifier.weight(1f),
                        label = stringResource(R.string.card_heavier),
                        weight = displayMatrix[2].weight,
                        reps = displayMatrix[2].reps,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        unitSystem = unitSystem,
                        isPrimary = false
                    )
                }
                DashboardState.IN_PROGRESS_NOT_REACHED, DashboardState.IN_PROGRESS_REACHED, DashboardState.DONE_NOT_REACHED, DashboardState.DONE_REACHED -> {
                    if (backOff != null) {
                        BackOffColumn(backOff, unitWord, unitSystem, Modifier.weight(1f))
                    }
                    TargetMatrixColumn(
                        modifier = Modifier.weight(1f),
                        label = centerLabel(state, targetAheadOfToday),
                        weight = centerItem.weight,
                        reps = centerItem.reps,
                        color = statusColor,
                        unitSystem = unitSystem,
                        isPrimary = true
                    )
                }
            }
        }
    }
}

@Composable
private fun BackOffColumn(
    backOff: TargetOption,
    unitWord: String,
    unitSystem: UnitSystem,
    modifier: Modifier = Modifier
) {
    val formattedBackOff = WorkoutMathEngine.formatWeight(backOff.weight)
    val spoken = stringResource(
        R.string.card_spoken_backoff,
        formattedBackOff,
        unitWord,
        FerreaGrammarFormatter.formatCount(backOff.reps, Count.REPS_SPOKEN)
    )
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier.semantics {
            contentDescription = spoken
        }
    ) {
        TargetMatrixColumn(
            label = stringResource(R.string.card_backoff),
            weight = backOff.weight,
            reps = backOff.reps,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            unitSystem = unitSystem,
            isPrimary = false
        )
    }
}
