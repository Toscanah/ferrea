package com.ferrea.feature.trend.general

import com.ferrea.domain.text.Words
import com.ferrea.domain.text.Phrase

/**
 * The words for the overall trend ([com.ferrea.domain.progression.TrendEngine]). Stats no longer shows it:
 * the strength card replaced the banner. The score details sheet and the replay test still read it.
 * [statusStep] is null while there is not enough history to compare; zero active lifts in the last week
 * reads "Resting" whatever the trend is.
 */
internal fun adaptationBannerTitle(activeExercisesCount: Int, statusStep: Int?): String = when {
    activeExercisesCount == 0 -> Words(Phrase.TREND_RESTING)
    statusStep == null -> Words(Phrase.TREND_BUILDING)
    statusStep <= -2 -> Words(Phrase.TREND_DECREASING)
    statusStep == -1 -> Words(Phrase.TREND_SLIGHT_DECREASE)
    statusStep == 0 -> Words(Phrase.TREND_STABLE)
    statusStep == 1 -> Words(Phrase.TREND_INCREASING)
    statusStep == 2 -> Words(Phrase.TREND_STRONG_PROGRESS)
    else -> Words(Phrase.TREND_LARGE_INCREASE)
}
