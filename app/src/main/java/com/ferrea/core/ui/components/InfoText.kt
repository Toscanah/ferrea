package com.ferrea.core.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.ferrea.core.designsystem.AppSizes
import com.ferrea.core.designsystem.AppSpacing

/**
 * An explanation: an info icon and muted paragraphs, with no surface of its own, because there is nothing to
 * tap. The icon's indent keeps the text from reading as one more row or field. Used as is next to the control
 * it explains; at the end of a screen use [ScreenFooter].
 */
@Composable
fun InfoText(paragraphs: List<String>, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = AppSpacing.Lg),
        horizontalArrangement = Arrangement.spacedBy(AppSpacing.Lg)
    ) {
        Icon(
            imageVector = Icons.Outlined.Info,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(AppSizes.IconMedium)
        )
        Column(verticalArrangement = Arrangement.spacedBy(AppSpacing.Sm)) {
            paragraphs.forEach { paragraph ->
                Text(
                    text = paragraph,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
