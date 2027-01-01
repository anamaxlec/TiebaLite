package com.huanchengfly.tieba.post.ui.page.main

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HomeDoubleTapRefreshDetectorTest {

    @Test
    fun doubleTapWithinWindowOnHomeTriggersRefresh() {
        val detector = HomeDoubleTapRefreshDetector(doubleTapWindowMs = 350L)
        assertFalse(detector.onHomeTap(nowMs = 1_000L, isOnHome = true))
        assertTrue(detector.hasPendingTap)
        assertTrue(detector.onHomeTap(nowMs = 1_300L, isOnHome = true))
        assertFalse(detector.hasPendingTap)
    }

    @Test
    fun doubleTapAtExactWindowBoundaryTriggersRefresh() {
        val detector = HomeDoubleTapRefreshDetector(doubleTapWindowMs = 350L)
        assertFalse(detector.onHomeTap(nowMs = 0L, isOnHome = true))
        assertTrue(detector.onHomeTap(nowMs = 350L, isOnHome = true))
    }

    @Test
    fun tapOutsideWindowDoesNotTriggerAndStartsNewWindow() {
        val detector = HomeDoubleTapRefreshDetector(doubleTapWindowMs = 350L)
        assertFalse(detector.onHomeTap(nowMs = 0L, isOnHome = true))
        // 351ms later: previous tap expired, this tap becomes the new first tap.
        assertFalse(detector.onHomeTap(nowMs = 351L, isOnHome = true))
        assertTrue(detector.hasPendingTap)
        assertTrue(detector.onHomeTap(nowMs = 600L, isOnHome = true))
    }

    @Test
    fun switchingBackToHomeDoesNotCountAsFirstTap() {
        val detector = HomeDoubleTapRefreshDetector(doubleTapWindowMs = 350L)
        // Tap Home from another tab: selects Home, never arms detector.
        assertFalse(detector.onHomeTap(nowMs = 1_000L, isOnHome = false))
        assertFalse(detector.hasPendingTap)
        // First tap once already on Home only arms.
        assertFalse(detector.onHomeTap(nowMs = 1_100L, isOnHome = true))
        assertFalse("A second tab-switch tap must not complete a stale double-tap",
            detector.onHomeTap(nowMs = 1_200L, isOnHome = false))
        assertFalse(detector.hasPendingTap)
    }

    @Test
    fun tripleTapTriggersOnlyOnce() {
        val detector = HomeDoubleTapRefreshDetector(doubleTapWindowMs = 350L)
        assertFalse(detector.onHomeTap(nowMs = 0L, isOnHome = true))
        assertTrue(detector.onHomeTap(nowMs = 100L, isOnHome = true))
        // Third tap after a completed double-tap starts a fresh window, no immediate trigger.
        assertFalse(detector.onHomeTap(nowMs = 180L, isOnHome = true))
        assertTrue(detector.hasPendingTap)
        assertTrue(detector.onHomeTap(nowMs = 250L, isOnHome = true))
    }

    @Test
    fun resetClearsPendingTap() {
        val detector = HomeDoubleTapRefreshDetector(doubleTapWindowMs = 350L)
        assertFalse(detector.onHomeTap(nowMs = 0L, isOnHome = true))
        detector.reset()
        assertFalse(detector.hasPendingTap)
        assertFalse(detector.onHomeTap(nowMs = 100L, isOnHome = true))
    }

    @Test
    fun nonMonotonicClockDoesNotTrigger() {
        val detector = HomeDoubleTapRefreshDetector(doubleTapWindowMs = 350L)
        assertFalse(detector.onHomeTap(nowMs = 1_000L, isOnHome = true))
        assertFalse(detector.onHomeTap(nowMs = 900L, isOnHome = true))
        assertTrue(detector.hasPendingTap)
    }
}
