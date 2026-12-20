package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.dp
import com.example.model.AppThemeMode

val LocalAppThemeMode = staticCompositionLocalOf { AppThemeMode.DARK }

private val DarkVaultColorScheme = darkColorScheme(
    primary = MintPrimary,
    onPrimary = OnMint,
    primaryContainer = MintContainer,
    onPrimaryContainer = MintPrimary,
    secondary = AzureSecondary,
    onSecondary = OnAzure,
    secondaryContainer = AzureContainer,
    onSecondaryContainer = AzureSecondary,
    tertiary = AmberTertiary,
    onTertiary = ObsidianBg,
    tertiaryContainer = AmberContainer,
    onTertiaryContainer = AmberTertiary,
    error = CoralError,
    onError = ObsidianBg,
    errorContainer = CoralContainer,
    onErrorContainer = CoralError,
    background = ObsidianBg,
    onBackground = TextPrimary,
    surface = VaultSurface,
    onSurface = TextPrimary,
    surfaceVariant = VaultSurfaceElevated,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLowest = ObsidianBg,
    surfaceContainerLow = VaultSurface,
    surfaceContainer = VaultSurfaceElevated,
    surfaceContainerHigh = VaultSurfaceHigh,
    surfaceContainerHighest = VaultSurfaceHighest,
    outline = VaultOutline,
    outlineVariant = VaultOutlineSubtle
)

private val LightVaultColorScheme = lightColorScheme(
    primary = LightMintPrimary,
    onPrimary = LightOnMint,
    primaryContainer = LightMintContainer,
    onPrimaryContainer = LightMintPrimary,
    secondary = LightAzureSecondary,
    onSecondary = LightOnAzure,
    secondaryContainer = LightAzureContainer,
    onSecondaryContainer = LightAzureSecondary,
    tertiary = LightAmberTertiary,
    onTertiary = LightSurface,
    tertiaryContainer = LightAmberContainer,
    onTertiaryContainer = LightAmberTertiary,
    error = LightCoralError,
    onError = LightSurface,
    errorContainer = LightCoralContainer,
    onErrorContainer = LightCoralError,
    background = LightBg,
    onBackground = LightTextPrimary,
    surface = LightSurface,
    onSurface = LightTextPrimary,
    surfaceVariant = LightSurfaceElevated,
    onSurfaceVariant = LightTextSecondary,
    surfaceContainerLowest = LightSurface,
    surfaceContainerLow = LightBg,
    surfaceContainer = LightSurfaceElevated,
    surfaceContainerHigh = LightSurfaceHigh,
    surfaceContainerHighest = LightSurfaceHighest,
    outline = LightOutline,
    outlineVariant = LightOutlineSubtle
)

private val NeonPastelColorScheme = darkColorScheme(
    primary = PastelPrimary,
    onPrimary = PastelOnPrimary,
    primaryContainer = PastelPrimaryContainer,
    onPrimaryContainer = PastelPrimary,
    secondary = PastelSecondary,
    onSecondary = PastelOnSecondary,
    secondaryContainer = PastelSecondaryContainer,
    onSecondaryContainer = PastelSecondary,
    tertiary = PastelTertiary,
    onTertiary = PastelBg,
    tertiaryContainer = PastelTertiaryContainer,
    onTertiaryContainer = PastelTertiary,
    error = PastelError,
    onError = PastelBg,
    errorContainer = PastelErrorContainer,
    onErrorContainer = PastelError,
    background = PastelBg,
    onBackground = PastelTextPrimary,
    surface = PastelSurface,
    onSurface = PastelTextPrimary,
    surfaceVariant = PastelSurfaceElevated,
    onSurfaceVariant = PastelTextSecondary,
    surfaceContainerLowest = PastelBg,
    surfaceContainerLow = PastelSurface,
    surfaceContainer = PastelSurfaceElevated,
    surfaceContainerHigh = PastelSurfaceHigh,
    surfaceContainerHighest = PastelSurfaceHighest,
    outline = PastelOutline,
    outlineVariant = PastelOutlineSubtle
)

private val VaultShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun FreeGamesTheme(
    themeMode: AppThemeMode = AppThemeMode.DARK,
    content: @Composable () -> Unit
) {
    val colorScheme = when (themeMode) {
        AppThemeMode.LIGHT -> LightVaultColorScheme
        AppThemeMode.NEON_PASTEL -> NeonPastelColorScheme
        AppThemeMode.DARK -> DarkVaultColorScheme
    }

    CompositionLocalProvider(LocalAppThemeMode provides themeMode) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AppTypography,
            shapes = VaultShapes,
            content = content
        )
    }
}
