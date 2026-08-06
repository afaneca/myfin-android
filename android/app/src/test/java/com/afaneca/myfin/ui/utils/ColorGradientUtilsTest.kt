package com.afaneca.myfin.ui.utils

import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ColorGradientUtilsTest {

    @Test
    fun frontendGradientStopsArePreserved() {
        val colors = colorGradientColors("orange-coral-gradient")

        assertEquals(Color(0xFFFF9966), colors.start)
        assertEquals(Color(0xFFFF5E62), colors.end)
    }

    @Test
    fun paletteContainsAllFrontendOptions() {
        assertTrue(colorGradientOptions.containsAll(listOf(
            "red-gradient",
            "dull-gradient",
            "aqua-color",
            "red-color",
            "",
        )))
    }

    @Test
    fun unknownColorUsesTransparentFallback() {
        assertTrue(colorGradientColors("not-a-real-color").isTransparent)
    }
}
