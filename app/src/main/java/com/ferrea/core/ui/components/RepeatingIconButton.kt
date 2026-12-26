package com.ferrea.core.ui.components

import com.ferrea.core.ui.utils.AppMotion
import com.ferrea.core.designsystem.AppAlpha
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import kotlinx.coroutines.delay

@Composable
fun RepeatingIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape = RectangleShape, // Use Rectangle for internal segments
    containerColor: Color = Color.Transparent,
    contentColor: Color = MaterialTheme.colorScheme.onSurface,
    content: @Composable BoxScope.() -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val currentOnClick by rememberUpdatedState(onClick)

    LaunchedEffect(isPressed, enabled) {
        if (isPressed && enabled) {
            delay(AppMotion.RepeatInitialDelayMs)
            while (isPressed && enabled) {
                currentOnClick()
                delay(AppMotion.RepeatIntervalMs)
            }
        }
    }

    Box(
        modifier = modifier
            .clip(shape) // This ensures the ripple doesn't bleed out of the corners
            .background(containerColor)
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(), // Standard MD3 ripple
                enabled = enabled,
                onClick = currentOnClick
            ),
        contentAlignment = Alignment.Center
    ) {
        // Apply alpha manually for disabled state since we aren't using Button colors
        CompositionLocalProvider(
            LocalContentColor provides if (enabled) contentColor else contentColor.copy(alpha = AppAlpha.Disabled)
        ) {
            content()
        }
    }
}
