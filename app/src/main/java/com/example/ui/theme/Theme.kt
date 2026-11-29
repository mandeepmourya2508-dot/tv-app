package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val ObsidianDarkColorScheme = darkColorScheme(
    primary = ElectricCyan,
    onPrimary = OnElectricCyan,
    primaryContainer = ElectricCyanContainer,
    onPrimaryContainer = ElectricCyan,
    secondary = AmberSignal,
    onSecondary = Color(0xFF281800),
    secondaryContainer = AmberSignalContainer,
    onSecondaryContainer = AmberSignal,
    tertiary = CoralPower,
    onTertiary = Color.White,
    tertiaryContainer = CoralPowerContainer,
    onTertiaryContainer = CoralPower,
    background = ObsidianBg,
    onBackground = FrostWhite,
    surface = ObsidianSurface,
    onSurface = FrostWhite,
    surfaceVariant = ObsidianSurfaceElevated,
    onSurfaceVariant = CoolSlate,
    surfaceContainerLowest = ObsidianBg,
    surfaceContainerLow = ObsidianSurface,
    surfaceContainer = ObsidianSurfaceElevated,
    surfaceContainerHigh = ObsidianKeycap,
    surfaceContainerHighest = Color(0xFF2D3444),
    outline = ObsidianOutline,
    outlineVariant = Color(0xFF252B38),
    error = CoralPower,
    onError = Color.White,
    errorContainer = CoralPowerContainer,
    onErrorContainer = CoralPower
)

private val StudioLightColorScheme = lightColorScheme(
    primary = TealDeep,
    onPrimary = Color.White,
    primaryContainer = TealDeepContainer,
    onPrimaryContainer = Color(0xFF00201A),
    secondary = Color(0xFFC97800),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFFFE5BE),
    onSecondaryContainer = Color(0xFF331C00),
    tertiary = Color(0xFFD92B3A),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFFFDAD9),
    onTertiaryContainer = Color(0xFF410008),
    background = StudioLightBg,
    onBackground = InkCharcoal,
    surface = StudioLightSurface,
    onSurface = InkCharcoal,
    surfaceVariant = StudioLightSurfaceElevated,
    onSurfaceVariant = SlateSecondary,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = StudioLightBg,
    surfaceContainer = StudioLightSurfaceElevated,
    surfaceContainerHigh = Color(0xFFE0E5F0),
    surfaceContainerHighest = Color(0xFFD5DCE9),
    outline = StudioLightOutline,
    outlineVariant = Color(0xFFE2E7F1),
    error = Color(0xFFD92B3A),
    onError = Color.White,
    errorContainer = Color(0xFFFFDAD9),
    onErrorContainer = Color(0xFF410008)
)

val TvRemoteShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

enum class ThemePreference(val label: String) {
    DARK("Obsidian Dark"),
    LIGHT("Daylight"),
    SYSTEM("System")
}

@Composable
fun TvRemoteTheme(
    themePreference: ThemePreference = ThemePreference.DARK,
    content: @Composable () -> Unit
) {
    val useDark = when (themePreference) {
        ThemePreference.DARK -> true
        ThemePreference.LIGHT -> false
        ThemePreference.SYSTEM -> isSystemInDarkTheme()
    }

    MaterialTheme(
        colorScheme = if (useDark) ObsidianDarkColorScheme else StudioLightColorScheme,
        typography = TvRemoteTypography,
        shapes = TvRemoteShapes,
        content = content
    )
}
