package com.ferrea.core.ui.utils

import androidx.compose.animation.core.Animatable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue

/** What a sorted list shows now ([shown]) and how opaque its rows are while the order changes ([alpha]). */
class FadeSwap<T> internal constructor(val shown: T, private val opacity: Animatable<Float, *>) {
    /** Read inside `graphicsLayer { }` so the fade never recomposes the screen. */
    val alpha: Float get() = opacity.value
}

/**
 * For a list whose order the user flips: when [requested] changes, the rows fade out, switch to the new order
 * and fade back in. Pass [FadeSwap.shown] to the sorting and [FadeSwap.alpha] to the rows' graphics layer, and
 * keep [requested] for anything that should answer at once, such as the sort icon. The list stays lazy.
 */
@Composable
fun <T> rememberFadeSwap(requested: T): FadeSwap<T> {
    var shown by remember { mutableStateOf(requested) }
    val opacity = remember { Animatable(1f) }
    LaunchedEffect(requested) {
        if (requested == shown) return@LaunchedEffect
        opacity.animateTo(0f, AppMotion.fastSpec())
        shown = requested
        opacity.animateTo(1f, AppMotion.fastSpec())
    }
    return FadeSwap(shown, opacity)
}
