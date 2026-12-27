package com.huanchengfly.tieba.post.core.designsystem.theme

import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class M3EMetricsTest {
    @Test
    fun floatingDockIsFlatAndConcentric() {
        assertEquals(56.dp, M3EMetrics.FloatingDockCompactHeight)
        assertEquals(50.dp, M3EMetrics.FloatingDockCompactFabSize)
        assertEquals(6.dp, M3EMetrics.FloatingDockCompactHeight - M3EMetrics.FloatingDockCompactFabSize)
        assertEquals(64.dp, M3EMetrics.FloatingDockHeight)
        assertEquals(54.dp, M3EMetrics.FloatingDockLabeledFabSize)
        assertEquals(0.dp, M3EElevation.FloatingBar)
        assertEquals(0.dp, M3EElevation.FloatingFab)
        assertTrue(M3EMetrics.FloatingDockBottomClearance >= M3EMetrics.FloatingDockCompactHeight + M3EMetrics.FloatingDockBottomMargin)
    }

    @Test
    fun contextualCapsuleIsSlimAndOpticallyBalanced() {
        assertEquals(54.dp, M3EMetrics.ContextualCapsuleHeight)
        assertEquals(48.dp, M3EMetrics.ContextualPrimaryActionSize)
        assertEquals(6.dp, M3EMetrics.ContextualCapsuleHeight - M3EMetrics.ContextualPrimaryActionSize)
        assertTrue(M3EMetrics.FloatingToolbarBottomClearance > M3EMetrics.ContextualCapsuleHeight)
    }

    @Test
    fun computeFloatingDockBottomPaddingLiftsGesturelessDevices() {
        assertEquals(26.dp, computeFloatingDockBottomPadding(navBarBottom = 0.dp))
        assertEquals(26.dp, computeFloatingDockBottomPadding(navBarBottom = 10.dp))
        assertEquals(26.dp, computeFloatingDockBottomPadding(navBarBottom = 16.dp))
        assertEquals(27.dp, computeFloatingDockBottomPadding(navBarBottom = 17.dp))
        assertEquals(34.dp, computeFloatingDockBottomPadding(navBarBottom = 24.dp))
    }
}
