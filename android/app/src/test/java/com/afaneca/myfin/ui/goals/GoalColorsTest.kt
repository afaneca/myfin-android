package com.afaneca.myfin.ui.goals

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import com.afaneca.myfin.domain.model.GoalAppearance
import com.afaneca.myfin.ui.theme.DarkColorScheme
import com.afaneca.myfin.ui.theme.LightColorScheme
import com.afaneca.myfin.ui.utils.colorGradientOptions
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GoalColorsTest {
    private val everyColor: List<String?> =
        (colorGradientOptions.filter { it.isNotBlank() } + GoalAppearance.autoColorGradients).distinct() + null

    @Test
    fun contrastRatioFollowsWcag() {
        assertEquals(21f, contrastRatio(Color.Black, Color.White), 0.01f)
        assertEquals(1f, contrastRatio(Color.Red, Color.Red), 0.001f)
        assertEquals(contrastRatio(Color.Blue, Color.Yellow), contrastRatio(Color.Yellow, Color.Blue), 0.001f)
    }

    @Test
    fun readableColorKeepsAPreferredColourThatAlreadyReads() {
        val navy = Color(0xFF1A237E)
        assertEquals(navy, readableColor(navy, Color.Black, listOf(Color.White)))
    }

    @Test
    fun readableColorMovesTowardTheFallbackOnlyAsFarAsNeeded() {
        val yellow = Color(0xFFFDD835)
        val result = readableColor(yellow, Color.Black, listOf(Color.White))
        assertTrue(contrastRatio(result, Color.White) >= GOAL_MIN_CONTRAST)
        assertTrue(result != Color.Black)
    }

    @Test
    fun readableTintWeakensALightColourOnlyWhenTextWouldNotRead() {
        val base = DarkColorScheme.surfaceContainerLow
        val text = DarkColorScheme.onSurface
        val yellow = Color(0xFFFDD835)
        val tint = readableTint(base, yellow, 0.36f, text)
        assertTrue(tint != base && tint != lerp(base, yellow, 0.36f))
        assertTrue(contrastRatio(lerp(tint, text, GOAL_SECONDARY_ALPHA), tint) >= GOAL_MIN_CONTRAST)

        val navy = Color(0xFF1A237E)
        assertEquals(lerp(base, navy, 0.36f), readableTint(base, navy, 0.36f, text))
    }

    @Test
    fun contentReadsOnEveryGoalSurfaceForEveryColourInLightAndDark() {
        listOf("light" to LightColorScheme, "dark" to DarkColorScheme).forEach { (mode, scheme) ->
            everyColor.forEach { key -> assertReadable(goalColors(key, scheme), "$key in $mode") }
        }
    }

    @Test
    fun contentReadsWithUnusualThemeColours() {
        val pale = LightColorScheme.copy(primary = Color(0xFFFFF59D), onSurface = Color(0xFF444444))
        val bright = DarkColorScheme.copy(primary = Color(0xFF263238), surfaceContainerLow = Color(0xFF555555))
        listOf(pale, bright).forEach { scheme: ColorScheme ->
            everyColor.forEach { key -> assertReadable(goalColors(key, scheme), "$key on a custom scheme") }
        }
    }

    private fun assertReadable(colors: GoalColors, label: String) {
        listOf(colors.container, colors.fill, colors.iconBackground).forEach { background ->
            val caption = lerp(background, colors.content, GOAL_SECONDARY_ALPHA)
            val ratio = contrastRatio(caption, background)
            assertTrue("$label: contrast $ratio", ratio >= GOAL_MIN_CONTRAST)
        }
    }
}
