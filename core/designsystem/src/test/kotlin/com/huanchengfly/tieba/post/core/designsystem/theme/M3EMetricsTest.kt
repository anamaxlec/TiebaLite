package com.huanchengfly.tieba.post.core.designsystem.theme

import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class M3EMetricsTest {
    @Test
    fun floatingDockIsFlatAndConcentric() {
        assertEquals(56.dp, M3EMetrics.FloatingDockCompactHeight)
        assertEquals(0.dp, M3EElevation.FloatingBar)
        assertEquals(0.dp, M3EElevation.FloatingFab)
        assertTrue(M3EMetrics.FloatingDockBottomClearance >= M3EMetrics.FloatingDockCompactHeight + M3EMetrics.FloatingDockBottomMargin)
    }

    @Test
    fun contextualCapsuleIsSlimAndZeroShadow() {
        assertEquals(48.dp, M3EMetrics.ContextualCapsuleHeight)
        assertEquals(M3EMetrics.ContextualCapsuleHeight, M3EMetrics.ContextualPrimaryActionSize)
        assertTrue(M3EMetrics.FloatingToolbarBottomClearance > M3EMetrics.ContextualCapsuleHeight)
    }
}
