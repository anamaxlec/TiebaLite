package com.huanchengfly.tieba.post.ui.page.main.home

/**
 * Pure Kotlin source-plan & multi-source interleaving engine for Home's 聚合 feed.
 *
 * Free of Android / Compose dependencies so every rule (source priority, interleaving anti-domination,
 * global `threadId` dedupe, `isTop` filtering, partial source failure tolerance and incremental
 * pagination) is unit-testable on the JVM.
 */
object AggregateFeedMerger {

    const val MAX_FALLBACK_FORUMS = 8
    const val MAX_CONSECUTIVE_PER_FORUM = 2

    data class SourceForum(
        val id: Long,
        val name: String,
        val avatar: String = "",
        val level: Int = 0,
    )

    sealed interface SourcePlan {
        /** Priority 1: logged in with pinned forums. */
        data class Pinned(override val forums: List<SourceForum>) : SourcePlan

        /** Priority 2: logged in without pinned -> top 6~8 followed forums + guide banner. */
        data class FollowedFallback(override val forums: List<SourceForum>) : SourcePlan

        /** Priority 3: guest -> recent forum_history. */
        data class RecentHistory(override val forums: List<SourceForum>) : SourcePlan

        /** Guest with empty history -> clean native guide card, never official recommendation feed. */
        data object GuestEmpty : SourcePlan

        val forums: List<SourceForum>
            get() = when (this) {
                is Pinned -> this.forums
                is FollowedFallback -> this.forums
                is RecentHistory -> this.forums
                GuestEmpty -> emptyList()
            }

        /** Stable identity for equality checks on source identity. */
        fun sourceKey(): String = when (this) {
            is Pinned -> "pinned:" + this.forums.joinToString(",") { it.name }
            is FollowedFallback -> "followed:" + this.forums.joinToString(",") { it.name }
            is RecentHistory -> "history:" + this.forums.joinToString(",") { it.name }
            GuestEmpty -> "guest_empty"
        }
    }

    fun parseLevel(level: String): Int = level.filter(Char::isDigit).toIntOrNull() ?: 0

    /** Applies the user's manually excluded forum set to a source plan. */
    fun SourcePlan.withExcludedForums(excludedForums: Set<String>): SourcePlan {
        if (excludedForums.isEmpty()) return this
        return when (this) {
            is SourcePlan.Pinned -> copy(forums = forums.filterNot { it.name in excludedForums })
            is SourcePlan.FollowedFallback -> copy(forums = forums.filterNot { it.name in excludedForums })
            is SourcePlan.RecentHistory -> copy(forums = forums.filterNot { it.name in excludedForums })
            SourcePlan.GuestEmpty -> this
        }
    }

    /**
     * Applies per-forum anti-domination caps while preserving the existing order:
     * - [maxItemsPerForum] hard-caps how many items a single forum may contribute (0 = unlimited).
     * - [maxSharePercent] caps a forum's share of the feed (1..99; 0 = unlimited), with a floor of 1
     *   item so a single-forum feed never disappears entirely.
     */
    fun <T> applyFeedLimits(
        items: List<T>,
        maxItemsPerForum: Int,
        maxSharePercent: Int,
        forumKeySelector: (T) -> Any,
    ): List<T> {
        if (items.isEmpty()) return items
        if (maxItemsPerForum <= 0 && maxSharePercent <= 0) return items
        val total = items.size
        val shareLimit = if (maxSharePercent in 1..99) {
            kotlin.math.ceil(total * maxSharePercent / 100.0).toInt().coerceAtLeast(1)
        } else {
            Int.MAX_VALUE
        }
        val allowed = minOf(
            if (maxItemsPerForum > 0) maxItemsPerForum else Int.MAX_VALUE,
            shareLimit,
        )
        val counts = HashMap<Any, Int>()
        return items.filter { item ->
            val key = forumKeySelector(item)
            val count = counts[key] ?: 0
            if (count < allowed) {
                counts[key] = count + 1
                true
            } else {
                false
            }
        }
    }

    fun selectSourcePlan(
        isLoggedIn: Boolean,
        pinned: List<SourceForum>,
        liked: List<SourceForum>,
        recent: List<SourceForum>,
        maxFallback: Int = MAX_FALLBACK_FORUMS,
    ): SourcePlan {
        val cleanPinned = pinned.filter { it.name.isNotBlank() }.distinctBy { it.name }
        if (isLoggedIn && cleanPinned.isNotEmpty()) {
            return SourcePlan.Pinned(cleanPinned)
        }
        if (isLoggedIn) {
            val cleanLiked = liked
                .filter { it.name.isNotBlank() }
                .sortedWith(compareByDescending<SourceForum> { it.level }.thenBy { it.name })
                .distinctBy { it.name }
                .take(maxFallback)
            if (cleanLiked.isNotEmpty()) return SourcePlan.FollowedFallback(cleanLiked)

            val cleanRecent = recent
                .filter { it.name.isNotBlank() }
                .distinctBy { it.name }
                .take(maxFallback)
            if (cleanRecent.isNotEmpty()) return SourcePlan.FollowedFallback(cleanRecent)
            return SourcePlan.FollowedFallback(emptyList())
        }
        val cleanRecent = recent
            .filter { it.name.isNotBlank() }
            .distinctBy { it.name }
            .take(maxFallback)
        return if (cleanRecent.isNotEmpty()) SourcePlan.RecentHistory(cleanRecent) else SourcePlan.GuestEmpty
    }

