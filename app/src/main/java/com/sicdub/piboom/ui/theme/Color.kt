package com.sicdub.piboom.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import com.sicdub.piboom.model.ThemeColorPreset

// Ocean Blue (clean Chrome/Material 3 baseline)
val OceanLightScheme = lightColorScheme(
    primary = Color(0xFF1A56DB),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFDBEAFE),
    onPrimaryContainer = Color(0xFF0F2C6B),
    secondary = Color(0xFF4B5563),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFE5E7EB),
    onSecondaryContainer = Color(0xFF1F2937),
    tertiary = Color(0xFF0F766E),
    onTertiary = Color(0xFFFFFFFF),
    background = Color(0xFFFFFFFF),
    onBackground = Color(0xFF111827),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF111827),
    surfaceVariant = Color(0xFFF3F4F6),
    onSurfaceVariant = Color(0xFF4B5563),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF9FAFB),
    surfaceContainer = Color(0xFFF3F4F6),
    surfaceContainerHigh = Color(0xFFEAECEF),
    surfaceContainerHighest = Color(0xFFE1E4E8),
    outline = Color(0xFF9CA3AF),
    outlineVariant = Color(0xFFE5E7EB),
    error = Color(0xFFDC2626),
    onError = Color(0xFFFFFFFF)
)

val OceanDarkScheme = darkColorScheme(
    primary = Color(0xFF93C5FD),
    onPrimary = Color(0xFF0A2458),
    primaryContainer = Color(0xFF1E3A8A),
    onPrimaryContainer = Color(0xFFDBEAFE),
    secondary = Color(0xFF9CA3AF),
    onSecondary = Color(0xFF1F2937),
    secondaryContainer = Color(0xFF2B313B),
    onSecondaryContainer = Color(0xFFE5E7EB),
    tertiary = Color(0xFF5EEAD4),
    onTertiary = Color(0xFF08332E),
    background = Color(0xFF111318),
    onBackground = Color(0xFFE5E7EB),
    surface = Color(0xFF111318),
    onSurface = Color(0xFFE5E7EB),
    surfaceVariant = Color(0xFF1C2027),
    onSurfaceVariant = Color(0xFFB4BCC8),
    surfaceContainerLowest = Color(0xFF0C0E12),
    surfaceContainerLow = Color(0xFF171A21),
    surfaceContainer = Color(0xFF1C2028),
    surfaceContainerHigh = Color(0xFF242933),
    surfaceContainerHighest = Color(0xFF2D3340),
    outline = Color(0xFF6B7280),
    outlineVariant = Color(0xFF2F3542),
    error = Color(0xFFF87171),
    onError = Color(0xFF450A0A)
)

// Forest Green
val ForestLightScheme = OceanLightScheme.copy(
    primary = Color(0xFF1B6B4F),
    primaryContainer = Color(0xFFD1F2E4),
    onPrimaryContainer = Color(0xFF0A3324),
    tertiary = Color(0xFFB45309)
)

val ForestDarkScheme = OceanDarkScheme.copy(
    primary = Color(0xFF6EE7B7),
    onPrimary = Color(0xFF063323),
    primaryContainer = Color(0xFF124734),
    onPrimaryContainer = Color(0xFFD1F2E4),
    tertiary = Color(0xFFFBBF24)
)

// Warm Amber
val AmberLightScheme = OceanLightScheme.copy(
    primary = Color(0xFFB45309),
    primaryContainer = Color(0xFFFEF3C7),
    onPrimaryContainer = Color(0xFF451A03),
    tertiary = Color(0xFF1B6B4F)
)

val AmberDarkScheme = OceanDarkScheme.copy(
    primary = Color(0xFFFCD34D),
    onPrimary = Color(0xFF422006),
    primaryContainer = Color(0xFF78350F),
    onPrimaryContainer = Color(0xFFFEF3C7),
    tertiary = Color(0xFF6EE7B7)
)

// Berry Plum
val BerryLightScheme = OceanLightScheme.copy(
    primary = Color(0xFF8B2E6B),
    primaryContainer = Color(0xFFFCE7F3),
    onPrimaryContainer = Color(0xFF4A1036),
    tertiary = Color(0xFF2563EB)
)

val BerryDarkScheme = OceanDarkScheme.copy(
    primary = Color(0xFFF9A8D4),
    onPrimary = Color(0xFF4A1036),
    primaryContainer = Color(0xFF6B1E51),
    onPrimaryContainer = Color(0xFFFCE7F3),
    tertiary = Color(0xFF93C5FD)
)

// Teal Slate
val TealLightScheme = OceanLightScheme.copy(
    primary = Color(0xFF0F766E),
    primaryContainer = Color(0xFFCCFBF1),
    onPrimaryContainer = Color(0xFF0A3834),
    tertiary = Color(0xFF1D4ED8)
)

val TealDarkScheme = OceanDarkScheme.copy(
    primary = Color(0xFF5EEAD4),
    onPrimary = Color(0xFF07332F),
    primaryContainer = Color(0xFF115E59),
    onPrimaryContainer = Color(0xFFCCFBF1),
    tertiary = Color(0xFF93C5FD)
)

fun staticColorSchemeFor(preset: ThemeColorPreset, darkTheme: Boolean): ColorScheme = when (preset) {
    ThemeColorPreset.DYNAMIC,
    ThemeColorPreset.OCEAN_BLUE -> if (darkTheme) OceanDarkScheme else OceanLightScheme
    ThemeColorPreset.FOREST_GREEN -> if (darkTheme) ForestDarkScheme else ForestLightScheme
    ThemeColorPreset.WARM_AMBER -> if (darkTheme) AmberDarkScheme else AmberLightScheme
    ThemeColorPreset.BERRY_PLUM -> if (darkTheme) BerryDarkScheme else BerryLightScheme
    ThemeColorPreset.TEAL_SLATE -> if (darkTheme) TealDarkScheme else TealLightScheme
}

fun presetSwatchColor(preset: ThemeColorPreset): Color = when (preset) {
    ThemeColorPreset.DYNAMIC -> Color(0xFF3B82F6)
    ThemeColorPreset.OCEAN_BLUE -> Color(0xFF1A56DB)
    ThemeColorPreset.FOREST_GREEN -> Color(0xFF1B6B4F)
    ThemeColorPreset.WARM_AMBER -> Color(0xFFB45309)
    ThemeColorPreset.BERRY_PLUM -> Color(0xFF8B2E6B)
    ThemeColorPreset.TEAL_SLATE -> Color(0xFF0F766E)
}

fun presetDisplayName(preset: ThemeColorPreset): String = when (preset) {
    ThemeColorPreset.DYNAMIC -> "System / Material You"
    ThemeColorPreset.OCEAN_BLUE -> "Ozeanblau"
    ThemeColorPreset.FOREST_GREEN -> "Waldgrün"
    ThemeColorPreset.WARM_AMBER -> "Bernstein"
    ThemeColorPreset.BERRY_PLUM -> "Beere"
    ThemeColorPreset.TEAL_SLATE -> "Petrol"
}
