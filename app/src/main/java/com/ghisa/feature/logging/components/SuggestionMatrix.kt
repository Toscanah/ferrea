package com.ghisa.feature.logging.components

import com.ghisa.domain.progression.WorkoutMathEngine
import com.ghisa.core.ui.utils.AppMotion
import com.ghisa.domain.formatter.GhisaGrammarFormatter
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
import com.ghisa.domain.units.UnitSystem
import com.ghisa.domain.model.progression.TargetOption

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
        DashboardState.CALIBRATION -> "TARGET"
        DashboardState.IN_PROGRESS_NOT_REACHED -> if (targetAheadOfToday) "NEXT" else "TARGET"
        DashboardState.IN_PROGRESS_REACHED -> "NEXT"
        DashboardState.DONE_NOT_REACHED, DashboardState.DONE_REACHED -> "NEXT SESSION"
    }
}

fun captionFor(
    state: DashboardState,
    targetAheadOfToday: Boolean,
    lighterSessionSkipped: Boolean = false
): String? {
    return when (state) {
        DashboardState.CALIBRATION -> if (lighterSessionSkipped) "Last session was lighter, so the target stays." else null
        DashboardState.IN_PROGRESS_NOT_REACHED -> if (targetAheadOfToday) "Lighter sets don't change your target." else null
        DashboardState.IN_PROGRESS_REACHED -> "Target cleared. Advance, repeat, or back-off."
        DashboardState.DONE_NOT_REACHED -> "Same target next session."
        DashboardState.DONE_REACHED -> "Target cleared. Next session moves up."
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
                        label = "LIGHTER",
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
                        label = "HEAVIER",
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
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier.semantics {
            contentDescription = "Back-off: $formattedBackOff $unitWord for ${GhisaGrammarFormatter.formatReps(backOff.reps)}"
        }
    ) {
        TargetMatrixColumn(
            label = "BACK-OFF",
            weight = backOff.weight,
            reps = backOff.reps,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            unitSystem = unitSystem,
            isPrimary = false
        )
    }
}
