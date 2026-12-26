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

internal val DarkColorScheme = darkColorScheme(
    primary = MyFinDarkBlue,
    onPrimary = MyFinDarkBackground,
    primaryContainer = Color(0xFF2C4D71),
    onPrimaryContainer = Color(0xFFDCEEFF),
    inversePrimary = MyFinLightBlue,
    secondary = Color(0xFF81C995),
    onSecondary = Color(0xFF123721),
    secondaryContainer = Color(0xFF274A37),
    onSecondaryContainer = Color(0xFFBDECCB),
    tertiary = Color(0xFF7CD5DE),
    onTertiary = Color(0xFF00363D),
    tertiaryContainer = Color(0xFF194952),
    onTertiaryContainer = Color(0xFFBDECF2),
    background = MyFinDarkBackground,
    onBackground = MyFinDarkText,
    surface = MyFinDarkBackground,
    onSurface = MyFinDarkText,
    surfaceVariant = Color(0xFF37495D),
    onSurfaceVariant = Color(0xFFC1CEDC),
    inverseSurface = MyFinLightBackground,
    inverseOnSurface = MyFinLightText,
    outline = Color(0xFF899BAF),
    outlineVariant = Color(0xFF405367),
    surfaceDim = MyFinDarkBackground,
    surfaceBright = Color(0xFF40546C),
    surfaceContainerLowest = Color(0xFF192635),
    surfaceContainerLow = Color(0xFF253649),
    surfaceContainer = Color(0xFF2B3D51),
    surfaceContainerHigh = Color(0xFF314459),
    surfaceContainerHighest = Color(0xFF384C63),
)

internal val LightColorScheme = lightColorScheme(
    primary = MyFinLightBlue,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD9EAFF),
    onPrimaryContainer = Color(0xFF0D385E),
    inversePrimary = MyFinDarkBlue,
    secondary = Color(0xFF286C49),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFD9EFDF),
    onSecondaryContainer = Color(0xFF143D28),
    tertiary = Color(0xFF006A78),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFD5EFF3),
    onTertiaryContainer = Color(0xFF003940),
    background = MyFinLightBackground,
    onBackground = MyFinLightText,
    surface = MyFinLightBackground,
    onSurface = MyFinLightText,
    surfaceVariant = Color(0xFFE5ECF5),
    onSurfaceVariant = Color(0xFF46505A),
    inverseSurface = MyFinDarkBackground,
    inverseOnSurface = MyFinDarkText,
    outline = Color(0xFF687788),
    outlineVariant = Color(0xFFC5D0DD),
    surfaceDim = Color(0xFFDCE5F0),
    surfaceBright = Color.White,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color.White,
    surfaceContainer = Color(0xFFEDF2F8),
    surfaceContainerHigh = Color(0xFFE7EEF6),
    surfaceContainerHighest = Color(0xFFDFE8F3),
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
