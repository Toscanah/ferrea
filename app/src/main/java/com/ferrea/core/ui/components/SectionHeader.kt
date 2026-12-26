package com.ferrea.core.ui.components

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.ferrea.core.designsystem.AppSpacing
import com.ferrea.core.designsystem.ScreenPadding

/**
 * A section title. The list around it spaces its children by [AppSpacing.RowGap], so the title's own
 * padding is what is left of the standard gaps: [ScreenPadding.SectionGap] above it and
 * [ScreenPadding.HeaderToContent] below it, measured from the neighbouring rows.
 *
 * [isFirst] is for a title that opens the screen: it sits one block gap under the top bar instead.
 */
@Composable
fun SectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    isFirst: Boolean = false
) {
    Text(
        text = title,
        modifier = modifier.padding(
            start = AppSpacing.Lg,
            top = if (isFirst) AppSpacing.Lg else ScreenPadding.SectionGap - AppSpacing.RowGap,
            bottom = ScreenPadding.HeaderToContent - AppSpacing.RowGap
        ),
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary
    )
}
