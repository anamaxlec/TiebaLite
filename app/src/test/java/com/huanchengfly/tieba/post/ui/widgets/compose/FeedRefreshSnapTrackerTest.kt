package com.huanchengfly.tieba.post.ui.widgets.compose

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FeedRefreshSnapTrackerTest {

    @Test
    fun refreshAtTopSnapsWhenNewDataCommits() {
        val tracker = FeedRefreshSnapTracker()
        // Initial resting state at absolute top.
        assertFalse(tracker.onSample(isRefreshing = false, refreshToken = 100L, atAbsoluteTop = true))
        assertFalse(tracker.isGuardSuppressed)

        // Pull-to-refresh begins at top.
        assertFalse(tracker.onSample(isRefreshing = true, refreshToken = 100L, atAbsoluteTop = true))
        assertTrue("guard must be suppressed while refreshing", tracker.isGuardSuppressed)

        // New data committed: token incremented (even if grid already drifted to index > 0).
        assertTrue(tracker.onSample(isRefreshing = true, refreshToken = 101L, atAbsoluteTop = false))
        // Still suppressed until the snap layout settles.
        assertTrue(tracker.isGuardSuppressed)

        // Snap applied and grid rests at top.
        assertFalse(tracker.onSnapResult(atAbsoluteTop = true))
        assertTrue(tracker.isGuardSuppressed) // refresh still active

        // Refresh finished.
        assertFalse(tracker.onSample(isRefreshing = false, refreshToken = 101L, atAbsoluteTop = true))
        assertFalse(tracker.isGuardSuppressed)
    }

    @Test
    fun refreshStartedAwayFromTopNeverSnaps() {
        val tracker = FeedRefreshSnapTracker()
        tracker.onSample(isRefreshing = false, refreshToken = 100L, atAbsoluteTop = false)
        // E.g. programmatic refresh / double-tap while scrolled down.
        tracker.onSample(isRefreshing = true, refreshToken = 100L, atAbsoluteTop = false)
        assertFalse(tracker.onSample(isRefreshing = true, refreshToken = 101L, atAbsoluteTop = false))
        tracker.onSample(isRefreshing = false, refreshToken = 101L, atAbsoluteTop = false)
        assertFalse(tracker.isGuardSuppressed)
    }

    @Test
    fun failedRefreshWithoutTokenChangeDoesNotSnap() {
        val tracker = FeedRefreshSnapTracker()
        tracker.onSample(isRefreshing = false, refreshToken = 7L, atAbsoluteTop = true)
        tracker.onSample(isRefreshing = true, refreshToken = 7L, atAbsoluteTop = true)
        assertTrue(tracker.isGuardSuppressed)
        // Refresh ends with error: data (and token) unchanged.
        assertFalse(tracker.onSample(isRefreshing = false, refreshToken = 7L, atAbsoluteTop = false))
        assertFalse(tracker.isGuardSuppressed)
    }

    @Test
    fun tokenChangeOutsideRefreshDoesNotSnap() {
        val tracker = FeedRefreshSnapTracker()
        tracker.onSample(isRefreshing = false, refreshToken = 10L, atAbsoluteTop = true)
        // E.g. load-more / tab data replace / initial data landing without an observed refresh.
        assertFalse(tracker.onSample(isRefreshing = false, refreshToken = 11L, atAbsoluteTop = false))
        assertFalse(tracker.isGuardSuppressed)
    }

    @Test
    fun snapRetriesWhenLayoutAnchorsByKeyThenSettles() {
        val tracker = FeedRefreshSnapTracker(maxSnapAttempts = 3)
        tracker.onSample(isRefreshing = false, refreshToken = 1L, atAbsoluteTop = true)
        tracker.onSample(isRefreshing = true, refreshToken = 1L, atAbsoluteTop = true)
        assertTrue(tracker.onSample(isRefreshing = true, refreshToken = 2L, atAbsoluteTop = false))
        // First layout pass re-anchored by key (still not at top) -> retry.
        assertTrue(tracker.onSnapResult(atAbsoluteTop = false))
        assertTrue(tracker.isGuardSuppressed)
        // Second pass lands at absolute top -> done.
        assertFalse(tracker.onSnapResult(atAbsoluteTop = true))
        assertFalse(tracker.onSnapResult(atAbsoluteTop = false))
        tracker.onSample(isRefreshing = false, refreshToken = 2L, atAbsoluteTop = true)
        assertFalse(tracker.isGuardSuppressed)
    }

    @Test
    fun pendingSnapAlwaysClearsAfterMaxAttempts() {
        val tracker = FeedRefreshSnapTracker(maxSnapAttempts = 2)
        tracker.onSample(isRefreshing = false, refreshToken = 1L, atAbsoluteTop = true)
        tracker.onSample(isRefreshing = true, refreshToken = 1L, atAbsoluteTop = true)
        assertTrue(tracker.onSample(isRefreshing = true, refreshToken = 2L, atAbsoluteTop = false))
        // Initial request counts as attempt #1, so one retry is allowed with maxSnapAttempts = 2.
        assertTrue(tracker.onSnapResult(atAbsoluteTop = false))
        // Attempts exhausted -> be failsafe: stop suppressing so the user isn't stuck.
        assertFalse(tracker.onSnapResult(atAbsoluteTop = false))
        tracker.onSample(isRefreshing = false, refreshToken = 2L, atAbsoluteTop = false)
        assertFalse(tracker.isGuardSuppressed)
    }

    @Test
    fun singleSnapPerRefreshEvenIfTokenChangesAgain() {
        val tracker = FeedRefreshSnapTracker()
        tracker.onSample(isRefreshing = false, refreshToken = 1L, atAbsoluteTop = true)
        tracker.onSample(isRefreshing = true, refreshToken = 1L, atAbsoluteTop = true)
        assertTrue(tracker.onSample(isRefreshing = true, refreshToken = 2L, atAbsoluteTop = false))
        // Same refresh emits another token bump (e.g. read-state refresh): do not snap twice.
        assertFalse(tracker.onSample(isRefreshing = true, refreshToken = 3L, atAbsoluteTop = false))
    }
}
