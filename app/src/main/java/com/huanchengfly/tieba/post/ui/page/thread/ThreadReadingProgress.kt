package com.huanchengfly.tieba.post.ui.page.thread

import kotlin.math.roundToInt

/**
 * Pure snapshot of a thread list viewport used to compute accurate reading progress
 * and the primary visible floor without coupling to Compose runtime state.
 */
data class ThreadViewportSnapshot(
    val totalItemsCount: Int,
    val firstVisibleIndex: Int,
    val firstVisibleScrollOffset: Int,
    val firstVisibleItemSize: Int,
    val visibleItemsCount: Int,
    val canScrollBackward: Boolean,
    val canScrollForward: Boolean,
    val firstVisibleFloor: Int?,
    val lastVisibleFloor: Int?,
    val visibleFloors: List<Int>,
    val isFirstPostVisibleAtTop: Boolean,
)

/**
 * Accurate progress and floor resolution for ThreadPage and SubPostsPage.
 *
 * Ensures reaching the bottom of a list (`!canScrollForward`) always reports `1f` progress
 * and the bottom-most visible floor (e.g., `19L` instead of stalling at the top row `13L`).
 */
object ThreadReadingProgress {
    fun calculateProgress(snapshot: ThreadViewportSnapshot): Float {
        if (snapshot.totalItemsCount <= 0) return 0f
        if (!snapshot.canScrollForward) return 1f
        if (
            !snapshot.canScrollBackward &&
            snapshot.firstVisibleIndex == 0 &&
            snapshot.firstVisibleScrollOffset == 0
        ) {
            return 0f
        }
        val scrollableItems = (snapshot.totalItemsCount - snapshot.visibleItemsCount).coerceAtLeast(1)
        val itemFraction = if (snapshot.firstVisibleItemSize > 0) {
            (snapshot.firstVisibleScrollOffset.toFloat() / snapshot.firstVisibleItemSize.toFloat())
                .coerceIn(0f, 1f)
        } else {
            0f
        }
        return ((snapshot.firstVisibleIndex.toFloat() + itemFraction) / scrollableItems.toFloat())
            .coerceIn(0f, 1f)
    }

    fun resolveCurrentFloor(
        snapshot: ThreadViewportSnapshot,
        fallbackFloor: Int = 1,
    ): Int {
        if (!snapshot.canScrollForward && snapshot.lastVisibleFloor != null) {
            return snapshot.lastVisibleFloor
        }
        if (snapshot.isFirstPostVisibleAtTop && !snapshot.canScrollBackward) {
            return 1
        }
        val floors = snapshot.visibleFloors
        if (floors.isNotEmpty()) {
            val progress = calculateProgress(snapshot)
            val index = (progress * (floors.size - 1)).roundToInt().coerceIn(0, floors.lastIndex)
            return floors[index]
        }
        return snapshot.lastVisibleFloor ?: snapshot.firstVisibleFloor ?: fallbackFloor
    }
}
