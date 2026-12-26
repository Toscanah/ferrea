package com.ferrea.app

import androidx.navigation.NavHostController
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.getValue
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.AnimatedContentTransitionScope.SlideDirection
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavBackStackEntry
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.ferrea.core.ui.utils.AppMotion
import com.ferrea.domain.model.progression.ProgressionCategory
import com.ferrea.feature.about.AboutScreen
import com.ferrea.feature.backup.BackupScreen
import com.ferrea.feature.exercise.ExerciseEditScreen
import com.ferrea.feature.exercise.ExerciseLibraryScreen
import com.ferrea.feature.exercise.archived.ArchivedExercisesScreen
import com.ferrea.feature.settings.SettingsScreen
import com.ferrea.feature.support.SupportScreen
import com.ferrea.feature.trend.ProgressionDetailRoute
import com.ferrea.feature.trend.TonnageDetailRoute
import com.ferrea.feature.trend.StrengthDetailRoute
import com.ferrea.feature.trend.OPEN_STATS_EXERCISE_KEY
import com.ferrea.feature.trend.general.components.ProgressionDetailScreen
import com.ferrea.feature.trend.general.components.StrengthDetailScreen
import com.ferrea.feature.trend.general.components.TonnageDetailScreen
import kotlinx.serialization.Serializable

@Serializable
object HomeGraph

@Serializable
object HistoryTab

@Serializable
object LogTab

@Serializable
object TrendTab

@Serializable
object SettingsRoute

@Serializable
object SupportRoute

@Serializable
object AboutRoute

@Serializable
object BackupRoute

@Serializable
object ExerciseLibraryRoute

@Serializable
object ArchivedExercisesRoute

@Serializable
data class ExerciseEditRoute(val exerciseId: String = "")

private const val ARCHIVED_EXERCISE_KEY = "archived_exercise_id"

// Admin Variable: Set to true for scale/shrink predictive back transitions, false for horizontal slides.
private const val USE_PREDICTIVE_SCALE_TRANSITIONS = false

private val FullscreenEnterTransition: (AnimatedContentTransitionScope<NavBackStackEntry>.() -> EnterTransition) =
    {
        if (USE_PREDICTIVE_SCALE_TRANSITIONS) {
            scaleIn(initialScale = 0.92f, animationSpec = AppMotion.navSpec()) + fadeIn(
                animationSpec = AppMotion.navSpec()
            )
        } else {
            slideIntoContainer(
                towards = SlideDirection.Left,
                animationSpec = AppMotion.navSpec()
            )
        }
    }

private val FullscreenExitTransition: (AnimatedContentTransitionScope<NavBackStackEntry>.() -> ExitTransition) =
    {
        if (USE_PREDICTIVE_SCALE_TRANSITIONS) {
            scaleOut(targetScale = 0.92f, animationSpec = AppMotion.navSpec()) + fadeOut(
                animationSpec = AppMotion.navSpec()
            )
        } else {
            slideOutOfContainer(
                towards = SlideDirection.Left,
                animationSpec = AppMotion.navSpec()
            ) { it / 4 } + fadeOut(tween(AppMotion.DurationNav / 2))
        }
    }

private val FullscreenPopEnterTransition: (AnimatedContentTransitionScope<NavBackStackEntry>.() -> EnterTransition) =
    {
        if (USE_PREDICTIVE_SCALE_TRANSITIONS) {
            scaleIn(initialScale = 0.92f, animationSpec = AppMotion.navSpec()) + fadeIn(
                animationSpec = AppMotion.navSpec()
            )
        } else {
            slideIntoContainer(
                towards = SlideDirection.Right,
                animationSpec = AppMotion.navSpec()
            ) { it / 4 } + fadeIn(tween(AppMotion.DurationNav / 2))
        }
    }

private val FullscreenPopExitTransition: (AnimatedContentTransitionScope<NavBackStackEntry>.() -> ExitTransition) =
    {
        if (USE_PREDICTIVE_SCALE_TRANSITIONS) {
            scaleOut(targetScale = 0.92f, animationSpec = AppMotion.navSpec()) + fadeOut(
                animationSpec = AppMotion.navSpec()
            )
        } else {
            slideOutOfContainer(
                towards = SlideDirection.Right,
                animationSpec = AppMotion.navSpec()
            )
        }
    }

