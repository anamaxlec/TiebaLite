package com.huanchengfly.tieba.post.core.designsystem.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color
import com.huanchengfly.tieba.post.core.designsystem.util.isTranslucent

data class ColorSchemeDayNight(
    val lightColor: ColorScheme,
    val darkColor: ColorScheme,
) {
    fun getColorScheme(isDark: Boolean, isAmoled: Boolean): ColorScheme = when {

        // Create dark AMOLED background while keeping distinct M3E surface container tiers
        isDark && isAmoled && !darkColor.isTranslucent -> darkColor.copy(
            background = Color.Black,
            onBackground = Color.White,
            surface = Color.Black,
            onSurface = Color.White,
            surfaceContainerLowest = Color.Black,
            surfaceContainerLow = Color(0xFF0E1014),
            surfaceContainer = Color(0xFF16181E),
            surfaceContainerHigh = Color(0xFF1F222A),
            surfaceContainerHighest = Color(0xFF292D37),
            outlineVariant = Color(0xFF3A3E4A),
        )

        isDark -> darkColor

        else -> lightColor
    }
}