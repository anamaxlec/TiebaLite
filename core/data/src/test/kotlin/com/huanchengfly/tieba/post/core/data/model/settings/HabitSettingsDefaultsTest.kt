package com.huanchengfly.tieba.post.core.data.model.settings

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HabitSettingsDefaultsTest {
    @Test
    fun defaultHidesLikeAndReplyForRiskControl() {
        val defaults = HabitSettings()
        assertTrue(defaults.hideReply)
        assertTrue(defaults.hideLike)
    }

    @Test
    fun userOverrideCanReenableLikeAndReply() {
        val optedIn = HabitSettings(hideLike = false, hideReply = false)
        assertFalse(optedIn.hideLike)
        assertFalse(optedIn.hideReply)
    }

    @Test
    fun readStateEnabledDefaultsToTrueAndCanBeTurnedOff() {
        assertTrue(HabitSettings().readStateEnabled)
        assertFalse(HabitSettings(readStateEnabled = false).readStateEnabled)
    }
}
