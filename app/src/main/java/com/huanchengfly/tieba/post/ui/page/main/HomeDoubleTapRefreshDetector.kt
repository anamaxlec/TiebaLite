package com.huanchengfly.tieba.post.ui.page.main

/**
 * Pure state machine detecting a double-tap on the bottom-bar Home item.
 *
 * Rules:
 * - Only taps while already on the Home tab can arm or complete a double-tap.
 * - Switching to Home from another tab never counts as the first tap.
 * - The two taps must land within [doubleTapWindowMs] (inclusive).
 * - Completing a double-tap consumes the pair, so a third rapid tap starts a fresh window
 *   instead of triggering a second refresh.
 * - Any other tab selection / explicit [reset] clears the pending first tap.
 */
internal class HomeDoubleTapRefreshDetector(
    private val doubleTapWindowMs: Long = DEFAULT_DOUBLE_TAP_WINDOW_MS,
) {
    private var pendingFirstTapAtMs: Long? = null

    val hasPendingTap: Boolean
        get() = pendingFirstTapAtMs != null

    /**
     * @param nowMs monotonic timestamp of the tap in milliseconds.
     * @param isOnHome whether the Home tab is currently active before this tap is handled.
     * @return true when this tap completes a double-tap on Home and should trigger refresh.
     */
    fun onHomeTap(nowMs: Long, isOnHome: Boolean): Boolean {
        if (!isOnHome) {
            pendingFirstTapAtMs = null
            return false
        }
        val firstTapAt = pendingFirstTapAtMs
        if (firstTapAt == null || nowMs < firstTapAt || nowMs - firstTapAt > doubleTapWindowMs) {
            pendingFirstTapAtMs = nowMs
            return false
        }
        pendingFirstTapAtMs = null
        return true
    }

    fun reset() {
        pendingFirstTapAtMs = null
    }

    companion object {
        const val DEFAULT_DOUBLE_TAP_WINDOW_MS: Long = 350L
    }
}
