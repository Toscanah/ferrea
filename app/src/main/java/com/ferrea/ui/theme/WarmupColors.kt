package com.ferrea.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.core.graphics.ColorUtils
import kotlin.math.abs

private const val WARMUP_HUE = 30f
private const val CONFLICT_RANGE = 30f
private const val SHIFTED_DISTANCE = 60f
private const val MIN_THEME_SATURATION = 0.15f

data class WarmupColors(
    val accent: Color,
    val container: Color,
    val onContainer: Color,
)

/**
 * Hue rotation for the warm-up colors. Orange stays orange unless the theme is orange too:
 * then warm-up moves a fixed distance away from the theme, on the far side of it.
 */
internal fun warmupHueShift(themeHue: Float, themeSaturation: Float): Float {
    if (themeSaturation < MIN_THEME_SATURATION) return 0f

    val distance = ((themeHue - WARMUP_HUE + 540f) % 360f) - 180f
    if (abs(distance) >= CONFLICT_RANGE) return 0f

    val target = if (distance >= 0f) themeHue - SHIFTED_DISTANCE else themeHue + SHIFTED_DISTANCE
    return target - WARMUP_HUE
}

private fun Color.rotateHue(degrees: Float): Color {
    if (degrees == 0f) return this
    val hsl = FloatArray(3)
    ColorUtils.colorToHSL(toArgb(), hsl)
    hsl[0] = (hsl[0] + degrees + 360f) % 360f
    return Color(ColorUtils.HSLToColor(hsl))
}

/** Warm-up colors for the current theme, including the app's own light and dark choice. */
@Composable
fun warmupColors(): WarmupColors {
    val scheme = MaterialTheme.colorScheme
    val primary = scheme.primary
    val isDark = scheme.background.luminance() < 0.5f

    return remember(primary, isDark) {
        val hsl = FloatArray(3)
        ColorUtils.colorToHSL(primary.toArgb(), hsl)
        val shift = warmupHueShift(hsl[0], hsl[1])

        WarmupColors(
            accent = (if (isDark) warmupOrangeDark else warmupOrangeLight).rotateHue(shift),
            container = (if (isDark) warmupContainerDark else warmupContainerLight).rotateHue(shift),
            onContainer = (if (isDark) onWarmupContainerDark else onWarmupContainerLight).rotateHue(shift),
        )
    }
}
