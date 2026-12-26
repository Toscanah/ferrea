package com.ferrea.feature.history.components

import androidx.compose.ui.graphics.RectangleShape
import com.ferrea.core.designsystem.AppSpacing
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.ferrea.core.ui.utils.AppMotion
import androidx.compose.ui.unit.Dp
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.ferrea.core.datetime.LocalAppDateFormatter
import com.ferrea.domain.units.UnitSystem
import com.ferrea.domain.model.ExerciseSet
import com.ferrea.feature.history.WorkoutSession
import com.ferrea.feature.history.components.exercise.SessionExerciseCard
import androidx.compose.ui.res.stringResource
import com.ferrea.R

@Composable
fun HistorySessionList(
    sessions: List<WorkoutSession>,
    isToday: Boolean,
    unitSystem: UnitSystem,
    listState: LazyListState,
    bottomPadding: Dp = 16.dp,
    onSetClick: (ExerciseSet, Int) -> Unit,
    onDeleteSets: (List<ExerciseSet>) -> Unit,
    onAddSet: (List<ExerciseSet>) -> Unit
) {
    val dateFormatter = LocalAppDateFormatter.current

    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = 8.dp,
            bottom = bottomPadding
        ),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        sessions.forEachIndexed { sessionIndex, session ->
            // Keyed by position, not start time: switching days updates the same card in place.
            item(key = "session_$sessionIndex") {
                val isMultiSession = sessions.size > 1

                // Only cards that return later animate, not the ones shown when the day opens.
                var hasSettled by remember { mutableStateOf(false) }
                LaunchedEffect(Unit) { hasSettled = true }

                Surface(
                    modifier = Modifier
                        .animateItem(
                            fadeInSpec = AppMotion.mediumSpec(),
                            placementSpec = AppMotion.mediumSpec(),
                            fadeOutSpec = AppMotion.mediumSpec()
                        )
                        .fillMaxWidth(),
                    color = if (isMultiSession) MaterialTheme.colorScheme.surfaceContainerLow else Color.Transparent,
                    shape = if (isMultiSession) MaterialTheme.shapes.extraLarge else RectangleShape
                ) {
                    Column(
                        modifier = Modifier.padding(if (isMultiSession) 16.dp else 0.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        val title = if (sessions.size == 1) {
                            stringResource(
                                if (isToday) R.string.history_today_overview else R.string.history_session_overview
                            )
                        } else {
                            stringResource(R.string.history_session_number, sessionIndex + 1)
                        }

                        val startTimeStr = dateFormatter.time(session.startMillis)
                        val endTimeStr = dateFormatter.time(session.endMillis)
                        val timeRange = if (startTimeStr == endTimeStr) {
                            startTimeStr
                        } else {
                            "$startTimeStr – $endTimeStr"
                        }

                        val summary = session.summary

                        DailyHeroCard(
                            title = title,
                            timeRange = timeRange,
                            targetsCleared = summary.targetsCleared,
                            volumeBuilt = summary.volumeBuilt,
                            exerciseCount = summary.exerciseCount,
                            shape = MaterialTheme.shapes.large
                        )

                        if (session.exercises.isNotEmpty()) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .animateContentSize(AppMotion.mediumSpec()),
                                verticalArrangement = Arrangement.spacedBy(AppSpacing.RowGap),
                            ) {
                                session.exercises.forEachIndexed { index, sessionExercise ->
                                    key(sessionExercise.exerciseId) {
                                        AppearingItem(animate = hasSettled) {
                                            SessionExerciseCard(
                                                exercise = sessionExercise,
                                                unit = unitSystem,
                                                isFirst = index == 0,
                                                isLast = index == session.exercises.size - 1,
                                                onSetClick = onSetClick,
                                                onDeleteSets = onDeleteSets,
                                                onAddSet = { onAddSet(sessionExercise.sets) }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AppearingItem(animate: Boolean, content: @Composable () -> Unit) {
    val visibleState = remember { MutableTransitionState(!animate).apply { targetState = true } }

    AnimatedVisibility(
        visibleState = visibleState,
        enter = AppMotion.ItemAppearEnter,
        exit = AppMotion.ItemAppearExit
    ) {
        content()
    }
}
