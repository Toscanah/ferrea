package com.ferrea.feature.history.components

import com.ferrea.core.designsystem.AppSizes
import com.ferrea.core.designsystem.AppSpacing
import com.ferrea.core.ui.utils.AppMotion
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.fadeOut
import androidx.compose.animation.fadeIn
import androidx.compose.animation.togetherWith
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.AnimatedContent
import com.ferrea.core.designsystem.AppAlpha
import com.ferrea.core.ui.components.StatusLabel
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.pluralStringResource
import com.ferrea.R

@Composable
fun DailyHeroCard(
    title: String,
    timeRange: String,
    targetsCleared: Int,
    volumeBuilt: Int,
    exerciseCount: Int,
    modifier: Modifier = Modifier,
    shape: Shape = MaterialTheme.shapes.large
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(color = MaterialTheme.colorScheme.surfaceContainerHigh)
            .animateContentSize(AppMotion.mediumSpec())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.weight(1f, fill = false),
                verticalArrangement = Arrangement.spacedBy(AppSpacing.RowGap)
            ) {
                StatusLabel(text = title, color = MaterialTheme.colorScheme.onSurfaceVariant)

                if (timeRange.isNotEmpty()) {
                    // Crossfades when switching days; a time has no up or down.
                    AnimatedContent(
                        targetState = timeRange,
                        transitionSpec = { AppMotion.FadeInMedium togetherWith AppMotion.FadeOutMedium },
                        label = "HeroTimeRange"
                    ) { range ->
                        Text(
                            text = range,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            if (exerciseCount > 0) {
                val exerciseCountText = pluralStringResource(R.plurals.exercises, exerciseCount, exerciseCount)
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.surfaceContainerHighest,
                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                ) {
                    RollingValue(
                        value = exerciseCount,
                        text = exerciseCountText,
                        label = "HeroExerciseCount",
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    ) { text ->
                        Text(
                            text = text,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
        }

        val dividerColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = AppAlpha.Divider)

        if (targetsCleared > 0 || volumeBuilt > 0) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (targetsCleared > 0) {
                    DashboardStat(
                        modifier = Modifier.weight(1f),
                        value = targetsCleared,
                        label = stringResource(R.string.history_targets_cleared),
                        valueColor = MaterialTheme.colorScheme.primary,
                        icon = Icons.Default.Star
                    )
                }

                if (targetsCleared > 0 && volumeBuilt > 0) {
                    VerticalDivider(
                        modifier = Modifier.height(40.dp),
                        color = dividerColor
                    )
                }

                if (volumeBuilt > 0) {
                    DashboardStat(
                        modifier = Modifier.weight(1f),
                        value = volumeBuilt,
                        label = stringResource(R.string.history_same_target),
                        valueColor = MaterialTheme.colorScheme.secondary,
                        icon = Icons.AutoMirrored.Filled.TrendingUp
                    )
                }
            }
        }
    }
}

@Composable
private fun DashboardStat(
    value: Int,
    label: String,
    valueColor: Color,
    icon: ImageVector? = null,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        RollingValue(value = value, text = value.toString(), label = "HeroStat_$label") { text ->
            Text(
                text = text,
                style = MaterialTheme.typography.displayMedium,
                fontWeight = FontWeight.Bold,
                color = valueColor
            )
        }

        Row(
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 4.dp)
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(AppSizes.IconInline)
                )

                Spacer(modifier = Modifier.width(6.dp))
            }

            Text(
                text = label.uppercase(LocalLocale.current.platformLocale),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                letterSpacing = 0.5.sp,
                maxLines = 2,
                textAlign = TextAlign.Center,
                modifier = Modifier.weight(1f, fill = false)
            )
        }
    }
}

/**
 * A number that rolls when the day changes: up when the new value is higher, down when lower,
 * so moving between days reads as the same card updating rather than a new one.
 */
@Composable
private fun RollingValue(
    value: Int,
    text: String,
    label: String,
    modifier: Modifier = Modifier,
    content: @Composable (String) -> Unit
) {
    AnimatedContent(
        targetState = value to text,
        modifier = modifier,
        transitionSpec = {
            val up = targetState.first > initialState.first
            val enter = slideInVertically(AppMotion.mediumSpec()) { h -> if (up) h / 2 else -h / 2 } +
                fadeIn(AppMotion.mediumSpec())
            val exit = slideOutVertically(AppMotion.mediumSpec()) { h -> if (up) -h / 2 else h / 2 } +
                fadeOut(AppMotion.mediumSpec())
            (enter togetherWith exit).using(SizeTransform(clip = false))
        },
        label = label
    ) { (_, shown) ->
        content(shown)
    }
}
