package com.huanchengfly.tieba.post.core.designsystem.theme.colorscheme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import com.huanchengfly.tieba.post.core.designsystem.theme.ColorSchemeDayNight
import com.huanchengfly.tieba.post.core.designsystem.theme.SunsetOrange

/**
 * Primary:   0xFFFD742D [SunsetOrange]
 * Secondary: 0xFFF29421
 * Tertiary:  0xFF9E9245
 * Neutral:   0xFFFE925D
 * */
val OrangeColorScheme: ColorSchemeDayNight by lazy {
    ColorSchemeDayNight(
        lightColor = lightColorScheme(
            primary = Color(0xFF9A481E),
            onPrimary = Color(0xFFFFFFFF),
            primaryContainer = Color(0xFFFFD8BE),
            onPrimaryContainer = Color(0xFF5E290C),
            inversePrimary = Color(0xFFFFB695),
            secondary = Color(0xFF775612),
            onSecondary = Color(0xFFFFFFFF),
            secondaryContainer = Color(0xFFFFE7BA),
            onSecondaryContainer = Color(0xFF432C00),
            tertiary = Color(0xFF1D6B7A),
            onTertiary = Color(0xFFFFFFFF),
            tertiaryContainer = Color(0xFFBDEAF2),
            onTertiaryContainer = Color(0xFF073F4A),
            background = Color(0xFFFFF8F6),
            onBackground = Color(0xFF221A16),
            surface = Color(0xFFFFF8F6),
            onSurface = Color(0xFF221A16),
            surfaceVariant = Color(0xFFF1DFD8),
            onSurfaceVariant = Color(0xFF53443D),
            inverseSurface = Color(0xFF382E2A),
            inverseOnSurface = Color(0xFFFFEDE6),
            outline = Color(0xFF85736C),
            outlineVariant = Color(0xFFD8C2BA),
            surfaceBright = Color(0xFFFFF8F6),
            surfaceContainer = Color(0xFFFCEAE3),
            surfaceContainerHigh = Color(0xFFF6E5DE),
            surfaceContainerHighest = Color(0xFFF1DFD8),
            surfaceContainerLow = Color(0xFFFFF1EC),
            surfaceContainerLowest = Color.White,
            surfaceDim = Color(0xFFE8D6D0)
        ),
        darkColor = darkColorScheme(
            primary = Color(0xFFFFB695),
            onPrimary = Color(0xFF5A2506),
            primaryContainer = Color(0xFF7B3614),
            onPrimaryContainer = Color(0xFFFFD8BE),
            inversePrimary = Color(0xFF9A481E),
            secondary = Color(0xFFEBC473),
            onSecondary = Color(0xFF3E2900),
            secondaryContainer = Color(0xFF573D05),
            onSecondaryContainer = Color(0xFFFFE7BA),
            tertiary = Color(0xFF8CD4E1),
            onTertiary = Color(0xFF003C46),
            tertiaryContainer = Color(0xFF1B535E),
            onTertiaryContainer = Color(0xFFBDEAF2),
            background = Color(0xFF1A120E),
            onBackground = Color(0xFFF1DFD8),
            surface = Color(0xFF1A120E),
            onSurface = Color(0xFFF1DFD8),
            surfaceVariant = Color(0xFF3D332E),
            onSurfaceVariant = Color(0xFFD8C2BA),
            inverseSurface = Color(0xFFF1DFD8),
            inverseOnSurface = Color(0xFF382E2A),
            outline = Color(0xFFA08D85),
            outlineVariant = Color(0xFF53443D),
            scrim = Color.Black,
            surfaceBright = Color(0xFF423732),
            surfaceContainer = Color(0xFF271E1A),
            surfaceContainerHigh = Color(0xFF322824),
            surfaceContainerHighest = Color(0xFF3D332E),
            surfaceContainerLow = Color(0xFF221A16),
            surfaceContainerLowest = Color(0xFF140C09),
            surfaceDim = Color(0xFF1A120E)
        )
    )
}