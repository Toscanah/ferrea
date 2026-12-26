package com.ferrea.core.designsystem

import androidx.compose.ui.unit.dp

/**
 * The spacing scale. Use these for the documented gaps (rows, blocks, screen sides, sections);
 * incidental padding inside one component may still be a plain number on this grid.
 */
object AppSpacing {
    /** Between rows in a list, and the gap segments share. */
    val RowGap = 2.dp
    val Xs = 4.dp
    val Sm = 8.dp
    val Md = 12.dp

    /** Screen side padding and the space between blocks. */
    val Lg = 16.dp
    val Xl = 24.dp

    /** Between sections, and generous whitespace around empty states. */
    val Xxl = 32.dp
}
