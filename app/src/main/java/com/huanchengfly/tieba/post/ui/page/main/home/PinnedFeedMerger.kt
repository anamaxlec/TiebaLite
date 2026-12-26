package com.huanchengfly.tieba.post.ui.page.main.home

import com.huanchengfly.tieba.post.ui.models.LikedForum
import com.huanchengfly.tieba.post.ui.models.SimpleForum
import com.huanchengfly.tieba.post.ui.models.ThreadItem

/**
 * Pure merge/dedupe/sort helpers for the aggregate "置顶" (Re:Mix) feed on the home page.
 *
 * Kept free of Android framework / coroutine dependencies so it can be verified with plain JUnit.
 */
object PinnedFeedMerger {

    /** Upper bound of pinned forums aggregated in a single feed request. */
    const val DEFAULT_MAX_FORUMS: Int = 6

    /** One pinned forum's page response used by [mergePage]. */
    data class ForumPageResult(
        val forum: LikedForum,
        val page: Int,
        val threads: List<ThreadItem>,
        val hasMore: Boolean,
    )

    data class MergeResult(
        val threads: List<ThreadItem>,
        val failedForumCount: Int,
        val hasMore: Boolean,
    )

    /**
     * Picks up to [maxCount] distinct pinned forums to aggregate, preserving the user's pin order.
     */
    fun selectAggregateForums(
        pinnedForums: List<LikedForum>,
        maxCount: Int = DEFAULT_MAX_FORUMS,
    ): List<LikedForum> = pinnedForums
        .distinctBy { it.id }
        .take(maxCount.coerceAtLeast(0))

    /**
     * Stamps the source forum's id / name / avatar onto threads fetched from its list so cards
     * always show a tappable forum chip even when the FRS payload omits forum metadata.
     */
    fun withForumContext(
        threads: List<ThreadItem>,
        forum: LikedForum,
    ): List<ThreadItem> = threads.map { thread ->
        val (currentId, currentName, currentAvatar) = thread.simpleForum
        val name = currentName.ifBlank { forum.name }
        val avatar = currentAvatar?.takeIf { it.isNotBlank() } ?: forum.avatar.takeIf { it.isNotBlank() }
        if (currentId == forum.id && name == currentName && avatar == currentAvatar) {
            thread
        } else {
            thread.copy(simpleForum = SimpleForum(forum.id, name, avatar))
        }
    }

    /**
     * Merges one batch of per-forum fetch results (or next-page results onto [existing]):
     * - Failed forum results ([Result.failure]) are skipped without failing the whole feed.
     * - Forum-level sticky notices ([ThreadItem.isTop]) are filtered out of cross-forum mixes.
     * - Duplicate thread ids across forums and across pages are deduplicated by [ThreadItem.id].
     * - Result is ordered by last reply timestamp descending ([ThreadItem.lastTimeMill]), then id descending.
     */
    fun mergePage(
        results: List<Result<ForumPageResult>>,
        existing: List<ThreadItem> = emptyList(),
    ): MergeResult {
        val byId = LinkedHashMap<Long, ThreadItem>(existing.size * 2 + 64)
        existing.forEach { thread -> byId[thread.id] = thread }

        var failedCount = 0
        var hasMore = false

        for (result in results) {
            val pageResult = result.getOrNull()
            if (pageResult == null) {
                failedCount++
                continue
            }
            if (pageResult.hasMore) hasMore = true

            val normalized = withForumContext(pageResult.threads, pageResult.forum)
            for (thread in normalized) {
                if (thread.isTop) continue
                val prev = byId[thread.id]
                if (prev == null) {
                    byId[thread.id] = thread
                } else {
                    // Prefer whichever copy carries richer forum metadata / newer activity.
                    val richerPrev = prev.simpleForum.second.isNotBlank() &&
                        prev.simpleForum.third?.isNotBlank() == true
                    val richerNext = thread.simpleForum.second.isNotBlank() &&
                        thread.simpleForum.third?.isNotBlank() == true
                    when {
                        richerNext && !richerPrev -> byId[thread.id] = thread
                        thread.lastTimeMill > prev.lastTimeMill -> byId[thread.id] = thread.copy(
                            like = prev.like.takeIf { it.liked } ?: thread.like,
                        )
                        else -> Unit
                    }
                }
            }
        }

        val sorted = byId.values.sortedWith(
            compareByDescending<ThreadItem> { it.lastTimeMill }
                .thenByDescending { it.id }
        )

        return MergeResult(
            threads = sorted,
            failedForumCount = failedCount,
            hasMore = hasMore,
        )
    }
}
