package com.ferrea.core.designsystem.shapes

import androidx.compose.foundation.shape.CornerSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable

object SegmentedShapes {
    @Composable
    fun segmentedShape(
        exposedTop: Boolean = false,
        exposedBottom: Boolean = false,
        exposedLeft: Boolean = false,
        exposedRight: Boolean = false,
        allExposed: Boolean = false,
        // Pull from MaterialTheme by default!
        innerCorner: CornerSize = MaterialTheme.shapes.extraSmall.topStart, // Usually 4.dp
        outerCorner: CornerSize = MaterialTheme.shapes.large.topStart       // Usually 16.dp
    ): RoundedCornerShape {
        return RoundedCornerShape(
            topStart = if (allExposed || (exposedTop && exposedLeft)) outerCorner else innerCorner,
            topEnd = if (allExposed || (exposedTop && exposedRight)) outerCorner else innerCorner,
            bottomStart = if (allExposed || (exposedBottom && exposedLeft)) outerCorner else innerCorner,
            bottomEnd = if (allExposed || (exposedBottom && exposedRight)) outerCorner else innerCorner
        )
    }
}