package com.ferrea.feature.logging.components.form

import com.ferrea.core.designsystem.shapes.top
import androidx.compose.foundation.layout.Box
import com.ferrea.app.DevFlags
import com.ferrea.domain.model.Exercise
import com.ferrea.domain.model.StepScale
import com.ferrea.domain.model.progression.ProgressionState
import com.ferrea.domain.units.UnitSystem
import com.ferrea.core.designsystem.AppAlpha
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import com.ferrea.core.ui.utils.AppMotion
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import kotlinx.coroutines.delay
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.ferrea.core.datetime.DateUtils
import com.ferrea.core.datetime.datePickerUtcMillisToLocalDayMillis
import com.ferrea.core.validation.parseDecimalInput
import com.ferrea.domain.model.ExerciseSet
import com.ferrea.domain.model.ProgressionMode
import com.ferrea.domain.model.progression.MetricReason
import com.ferrea.domain.model.progression.ProgressionSuggestion
import com.ferrea.domain.progression.EngineDefaults
import com.ferrea.domain.progression.WorkoutMathEngine
import com.ferrea.domain.units.label
import kotlin.time.Duration.Companion.milliseconds
import androidx.compose.ui.res.stringResource
import com.ferrea.R

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LoggingForm(
    selectedExerciseId: String,
    exercise: Exercise?,
    exerciseProgression: ProgressionState,
    stepScale: StepScale,
    unitSystem: UnitSystem,
    hasSeenWarmupHint: Boolean?,
    onDismissWarmupHint: () -> Unit,
    onLogSet: (reps: Int, weight: Float, timestamp: Long?, isWarmup: Boolean, durationSeconds: Int?) -> Unit,
    onExerciseClick: () -> Unit,
    onClearExercise: (() -> Unit)? = null,
    selectedDateMillis: Long?,
    onDateMillisChange: (Long?) -> Unit,
    setsForDay: List<ExerciseSet>,
    latestGlobalSet: ExerciseSet?,
) {
    var reps by rememberSaveable { mutableStateOf("") }
    var weight by rememberSaveable { mutableStateOf("") }
    var showDatePicker by rememberSaveable { mutableStateOf(false) }
    var isWarmup by rememberSaveable { mutableStateOf(false) }
    val datePickerState = rememberDatePickerState(
        initialSelectedDateMillis = selectedDateMillis
    )

    // The weight a set has to reach to clear the target; the history rows use the same value.
    val initialTargetWeight = if (exerciseProgression.previousWeight > 0f) {
        exerciseProgression.previousWeight
    } else {
        exerciseProgression.nextWeight
    }

    val hasSessionSet = exerciseProgression.sessionLastReps > 0
    val prefillReps =
        if (hasSessionSet) exerciseProgression.sessionLastReps else exerciseProgression.previousReps
    val prefillWeight =
        if (hasSessionSet) exerciseProgression.sessionLastWeight else exerciseProgression.previousWeight
    val prefillKey = "$selectedExerciseId|$prefillReps|$prefillWeight"
    var appliedPrefillKey by rememberSaveable { mutableStateOf("") }

    // Applied once per value, so returning to the screen keeps what is in the picker.
    LaunchedEffect(prefillKey) {
        if (prefillKey != appliedPrefillKey) {
            appliedPrefillKey = prefillKey
            reps = prefillReps.toString()
            weight = WorkoutMathEngine.formatWeightInput(prefillWeight)
        }
    }

    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current

    fun logSet(
        reps: String,
        weight: String,
    ) {
        val repsInt = reps.toIntOrNull() ?: 0
        val weightFloat = if (weight.isBlank()) 0f else parseDecimalInput(weight)
        if (weightFloat == null) {
            Toast.makeText(context, R.string.common_enter_valid_weight, Toast.LENGTH_SHORT).show()
            return
        }

        val timestamp = selectedDateMillis?.let { datePickerUtcMillisToLocalDayMillis(it) }

        if (repsInt > 0 && exercise?.progressionMode == ProgressionMode.TIMED) {
            // The field holds the seconds of the hold. A timed set has no reps and no weight.
            val seconds = repsInt
            val reference = exerciseProgression.progressionSuggestion
            val targetSeconds = when (val suggestion = reference) {
                is ProgressionSuggestion.SingleMetric -> when (val reason = suggestion.reason) {
                    is MetricReason.Target -> reason.target
                    is MetricReason.Remaining -> reason.target
                    is MetricReason.GoalReached -> reason.nextTarget
                    is MetricReason.AtCeiling -> reason.ceiling
                    is MetricReason.FirstSession -> Int.MAX_VALUE
                }
                else -> Int.MAX_VALUE
            }
            val cleared = !isWarmup && seconds >= targetSeconds

            onLogSet(0, 0f, timestamp, isWarmup, seconds)

            isWarmup = false
            focusManager.clearFocus()
            keyboardController?.hide()
            if (cleared) {
                Toast.makeText(context, R.string.log_target_cleared, Toast.LENGTH_SHORT).show()
            }
            return
        }

        if (repsInt > 0) {
            val targetReps = exercise?.preferredTargetReps ?: 0

            // Same rule as the green rows in the history: enough reps at the target weight or heavier.
            // A lighter back-off set with plenty of reps does not clear the target.
            val reachesTargetWeight = weightFloat <= 0f || initialTargetWeight <= 0f ||
                weightFloat >= initialTargetWeight - EngineDefaults.WEIGHT_EPSILON
            val targetCleared = !isWarmup && targetReps in 1..repsInt && reachesTargetWeight

            onLogSet(repsInt, weightFloat, timestamp, isWarmup, null)

            isWarmup = false

            focusManager.clearFocus()
            keyboardController?.hide()
            if (targetCleared) {
                Toast.makeText(context, R.string.log_target_cleared, Toast.LENGTH_SHORT).show()
            }
        }
    }

    if (showDatePicker) {
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    onDateMillisChange(datePickerState.selectedDateMillis)
                    showDatePicker = false
                }) {
                    Text(stringResource(R.string.common_ok))
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text(stringResource(R.string.common_cancel))
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    val timerBackgroundColor = MaterialTheme.colorScheme.secondaryContainer

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .imePadding(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        val latestSet = latestGlobalSet
        var currentTime by remember { mutableLongStateOf(System.currentTimeMillis()) }

        LaunchedEffect(latestSet?.timestamp) {
            if (latestSet != null) {
                while (true) {
                    currentTime = System.currentTimeMillis()
                    delay(AppMotion.TimerTickMs)
                }
            }
        }

        val isTimerActive = remember(latestSet, currentTime, selectedDateMillis) {
            if (latestSet == null) false
            else {
                val now = System.currentTimeMillis()
                val isSelectedToday = selectedDateMillis == null || DateUtils.daysBetween(
                    selectedDateMillis,
                    now
                ) == 0
                val isSetToday = DateUtils.daysBetween(latestSet.timestamp, now) == 0
                val diff = currentTime - latestSet.timestamp
                isSelectedToday && isSetToday && diff in 0L..EngineDefaults.REST_TIMER_ACTIVE_WINDOW_MS
            }
        }

        val gapColor by animateColorAsState(
            targetValue = if (isTimerActive) timerBackgroundColor else Color.Transparent,
            animationSpec = AppMotion.mediumSpec(),
            label = "gapColor"
        )

        AnimatedVisibility(
            visible = isTimerActive,
            enter = expandVertically(AppMotion.mediumSpec(), expandFrom = Alignment.Bottom) + fadeIn(AppMotion.mediumSpec()),
            exit = shrinkVertically(AppMotion.mediumSpec(), shrinkTowards = Alignment.Bottom) + fadeOut(AppMotion.mediumSpec())
        ) {
            if (latestSet != null) {
                Surface(
                    color = timerBackgroundColor,
                    shape = MaterialTheme.shapes.extraLarge.top(),
                    modifier = Modifier.fillMaxWidth(1f)
                ) {
                    RestTimerAttached(
                        lastSetTimestamp = latestSet.timestamp,
                        currentTime = currentTime,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .background(gapColor),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            shape = MaterialTheme.shapes.extraLarge.top(),
            shadowElevation = 8.dp,
        ) {
            // Docked (trial): the controls sit flush on the tab bar.
            // No exercise: the selector alone, edge to edge, no insets at all.
            // With an exercise: 16dp sides and top like the standard layout, still flush at the bottom.
            //val docked = DevFlags.DOCKED_LOG_CONTROLS
            val docked = true
            // From the selected id, not the loaded exercise: coming back to this tab the exercise
            // list loads a moment later, and the layout must not replay the empty-to-selected motion.
            val hasExercise = selectedExerciseId.isNotEmpty() && selectedExerciseId != "-1"
            val edgeToEdge = docked && !hasExercise
            // One shared spec for every part of the change, so insets, history and controls move together.
            val sideInset by animateDpAsState(
                targetValue = if (edgeToEdge) 0.dp else 16.dp,
                animationSpec = AppMotion.mediumSpec(),
                label = "logSideInset"
            )
            val topInset by animateDpAsState(
                targetValue = if (edgeToEdge) 0.dp else 16.dp,
                animationSpec = AppMotion.mediumSpec(),
                label = "logTopInset"
            )
            val bottomInset = if (docked) 0.dp else 16.dp
            val showHistory = !edgeToEdge

            Column(
                modifier = Modifier
                    .padding(top = topInset, start = sideInset, end = sideInset, bottom = bottomInset)
            ) {

                val isRepsOnly = exercise?.progressionMode == ProgressionMode.REPS_ONLY

                // The 16dp gap lives inside, so it grows and shrinks with the history.
                AnimatedVisibility(
                    visible = showHistory,
                    enter = expandVertically(AppMotion.mediumSpec(), expandFrom = Alignment.Bottom) +
                        fadeIn(AppMotion.mediumSpec()),
                    exit = shrinkVertically(AppMotion.mediumSpec(), shrinkTowards = Alignment.Bottom) +
                        fadeOut(AppMotion.mediumSpec())
                ) {
                    Box(modifier = Modifier.padding(bottom = 16.dp)) {
                        LoggingHistory(
                            setsForDay = setsForDay,
                            unitSystem = unitSystem,
                            plannedSets = exercise?.plannedSets,
                            targetReps = exercise?.preferredTargetReps ?: 8,
                            initialTargetWeight = initialTargetWeight,
                            stepScale = stepScale
                        )
                    }
                }

                val showWarmupToggle = hasExercise
                val showWarmupTooltip = showWarmupToggle && hasSeenWarmupHint == false

                LoggingInputSection(
                    exerciseId = selectedExerciseId,
                    exerciseName = exercise?.name ?: if (hasExercise) "" else stringResource(R.string.log_select_exercise),
                    onExerciseClick = onExerciseClick,
                    onClearExercise = onClearExercise,
                    reps = reps,
                    onRepsChange = { reps = it },
                    weight = weight,
                    onWeightChange = { weight = it },
                    stepScale = stepScale,
                    unitLabel = unitSystem.label(),
                    onLogSet = { logSet(reps, weight) },
                    isRepsOnly = isRepsOnly,
                    isTimed = exercise?.progressionMode == ProgressionMode.TIMED,
                    showWarmupTooltip = showWarmupTooltip,
                    isWarmup = isWarmup,
                    onWarmupChange = { isWarmup = it },
                    onDismissWarmupTooltip = onDismissWarmupHint,
                    docked = docked
                )
            }
        }
    }
}

@Composable
fun RestTimerAttached(
    lastSetTimestamp: Long,
    currentTime: Long,
    modifier: Modifier = Modifier
) {
    val diff = (currentTime - lastSetTimestamp).coerceAtLeast(0L)
    val diffSecs = diff / 1000
    val minutes = diffSecs / 60
    val seconds = diffSecs % 60

    val minStr = minutes.toString().padStart(2, '0')
    val secStr = seconds.toString().padStart(2, '0')

    val timeTextStyle = MaterialTheme.typography.titleMedium.copy(
        fontWeight = FontWeight.Bold,
        fontFamily = FontFamily.Monospace
    )

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // LEFT SIDE: Takes up exactly half the available space, pushes content to the End (right)
        Row(
            modifier = Modifier.weight(1f),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Outlined.Timer,
                contentDescription = stringResource(R.string.log_rest_timer),
                tint = MaterialTheme.colorScheme.onSecondaryContainer
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = minStr,
                style = timeTextStyle,
                color = MaterialTheme.colorScheme.onSecondaryContainer
            )
        }

        // CENTER: The colon. Because left and right weights are equal, this sits dead center.
        Text(
            text = ":",
            style = timeTextStyle,
            color = MaterialTheme.colorScheme.onSecondaryContainer,
            modifier = Modifier.padding(horizontal = 2.dp) // Slight padding so numbers don't touch the colon
        )

        // RIGHT SIDE: Takes up exactly half the available space, pushes content to the Start (left)
        Row(
            modifier = Modifier.weight(1f),
            horizontalArrangement = Arrangement.Start,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = secStr,
                style = timeTextStyle,
                color = MaterialTheme.colorScheme.onSecondaryContainer
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = stringResource(R.string.log_since_last_set),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = AppAlpha.Muted)
            )
        }
    }
}