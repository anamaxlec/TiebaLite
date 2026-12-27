package com.huanchengfly.tieba.post.core.data.model.settings

import org.junit.Assert.assertTrue
import org.junit.Test

class RiskControlAndPerformanceDefaultsTest {
    @Test
    fun antiRiskLikeAndReplyStayHiddenByDefault() {
        val habits = HabitSettings()
        assertTrue(habits.hideLike)
        assertTrue(habits.hideReply)
    }
}
