package com.tunegrab.app.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

/**
 * Tema único do app: sempre escuro, sempre dourado.
 * O app nasceu escuro (Theme.Material3.Dark no XML) e o autor não pediu tema claro;
 * um colorScheme claro quebraria o contraste conferido de colors.xml.
 */
private val TuneGrabColorScheme = darkColorScheme(
    primary = GoldTheme.Primary,
    onPrimary = GoldTheme.OnPrimary,
    primaryContainer = GoldTheme.PrimaryContainer,
    onPrimaryContainer = GoldTheme.OnPrimaryContainer,
    secondary = GoldTheme.Secondary,
    onSecondary = GoldTheme.OnPrimary,
    secondaryContainer = GoldTheme.SecondaryContainer,
    onSecondaryContainer = GoldTheme.OnSecondaryContainer,
    tertiary = GoldTheme.Secondary,
    onTertiary = GoldTheme.OnPrimary,
    tertiaryContainer = GoldTheme.TertiaryContainer,
    onTertiaryContainer = GoldTheme.OnTertiaryContainer,
    background = GoldTheme.Background,
    onBackground = GoldTheme.OnBackground,
    surface = GoldTheme.Surface,
    onSurface = GoldTheme.OnSurface,
    surfaceVariant = GoldTheme.Stroke,
    onSurfaceVariant = GoldTheme.OnSurfaceVariant,
    surfaceContainer = GoldTheme.Surface,
    surfaceContainerHigh = GoldTheme.Stroke,
    surfaceContainerHighest = GoldTheme.SelectedCard,
    outline = GoldTheme.Outline,
    outlineVariant = GoldTheme.Stroke,
    error = GoldTheme.Danger,
    onError = GoldTheme.OnPrimary
)

@Composable
fun TuneGrabTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = TuneGrabColorScheme,
        typography = TuneGrabTypography,
        content = content
    )
}
