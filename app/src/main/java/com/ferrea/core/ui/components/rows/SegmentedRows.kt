package com.ferrea.core.ui.components.rows

import androidx.compose.ui.draw.clip
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.ferrea.core.designsystem.shapes.SegmentedShapes

enum class SegmentedRowPosition {
    SINGLE,
    FIRST,
    MIDDLE,
    LAST,
}

fun segmentedRowPosition(index: Int, count: Int): SegmentedRowPosition = when {
    count == 1 -> SegmentedRowPosition.SINGLE
    index == 0 -> SegmentedRowPosition.FIRST
    index == count - 1 -> SegmentedRowPosition.LAST
    else -> SegmentedRowPosition.MIDDLE
}

@Composable
fun segmentedRowShape(position: SegmentedRowPosition) = SegmentedShapes.segmentedShape(
    allExposed = position == SegmentedRowPosition.SINGLE,
    exposedTop = position == SegmentedRowPosition.FIRST,
    exposedBottom = position == SegmentedRowPosition.LAST,
    exposedLeft = true,
    exposedRight = true,
)

@Composable
fun SegmentedRowSurface(
    position: SegmentedRowPosition,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    val shape = segmentedRowShape(position)

    Surface(
        modifier = if (onClick == null) {
            modifier
        } else {
            modifier.clip(shape).clickable(onClick = onClick)
        },
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        content = content,
    )
}

@Composable
fun SegmentedRowContent(
    title: String,
    description: String? = null,
    modifier: Modifier = Modifier,
    titleColor: Color = MaterialTheme.colorScheme.onSurface,
    trailingContent: @Composable (() -> Unit)? = null,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 56.dp)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(
            modifier = Modifier
                .weight(1f, fill = false)
                .padding(end = if (trailingContent != null) 24.dp else 0.dp),
            verticalArrangement = Arrangement.Center,
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = titleColor,
            )
            if (description != null) {
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        if (trailingContent != null) {
            CompositionLocalProvider(
                LocalContentColor provides MaterialTheme.colorScheme.onSurfaceVariant
            ) {
                trailingContent()
            }
        }
    }
}
