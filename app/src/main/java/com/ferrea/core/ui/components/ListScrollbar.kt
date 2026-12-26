package com.ferrea.core.ui.components

import com.ferrea.core.designsystem.AppAlpha
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.ScrollableState
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.verticalDrag
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.ferrea.core.ui.utils.AppMotion
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.filter
import kotlin.math.roundToInt

/**
 * A thin scrollbar for long lists, drawn over the list's right edge. It appears while the list
 * moves or the thumb is touched, then fades out. Dragging the thumb scrolls the list (fast scroll),
 * which helps anyone who finds repeated flicks hard on a long list.
 *
 * Position is counted in rows, not pixels: the thumb sits at the first visible row plus how far
 * into it the list is, out of the rows that can scroll past the top. A lazy list only knows the
 * pixel height of rows it has drawn, so a pixel position had to be guessed and moved whenever a
 * taller or shorter row first appeared. In rows it is exact, the same measure is used to drag, so
 * the thumb and the list never disagree and nothing snaps on release. The cost: over rows of very
 * different heights the thumb moves a little faster or slower, but always smoothly.
 *
 * Position and fade are read while drawing, so scrolling never recomposes the bar.
 *
 * Put it in a Box on top of the LazyColumn. [contentPadding] insets the track, so the thumb stops
 * where the list's own padding does (system bars, a floating button).
 */
@Composable
fun ListScrollbar(
    state: LazyListState,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(),
) = Scrollbar(state, state::scrollFraction, state::scrollToFraction, modifier, contentPadding)

/**
 * The same bar for a scrolling Column. Everything in it is measured, so its position is exact in pixels.
 * Use this for a short screen with one very tall block: counted in rows, the thumb would crawl through it.
 */
@Composable
fun ListScrollbar(
    state: ScrollState,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(),
) = Scrollbar(
    state = state,
    fractionOf = { if (state.maxValue > 0) state.value.toFloat() / state.maxValue else 0f },
    scrollToFraction = { state.scrollTo((it * state.maxValue).roundToInt()) },
    modifier = modifier,
    contentPadding = contentPadding
)

/** The thumb, its fade and its drag. [fractionOf] is where the content is, 0 at the top and 1 at the end. */
@Composable
private fun Scrollbar(
    state: ScrollableState,
    fractionOf: () -> Float,
    scrollToFraction: suspend (Float) -> Unit,
    modifier: Modifier,
    contentPadding: PaddingValues,
) {
    var dragging by remember { mutableStateOf(false) }
    var dragFraction by remember { mutableFloatStateOf(0f) }
    var shown by remember { mutableStateOf(false) }

    // Only the latest finger position scrolls the list: a newer one cancels the one in flight, so
    // a fast drag never queues up work and the list stays under the finger.
    LaunchedEffect(state) {
        snapshotFlow { if (dragging) dragFraction else -1f }
            .filter { it >= 0f }
            .collectLatest { scrollToFraction(it) }
    }

    val scrollable = state.canScrollForward || state.canScrollBackward
    val active = state.isScrollInProgress || dragging
    LaunchedEffect(active) {
        if (active) {
            shown = true
        } else {
            delay(AppMotion.ScrollbarHideDelayMs)
            shown = false
        }
    }
    val alphaState = animateFloatAsState(
        targetValue = if (shown && scrollable) 1f else 0f,
        animationSpec = AppMotion.mediumSpec(),
        label = "ListScrollbarAlpha"
    )
    if (alphaState.value == 0f && !active) return

    val density = LocalDensity.current
    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .padding(contentPadding)
            // The list already scrolls for screen readers; the bar is a visual and touch aid.
            .clearAndSetSemantics { }
    ) {
        val trackPx = with(density) { maxHeight.toPx() }
        val thumbPx = with(density) { ThumbHeight.toPx() }.coerceAtMost(trackPx)
        val travelPx = (trackPx - thumbPx).coerceAtLeast(1f)

        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .offset {
                    val fraction = if (dragging) dragFraction else fractionOf()
                    IntOffset(0, (fraction * travelPx).roundToInt())
                }
                .width(TouchWidth)
                .height(ThumbHeight)
                .graphicsLayer { alpha = alphaState.value }
                .pointerInput(state, travelPx) {
                    awaitEachGesture {
                        // Grabs on touch, with no touch slop to push through first.
                        val down = awaitFirstDown(requireUnconsumed = false)
                        down.consume()
                        var fraction = fractionOf()
                        // The list is moved only once the finger does, so a plain touch never nudges it.
                        try {
                            verticalDrag(down.id) { change ->
                                // Read before consuming: a consumed change reports no movement.
                                val moved = change.positionChange().y
                                change.consume()
                                fraction = (fraction + moved / travelPx).coerceIn(0f, 1f)
                                dragFraction = fraction
                                dragging = true
                            }
                        } finally {
                            // Also when the gesture is cut short, or the thumb would stay stuck where it was.
                            dragging = false
                        }
                    }
                }
        ) {
            Box(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = 4.dp)
                    .width(ThumbWidth)
                    .fillMaxSize()
                    .background(
                        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = AppAlpha.Half),
                        RoundedCornerShape(ThumbWidth / 2)
                    )
            )
        }
    }
}

