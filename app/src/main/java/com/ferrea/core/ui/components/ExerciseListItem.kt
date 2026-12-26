package com.ferrea.core.ui.components

import com.ferrea.core.ui.icons.EquipmentIcons
import com.ferrea.domain.model.ProgressionMode
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessibilityNew
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.ferrea.core.designsystem.shapes.SegmentedShapes
import com.ferrea.domain.formatter.FerreaGrammarFormatter
import com.ferrea.domain.units.UnitSystem
import com.ferrea.domain.model.Equipment
import com.ferrea.domain.model.Exercise
import com.ferrea.domain.model.stepScaleFor

@Composable
fun ExerciseListItem(
    exercise: Exercise,
    onClick: () -> Unit,
    unitSystem: UnitSystem = UnitSystem.METRIC,
    isFirst: Boolean = false,
    isLast: Boolean = false,
    showChevron: Boolean = false,
    /** Reads before the name ("1."), as part of the title: a ranking's number. */
    namePrefix: String? = null,
    trailingContent: (@Composable () -> Unit)? = null,
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainerHigh,
    /** Replaces the library summary under the name. */
    supportingContent: (@Composable () -> Unit)? = null
) {
    val itemShape = SegmentedShapes.segmentedShape(
        exposedTop = isFirst,
        exposedBottom = isLast,
        exposedLeft = true,
        exposedRight = true
    )

    Surface(
        onClick = onClick,
        shape = itemShape,
        color = containerColor,
        modifier = modifier.fillMaxWidth()
    ) {
        ListItem(
            content = {
                Row {
                    // The number never truncates; only the name does.
                    if (namePrefix != null) {
                        Text(
                            text = "$namePrefix ",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                    Text(
                        text = exercise.name,
                        style = MaterialTheme.typography.bodyLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                }
            },
            supportingContent = supportingContent ?: {
                Text(
                    // No equipment here: the icon already says it, and names often repeat it.
                    text = FerreaGrammarFormatter.formatLibrarySummary(
                        targetReps = exercise.preferredTargetReps,
                        stepScale = exercise.stepScaleFor(unitSystem),
                        unit = unitSystem,
                        isRepsOnly = exercise.progressionMode == ProgressionMode.REPS_ONLY,
                        isTimed = exercise.progressionMode == ProgressionMode.TIMED,
                        durationCeilingSeconds = exercise.durationCeilingSeconds
                    ),
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            leadingContent = {
                IconBubble(icon = getEquipmentIcon(exercise.equipment))
            },
            trailingContent = trailingContent ?: if (showChevron) {
                {
                    Icon(
                        imageVector = Icons.Default.ChevronRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else null,
            colors = ListItemDefaults.colors(containerColor = Color.Transparent)
        )
    }
}

fun getEquipmentIcon(equipment: Equipment): ImageVector {
    return when (equipment) {
        Equipment.MACHINE -> EquipmentIcons.Machine
        Equipment.SMITH_MACHINE -> EquipmentIcons.SmithMachine
        Equipment.DUMBBELL -> Icons.Default.FitnessCenter
        Equipment.BARBELL -> EquipmentIcons.Barbell
        Equipment.CABLE -> EquipmentIcons.Cable
        Equipment.KETTLEBELL -> EquipmentIcons.Kettlebell
        Equipment.RESISTANCE_BAND -> EquipmentIcons.ResistanceBand
        Equipment.BODYWEIGHT -> Icons.Default.AccessibilityNew
        Equipment.OTHER -> Icons.Default.Category
        Equipment.EZ_BAR -> EquipmentIcons.EzBar
    }
}
