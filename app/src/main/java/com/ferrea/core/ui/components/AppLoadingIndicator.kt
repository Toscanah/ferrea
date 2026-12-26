package com.ferrea.core.ui.components

import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.LoadingIndicator
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/**
 * The app's indeterminate loading indicator: the Material 3 expressive one, a shape that morphs as
 * it spins, in the theme's primary color. It replaces the circular and linear progress indicators, so
 * the library's loading API is used in this one place.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun AppLoadingIndicator(modifier: Modifier = Modifier) {
    LoadingIndicator(modifier = modifier)
}
