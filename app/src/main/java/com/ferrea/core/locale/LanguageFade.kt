package com.ferrea.core.locale

import android.app.Activity
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.core.graphics.drawable.toDrawable
import com.ferrea.core.ui.utils.AppMotion
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.filterNotNull

/** How long to wait for the new activity before concluding that none is coming. */
private const val NO_RECREATION_DELAY_MS = 600L

/**
 * A language change rebuilds the activity, which on its own is a hard blink. The screen fades into
 * the app's background, the language changes, and the new screen fades in. The state is held here
 * because it has to outlive the activity.
 */
object LanguageFade {
    private var requested by mutableStateOf<AppLanguage?>(null)
    private var fadeInNext = false
    private var backgroundArgb: Int? = null

    fun change(language: AppLanguage) {
        if (language != AppLocale.language) requested = language
    }

    /** A new activity starts on the theme's window color; paint it with the app's own before it draws. */
    fun paintWindow(activity: Activity) {
        backgroundArgb?.let { activity.window.setBackgroundDrawable(it.toDrawable()) }
    }

    /** Wraps the whole app, inside its theme. */
    @Composable
    fun Content(content: @Composable () -> Unit) {
        val activity = LocalContext.current as? Activity
        val background = MaterialTheme.colorScheme.background.toArgb()
        SideEffect {
            backgroundArgb = background
            activity?.let { paintWindow(it) }
        }

        val alpha = remember { Animatable(if (fadeInNext) 0f else 1f) }
        LaunchedEffect(Unit) {
            fadeInNext = false
            alpha.animateTo(1f, tween(AppMotion.DurationLong))
            snapshotFlow { requested }.filterNotNull().collect { language ->
                requested = null
                alpha.animateTo(0f, tween(AppMotion.DurationFast))
                fadeInNext = true
                AppLocale.language = language
                // Some changes leave the screen as it is (System to English on an English phone),
                // so nothing is rebuilt and this screen has to come back by itself.
                delay(NO_RECREATION_DELAY_MS)
                fadeInNext = false
                alpha.animateTo(1f, tween(AppMotion.DurationLong))
            }
        }

        Box(Modifier.fillMaxSize().graphicsLayer { this.alpha = alpha.value }) {
            content()
        }
    }
}
