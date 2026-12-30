package com.ferrea.core.ui.components

import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.ferrea.core.designsystem.AppSpacing

/**
 * What a screen explains about itself, last on the screen and on the plain background, as in Android's own
 * settings. The list around it spaces its children by [AppSpacing.RowGap], so the footer adds what is left of
 * the standard gap between blocks; callers add no space.
 */
@Composable
fun ScreenFooter(paragraphs: List<String>, modifier: Modifier = Modifier) {
    InfoText(paragraphs, modifier.padding(top = AppSpacing.Lg - AppSpacing.RowGap))
}
