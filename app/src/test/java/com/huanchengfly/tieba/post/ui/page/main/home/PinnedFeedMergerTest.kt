package com.huanchengfly.tieba.post.ui.page.main.home

import com.huanchengfly.tieba.post.ui.models.Author
import com.huanchengfly.tieba.post.ui.models.LikedForum
import com.huanchengfly.tieba.post.ui.models.SimpleForum
import com.huanchengfly.tieba.post.ui.models.ThreadItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PinnedFeedMergerTest {

    private val forumA = LikedForum(id = 101L, name = "Alpha", avatar = "avatar-a", level = "Lv.12")
    private val forumB = LikedForum(id = 102L, name = "Beta", avatar = "avatar-b", level = "Lv.9")
    private val forumC = LikedForum(id = 103L, name = "Gamma", avatar = "", level = "Lv.4")

    private fun thread(
        id: Long,
        lastTime: Long,
        forumId: Long = -1L,
        forumName: String = "",
        forumAvatar: String? = null,
        isTop: Boolean = false,
    ) = ThreadItem(
        id = id,
        author = Author(id = 1L, name = "user", avatarUrl = ""),
        title = "Thread $id",
        lastTimeMill = lastTime,
        isTop = isTop,
        simpleForum = SimpleForum(forumId, forumName, forumAvatar),
    )

    @Test
    fun mergesSortedByLastReplyDescendingAndStampsSourceForum() {
        val results = listOf(
            Result.success(
                PinnedFeedMerger.ForumPageResult(
                    forum = forumA,
                    page = 1,
                    threads = listOf(thread(1L, 1000L), thread(2L, 4000L)),
                    hasMore = true,
                )
            ),
            Result.success(
                PinnedFeedMerger.ForumPageResult(
                    forum = forumB,
                    page = 1,
                    threads = listOf(thread(3L, 2500L), thread(4L, 5000L)),
                    hasMore = false,
                )
            ),
        )

        val merged = PinnedFeedMerger.mergePage(results)

        assertEquals(listOf(4L, 2L, 3L, 1L), merged.threads.map { it.id })
        assertEquals("Alpha", merged.threads.first { it.id == 1L }.simpleForum.second)
        assertEquals("avatar-a", merged.threads.first { it.id == 1L }.simpleForum.third)
        assertEquals(101L, merged.threads.first { it.id == 1L }.simpleForum.first)
        assertEquals("avatar-b", merged.threads.first { it.id == 3L }.simpleForum.third)
        assertEquals(0, merged.failedForumCount)
        assertTrue(merged.hasMore)
    }

    @Test
    fun deduplicatesAcrossForumsSkipsForumTopStickyAndStampsMissingAvatar() {
        val shared = thread(9L, 9000L)
        val results = listOf(
            Result.success(
                PinnedFeedMerger.ForumPageResult(
                    forum = forumA,
                    page = 1,
                    threads = listOf(
                        thread(100L, 99999L, isTop = true), // forum sticky notice, not cross-forum content
                        shared,
                        thread(5L, 500L),
                    ),
                    hasMore = false,
                )
            ),
            Result.success(
                PinnedFeedMerger.ForumPageResult(
                    forum = forumB,
                    page = 1,
                    threads = listOf(
                        thread(9L, 8000L, forumId = 102L, forumName = "Beta", forumAvatar = "avatar-b"),
                        thread(6L, 600L),
                    ),
                    hasMore = false,
                )
            ),
            Result.success(
                PinnedFeedMerger.ForumPageResult(
                    forum = forumC, // empty avatar from DB, thread also lacks forum avatar
                    page = 1,
                    threads = listOf(thread(7L, 700L)),
                    hasMore = false,
                )
            ),
        )

        val merged = PinnedFeedMerger.mergePage(results)

        assertEquals(listOf(9L, 7L, 6L, 5L), merged.threads.map { it.id })
        assertEquals(1, merged.threads.count { it.id == 9L })
        assertFalse(merged.threads.any { it.isTop })
        assertEquals(103L, merged.threads.first { it.id == 7L }.simpleForum.first)
        assertEquals("Gamma", merged.threads.first { it.id == 7L }.simpleForum.second)
    }

    @Test
    fun partialFailuresAndEmptyPagesStillMergeAndAppendWithoutDuplicates() {
        val page1 = PinnedFeedMerger.mergePage(
            results = listOf(
                Result.success(
                    PinnedFeedMerger.ForumPageResult(
                        forum = forumA,
                        page = 1,
                        threads = listOf(thread(1L, 1000L), thread(2L, 2000L)),
                        hasMore = true,
                    )
                ),
                Result.failure(RuntimeException("network timeout")),
            )
        )
        assertEquals(listOf(2L, 1L), page1.threads.map { it.id })
        assertEquals(1, page1.failedForumCount)
        assertTrue(page1.hasMore)

        val page2 = PinnedFeedMerger.mergePage(
            existing = page1.threads,
            results = listOf(
                Result.success(
                    PinnedFeedMerger.ForumPageResult(
                        forum = forumA,
                        page = 2,
                        threads = listOf(thread(2L, 2000L), thread(3L, 3000L)), // overlaps page 1
                        hasMore = false,
                    )
                ),
                Result.success(
                    PinnedFeedMerger.ForumPageResult(
                        forum = forumB,
                        page = 2,
                        threads = emptyList(), // partial forum returns empty page
                        hasMore = false,
                    )
                ),
            )
        )
        assertEquals(listOf(3L, 2L, 1L), page2.threads.map { it.id })
        assertEquals(0, page2.failedForumCount)
        assertFalse(page2.hasMore)

        val emptyMerged = PinnedFeedMerger.mergePage(emptyList())
        assertTrue(emptyMerged.threads.isEmpty())
        assertFalse(emptyMerged.hasMore)
    }

    @Test
    fun selectAggregateForumsLimitsAndDeduplicatesInOrder() {
        val forums = (1..10).map { LikedForum(id = it.toLong(), name = "F$it", level = "Lv.$it") }
        val selected = PinnedFeedMerger.selectAggregateForums(forums + forums.first(), maxCount = 6)
        assertEquals(listOf(1L, 2L, 3L, 4L, 5L, 6L), selected.map { it.id })
        assertTrue(PinnedFeedMerger.selectAggregateForums(emptyList()).isEmpty())
    }
}
