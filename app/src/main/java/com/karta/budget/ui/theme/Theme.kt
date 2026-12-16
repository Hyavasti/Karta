package com.karta.budget.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.unit.dp
import com.karta.budget.ui.settings.AppAccentColor
import com.karta.budget.ui.settings.AppCurrency
import com.karta.budget.ui.settings.LocalAppCurrency
import com.karta.budget.ui.settings.ThemeMode

val KartaHairlineBorderWidth = 1.dp

@Composable
fun KartaTheme(
    themeMode: ThemeMode = ThemeMode.DARK,
    accentColor: AppAccentColor = AppAccentColor.MONOCHROME,
    currency: AppCurrency = AppCurrency.PHP,
    content: @Composable () -> Unit
) {
    val useDarkTheme = when (themeMode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }

    val colorScheme = if (useDarkTheme) {
        darkColorScheme(
            primary = accentColor.darkPrimary,
            onPrimary = accentColor.darkOnPrimary,
            secondary = KartaTextSecondary,
            onSecondary = KartaBackground,
            background = KartaBackground,
            onBackground = KartaTextPrimary,
            surface = KartaSurfaceElevated,
            onSurface = KartaTextPrimary,
            surfaceVariant = KartaSurfaceInteractive,
            onSurfaceVariant = KartaTextSecondary,
            outline = KartaBorderHairline,
            outlineVariant = KartaBorderHairline,
            error = KartaError,
            onError = KartaBackground
        )
    } else {
        lightColorScheme(
            primary = accentColor.lightPrimary,
            onPrimary = accentColor.lightOnPrimary,
            secondary = KartaLightTextSecondary,
            onSecondary = KartaLightBackground,
            background = KartaLightBackground,
            onBackground = KartaLightTextPrimary,
            surface = KartaLightSurfaceElevated,
            onSurface = KartaLightTextPrimary,
            surfaceVariant = KartaLightSurfaceInteractive,
            onSurfaceVariant = KartaLightTextSecondary,
            outline = KartaLightBorderHairline,
            outlineVariant = KartaLightBorderHairline,
            error = KartaError,
            onError = KartaLightSurfaceElevated
        )
    }

    CompositionLocalProvider(LocalAppCurrency provides currency) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = KartaTypography,
            content = content
        )
    }
}
