package com.ferrea.core.ui.utils

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.delay

/**
 * The current local day, kept right while the screen stays open: it is read again when the screen
 * comes back to the foreground and at the next midnight. A screen that only reads the clock while it
 * happens to recompose would keep showing yesterday after midnight.
 */
@Composable
fun rememberCurrentDay(): State<LocalDate> {
    val day = remember { mutableStateOf(LocalDate.now()) }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(lifecycle) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            while (true) {
                val zone = ZoneId.systemDefault()
                day.value = LocalDate.now(zone)
                val nextMidnight = day.value.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
                delay((nextMidnight - System.currentTimeMillis()).coerceAtLeast(1_000L) + 500L)
            }
        }
    }
    return day
}
