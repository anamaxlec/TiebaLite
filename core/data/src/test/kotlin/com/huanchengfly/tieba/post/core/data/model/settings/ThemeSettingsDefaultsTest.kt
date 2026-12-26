package com.huanchengfly.tieba.post.core.data.model.settings

import org.junit.Assert.assertEquals
import org.junit.Test

class ThemeSettingsDefaultsTest {
    @Test
    fun dynamicColorIsDefaultFirstChoice() {
        assertEquals(Theme.DYNAMIC, ThemeSettings().theme)
    }

    @Test
    fun persistedThemeOrdinalsRemainStable() {
        assertEquals(0, Theme.TRANSLUCENT.ordinal)
        assertEquals(1, Theme.CUSTOM.ordinal)
        assertEquals(2, Theme.DYNAMIC.ordinal)
        assertEquals(3, Theme.BLUE.ordinal)
        assertEquals(4, Theme.GREEN.ordinal)
        assertEquals(5, Theme.ORANGE.ordinal)
        assertEquals(6, Theme.PINK.ordinal)
        assertEquals(7, Theme.PURPLE.ordinal)
    }
}
