package com.ferrea.feature.history.components.exercise

import com.ferrea.core.ui.components.AppPrimaryButton
import com.ferrea.core.designsystem.AppSizes
import com.ferrea.core.designsystem.AppSpacing
import com.ferrea.domain.TimeUnits
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.filled.Add
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.ferrea.feature.history.SetPlacement
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.mutableLongStateOf
import com.ferrea.core.ui.components.rows.SegmentedRowContent
import com.ferrea.core.ui.components.rows.SegmentedRowPosition
import com.ferrea.core.ui.components.rows.SegmentedRowSurface
import com.ferrea.domain.model.ProgressionMode
import java.time.Instant
import java.time.ZoneId
import com.ferrea.ui.theme.warmupColors
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.ferrea.core.datetime.LocalAppDateFormatter
import com.ferrea.core.designsystem.shapes.SegmentedShapes
import com.ferrea.core.ui.components.form.DurationPickerRow
import com.ferrea.core.ui.components.form.RepsPickerRow
import com.ferrea.core.ui.components.form.WeightPickerRow
import com.ferrea.core.ui.components.sheets.AppModalSheet
import com.ferrea.core.validation.parseDecimalInput
import com.ferrea.domain.units.UnitSystem
import com.ferrea.domain.model.Exercise
import com.ferrea.domain.model.ExerciseSet
import com.ferrea.domain.model.StepScale
import com.ferrea.domain.model.stepScaleFor
import com.ferrea.domain.progression.WorkoutMathEngine
import com.ferrea.domain.units.fromKg
import com.ferrea.domain.units.label
import androidx.compose.ui.res.stringResource
import com.ferrea.R
import com.ferrea.core.locale.appString

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditSetBottomSheet(
    set: ExerciseSet,
    index: Int,
    unit: UnitSystem,
    exercise: Exercise?,
    onDeleteSet: (ExerciseSet) -> Unit,
    onUpdateSet: (setId: Long, reps: Int, weight: Float, isWarmup: Boolean, durationSeconds: Int?) -> Unit,
    onDismissRequest: () -> Unit,
    isNew: Boolean = false,
    onAddSet: (reps: Int, weight: Float, isWarmup: Boolean, timestamp: Long, durationSeconds: Int?) -> Unit = { _, _, _, _, _ -> },
    /** Adding only: this exercise's sets on that day, so the new one can be placed among them. */
    sameExerciseTimes: List<Long> = emptyList(),
    /** Adding only: every set the user has, to tell when the new time starts or joins a session. */
    otherSetTimes: List<Long> = emptyList(),
    /** Adding only: start of the day being edited (local millis). */
    dayMillis: Long = 0L,
) {
    val dateFormatter = LocalAppDateFormatter.current
    // A timed set keeps its seconds in its own field; the picker below edits them in the same text state as reps.
    val isTimed = set.durationSeconds != null || exercise?.progressionMode == ProgressionMode.TIMED
    val isRepsOnly = !isTimed && if (isNew) exercise?.progressionMode == ProgressionMode.REPS_ONLY else set.weight <= 0f
    var timestamp by remember(set.id) { mutableLongStateOf(set.timestamp) }
    var showTimePicker by remember { mutableStateOf(false) }
    val now = remember { System.currentTimeMillis() }

    if (showTimePicker) {
        SetTimePickerDialog(
            timestamp = timestamp,
            is24Hour = dateFormatter.is24HourClock,
            onConfirm = {
                timestamp = SetPlacement.resolve(it, sameExerciseTimes, now)
                showTimePicker = false
            },
            onDismiss = { showTimePicker = false }
        )
    }

    val initialWeightDisplay = remember(set.id, unit) {
        WorkoutMathEngine.formatWeightInput(unit.fromKg(set.weight))
    }

    var repsText by remember(set.id) { mutableStateOf((if (isTimed) set.durationSeconds ?: 0 else set.reps).toString()) }
    var weightText by remember(set.id, unit) { mutableStateOf(initialWeightDisplay) }
    var isWarmup by remember(set.id) { mutableStateOf(set.isWarmup) }

    val parsedReps = repsText.toIntOrNull()
    val parsedWeight = if (isRepsOnly) 0f else parseDecimalInput(weightText)

    val isRepsValid = parsedReps != null && parsedReps >= 1
    val isWeightValid = isRepsOnly || (parsedWeight != null && parsedWeight > 0f)
    val isValid = isRepsValid && isWeightValid

    val stepScale = exercise?.stepScaleFor(unit)
        ?: StepScale.uniform(if (unit == UnitSystem.IMPERIAL) 5f else 2.5f)
    val showWarmup = exercise != null || set.isWarmup

    val flameColor = warmupColors().accent

    AppModalSheet(
        title = if (isNew) stringResource(R.string.history_add_set) else stringResource(R.string.history_edit_set_number, index),
        onDismissRequest = onDismissRequest,
        actions = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (!isValid) {
                    Text(
                        text = when {
                            !isRepsValid && isTimed -> appString(R.string.history_time_too_short)
                            !isRepsValid -> appString(R.string.history_reps_too_few)
                            else -> appString(R.string.common_enter_valid_weight)
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )
                }

                AppPrimaryButton(
                    text = stringResource(R.string.common_save),
                    onClick = {
                        if (isValid && parsedWeight != null) {
                            if (isNew) {
                                onAddSet(if (isTimed) 0 else parsedReps, parsedWeight, isWarmup, timestamp, if (isTimed) parsedReps else null)
                            } else {
                                onUpdateSet(set.id, if (isTimed) 0 else parsedReps, parsedWeight, isWarmup, if (isTimed) parsedReps else null)
                            }
                            onDismissRequest()
                        }
                    },
                    enabled = isValid
                )

                if (!isNew) {
                    TextButton(
                        onClick = {
                            onDeleteSet(set)
                            onDismissRequest()
                        },
                        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(stringResource(R.string.history_delete_set))
                    }
                }
            }
        }
    ) {
        exercise?.name?.let { exerciseName ->
            Text(
                text = exerciseName,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(AppSpacing.RowGap)
        ) {
            if (isTimed) {
                DurationPickerRow(
                    seconds = repsText,
                    onSecondsChange = { repsText = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(
                            SegmentedShapes.segmentedShape(
                                exposedTop = true,
                                exposedBottom = !showWarmup,
                                exposedLeft = true,
                                exposedRight = true
                            )
                        )
                )
            } else if (isRepsOnly) {
                RepsPickerRow(
                    reps = repsText,
                    onRepsChange = { repsText = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(
                            SegmentedShapes.segmentedShape(
                                exposedTop = true,
                                exposedBottom = !showWarmup,
                                exposedLeft = true,
                                exposedRight = true
                            )
                        )
                )
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(AppSpacing.RowGap)
                ) {
                    RepsPickerRow(
                        reps = repsText,
                        onRepsChange = { repsText = it },
                        modifier = Modifier
                            .weight(1f)
                            .clip(
                                SegmentedShapes.segmentedShape(
                                    exposedTop = true,
                                    exposedBottom = !showWarmup,
                                    exposedLeft = true
                                )
                            )
                    )

                    WeightPickerRow(
                        weight = weightText,
                        onWeightChange = { weightText = it },
                        stepScale = stepScale,
                        unitLabel = unit.label(),
                        modifier = Modifier
                            .weight(1f)
                            .clip(
                                SegmentedShapes.segmentedShape(
                                    exposedTop = true,
                                    exposedBottom = !showWarmup,
                                    exposedRight = true
                                )
                            )
                    )
                }
            }

            if (showWarmup) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    shape = SegmentedShapes.segmentedShape(
                        exposedBottom = true,
                        exposedLeft = true,
                        exposedRight = true
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(
                            SegmentedShapes.segmentedShape(
                                exposedBottom = true,
                                exposedLeft = true,
                                exposedRight = true
                            )
                        )
                        .toggleable(
                            value = isWarmup,
                            role = Role.Switch,
                            onValueChange = { isWarmup = it }
                        )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.LocalFireDepartment,
                                contentDescription = null,
                                tint = flameColor,
                                modifier = Modifier.size(AppSizes.IconMedium)
                            )
                            Text(
                                text = stringResource(R.string.common_warmup_set),
                                style = MaterialTheme.typography.bodyLarge
                            )
                        }

                        Switch(
                            checked = isWarmup,
                            onCheckedChange = null
                        )
                    }
                }
            }
        }

        if (isNew) {
            val hasPositions = sameExerciseTimes.isNotEmpty()
            val dayHasSets = remember(otherSetTimes, dayMillis) {
                otherSetTimes.any { it in dayMillis until dayMillis + TimeUnits.DAY_MS }
            }
            // Only worth saying when the day already has sets; a first set trivially opens a session.
            val sessionEffect = remember(timestamp, otherSetTimes, dayHasSets) {
                if (dayHasSets) SetPlacement.sessionEffect(otherSetTimes, timestamp) else null
            }
            val timeDescription = when (sessionEffect) {
                SetPlacement.SessionEffect.STARTS_NEW -> stringResource(R.string.history_starts_new_session)
                SetPlacement.SessionEffect.JOINS_TWO -> stringResource(R.string.history_joins_sessions)
                null -> stringResource(R.string.history_session_rule)
            }

            Column(verticalArrangement = Arrangement.spacedBy(AppSpacing.RowGap)) {
                if (hasPositions) {
                    val times = remember(sameExerciseTimes) { sameExerciseTimes.sorted() }
                    SetPositionRow(
                        times = times,
                        selectedSlot = SetPlacement.slotOf(times, timestamp),
                        onSelectSlot = { slot ->
                            timestamp = SetPlacement.timeForSlot(
                                sortedTimes = times,
                                slot = slot,
                                dayStart = dayMillis,
                                dayEnd = dayMillis + TimeUnits.DAY_MS,
                                now = now
                            )
                        },
                        formatTime = dateFormatter::time
                    )
                }

                SegmentedRowSurface(
                    position = if (hasPositions) SegmentedRowPosition.LAST else SegmentedRowPosition.SINGLE,
                    onClick = { showTimePicker = true }
                ) {
                    SegmentedRowContent(
                        title = stringResource(R.string.history_time),
                        description = timeDescription,
                        trailingContent = {
                            Text(
                                text = dateFormatter.time(timestamp),
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    )
                }
            }
        } else {
            Text(
                text = stringResource(R.string.history_logged_at, dateFormatter.time(set.timestamp)),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/**
 * The exercise's sets of the day as quiet time chips, with a plus between and around them. The
 * selected plus is where the new set goes; its time follows from the neighbours.
 */
@Composable
private fun SetPositionRow(
    times: List<Long>,
    selectedSlot: Int,
    onSelectSlot: (Int) -> Unit,
    formatTime: (Long) -> String,
) {
    val scrollState = rememberScrollState()
    // Most adds go last, so start with the end in view.
    LaunchedEffect(times) {
        withFrameNanos { }
        scrollState.scrollTo(scrollState.maxValue)
    }

    SegmentedRowSurface(position = SegmentedRowPosition.FIRST) {
        Column(
            modifier = Modifier.padding(top = 12.dp, bottom = 8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                Text(text = stringResource(R.string.history_position), style = MaterialTheme.typography.bodyLarge)
                Text(
                    text = stringResource(R.string.history_position_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(scrollState)
                    .padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                for (slot in 0..times.size) {
                    val selected = slot == selectedSlot
                    val description = when {
                        slot == 0 -> appString(R.string.history_place_before, formatTime(times.first()))
                        else -> appString(R.string.history_place_after, formatTime(times[slot - 1]))
                    }
                    // A 40dp target around a smaller mark.
                    Box(
                        modifier = Modifier
                            .size(AppSizes.MinTouchTarget)
                            .clip(CircleShape)
                            .selectable(selected = selected, role = Role.RadioButton, onClick = { onSelectSlot(slot) })
                            .semantics { contentDescription = description },
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(26.dp)
                                .clip(CircleShape)
                                .background(
                                    if (selected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent
                                )
                                .border(
                                    width = 1.dp,
                                    color = if (selected) Color.Transparent else MaterialTheme.colorScheme.outlineVariant,
                                    shape = CircleShape
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = null,
                                tint = if (selected) {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                modifier = Modifier.size(AppSizes.IconInline)
                            )
                        }
                    }

                    if (slot < times.size) {
                        Text(
                            text = formatTime(times[slot]),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier
                                .padding(horizontal = 2.dp)
                                .background(
                                    MaterialTheme.colorScheme.surfaceContainerLow,
                                    RoundedCornerShape(8.dp)
                                )
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }
    }
}

/** Picks a time on the same day as [timestamp]. A dialog, because a clock does not fit in the sheet. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SetTimePickerDialog(
    timestamp: Long,
    is24Hour: Boolean,
    onConfirm: (Long) -> Unit,
    onDismiss: () -> Unit,
) {
    val dateTime = remember(timestamp) { Instant.ofEpochMilli(timestamp).atZone(ZoneId.systemDefault()) }
    val state = rememberTimePickerState(
        initialHour = dateTime.hour,
        initialMinute = dateTime.minute,
        is24Hour = is24Hour
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = {
                val picked = dateTime.withHour(state.hour).withMinute(state.minute).withSecond(0).withNano(0)
                onConfirm(picked.toInstant().toEpochMilli())
            }) { Text(stringResource(R.string.common_ok)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.common_cancel)) }
        },
        text = { TimePicker(state = state) }
    )
}
