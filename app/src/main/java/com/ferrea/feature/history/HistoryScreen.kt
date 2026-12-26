package com.ferrea.feature.history

import com.ferrea.domain.TimeUnits
import com.ferrea.core.designsystem.ScreenPadding
import com.ferrea.core.ui.components.LoadingContent
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Button
import androidx.compose.material3.FloatingActionButton
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import com.ferrea.core.ui.components.sheets.ExerciseSelectionBottomSheet
import androidx.compose.material3.Icon
import com.ferrea.core.ui.components.rememberIsScrolled
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ferrea.core.ui.components.rememberTopBarColor
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.material3.Text
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.EventBusy
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.zIndex
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.delay

import com.ferrea.core.datetime.datePickerUtcMillisToLocalDayMillis
import com.ferrea.core.datetime.isSameLocalDay
import com.ferrea.core.datetime.localDayMillisToDatePickerUtcMillis
import com.ferrea.core.ui.components.EmptyStatePlaceholder
import com.ferrea.core.ui.components.ScrolledTopBarFadeEdge
import com.ferrea.core.ui.utils.AppMotion
import com.ferrea.domain.model.ExerciseSet
import com.ferrea.feature.history.components.ExportOptionsSheet
import com.ferrea.feature.history.components.HistorySessionList
import com.ferrea.feature.history.components.HistoryTopAppBar
import com.ferrea.feature.history.components.date.HistoryDatePickerDialog
import com.ferrea.feature.history.components.exercise.EditSetBottomSheet
import kotlinx.coroutines.launch
import com.ferrea.feature.history.SetPlacement
import androidx.compose.ui.res.stringResource
import com.ferrea.R
import com.ferrea.core.locale.appString

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistoryScreen(
    onOpenDrawer: () -> Unit,
    /** A day (local start-of-day millis) another screen wants shown; cleared by [onJumpHandled]. */
    jumpToDateMillis: Long? = null,
    onJumpHandled: () -> Unit = {},
    viewModel: HistoryViewModel = hiltViewModel()
) {
    LaunchedEffect(jumpToDateMillis) {
        if (jumpToDateMillis != null) {
            viewModel.selectDate(jumpToDateMillis)
            onJumpHandled()
        }
    }
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val selectedDateMillis by viewModel.selectedDateMillis.collectAsStateWithLifecycle()
    // Null until the database answers once; the standard loading state covers that moment.
    val loadedDay by viewModel.loadedDay.collectAsStateWithLifecycle()
    // While a just-tapped day is being built:
    // - the previous day had sets: keep them on screen, so the overview card rolls into the
    //   new day's values (and the exercise cards update in place) once it is ready;
    // - the previous day was empty, or nothing loaded yet: show the loading state, never a stale
    //   "No sets recorded".
    val isCurrentDay = loadedDay?.dayMillis == selectedDateMillis
    val keepsPreviousDay = loadedDay != null && !isCurrentDay && loadedDay?.sessions?.isNotEmpty() == true
    val isLoaded = isCurrentDay || keepsPreviousDay
    val sessions = if (isLoaded) loadedDay?.sessions.orEmpty() else emptyList()

    val todayMillis by viewModel.todayMillis.collectAsStateWithLifecycle()
    // Re-read the day whenever the screen comes back, and again at the next midnight.
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(lifecycle) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            while (true) {
                viewModel.refreshToday()
                val zone = ZoneId.systemDefault()
                val nextMidnight = LocalDate.now(zone).plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
                delay((nextMidnight - System.currentTimeMillis()).coerceAtLeast(1_000L) + 500L)
            }
        }
    }

    var visualSelectedDateMillis by rememberSaveable { mutableLongStateOf(todayMillis) }
    var showDatePicker by rememberSaveable { mutableStateOf(false) }
    var showExportSheet by rememberSaveable { mutableStateOf(false) }

    var editingSet by remember { mutableStateOf<ExerciseSet?>(null) }
    var showAddPicker by rememberSaveable { mutableStateOf(false) }
    var newSetTemplate by remember { mutableStateOf<ExerciseSet?>(null) }
    val allExercises by viewModel.allExercises.collectAsStateWithLifecycle()
    val allSets by viewModel.allSets.collectAsStateWithLifecycle()
    var editingSetIndex by remember { mutableIntStateOf(-1) }

    val datePickerState = rememberDatePickerState(
        initialSelectedDateMillis = localDayMillisToDatePickerUtcMillis(selectedDateMillis)
    )
    val dateScrollState = rememberLazyListState(initialFirstVisibleItemIndex = Int.MAX_VALUE / 2)
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()

    fun handleDeleteSets(setsToDelete: List<ExerciseSet>) {
        if (setsToDelete.isEmpty()) return
        snackbarHostState.currentSnackbarData?.dismiss()
        viewModel.deleteSets(setsToDelete) { message ->
            coroutineScope.launch {
                val result = snackbarHostState.showSnackbar(
                    message = message,
                    actionLabel = appString(R.string.common_undo),
                    duration = SnackbarDuration.Long
                )
                if (result == SnackbarResult.ActionPerformed) {
                    viewModel.undoDeleteSets()
                }
            }
        }
    }

    val listState = rememberLazyListState()

    LaunchedEffect(selectedDateMillis) {
        val pickerMillis = localDayMillisToDatePickerUtcMillis(selectedDateMillis)
        if (datePickerState.selectedDateMillis != pickerMillis) {
            datePickerState.selectedDateMillis = pickerMillis
        }
        listState.scrollToItem(0, 0)
    }

    if (showDatePicker) {
        HistoryDatePickerDialog(
            datePickerState = datePickerState,
            onDismiss = { showDatePicker = false },
            onDateSelected = {
                val newDate = datePickerUtcMillisToLocalDayMillis(it)
                viewModel.selectDate(newDate)
            }
        )
    }

    val isToday = remember(selectedDateMillis, todayMillis) {
        isSameLocalDay(selectedDateMillis, todayMillis)
    }
    val isPastDay = !isToday && selectedDateMillis < todayMillis

    val isListScrolled = rememberIsScrolled(listState)

    val headerColor = rememberTopBarColor(isListScrolled)

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        floatingActionButton = {
            // Past days only: today's sets are logged from the Log tab.
            AnimatedVisibility(visible = isPastDay && sessions.isNotEmpty(), enter = AppMotion.FadeInMedium, exit = AppMotion.FadeOutMedium) {
                FloatingActionButton(onClick = { showAddPicker = true }) {
                    Icon(Icons.Default.Add, contentDescription = stringResource(R.string.history_add_set))
                }
            }
        },
        topBar = {
            HistoryTopAppBar(
                headerColor = headerColor,
                visualSelectedDateMillis = visualSelectedDateMillis,
                todayMillis = todayMillis,
                selectedDateMillis = selectedDateMillis,
                hasSessions = sessions.isNotEmpty(),
                showJumpToToday = !isToday,
                onJumpToToday = { viewModel.selectDate(todayMillis) },
                dateScrollState = dateScrollState,
                onOpenDrawer = onOpenDrawer,
                onShowDatePicker = { showDatePicker = true },
                onShowExportSheet = { showExportSheet = true },
                onDateSelected = { viewModel.selectDate(it) },
                onVisualDateChanged = { visualSelectedDateMillis = it }
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = innerPadding.calculateTopPadding())
        ) {
            LoadingContent(isLoaded = isLoaded) {
            AnimatedContent(
                targetState = sessions.isEmpty(),
                transitionSpec = {
                    fadeIn(animationSpec = AppMotion.mediumSpec()) togetherWith fadeOut(animationSpec = AppMotion.mediumSpec())
                },
                label = "HistoryContentTransition"
            ) { isEmpty ->
                if (isEmpty) {
                    EmptyStatePlaceholder(
                        title = stringResource(R.string.history_empty_title),
                        subtitle = stringResource(R.string.history_empty_body),
                        icon = Icons.Outlined.EventBusy,
                        modifier = Modifier.fillMaxSize(),
                        action = if (isPastDay) {
                            {
                                Button(onClick = { showAddPicker = true }) {
                                    Icon(Icons.Default.Add, contentDescription = null)
                                    Spacer(Modifier.width(8.dp))
                                    Text(stringResource(R.string.history_add_set))
                                }
                            }
                        } else null
                    )
                } else {
                    HistorySessionList(
                        sessions = sessions,
                        // Keeps the last chip clear of the add-set FAB on past days.
                        bottomPadding = if (isPastDay) ScreenPadding.ListBottom + ScreenPadding.FabClearance else ScreenPadding.ListBottom,
                        isToday = isToday,
                        unitSystem = settings.unitSystem,
                        listState = listState,
                        onSetClick = { set, setIndex ->
                            editingSet = set
                            editingSetIndex = setIndex
                        },
                        onDeleteSets = { setsToDelete ->
                            handleDeleteSets(setsToDelete)
                        },
                        onAddSet = { cardSets ->
                            newSetTemplate = viewModel.nextSetTemplate(cardSets, selectedDateMillis)
                        }
                    )
                }
            }
            }

            ScrolledTopBarFadeEdge(
                isScrolled = isListScrolled,
                scrollState = listState,
                color = headerColor,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .zIndex(1f)
            )
        }
    }

    editingSet?.let { setToEdit ->
        EditSetBottomSheet(
            set = setToEdit,
            index = editingSetIndex,
            unit = settings.unitSystem,
            exercise = viewModel.getExerciseById(setToEdit.exerciseId),
            onDeleteSet = { set ->
                handleDeleteSets(listOf(set))
            },
            onUpdateSet = { setId, reps, weight, isWarmup, durationSeconds ->
                viewModel.updateSetRepsAndWeight(setId, reps, weight, isWarmup, durationSeconds)
            },
            onDismissRequest = { editingSet = null }
        )
    }

    if (showAddPicker) {
        ExerciseSelectionBottomSheet(
            exercises = allExercises.filter { !it.isArchived },
            allSets = allSets,
            settings = settings,
            onDismissRequest = { showAddPicker = false },
            onExerciseSelected = { exerciseId ->
                newSetTemplate = viewModel.newSetTemplate(exerciseId, selectedDateMillis)
            },
            showSuggested = false
        )
    }

    newSetTemplate?.let { template ->
        EditSetBottomSheet(
            set = template,
            index = 0,
            unit = settings.unitSystem,
            exercise = viewModel.getExerciseById(template.exerciseId),
            onDeleteSet = { },
            onUpdateSet = { _, _, _, _, _ -> },
            onDismissRequest = { newSetTemplate = null },
            isNew = true,
            sameExerciseTimes = allSets
                .filter { it.exerciseId == template.exerciseId && it.timestamp in selectedDateMillis until selectedDateMillis + TimeUnits.DAY_MS }
                .map { it.timestamp }
                .sorted(),
            otherSetTimes = allSets.map { it.timestamp },
            dayMillis = selectedDateMillis,
            onAddSet = { reps, weight, isWarmup, timestamp, durationSeconds ->
                viewModel.addPastSet(template.exerciseId, reps, weight, isWarmup, timestamp, durationSeconds)
            }
        )
    }

    if (showExportSheet) {
        ExportOptionsSheet(
            dateMillis = selectedDateMillis,
            sessions = sessions,
            unitSystem = settings.unitSystem,
            onDismiss = { showExportSheet = false }
        )
    }
}
