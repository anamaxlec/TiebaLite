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
    fun fullWidthCardDefaultsToFalseAndTogglesCleanly() {
        assertFalse(UISettings().fullWidthCard)
        val enabled = UISettings().copy(fullWidthCard = true)
        assertTrue(enabled.fullWidthCard)
        assertFalse(enabled.copy(fullWidthCard = false).fullWidthCard)
        // Backward compatibility: named default parameter omitted in old copy calls keeps false.
        assertFalse(UISettings(darkAmoled = true).fullWidthCard)
    }
}
