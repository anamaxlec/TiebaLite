package com.huanchengfly.tieba.post.core.data.model.settings

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class UISettingsDefaultsTest {
    @Test
    fun defaultBottomNavLabelIsIconOnly() {
        assertEquals(NavigationLabel.NONE, UISettings().bottomNavLabel)
        assertTrue(UISettings().bottomNavFloating)
    }
}
