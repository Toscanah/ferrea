package com.ferrea.core.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.unit.Velocity

/**
 * A shared connection that prevents horizontal nested scrolling,
 * ensuring the parent container doesn't intercept swipes intended for child components.
 */
@Composable
fun rememberHorizontalScrollLock(): NestedScrollConnection {
    return remember {
        object : NestedScrollConnection {
            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource
            ): Offset {
                // Consume the X-axis scroll, preventing horizontal propagation to pagers
                return Offset(available.x, 0f)
            }

            override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
                // Consume the remaining X-axis fling velocity
                return Velocity(x = available.x, y = 0f)
            }
        }
    }
}
