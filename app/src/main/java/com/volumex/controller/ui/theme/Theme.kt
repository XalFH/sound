package com.volumex.controller.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.volumex.controller.settings.ThemeMode

@Immutable
data class VolumeXExtraColors(
    val cardBorder: Color,
    val success: Color,
    val successContainer: Color,
    val warning: Color,
    val warningContainer: Color
)

private val LightExtraColors = VolumeXExtraColors(
    cardBorder = VolumeXBorder,
    success = VolumeXSuccess,
    successContainer = VolumeXSuccessContainer,
    warning = VolumeXWarning,
    warningContainer = VolumeXWarningContainer
)

private val DarkExtraColors = VolumeXExtraColors(
    cardBorder = VolumeXDarkBorder,
    success = VolumeXDarkSuccess,
    successContainer = VolumeXDarkSuccessContainer,
    warning = Color(0xFFF5A623),
    warningContainer = VolumeXDarkWarningContainer
)

val LocalVolumeXColors = staticCompositionLocalOf { LightExtraColors }

private val VolumeXLightColorScheme = lightColorScheme(
    primary = VolumeXPrimary,
    onPrimary = Color.White,
    primaryContainer = VolumeXPrimaryContainer,
    onPrimaryContainer = VolumeXOnPrimaryContainer,
    secondary = VolumeXSecondary,
    onSecondary = Color.White,
    secondaryContainer = VolumeXPrimaryContainer,
    onSecondaryContainer = VolumeXPrimary,
    background = VolumeXBackground,
    onBackground = VolumeXTextPrimary,
    surface = VolumeXSurface,
    onSurface = VolumeXTextPrimary,
    surfaceVariant = VolumeXSurfaceVariant,
    onSurfaceVariant = VolumeXTextSecondary,
    outline = VolumeXBorder,
    outlineVariant = VolumeXBorder,
    error = VolumeXError,
    onError = Color.White,
    errorContainer = VolumeXErrorContainer,
    onErrorContainer = VolumeXError
)

private val VolumeXDarkColorScheme = darkColorScheme(
    primary = VolumeXDarkPrimary,
    onPrimary = Color(0xFF0E102B),
    primaryContainer = VolumeXDarkPrimaryContainer,
    onPrimaryContainer = VolumeXDarkOnPrimaryContainer,
    secondary = VolumeXDarkSecondary,
    onSecondary = Color(0xFF15173B),
    secondaryContainer = VolumeXDarkPrimaryContainer,
    onSecondaryContainer = VolumeXDarkSecondary,
    background = VolumeXDarkBackground,
    onBackground = VolumeXDarkTextPrimary,
    surface = VolumeXDarkSurface,
    onSurface = VolumeXDarkTextPrimary,
    surfaceVariant = VolumeXDarkSurfaceVariant,
    onSurfaceVariant = VolumeXDarkTextSecondary,
    outline = VolumeXDarkBorder,
    outlineVariant = VolumeXDarkBorder,
    error = Color(0xFFFF6B7D),
    onError = Color(0xFF330A11),
    errorContainer = Color(0xFF42161E),
    onErrorContainer = Color(0xFFFFB2BC)
)

private val VolumeXShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun VolumeXTheme(
    themeMode: ThemeMode = ThemeMode.LIGHT,
    content: @Composable () -> Unit
) {
    val isDark = when (themeMode) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }

    val colorScheme = if (isDark) VolumeXDarkColorScheme else VolumeXLightColorScheme
    val extraColors = if (isDark) DarkExtraColors else LightExtraColors

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                val insetsController = WindowCompat.getInsetsController(window, view)
                insetsController.isAppearanceLightStatusBars = !isDark
                insetsController.isAppearanceLightNavigationBars = !isDark
            }
        }
    }

    CompositionLocalProvider(LocalVolumeXColors provides extraColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = VolumeXTypography,
            shapes = VolumeXShapes,
            content = content
        )
    }
}

object VolumeXThemeTokens {
    val extra: VolumeXExtraColors
        @Composable
        get() = LocalVolumeXColors.current
}
