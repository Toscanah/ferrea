package com.ferrea.feature.trend

import com.ferrea.core.ui.components.sheets.JsonExportSheet
import java.time.LocalDate
import kotlinx.coroutines.launch
import androidx.compose.material.icons.filled.IosShare
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import com.ferrea.core.ui.components.rememberIsScrolled
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ferrea.core.ui.components.rememberTopBarColor
import com.ferrea.core.ui.components.LoadingContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.ferrea.core.ui.utils.rememberCurrentDay
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.ferrea.core.ui.components.ScrolledTopBarFadeEdge
import com.ferrea.feature.trend.exercise.ExerciseDashboard
import com.ferrea.feature.trend.general.GeneralDashboard
import androidx.compose.ui.res.stringResource
import com.ferrea.R

/** Saved-state key a detail screen sets to open an exercise in By exercise when it closes. */
const val OPEN_STATS_EXERCISE_KEY = "open_stats_exercise"

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TrendScreen(
    onOpenDrawer: () -> Unit,
    onAction: (DashboardAction) -> Unit,
    openExerciseId: String? = null,
    onOpenExerciseHandled: () -> Unit = {},
    viewModel: TrendViewModel = hiltViewModel()
) {
    var selectedTabIndex by rememberSaveable { mutableIntStateOf(0) }

    // A row tapped in the tonnage ranking or a category list opens that exercise here.
    LaunchedEffect(openExerciseId) {
        if (openExerciseId != null) {
            viewModel.setTrendExercise(openExerciseId)
            selectedTabIndex = 1
            onOpenExerciseHandled()
        }
    }
    val isDataLoaded by viewModel.isDataLoaded.collectAsStateWithLifecycle()
    val allSets by viewModel.allSets.collectAsStateWithLifecycle()
    val allExercises by viewModel.allExercises.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val isSupporter by viewModel.isSupporter.collectAsStateWithLifecycle()
    val isSupportCardDismissed by viewModel.isSupportCardDismissed.collectAsStateWithLifecycle()
    val selectedTrendExerciseId by viewModel.selectedTrendExerciseId.collectAsStateWithLifecycle()
    val trainingDayStatus by viewModel.trainingDayStatus.collectAsStateWithLifecycle()
    val strength by viewModel.strength.collectAsStateWithLifecycle()
    val strengthRange by viewModel.strengthRange.collectAsStateWithLifecycle()
    val currentDay by rememberCurrentDay()
    LaunchedEffect(currentDay) { viewModel.refreshToday(currentDay) }

    val generalListState = rememberLazyListState()
    val exerciseListState = rememberLazyListState()
    val activeListState = if (selectedTabIndex == 0) generalListState else exerciseListState
    val isScrolled = rememberIsScrolled(activeListState)

    val topBarContainerColor = rememberTopBarColor(isScrolled)

    val scope = rememberCoroutineScope()
    var statsReport by remember { mutableStateOf<String?>(null) }
    val hasWorkingSets = remember(allSets) { allSets.any { !it.isWarmup } }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(topBarContainerColor)
            ) {
                CenterAlignedTopAppBar(
                    navigationIcon = {
                        IconButton(onClick = onOpenDrawer) {
                            Icon(Icons.Default.Menu, contentDescription = stringResource(R.string.common_menu))
                        }
                    },
                    title = {
                        Text(
                            stringResource(R.string.nav_stats),
                            style = MaterialTheme.typography.titleMedium,
                            textAlign = TextAlign.Center
                        )
                    },
                    actions = {
                        // Same icon and rule as History's export: shown once there is data.
                        if (hasWorkingSets) {
                            IconButton(onClick = { scope.launch { statsReport = viewModel.buildStatsExport() } }) {
                                Icon(Icons.Default.IosShare, contentDescription = stringResource(R.string.stats_export))
                            }
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = Color.Transparent
                    )
                )

                PrimaryTabRow(
                    selectedTabIndex = selectedTabIndex,
                    containerColor = Color.Transparent,
                    contentColor = MaterialTheme.colorScheme.primary,
                ) {
                    Tab(
                        selected = selectedTabIndex == 0,
                        onClick = { selectedTabIndex = 0 },
                        text = { Text(stringResource(R.string.stats_overview), style = MaterialTheme.typography.titleSmall) }
                    )
                    Tab(
                        selected = selectedTabIndex == 1,
                        onClick = { selectedTabIndex = 1 },
                        text = { Text(stringResource(R.string.stats_by_exercise), style = MaterialTheme.typography.titleSmall) }
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = innerPadding.calculateTopPadding())
        ) {
            LoadingContent(isLoaded = isDataLoaded) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp)
                ) {
                    when (selectedTabIndex) {
                        0 -> {
                            GeneralDashboard(
                                listState = generalListState,
                                allSets = allSets,
                                allExercises = allExercises,
                                settings = settings,
                                isSupporter = isSupporter,
                                isSupportCardDismissed = isSupportCardDismissed,
                                getProgression = { id, sets -> viewModel.getExerciseProgression(id, sets) },
                                onDismissSupportCard = viewModel::dismissSupportCard,
                                onAction = onAction,
                                trainingDays = trainingDayStatus,
                                strength = strength,
                                strengthRange = strengthRange,
                                onStrengthRangeSelected = viewModel::setStrengthRange,
                                contentPadding = innerPadding
                            )
                        }

                        1 -> {
                            ExerciseDashboard(
                                listState = exerciseListState,
                                allSets = allSets,
                                allExercises = allExercises,
                                settings = settings,
                                selectedExerciseId = selectedTrendExerciseId ?: "-1",
                                getProgression = { id -> viewModel.getExerciseProgression(id) },
                                onExerciseSelected = viewModel::setTrendExercise,
                                contentPadding = innerPadding
                            )
                        }
                    }
                }
            }

            ScrolledTopBarFadeEdge(
                isScrolled = isScrolled,
                scrollState = activeListState,
                color = topBarContainerColor,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .zIndex(1f)
            )
        }
    }

    statsReport?.let { report ->
        JsonExportSheet(
            title = stringResource(R.string.stats_export),
            description = stringResource(R.string.stats_export_desc),
            report = report,
            fileName = "ferrea_stats_${LocalDate.now()}.json",
            onDismiss = { statsReport = null }
        )
    }
}
