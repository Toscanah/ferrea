package com.ferrea.feature.support

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

/**
 * Tip tier icons, drawn on the 24dp Material grid.
 * Each chevron has the same shape as Material's KeyboardArrowUp, and each stack is centered.
 */
internal object TipIcons {
    private const val CHEVRON_SPACING = 5f

    val ChevronOne: ImageVector = tipIcon("ChevronOne", chevrons(count = 1))
    val ChevronTwo: ImageVector = tipIcon("ChevronTwo", chevrons(count = 2))
    val ChevronThree: ImageVector = tipIcon("ChevronThree", chevrons(count = 3))

    val DiscSmall: ImageVector = tipIcon("DiscSmall", disc(radius = 6f), PathFillType.EvenOdd)
    val DiscMedium: ImageVector = tipIcon("DiscMedium", disc(radius = 8f), PathFillType.EvenOdd)
    val DiscLarge: ImageVector = tipIcon("DiscLarge", disc(radius = 10f), PathFillType.EvenOdd)

    private fun chevrons(count: Int): String {
        val chevronHeight = 7.41f
        val stackHeight = chevronHeight + CHEVRON_SPACING * (count - 1)
        val top = 12f - stackHeight / 2f

        return (0 until count).joinToString(" ") { index -> chevron(top + index * CHEVRON_SPACING) }
    }

    private fun chevron(y: Float): String =
        "M12 ${y}L18 ${y + 6f}L16.59 ${y + 7.41f}L12 ${y + 2.83f}L7.41 ${y + 7.41f}L6 ${y + 6f}Z"

    /** A weight plate: outer rim, a thin groove, and the center hole. */
    private fun disc(radius: Float): String = listOf(radius, radius - 1.6f, radius - 2.4f, 1.5f)
        .joinToString(" ") { circle(it) }

    private fun circle(r: Float): String =
        "M${12f - r} 12a$r $r 0 1 0 ${2f * r} 0a$r $r 0 1 0 ${-2f * r} 0Z"

    private fun tipIcon(
        name: String,
        pathData: String,
        fillType: PathFillType = PathFillType.NonZero,
    ): ImageVector = ImageVector.Builder(
        name = name,
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f,
    ).addPath(
        pathData = addPathNodes(pathData),
        fill = SolidColor(Color.Black),
        pathFillType = fillType,
    ).build()
}
