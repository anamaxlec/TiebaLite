package com.huanchengfly.tieba.post.ui.page.thread

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ThreadJumpLogicTest {

    private fun layout(
        hasFirstPost: Boolean,
        hasHeader: Boolean = true,
        hasPrevious: Boolean = false,
        isDescending: Boolean = false,
        latestPostsCount: Int = 0,
    ) = ThreadJumpLogic.Layout(
        hasFirstPost = hasFirstPost,
        hasHeader = hasHeader,
        hasPrevious = hasPrevious,
        isDescending = isDescending,
        latestPostsCount = latestPostsCount,
    )

    @Test
    fun onlyAuthorWithoutFirstPostSkipsFirstPostOffsetInAscendingMode() {
        // Header(0), Post(1), Post(2) ...
        val noPrev = layout(hasFirstPost = false, hasPrevious = false)
        assertEquals(1, ThreadJumpLogic.postListStartIndex(noPrev))
        assertEquals(1, ThreadJumpLogic.postItemIndex(noPrev, 0))
        assertEquals(3, ThreadJumpLogic.postItemIndex(noPrev, 2))

        // Header(0), LoadPrevious(1), Post(2) ...
        val withPrev = layout(hasFirstPost = false, hasPrevious = true)
        assertEquals(2, ThreadJumpLogic.postListStartIndex(withPrev))
        assertEquals(2, ThreadJumpLogic.postItemIndex(withPrev, 0))
        assertEquals(4, ThreadJumpLogic.postItemIndex(withPrev, 2))
    }

    @Test
    fun onlyAuthorKeepingFirstPostIncludesFirstPostInAscendingMode() {
        // FirstPost(0), Header(1), Post(2) ...
        val noPrev = layout(hasFirstPost = true, hasPrevious = false)
        assertEquals(0, ThreadJumpLogic.searchMatchItemIndex(noPrev, isFirstPost = true, postIndexInFilteredPosts = null))
        assertEquals(2, ThreadJumpLogic.postItemIndex(noPrev, 0))

        // FirstPost(0), Header(1), LoadPrevious(2), Post(3) ...
        val withPrev = layout(hasFirstPost = true, hasPrevious = true)
        assertEquals(0, ThreadJumpLogic.searchMatchItemIndex(withPrev, isFirstPost = true, postIndexInFilteredPosts = null))
        assertEquals(3, ThreadJumpLogic.postItemIndex(withPrev, 0))
        assertEquals(5, ThreadJumpLogic.postItemIndex(withPrev, 2))
    }

    @Test
    fun descendingModeCountsLatestPostsAndTipBeforeMainPosts() {
        // FirstPost(0), Header(1), Latest(2,3), Tip(4), LoadPrevious(5), Post(6) ...
        val withFirst = layout(
            hasFirstPost = true,
            hasPrevious = true,
            isDescending = true,
            latestPostsCount = 2,
        )
        assertEquals(6, ThreadJumpLogic.postListStartIndex(withFirst))
        assertEquals(6, ThreadJumpLogic.postItemIndex(withFirst, 0))
        assertEquals(0, ThreadJumpLogic.searchMatchItemIndex(withFirst, isFirstPost = true, postIndexInFilteredPosts = null))

        // onlyAuthor removed FirstPost: Header(0), Latest(1,2,3), Tip(4), Post(5) ...
        val withoutFirst = layout(
            hasFirstPost = false,
            hasPrevious = false,
            isDescending = true,
            latestPostsCount = 3,
        )
        assertEquals(5, ThreadJumpLogic.postListStartIndex(withoutFirst))
        assertEquals(5, ThreadJumpLogic.postItemIndex(withoutFirst, 0))
        assertEquals(6, ThreadJumpLogic.postItemIndex(withoutFirst, 1))
    }

    @Test
    fun ascendingLatestPostsAtBottomDoNotShiftMainPosts() {
        val layout = layout(
            hasFirstPost = false,
            hasPrevious = true,
            isDescending = false,
            latestPostsCount = 4,
        )
        assertEquals(2, ThreadJumpLogic.postListStartIndex(layout))
        assertEquals(2, ThreadJumpLogic.postItemIndex(layout, 0))
    }

    @Test
    fun searchMatchWithFilteredOutFirstPostNeverMapsToTop() {
        val layout = layout(hasFirstPost = false, hasPrevious = true, isDescending = true, latestPostsCount = 1)
        // Invalid match marked as first post when first post is filtered out must not jump to 0.
        assertNull(ThreadJumpLogic.searchMatchItemIndex(layout, isFirstPost = true, postIndexInFilteredPosts = null))
        // Actual filtered reply maps after chrome items instead of header/top.
        assertEquals(4, ThreadJumpLogic.searchMatchItemIndex(layout, isFirstPost = false, postIndexInFilteredPosts = 0))
        assertNull(ThreadJumpLogic.searchMatchItemIndex(layout, isFirstPost = false, postIndexInFilteredPosts = -1))
        assertNull(ThreadJumpLogic.searchMatchItemIndex(layout, isFirstPost = false, postIndexInFilteredPosts = null))
    }

    @Test
    fun missingHeaderShiftsEverythingUpByOne() {
        val layout = layout(hasFirstPost = true, hasHeader = false, hasPrevious = true)
        assertEquals(0, ThreadJumpLogic.searchMatchItemIndex(layout, isFirstPost = true, postIndexInFilteredPosts = null))
        assertEquals(2, ThreadJumpLogic.postItemIndex(layout, 0))
    }
}
