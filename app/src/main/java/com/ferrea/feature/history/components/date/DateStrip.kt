package com.ferrea.feature.history.components.date

import com.ferrea.core.ui.utils.AppMotion
import com.ferrea.core.designsystem.AppAlpha
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.ferrea.core.datetime.DateUtils
import com.ferrea.core.datetime.isSameLocalDay
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import com.ferrea.core.datetime.LocalAppDateFormatter
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.time.Duration.Companion.milliseconds

@Composable
fun DateStrip(
    todayMillis: Long,
    selectedDateMillis: Long,
    visualSelectedDateMillis: Long,
    listState: LazyListState,
    onDateSelected: (Long) -> Unit,
    onVisualDateChanged: (Long) -> Unit,
) {
    val itemWidth = 50.dp
    val scope = rememberCoroutineScope()
    val zone = remember { ZoneId.systemDefault() }

    val listCenterIndex = Int.MAX_VALUE / 2

    // The strip counts days from today, so when midnight passes it is re-anchored and put back on the
    // selected day (the first run is the initial layout and needs no move).
    var anchoredToday by remember { mutableLongStateOf(todayMillis) }
    LaunchedEffect(todayMillis) {
        if (anchoredToday != todayMillis) {
            anchoredToday = todayMillis
            val diffDays = DateUtils.daysBetween(todayMillis, selectedDateMillis, zone)
            listState.scrollToItem(listCenterIndex + diffDays)
        }
    }

    LaunchedEffect(listState, todayMillis) {
        snapshotFlow {
            val layoutInfo = listState.layoutInfo
            if (layoutInfo.visibleItemsInfo.isEmpty()) return@snapshotFlow null

            val centerOffset =
                layoutInfo.viewportStartOffset + (layoutInfo.viewportEndOffset - layoutInfo.viewportStartOffset) / 2
            val centerItem = layoutInfo.visibleItemsInfo.minByOrNull {
                abs((it.offset + it.size / 2) - centerOffset)
            }
            centerItem?.index
        }.collect { index ->
            if (index != null) {
                val offsetDays = index - listCenterIndex
                val todayLocalDate = Instant.ofEpochMilli(todayMillis).atZone(zone).toLocalDate()
                val targetLocalDate = todayLocalDate.plusDays(offsetDays.toLong())
                val targetMillis = targetLocalDate.atStartOfDay(zone).toInstant().toEpochMilli()
                onVisualDateChanged(targetMillis)
            }
        }
    }

    LaunchedEffect(visualSelectedDateMillis) {
        delay(AppMotion.DateSettleDelayMs)
        if (!isSameLocalDay(selectedDateMillis, visualSelectedDateMillis)) {
            onDateSelected(visualSelectedDateMillis)
        }
    }

    LaunchedEffect(selectedDateMillis, todayMillis) {
        if (!isSameLocalDay(selectedDateMillis, visualSelectedDateMillis)) {
            val diffDays = DateUtils.daysBetween(todayMillis, selectedDateMillis, zone)
            listState.animateScrollToItem(listCenterIndex + diffDays)
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        val screenWidth = maxWidth

        // Follows the text height so large font sizes stay inside the pill.
        val labelLineHeight = MaterialTheme.typography.labelMedium.lineHeight
        val dayLineHeight = MaterialTheme.typography.titleMedium.lineHeight
        val pillHeight = with(LocalDensity.current) {
            labelLineHeight.toDp() + dayLineHeight.toDp() + 24.dp
        }

        Box(
            modifier = Modifier
                .width(itemWidth)
                .height(pillHeight)
                .clip(MaterialTheme.shapes.medium)
                .background(MaterialTheme.colorScheme.primaryContainer)
        )

        val horizontalPadding = (screenWidth - itemWidth) / 2

        LazyRow(
            state = listState,
            flingBehavior = rememberSnapFlingBehavior(lazyListState = listState),
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            contentPadding = PaddingValues(horizontal = horizontalPadding)
        ) {
            items(
                count = Int.MAX_VALUE,
                key = { it }
            ) { index ->
                val offsetDays = index - listCenterIndex
                val dateLocalDate = remember(offsetDays, todayMillis, zone) {
                    val todayLocalDate = Instant.ofEpochMilli(todayMillis).atZone(zone).toLocalDate()
                    todayLocalDate.plusDays(offsetDays.toLong())
                }
                val dateMillis = remember(dateLocalDate, zone) {
                    dateLocalDate.atStartOfDay(zone).toInstant().toEpochMilli()
                }

                val isSelected = isSameLocalDay(dateMillis, visualSelectedDateMillis)
                val locale = LocalAppDateFormatter.current.locale

                val distanceFromCenter = remember(dateMillis, visualSelectedDateMillis, zone) {
                    abs(DateUtils.daysBetween(visualSelectedDateMillis, dateMillis, zone))
                }

                val alpha = when {
                    isSelected -> 1f
                    distanceFromCenter == 1 -> AppAlpha.Strong
                    distanceFromCenter == 2 -> AppAlpha.Muted
                    else -> AppAlpha.Disabled
                }

                DateStripItem(
                    dateMillis = dateMillis,
                    isSelected = isSelected,
                    alpha = alpha,
                    itemWidth = itemWidth,
                    modifier = Modifier
                        .width(itemWidth)
                        .semantics {
                            selected = isSelected
                            contentDescription = dateLocalDate.format(
                                DateTimeFormatter.ofPattern(
                                    android.text.format.DateFormat.getBestDateTimePattern(locale, "EEEEMMMMdy"),
                                    locale
                                )
                            )
                        }
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) {
                            scope.launch {
                                listState.animateScrollToItem(index)
                            }
                        }
                        .alpha(alpha)
                        .padding(vertical = 8.dp)
                )
            }
        }
    }
}

@Composable
private fun DateStripItem(
    dateMillis: Long,
    isSelected: Boolean,
    alpha: Float,
    itemWidth: Dp,
    modifier: Modifier = Modifier,
) {
    val zonedDateTime = remember(dateMillis) { Instant.ofEpochMilli(dateMillis).atZone(ZoneId.systemDefault()) }
    val locale = LocalAppDateFormatter.current.locale
    val dayOfWeekLetter = remember(zonedDateTime, locale) { zonedDateTime.dayOfWeek.getDisplayName(TextStyle.NARROW, locale) }
    val dayOfMonthStr = remember(zonedDateTime) { zonedDateTime.dayOfMonth.toString() }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = modifier,
    ) {
        Text(
            text = dayOfWeekLetter.uppercase(),
            style = MaterialTheme.typography.labelMedium,
            color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer
            else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.alpha(alpha)
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = dayOfMonthStr,
            style = MaterialTheme.typography.titleMedium,
            color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer
            else MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.alpha(alpha)
        )
    }
}
