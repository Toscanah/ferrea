package com.ferrea.core.designsystem.shapes

import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.foundation.shape.ZeroCornerSize

/** The same shape with square bottom corners, for surfaces that rise from the bottom edge. */
fun CornerBasedShape.top(): CornerBasedShape =
    copy(bottomStart = ZeroCornerSize, bottomEnd = ZeroCornerSize)
