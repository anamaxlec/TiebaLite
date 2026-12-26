package com.huanchengfly.tieba.post.core.designsystem.theme.colorscheme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import com.huanchengfly.tieba.post.core.designsystem.theme.ColorSchemeDayNight
import com.huanchengfly.tieba.post.core.designsystem.theme.TiebaBlue

/**
 * Sea-salt Indigo × Warm Amber — flagship M3E complementary clash.
 * Primary: deep sea-salt indigo (#2B5B9B) · Secondary: mist blue (#4F6B8A) · Tertiary: warm amber (#8A5300)
 */
val BlueColorScheme: ColorSchemeDayNight = ColorSchemeDayNight(
    lightColor = lightColorScheme(
        primary = Color(0xFF2B5B9B),
        onPrimary = Color(0xFFFFFFFF),
        primaryContainer = Color(0xFFD6E4FF),
        onPrimaryContainer = Color(0xFF0E3470),
        inversePrimary = Color(0xFFA9C9FF),
        secondary = Color(0xFF4F6B8A),
        onSecondary = Color(0xFFFFFFFF),
        secondaryContainer = Color(0xFFD3E4F7),
        onSecondaryContainer = Color(0xFF10324E),
        tertiary = Color(0xFF8A5300),
        onTertiary = Color(0xFFFFFFFF),
        tertiaryContainer = Color(0xFFFFDDA8),
        onTertiaryContainer = Color(0xFF4F2E00),
        background = Color(0xFFF8F9FF),
        onBackground = Color(0xFF191C22),
        surface = Color(0xFFF8F9FF),
        onSurface = Color(0xFF191C22),
        surfaceVariant = Color(0xFFDFE2EC),
        onSurfaceVariant = Color(0xFF43474E),
        inverseSurface = Color(0xFF2E3137),
        inverseOnSurface = Color(0xFFF0F0F7),
        outline = Color(0xFF73777F),
        outlineVariant = Color(0xFFC3C6CF),
        surfaceBright = Color(0xFFF8F9FF),
        surfaceContainer = Color(0xFFECEDF4),
        surfaceContainerHigh = Color(0xFFE6E8F0),
        surfaceContainerHighest = Color(0xFFE0E2EA),
        surfaceContainerLow = Color(0xFFF2F3FA),
        surfaceContainerLowest = Color(0xFFFFFFFF),
        surfaceDim = Color(0xFFD9DBE3)
    ),
    darkColor = darkColorScheme(
        primary = Color(0xFFA9C9FF),
        onPrimary = Color(0xFF003064),
        primaryContainer = Color(0xFF0D4387),
        onPrimaryContainer = Color(0xFFD6E4FF),
        inversePrimary = Color(0xFF2B5B9B),
        secondary = Color(0xFFB4CCED),
        onSecondary = Color(0xFF1E344F),
        secondaryContainer = Color(0xFF364D6A),
        onSecondaryContainer = Color(0xFFD3E4F7),
        tertiary = Color(0xFFFFBA4D),
        onTertiary = Color(0xFF432700),
        tertiaryContainer = Color(0xFF6B4000),
        onTertiaryContainer = Color(0xFFFFDDA8),
        background = Color(0xFF101318),
        onBackground = Color(0xFFE1E2E8),
        surface = Color(0xFF101318),
        onSurface = Color(0xFFE1E2E8),
        surfaceVariant = Color(0xFF32353D),
        onSurfaceVariant = Color(0xFFC3C6CF),
        inverseSurface = Color(0xFFE1E2E8),
        inverseOnSurface = Color(0xFF2E3137),
        outline = Color(0xFF8D919B),
        outlineVariant = Color(0xFF43474E),
        scrim = Color(0xFF000000),
        surfaceBright = Color(0xFF363941),
        surfaceContainer = Color(0xFF1D2026),
        surfaceContainerHigh = Color(0xFF272A31),
        surfaceContainerHighest = Color(0xFF32353D),
        surfaceContainerLow = Color(0xFF16191E),
        surfaceContainerLowest = Color(0xFF0B0D12),
        surfaceDim = Color(0xFF101318)
    )
)