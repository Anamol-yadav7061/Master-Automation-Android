package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import com.example.core.model.ThemeMode

private val GraphiteDarkScheme = darkColorScheme(
    primary = GraphiteSage,
    onPrimary = GraphiteOnAccent,
    primaryContainer = GraphiteElevated,
    onPrimaryContainer = GraphiteSage,
    secondary = GraphiteSlate,
    onSecondary = GraphiteOnAccent,
    secondaryContainer = GraphiteElevated,
    onSecondaryContainer = GraphiteTextPrimary,
    tertiary = GraphiteBrass,
    onTertiary = GraphiteOnAccent,
    tertiaryContainer = GraphiteElevated,
    onTertiaryContainer = GraphiteBrass,
    background = GraphiteBackground,
    onBackground = GraphiteTextPrimary,
    surface = GraphiteBackground,
    onSurface = GraphiteTextPrimary,
    surfaceVariant = GraphiteCard,
    onSurfaceVariant = GraphiteTextSecondary,
    surfaceContainerLowest = GraphiteBackground,
    surfaceContainerLow = GraphiteCard,
    surfaceContainer = GraphiteCard,
    surfaceContainerHigh = GraphiteElevated,
    surfaceContainerHighest = GraphiteElevated,
    outline = GraphiteBorder,
    outlineVariant = GraphiteBorder,
    error = GraphiteDanger,
    onError = GraphiteOnAccent,
    errorContainer = GraphiteElevated,
    onErrorContainer = GraphiteDanger
)

private val WarmLightScheme = lightColorScheme(
    primary = WarmSage,
    onPrimary = WarmOnAccent,
    primaryContainer = WarmElevated,
    onPrimaryContainer = WarmSage,
    secondary = WarmSlate,
    onSecondary = WarmOnAccent,
    secondaryContainer = WarmElevated,
    onSecondaryContainer = WarmTextPrimary,
    tertiary = WarmBrass,
    onTertiary = WarmOnAccent,
    tertiaryContainer = WarmElevated,
    onTertiaryContainer = WarmBrass,
    background = WarmBackground,
    onBackground = WarmTextPrimary,
    surface = WarmBackground,
    onSurface = WarmTextPrimary,
    surfaceVariant = WarmCard,
    onSurfaceVariant = WarmTextSecondary,
    surfaceContainerLowest = WarmCard,
    surfaceContainerLow = WarmCard,
    surfaceContainer = WarmCard,
    surfaceContainerHigh = WarmElevated,
    surfaceContainerHighest = WarmElevated,
    outline = WarmBorder,
    outlineVariant = WarmBorder,
    error = WarmDanger,
    onError = WarmOnAccent,
    errorContainer = WarmElevated,
    onErrorContainer = WarmDanger
)

val AnamolShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun AnamolAutoClickerTheme(
    themeMode: ThemeMode = ThemeMode.DARK,
    content: @Composable () -> Unit
) {
    val useDark = when (themeMode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    MaterialTheme(
        colorScheme = if (useDark) GraphiteDarkScheme else WarmLightScheme,
        typography = AnamolTypography,
        shapes = AnamolShapes,
        content = content
    )
}
