package com.huanchengfly.tieba.post.core.designsystem.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import com.google.android.material.color.utilities.ColorUtils
import com.google.android.material.color.utilities.Contrast
import com.google.android.material.color.utilities.Hct
import com.google.android.material.color.utilities.MaterialDynamicColors
import com.google.android.material.color.utilities.Variant
import com.huanchengfly.tieba.post.core.designsystem.theme.colorscheme.BlueColorScheme
import com.huanchengfly.tieba.post.core.designsystem.theme.colorscheme.GreenColorScheme
import com.huanchengfly.tieba.post.core.designsystem.theme.colorscheme.OrangeColorScheme
import com.huanchengfly.tieba.post.core.designsystem.theme.colorscheme.PinkColorScheme
import com.huanchengfly.tieba.post.core.designsystem.theme.colorscheme.PurpleColorScheme
import com.huanchengfly.tieba.post.core.designsystem.theme.colorscheme.generateColorSchemeFromSeed
import kotlin.math.min
import org.junit.Assert.assertTrue
import org.junit.Test

class ExpressiveSchemeContrastTest {

    private val builtinSchemes = listOf(
        "SeaSaltAmber" to BlueColorScheme,
        "SageTerracotta" to GreenColorScheme,
        "IrisCoral" to PurpleColorScheme,
        "SunsetTeal" to OrangeColorScheme,
        "MerlotJade" to PinkColorScheme,
    )

    @Test
    fun builtInPalettesMeetWcagAaForPrimarySecondaryTertiaryRoles() {
        for ((name, pair) in builtinSchemes) {
            for (isDark in listOf(false, true)) {
                val cs = pair.getColorScheme(isDark, isAmoled = isDark)
                assertPairAA("$name dark=$isDark primary/onPrimary", cs.onPrimary, cs.primary)
                assertPairAA("$name dark=$isDark primaryContainer/onPrimaryContainer", cs.onPrimaryContainer, cs.primaryContainer)
                assertPairAA("$name dark=$isDark secondary/onSecondary", cs.onSecondary, cs.secondary)
                assertPairAA("$name dark=$isDark secondaryContainer/onSecondaryContainer", cs.onSecondaryContainer, cs.secondaryContainer)
                assertPairAA("$name dark=$isDark tertiary/onTertiary", cs.onTertiary, cs.tertiary)
                assertPairAA("$name dark=$isDark tertiaryContainer/onTertiaryContainer", cs.onTertiaryContainer, cs.tertiaryContainer)
                assertPairAA("$name dark=$isDark onSurface/surface", cs.onSurface, cs.surface)
                assertPairAA("$name dark=$isDark onSurface/surfaceContainerHigh", cs.onSurface, cs.surfaceContainerHigh)
            }
        }
    }

    @Test
    fun flagshipPalettesSeparateTertiaryHueFromPrimaryByAtLeast55Degrees() {
        for ((name, pair) in builtinSchemes) {
            val lightHueDelta = hueDelta(Hct.fromInt(pair.lightColor.primary.toArgb()).hue, Hct.fromInt(pair.lightColor.tertiary.toArgb()).hue)
            assertTrue("$name light tertiary hue delta $lightHueDelta too small", lightHueDelta >= 55.0)
            // Also verify tertiaryContainer is visibly distinct in tone/hue from primaryContainer
            val p = Hct.fromInt(pair.lightColor.primaryContainer.toArgb())
            val t = Hct.fromInt(pair.lightColor.tertiaryContainer.toArgb())
            assertTrue("$name tertiaryContainer must not equal primaryContainer", p.hue.let { hueDelta(it, t.hue) } > 20.0)
        }
    }

    @Test
    fun dynamicExpressiveAndVibrantSchemesRotateTertiaryAwayFromPrimary() {
        val seeds = listOf(0xFF4477E0.toInt(), 0xFF1B6B51.toInt(), 0xFFB14B68.toInt(), 0xFF8E4D2F.toInt(), 0xFF6750A4.toInt())
        val dynColors = MaterialDynamicColors()
        for (seed in seeds) {
            for (variant in listOf(Variant.EXPRESSIVE, Variant.VIBRANT)) {
                for (isDark in listOf(false, true)) {
                    val scheme = DynamicSchemes.from(Hct.fromInt(seed), variant, isDark, 0.0)
                    val p = Hct.fromInt(dynColors.primary().getArgb(scheme))
                    val t = Hct.fromInt(dynColors.tertiary().getArgb(scheme))
                    val delta = hueDelta(p.hue, t.hue)
                    assertTrue("seed=$seed variant=$variant dark=$isDark tertiary delta=$delta < 60", delta >= 60.0)

                    val cs = generateColorSchemeFromSeed(seed, variant, isDark)
                    assertPairAA("dynamic tertiaryContainer/onTertiaryContainer ($variant)", cs.onTertiaryContainer, cs.tertiaryContainer)
                }
            }
        }
    }

    @Test
    fun amoledDarkSurfacesStayPureBlackWithHighContrastContent() {
        for ((name, pair) in builtinSchemes) {
            val amoled = pair.getColorScheme(isDark = true, isAmoled = true)
            assertTrue("$name AMOLED background pure black", amoled.background == Color.Black && amoled.surface == Color.Black)
            assertPairAA("$name AMOLED tertiaryContainer contrast", amoled.onTertiaryContainer, amoled.tertiaryContainer)
            assertPairAA("$name AMOLED secondaryContainer contrast", amoled.onSecondaryContainer, amoled.secondaryContainer)
        }
    }

    private fun assertPairAA(label: String, fg: Color, bg: Color) {
        val fgTone = Hct.fromInt(fg.toArgb()).tone
        val bgTone = Hct.fromInt(bg.toArgb()).tone
        val ratio = Contrast.ratioOfTones(fgTone, bgTone)
        assertTrue("$label contrast=$ratio < 4.5", ratio >= 4.5)
    }

    private fun hueDelta(a: Double, b: Double): Double {
        val d = kotlin.math.abs(a - b) % 360.0
        return min(d, 360.0 - d)
    }
}
