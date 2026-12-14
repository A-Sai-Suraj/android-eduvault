package com.eduvault.presentation.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import com.eduvault.domain.model.ThemeMode

private val LightColorScheme = lightColorScheme(
    primary = LightPrimary,
    onPrimary = LightOnPrimary,
    primaryContainer = LightPrimaryContainer,
    onPrimaryContainer = LightOnPrimaryContainer,
    secondary = LightSecondary,
    onSecondary = LightOnSecondary,
    secondaryContainer = LightSecondaryContainer,
    onSecondaryContainer = LightOnSecondaryContainer,
    tertiary = LightTertiary,
    tertiaryContainer = LightTertiaryContainer,
    onTertiaryContainer = LightOnTertiaryContainer,
    background = LightBackground,
    onBackground = LightTextPrimary,
    surface = LightSurface,
    onSurface = LightTextPrimary,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightTextSecondary,
    outline = LightBorder,
    outlineVariant = LightBorder,
    error = LightError,
    errorContainer = LightErrorContainer,
)

private val DarkColorScheme = darkColorScheme(
    primary = DarkPrimary,
    onPrimary = DarkOnPrimary,
    primaryContainer = DarkPrimaryContainer,
    onPrimaryContainer = DarkOnPrimaryContainer,
    secondary = DarkSecondary,
    onSecondary = DarkOnSecondary,
    secondaryContainer = DarkSecondaryContainer,
    onSecondaryContainer = DarkOnSecondaryContainer,
    tertiary = DarkTertiary,
    tertiaryContainer = DarkTertiaryContainer,
    onTertiaryContainer = DarkOnTertiaryContainer,
    background = DarkBackground,
    onBackground = DarkTextPrimary,
    surface = DarkSurface,
    onSurface = DarkTextPrimary,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkTextSecondary,
    outline = DarkBorder,
    outlineVariant = DarkBorder,
    error = DarkError,
    errorContainer = DarkErrorContainer,
)

@Immutable
data class EduVaultExtendedColors(
    val border: Color,
    val mutedText: Color,
    val success: Color,
    val successContainer: Color,
    val bookmark: Color,
    val warning: Color,
    val isDark: Boolean,
)

val LocalEduVaultColors = staticCompositionLocalOf {
    EduVaultExtendedColors(
        border = LightBorder,
        mutedText = LightTextMuted,
        success = SuccessGreen,
        successContainer = SuccessGreenContainerLight,
        bookmark = BookmarkRose,
        warning = WarningAmber,
        isDark = false,
    )
}

@Composable
fun EduVaultTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    content: @Composable () -> Unit,
) {
    val isDark = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    val colorScheme = if (isDark) DarkColorScheme else LightColorScheme
    val extendedColors = if (isDark) {
        EduVaultExtendedColors(
            border = DarkBorder,
            mutedText = DarkTextMuted,
            success = Color(0xFF34D399),
            successContainer = SuccessGreenContainerDark,
            bookmark = Color(0xFFFB7185),
            warning = Color(0xFFFBBF24),
            isDark = true,
        )
    } else {
        EduVaultExtendedColors(
            border = LightBorder,
            mutedText = LightTextMuted,
            success = SuccessGreen,
            successContainer = SuccessGreenContainerLight,
            bookmark = BookmarkRose,
            warning = WarningAmber,
            isDark = false,
        )
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !isDark
                WindowCompat.getInsetsController(window, view).isAppearanceLightNavigationBars = !isDark
            }
        }
    }

    CompositionLocalProvider(LocalEduVaultColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = EduVaultTypography,
            shapes = EduVaultShapes,
            content = content,
        )
    }
}
