package com.example.ui.theme

import androidx.compose.ui.graphics.Color
import com.example.model.AppThemeMode
import com.example.model.StoreType

// Dark: Obsidian & Electric Vault
val ObsidianBg = Color(0xFF0B0D12)
val VaultSurface = Color(0xFF131720)
val VaultSurfaceElevated = Color(0xFF1B212E)
val VaultSurfaceHigh = Color(0xFF242C3D)
val VaultSurfaceHighest = Color(0xFF2D374C)
val VaultOutline = Color(0xFF2A3447)
val VaultOutlineSubtle = Color(0xFF1F2736)

val MintPrimary = Color(0xFF00E5A0)
val MintContainer = Color(0xFF0B2E26)
val OnMint = Color(0xFF031F16)

val AzureSecondary = Color(0xFF3B9EFF)
val AzureContainer = Color(0xFF0F2640)
val OnAzure = Color(0xFF041A30)

val AmberTertiary = Color(0xFFFFB830)
val AmberContainer = Color(0xFF33250A)
val CoralError = Color(0xFFFF5C6C)
val CoralContainer = Color(0xFF38141A)

val TextPrimary = Color(0xFFF1F5FA)
val TextSecondary = Color(0xFF9AA8BE)

// Light: Crisp Porcelain Vault
val LightBg = Color(0xFFF3F6FB)
val LightSurface = Color(0xFFFFFFFF)
val LightSurfaceElevated = Color(0xFFEDF2F8)
val LightSurfaceHigh = Color(0xFFE3EAF3)
val LightSurfaceHighest = Color(0xFFD7E1EE)
val LightOutline = Color(0xFFCBD5E1)
val LightOutlineSubtle = Color(0xFFE2E8F0)

val LightMintPrimary = Color(0xFF009E6E)
val LightMintContainer = Color(0xFFD6F7EA)
val LightOnMint = Color(0xFFFFFFFF)

val LightAzureSecondary = Color(0xFF1A73E8)
val LightAzureContainer = Color(0xFFDCEBFF)
val LightOnAzure = Color(0xFFFFFFFF)

val LightAmberTertiary = Color(0xFFD97706)
val LightAmberContainer = Color(0xFFFEF3C7)
val LightCoralError = Color(0xFFDC2626)
val LightCoralContainer = Color(0xFFFEE2E2)

val LightTextPrimary = Color(0xFF0F172A)
val LightTextSecondary = Color(0xFF475569)

// Neon Pastel (Neon Night): Midnight Violet + Bubblegum Pink + Electric Lavender + Neon Aqua
val PastelBg = Color(0xFF27233D)            // Midnight Violet
val PastelSurface = Color(0xFF312B4C)       // Elevated Midnight Violet
val PastelSurfaceElevated = Color(0xFF3B3459)
val PastelSurfaceHigh = Color(0xFF453D67)
val PastelSurfaceHighest = Color(0xFF514876)
val PastelOutline = Color(0xFF605390)
val PastelOutlineSubtle = Color(0xFF473E6B)

val PastelPrimary = Color(0xFFFF9EEA)       // Bubblegum Pink
val PastelPrimaryContainer = Color(0xFF4E2D55)
val PastelOnPrimary = Color(0xFF27233D)

val PastelSecondary = Color(0xFFC9A0FF)     // Electric Lavender
val PastelSecondaryContainer = Color(0xFF433262)
val PastelOnSecondary = Color(0xFF27233D)

val PastelTertiary = Color(0xFFA5F3FF)      // Neon Aqua
val PastelTertiaryContainer = Color(0xFF214658)
val PastelMintGlow = Color(0xFFB5FFB8)      // Mint Glow
val PastelLemonPop = Color(0xFFFFF29B)      // Lemon Pop
val PastelPeachNeon = Color(0xFFFFBFA3)     // Peach Neon
val PastelError = Color(0xFFFFBFA3)         // Peach Neon (soft urgent accent)
val PastelErrorContainer = Color(0xFF523537)

val PastelTextPrimary = Color(0xFFF8F4FF)   // Soft White
val PastelTextSecondary = Color(0xFFE8DFFF) // Pastel Lilac

