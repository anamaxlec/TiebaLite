package com.huanchengfly.tieba.post.ui.page.thread

/**
 * Pure LazyColumn item-index mapping for thread jumps (search matches, cross-page floor jumps
 * and resume-reading). Mirrors the exact item order emitted by [ThreadContent]:
 *
 *   FirstPost?, Header?, (DESC only: LatestPosts..., LatestPostsTip)?,
 *   LoadPrevious?, Posts..., (ASC only: LatestPostsTip, LatestPosts...)
 */
object ThreadJumpLogic {

    data class Layout(
        val hasFirstPost: Boolean,
        val hasHeader: Boolean = true,
        val hasPrevious: Boolean = false,
        val isDescending: Boolean = false,
        val latestPostsCount: Int = 0,
    )

    /** Index of the first item in the main post list (`filteredPosts`). */
    fun postListStartIndex(layout: Layout): Int {
        var index = 0
        if (layout.hasFirstPost) index += 1
        if (layout.hasHeader) index += 1
        if (layout.isDescending && layout.latestPostsCount > 0) {
            // Latest posts plus their divider tip are rendered before LoadPrevious/Posts in DESC.
            index += layout.latestPostsCount + 1
        }
        if (layout.hasPrevious) index += 1
        return index
    }

    fun postItemIndex(layout: Layout, postIndexInList: Int): Int? {
        if (postIndexInList < 0) return null
        return postListStartIndex(layout) + postIndexInList
    }

    fun searchMatchItemIndex(
        layout: Layout,
        isFirstPost: Boolean,
        postIndexInFilteredPosts: Int?,
    ): Int? {
        if (isFirstPost) {
            return if (layout.hasFirstPost) 0 else null
        }
        val postIndex = postIndexInFilteredPosts ?: return null
        return postItemIndex(layout, postIndex)
    }
}
