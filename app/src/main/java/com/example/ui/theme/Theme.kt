package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.example.settings.AccentOption
import com.example.settings.ThemeMode

private val AbkShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun AbkPlayerTheme(
    themeMode: ThemeMode = ThemeMode.DARK,
    accentOption: AccentOption = AccentOption.ELECTRIC_BLUE,
    content: @Composable () -> Unit
) {
    val isDark = when (themeMode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }

    val primaryColor = when (accentOption) {
        AccentOption.ELECTRIC_BLUE -> AbkPrimaryBlue
        AccentOption.ROYAL_PURPLE -> AbkAccentPurple
        AccentOption.CYAN_WAVE -> AccentCyan
        AccentOption.EMERALD -> AccentEmerald
    }

    val secondaryColor = when (accentOption) {
        AccentOption.ELECTRIC_BLUE -> AbkAccentPurple
        AccentOption.ROYAL_PURPLE -> AbkPrimaryBlue
        AccentOption.CYAN_WAVE -> AbkPrimaryBlue
        AccentOption.EMERALD -> AccentCyan
    }

    val colorScheme = if (isDark) {
        darkColorScheme(
            primary = primaryColor,
            onPrimary = Color.White,
            primaryContainer = primaryColor.copy(alpha = 0.22f),
            onPrimaryContainer = Color.White,
            secondary = secondaryColor,
            onSecondary = Color.White,
            secondaryContainer = secondaryColor.copy(alpha = 0.22f),
            onSecondaryContainer = Color.White,
            tertiary = AccentCyan,
            background = AbkBackgroundDark,
            onBackground = AbkTextPrimaryDark,
            surface = AbkSurfaceDark,
            onSurface = AbkTextPrimaryDark,
            surfaceVariant = AbkSecondarySurfaceDark,
            onSurfaceVariant = AbkTextSecondaryDark,
            surfaceContainerLowest = Color(0xFF070A12),
            surfaceContainerLow = Color(0xFF101624),
            surfaceContainer = AbkSurfaceDark,
            surfaceContainerHigh = AbkSecondarySurfaceDark,
            surfaceContainerHighest = AbkElevatedSurfaceDark,
            outline = Color(0xFF2B3852),
            outlineVariant = Color(0xFF1E293D),
            error = AbkErrorRed,
            onError = Color.White
        )
    } else {
        lightColorScheme(
            primary = primaryColor,
            onPrimary = Color.White,
            primaryContainer = primaryColor.copy(alpha = 0.14f),
            onPrimaryContainer = AbkTextPrimaryLight,
            secondary = secondaryColor,
            onSecondary = Color.White,
            secondaryContainer = secondaryColor.copy(alpha = 0.14f),
            onSecondaryContainer = AbkTextPrimaryLight,
            tertiary = AccentCyan,
            background = AbkBackgroundLight,
            onBackground = AbkTextPrimaryLight,
            surface = AbkSurfaceLight,
            onSurface = AbkTextPrimaryLight,
            surfaceVariant = AbkSecondarySurfaceLight,
            onSurfaceVariant = AbkTextSecondaryLight,
            surfaceContainer = AbkSurfaceLight,
            surfaceContainerHigh = AbkSecondarySurfaceLight,
            outline = Color(0xFFCBD5E1),
            outlineVariant = Color(0xFFE2E8F0),
            error = AbkErrorRed,
            onError = Color.White
        )
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                WindowCompat.getInsetsController(window, view).apply {
                    isAppearanceLightStatusBars = !isDark
                    isAppearanceLightNavigationBars = !isDark
                }
            }
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = AbkTypography,
        shapes = AbkShapes,
        content = content
    )
}
