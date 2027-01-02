package com.huanchengfly.tieba.post.ui.splash

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.Drawable
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.core.data.model.settings.LauncherIcons

/**
 * Pure policy deciding how the M3E splash stage presents the user's currently active launcher
 * icon, plus the local-resource fallback for each [LauncherIcons] choice.
 *
 * Every icon mode — including the bundled default [LauncherIcons.NEW_ICON] — first tries to load
 * the real icon of the active launcher component through PackageManager (which also picks up
 * ROM/theme-store/launcher-pack overrides). The hand-drawn animated bubble badge is only a
 * fallback for when loading returns no icon at all.
 */
internal object SplashIconPolicy {

    enum class Mode {
        /** Real launcher icon loaded: render it inside the petal mat. */
        RESOLVED_ICON,

        /** Icon loading failed: keep the bespoke animated bubble-badge drawing as fallback. */
        ANIMATED_BUBBLE,
    }

    fun modeFor(resolvedIconLoaded: Boolean): Mode =
        if (resolvedIconLoaded) Mode.RESOLVED_ICON else Mode.ANIMATED_BUBBLE

    /**
     * Picks the genuinely active launcher component from the manifest's four icon entries.
     *
     * [enabledOverrides] maps each [LauncherIcons] to its PackageManager enabled state
     * (`true` enabled, `false` disabled, `null` = manifest default, which only [NEW_ICON] has
     * enabled). The configured choice wins when it is actually enabled; if it was disabled and
     * exactly one other entry is enabled (e.g. switched outside the in-app settings), that active
     * entry wins; otherwise fall back to the configured choice.
     */
    fun resolveActiveLauncherIcon(
        configured: LauncherIcons,
        enabledOverrides: Map<LauncherIcons, Boolean?>,
    ): LauncherIcons {
        val enabled = LauncherIcons.entries.filter { icon ->
            when (enabledOverrides[icon]) {
                true -> true
                false -> false
                null -> LauncherIcons.isEnabledByDefault(icon)
            }
        }
        return when {
            configured in enabled -> configured
            enabled.size == 1 -> enabled.single()
            else -> configured
        }
    }

    /** Local bundled drawable used when PackageManager cannot provide the active icon. */
    fun fallbackIconRes(icon: LauncherIcons): Int = when (icon) {
        LauncherIcons.NEW_ICON -> R.mipmap.ic_launcher_new_round
        LauncherIcons.NEW_ICON_THEMED -> R.mipmap.ic_launcher_new_themed_round
        LauncherIcons.NEW_ICON_INVERT -> R.mipmap.ic_launcher_new_invert_round
        LauncherIcons.OLD_ICON -> R.mipmap.ic_launcher_round
    }
}

/** Android-side resolution of the active launcher icon into a lightweight [ImageBitmap]. */
internal object SplashIconLoader {
    private const val ICON_BITMAP_SIZE_PX = 256

    /** Reads PackageManager component states and resolves the genuinely active icon entry. */
    fun resolveActiveIcon(context: Context, configured: LauncherIcons): LauncherIcons {
        val pm = context.packageManager
        val overrides = LauncherIcons.entries.associateWith { icon ->
            val component = ComponentName(context.packageName, icon.activityClassName())
            when (pm.getComponentEnabledSetting(component)) {
                PackageManager.COMPONENT_ENABLED_STATE_ENABLED -> true
                PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                PackageManager.COMPONENT_ENABLED_STATE_DISABLED_USER,
                PackageManager.COMPONENT_ENABLED_STATE_DISABLED_UNTIL_USED -> false
                else -> null
            }
        }
        return SplashIconPolicy.resolveActiveLauncherIcon(configured, overrides)
    }

    /**
     * Loads the real active launcher icon: PackageManager's [PackageManager.getActivityIcon] for
     * the active component first (honours ROM themed/overlay icons), then the matching bundled
     * [LauncherIcons] resource as fallback. Returns null only when both paths fail.
     */
    fun loadIconBitmap(context: Context, activeIcon: LauncherIcons): ImageBitmap? {
        val component = ComponentName(context.packageName, activeIcon.activityClassName())
        val drawable = runCatching { context.packageManager.getActivityIcon(component) }.getOrNull()
            ?: runCatching {
                context.getDrawable(SplashIconPolicy.fallbackIconRes(activeIcon))
            }.getOrNull()
            ?: return null
        return runCatching { drawable.toSquareBitmap(ICON_BITMAP_SIZE_PX).asImageBitmap() }.getOrNull()
    }

    private fun Drawable.toSquareBitmap(sizePx: Int): Bitmap {
        val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        setBounds(0, 0, sizePx, sizePx)
        draw(canvas)
        return bitmap
    }
}