@Composable
fun AppNavHost(
    onTutorialClick: () -> Unit
) {
    val rootNavController = rememberNavController()

    NavHost(
        navController = rootNavController,
        startDestination = HomeGraph,
        modifier = Modifier.background(MaterialTheme.colorScheme.background),
        // Applied to all composables by default:
        enterTransition = FullscreenEnterTransition,
        exitTransition = FullscreenExitTransition,
        popEnterTransition = FullscreenPopEnterTransition,
        popExitTransition = FullscreenPopExitTransition
    ) {
        composable<HomeGraph>(
            // Only override where the default shouldn't apply:
            enterTransition = { EnterTransition.None },
            popExitTransition = { ExitTransition.None }
        ) { homeEntry ->
            val openStatsExerciseId by homeEntry.savedStateHandle
                .getStateFlow<String?>(OPEN_STATS_EXERCISE_KEY, null)
                .collectAsStateWithLifecycle()
            HomeShell(
                rootNavController = rootNavController,
                onTutorialClick = onTutorialClick,
                onSupportClick = { rootNavController.navigate(SupportRoute) },
                openStatsExerciseId = openStatsExerciseId,
                onStatsExerciseOpened = { homeEntry.savedStateHandle[OPEN_STATS_EXERCISE_KEY] = null }
            )
        }

        composable<ProgressionDetailRoute> { backStackEntry ->
            val args = backStackEntry.toRoute<ProgressionDetailRoute>()
            ProgressionDetailScreen(
                category = ProgressionCategory.valueOf(args.categoryName),
                onBackClick = { rootNavController.popBackStack() },
                onExerciseClick = { id -> rootNavController.openStatsExercise(id) }
            )
        }

        composable<TonnageDetailRoute> {
            TonnageDetailScreen(
                onBackClick = { rootNavController.popBackStack() },
                onExerciseClick = { id -> rootNavController.openStatsExercise(id) }
            )
        }

        composable<StrengthDetailRoute> {
            StrengthDetailScreen(
                onBackClick = { rootNavController.popBackStack() },
                onExerciseClick = { id -> rootNavController.openStatsExercise(id) }
            )
        }

        composable<SettingsRoute> {
            SettingsScreen(onBack = { rootNavController.popBackStack() })
        }

        composable<SupportRoute> {
            SupportScreen(onBack = { rootNavController.popBackStack() })
        }

        composable<BackupRoute> {
            BackupScreen(onBack = { rootNavController.popBackStack() })
        }

        composable<AboutRoute> {
            AboutScreen(onBack = { rootNavController.popBackStack() })
        }

        composable<ExerciseLibraryRoute> { backStackEntry ->
            val archivedExerciseId by backStackEntry.savedStateHandle
                .getStateFlow<String?>(ARCHIVED_EXERCISE_KEY, null)
                .collectAsStateWithLifecycle()

            ExerciseLibraryScreen(
                archivedExerciseId = archivedExerciseId,
                onArchiveHandled = { backStackEntry.savedStateHandle[ARCHIVED_EXERCISE_KEY] = null },
                onBack = { rootNavController.popBackStack() },
                onAdd = { rootNavController.navigate(ExerciseEditRoute()) },
                onEdit = { id -> rootNavController.navigate(ExerciseEditRoute(id)) },
                onOpenArchived = { rootNavController.navigate(ArchivedExercisesRoute) }
            )
        }

        composable<ArchivedExercisesRoute> {
            ArchivedExercisesScreen(onBack = { rootNavController.popBackStack() })
        }

        composable<ExerciseEditRoute> { backStackEntry ->
            val route = backStackEntry.toRoute<ExerciseEditRoute>()
            ExerciseEditScreen(
                exerciseId = route.exerciseId.takeUnless { it.isEmpty() },
                onBack = { rootNavController.popBackStack() },
                onArchived = { id ->
                    rootNavController.previousBackStackEntry?.savedStateHandle?.set(ARCHIVED_EXERCISE_KEY, id)
                    rootNavController.popBackStack()
                }
            )
        }
    }
}

/** Closes a Stats detail screen and opens [exerciseId] in Stats > By exercise. */
private fun NavHostController.openStatsExercise(exerciseId: String) {
    previousBackStackEntry?.savedStateHandle?.set(OPEN_STATS_EXERCISE_KEY, exerciseId)
    popBackStack()
}
