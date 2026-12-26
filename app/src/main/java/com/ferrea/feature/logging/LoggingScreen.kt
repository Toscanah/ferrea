package com.ferrea.feature.logging

import com.ferrea.app.DevFlags
import com.ferrea.core.ui.components.rememberIsScrolled
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ferrea.core.ui.components.rememberTopBarColor
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.material3.SuggestionChipDefaults
import androidx.compose.material3.SuggestionChip
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.core.content.ContextCompat
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import com.ferrea.domain.progression.WorkoutRecommendationEngine
import com.ferrea.app.MainViewModel
import com.ferrea.core.datetime.DateUtils
import com.ferrea.core.ui.utils.rememberCurrentDay
import java.time.ZoneId
import com.ferrea.core.ui.components.EmptyStatePlaceholder
import com.ferrea.core.ui.components.ScrolledTopBarFadeEdge
import com.ferrea.core.ui.components.sheets.ExerciseSelectionBottomSheet
import com.ferrea.feature.logging.components.ExerciseSuggestion
import com.ferrea.feature.logging.components.form.LoggingForm
import androidx.compose.ui.res.stringResource
import com.ferrea.R

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun LoggingScreen(
    onOpenDrawer: () -> Unit,
    onNavigateToLibrary: () -> Unit = {},
    viewModel: LoggingViewModel = hiltViewModel(),
    mainViewModel: MainViewModel = hiltViewModel()
) {
    var selectedDateMillis by rememberSaveable { mutableStateOf<Long?>(null) }
    val allSets by viewModel.allSets.collectAsStateWithLifecycle(initialValue = emptyList())
    val allExercises by viewModel.allExercises.collectAsStateWithLifecycle(initialValue = emptyList())
    val activeExercises by viewModel.activeExercises.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()

    val selectedExerciseId by viewModel.selectedLoggingExerciseId.collectAsStateWithLifecycle()
    val selectedExercise = remember(allExercises, selectedExerciseId) {
        allExercises.find { it.id == selectedExerciseId }
    }

    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val selectedExerciseSets = remember(allSets, selectedExerciseId) {
        allSets.filter { it.exerciseId == selectedExerciseId }
    }

    val progressionState = remember(allSets, selectedExerciseId, allExercises, settings) {
        viewModel.getExerciseProgression(selectedExerciseId)
    }

    val context = LocalContext.current
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            viewModel.updateActiveSessionNotification(selectedExerciseId)
        }
    }

    val appState by mainViewModel.appState.collectAsStateWithLifecycle()
    val shouldAskForNotifications = settings.activeSessionNotification &&
        appState?.hasCompletedOnboarding == true &&
        appState?.hasRequestedNotificationPermission == false

    // Asked once, after the welcome sheet has closed.
    LaunchedEffect(shouldAskForNotifications) {
        if (shouldAskForNotifications &&
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            mainViewModel.updateAppState { it.copy(hasRequestedNotificationPermission = true) }
            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    LaunchedEffect(selectedExerciseId, allSets, settings.activeSessionNotification) {
        viewModel.updateActiveSessionNotification(selectedExerciseId)
    }

    val currentDay by rememberCurrentDay()
    val currentSelectedDate = selectedDateMillis
        ?: currentDay.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
    val startOfDay = remember(currentSelectedDate) {
        DateUtils.startOfDayMillis(currentSelectedDate)
    }
    val endOfDay = remember(currentSelectedDate) {
        DateUtils.endOfDayMillis(currentSelectedDate)
    }
    val setsForDay = remember(selectedExerciseSets, startOfDay, endOfDay) {
        selectedExerciseSets.filter { it.timestamp in startOfDay..endOfDay }
            .sortedByDescending { it.timestamp }
    }
    
    val latestGlobalSet = remember(allSets, startOfDay, endOfDay) {
        allSets.filter { it.timestamp in startOfDay..endOfDay }
            .maxByOrNull { it.timestamp }
    }

    val showExerciseSelection = rememberSaveable { mutableStateOf(false) }

    if (showExerciseSelection.value) {
        ExerciseSelectionBottomSheet(
            exercises = activeExercises,
            allSets = allSets,
            settings = settings,
            onDismissRequest = { showExerciseSelection.value = false },
            onExerciseSelected = { exerciseId ->
                viewModel.selectLoggingExercise(exerciseId)
                showExerciseSelection.value = false
            },
            onNavigateToLibrary = onNavigateToLibrary
        )
    }

    val contentScrollState = rememberScrollState()
    val isScrolled = rememberIsScrolled(contentScrollState)

    val topBarContainerColor = rememberTopBarColor(isScrolled)

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            CenterAlignedTopAppBar(
                navigationIcon = {
                    IconButton(onClick = onOpenDrawer) {
                        Icon(Icons.Default.Menu, contentDescription = stringResource(R.string.common_menu))
                    }
                },
                title = {
                    Text(
                        stringResource(R.string.log_title), style = MaterialTheme.typography.titleMedium,
                        textAlign = TextAlign.Center
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = topBarContainerColor,
                )
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(Unit) {
                        detectTapGestures(onTap = {
                            focusManager.clearFocus()
                            keyboardController?.hide()
                        })
                    }
            ) {
                if (selectedExerciseId != "-1") {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .verticalScroll(contentScrollState)
                    ) {
                        ExerciseSuggestion(
                            selectedExerciseId = selectedExerciseId,
                            progressionState = progressionState,
                            unitSystem = settings.unitSystem,
                            plannedSets = selectedExercise?.plannedSets
                        )
                    }
                } else {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .weight(1f)
                    ) {
                        val isFirstTimeUser = allSets.isEmpty()

                        EmptyStatePlaceholder(
                            title = stringResource(
                            if (isFirstTimeUser) R.string.log_first_title else R.string.log_pick_title
                        ),
                            subtitle = stringResource(
                            if (isFirstTimeUser) R.string.log_first_body else R.string.log_pick_body
                        ),
                            icon = Icons.Outlined.FitnessCenter,
                            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)
                        )

                        val MAX_VISIBLE_SUGGESTIONS = 3
                        val suggestedExercises = remember(allSets, allExercises, settings) {
                            WorkoutRecommendationEngine.getSuggestedExercises(
                                sets = allSets,
                                allExercises = allExercises,
                                settings = settings
                            ).take(MAX_VISIBLE_SUGGESTIONS)
                        }

                        if (suggestedExercises.isNotEmpty()) {
                            Text(
                                text = stringResource(R.string.log_suggested_today),
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(top = 24.dp, bottom = 8.dp)
                            )

                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)
                            ) {
                                suggestedExercises.forEach { exercise ->
                                    SuggestionChip(
                                        onClick = { viewModel.selectLoggingExercise(exercise.id) },
                                        label = {
                                            Text(
                                                text = exercise.name,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        },
                                        colors = SuggestionChipDefaults.suggestionChipColors(
                                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                                        ),
                                        border = null
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(32.dp))
                        }
                    }
                }

                LoggingForm(
                    selectedExerciseId = selectedExerciseId,
                    exercise = selectedExercise,
                    exerciseProgression = progressionState,
                    stepScale = viewModel.getWeightScale(selectedExerciseId),
                    unitSystem = settings.unitSystem,
                    hasSeenWarmupHint = appState?.hasSeenWarmupHint,
                    onDismissWarmupHint = {
                        mainViewModel.updateAppState { it.copy(hasSeenWarmupHint = true) }
                    },
                    onLogSet = { reps, weight, timestamp, isWarmup, durationSeconds ->
                        viewModel.addSet(
                            exerciseId = selectedExerciseId,
                            reps = reps,
                            weight = weight,
                            note = "",
                            timestamp = timestamp,
                            isWarmup = isWarmup,
                            durationSeconds = durationSeconds
                        )
                    },
                    onExerciseClick = { showExerciseSelection.value = true },
                    onClearExercise = if (DevFlags.SHOW_CLEAR_EXERCISE) {
                        { viewModel.selectLoggingExercise("-1") }
                    } else {
                        null
                    },
                    selectedDateMillis = selectedDateMillis,
                    onDateMillisChange = { selectedDateMillis = it },
                    setsForDay = setsForDay,
                    latestGlobalSet = latestGlobalSet
                )
            }

            ScrolledTopBarFadeEdge(
                isScrolled = isScrolled,
                scrollState = contentScrollState,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .zIndex(1f)
            )
        }
    }
}
