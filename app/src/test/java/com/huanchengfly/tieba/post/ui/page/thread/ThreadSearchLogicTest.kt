package com.huanchengfly.tieba.post.ui.page.thread

import com.huanchengfly.tieba.post.ui.models.Author
import com.huanchengfly.tieba.post.ui.models.LikeZero
import com.huanchengfly.tieba.post.ui.models.PostData
import com.huanchengfly.tieba.post.ui.models.SubPostItemData
import com.huanchengfly.tieba.post.ui.models.UserData
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ThreadSearchLogicTest {

    private fun user(id: Long, name: String, nameShow: String = name) = UserData(
        id = id,
        name = name,
        nameShow = nameShow,
        showBothName = false,
        avatarUrl = "",
        portrait = "",
        ip = "",
        levelId = 1,
        bawuType = null,
        isLz = false,
    )

    private fun post(
        id: Long,
        floor: Int,
        author: UserData,
        text: String,
        subPosts: List<SubPostItemData>? = null,
    ): PostData = PostData(
        id = id,
        author = author,
        floor = floor,
        title = null,
        time = 0L,
        like = LikeZero,
        blocked = false,
        plainText = text,
        contentRenders = emptyList(),
        subPosts = subPosts,
        subPostNumber = subPosts?.size ?: 0,
    )

    private fun subPost(id: Long, author: UserData, text: String) = SubPostItemData(
        author = author,
        id = id,
        blocked = false,
        time = 0L,
        like = LikeZero,
        plainText = text,
    )

    @Test
    fun findsMatchesCaseInsensitivelyAcrossFloorsAndSubPostsInOrder() {
        val alice = user(1, "Alice")
        val bob = user(2, "Bob")
        val first = post(1, 1, alice, "Hello Android world")
        val post2 = post(2, 2, bob, "No hit here", listOf(subPost(20, alice, "android sub reply")))
        val post3 = post(3, 3, bob, "ANDROID again")

        val matches = ThreadSearchLogic.findMatches(first, listOf(post2, post3), "  android ")

        assertEquals(3, matches.size)
        assertTrue(matches[0].isFirstPost)
        assertEquals(1L, matches[0].postId)
        assertEquals(2L, matches[1].postId)
        assertEquals(20L, matches[1].subPostId)
        assertEquals(3L, matches[2].postId)
        assertEquals(null, matches[2].subPostId)
        matches.forEach { match ->
            val highlighted = match.snippet.substring(match.highlightStart, match.highlightEnd)
            assertEquals("android", highlighted.lowercase())
        }
    }

    @Test
    fun blankQueryReturnsNoMatchesAndSnippetHandlesShortText() {
        val alice = user(1, "Alice")
        val p = post(1, 1, alice, "abc")
        assertTrue(ThreadSearchLogic.findMatches(p, emptyList(), "").isEmpty())
        assertTrue(ThreadSearchLogic.findMatches(p, emptyList(), "   ").isEmpty())

        val match = ThreadSearchLogic.findMatches(p, emptyList(), "b").single()
        assertEquals("abc", match.snippet)
        assertEquals(1, match.highlightStart)
        assertEquals(2, match.highlightEnd)
    }

    @Test
    fun longTextSnippetIsTrimmedWithEllipsisAroundMatch() {
        val alice = user(1, "Alice")
        val text = "x".repeat(80) + "keyword" + "y".repeat(80)
        val p = post(1, 1, alice, text)
        val match = ThreadSearchLogic.findMatches(p, emptyList(), "keyword").single()
        assertEquals("keyword", match.snippet.substring(match.highlightStart, match.highlightEnd))
        assertTrue(match.snippet.startsWith("…"))
        assertTrue(match.snippet.endsWith("…"))
        assertTrue(match.snippet.length < text.length)
    }

    @Test
    fun matchNavigationWrapsAndHandlesEmpty() {
        assertEquals(-1, ThreadSearchLogic.nextMatchIndex(0, 0))
        assertEquals(-1, ThreadSearchLogic.previousMatchIndex(0, 0))

        assertEquals(0, ThreadSearchLogic.nextMatchIndex(-1, 4))
        assertEquals(3, ThreadSearchLogic.previousMatchIndex(-1, 4))
        assertEquals(1, ThreadSearchLogic.nextMatchIndex(0, 4))
        assertEquals(0, ThreadSearchLogic.nextMatchIndex(3, 4))
        assertEquals(3, ThreadSearchLogic.previousMatchIndex(0, 4))
        assertEquals(2, ThreadSearchLogic.previousMatchIndex(3, 4))
        assertEquals(-1, ThreadSearchLogic.clampIndex(2, 0))
        assertEquals(1, ThreadSearchLogic.clampIndex(99, 2))
    }

    @Test
    fun onlyAuthorSelectClearsSeeLzAndReloadsOnlyWhenNeeded() {
        // Selecting from normal state: no reload needed (client-side filter on loaded floors).
        val fromNormal = ThreadFilterLogic.selectOnlyAuthor(OnlyAuthorFilter(), false, 42L, "Bob")
        assertFalse(fromNormal.seeLz)
        assertEquals(42L, fromNormal.onlyAuthor.authorId)
        assertEquals("Bob", fromNormal.onlyAuthor.authorName)
        assertFalse(fromNormal.requiresReload)

        // Selecting while seeLz is on: mutual exclusion turns seeLz off and requests a reload.
        val fromSeeLz = ThreadFilterLogic.selectOnlyAuthor(OnlyAuthorFilter(), true, 42L, "Bob")
        assertFalse(fromSeeLz.seeLz)
        assertEquals(42L, fromSeeLz.onlyAuthor.authorId)
        assertTrue(fromSeeLz.requiresReload)

        // Selecting the same author toggles the filter off.
        val toggledOff = ThreadFilterLogic.selectOnlyAuthor(fromNormal.onlyAuthor, false, 42L, "Bob")
        assertFalse(toggledOff.onlyAuthor.isActive)
        assertFalse(toggledOff.seeLz)

        // Invalid author ids are ignored.
        val invalid = ThreadFilterLogic.selectOnlyAuthor(fromNormal.onlyAuthor, false, 0L, null)
        assertEquals(fromNormal.onlyAuthor, invalid.onlyAuthor)

        // Enabling seeLz clears only-author filter.
        val seeLzOn = ThreadFilterLogic.toggleSeeLz(fromNormal.onlyAuthor, false)
        assertTrue(seeLzOn.seeLz)
        assertFalse(seeLzOn.onlyAuthor.isActive)

        // Clearing only-author keeps seeLz untouched.
        val cleared = ThreadFilterLogic.clearOnlyAuthor(false)
        assertFalse(cleared.onlyAuthor.isActive)
        assertFalse(cleared.seeLz)
    }

    @Test
    fun filterPostsAndFirstPostKeepOnlySelectedAuthor() {
        val alice = user(1, "Alice")
        val bob = user(2, "Bob")
        val first = post(1, 1, alice, "op")
        val p2 = post(2, 2, bob, "bob 1")
        val p3 = post(3, 3, alice, "alice 2")
        val p4 = post(4, 4, bob, "bob 2")

        val onlyBob = ThreadFilterLogic.filterPosts(listOf(p2, p3, p4), bob.id)
        assertEquals(listOf(p2, p4), onlyBob)
        assertEquals(null, ThreadFilterLogic.filterFirstPost(first, bob.id))
        assertEquals(first, ThreadFilterLogic.filterFirstPost(first, alice.id))

        // No filter returns the exact same list / first post.
        assertEquals(listOf(p2, p3, p4), ThreadFilterLogic.filterPosts(listOf(p2, p3, p4), null))
        assertEquals(first, ThreadFilterLogic.filterFirstPost(first, null))
    }

    @Test
    fun authorNameFallsBackToNameWhenNameShowBlank() {
        val blankShow = user(7, "nick", nameShow = "")
        assertEquals("nick", ThreadFilterLogic.authorName(blankShow))
        val withShow = user(7, "nick", nameShow = "nickShow")
        assertEquals("nickShow", ThreadFilterLogic.authorName(withShow))
    }
}
