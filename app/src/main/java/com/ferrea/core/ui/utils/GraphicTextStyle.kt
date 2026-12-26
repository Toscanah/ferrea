package com.ferrea.core.ui.utils

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.isSpecified

private const val MAX_GRAPHIC_FONT_SCALE = 1.3f

/**
 * Limits how far text grows with the system font size. Only for text inside a fixed-size graphic,
 * such as chart axes or grid labels, where full scaling would clip it or cover the data.
 */
@Composable
fun TextStyle.withCappedFontScale(): TextStyle {
    val fontScale = LocalDensity.current.fontScale
    if (fontScale <= MAX_GRAPHIC_FONT_SCALE) return this
    val factor = MAX_GRAPHIC_FONT_SCALE / fontScale
    return copy(
        fontSize = if (fontSize.isSpecified) fontSize * factor else fontSize,
        lineHeight = if (lineHeight.isSpecified) lineHeight * factor else lineHeight
    )
}
