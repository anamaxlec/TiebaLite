package com.huanchengfly.tieba.post.ui.page.thread

import com.huanchengfly.tieba.post.ui.models.PostData
import com.huanchengfly.tieba.post.ui.models.UserData

/**
 * In-thread search state, pure matching/index/navigation logic.
 */
data class ThreadSearchMatch(
    val postId: Long,
    val floor: Int,
    val isFirstPost: Boolean,
    val subPostId: Long?,
    val snippet: String,
    val highlightStart: Int,
    val highlightEnd: Int,
)

object ThreadSearchLogic {
    private const val SNIPPET_RADIUS = 12

    fun normalizeQuery(query: String): String = query.trim()

    fun findMatchIndex(text: String?, query: String): Int {
        val q = normalizeQuery(query)
        if (text.isNullOrEmpty() || q.isEmpty()) return -1
        return text.indexOf(q, ignoreCase = true)
    }

    fun buildSnippet(text: String, matchStart: Int, query: String): Triple<String, Int, Int> {
        val length = text.length
        if (matchStart < 0 || matchStart >= length) return Triple(text.take(40), 0, 0)
        val matchEnd = (matchStart + query.length).coerceAtMost(length)
        val start = (matchStart - SNIPPET_RADIUS).coerceAtLeast(0)
        val end = (matchEnd + SNIPPET_RADIUS).coerceAtMost(length)
        val prefix = if (start > 0) "…" else ""
        val suffix = if (end < length) "…" else ""
        val snippet = prefix + text.substring(start, end) + suffix
        val highlightStart = prefix.length + (matchStart - start)
        val highlightEnd = highlightStart + (matchEnd - matchStart)
        return Triple(snippet, highlightStart, highlightEnd)
    }

    fun findMatches(firstPost: PostData?, posts: List<PostData>, query: String): List<ThreadSearchMatch> {
        val q = normalizeQuery(query)
        if (q.isEmpty()) return emptyList()
        val matches = ArrayList<ThreadSearchMatch>()
        fun scanPost(post: PostData, isFirstPost: Boolean) {
            val bodyIndex = findMatchIndex(post.plainText, q)
            if (bodyIndex >= 0) {
                val (snippet, hs, he) = buildSnippet(post.plainText, bodyIndex, q)
                matches += ThreadSearchMatch(
                    postId = post.id,
                    floor = post.floor,
                    isFirstPost = isFirstPost,
                    subPostId = null,
                    snippet = snippet,
                    highlightStart = hs,
                    highlightEnd = he,
                )
            }
            post.subPosts?.forEach { sub ->
                val index = findMatchIndex(sub.plainText, q)
                if (index >= 0) {
                    val (snippet, hs, he) = buildSnippet(sub.plainText, index, q)
                    matches += ThreadSearchMatch(
                        postId = post.id,
                        floor = post.floor,
                        isFirstPost = isFirstPost,
                        subPostId = sub.id,
                        snippet = snippet,
                        highlightStart = hs,
                        highlightEnd = he,
                    )
                }
            }
        }
        firstPost?.let { scanPost(it, true) }
        posts.forEach { scanPost(it, false) }
        return matches
    }

    fun nextMatchIndex(currentIndex: Int, count: Int): Int {
        if (count <= 0) return -1
        if (currentIndex < 0) return 0
        return (currentIndex.coerceIn(0, count - 1) + 1) % count
    }

    fun previousMatchIndex(currentIndex: Int, count: Int): Int {
        if (count <= 0) return -1
        if (currentIndex < 0) return count - 1
        val safe = currentIndex.coerceIn(0, count - 1)
        return if (safe == 0) count - 1 else safe - 1
    }

    fun clampIndex(index: Int, count: Int): Int =
        if (count <= 0) -1 else index.coerceIn(0, count - 1)
}

/**
 * "Only this author" client-side floor filter. Mutually exclusive with "see LZ" (which is a
 * server-side query flag), so switching clears the other side and lets the caller reload cleanly.
 */
data class OnlyAuthorFilter(
    val authorId: Long? = null,
    val authorName: String? = null,
) {
    val isActive: Boolean get() = authorId != null
}

data class ThreadFilterTransition(
    val seeLz: Boolean,
    val onlyAuthor: OnlyAuthorFilter,
    val requiresReload: Boolean,
)

object ThreadFilterLogic {
    fun selectOnlyAuthor(
        currentOnlyAuthor: OnlyAuthorFilter,
        currentSeeLz: Boolean,
        authorId: Long,
        authorName: String?,
    ): ThreadFilterTransition {
        if (authorId <= 0) {
            return ThreadFilterTransition(currentSeeLz, currentOnlyAuthor, requiresReload = false)
        }
        // Tapping the same author again toggles the filter off.
        if (currentOnlyAuthor.authorId == authorId) {
            return ThreadFilterTransition(currentSeeLz, OnlyAuthorFilter(), requiresReload = false)
        }
        return ThreadFilterTransition(
            seeLz = false,
            onlyAuthor = OnlyAuthorFilter(authorId, authorName),
            requiresReload = currentSeeLz,
        )
    }

    fun toggleSeeLz(
        currentOnlyAuthor: OnlyAuthorFilter,
        currentSeeLz: Boolean,
    ): ThreadFilterTransition = ThreadFilterTransition(
        seeLz = !currentSeeLz,
        onlyAuthor = OnlyAuthorFilter(),
        requiresReload = false,
    )

    fun clearOnlyAuthor(currentSeeLz: Boolean): ThreadFilterTransition =
        ThreadFilterTransition(currentSeeLz, OnlyAuthorFilter(), requiresReload = false)

    fun filterPosts(posts: List<PostData>, onlyAuthorId: Long?): List<PostData> =
        if (onlyAuthorId == null) posts else posts.filter { it.author.id == onlyAuthorId }

    fun filterFirstPost(firstPost: PostData?, onlyAuthorId: Long?): PostData? =
        if (onlyAuthorId == null) firstPost else firstPost?.takeIf { it.author.id == onlyAuthorId }

    fun authorName(author: UserData): String =
        author.nameShow.takeIf { it.isNotBlank() } ?: author.name
}
