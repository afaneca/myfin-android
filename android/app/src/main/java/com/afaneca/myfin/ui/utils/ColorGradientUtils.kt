package com.afaneca.myfin.ui.utils

import androidx.compose.ui.graphics.Color

data class GradientColors(
    val start: Color,
    val end: Color,
) {
    val isTransparent: Boolean
        get() = start == Color.Transparent && end == Color.Transparent
}

const val DEFAULT_COLOR_GRADIENT = "red-gradient"

val colorGradientOptions = listOf(
    "red-gradient",
    "blue-gradient",
    "green-gradient",
    "orange-gradient",
    "dark-gray-gradient",
    "light-gray-gradient",
    "purple-gradient",
    "pink-gradient",
    "dark-blue-gradient",
    "brown-gradient",
    "light-green-gradient",
    "dark-red-gradient",
    "yellow-gradient",
    "roseanna-gradient",
    "mauve-gradient",
    "lush-gradient",
    "pale-wood-gradient",
    "aubergine-gradient",
    "orange-coral-gradient",
    "decent-gradient",
    "dusk-gradient",
    "dull-gradient",
    "aqua-color",
    "blue-color",
    "green-color",
    "teal-color",
    "coral-color",
    "yellow-color",
    "orange-color",
    "pale-color",
    "pink-color",
    "brown-color",
    "red-color",
    "",
)

fun colorGradientColors(value: String?): GradientColors = when (value.orEmpty()) {
    "red-gradient" -> GradientColors(Color(0xFFFF5252), Color(0xFFF48FB1))
    "blue-gradient" -> GradientColors(Color(0xFF0288D1), Color(0xFF26C6DA))
    "green-gradient" -> GradientColors(Color(0xFF43A047), Color(0xFF1DE9B6))
    "orange-gradient" -> GradientColors(Color(0xFFFF6F00), Color(0xFFFFCA28))
    "dark-gray-gradient" -> GradientColors(Color(0xFF424242), Color(0xFF757575))
    "light-gray-gradient" -> GradientColors(Color(0xFF797979), Color(0xFFB9B7B7))
    "purple-gradient" -> GradientColors(Color(0xFF7B1FA2), Color(0xFFBA68C8))
    "pink-gradient" -> GradientColors(Color(0xFFD81B60), Color(0xFFF06292))
    "dark-blue-gradient" -> GradientColors(Color(0xFF1A237E), Color(0xFF3949AB))
    "brown-gradient" -> GradientColors(Color(0xFF5D4037), Color(0xFF8D6E63))
    "light-green-gradient" -> GradientColors(Color(0xFF689F38), Color(0xFFAED581))
    "dark-red-gradient" -> GradientColors(Color(0xFFB71C1C), Color(0xFFE57373))
    "yellow-gradient" -> GradientColors(Color(0xFFFDD835), Color(0xFFFFF176))
    "roseanna-gradient" -> GradientColors(Color(0xFFFFAFBD), Color(0xFFFFC3A0))
    "mauve-gradient" -> GradientColors(Color(0xFF42275A), Color(0xFF734B6D))
    "lush-gradient" -> GradientColors(Color(0xFF56AB2F), Color(0xFFA8E063))
    "pale-wood-gradient" -> GradientColors(Color(0xFFEACDA3), Color(0xFFD6AE7B))
    "aubergine-gradient" -> GradientColors(Color(0xFFAA076B), Color(0xFF61045F))
    "orange-coral-gradient" -> GradientColors(Color(0xFFFF9966), Color(0xFFFF5E62))
    "decent-gradient" -> GradientColors(Color(0xFF4CA1AF), Color(0xFFC4E0E5))
    "dusk-gradient" -> GradientColors(Color(0xFF2C3E50), Color(0xFFBDC3C7))
    "dull-gradient" -> GradientColors(Color(0xFFC9D6FF), Color(0xFFE2E2E2))
    "aqua-color" -> GradientColors(Color(0xFF97E3D5), Color(0xFF97E3D5))
    "blue-color" -> GradientColors(Color(0xFFA6CEE3), Color(0xFFA6CEE3))
    "green-color" -> GradientColors(Color(0xFF7FC97F), Color(0xFF7FC97F))
    "teal-color" -> GradientColors(Color(0xFF61CDBB), Color(0xFF61CDBB))
    "coral-color" -> GradientColors(Color(0xFFF47560), Color(0xFFF47560))
    "yellow-color" -> GradientColors(Color(0xFFF1E15B), Color(0xFFF1E15B))
    "orange-color" -> GradientColors(Color(0xFFE8A838), Color(0xFFE8A838))
    "pale-color" -> GradientColors(Color(0xFFE8C1A0), Color(0xFFE8C1A0))
    "pink-color" -> GradientColors(Color(0xFFBC80BD), Color(0xFFBC80BD))
    "brown-color" -> GradientColors(Color(0xFF9C755F), Color(0xFF9C755F))
    "red-color" -> GradientColors(Color(0xFFFF596F), Color(0xFFFF596F))
    else -> GradientColors(Color.Transparent, Color.Transparent)
}
