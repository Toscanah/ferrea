package com.ferrea.core.designsystem

import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Fixed sizes shared across screens. */
object AppSizes {
    /** The smallest touch target for anything the user taps. */
    val MinTouchTarget = 48.dp

    /** Icons: inline with text, small (chips, status marks), in buttons and rows, and standard. */
    val IconInline = 16.dp
    val IconSmall = 18.dp
    val IconMedium = 20.dp
    val IconLarge = 24.dp
}

/** Text sizes outside the Material type scale. */
object AppTextSizes {
    /** Chart and grid labels, one step under labelSmall. */
    val Micro = 10.sp

    /** The smallest an auto-sizing text may shrink to; smaller is not readable. */
    val AutoSizeMin = 10.sp
}
