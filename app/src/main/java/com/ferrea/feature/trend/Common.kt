package com.ferrea.feature.trend

import androidx.compose.ui.draw.clip
import androidx.compose.material3.MaterialTheme
import com.ferrea.core.designsystem.AppAlpha
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.vector.ImageVector

@Composable
fun TrendCard(
    title: String,
    value: String,
    modifier: Modifier = Modifier,
    shape: Shape = MaterialTheme.shapes.large,
    secondaryText: String? = null,
    secondaryTextMinLines: Int = 1,
    icon: ImageVector? = null,
    onClick: (() -> Unit)? = null
) {
    Surface(
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = if (onClick != null) modifier.clip(shape).clickable(onClick = onClick) else modifier,
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.Top,
            modifier = Modifier.padding(16.dp)
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(24.dp)
                )
            }

            // Box wrapping the Column and Chevron to allow absolute positioning
            Box(modifier = Modifier.weight(1f)) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        // Add extra end padding when clickable so text doesn't flow underneath the chevron icon
                        .padding(end = if (onClick != null) 20.dp else 0.dp)
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = FontWeight.Medium
                    )

                    Spacer(modifier = Modifier.height(2.dp))

                    Text(
                        text = value,
                        style = MaterialTheme.typography.displaySmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        softWrap = false,
                        autoSize = TextAutoSize.StepBased(
                            minFontSize = MaterialTheme.typography.titleMedium.fontSize,
                            maxFontSize = MaterialTheme.typography.displaySmall.fontSize
                        )
                    )

                    if (secondaryText != null) {
                        Spacer(modifier = Modifier.height(1.dp))
                        Text(
                            text = secondaryText,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            minLines = secondaryTextMinLines
                        )
                    }
                }

                if (onClick != null) {
                    Icon(
                        imageVector = Icons.Default.ChevronRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = AppAlpha.Muted),
                        modifier = Modifier
                            .size(20.dp)
                            .align(Alignment.BottomEnd)
                    )
                }
            }
        }
    }
}
