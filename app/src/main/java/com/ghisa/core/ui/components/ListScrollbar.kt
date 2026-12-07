package com.ghisa.core.ui.components

import com.ghisa.core.designsystem.AppAlpha
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectVerticalDragGestures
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.ghisa.core.ui.utils.AppMotion
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/**
 * A thin scrollbar for long lists, drawn over the list's right edge. It appears while the list
 * moves or the thumb is touched, then fades out. Dragging the thumb scrolls the list (fast scroll),
 * which helps anyone who finds repeated flicks hard on a long list.
 *
 * The thumb has a fixed size and its position comes from an average item size, learned as items
 * scroll into view, so it does not jump when rows of different heights come and go. Position and
 * fade are read while drawing, so scrolling never recomposes the bar.
 *
 * Put it in a Box on top of the LazyColumn. [contentPadding] insets the track, so the thumb stops
 * where the list's own padding does (system bars, a floating button).
 */
@Composable
fun ListScrollbar(
    state: LazyListState,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(),
) {
    val scope = rememberCoroutineScope()
    var dragging by remember { mutableStateOf(false) }
    var dragFraction by remember { mutableFloatStateOf(0f) }
    var shown by remember { mutableStateOf(false) }
    // Average height of the items seen so far, in px (spacing included).
    var averageItemPx by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(state) {
        var sum = 0L
        val seen = HashSet<Int>()
        snapshotFlow { state.layoutInfo.visibleItemsInfo }.collect { items ->
            var changed = false
            for (item in items) {
                if (seen.add(item.index)) {
                    sum += item.size
                    changed = true
                }
            }
            if (changed) {
                val spacing = state.layoutInfo.mainAxisItemSpacing
                averageItemPx = sum.toFloat() / seen.size + spacing
            }
        }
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

        // How far the list can scroll, estimated from the average item size.
        fun maxScrollPx(): Float {
            val info = state.layoutInfo
            val viewport = (info.viewportEndOffset - info.viewportStartOffset).toFloat()
            val content = averageItemPx * info.totalItemsCount + info.beforeContentPadding + info.afterContentPadding
            return (content - viewport).coerceAtLeast(1f)
        }

        fun scrollFraction(): Float = when {
            !state.canScrollBackward -> 0f
            !state.canScrollForward -> 1f
            else -> {
                val offset = state.firstVisibleItemIndex * averageItemPx + state.firstVisibleItemScrollOffset
                (offset / maxScrollPx()).coerceIn(0f, 1f)
            }
        }

        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .offset {
                    val fraction = if (dragging) dragFraction else scrollFraction()
                    IntOffset(0, (fraction * travelPx).roundToInt())
                }
                .width(TouchWidth)
                .height(ThumbHeight)
                .graphicsLayer { alpha = alphaState.value }
                .pointerInput(state) {
                    detectVerticalDragGestures(
                        onDragStart = {
                            dragging = true
                            dragFraction = scrollFraction()
                        },
                        onDragEnd = { dragging = false },
                        onDragCancel = { dragging = false },
                        onVerticalDrag = { change, dragAmount ->
                            change.consume()
                            dragFraction = (dragFraction + dragAmount / travelPx).coerceIn(0f, 1f)
                            val avg = averageItemPx
                            if (avg > 0f) {
                                val target = dragFraction * maxScrollPx()
                                val index = (target / avg).toInt()
                                val remainder = (target - index * avg).roundToInt()
                                scope.launch { state.scrollToItem(index, remainder) }
                            }
                        }
                    )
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

private val ThumbWidth = 4.dp
private val TouchWidth = 28.dp
private val ThumbHeight = 56.dp
