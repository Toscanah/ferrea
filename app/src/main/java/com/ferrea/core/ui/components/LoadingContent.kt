package com.ferrea.core.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.ferrea.core.ui.utils.AppMotion
import kotlinx.coroutines.delay

/** Fades [content] in once it is loaded. The spinner only appears if loading is actually slow. */
@Composable
fun LoadingContent(
    isLoaded: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    AnimatedContent(
        targetState = isLoaded,
        modifier = modifier,
        transitionSpec = { AppMotion.FadeInMedium togetherWith AppMotion.FadeOutMedium },
        label = "LoadingContent"
    ) { loaded ->
        if (loaded) content() else DelayedSpinner()
    }
}

@Composable
private fun DelayedSpinner() {
    var showSpinner by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        delay(AppMotion.LoadingSpinnerDelayMs)
        showSpinner = true
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        if (showSpinner) {
            AppLoadingIndicator()
        }
    }
}
