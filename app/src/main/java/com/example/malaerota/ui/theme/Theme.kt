package com.example.malaerota.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LightColorScheme = lightColorScheme(
    primary = ForestGreen,
    onPrimary = White,
    primaryContainer = SoftMint,
    onPrimaryContainer = DeepForest,
    secondary = Sage,
    onSecondary = White,
    secondaryContainer = SoftMint,
    onSecondaryContainer = DeepForest,
    tertiary = WarmGold,
    onTertiary = White,
    background = PaleMint,
    onBackground = Ink,
    surface = White,
    surfaceDim = Color(0xFFDCE5DE),
    surfaceBright = White,
    surfaceContainerLowest = White,
    surfaceContainerLow = Color(0xFFF7F8F5),
    surfaceContainer = Color(0xFFF1F6F4),
    surfaceContainerHigh = Color(0xFFE9F1EF),
    surfaceContainerHighest = Color(0xFFD7EEE7),
    surfaceTint = ForestGreen,
    onSurface = Ink,
    surfaceVariant = Color(0xFFE9F1EF),
    onSurfaceVariant = MutedInk,
    outline = Color(0xFF82949A),
    error = ErrorRed
)

private val DarkColorScheme = darkColorScheme(
    primary = Color(0xFF9DD4BC),
    onPrimary = Color(0xFF003829),
    primaryContainer = Color(0xFF15513F),
    onPrimaryContainer = Color(0xFFC1EBD7),
    secondary = Color(0xFFB4CCBE),
    onSecondary = Color(0xFF20352B),
    tertiary = Color(0xFFFFC078),
    onTertiary = Color(0xFF452B06),
    background = Color(0xFF101A15),
    onBackground = Color(0xFFE0E9E2),
    surface = Color(0xFF17221C),
    onSurface = Color(0xFFE0E9E2),
    surfaceVariant = Color(0xFF28362E),
    onSurfaceVariant = Color(0xFFB9C9BE),
    outline = Color(0xFF89968F),
    error = Color(0xFFFFB4AB)
)

@Composable
fun MalaERotaTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme,
        typography = Typography,
        content = content
    )
}
