package com.ferrea.core.ui.utils

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.TweenSpec
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut

object AppMotion {
    const val DurationFast = 150
    const val DurationMedium = 200
    const val DurationLong = 250
    const val DurationNav = 350

    /** Loading faster than this shows no spinner at all. */
    const val LoadingSpinnerDelayMs = 300L

    /** Hold-to-repeat buttons: wait this long before repeating, then repeat at this interval. */
    const val RepeatInitialDelayMs = 400L
    const val RepeatIntervalMs = 100L

    /** The date strip waits this long after a swipe settles before it loads the day. */
    const val DateSettleDelayMs = 300L

    /** The rest timer redraws once a second. */
    const val TimerTickMs = 1000L

    /** The scrollbar stays visible this long after the list stops moving. */
    const val ScrollbarHideDelayMs = 1200L

    /** The trend graph draws itself in over this long, then its axis labels fade in. */
    const val DurationGraphDraw = 700
    const val DurationGraphAxis = 300

    /** The drawer closes once the outgoing screen has faded, so its closing is never seen. */
    const val DrawerSnapDelayMs = 200L

    val StandardEasing: Easing = FastOutSlowInEasing

    fun <T> fastSpec(easing: Easing = StandardEasing): TweenSpec<T> =
        tween(durationMillis = DurationFast, easing = easing)

    fun <T> mediumSpec(easing: Easing = StandardEasing): TweenSpec<T> =
        tween(durationMillis = DurationMedium, easing = easing)

    fun <T> longSpec(easing: Easing = StandardEasing): TweenSpec<T> =
        tween(durationMillis = DurationLong, easing = easing)

    fun <T> navSpec(easing: Easing = StandardEasing): TweenSpec<T> =
        tween(durationMillis = DurationNav, easing = easing)

    val FadeInMedium: EnterTransition = fadeIn(animationSpec = mediumSpec())
    val FadeOutMedium: ExitTransition = fadeOut(animationSpec = mediumSpec())

    /** Panels that open and close along one axis: size and opacity move together. */
    val ExpandVerticallyEnter: EnterTransition = fadeIn(animationSpec = mediumSpec()) +
            androidx.compose.animation.expandVertically(animationSpec = mediumSpec())
    val ShrinkVerticallyExit: ExitTransition = fadeOut(animationSpec = mediumSpec()) +
            androidx.compose.animation.shrinkVertically(animationSpec = mediumSpec())
    val ExpandHorizontallyEnter: EnterTransition = fadeIn(animationSpec = mediumSpec()) +
            androidx.compose.animation.expandHorizontally(animationSpec = mediumSpec())
    val ShrinkHorizontallyExit: ExitTransition = fadeOut(animationSpec = mediumSpec()) +
            androidx.compose.animation.shrinkHorizontally(animationSpec = mediumSpec())

    val ItemAppearEnter: EnterTransition = fadeIn(animationSpec = mediumSpec()) +
            androidx.compose.animation.slideInVertically(animationSpec = mediumSpec()) { height -> height / 3 }

    val ItemAppearExit: ExitTransition = fadeOut(animationSpec = mediumSpec()) +
            androidx.compose.animation.slideOutVertically(animationSpec = mediumSpec()) { height -> height / 3 }
}
