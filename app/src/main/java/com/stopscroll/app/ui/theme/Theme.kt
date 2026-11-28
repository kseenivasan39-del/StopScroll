package com.stopscroll.app.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

private val DarkColorScheme = darkColorScheme(
    primary = VioletPrimary,
    onPrimary = SoftWhiteText,
    primaryContainer = VioletPrimaryDark,
    onPrimaryContainer = VioletLight,
    secondary = CyanSecondary,
    onSecondary = CharcoalBackground,
    secondaryContainer = DarkSurfaceElevated,
    onSecondaryContainer = CyanLight,
    tertiary = MintAccent,
    onTertiary = CharcoalBackground,
    background = CharcoalBackground,
    onBackground = SoftWhiteText,
    surface = DarkSurface,
    onSurface = SoftWhiteText,
    surfaceVariant = DarkSurfaceElevated,
    onSurfaceVariant = SoftMutedText,
    outline = DarkSurfaceStroke,
    error = RoseDanger
)

private val LightColorScheme = lightColorScheme(
    primary = VioletPrimary,
    onPrimary = SoftWhiteText,
    primaryContainer = VioletLight,
    onPrimaryContainer = VioletPrimaryDark,
    secondary = CyanSecondary,
    onSecondary = LightBackground,
    secondaryContainer = LightSurfaceElevated,
    onSecondaryContainer = CyanSecondary,
    tertiary = MintAccent,
    onTertiary = LightBackground,
    background = LightBackground,
    onBackground = DarkText,
    surface = LightSurface,
    onSurface = DarkText,
    surfaceVariant = LightSurfaceElevated,
    onSurfaceVariant = DarkMutedText,
    outline = LightSurfaceStroke,
    error = RoseDanger
)

@Composable
fun StopScrollTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                window.statusBarColor = colorScheme.background.toArgb()
                window.navigationBarColor = colorScheme.background.toArgb()
                WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !darkTheme
                WindowCompat.getInsetsController(window, view).isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
