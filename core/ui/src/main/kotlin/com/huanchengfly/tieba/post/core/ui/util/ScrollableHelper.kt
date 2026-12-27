package com.huanchengfly.tieba.post.core.ui.util

import androidx.compose.foundation.gestures.ScrollableState
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.staggeredgrid.LazyStaggeredGridState
import kotlinx.coroutines.withTimeout
import kotlin.time.Duration.Companion.seconds

/**
 * Smooth inertial scroll-to-top for deep lists: if beyond [immediateJumpThreshold],
 * snaps near the top ([nearJumpIndex]) first so the deceleration glide feels brisk
 * and responsive instead of flashing instantly or scrolling for several seconds.
 */
suspend fun LazyListState.m3eSmoothScrollToTop(
    immediateJumpThreshold: Int = 12,
    nearJumpIndex: Int = 10,
    reduceMotion: Boolean = false,
) {
    if (reduceMotion) {
        scrollToItem(0, 0)
        return
    }
    if (firstVisibleItemIndex > immediateJumpThreshold) {
        scrollToItem(nearJumpIndex)
    }
    if (firstVisibleItemIndex > 0 || firstVisibleItemScrollOffset > 0) {
        animateScrollToItem(0, 0)
    }
}

suspend fun LazyStaggeredGridState.m3eSmoothScrollToTop(
    immediateJumpThreshold: Int = 12,
    nearJumpIndex: Int = 10,
    reduceMotion: Boolean = false,
) {
    if (reduceMotion) {
        scrollToItem(0, 0)
        return
    }
    if (firstVisibleItemIndex > immediateJumpThreshold) {
        scrollToItem(nearJumpIndex)
    }
    if (firstVisibleItemIndex > 0 || firstVisibleItemScrollOffset > 0) {
        animateScrollToItem(0, 0)
    }
}

suspend fun LazyGridState.m3eSmoothScrollToTop(
    immediateJumpThreshold: Int = 12,
    nearJumpIndex: Int = 10,
    reduceMotion: Boolean = false,
) {
    if (reduceMotion) {
        scrollToItem(0, 0)
        return
    }
    if (firstVisibleItemIndex > immediateJumpThreshold) {
        scrollToItem(nearJumpIndex)
    }
    if (firstVisibleItemIndex > 0 || firstVisibleItemScrollOffset > 0) {
        animateScrollToItem(0, 0)
    }
}

suspend fun ScrollableState.scrollToTop(maxAniScrollItems: Int = 12) {
    when (this) {
        is LazyListState -> m3eSmoothScrollToTop(immediateJumpThreshold = maxAniScrollItems)
        is LazyGridState -> m3eSmoothScrollToTop(immediateJumpThreshold = maxAniScrollItems)
        is LazyStaggeredGridState -> m3eSmoothScrollToTop(immediateJumpThreshold = maxAniScrollItems)
        else -> withTimeout(2.seconds) {
            scrollBy(Float.MAX_VALUE)
        }
    }
}