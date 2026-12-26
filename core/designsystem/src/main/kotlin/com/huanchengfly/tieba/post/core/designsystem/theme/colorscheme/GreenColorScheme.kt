package com.huanchengfly.tieba.post.core.designsystem.theme.colorscheme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import com.huanchengfly.tieba.post.core.designsystem.theme.ColorSchemeDayNight
import com.huanchengfly.tieba.post.core.designsystem.theme.JadeGreen

/**
 * Green Grape Sage × Peach Terracotta — fresh botanical green against warm clay coral.
 * Primary: grape sage (#466B4F) · Secondary: sage mist (#556B5C) · Tertiary: peach terracotta (#9C4A2F)
 */
val GreenColorScheme: ColorSchemeDayNight by lazy {
    ColorSchemeDayNight(
        lightColor = lightColorScheme(
            primary = Color(0xFF466B4F),
            onPrimary = Color(0xFFFFFFFF),
            primaryContainer = Color(0xFFC8ECD0),
            onPrimaryContainer = Color(0xFF133823),
            inversePrimary = Color(0xFFADD4B5),
            secondary = Color(0xFF556B5C),
            onSecondary = Color(0xFFFFFFFF),
            secondaryContainer = Color(0xFFD6EAD8),
            onSecondaryContainer = Color(0xFF223B2B),
            tertiary = Color(0xFF9C4A2F),
            onTertiary = Color(0xFFFFFFFF),
            tertiaryContainer = Color(0xFFFFD8C8),
            onTertiaryContainer = Color(0xFF5E2410),
            background = Color(0xFFF6FBF5),
            onBackground = Color(0xFF171D18),
            surface = Color(0xFFF6FBF5),
            onSurface = Color(0xFF171D18),
            surfaceVariant = Color(0xFFDDE5DD),
            onSurfaceVariant = Color(0xFF414942),
            inverseSurface = Color(0xFF2B322D),
            inverseOnSurface = Color(0xFFECF2EC),
            outline = Color(0xFF717971),
            outlineVariant = Color(0xFFC1C9C1),
            surfaceBright = Color(0xFFF6FBF5),
            surfaceContainer = Color(0xFFEAEFEA),
            surfaceContainerHigh = Color(0xFFE4EAE4),
            surfaceContainerHighest = Color(0xFFDEE4DE),
            surfaceContainerLow = Color(0xFFF0F5EF),
            surfaceContainerLowest = Color(0xFFFFFFFF),
            surfaceDim = Color(0xFFD6DCD6)
        ),
        darkColor = darkColorScheme(
            primary = Color(0xFFADD4B5),
            onPrimary = Color(0xFF173A23),
            primaryContainer = Color(0xFF2E5238),
            onPrimaryContainer = Color(0xFFC8ECD0),
            inversePrimary = Color(0xFF466B4F),
            secondary = Color(0xFFBBD2BF),
            onSecondary = Color(0xFF223A28),
            secondaryContainer = Color(0xFF3D5443),
            onSecondaryContainer = Color(0xFFD6EAD8),
            tertiary = Color(0xFFFFB59B),
            onTertiary = Color(0xFF5A200B),
            tertiaryContainer = Color(0xFF7B351F),
            onTertiaryContainer = Color(0xFFFFD8C8),
            background = Color(0xFF0F1511),
            onBackground = Color(0xFFDDE4DD),
            surface = Color(0xFF0F1511),
            onSurface = Color(0xFFDDE4DD),
            surfaceVariant = Color(0xFF303632),
            onSurfaceVariant = Color(0xFFC1C9C1),
            inverseSurface = Color(0xFFDDE4DD),
            inverseOnSurface = Color(0xFF2B322D),
            outline = Color(0xFF8B938C),
            outlineVariant = Color(0xFF414942),
            scrim = Color(0xFF000000),
            surfaceBright = Color(0xFF353B36),
            surfaceContainer = Color(0xFF1B211D),
            surfaceContainerHigh = Color(0xFF252B26),
            surfaceContainerHighest = Color(0xFF303632),
            surfaceContainerLow = Color(0xFF171D19),
            surfaceContainerLowest = Color(0xFF0A100C),
            surfaceDim = Color(0xFF0F1511)
        )
    )
}
