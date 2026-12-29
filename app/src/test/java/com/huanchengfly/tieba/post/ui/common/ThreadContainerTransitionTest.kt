package com.huanchengfly.tieba.post.ui.common

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ThreadContainerTransitionTest {

    @Test
    fun validAnchorMapsToClampedOriginAndSpatialScale() {
        val now = 1_000_000L
        val anchor = ThreadAnchorSnapshot(
            threadId = 42L,
            left = 40f, top = 500f, right = 1040f, bottom = 780f,
            timestampMillis = now - 120L,
        )
        val resolved = ThreadContainerTransitionGeometry.resolveValidAnchor(
            anchor = anchor,
            threadId = 42L,
            screenWidth = 1080f,
            screenHeight = 2424f,
            nowMillis = now,
        )
        assertNotNull(resolved)
        resolved!!
        assertTrue(resolved.anchorBacked)
        assertEquals(540f / 1080f, resolved.originX, 1e-5f)
        assertEquals(640f / 2424f, resolved.originY, 1e-4f)
        assertTrue(resolved.initialScale in 0.86f..0.94f)
    }

    @Test
    fun staleMismatchedOrOffscreenAnchorsFallBackCleanly() {
        val now = 2_000_000L
        val base = ThreadAnchorSnapshot(
            threadId = 10L, left = 20f, top = 400f, right = 1060f, bottom = 620f,
            timestampMillis = now - 100L,
        )
        // Stale (> 600ms)
        assertNull(
            ThreadContainerTransitionGeometry.resolveValidAnchor(
                base.copy(timestampMillis = now - 700L), 10L, 1080f, 2424f, now,
            )
        )
        // Thread ID mismatch
        assertNull(
            ThreadContainerTransitionGeometry.resolveValidAnchor(
                base, 999L, 1080f, 2424f, now,
            )
        )
        // Scrolled off top of viewport
        assertNull(
            ThreadContainerTransitionGeometry.resolveValidAnchor(
                base.copy(top = -600f, bottom = -380f), 10L, 1080f, 2424f, now,
            )
        )
        // Tiny sliver (< 25% height visible at top edge)
        assertNull(
            ThreadContainerTransitionGeometry.resolveValidAnchor(
                base.copy(top = -190f, bottom = 30f), 10L, 1080f, 2424f, now,
            )
        )
        // Fallback geometry is centered and well-formed
        val fallback = ThreadContainerTransitionGeometry.fallbackOrigin()
        assertFalse(fallback.anchorBacked)
        assertEquals(0.5f, fallback.originX)
        assertTrue(fallback.initialScale > 0.8f && fallback.initialScale < 0.95f)
    }

    @Test
    fun predictiveSeekProgressIsLinearAndBounded() {
        val total = 320_000_000L // 320ms
        assertEquals(0f, predictiveSeekProgress(0L, total))
        assertEquals(0.25f, predictiveSeekProgress(total / 4, total), 1e-5f)
        assertEquals(0.5f, predictiveSeekProgress(total / 2, total), 1e-5f)
        assertEquals(0.75f, predictiveSeekProgress(total * 3 / 4, total), 1e-5f)
        assertEquals(1f, predictiveSeekProgress(total, total))
        // Guard against zero/negative duration and overshoot
        assertEquals(0f, predictiveSeekProgress(100L, 0L))
        assertEquals(1f, predictiveSeekProgress(total * 2, total))
        assertEquals(0f, predictiveSeekProgress(-10L, total))
    }

    @Test
    fun threadContainerTransitionsHaveStableLayeringAndNullSizeTransform() {
        val origin = ThreadContainerTransitionGeometry.fallbackOrigin()
        val enter = ThreadContainerTransitions.enterSpec(origin)
        val pop = ThreadContainerTransitions.popSpec(origin)
        assertEquals(1f, enter.targetContentZIndex)
        assertEquals(-1f, pop.targetContentZIndex)
        assertNull(enter.sizeTransform)
        assertNull(pop.sizeTransform)
        assertEquals(26f, ThreadContainerTransitionGeometry.cornerRadiusDp(0f))
        assertEquals(13f, ThreadContainerTransitionGeometry.cornerRadiusDp(0.5f), 1e-5f)
        assertEquals(0f, ThreadContainerTransitionGeometry.cornerRadiusDp(1f))
    }
}
