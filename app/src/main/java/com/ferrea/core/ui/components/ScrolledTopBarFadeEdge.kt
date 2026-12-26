package com.ferrea.core.ui.components

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.gestures.ScrollableState
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Size
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.ferrea.core.ui.utils.AppMotion

/**
 * The soft edge under the top bar where content scrolls beneath it. With a [scrollState] it grows
 * with the scroll: nothing at first, then the gradient unrolls to its full [height] over the first
 * few dp of movement, drawn each frame without recomposing. Without one it fades in once
 * [isScrolled].
 */
@Composable
fun ScrolledTopBarFadeEdge(
    isScrolled: Boolean,
    modifier: Modifier = Modifier,
    height: Dp = 32.dp,
    color: Color = MaterialTheme.colorScheme.surfaceContainerLow,
    scrollState: ScrollableState? = null
) {
    val density = LocalDensity.current
    val startPx = with(density) { SCROLLED_THRESHOLD.toPx() }
    val rampPx = with(density) { height.toPx() }

    val fallback by animateFloatAsState(
        targetValue = if (isScrolled) 1f else 0f,
        animationSpec = AppMotion.mediumSpec(),
        label = "FadeEdgeAlpha"
    )
    val progress = remember(scrollState, startPx, rampPx) {
        derivedStateOf {
            when (scrollState) {
                null -> -1f
                is LazyListState ->
                    if (scrollState.firstVisibleItemIndex > 0) 1f
                    else ((scrollState.firstVisibleItemScrollOffset - startPx) / rampPx).coerceIn(0f, 1f)
                is ScrollState -> ((scrollState.value - startPx) / rampPx).coerceIn(0f, 1f)
                else -> if (scrollState.canScrollBackward) 1f else 0f
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .drawBehind {
                val scrollProgress = progress.value
                val p = if (scrollProgress >= 0f) scrollProgress else fallback
                if (p > 0f) {
                    val visibleHeight = size.height * p
                    drawRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(color, color.copy(alpha = 0f)),
                            startY = 0f,
                            endY = visibleHeight
                        ),
                        size = Size(size.width, visibleHeight)
                    )
                }
            }
    )
}

/** Top bar background: plain at the top of the list, slightly raised once the content scrolls under it. */
@Composable
fun rememberTopBarColor(isScrolled: Boolean): Color {
    val color by animateColorAsState(
        targetValue = if (isScrolled) {
            MaterialTheme.colorScheme.surfaceContainerLow
        } else {
            MaterialTheme.colorScheme.background
        },
        animationSpec = AppMotion.mediumSpec(),
        label = "TopBarContainerColor"
    )
    return color
}

/**
 * True once content has moved far enough to meet the top bar. The small threshold skips the
 * empty padding at the top of a list, so the first pixel of a scroll does not change the bar.
 */
@Composable
fun rememberIsScrolled(state: ScrollableState?): Boolean {
    val threshold = with(LocalDensity.current) { SCROLLED_THRESHOLD.roundToPx() }
    val isScrolled by remember(state, threshold) {
        derivedStateOf {
            when (state) {
                null -> false
                is LazyListState -> state.firstVisibleItemIndex > 0 || state.firstVisibleItemScrollOffset > threshold
                is ScrollState -> state.value > threshold
                else -> state.canScrollBackward
            }
        }
    }
    return isScrolled
}

private val SCROLLED_THRESHOLD = 8.dp
