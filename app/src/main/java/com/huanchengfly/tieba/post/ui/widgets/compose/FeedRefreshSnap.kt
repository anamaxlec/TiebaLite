package com.huanchengfly.tieba.post.ui.widgets.compose

import androidx.compose.foundation.lazy.staggeredgrid.LazyStaggeredGridState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import kotlinx.coroutines.flow.collect

/**
 * True when the staggered grid is resting at its absolute top (item 0, zero scroll offset and no
 * backward scroll available). Note: after a pull-to-refresh inserts new items at the head,
 * [LazyStaggeredGridState] keeps the previously-first item anchored by key, so this can become
 * false even though the user never scrolled.
 */
internal fun LazyStaggeredGridState.isAtAbsoluteTop(): Boolean =
    !canScrollBackward && firstVisibleItemIndex == 0 && firstVisibleItemScrollOffset == 0

/**
 * Pure, frame-order-independent refresh → snap-to-top tracker for feed grids.
 *
 * Problem: when a pull-to-refresh completes at the top and new threads are inserted at the head,
 * `LazyStaggeredGrid` preserves the old first item by key and reports `firstVisibleItemIndex > 0`
 * (`canScrollBackward = true`) without any user scroll. That false "scrolled away" state both
 * hides the freshly refreshed head item and trips Home's collapse safety guard into animating the
 * pinned-forum tray away by itself.
 *
 * Solution: remember whether the grid was at its absolute top when the refresh began
 * ([onSample] rising edge of `isRefreshing`). Once the refreshed data actually commits
 * (`refreshToken` changes — e.g. `refreshTimestamp` or the new head item id) while still in that
 * refresh, ask the page to snap back to `(0, 0)`.
 *
 * While [isGuardSuppressed] is true (refresh in flight or the snap request is still settling),
 * Home's collapse guard must not auto-collapse the pinned tray.
 */
internal class FeedRefreshSnapTracker(
    private val maxSnapAttempts: Int = 3,
) {
    private var lastToken: Long? = null
    private var wasRefreshing: Boolean = false
    private var refreshActive: Boolean = false
    private var refreshStartedAtTop: Boolean = false
    private var snapRequestedThisRefresh: Boolean = false
    private var snapPending: Boolean = false
    private var snapAttempts: Int = 0

    /** True while a refresh is in flight OR a top-initiated refresh's snap is still settling. */
    val isGuardSuppressed: Boolean
        get() = refreshActive || snapPending

    /**
     * Feed one observed sample.
     *
     * @return true when the caller must request a snap back to item `(0, 0)`.
     */
    fun onSample(isRefreshing: Boolean, refreshToken: Long, atAbsoluteTop: Boolean): Boolean {
        val tokenChanged = lastToken != null && refreshToken != lastToken
        var requestSnap = false

        if (isRefreshing && !wasRefreshing) {
            // New refresh began: remember whether the user was resting at the absolute top.
            refreshActive = true
            refreshStartedAtTop = atAbsoluteTop
            snapRequestedThisRefresh = false
            snapAttempts = 0
        } else if (isRefreshing && !refreshActive) {
            // Observation started (or re-entered) while a refresh was already in flight.
            refreshActive = true
            refreshStartedAtTop = atAbsoluteTop
            snapRequestedThisRefresh = false
            snapAttempts = 0
        }

        if (
            tokenChanged &&
            refreshActive &&
            refreshStartedAtTop &&
            !snapRequestedThisRefresh
        ) {
            // New data committed: undo the key-anchored drift by snapping to the new head.
            requestSnap = true
            snapRequestedThisRefresh = true
            snapPending = true
            snapAttempts += 1
        }

        if (!isRefreshing && wasRefreshing) {
            // Refresh finished. Failed / no-op refreshes never change the token, so nothing to
            // snap; correct the guard even if the page never observed a rising edge.
            refreshActive = false
            refreshStartedAtTop = false
        }

        lastToken = refreshToken
        wasRefreshing = isRefreshing
        return requestSnap
    }

    /**
     * Reports the result of a requested snap after the next layout pass. If the grid is not resting
     * at absolute top yet (e.g. new data landed a frame later and re-anchored by key), returns true
     * to retry, bounded by [maxSnapAttempts]. Always eventually clears [isGuardSuppressed]'s
     * pending-snap half so a missed layout can never leave the collapse guard disabled forever.
     */
    fun onSnapResult(atAbsoluteTop: Boolean): Boolean {
        if (!snapPending) return false
        if (atAbsoluteTop) {
            snapPending = false
            snapAttempts = 0
            return false
        }
        if (snapAttempts < maxSnapAttempts) {
            snapAttempts += 1
            return true
        }
        snapPending = false
        snapAttempts = 0
        return false
    }
}

/**
 * Wires [FeedRefreshSnapTracker] into a [LazyStaggeredGridState]:
 * - snaps the grid to `(0, 0)` (via `requestScrollToItem`, applied on the next layout pass) when a
 *   refresh that started at the top commits new data, retrying across a late layout pass if needed;
 * - reports whether Home's collapse guard should stay suppressed via [onGuardSuppressedChange].
 */
@Composable
internal fun FeedRefreshSnapEffect(
    gridState: LazyStaggeredGridState,
    isRefreshing: Boolean,
    refreshToken: Long,
    onGuardSuppressedChange: (Boolean) -> Unit,
) {
    val tracker = remember { FeedRefreshSnapTracker() }
    val refreshingState = rememberUpdatedState(isRefreshing)
    val tokenState = rememberUpdatedState(refreshToken)
    val onSuppressedState = rememberUpdatedState(onGuardSuppressedChange)

    DisposableEffect(tracker) {
        onDispose { onSuppressedState.value(false) }
    }

    LaunchedEffect(gridState, tracker) {
        var lastReported = false
        snapshotFlow {
            Triple(
                refreshingState.value,
                tokenState.value,
                gridState.isAtAbsoluteTop(),
            )
        }.collect { (refreshing, token, atTop) ->
            val snap = tracker.onSample(
                isRefreshing = refreshing,
                refreshToken = token,
                atAbsoluteTop = atTop,
            )
            val suppressed = tracker.isGuardSuppressed
            if (suppressed != lastReported) {
                lastReported = suppressed
                onSuppressedState.value(suppressed)
            }
            if (snap) {
                while (true) {
                    gridState.requestScrollToItem(0, 0)
                    // Let recomposition + measure/layout apply both the new data and the request.
                    withFrameNanos { }
                    val retry = tracker.onSnapResult(gridState.isAtAbsoluteTop())
                    val nowSuppressed = tracker.isGuardSuppressed
                    if (nowSuppressed != lastReported) {
                        lastReported = nowSuppressed
                        onSuppressedState.value(nowSuppressed)
                    }
                    if (!retry) break
                }
            }
        }
    }
}
