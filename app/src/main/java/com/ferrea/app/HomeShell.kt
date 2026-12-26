package com.ferrea.app

import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.material3.DrawerState
import androidx.compose.runtime.remember
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ShowChart
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.History
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import java.time.ZoneId
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.ferrea.core.ui.components.nav.AppSidebar
import com.ferrea.core.ui.utils.AppMotion
import com.ferrea.feature.history.HistoryScreen
import com.ferrea.feature.logging.LoggingScreen
import com.ferrea.feature.trend.DashboardAction
import com.ferrea.feature.trend.ProgressionDetailRoute
import com.ferrea.feature.trend.TonnageDetailRoute
import com.ferrea.feature.trend.StrengthDetailRoute
import com.ferrea.feature.trend.TrendScreen
import kotlinx.coroutines.launch
import androidx.annotation.StringRes
import androidx.compose.ui.res.stringResource
import com.ferrea.R

private enum class TopTab(
    @get:StringRes val label: Int,
    val icon: ImageVector,
    val route: Any,
) {
    History(R.string.nav_history, Icons.Filled.History, HistoryTab),
    Log(R.string.nav_log, Icons.Filled.Add, LogTab),
    Trend(R.string.nav_stats, Icons.AutoMirrored.Filled.ShowChart, TrendTab),
}

@Composable
fun HomeShell(
    rootNavController: NavHostController,
    onTutorialClick: () -> Unit,
    onSupportClick: () -> Unit,
    openStatsExerciseId: String? = null,
    onStatsExerciseOpened: () -> Unit = {},
    mainViewModel: MainViewModel = hiltViewModel()
) {
    val isSupporter by mainViewModel.isSupporter.collectAsStateWithLifecycle()
    val tabNavController = rememberNavController()
    // Not saved, so the drawer is always closed when coming back to this screen.
    val drawerState = remember { DrawerState(DrawerValue.Closed) }
    val scope = rememberCoroutineScope()

    val openDrawer: () -> Unit = { scope.launch { drawerState.open() } }

    // A day another tab asked History to show (Stats consistency grid); History clears it once used.
    var historyJumpMillis by rememberSaveable { mutableStateOf<Long?>(null) }

    ModalNavigationDrawer(
        drawerState = drawerState,
        modifier = Modifier.background(MaterialTheme.colorScheme.background),
        drawerContent = {
            AppSidebar(
                drawerState = drawerState,
                scope = scope,
                onSettingsClick = { rootNavController.navigate(SettingsRoute) },
                onExerciseLibraryClick = { rootNavController.navigate(ExerciseLibraryRoute) },
                onTutorialClick = onTutorialClick,
                onSupportClick = onSupportClick,
                onAboutClick = { rootNavController.navigate(AboutRoute) },
                onBackupClick = { rootNavController.navigate(BackupRoute) },
                isSupporter = isSupporter,
                showSupport = AppFeatures.TIPS_ENABLED
            )
        }
    ) {
        Scaffold(
            bottomBar = { TabBottomBar(tabNavController) }
        ) { innerPadding ->
            NavHost(
                navController = tabNavController,
                startDestination = LogTab,
                modifier = Modifier
                    .padding(bottom = innerPadding.calculateBottomPadding())
                    .consumeWindowInsets(PaddingValues(bottom = innerPadding.calculateBottomPadding())),
                enterTransition = { AppMotion.FadeInMedium },
                exitTransition = { AppMotion.FadeOutMedium }
            ) {
                composable<HistoryTab> {
                    HistoryScreen(
                        onOpenDrawer = openDrawer,
                        jumpToDateMillis = historyJumpMillis,
                        onJumpHandled = { historyJumpMillis = null }
                    )
                }
                composable<LogTab> {
                    LoggingScreen(
                        onOpenDrawer = openDrawer,
                        onNavigateToLibrary = { rootNavController.navigate(ExerciseLibraryRoute) }
                    )
                }
                composable<TrendTab> {
                    TrendScreen(
                        onOpenDrawer = openDrawer,
                        openExerciseId = openStatsExerciseId,
                        onOpenExerciseHandled = onStatsExerciseOpened,
                        onAction = { action ->
                            when (action) {
                                is DashboardAction.OpenProgressionDetail -> {
                                    rootNavController.navigate(
                                        ProgressionDetailRoute(categoryName = action.category.name)
                                    )
                                }

                                is DashboardAction.OpenTonnageDetail -> {
                                    rootNavController.navigate(
                                        TonnageDetailRoute
                                    )
                                }

                                is DashboardAction.OpenStrengthDetail -> {
                                    rootNavController.navigate(
                                        StrengthDetailRoute
                                    )
                                }

                                is DashboardAction.OpenSupport -> onSupportClick()

                                is DashboardAction.OpenHistoryDay -> {
                                    historyJumpMillis = action.date
                                        .atStartOfDay(ZoneId.systemDefault())
                                        .toInstant()
                                        .toEpochMilli()
                                    tabNavController.navigateToTab(HistoryTab)
                                }
                            }
                        }
                    )
                }
            }
        }
    }
}

/** Switches tab the way the bottom bar does, keeping each tab's saved state. */
private fun NavHostController.navigateToTab(route: Any) {
    navigate(route) {
        popUpTo(graph.findStartDestination().id) {
            saveState = true
        }
        launchSingleTop = true
        restoreState = true
    }
}

@Composable
private fun TabBottomBar(tabNavController: NavHostController) {
    val backStackEntry by tabNavController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination

    NavigationBar {
        TopTab.entries.forEach { tab ->
            val selected = currentDestination
                ?.hierarchy
                ?.any { it.hasRoute(tab.route::class) } == true

            NavigationBarItem(
                selected = selected,
                onClick = { tabNavController.navigateToTab(tab.route) },
                icon = { Icon(tab.icon, contentDescription = stringResource(tab.label)) },
                label = { Text(stringResource(tab.label)) }
            )
        }
    }
}
