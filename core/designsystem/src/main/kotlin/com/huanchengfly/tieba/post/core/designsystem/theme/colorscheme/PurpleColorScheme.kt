package com.huanchengfly.tieba.post.core.designsystem.theme.colorscheme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import com.huanchengfly.tieba.post.core.designsystem.theme.BlueViolet
import com.huanchengfly.tieba.post.core.designsystem.theme.ColorSchemeDayNight

/**
 * Iris Dusk Violet × Soft Coral Pink — twilight iris purple paired with warm coral.
 * Primary: iris violet (#5E4A8A) · Secondary: dusk mauve-slate (#5E5578) · Tertiary: coral rose (#9E4156)
 */
val PurpleColorScheme: ColorSchemeDayNight by lazy {
    ColorSchemeDayNight(
        lightColor = lightColorScheme(
            primary = Color(0xFF5E4A8A),
            onPrimary = Color(0xFFFFFFFF),
            primaryContainer = Color(0xFFE8DEFF),
            onPrimaryContainer = Color(0xFF3E296B),
            inversePrimary = Color(0xFFCEBEFF),
            secondary = Color(0xFF5E5578),
            onSecondary = Color(0xFFFFFFFF),
            secondaryContainer = Color(0xFFE4DFF5),
            onSecondaryContainer = Color(0xFF322B4B),
            tertiary = Color(0xFF9E4156),
            onTertiary = Color(0xFFFFFFFF),
            tertiaryContainer = Color(0xFFFFD9E0),
            onTertiaryContainer = Color(0xFF5C1228),
            background = Color(0xFFFDF7FF),
            onBackground = Color(0xFF1D1A22),
            surface = Color(0xFFFDF7FF),
            onSurface = Color(0xFF1D1A22),
            surfaceVariant = Color(0xFFE6E0EC),
            onSurfaceVariant = Color(0xFF48454E),
            inverseSurface = Color(0xFF322F38),
            inverseOnSurface = Color(0xFFF5EEF8),
            outline = Color(0xFF79757F),
            outlineVariant = Color(0xFFCAC4CF),
            surfaceBright = Color(0xFFFDF7FF),
            surfaceContainer = Color(0xFFF2ECF6),
            surfaceContainerHigh = Color(0xFFECE6F0),
            surfaceContainerHighest = Color(0xFFE6E0EB),
            surfaceContainerLow = Color(0xFFF7F1FB),
            surfaceContainerLowest = Color(0xFFFFFFFF),
            surfaceDim = Color(0xFFDFD8E3)
        ),
        darkColor = darkColorScheme(
            primary = Color(0xFFCEBEFF),
            onPrimary = Color(0xFF35205E),
            primaryContainer = Color(0xFF4C3B77),
            onPrimaryContainer = Color(0xFFE8DEFF),
            inversePrimary = Color(0xFF5E4A8A),
            secondary = Color(0xFFC8C2E8),
            onSecondary = Color(0xFF302A49),
            secondaryContainer = Color(0xFF473F61),
            onSecondaryContainer = Color(0xFFE4DFF5),
            tertiary = Color(0xFFFFB1C4),
            onTertiary = Color(0xFF5E1129),
            tertiaryContainer = Color(0xFF7E2942),
            onTertiaryContainer = Color(0xFFFFD9E0),
            background = Color(0xFF15121A),
            onBackground = Color(0xFFE7E0EB),
            surface = Color(0xFF15121A),
            onSurface = Color(0xFFE7E0EB),
            surfaceVariant = Color(0xFF37333F),
            onSurfaceVariant = Color(0xFFCAC4CF),
            inverseSurface = Color(0xFFE7E0EB),
            inverseOnSurface = Color(0xFF322F38),
            outline = Color(0xFF938E99),
            outlineVariant = Color(0xFF48454E),
            scrim = Color(0xFF000000),
            surfaceBright = Color(0xFF3C3844),
            surfaceContainer = Color(0xFF221E29),
            surfaceContainerHigh = Color(0xFF2D2834),
            surfaceContainerHighest = Color(0xFF38333F),
            surfaceContainerLow = Color(0xFF1E1A24),
            surfaceContainerLowest = Color(0xFF0F0D13),
            surfaceDim = Color(0xFF15121A)
        )
    )
}
