package com.ferrea.feature.settings

import com.ferrea.R
import com.ferrea.feature.settings.model.THEME_PRESETS
import com.ferrea.feature.settings.model.themeColorName
import org.junit.Assert.assertEquals
import org.junit.Test

class ThemePresetsTest {
    @Test
    fun `every preset shows its own name`() {
        THEME_PRESETS.forEach { assertEquals(it.name, themeColorName(it.color)) }
        assertEquals(R.string.color_blue, themeColorName(0xFF2196F3))
    }

    @Test
    fun `any other color is custom`() {
        assertEquals(R.string.theme_colors_custom, themeColorName(0xFF123456))
    }
}
