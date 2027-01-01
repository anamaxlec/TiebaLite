package com.huanchengfly.tieba.post.ui.models

import com.huanchengfly.tieba.post.ui.models.ThreadReadStateResolver
import com.huanchengfly.tieba.post.ui.models.Author
import com.huanchengfly.tieba.post.ui.models.ThreadItem
import com.huanchengfly.tieba.post.ui.models.ThreadReadUiState
import com.huanchengfly.tieba.post.ui.models.ThreadTitleVisual
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ThreadReadStateResolverTest {

    private fun thread(id: Long, replyNum: Int) = ThreadItem(
        id = id,
        author = Author(id = 1L, name = "楼主", avatarUrl = ""),
        title = "帖子$id",
        lastTimeMill = 0L,
        replyNum = replyNum,
        simpleForum = Triple(1L, "测试吧", null),
    )

    @Test
    fun unreadThreadStaysNormalWithoutBadge() {
        val state = ThreadReadStateResolver.resolve(
            hasRecord = false,
            lastReplyNum = null,
            currentReplyNum = 50,
            readStateEnabled = true,
        )
        assertEquals(ThreadTitleVisual.Normal, state.titleVisual)
        assertNull(state.newReplyBadge)
        assertFalse(state.isRead)
        assertFalse(state.hasNewReplies)
    }

    @Test
    fun readThreadCaughtUpIsDimmedWithoutBadge() {
        val same = ThreadReadStateResolver.resolve(
            hasRecord = true,
            lastReplyNum = 50,
            currentReplyNum = 50,
            readStateEnabled = true,
        )
        assertTrue(same.isRead)
        assertEquals(ThreadTitleVisual.Dimmed, same.titleVisual)
        assertNull(same.newReplyBadge)
        assertFalse(same.hasNewReplies)

        val lower = ThreadReadStateResolver.resolve(
            hasRecord = true,
            lastReplyNum = 50,
            currentReplyNum = 40,
            readStateEnabled = true,
        )
        assertEquals(ThreadTitleVisual.Dimmed, lower.titleVisual)
        assertNull(lower.newReplyBadge)
    }

    @Test
    fun readThreadWithNewRepliesRestoresHighlightAndShowsBadge() {
        val state = ThreadReadStateResolver.resolve(
            hasRecord = true,
            lastReplyNum = 50,
            currentReplyNum = 53,
            readStateEnabled = true,
        )
        assertEquals(ThreadTitleVisual.Normal, state.titleVisual)
        assertTrue(state.isRead)
        assertTrue(state.hasNewReplies)
        assertEquals("+3", state.newReplyBadge)
        assertFalse(state.legacyBaselineMissing)
    }

    @Test
    fun newReplyBadgeCapsAt99Plus() {
        assertEquals("+1", ThreadReadStateResolver.formatNewReplyBadge(1))
        assertEquals("+99", ThreadReadStateResolver.formatNewReplyBadge(99))
        assertEquals("+99+", ThreadReadStateResolver.formatNewReplyBadge(100))
        assertEquals("+99+", ThreadReadStateResolver.formatNewReplyBadge(250))

        val state = ThreadReadStateResolver.resolve(
            hasRecord = true,
            lastReplyNum = 10,
            currentReplyNum = 200,
            readStateEnabled = true,
        )
        assertEquals("+99+", state.newReplyBadge)
    }

    @Test
    fun legacyRecordWithoutBaselineIsDimmedButNeverReportsNewReplies() {
        val state = ThreadReadStateResolver.resolve(
            hasRecord = true,
            lastReplyNum = null,
            currentReplyNum = 999,
            readStateEnabled = true,
        )
        assertTrue(state.isRead)
        assertTrue(state.legacyBaselineMissing)
        assertEquals(ThreadTitleVisual.Dimmed, state.titleVisual)
        assertNull(state.newReplyBadge)
        assertFalse(state.hasNewReplies)
    }

    @Test
    fun disabledSettingKeepsEverythingUnreadLooking() {
        val state = ThreadReadStateResolver.resolve(
            hasRecord = true,
            lastReplyNum = 50,
            currentReplyNum = 60,
            readStateEnabled = false,
        )
        assertEquals(ThreadTitleVisual.Normal, state.titleVisual)
        assertNull(state.newReplyBadge)
        assertFalse(state.isRead)

        val caughtUp = ThreadReadStateResolver.resolve(
            hasRecord = true,
            lastReplyNum = 50,
            currentReplyNum = 50,
            readStateEnabled = false,
        )
        assertEquals(ThreadTitleVisual.Normal, caughtUp.titleVisual)
        assertNull(caughtUp.newReplyBadge)
    }

    @Test
    fun resolveMapMapsPerThreadStateFromBaselines() {
        val items = listOf(thread(1L, 10), thread(2L, 20), thread(3L, 30), thread(4L, 40))
        val baselines: Map<Long, Int?> = mapOf(
            1L to 10,   // caught up -> dimmed
            2L to 15,   // 5 new -> badge +5
            3L to null, // legacy
        )

        val result = ThreadReadStateResolver.resolveMap(baselines, items, readStateEnabled = true)
        assertEquals(ThreadReadStateResolver.resolve(true, 10, 10, true), result[1L])
        assertEquals(ThreadReadStateResolver.resolve(true, 15, 20, true), result[2L])
        assertTrue(result[3L]!!.legacyBaselineMissing)
        assertEquals(ThreadReadUiState(), result[4L])
        assertEquals(4, result.size)
    }

    @Test
    fun disabledSettingResolveMapReturnsAllNormal() {
        val items = listOf(thread(1L, 99))
        val result = ThreadReadStateResolver.resolveMap(mapOf(1L to 1), items, readStateEnabled = false)
        assertEquals(ThreadReadUiState(), result[1L])
    }
}