    /** Per-forum cursor used for incremental load-more pagination. */
    data class ForumCursor(
        val forumName: String,
        val nextPage: Int = 1,
        val hasMore: Boolean = true,
    )

    data class MergeResult<T>(
        val items: List<T>,
        val newThreadIds: Set<Long>,
    )

    /**
     * Merges fresh per-forum batches into the existing [existing] timeline:
     * - skips null / failed forum batches silently
     * - filters pure pinned forum announcements (`isPinned(item) == true`)
     * - global `threadId` dedupe (against [excludedIds], prior [existing] and within the batch itself)
     * - sorts by [timeSelector] descending, then interleaves with at most [maxRun] consecutive items
     *   from the same forum (falls back to any remaining item when every remaining item belongs to the
     *   last forum so NO items are ever dropped).
     *
     * Existing prefix items keep their relative order for pagination append stability.
     */
    fun <T> mergeBatch(
        batches: List<List<T>?>,
        existing: List<T> = emptyList(),
        excludedIds: Set<Long> = emptySet(),
        idSelector: (T) -> Long,
        forumKeySelector: (T) -> Any,
        timeSelector: (T) -> Long,
        isPinned: (T) -> Boolean,
        maxRun: Int = MAX_CONSECUTIVE_PER_FORUM,
        preserveExistingPrefix: Boolean = existing.isNotEmpty(),
    ): MergeResult<T> {
        val seen = HashSet<Long>(excludedIds)
        val base = ArrayList<T>()
        existing.forEach { item ->
            val id = idSelector(item)
            if (!isPinned(item) && seen.add(id)) base.add(item)
        }

        val fresh = ArrayList<T>()
        batches.forEach { batch ->
            batch.orEmpty().forEach { item ->
                val id = idSelector(item)
                if (isPinned(item)) return@forEach
                if (seen.add(id)) fresh.add(item)
            }
        }

        val interleavedFresh = interleaveByTime(
            items = fresh,
            forumKeySelector = forumKeySelector,
            timeSelector = timeSelector,
            maxRun = maxRun,
        )

        val result = if (preserveExistingPrefix) {
            // For pagination, only append fresh pages and keep existing prefix untouched.
            base + interleavedFresh
        } else {
            // First-page refresh: re-interleave base + fresh together for global recency balance.
            interleaveByTime(
                items = base + fresh.distinctBy { idSelector(it) },
                forumKeySelector = forumKeySelector,
                timeSelector = timeSelector,
                maxRun = maxRun,
            )
        }
        val resultIds = result.mapTo(HashSet()) { idSelector(it) }
        return MergeResult(items = result, newThreadIds = resultIds)
    }

    /**
     * Greedy anti-domination interleave: sorts by time descending and always picks the earliest
     * remaining item whose forum differs from the previous one (or whose current consecutive run is
     * below [maxRun]); relaxes to the global earliest item only when no other forum remains.
     */
    fun <T> interleaveByTime(
        items: List<T>,
        forumKeySelector: (T) -> Any,
        timeSelector: (T) -> Long,
        maxRun: Int = MAX_CONSECUTIVE_PER_FORUM,
    ): List<T> {
        if (items.size <= 1) return items.toList()
        val remaining = items.sortedByDescending(timeSelector).toMutableList()
        val out = ArrayList<T>(items.size)
        var lastForum: Any? = null

        while (remaining.isNotEmpty()) {
            // Always prefer the earliest-timestamp item from a DIFFERENT forum so no forum can
            // dominate (runs stay <= 1 while >= 2 sources still have items, well within maxRun = 2).
            // Only when no other forum has items left do we take index 0, guaranteeing zero drops.
            val otherForumIdx = remaining.indexOfFirst { forumKeySelector(it) != lastForum }
            val chosenIndex = if (otherForumIdx >= 0) otherForumIdx else 0
            val picked = remaining.removeAt(chosenIndex)
            lastForum = forumKeySelector(picked)
            out.add(picked)
        }
        return out
    }

    /** Next page cursors from page-1 results: page 1 fetched -> next page = 2. */
    fun initialCursors(
        forums: List<SourceForum>,
        hasMoreByForum: Map<String, Boolean>,
    ): Map<String, ForumCursor> = forums.associate { forum ->
        forum.name to ForumCursor(
            forumName = forum.name,
            nextPage = 2,
            hasMore = hasMoreByForum[forum.name] ?: true,
        )
    }

    /** Page requests to execute on load-more (only forums with remaining pages). */
    fun nextPageRequests(
        cursors: Map<String, ForumCursor>,
        pinnedOrder: List<String>,
    ): List<Pair<SourceForumRequest, Int>> {
        return pinnedOrder.mapNotNull { name ->
            val cursor = cursors[name] ?: return@mapNotNull null
            if (!cursor.hasMore) null else SourceForumRequest(name) to cursor.nextPage
        }
    }

    fun advanceCursors(
        cursors: Map<String, ForumCursor>,
        pageResults: Map<String, Pair<Int, Boolean>>, // forumName -> (loadedPage, hasMore)
    ): Map<String, ForumCursor> {
        val next = cursors.toMutableMap()
        pageResults.forEach { (forumName, pair) ->
            val (loadedPage, hasMore) = pair
            next[forumName] = ForumCursor(
                forumName = forumName,
                nextPage = loadedPage + 1,
                hasMore = hasMore,
            )
        }
        return next
    }

    data class SourceForumRequest(val forumName: String)
}
