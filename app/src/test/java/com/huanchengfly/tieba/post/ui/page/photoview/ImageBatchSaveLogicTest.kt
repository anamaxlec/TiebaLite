package com.huanchengfly.tieba.post.ui.page.photoview

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ImageBatchSaveLogicTest {

    @Test
    fun distinctUrlsTrimsDropsBlankAndDeduplicatesPreservingOrder() {
        val urls = ImageBatchSaveLogic.distinctUrls(
            listOf(
                " https://a/1.jpg ",
                "",
                "   ",
                "https://a/2.jpg",
                "https://a/1.jpg",
                "https://a/2.jpg",
            )
        )
        assertEquals(listOf("https://a/1.jpg", "https://a/2.jpg"), urls)
    }

    @Test
    fun progressTracksSuccessesFailuresAndFraction() {
        val start = ImageBatchSaveLogic.start(4)
        assertEquals(0, start.completed)
        assertEquals(0f, start.fraction, 0.0001f)
        assertFalse(start.isComplete)

        val p1 = ImageBatchSaveLogic.record(start, success = true)
        val p2 = ImageBatchSaveLogic.record(p1, success = false)
        val p3 = ImageBatchSaveLogic.record(p2, success = true)
        val p4 = ImageBatchSaveLogic.record(p3, success = true)
        assertEquals(4, p4.completed)
        assertEquals(3, p4.saved)
        assertEquals(1, p4.failed)
        assertEquals(1f, p4.fraction, 0.0001f)
        assertTrue(p4.isComplete)

        // Extra records after completion are ignored.
        assertEquals(p4, ImageBatchSaveLogic.record(p4, success = false))

        val summary = ImageBatchSaveLogic.summary(p4)
        assertEquals(4, summary.total)
        assertEquals(3, summary.saved)
        assertEquals(1, summary.failed)
        assertFalse(summary.allSucceeded)

        var okProgress = ImageBatchSaveLogic.start(2)
        okProgress = ImageBatchSaveLogic.record(okProgress, true)
        okProgress = ImageBatchSaveLogic.record(okProgress, true)
        val allOk = ImageBatchSaveLogic.summary(okProgress)
        assertTrue(allOk.allSucceeded)
    }

    @Test
    fun zeroTotalIsTreatedAsCompleteWithoutDivisionByZero() {
        val start = ImageBatchSaveLogic.start(0)
        assertEquals(0f, start.fraction, 0.0001f)
        assertTrue(start.isComplete)
        assertFalse(ImageBatchSaveLogic.summary(start).allSucceeded)
        assertEquals(0, ImageBatchSaveLogic.start(-5).total)
    }
}
