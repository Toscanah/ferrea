package com.ferrea.core.ui.icons

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

/** Gym equipment that Material Icons does not cover, drawn on the same 24dp grid and filled style. */
object EquipmentIcons {
    val Barbell: ImageVector = icon("Barbell") {
        fill("M1 11h22v2H1z")
        fill(roundRect(4f, 4.5f, 3.5f, 15f, 1f))
        fill(roundRect(16.5f, 4.5f, 3.5f, 15f, 1f))
    }

    val EzBar: ImageVector = icon("EzBar") {
        stroke("M1 12H8.5L10 9.5 12 14.5 14 9.5 15.5 12H23", width = 2f)
        fill(roundRect(3.5f, 4.5f, 3.5f, 15f, 1f))
        fill(roundRect(17f, 4.5f, 3.5f, 15f, 1f))
    }

    val Cable: ImageVector = icon("Cable") {
        fill(
            "M12 1.5a4 4 0 1 1 0 8 4 4 0 0 1 0-8zm0 2.6a1.4 1.4 0 1 0 0 2.8 1.4 1.4 0 0 0 0-2.8z",
            PathFillType.EvenOdd
        )
        fill("M11 9h2v7h-2z")
        stroke("M12 15l-5 6h10z", width = 2f)
    }

    val Machine: ImageVector = icon("Machine") {
        fill("M3 2h18v2.2H3zM3 2h2.2v20H3zM18.8 2H21v20h-2.2zM11 4h2v7h-2z")
        fill(roundRect(7.2f, 11f, 9.6f, 3f, 0.75f))
        fill(roundRect(7.2f, 15f, 9.6f, 3f, 0.75f))
        fill(roundRect(7.2f, 19f, 9.6f, 3f, 0.75f))
    }

    val Kettlebell: ImageVector = icon("Kettlebell") {
        fill("M5 15a7 7 0 1 0 14 0a7 7 0 1 0-14 0Z")
        stroke("M8.75 10C7.25 6.25 8.5 3 12 3s4.75 3.25 3.25 7", width = 2.25f)
    }

    val ResistanceBand: ImageVector = icon("ResistanceBand") {
        fill(
            "M12 5c6 0 10.5 3.1 10.5 7s-4.5 7-10.5 7S1.5 15.9 1.5 12 6 5 12 5zm0 3c-4.7 0-7.5 2.2-7.5 4s2.8 4 7.5 4 7.5-2.2 7.5-4-2.8-4-7.5-4z",
            PathFillType.EvenOdd
        )
    }

    val SmithMachine: ImageVector = icon("SmithMachine") {
        fill("M6 2h2v18H6zM16 2h2v18h-2zM3 20h18v2H3zM1 10h22v2H1z")
        fill(roundRect(4.5f, 8f, 5f, 6f, 1f))
        fill(roundRect(14.5f, 8f, 5f, 6f, 1f))
    }

    private fun roundRect(x: Float, y: Float, w: Float, h: Float, r: Float): String {
        val straightW = w - 2f * r
        val straightH = h - 2f * r
        return "M${x + r} ${y}h${straightW}a$r $r 0 0 1 $r ${r}v${straightH}a$r $r 0 0 1 ${-r} ${r}" +
            "h${-straightW}a$r $r 0 0 1 ${-r} ${-r}v${-straightH}a$r $r 0 0 1 $r ${-r}Z"
    }

    private fun icon(name: String, paths: ImageVector.Builder.() -> Unit): ImageVector =
        ImageVector.Builder(
            name = name,
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
        ).apply(paths).build()

    private fun ImageVector.Builder.fill(
        pathData: String,
        fillType: PathFillType = PathFillType.NonZero,
    ) {
        addPath(
            pathData = addPathNodes(pathData),
            fill = SolidColor(Color.Black),
            pathFillType = fillType,
        )
    }

    private fun ImageVector.Builder.stroke(pathData: String, width: Float) {
        addPath(
            pathData = addPathNodes(pathData),
            stroke = SolidColor(Color.Black),
            strokeLineWidth = width,
            strokeLineJoin = StrokeJoin.Round,
        )
    }
}
