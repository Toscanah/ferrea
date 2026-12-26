package com.ferrea.feature.logging.components.form

import com.ferrea.core.ui.components.AppLoadingIndicator
import com.ferrea.core.designsystem.AppSizes
import com.ferrea.core.designsystem.AppSpacing
import androidx.compose.material.icons.filled.Close
import androidx.compose.ui.graphics.Shape
import com.ferrea.ui.theme.warmupColors
import com.ferrea.core.designsystem.AppAlpha
import com.ferrea.core.ui.utils.AppMotion
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.animation.animateColorAsState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.RichTooltip
import androidx.compose.material3.TooltipAnchorPosition
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.rememberTooltipState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import com.ferrea.core.designsystem.shapes.SegmentedShapes
import com.ferrea.core.ui.components.form.DurationPickerRow
import com.ferrea.domain.model.StepScale
import androidx.compose.ui.res.stringResource
import com.ferrea.R

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LoggingInputSection(
    exerciseId: String,
    exerciseName: String,
    onExerciseClick: () -> Unit,
    onClearExercise: (() -> Unit)? = null,
    reps: String,
    onRepsChange: (String) -> Unit,
    weight: String,
    onWeightChange: (String) -> Unit,
    stepScale: StepScale = StepScale.uniform(2.5f),
    unitLabel: String = "kg",
    isRepsOnly: Boolean = false,
    isTimed: Boolean = false,
    showWarmupToggle: Boolean = true,
    isWarmup: Boolean = false,
    showWarmupTooltip: Boolean = false,
    onWarmupChange: (Boolean) -> Unit = {},
    onDismissWarmupTooltip: () -> Unit = {},
    docked: Boolean = false,
    onLogSet: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val hasExercise = exerciseId.isNotEmpty() && exerciseId != "-1"
    // Docked with no exercise, the selector is the whole panel: edge to edge, top corners matching
    // the panel (24dp), bottom flush on the tab bar. With an exercise the controls are inset at
    // the sides like the standard layout and only the bottom edge is flush.
    val selectorTopCorner by animateDpAsState(
        targetValue = if (docked && !hasExercise) 24.dp else 16.dp,
        animationSpec = AppMotion.mediumSpec(),
        label = "topCornerRadius"
    )
    val bottomCorner by animateDpAsState(
        targetValue = when {
            hasExercise -> 4.dp
            docked -> 0.dp
            else -> 16.dp
        },
        animationSpec = AppMotion.mediumSpec(),
        label = "bottomCornerRadius"
    )

    /** Segmented shape; docked, the corners on the bottom edge (flush on the tab bar) are square. */
    @Composable
    fun controlShape(left: Boolean, right: Boolean, bottom: Boolean): Shape =
        if (!docked) {
            SegmentedShapes.segmentedShape(exposedLeft = left, exposedRight = right, exposedBottom = bottom)
        } else {
            // Same as the standard layout (inner corners only), except the bottom edge is square.
            val inner = 4.dp
            RoundedCornerShape(
                topStart = inner,
                topEnd = inner,
                bottomStart = if (bottom) 0.dp else inner,
                bottomEnd = if (bottom) 0.dp else inner
            )
        }

    val warmup = warmupColors()
    val warmupColor = warmup.accent
    val warmupContainer = warmup.container
    val onWarmupContainer = warmup.onContainer

    val targetContainerColor = if (isWarmup) warmupContainer else MaterialTheme.colorScheme.primary
    val targetContentColor = if (isWarmup) onWarmupContainer else MaterialTheme.colorScheme.onPrimary

    val animatedContainerColor by animateColorAsState(
        targetValue = targetContainerColor,
        animationSpec = AppMotion.fastSpec(),
        label = "buttonContainerColorAnimation"
    )
    val animatedContentColor by animateColorAsState(
        targetValue = targetContentColor,
        animationSpec = AppMotion.fastSpec(),
        label = "buttonContentColorAnimation"
    )

    Column {
        Surface(
            onClick = onExerciseClick,
            shape = RoundedCornerShape(
                topStart = selectorTopCorner,
                topEnd = selectorTopCorner,
                bottomStart = bottomCorner,
                bottomEnd = bottomCorner
            ),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                // Original Centered Row
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = exerciseName,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Black,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    Spacer(Modifier.width(8.dp))

                    Icon(
                        imageVector = Icons.Default.KeyboardArrowDown,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                }

                // Dev only: clear the selected exercise, mirroring the warm-up toggle on the left.
                if (onClearExercise != null && hasExercise) {
                    Surface(
                        onClick = onClearExercise,
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceContainerHighest,
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .padding(start = 8.dp)
                            .size(36.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = stringResource(R.string.log_clear_exercise),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(AppSizes.IconMedium)
                            )
                        }
                    }
                }

                // Floating Warm-up Toggle
                if (showWarmupToggle && exerciseId != "-1") {
                    val tooltipState = rememberTooltipState(isPersistent = true)

                    LaunchedEffect(showWarmupTooltip) {
                        if (showWarmupTooltip) {
                            tooltipState.show()
                        }
                    }

                    if (!tooltipState.isVisible && showWarmupTooltip) {
                        LaunchedEffect(Unit) {
                            onDismissWarmupTooltip()
                        }
                    }

                    // Wrapped TooltipBox in a Box to enforce alignment
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .padding(end = 8.dp)
                    ) {
                        val toggleContainerColor by animateColorAsState(
                            targetValue = if (isWarmup) {
                                // Soft warmup wash when active
                                warmupColor.copy(alpha = AppAlpha.Tint)
                            } else {
                                // Solid, neutral background when inactive for discoverability
                                MaterialTheme.colorScheme.surfaceContainerHighest
                            },
                            animationSpec = AppMotion.fastSpec(),
                            label = "warmupContainerAnim"
                        )

                        val iconTint by animateColorAsState(
                            targetValue = if (isWarmup) {
                                // Bold active color
                                warmupColor
                            } else {
                                // Neutral icon color when inactive
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            animationSpec = AppMotion.fastSpec(),
                            label = "warmupIconTintAnim"
                        )

                        TooltipBox(
                            positionProvider = TooltipDefaults.rememberTooltipPositionProvider(
                                positioning = TooltipAnchorPosition.Above
                            ),
                            tooltip = {
                                RichTooltip {
                                    Text(stringResource(R.string.log_warmup_hint))
                                }
                            },
                            state = tooltipState
                        ) {
                            Surface(
                                checked = isWarmup,
                                onCheckedChange = { checked ->
                                    onWarmupChange(checked)
                                    if (showWarmupTooltip) {
                                        onDismissWarmupTooltip()
                                    }
                                },
                                shape = CircleShape,
                                color = toggleContainerColor,
                                // Border property completely removed
                                modifier = Modifier
                                    .size(36.dp)
                                    .semantics { role = Role.Switch }
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.fillMaxSize()
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.LocalFireDepartment,
                                        contentDescription = stringResource(R.string.common_warmup_set),
                                        tint = iconTint,
                                        modifier = Modifier.size(AppSizes.IconMedium)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = exerciseId.isNotEmpty() && exerciseId != "-1",
            enter = expandVertically(AppMotion.mediumSpec()) + fadeIn(AppMotion.mediumSpec()),
            exit = shrinkVertically(AppMotion.mediumSpec()) + fadeOut(AppMotion.mediumSpec())
        ) {
            // The 2dp gap to the selector lives here, so it appears and disappears with the controls.
            Column(
                modifier = Modifier.padding(top = 2.dp),
                verticalArrangement = Arrangement.spacedBy(AppSpacing.RowGap)
            ) {
                if (isTimed) {
                    // The time is typed into the same text state as reps; the form reads it as seconds.
                    DurationPickerRow(
                        seconds = reps,
                        onSecondsChange = onRepsChange,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(controlShape(left = true, right = true, bottom = false))
                    )
                } else if (isRepsOnly) {
                    RepsPickerRow(
                        reps = reps,
                        onRepsChange = onRepsChange,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(controlShape(left = true, right = true, bottom = false))
                    )
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(AppSpacing.RowGap)
                    ) {
                        RepsPickerRow(
                            reps = reps,
                            onRepsChange = onRepsChange,
                            modifier = Modifier
                                .weight(1f)
                                .clip(controlShape(left = true, right = false, bottom = false))
                        )

                        WeightPickerRow(
                            weight = weight,
                            onWeightChange = onWeightChange,
                            stepScale = stepScale,
                            unitLabel = unitLabel,
                            modifier = Modifier
                                .weight(1f)
                                .clip(controlShape(left = false, right = true, bottom = false))
                        )
                    }
                }

                Button(
                    enabled = (reps.toFloatOrNull()?.toInt() ?: 0) > 0,
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onLogSet()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = animatedContainerColor,
                        contentColor = animatedContentColor,
                        disabledContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = AppAlpha.Disabled)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp),
                    shape = controlShape(left = true, right = true, bottom = true)
                ) {
                    Text(
                        stringResource(if (isWarmup) R.string.log_button_warmup else R.string.log_button_set),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}