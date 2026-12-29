package com.masar.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import com.masar.app.domain.model.ThemeMode

private val MasarDarkScheme = darkColorScheme(
    primary = MasarColors.EmeraldPrimary,
    onPrimary = Color.White,
    primaryContainer = MasarColors.EmeraldDeep,
    onPrimaryContainer = MasarColors.BeigeLight,
    secondary = MasarColors.BeigeWarm,
    onSecondary = Color(0xFF1A160E),
    secondaryContainer = MasarColors.DarkCardElevated,
    onSecondaryContainer = MasarColors.BeigeLight,
    background = MasarColors.DarkBg,
    onBackground = MasarColors.DarkTextPrimary,
    surface = MasarColors.DarkSurface,
    onSurface = MasarColors.DarkTextPrimary,
    surfaceVariant = MasarColors.DarkCard,
    onSurfaceVariant = MasarColors.DarkTextSecondary,
    outline = MasarColors.DarkOutline,
    error = MasarColors.LiveRed,
    onError = Color.White
)

private val MasarLightScheme = lightColorScheme(
    primary = MasarColors.EmeraldDeep,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD8EBE3),
    onPrimaryContainer = MasarColors.EmeraldDeep,
    secondary = MasarColors.BeigeMuted,
    onSecondary = Color.White,
    secondaryContainer = MasarColors.LightCardElevated,
    onSecondaryContainer = MasarColors.LightTextPrimary,
    background = MasarColors.LightBg,
    onBackground = MasarColors.LightTextPrimary,
    surface = MasarColors.LightSurface,
    onSurface = MasarColors.LightTextPrimary,
    surfaceVariant = MasarColors.LightCard,
    onSurfaceVariant = MasarColors.LightTextSecondary,
    outline = MasarColors.LightOutline,
    error = MasarColors.LiveRed,
    onError = Color.White
)

@Composable
fun MasarTheme(
    themeMode: ThemeMode = ThemeMode.DARK,
    fontScale: Float = 1.0f,
    content: @Composable () -> Unit
) {
    val useDark = when (themeMode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.AUTO -> isSystemInDarkTheme()
    }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        MaterialTheme(
            colorScheme = if (useDark) MasarDarkScheme else MasarLightScheme,
            typography = masarTypography(fontScale),
            content = content
        )
    }
}
