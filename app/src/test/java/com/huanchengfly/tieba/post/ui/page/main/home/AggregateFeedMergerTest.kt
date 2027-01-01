package com.huanchengfly.tieba.post.ui.page.main.home

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AggregateFeedMergerTest {

    private data class FakeThread(
        val id: Long,
        val forumId: Long,
        val forumName: String,
        val time: Long,
        val top: Boolean = false,
    )

    private fun forum(id: Long, name: String, level: Int = 0) =
        AggregateFeedMerger.SourceForum(id = id, name = name, avatar = "", level = level)

    private fun item(id: Number, forumId: Number, forumName: String, time: Number, top: Boolean = false) =
        FakeThread(id.toLong(), forumId.toLong(), forumName, time.toLong(), top)

    private fun merge(
        batches: List<List<FakeThread>?>,
        existing: List<FakeThread> = emptyList(),
        excludedIds: Set<Long> = emptySet(),
        preserveExistingPrefix: Boolean = existing.isNotEmpty(),
    ) = AggregateFeedMerger.mergeBatch(
        batches = batches,
        existing = existing,
        excludedIds = excludedIds,
        idSelector = { it.id },
        forumKeySelector = { it.forumId },
        timeSelector = { it.time },
        isPinned = { it.top },
        preserveExistingPrefix = preserveExistingPrefix,
    )

    // 1. Source plan priority

    @Test
    fun sourcePlanLoggedInPinnedTakesPriorityOverLikedAndHistory() {
        val pinned = listOf(forum(1, "插画"), forum(2, "摄影"))
        val liked = (1..15).map { forum(10 + it.toLong(), "关注吧$it", level = 12 - it) }
        val recent = listOf(forum(99, "历史吧"))

        val plan = AggregateFeedMerger.selectSourcePlan(true, pinned, liked, recent)
        assertTrue(plan is AggregateFeedMerger.SourcePlan.Pinned)
        assertEquals(listOf("插画", "摄影"), plan.forums.map { it.name })
    }

    @Test
    fun sourcePlanLoggedInNoPinnedFallsBackToTop8FollowedByLevelDesc() {
        val liked = listOf(
            forum(1, "低等级", level = 2),
            forum(2, "高等级A", level = 15),
            forum(3, "高等级B", level = 13),
            forum(4, "中级", level = 9),
            forum(5, "中低", level = 6),
            forum(6, "中中", level = 7),
            forum(7, "上", level = 12),
            forum(8, "中高", level = 11),
            forum(9, "中下", level = 5),
            forum(10, "垫底", level = 1),
        )
        val plan = AggregateFeedMerger.selectSourcePlan(true, emptyList(), liked, emptyList())
        assertTrue(plan is AggregateFeedMerger.SourcePlan.FollowedFallback)
        assertEquals(8, plan.forums.size)
        assertEquals("高等级A", plan.forums.first().name)
        assertFalse(plan.forums.any { it.name == "垫底" || it.name == "低等级" })
        assertEquals(plan, AggregateFeedMerger.selectSourcePlan(true, emptyList(), liked, emptyList()))
    }

    @Test
    fun sourcePlanGuestUsesRecentHistoryAndNeverOfficialRecommendation() {
        val recent = (1..12).map { forum(it.toLong(), "逛过吧$it") }
        val guestPlan = AggregateFeedMerger.selectSourcePlan(
            isLoggedIn = false,
            pinned = listOf(forum(50, "别人的置顶")),
            liked = listOf(forum(51, "别人的关注")),
            recent = recent,
        )
        assertTrue(guestPlan is AggregateFeedMerger.SourcePlan.RecentHistory)
        assertEquals(8, guestPlan.forums.size)
        assertEquals("逛过吧1", guestPlan.forums.first().name)

        val guestEmpty = AggregateFeedMerger.selectSourcePlan(
            isLoggedIn = false,
            pinned = listOf(forum(50, "别人的置顶")),
            liked = listOf(forum(51, "别人的关注")),
            recent = emptyList(),
        )
        assertTrue(guestEmpty is AggregateFeedMerger.SourcePlan.GuestEmpty)
        assertTrue(guestEmpty.forums.isEmpty())
    }

    @Test
    fun sourcePlanSourceKeyStableAndDistinctPerPlanType() {
        val f = listOf(forum(1, "吧A"))
        val k1 = AggregateFeedMerger.SourcePlan.Pinned(f).sourceKey()
        val k2 = AggregateFeedMerger.SourcePlan.FollowedFallback(f).sourceKey()
        val k3 = AggregateFeedMerger.SourcePlan.RecentHistory(f).sourceKey()
        assertTrue(setOf(k1, k2, k3).size == 3)
    }

    // 2. Interleaving and anti-domination

    @Test
    fun multiForumInterleavingLimitsSameForumRunToAtMostTwo() {
        val a = (1..12).map { item(100 + it, 1L, "A吧", time = 10000 - it * 10) }
        val b = (1..6).map { item(200 + it, 2L, "B吧", time = 9900 - it * 12) }
        val c = (1..6).map { item(300 + it, 3L, "C吧", time = 9800 - it * 15) }

        val result = merge(listOf(a, b, c)).items
        assertEquals(24, result.size)
        assertEquals(result.map { it.id }.toSet().size, 24)

        // Check max run of same forum across the multi-source phase (before any single-forum tail)
        var firstSingleTailStart = result.size
        for (k in result.indices.reversed()) {
            val forum = result[k].forumId
            if ((k until result.size).all { result[it].forumId == forum }) {
                firstSingleTailStart = k
            } else {
                break
            }
        }
        var maxRun = 0
        var curRun = 0
        var lastForum = -1L
        result.take(firstSingleTailStart).forEach { t ->
            curRun = if (t.forumId == lastForum) curRun + 1 else 1
            lastForum = t.forumId
            maxRun = maxOf(maxRun, curRun)
        }
        assertTrue("maxRun in multi-source phase should be <= 2, was $maxRun", maxRun <= 2)

        // Anti-domination holds across the multi-source phase: runs of 3 only appear if only one
        // forum's items remain at the tail (relaxation guarantees zero dropped items).
        for (i in 0 until (firstSingleTailStart - 2).coerceAtLeast(0)) {
            assertFalse(
                "3 consecutive from same forum in multi-source phase at $i",
                result[i].forumId == result[i + 1].forumId &&
                    result[i + 1].forumId == result[i + 2].forumId,
            )
        }

        // Balanced supply keeps strict <=2 runs everywhere.
        val balancedA = (1..6).map { item(500L + it, 1L, "A", 2000 - it) }
        val balancedB = (1..6).map { item(600L + it, 2L, "B", 1900 - it) }
        val balanced = merge(listOf(balancedA, balancedB)).items
        for (i in 0 until balanced.size - 2) {
            assertFalse(
                balanced[i].forumId == balanced[i + 1].forumId &&
                    balanced[i + 1].forumId == balanced[i + 2].forumId,
            )
        }
    }

    @Test
    fun singleDominantForumDoesNotDropOtherOrItsOwnItems() {
        val dominant = (1..10).map { item(it.toLong(), 1L, "大吧", 5000 - it) }
        val small = listOf(item(50L, 2L, "小吧", 4999), item(51L, 2L, "小吧", 4000))

        val result = merge(listOf(dominant, small)).items
        assertEquals(12, result.size)
        // Small forum items must separate the dominant forum's items (<= 2 consecutive)
        assertTrue(result.take(6).any { it.forumId == 2L })
        assertEquals(10, result.count { it.forumId == 1L })
        assertEquals(2, result.count { it.forumId == 2L })
    }

    @Test
    fun singleForumOnlySourcePreservesAllItems() {
        val one = (1..20).map { item(it.toLong(), 1L, "唯一吧", 1000 - it) }
        val result = merge(listOf(one)).items
        assertEquals(20, result.size)
        assertEquals((1L..20L).toSet(), result.map { it.id }.toSet())
    }

    @Test
    fun interleaveIsTimestampDescendingWhereOtherForumsAvailable() {
        val a = listOf(item(1, 1L, "A", 100), item(2, 1L, "A", 90), item(3, 1L, "A", 80))
        val b = listOf(item(4, 2L, "B", 95))
        val out = merge(listOf(a, b)).items
        // 100(A), 95(B) come first before A's 90
        assertEquals(listOf(1L, 4L), out.take(2).map { it.id })
    }

    // 3. Dedupe and pinned filtering

    @Test
    fun dedupesByThreadIdAcrossForumsAndBatches() {
        val batch1 = listOf(item(1, 1L, "A", 300), item(2, 1L, "A", 250))
        val batch2 = listOf(item(1, 2L, "B", 290), item(3, 2L, "B", 280), item(3, 2L, "B", 275))

        val result = merge(listOf(batch1, batch2)).items
        assertEquals(listOf(1L, 2L, 3L).toSet(), result.map { it.id }.toSet())
        assertEquals(3, result.size)
    }

    @Test
    fun filtersPinnedForumAnnouncements() {
        val a = listOf(
            item(1, 1L, "A", 100, top = true),
            item(2, 1L, "A", 90, top = false),
        )
        val b = listOf(item(3, 2L, "B", 95, top = true), item(4, 2L, "B", 80))
        val result = merge(listOf(a, b)).items
        assertEquals(listOf(2L, 4L).toSet(), result.map { it.id }.toSet())
        assertFalse(result.any { it.top })
    }

    // 4. Partial failure tolerance

    @Test
    fun partialForumFailureOrTimeoutBatchSkippedWithoutBlankingFeed() {
        val okA = (1..5).map { item(it.toLong(), 1L, "A吧", 100 - it) }
        val okC = (1..4).map { item(100 + it, 3L, "C吧", 90 - it) }

        // Forum B failed/timed out -> null batch; Forum D threw -> null batch
        val result = merge(listOf(okA, null, okC, null)).items
        assertEquals(9, result.size)
        assertTrue(result.any { it.forumId == 1L })
        assertTrue(result.any { it.forumId == 3L })
    }

    @Test
    fun allSourcesEmptyReturnsEmptyListNotErrorState() {
        val result = merge(listOf(null, emptyList(), null))
        assertTrue(result.items.isEmpty())
    }

    // 5. Pagination incremental append and cursor math

    @Test
    fun paginationAppendsNewPagesWithoutDuplicatesAndKeepsExistingPrefix() {
        val page1 = (1..6).map { item(it.toLong(), 1L, "A", 1000 - it) }
        val first = merge(listOf(page1)).items
        assertEquals(6, first.size)

        // Page 2 overlaps 2 items with page 1 and adds 3 fresh
        val page2 = listOf(
            item(5, 1L, "A", 995),
            item(6, 1L, "A", 994),
            item(7, 1L, "A", 990),
            item(8, 1L, "A", 989),
            item(9, 1L, "A", 988),
        )
        val appended = merge(listOf(page2, emptyList()), existing = first, preserveExistingPrefix = true).items
        assertEquals(9, appended.size)
        assertEquals(first.map { it.id }, appended.take(6).map { it.id })
        assertEquals(setOf(7L, 8L, 9L), appended.drop(6).map { it.id }.toSet())
    }

    @Test
    fun cursorMathAdvancesPagesAndRespectsHasMore() {
        val forums = listOf(forum(1, "A"), forum(2, "B"), forum(3, "C"))
        val initial = AggregateFeedMerger.initialCursors(
            forums = forums,
            hasMoreByForum = mapOf("A" to true, "B" to false, "C" to true),
        )
        assertEquals(2, initial["A"]!!.nextPage)
        assertTrue(initial["A"]!!.hasMore)
        assertFalse(initial["B"]!!.hasMore)

        val requests = AggregateFeedMerger.nextPageRequests(initial, listOf("A", "B", "C"))
        assertEquals(listOf("A", "C"), requests.map { it.first.forumName })
        assertEquals(listOf(2, 2), requests.map { it.second })

        val advanced = AggregateFeedMerger.advanceCursors(
            cursors = initial,
            pageResults = mapOf("A" to (2 to true), "C" to (2 to false)),
        )
        assertEquals(3, advanced["A"]!!.nextPage)
        assertTrue(advanced["A"]!!.hasMore)
        assertEquals(3, advanced["C"]!!.nextPage)
        assertFalse(advanced["C"]!!.hasMore)

        val nextReqs = AggregateFeedMerger.nextPageRequests(advanced, listOf("A", "B", "C"))
        assertEquals(listOf("A"), nextReqs.map { it.first.forumName })
        assertEquals(listOf(3), nextReqs.map { it.second })
    }

    @Test
    fun sourcePlanExclusionFiltersForumsAndPreservesOthers() {
        val forums = listOf(forum(1, "吧A"), forum(2, "吧B"), forum(3, "吧C"))
        val plan = AggregateFeedMerger.SourcePlan.Pinned(forums)
        val filtered = AggregateFeedMerger.run { plan.withExcludedForums(setOf("吧B")) }
        assertEquals(listOf("吧A", "吧C"), filtered.forums.map { it.name })

        val untouched = AggregateFeedMerger.run { plan.withExcludedForums(emptySet()) }
        assertEquals(plan, untouched)

        val allExcluded = AggregateFeedMerger.run {
            plan.withExcludedForums(setOf("吧A", "吧B", "吧C"))
        }
        assertTrue(allExcluded.forums.isEmpty())
        assertTrue(allExcluded is AggregateFeedMerger.SourcePlan.Pinned)
    }

    @Test
    fun applyFeedLimitsCapsItemsPerForumKeepingOrder() {
        val items = (1..6).map { id -> FakeThread(id.toLong(), 1L, "A", 100L - id) } +
            (7..8).map { id -> FakeThread(id.toLong(), 99L, "B", 100L - id) }
        val limited = AggregateFeedMerger.applyFeedLimits(
            items = items,
            maxItemsPerForum = 2,
            maxSharePercent = 0,
            forumKeySelector = { it.forumId },
        )
        assertEquals(listOf(1L, 2L, 7L, 8L), limited.map { it.id })
    }

    @Test
    fun applyFeedLimitsCapsSharePercentWithFloorOfOne() {
        val items = (1..10).map { id -> FakeThread(id.toLong(), 1L, "A", 0L) } +
            (11..14).map { id -> FakeThread(id.toLong(), 2L, "B", 0L) }
        val limited = AggregateFeedMerger.applyFeedLimits(
            items = items,
            maxItemsPerForum = 0,
            maxSharePercent = 30,
            forumKeySelector = { it.forumId },
        )
        // total = 14 -> ceil(14 * 30%) = 5 allowed for forum A, forum B only has 4.
        assertEquals(5, limited.count { it.forumId == 1L })
        assertEquals(4, limited.count { it.forumId == 2L })
        assertEquals(9, limited.size)

        val singleForum = (1..4).map { id -> FakeThread(id.toLong(), 1L, "A", 0L) }
        val floored = AggregateFeedMerger.applyFeedLimits(
            items = singleForum,
            maxItemsPerForum = 0,
            maxSharePercent = 10,
            forumKeySelector = { it.forumId },
        )
        assertEquals(1, floored.size)
    }

    @Test
    fun applyFeedLimitsDisabledReturnsAllItems() {
        val items = (1..10).map { id -> FakeThread(id.toLong(), 1L, "A", 0L) }
        val result = AggregateFeedMerger.applyFeedLimits(
            items = items,
            maxItemsPerForum = 0,
            maxSharePercent = 0,
            forumKeySelector = { it.forumId },
        )
        assertEquals(items, result)
        assertTrue(
            AggregateFeedMerger.applyFeedLimits(
                emptyList<FakeThread>(),
                maxItemsPerForum = 3,
                maxSharePercent = 10,
                forumKeySelector = { it.forumId },
            ).isEmpty()
        )
    }
}
