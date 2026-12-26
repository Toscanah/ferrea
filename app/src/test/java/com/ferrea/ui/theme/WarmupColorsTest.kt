package com.ferrea.ui.theme

import org.junit.Assert.assertEquals
import org.junit.Test

class WarmupColorsTest {

    @Test
    fun `themes far from orange keep the orange`() {
        assertEquals(0f, warmupHueShift(themeHue = 210f, themeSaturation = 0.8f), 0.01f)
        assertEquals(0f, warmupHueShift(themeHue = 120f, themeSaturation = 0.8f), 0.01f)
        assertEquals(0f, warmupHueShift(themeHue = 60f, themeSaturation = 0.8f), 0.01f)
    }

    @Test
    fun `grey themes keep the orange`() {
        assertEquals(0f, warmupHueShift(themeHue = 30f, themeSaturation = 0.05f), 0.01f)
    }

    @Test
    fun `orange themes push warm-up away`() {
        assertEquals(-60f, warmupHueShift(themeHue = 30f, themeSaturation = 0.8f), 0.01f)
        assertEquals(-50f, warmupHueShift(themeHue = 40f, themeSaturation = 0.8f), 0.01f)
        assertEquals(50f, warmupHueShift(themeHue = 20f, themeSaturation = 0.8f), 0.01f)
    }

    @Test
    fun `hue distance wraps around the circle`() {
        assertEquals(0f, warmupHueShift(themeHue = 350f, themeSaturation = 0.8f), 0.01f)
        assertEquals(31f, warmupHueShift(themeHue = 1f, themeSaturation = 0.8f), 0.01f)
    }
}
