package com.huanchengfly.tieba.post.ui.page.thread

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ThreadReadingProgressTest {
    @Test
    fun emptyListReturnsZeroProgressAndFallbackFloor() {
        val snap = ThreadViewportSnapshot(
            totalItemsCount = 0,
            firstVisibleIndex = 0,
            firstVisibleScrollOffset = 0,
            firstVisibleItemSize = 0,
            visibleItemsCount = 0,
            canScrollBackward = false,
            canScrollForward = false,
            firstVisibleFloor = null,
            lastVisibleFloor = null,
            visibleFloors = emptyList(),
            isFirstPostVisibleAtTop = false,
        )
        assertEquals(0f, ThreadReadingProgress.calculateProgress(snap), 0.0001f)
        assertEquals(1, ThreadReadingProgress.resolveCurrentFloor(snap, fallbackFloor = 1))
    }

    @Test
    fun topOfListReturnsZeroProgressAndFirstFloor() {
        val snap = ThreadViewportSnapshot(
            totalItemsCount = 20,
            firstVisibleIndex = 0,
            firstVisibleScrollOffset = 0,
            firstVisibleItemSize = 400,
            visibleItemsCount = 5,
            canScrollBackward = false,
            canScrollForward = true,
            firstVisibleFloor = 1,
            lastVisibleFloor = 5,
            visibleFloors = listOf(1, 2, 3, 4, 5),
            isFirstPostVisibleAtTop = true,
        )
        assertEquals(0f, ThreadReadingProgress.calculateProgress(snap), 0.0001f)
        assertEquals(1, ThreadReadingProgress.resolveCurrentFloor(snap))
    }

    @Test
    fun bottomOfPageReportsFullProgressAndLastVisibleFloor19() {
        // Reproduces Pixel screenshot bug: 13L..19L visible, cannot scroll forward.
        val snap = ThreadViewportSnapshot(
            totalItemsCount = 20,
            firstVisibleIndex = 13,
            firstVisibleScrollOffset = 80,
            firstVisibleItemSize = 220,
            visibleItemsCount = 7,
            canScrollBackward = true,
            canScrollForward = false,
            firstVisibleFloor = 13,
            lastVisibleFloor = 19,
            visibleFloors = listOf(13, 14, 15, 16, 17, 18, 19),
            isFirstPostVisibleAtTop = false,
        )
        assertEquals(1f, ThreadReadingProgress.calculateProgress(snap), 0.0001f)
        assertEquals(19, ThreadReadingProgress.resolveCurrentFloor(snap))
    }

    @Test
    fun midpointInterpolatesProgressAndFloorSmoothly() {
        val snap = ThreadViewportSnapshot(
            totalItemsCount = 20,
            firstVisibleIndex = 7,
            firstVisibleScrollOffset = 100,
            firstVisibleItemSize = 200,
            visibleItemsCount = 5,
            canScrollBackward = true,
            canScrollForward = true,
            firstVisibleFloor = 8,
            lastVisibleFloor = 12,
            visibleFloors = listOf(8, 9, 10, 11, 12),
            isFirstPostVisibleAtTop = false,
        )
        val progress = ThreadReadingProgress.calculateProgress(snap)
        assertEquals(0.5f, progress, 0.01f)
        assertEquals(10, ThreadReadingProgress.resolveCurrentFloor(snap))
    }

    @Test
    fun fractionalOffsetIncreasesProgressMonotonically() {
        val early = ThreadViewportSnapshot(
            totalItemsCount = 20,
            firstVisibleIndex = 3,
            firstVisibleScrollOffset = 10,
            firstVisibleItemSize = 200,
            visibleItemsCount = 5,
            canScrollBackward = true,
            canScrollForward = true,
            firstVisibleFloor = 4,
            lastVisibleFloor = 8,
            visibleFloors = listOf(4, 5, 6, 7, 8),
            isFirstPostVisibleAtTop = false,
        )
        val later = early.copy(firstVisibleScrollOffset = 150)
        assertTrue(ThreadReadingProgress.calculateProgress(later) > ThreadReadingProgress.calculateProgress(early))
    }

    @Test
    fun descendingOrderAtBottomReturnsBottomMostVisibleFloor() {
        val snap = ThreadViewportSnapshot(
            totalItemsCount = 15,
            firstVisibleIndex = 10,
            firstVisibleScrollOffset = 0,
            firstVisibleItemSize = 200,
            visibleItemsCount = 5,
            canScrollBackward = true,
            canScrollForward = false,
            firstVisibleFloor = 6,
            lastVisibleFloor = 2,
            visibleFloors = listOf(6, 5, 4, 3, 2),
            isFirstPostVisibleAtTop = false,
        )
        assertEquals(1f, ThreadReadingProgress.calculateProgress(snap), 0.0001f)
        assertEquals(2, ThreadReadingProgress.resolveCurrentFloor(snap))
    }
}
