package com.huanchengfly.tieba.post.core.data.model.settings

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UISettingsDefaultsTest {
    @Test
    fun defaultBottomNavLabelIsIconOnly() {
        assertEquals(NavigationLabel.NONE, UISettings().bottomNavLabel)
        assertTrue(UISettings().bottomNavFloating)
    }

    @Test
    fun fullWidthAndBottomNavDefaultsAreTrue() {
        val defaults = UISettings()
        assertTrue(defaults.fullWidthContent)
        assertTrue(defaults.fullWidthCard)
        assertTrue(defaults.hideBottomNavOnScroll)

        assertFalse(defaults.copy(fullWidthContent = false).fullWidthContent)
        assertFalse(defaults.copy(hideBottomNavOnScroll = false).hideBottomNavOnScroll)
    }
}
