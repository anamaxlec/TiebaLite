package com.huanchengfly.tieba.post.core.designsystem.theme.colorscheme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import com.huanchengfly.tieba.post.core.designsystem.theme.ColorSchemeDayNight
import com.huanchengfly.tieba.post.core.designsystem.theme.MerlotPink

/**
 * [MerlotPink] Dark Light theme color scheme
 *
 * Primary:   0xFFE986A7
 * Secondary: 0xFFE99686
 * Tertiary:  0xFFCF265E
 * Neutral:   0xFFEFA9C0
 * */
val PinkColorScheme: ColorSchemeDayNight by lazy {
    ColorSchemeDayNight(
        lightColor = lightColorScheme(
            primary = Color(0xFFA13B67),
            onPrimary = Color(0xFFFFFFFF),
            primaryContainer = Color(0xFFFFD9E7),
            onPrimaryContainer = Color(0xFF5E0E33),
            inversePrimary = Color(0xFFFFB1CF),
            secondary = Color(0xFF78555E),
            onSecondary = Color(0xFFFFFFFF),
            secondaryContainer = Color(0xFFF5DCE2),
            onSecondaryContainer = Color(0xFF462A32),
            tertiary = Color(0xFF1A6C66),
            onTertiary = Color(0xFFFFFFFF),
            tertiaryContainer = Color(0xFFB8F0E8),
            onTertiaryContainer = Color(0xFF003D39),
            background = Color(0xFFFFF8F8),
            onBackground = Color(0xFF22191C),
            surface = Color(0xFFFFF8F8),
            onSurface = Color(0xFF22191C),
            surfaceVariant = Color(0xFFEFDFE2),
            onSurfaceVariant = Color(0xFF514347),
            inverseSurface = Color(0xFF372E30),
            inverseOnSurface = Color(0xFFFDEDF0),
            outline = Color(0xFF837377),
            outlineVariant = Color(0xFFD5C2C6),
            surfaceBright = Color(0xFFFFF8F8),
            surfaceContainer = Color(0xFFFAEAED),
            surfaceContainerHigh = Color(0xFFF4E4E7),
            surfaceContainerHighest = Color(0xFFEFDFE2),
            surfaceContainerLow = Color(0xFFFFF0F3),
            surfaceContainerLowest = Color.White,
            surfaceDim = Color(0xFFE6D6D9)
        ),
        darkColor = darkColorScheme(
            primary = Color(0xFFFFB1CF),
            onPrimary = Color(0xFF61102F),
            primaryContainer = Color(0xFF82244A),
            onPrimaryContainer = Color(0xFFFFD9E7),
            inversePrimary = Color(0xFFA13B67),
            secondary = Color(0xFFE6BCC5),
            onSecondary = Color(0xFF432A31),
            secondaryContainer = Color(0xFF5C3E47),
            onSecondaryContainer = Color(0xFFF5DCE2),
            tertiary = Color(0xFF8CD6CD),
            onTertiary = Color(0xFF003D39),
            tertiaryContainer = Color(0xFF0F524D),
            onTertiaryContainer = Color(0xFFB8F0E8),
            background = Color(0xFF191114),
            onBackground = Color(0xFFEFDFE2),
            surface = Color(0xFF191114),
            onSurface = Color(0xFFEFDFE2),
            surfaceVariant = Color(0xFF3C3235),
            onSurfaceVariant = Color(0xFFD5C2C6),
            inverseSurface = Color(0xFFEFDFE2),
            inverseOnSurface = Color(0xFF372E30),
            outline = Color(0xFF9E8C90),
            outlineVariant = Color(0xFF514347),
            scrim = Color.Black,
            surfaceBright = Color(0xFF403739),
            surfaceContainer = Color(0xFF261D20),
            surfaceContainerHigh = Color(0xFF31282A),
            surfaceContainerHighest = Color(0xFF3C3235),
            surfaceContainerLow = Color(0xFF22191C),
            surfaceContainerLowest = Color(0xFF130C0E),
            surfaceDim = Color(0xFF191114)
        )
    )
}
