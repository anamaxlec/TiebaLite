package com.huanchengfly.tieba.post.ui.splash

import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.core.data.model.settings.LauncherIcons
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SplashIconPolicyTest {

    @Test
    fun defaultNewIconKeepsAnimatedBubble() {
        assertEquals(
            SplashIconPolicy.Mode.ANIMATED_BUBBLE,
            SplashIconPolicy.modeFor(LauncherIcons.NEW_ICON, appIconThemed = false),
        )
    }

    @Test
    fun nonDefaultOrThemedIconsUseResolvedLauncherIcon() {
        assertEquals(
            SplashIconPolicy.Mode.RESOLVED_ICON,
            SplashIconPolicy.modeFor(LauncherIcons.NEW_ICON_INVERT, appIconThemed = false),
        )
        assertEquals(
            SplashIconPolicy.Mode.RESOLVED_ICON,
            SplashIconPolicy.modeFor(LauncherIcons.OLD_ICON, appIconThemed = false),
        )
        assertEquals(
            SplashIconPolicy.Mode.RESOLVED_ICON,
            SplashIconPolicy.modeFor(LauncherIcons.NEW_ICON_THEMED, appIconThemed = false),
        )
        // Defensive: themed flag wins even if the enum is still NEW_ICON.
        assertEquals(
            SplashIconPolicy.Mode.RESOLVED_ICON,
            SplashIconPolicy.modeFor(LauncherIcons.NEW_ICON, appIconThemed = true),
        )
    }

    @Test
    fun everyLauncherIconMapsToItsManifestComponent() {
        assertEquals(
            "com.huanchengfly.tieba.post.MainActivityV2",
            LauncherIcons.NEW_ICON.activityClassName(),
        )
        assertEquals(
            "com.huanchengfly.tieba.post.MainActivityIconThemed",
            LauncherIcons.NEW_ICON_THEMED.activityClassName(),
        )
        assertEquals(
            "com.huanchengfly.tieba.post.MainActivityIconInvert",
            LauncherIcons.NEW_ICON_INVERT.activityClassName(),
        )
        assertEquals(
            "com.huanchengfly.tieba.post.MainActivityIconOld",
            LauncherIcons.OLD_ICON.activityClassName(),
        )
        assertEquals(4, LauncherIcons.entries.map { it.activityClassName() }.toSet().size)
        assertTrue(LauncherIcons.NEW_ICON.supportThemedIcon())
    }

    @Test
    fun fallbackResourcesAreDistinctPerIconAndPresent() {
        val res = LauncherIcons.entries.map { SplashIconPolicy.fallbackIconRes(it) }
        assertEquals(4, res.toSet().size)
        assertNotEquals(0, SplashIconPolicy.fallbackIconRes(LauncherIcons.NEW_ICON))
        assertEquals(R.mipmap.ic_launcher_new_round, SplashIconPolicy.fallbackIconRes(LauncherIcons.NEW_ICON))
        assertEquals(
            R.mipmap.ic_launcher_new_themed_round,
            SplashIconPolicy.fallbackIconRes(LauncherIcons.NEW_ICON_THEMED),
        )
        assertEquals(
            R.mipmap.ic_launcher_new_invert_round,
            SplashIconPolicy.fallbackIconRes(LauncherIcons.NEW_ICON_INVERT),
        )
        assertEquals(R.mipmap.ic_launcher_round, SplashIconPolicy.fallbackIconRes(LauncherIcons.OLD_ICON))
    }

    @Test
    fun configuredIconWinsWhenItIsEnabled() {
        val active = SplashIconPolicy.resolveActiveLauncherIcon(
            configured = LauncherIcons.OLD_ICON,
            enabledOverrides = mapOf(
                LauncherIcons.NEW_ICON to false,
                LauncherIcons.NEW_ICON_THEMED to false,
                LauncherIcons.NEW_ICON_INVERT to false,
                LauncherIcons.OLD_ICON to true,
            ),
        )
        assertEquals(LauncherIcons.OLD_ICON, active)
    }

    @Test
    fun externallySwitchedEnabledAliasOverridesStaleConfiguredIcon() {
        // Settings still say NEW_ICON, but the component state shows OLD_ICON is the active launcher.
        val active = SplashIconPolicy.resolveActiveLauncherIcon(
            configured = LauncherIcons.NEW_ICON,
            enabledOverrides = mapOf(
                LauncherIcons.NEW_ICON to false,
                LauncherIcons.NEW_ICON_THEMED to false,
                LauncherIcons.NEW_ICON_INVERT to false,
                LauncherIcons.OLD_ICON to true,
            ),
        )
        assertEquals(LauncherIcons.OLD_ICON, active)
    }

    @Test
    fun manifestDefaultsResolveToNewIconWhenNoOverrideWasWritten() {
        val active = SplashIconPolicy.resolveActiveLauncherIcon(
            configured = LauncherIcons.NEW_ICON,
            enabledOverrides = mapOf(
                LauncherIcons.NEW_ICON to null,
                LauncherIcons.NEW_ICON_THEMED to null,
                LauncherIcons.NEW_ICON_INVERT to null,
                LauncherIcons.OLD_ICON to null,
            ),
        )
        assertEquals(LauncherIcons.NEW_ICON, active)

        // Stale OLD_ICON setting while only manifest-default NEW_ICON is actually enabled.
        val resolved = SplashIconPolicy.resolveActiveLauncherIcon(
            configured = LauncherIcons.OLD_ICON,
            enabledOverrides = emptyMap(),
        )
        assertEquals(LauncherIcons.NEW_ICON, resolved)
    }

    @Test
    fun ambiguousComponentStateFallsBackToConfiguredIcon() {
        // Both an alias and NEW_ICON enabled: misconfigured state, trust the setting.
        val active = SplashIconPolicy.resolveActiveLauncherIcon(
            configured = LauncherIcons.NEW_ICON_INVERT,
            enabledOverrides = mapOf(
                LauncherIcons.NEW_ICON to null,
                LauncherIcons.NEW_ICON_INVERT to true,
            ),
        )
        assertEquals(LauncherIcons.NEW_ICON_INVERT, active)

        val noneEnabled = SplashIconPolicy.resolveActiveLauncherIcon(
            configured = LauncherIcons.OLD_ICON,
            enabledOverrides = LauncherIcons.entries.associateWith { false },
        )
        assertEquals(LauncherIcons.OLD_ICON, noneEnabled)
    }
}
