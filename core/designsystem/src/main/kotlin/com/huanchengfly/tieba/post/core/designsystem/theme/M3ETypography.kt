package com.huanchengfly.tieba.post.core.designsystem.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.LineHeightStyle

private val M3EPlatformTextStyle = PlatformTextStyle(includeFontPadding = false)

private val M3ELineHeightStyle = LineHeightStyle(
    alignment = LineHeightStyle.Alignment.Center,
    trim = LineHeightStyle.Trim.Both,
)

private fun TextStyle.withM3ECjkOpticalCenter(): TextStyle = copy(
    platformStyle = M3EPlatformTextStyle,
    lineHeightStyle = M3ELineHeightStyle,
)

/**
 * Global Material 3 Expressive typography tuning for TiebaLite.
 *
 * Disables Android's legacy `includeFontPadding` and applies `LineHeightStyle(Center, Trim.Both)`
 * across every style so CJK glyphs sit optically centered inside pills, forum rows, badges, and tabs
 * on Samsung One UI / AOSP system fonts without altering line-to-line spacing inside paragraphs.
 */
val M3ETypography: Typography = Typography().let { base ->
    base.copy(
        displayLarge = base.displayLarge.withM3ECjkOpticalCenter(),
        displayMedium = base.displayMedium.withM3ECjkOpticalCenter(),
        displaySmall = base.displaySmall.withM3ECjkOpticalCenter(),
        headlineLarge = base.headlineLarge.withM3ECjkOpticalCenter(),
        headlineMedium = base.headlineMedium.withM3ECjkOpticalCenter(),
        headlineSmall = base.headlineSmall.withM3ECjkOpticalCenter(),
        titleLarge = base.titleLarge.withM3ECjkOpticalCenter(),
        titleMedium = base.titleMedium.withM3ECjkOpticalCenter(),
        titleSmall = base.titleSmall.withM3ECjkOpticalCenter(),
        bodyLarge = base.bodyLarge.withM3ECjkOpticalCenter(),
        bodyMedium = base.bodyMedium.withM3ECjkOpticalCenter(),
        bodySmall = base.bodySmall.withM3ECjkOpticalCenter(),
        labelLarge = base.labelLarge.withM3ECjkOpticalCenter(),
        labelMedium = base.labelMedium.withM3ECjkOpticalCenter(),
        labelSmall = base.labelSmall.withM3ECjkOpticalCenter(),
    )
}
