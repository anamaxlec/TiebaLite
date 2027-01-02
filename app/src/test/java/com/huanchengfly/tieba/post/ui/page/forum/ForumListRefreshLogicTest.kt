package com.huanchengfly.tieba.post.ui.page.forum

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ForumListRefreshLogicTest {

    @Test
    fun initialEmptyLoadShowsOnlyCenterLoadingBall() {
        // No threads yet + refreshing: centered ball in StateScreen, pull-to-refresh disabled/hidden.
        assertTrue(ForumListRefreshLogic.showCenterLoading(isRefreshing = true, hasItems = false))
        assertFalse(ForumListRefreshLogic.showPullRefreshIndicator(isRefreshing = true, hasItems = false))
    }

    @Test
    fun refreshWithExistingThreadsShowsOnlyTopIndicator() {
        // Existing list stays visible: only the top PullToRefreshBox ball spins, never both.
        assertFalse(ForumListRefreshLogic.showCenterLoading(isRefreshing = true, hasItems = true))
        assertTrue(ForumListRefreshLogic.showPullRefreshIndicator(isRefreshing = true, hasItems = true))
    }

    @Test
    fun idleNeverShowsAnyLoadingBall() {
        assertFalse(ForumListRefreshLogic.showCenterLoading(isRefreshing = false, hasItems = false))
        assertFalse(ForumListRefreshLogic.showCenterLoading(isRefreshing = false, hasItems = true))
        assertFalse(ForumListRefreshLogic.showPullRefreshIndicator(isRefreshing = false, hasItems = false))
        assertFalse(ForumListRefreshLogic.showPullRefreshIndicator(isRefreshing = false, hasItems = true))
    }

    @Test
    fun centerLoadingAndTopIndicatorAreMutuallyExclusive() {
        for (isRefreshing in listOf(false, true)) {
            for (hasItems in listOf(false, true)) {
                val center = ForumListRefreshLogic.showCenterLoading(isRefreshing, hasItems)
                val top = ForumListRefreshLogic.showPullRefreshIndicator(isRefreshing, hasItems)
                assertFalse("Both loading balls visible at once", center && top)
            }
        }
    }

    @Test
    fun shouldScrollToTopOnlyWhenListScrolledAway() {
        assertFalse(ForumListRefreshLogic.shouldScrollToTop(0, 0))
        assertTrue(ForumListRefreshLogic.shouldScrollToTop(1, 0))
        assertTrue(ForumListRefreshLogic.shouldScrollToTop(0, 12))
    }
}