fun StoreType.badgeColor(mode: AppThemeMode = AppThemeMode.DARK): Color = when (mode) {
    AppThemeMode.LIGHT -> when (this) {
        StoreType.EPIC -> Color(0xFF1E293B)
        StoreType.STEAM -> Color(0xFF0E6BA8)
        StoreType.GOG -> Color(0xFF7E22CE)
        StoreType.ITCHIO -> Color(0xFFD93848)
        StoreType.HUMBLE -> Color(0xFFC81E37)
        StoreType.INDIEGALA -> Color(0xFFD6294F)
        StoreType.PRIME -> Color(0xFF0284C7)
        StoreType.OTHER -> Color(0xFFB45309)
    }
    AppThemeMode.NEON_PASTEL -> when (this) {
        StoreType.EPIC -> Color(0xFFF8F4FF)       // Soft White
        StoreType.STEAM -> Color(0xFFA5F3FF)      // Neon Aqua
        StoreType.GOG -> Color(0xFFC9A0FF)        // Electric Lavender
        StoreType.ITCHIO -> Color(0xFFFF9EEA)     // Bubblegum Pink
        StoreType.HUMBLE -> Color(0xFFFFBFA3)     // Peach Neon
        StoreType.INDIEGALA -> Color(0xFFFF9EEA)  // Bubblegum Pink
        StoreType.PRIME -> Color(0xFFB5FFB8)      // Mint Glow
        StoreType.OTHER -> Color(0xFFFFF29B)      // Lemon Pop
    }
    AppThemeMode.DARK -> when (this) {
        StoreType.EPIC -> Color(0xFFE8ECF4)
        StoreType.STEAM -> Color(0xFF66C0F4)
        StoreType.GOG -> Color(0xFFC084FC)
        StoreType.ITCHIO -> Color(0xFFFA5C5C)
        StoreType.HUMBLE -> Color(0xFFE84545)
        StoreType.INDIEGALA -> Color(0xFFFF6B7A)
        StoreType.PRIME -> Color(0xFF22D3EE)
        StoreType.OTHER -> Color(0xFFFFB830)
    }
}

fun StoreType.badgeContainerColor(mode: AppThemeMode = AppThemeMode.DARK): Color = when (mode) {
    AppThemeMode.DARK -> when (this) {
        StoreType.EPIC -> Color(0xFF232936)
        StoreType.STEAM -> Color(0xFF12283A)
        StoreType.GOG -> Color(0xFF2A1840)
        StoreType.ITCHIO -> Color(0xFF38171A)
        StoreType.HUMBLE -> Color(0xFF351418)
        StoreType.INDIEGALA -> Color(0xFF3B151D)
        StoreType.PRIME -> Color(0xFF0B2B36)
        StoreType.OTHER -> Color(0xFF33250A)
    }
    AppThemeMode.LIGHT -> when (this) {
        StoreType.EPIC -> Color(0xFFE8EDF5)
        StoreType.STEAM -> Color(0xFFDCF0FC)
        StoreType.GOG -> Color(0xFFF3E8FF)
        StoreType.ITCHIO -> Color(0xFFFFE4E6)
        StoreType.HUMBLE -> Color(0xFFFEE2E2)
        StoreType.INDIEGALA -> Color(0xFFFFE4EC)
        StoreType.PRIME -> Color(0xFFE0F2FE)
        StoreType.OTHER -> Color(0xFFFEF3C7)
    }
    AppThemeMode.NEON_PASTEL -> when (this) {
        StoreType.EPIC -> Color(0xFF3D355C)
        StoreType.STEAM -> Color(0xFF204558)
        StoreType.GOG -> Color(0xFF3F2E60)
        StoreType.ITCHIO -> Color(0xFF512D56)
        StoreType.HUMBLE -> Color(0xFF523539)
        StoreType.INDIEGALA -> Color(0xFF4F2C52)
        StoreType.PRIME -> Color(0xFF26473D)
        StoreType.OTHER -> Color(0xFF4B432B)
    }
}
