package com.huanchengfly.tieba.post.ui.page.main.home

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PinnedPillGridLogicTest {

    @Test
    fun phonePortraitWidthsAlwaysUseTwoColumns() {
        assertEquals(2, PinnedPillGridLogic.columnCount(320f))
        assertEquals(2, PinnedPillGridLogic.columnCount(360f))
        assertEquals(2, PinnedPillGridLogic.columnCount(393f))
        assertEquals(2, PinnedPillGridLogic.columnCount(411f))
        assertEquals(2, PinnedPillGridLogic.columnCount(430f))
    }

    @Test
    fun wideScreensSatelliteToThreeOrFourColumns() {
        assertEquals(3, PinnedPillGridLogic.columnCount(520f))
        assertEquals(3, PinnedPillGridLogic.columnCount(600f))
        assertEquals(4, PinnedPillGridLogic.columnCount(672f))
        assertEquals(4, PinnedPillGridLogic.columnCount(800f))
        assertEquals(4, PinnedPillGridLogic.columnCount(1200f))
    }

    @Test
    fun degenerateWidthsFallBackToTwoColumns() {
        assertEquals(2, PinnedPillGridLogic.columnCount(0f))
        assertEquals(2, PinnedPillGridLogic.columnCount(-10f))
        assertEquals(2, PinnedPillGridLogic.columnCount(Float.NaN))
        assertEquals(2, PinnedPillGridLogic.columnCount(Float.POSITIVE_INFINITY))
    }

    @Test
    fun rowsChunkIntoFullRowsWithPartialLastRow() {
        assertEquals(
            listOf(listOf(0, 1), listOf(2, 3), listOf(4, 5)),
            PinnedPillGridLogic.rows(itemCount = 6, columns = 2),
        )
        val partial = PinnedPillGridLogic.rows(itemCount = 5, columns = 2)
        assertEquals(listOf(listOf(0, 1), listOf(2, 3), listOf(4)), partial)
        assertEquals(1, partial.last().size)
    }

    @Test
    fun emptyInputProducesNoRows() {
        assertTrue(PinnedPillGridLogic.rows(0, 2).isEmpty())
        assertTrue(PinnedPillGridLogic.rows(-3, 2).isEmpty())
    }

    @Test
    fun rowsClampUnexpectedColumnCounts() {
        assertEquals(listOf(listOf(0), listOf(1)), PinnedPillGridLogic.rows(2, 0))
        assertEquals(listOf(listOf(0, 1, 2, 3), listOf(4)), PinnedPillGridLogic.rows(5, 10))
    }
}
