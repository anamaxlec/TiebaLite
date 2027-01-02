package com.huanchengfly.tieba.post.ui.page.forum

/**
 * Pure decision helpers shared by the forum thread list pages (`ForumThreadListPage` /
 * `GeneralTabListPage`) so the pull-to-refresh indicator and the centered loading screen
 * never show at the same time.
 */
object ForumListRefreshLogic {

    /**
     * The centered loading ball inside `StateScreen` is only for the very first load when the
     * list is still empty. Once items exist, refreshes/sort switches keep the old list visible
     * and only the top pull-to-refresh indicator spins.
     */
    fun showCenterLoading(isRefreshing: Boolean, hasItems: Boolean): Boolean = isRefreshing && !hasItems

    /**
     * The top pull-to-refresh indicator is only drawn while there is content underneath it.
     * During the first empty load `PullToRefreshBox` is disabled and `StateScreen` shows the
     * centered loading ball instead.
     */
    fun showPullRefreshIndicator(isRefreshing: Boolean, hasItems: Boolean): Boolean = isRefreshing && hasItems

    /** Only jump back to the top after a sort switch when the list actually scrolled away. */
    fun shouldScrollToTop(firstVisibleItemIndex: Int, firstVisibleItemScrollOffset: Int): Boolean =
        firstVisibleItemIndex > 0 || firstVisibleItemScrollOffset > 0
}
