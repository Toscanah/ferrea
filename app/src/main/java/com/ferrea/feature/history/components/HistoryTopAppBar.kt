package com.ferrea.feature.history.components

import com.ferrea.core.designsystem.AppSizes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.snap
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.layout.RowScope
import com.ferrea.core.ui.utils.AppMotion
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.material.icons.outlined.Today
import com.ferrea.core.designsystem.AppAlpha
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.ui.graphics.Brush
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.IosShare
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.ferrea.core.datetime.LocalAppDateFormatter
import com.ferrea.feature.history.components.date.DateStrip
import androidx.compose.ui.res.stringResource
import com.ferrea.R

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistoryTopAppBar(
    headerColor: Color,
    visualSelectedDateMillis: Long,
    todayMillis: Long,
    selectedDateMillis: Long,
    hasSessions: Boolean,
    showJumpToToday: Boolean,
    onJumpToToday: () -> Unit,
    dateScrollState: LazyListState,
    onOpenDrawer: () -> Unit,
    onShowDatePicker: () -> Unit,
    onShowExportSheet: () -> Unit,
    onDateSelected: (Long) -> Unit,
    onVisualDateChanged: (Long) -> Unit
) {
    val dateFormatter = LocalAppDateFormatter.current

    Surface(color = headerColor) {
        Column(modifier = Modifier.fillMaxWidth()) {
            CenterAlignedTopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Transparent,
                    scrolledContainerColor = Color.Transparent,
                ),
                navigationIcon = {
                    IconButton(onClick = onOpenDrawer) {
                        Icon(Icons.Default.Menu, contentDescription = stringResource(R.string.common_menu))
                    }
                },
                title = {
                    TextButton(onClick = onShowDatePicker) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            // A later date enters from below, an earlier one from above, a short
                            // way only. The size snaps so the chevron never glides while the text swaps.
                            AnimatedContent(
                                targetState = visualSelectedDateMillis,
                                transitionSpec = {
                                    val later = targetState > initialState
                                    val direction = if (later) 1 else -1
                                    (fadeIn(AppMotion.fastSpec()) +
                                        slideInVertically(AppMotion.fastSpec()) { direction * it / 3 }) togetherWith
                                        (fadeOut(AppMotion.fastSpec()) +
                                            slideOutVertically(AppMotion.fastSpec()) { -direction * it / 3 }) using
                                        SizeTransform(clip = false) { _, _ -> snap() }
                                },
                                label = "historyTitle"
                            ) { millis ->
                                Text(
                                    text = dateFormatter.relativeDay(millis),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Icon(
                                imageVector = Icons.Default.KeyboardArrowDown,
                                contentDescription = stringResource(R.string.history_pick_date),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(AppSizes.IconSmall)
                            )
                        }
                    }
                },
                actions = {
                    // The rightmost visible icon always sits at the edge. A slot that hides fades
                    // while its width shrinks, so the neighbour glides over instead of jumping.
                    TopBarSlotAction(
                        visible = showJumpToToday,
                        icon = Icons.Outlined.Today,
                        contentDescription = stringResource(R.string.history_jump_today),
                        onClick = onJumpToToday
                    )
                    TopBarSlotAction(
                        visible = hasSessions,
                        icon = Icons.Default.IosShare,
                        contentDescription = stringResource(R.string.history_export),
                        onClick = onShowExportSheet
                    )
                }
            )

            DateStrip(
                todayMillis = todayMillis,
                selectedDateMillis = selectedDateMillis,
                visualSelectedDateMillis = visualSelectedDateMillis,
                listState = dateScrollState,
                onDateSelected = onDateSelected,
                onVisualDateChanged = onVisualDateChanged
            )

            Box(
                modifier = Modifier
                    .fillMaxWidth(0.9f)
                    .align(Alignment.CenterHorizontally)
                    .padding(bottom = 8.dp)
                    .height(1.dp)
                    .background(
                        brush = Brush.horizontalGradient(
                            colors = listOf(
                                Color.Transparent,
                                MaterialTheme.colorScheme.outlineVariant.copy(alpha = AppAlpha.Half),
                                Color.Transparent
                            )
                        )
                    )
            )
        }
    }
}

@Composable
private fun RowScope.TopBarSlotAction(
    visible: Boolean,
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(AppMotion.mediumSpec()) + expandHorizontally(AppMotion.mediumSpec(), expandFrom = Alignment.Start),
        exit = fadeOut(AppMotion.mediumSpec()) + shrinkHorizontally(AppMotion.mediumSpec(), shrinkTowards = Alignment.Start)
    ) {
        IconButton(onClick = onClick) {
            Icon(imageVector = icon, contentDescription = contentDescription)
        }
    }
}
