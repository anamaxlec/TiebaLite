package com.huanchengfly.tieba.post.ui.animation

import com.huanchengfly.tieba.post.core.ui.animation.HeroTransitionCoordinator
import com.huanchengfly.tieba.post.core.ui.animation.HeroTransitionKeys
import com.huanchengfly.tieba.post.ui.ForumAvatarSharedBoundsKey
import com.huanchengfly.tieba.post.ui.page.user.UserAvatarSharedBoundsKey
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class HeroTransitionKeysTest {

    @Test
    fun sameForumAcrossPinnedPillAndMultipleFeedCardsProducesUniqueKeys() {
        val forumId = 1001L
        val forumName = "steam"
        val keys = listOf(
            HeroTransitionKeys.pinnedForum(forumId, forumName),
            HeroTransitionKeys.feedForum("home_aggregate", threadId = 10L, forumName = forumName),
            HeroTransitionKeys.feedForum("home_aggregate", threadId = 11L, forumName = forumName),
            HeroTransitionKeys.feedForum("home_concern", threadId = 10L, forumName = forumName),
            HeroTransitionKeys.feedForum("home_hot", threadId = 10L, forumName = forumName),
            HeroTransitionKeys.threadForum(threadId = 10L, forumName = forumName),
            HeroTransitionKeys.searchForum("exact", forumId = forumId, index = 0),
            HeroTransitionKeys.searchForum("fuzzy", forumId = forumId, index = 0),
            HeroTransitionKeys.searchForum("sug", forumId = forumId, index = 0),
            HeroTransitionKeys.historyForum(id = forumId, index = 0),
            HeroTransitionKeys.searchThreadForum(listKey = "item_1", forumName = forumName),
        )
        assertEquals("Every visible instance of the same forum must have a unique key", keys.size, keys.toSet().size)
    }

    @Test
    fun sameUserAcrossMultiplePostsSubPostsAndFeedsProducesUniqueKeys() {
        val uid = 42L
        val keys = listOf(
            HeroTransitionKeys.feedUser("home_aggregate", threadId = 1L, uid = uid),
            HeroTransitionKeys.feedUser("home_aggregate", threadId = 2L, uid = uid),
            HeroTransitionKeys.feedUser("home_concern", threadId = 1L, uid = uid),
            HeroTransitionKeys.feedUser("home_hot", threadId = 1L, uid = uid),
            HeroTransitionKeys.postUser(postId = 100L, uid = uid),
            HeroTransitionKeys.postUser(postId = 101L, uid = uid),
            HeroTransitionKeys.subPostUser(subPostId = 100L, uid = uid),
            HeroTransitionKeys.subPostUser(subPostId = 101L, uid = uid),
            HeroTransitionKeys.searchUser(uid = uid, index = -1),
            HeroTransitionKeys.searchUser(uid = uid, index = 0),
            HeroTransitionKeys.historyUser(uid = uid, index = 0),
            HeroTransitionKeys.searchThreadUser(listKey = "item_1", uid = uid),
        )
        assertEquals("Every visible instance of the same user must have a unique key", keys.size, keys.toSet().size)
    }

    @Test
    fun sharedBoundsKeysUseDelimiterToPreventConcatenationCollisions() {
        assertNotEquals(
            ForumAvatarSharedBoundsKey("ab", "c"),
            ForumAvatarSharedBoundsKey("a", "bc"),
        )
        assertNotEquals(
            UserAvatarSharedBoundsKey(12L, "3"),
            UserAvatarSharedBoundsKey(1L, "23"),
        )
    }

    @Test
    fun coordinatorAllowsOnlyOneActiveForumAndOneActiveUserAtATime() {
        val coordinator = HeroTransitionCoordinator()
        val pillKey = HeroTransitionKeys.pinnedForum(1001L, "steam")
        val card1Key = HeroTransitionKeys.feedForum("home_aggregate", 10L, "steam")
        val card2Key = HeroTransitionKeys.feedForum("home_aggregate", 11L, "steam")

        assertFalse(coordinator.isForumActive(pillKey))
        assertFalse(coordinator.isForumActive(card1Key))

        coordinator.activateForum(pillKey)
        assertTrue(coordinator.isForumActive(pillKey))
        assertFalse(coordinator.isForumActive(card1Key))
        assertFalse(coordinator.isForumActive(card2Key))

        coordinator.activateForum(card1Key)
        assertFalse(coordinator.isForumActive(pillKey))
        assertTrue(coordinator.isForumActive(card1Key))
        assertFalse(coordinator.isForumActive(card2Key))

        coordinator.clearForumIfIdle(null)
        assertNull(coordinator.activeForumKey)
        assertFalse(coordinator.isForumActive(card1Key))

        val userA = HeroTransitionKeys.postUser(1L, 99L)
        val userB = HeroTransitionKeys.postUser(2L, 99L)
        coordinator.activateUser(userA)
        assertTrue(coordinator.isUserActive(userA))
        assertFalse(coordinator.isUserActive(userB))
        coordinator.clearUserIfIdle(null)
        assertNull(coordinator.activeUserKey)
    }
}
