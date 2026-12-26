package com.ferrea.core.ui.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/**
 * The full-width primary action of a sheet or dialog, at the expressive Medium size (56dp tall, the
 * same height as the Log button). Text style and padding come from the library for that size, so the
 * button reads as one family with the rest of the controls. Secondary actions stay text buttons.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun AppPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    val height = ButtonDefaults.MediumContainerHeight
    Button(
        onClick = onClick,
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = height),
        enabled = enabled,
        contentPadding = ButtonDefaults.contentPaddingFor(height)
    ) {
        Text(text = text, style = ButtonDefaults.textStyleFor(height))
    }
}
