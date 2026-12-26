package com.huanchengfly.tieba.post.core.designsystem.component

import android.provider.Settings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext

/**
 * Global composition-local flag for M3 Expressive motion reduction, backed by
 * `UISettings.reduceMotion` at the app root.
 */
val LocalM3EReduceMotion = compositionLocalOf { false }

/**
 * Returns true when either app-level reduce motion or the system animator duration scale
 * (accessibility "remove animations") disables expressive motion.
 */
@Composable
fun rememberM3EReduceMotion(): Boolean {
    val appReduceMotion = LocalM3EReduceMotion.current
    val context = LocalContext.current
    val systemReduced = remember(context) {
        runCatching {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f,
            ) == 0f
        }.getOrDefault(false)
    }
    return appReduceMotion || systemReduced
}
