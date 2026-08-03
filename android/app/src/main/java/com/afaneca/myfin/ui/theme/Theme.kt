package com.afaneca.myfin.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import typography

private val DarkColorScheme = darkColorScheme(
    primary = AccentCoralLight,
    onPrimary = Color(0xFF482016),
    primaryContainer = Color(0xFF693223),
    onPrimaryContainer = Color(0xFFFFDAD0),
    secondary = Color(0xFFD5C1B5),
    onSecondary = Color(0xFF392E28),
    secondaryContainer = Color(0xFF51443D),
    onSecondaryContainer = Color(0xFFF2DED3),
    tertiary = Color(0xFFCFC39B),
    onTertiary = Color(0xFF373116),
    tertiaryContainer = Color(0xFF4F482B),
    onTertiaryContainer = Color(0xFFECE0B5),
    background = Color(0xFF2B2622),
    onBackground = Color(0xFFF3ECE6),
    surface = Color(0xFF2B2622),
    onSurface = Color(0xFFF3ECE6),
    surfaceVariant = Color(0xFF574D46),
    onSurfaceVariant = Color(0xFFDCCFC6),
    outline = Color(0xFF8F8178),
    outlineVariant = Color(0xFF504740),
    surfaceDim = Color(0xFF2B2622),
    surfaceBright = Color(0xFF564C45),
    surfaceContainerLowest = Color(0xFF24201D),
    surfaceContainerLow = Color(0xFF332E29),
    surfaceContainer = Color(0xFF3B342F),
    surfaceContainerHigh = Color(0xFF433B35),
    surfaceContainerHighest = Color(0xFF4C433C),
)

private val LightColorScheme = lightColorScheme(
    primary = AccentCoral,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFF5D8CE),
    onPrimaryContainer = Color(0xFF4D1D11),
    secondary = WarmGray,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFEBDDD5),
    onSecondaryContainer = Color(0xFF2C211C),
    tertiary = MutedOlive,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFE9E1BD),
    onTertiaryContainer = Color(0xFF29230C),
    background = WarmIvory,
    onBackground = WarmInk,
    surface = WarmIvory,
    onSurface = WarmInk,
    surfaceVariant = Color(0xFFECE7E0),
    onSurfaceVariant = Color(0xFF554A44),
    outline = Color(0xFF887A72),
    outlineVariant = Color(0xFFD8CFC8),
    surfaceDim = Color(0xFFDDD8D1),
    surfaceBright = Color(0xFFFDFBF6),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF3F0EA),
    surfaceContainer = Color(0xFFEDEAE4),
    surfaceContainerHigh = Color(0xFFE7E4DE),
    surfaceContainerHighest = Color(0xFFE1DED8),
)

val LocalSpacing = compositionLocalOf { Spacing() }

@Composable
fun AppTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    // Dynamic color is available on Android 12+
    dynamicColor: Boolean = true,
    content: @Composable () -> Unit
) {

    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }

        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }

    CompositionLocalProvider(
        LocalSpacing provides Spacing(),
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = typography,
            shapes = shapes,
            content = content
        )
    }
}
