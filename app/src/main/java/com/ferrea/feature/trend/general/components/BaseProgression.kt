package com.ferrea.feature.trend.general.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.ferrea.core.designsystem.shapes.SegmentedShapes
import com.ferrea.domain.model.progression.ProgressionCategory
import com.ferrea.feature.trend.DashboardAction
import com.ferrea.feature.trend.TrendCard
import androidx.compose.ui.res.stringResource
import com.ferrea.R

@Composable
fun ActiveOverloads(
    count: Int,
    share: String?,
    onAction: (DashboardAction) -> Unit,
    modifier: Modifier = Modifier,
    shape: RoundedCornerShape = SegmentedShapes.segmentedShape(
        exposedBottom = true,
        exposedLeft = true,
        exposedRight = true
    )
) {
    BaseProgressionCard(
        count = count,
        share = share,
        title = stringResource(R.string.stats_new_targets),
        modifier = modifier,
        shape = shape,
        onClick = { onAction(DashboardAction.OpenProgressionDetail(ProgressionCategory.READY_TO_OVERLOAD)) }
    )
}

@Composable
fun NeedVolume(
    count: Int,
    share: String?,
    onAction: (DashboardAction) -> Unit,
    modifier: Modifier = Modifier,
    shape: RoundedCornerShape = SegmentedShapes.segmentedShape(
        exposedBottom = true,
        exposedLeft = true,
        exposedRight = true
    )
) {
    BaseProgressionCard(
        count = count,
        share = share,
        title = stringResource(R.string.stats_same_target),
        modifier = modifier,
        shape = shape,
        onClick = { onAction(DashboardAction.OpenProgressionDetail(ProgressionCategory.BUILD_VOLUME)) }
    )
}

@Composable
private fun BaseProgressionCard(
    count: Int,
    share: String?,
    title: String,
    modifier: Modifier,
    shape: RoundedCornerShape,
    onClick: () -> Unit
) {
    TrendCard(
        title = title,
        value = count.toString(),
        secondaryText = share,
        modifier = modifier.fillMaxWidth(),
        shape = shape,
        onClick = onClick
    )
}
