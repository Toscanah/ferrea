package com.ghisa.feature.history.components.exercise

import com.ghisa.core.designsystem.AppSizes
import com.ghisa.ui.theme.warmupColors
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.BorderStroke
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.ui.graphics.Color
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import com.ghisa.core.ui.components.AppDropdownMenu
import com.ghisa.core.ui.components.AppMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.ghisa.core.designsystem.shapes.SegmentedShapes
import com.ghisa.domain.units.UnitSystem
import com.ghisa.domain.model.ExerciseSet
import com.ghisa.feature.history.ExerciseStatus
import com.ghisa.feature.history.SessionExercise
import com.ghisa.feature.history.describeSet
import com.ghisa.feature.history.formatSet
import androidx.compose.ui.res.stringResource
import com.ghisa.R

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SessionExerciseCard(
    exercise: SessionExercise,
    unit: UnitSystem,
    isFirst: Boolean,
    isLast: Boolean,
    onSetClick: (ExerciseSet, Int) -> Unit,
    onDeleteSets: (List<ExerciseSet>) -> Unit,
    onAddSet: () -> Unit,
    modifier: Modifier = Modifier
) {
    val itemShape = SegmentedShapes.segmentedShape(
        exposedTop = isFirst,
        exposedBottom = isLast,
        exposedLeft = true,
        exposedRight = true
    )

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = itemShape,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 12.dp, top = 8.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .weight(1f)
                        .semantics(mergeDescendants = true) {}
                ) {
                    Text(
                        text = exercise.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )

                    when (exercise.status) {
                        ExerciseStatus.TARGET_CLEARED -> {
                            Icon(
                                imageVector = Icons.Default.Star,
                                contentDescription = stringResource(R.string.history_target_cleared),
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(AppSizes.IconSmall)
                            )
                        }

                        ExerciseStatus.SAME_TARGET -> {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.TrendingUp,
                                contentDescription = stringResource(R.string.history_same_target),
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(AppSizes.IconSmall)
                            )
                        }

                        ExerciseStatus.NONE -> { /* No status icon */
                        }
                    }
                }

                Box {
                    var menuExpanded by remember { mutableStateOf(false) }

                    IconButton(
                        onClick = { menuExpanded = true }
                    ) {
                        Icon(
                            imageVector = Icons.Default.MoreVert,
                            contentDescription = stringResource(R.string.history_more_for, exercise.name)
                        )
                    }

                    AppDropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false },
                        items = listOf(
                            AppMenuItem(
                                text = stringResource(R.string.history_delete_sets),
                                onClick = {
                                    menuExpanded = false
                                    onDeleteSets(exercise.sets)
                                }
                            )
                        )
                    )
                }
            }

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val sortedSets = exercise.sets.sortedBy { it.timestamp }
                sortedSets.forEachIndexed { i, set ->
                    val setIndex = i + 1
                    val warmupAccent = warmupColors().accent

                    val accessibilityDescription =
                        stringResource(R.string.history_tap_to_edit, describeSet(set, unit, setIndex))

                    Surface(
                        onClick = { onSetClick(set, setIndex) },
                        shape = MaterialTheme.shapes.small,
                        color = MaterialTheme.colorScheme.surfaceContainerHighest,
                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        border = null,
                        modifier = Modifier
                            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                            .semantics {
                                contentDescription = accessibilityDescription
                            }
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            if (set.isWarmup) {
                                Icon(
                                    imageVector = Icons.Default.LocalFireDepartment,
                                    contentDescription = null,
                                    tint = warmupAccent,
                                    modifier = Modifier
                                        .size(24.dp)
                                        .padding(end = 8.dp)
                                )
                            }

                            Text(
                                text = formatSet(set, unit),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }

                // Outlined so it reads as an action next to the logged chips.
                Surface(
                    onClick = onAddSet,
                    shape = MaterialTheme.shapes.small,
                    color = Color.Transparent,
                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = stringResource(R.string.history_add_set_to, exercise.name),
                            modifier = Modifier.size(AppSizes.IconMedium)
                        )
                    }
                }
            }
        }
    }
}
