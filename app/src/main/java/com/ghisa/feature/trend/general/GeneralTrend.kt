package com.ghisa.feature.trend.general

/**
 * The words for the overall trend ([com.ghisa.domain.progression.TrendEngine]). Stats no longer shows it:
 * the strength card replaced the banner. The score details sheet and the replay test still read it.
 * [statusStep] is null while there is not enough history to compare; zero active lifts in the last week
 * reads "Resting" whatever the trend is.
 */
internal fun adaptationBannerTitle(activeExercisesCount: Int, statusStep: Int?): String = when {
    activeExercisesCount == 0 -> "Resting"
    statusStep == null -> "Building baseline"
    statusStep <= -2 -> "Decreasing"
    statusStep == -1 -> "Slight decrease"
    statusStep == 0 -> "Stable"
    statusStep == 1 -> "Increasing"
    statusStep == 2 -> "Strong progress"
    else -> "Large increase"
}