/**
 * How many rows are on screen, partly shown ones counted by the part showing. The list's rows
 * scroll past the top by `totalItemsCount - visibleRows()` at most, which is what puts the thumb
 * at exactly 1 when the last row ends the list, with no special case to jump to. The list's own padding
 * is left out at both ends (offset 0 is where the rows start): at the end it is empty space, not rows.
 */
private fun LazyListState.visibleRows(): Float {
    val info = layoutInfo
    val end = info.viewportEndOffset - info.afterContentPadding
    var rows = 0f
    for (item in info.visibleItemsInfo) {
        if (item.size <= 0) continue
        val top = maxOf(item.offset, 0)
        val bottom = minOf(item.offset + item.size, end)
        rows += ((bottom - top).coerceAtLeast(0).toFloat() / item.size)
    }
    return rows
}

/** The thumb's place, 0 at the top and 1 at the end, from the rows scrolled past the top. */
private fun LazyListState.scrollFraction(): Float {
    val info = layoutInfo
    val total = info.totalItemsCount
    val first = info.visibleItemsInfo.firstOrNull { it.index == firstVisibleItemIndex }
    return when {
        total == 0 || first == null -> 0f
        !canScrollBackward -> 0f
        !canScrollForward -> 1f
        else -> {
            val top = firstVisibleItemIndex + firstVisibleItemScrollOffset.toFloat() / first.size.coerceAtLeast(1)
            val reach = (total - visibleRows()).coerceAtLeast(1e-3f)
            (top / reach).coerceIn(0f, 1f)
        }
    }
}

/** Scrolls so the first visible row is [fraction] of the way through the rows that can scroll past the top. */
private suspend fun LazyListState.scrollToFraction(fraction: Float) {
    val info = layoutInfo
    val total = info.totalItemsCount
    if (total == 0) return
    // The end of the track is the end of the list, whatever the estimate below says.
    if (fraction >= 1f) return scrollToItem(total - 1, Int.MAX_VALUE / 2)
    val reach = (total - visibleRows()).coerceAtLeast(0f)
    val target = fraction * reach
    val index = target.toInt().coerceIn(0, total - 1)
    val rowPx = info.visibleItemsInfo.map { it.size }.average().takeIf { !it.isNaN() } ?: 0.0
    // A row not on screen has no known height; the average of those showing is within a row of it,
    // and the thumb is recomputed from the list as soon as the finger lifts.
    scrollToItem(index, ((target - index) * rowPx).roundToInt())
}

private val ThumbWidth = 4.dp
private val TouchWidth = 28.dp
private val ThumbHeight = 56.dp
