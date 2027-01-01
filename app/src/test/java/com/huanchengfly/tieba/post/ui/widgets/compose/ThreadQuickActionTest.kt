package com.huanchengfly.tieba.post.ui.widgets.compose

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.huanchengfly.tieba.post.core.database.model.BlockForum
import com.huanchengfly.tieba.post.core.database.model.BlockUser
import com.huanchengfly.tieba.post.repository.BlockRepository
import com.huanchengfly.tieba.post.repository.HistoryRepository
import com.huanchengfly.tieba.post.ui.models.Author
import com.huanchengfly.tieba.post.ui.models.ThreadItem
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ThreadQuickActionTest {

    private val mainDispatcher = UnconfinedTestDispatcher()

    private fun thread(
        id: Long = 1L,
        title: String = "【求助】这个手机壳哪里买？求推荐",
        contentText: String? = "今天在测试吧看到一个新出的手机壳，质感不错，想问问大家",
        forumName: String = "测试吧",
        authorName: String = "张三",
        authorId: Long = 99L,
    ) = ThreadItem(
        id = id,
        author = Author(id = authorId, name = authorName, avatarUrl = ""),
        title = title,
        lastTimeMill = 0L,
        content = contentText?.let { androidx.compose.ui.text.AnnotatedString(it) },
        simpleForum = Triple(7L, forumName, null),
    )

    @Before
    fun setUp() {
        Dispatchers.setMain(mainDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun normalizeForumNameTrimsAndStripsTrailingBa() {
        assertEquals("测试", ThreadQuickActionLogic.normalizeForumName(" 测试吧 "))
        assertEquals("测试", ThreadQuickActionLogic.normalizeForumName("测试"))
        assertEquals("吧", ThreadQuickActionLogic.normalizeForumName("吧"))
        assertEquals("", ThreadQuickActionLogic.normalizeForumName("   "))
    }

    @Test
    fun normalizeKeywordTrimsRemovesControlCharsAndRejectsBlank() {
        assertEquals("手机壳", ThreadQuickActionLogic.normalizeKeyword("  手机壳 \n"))
        assertEquals("abc", ThreadQuickActionLogic.normalizeKeyword("a\u0000b\u0007c"))
        assertNull(ThreadQuickActionLogic.normalizeKeyword("   "))
        assertNull(ThreadQuickActionLogic.normalizeKeyword("\u0001\u0002"))
    }

    @Test
    fun suggestKeywordsExtractsCleanDistinctCandidatesFromTitleAndContent() {
        val suggestions = ThreadQuickActionLogic.suggestKeywords(thread())
        assertEquals("求助", suggestions.first())
        assertTrue(suggestions.contains("质感不错"))
        assertTrue(suggestions.contains("想问问大家"))
        assertTrue(suggestions.size <= 8)
        assertEquals(suggestions.size, suggestions.distinct().size)
        // Single-character segments are filtered out.
        assertFalse(suggestions.any { it.length < 2 })
    }

    @Test
    fun extractKeywordCandidatesHandlesBlankInputAndLimit() {
        assertTrue(ThreadQuickActionLogic.extractKeywordCandidates(null).isEmpty())
        assertTrue(ThreadQuickActionLogic.extractKeywordCandidates("   ").isEmpty())
        val limited = ThreadQuickActionLogic.extractKeywordCandidates("alpha beta gamma delta", limit = 2)
        assertEquals(listOf("alpha", "beta"), limited)
    }

    @Test
    fun ruleMatchesForumAuthorAndKeywordCaseInsensitively() {
        val target = thread()
        assertTrue(
            ThreadQuickActionLogic.ruleMatches(
                ThreadBlockRule.Forum("测试"),
                target,
            )
        )
        assertFalse(
            ThreadQuickActionLogic.ruleMatches(
                ThreadBlockRule.Forum("其他吧"),
                target,
            )
        )
        assertTrue(ThreadQuickActionLogic.ruleMatches(ThreadBlockRule.Author(99L), target))
        assertFalse(ThreadQuickActionLogic.ruleMatches(ThreadBlockRule.Author(100L), target))
        assertTrue(ThreadQuickActionLogic.ruleMatches(ThreadBlockRule.Keyword("手机壳"), target))
        assertTrue(ThreadQuickActionLogic.ruleMatches(ThreadBlockRule.Keyword("质感"), target))
        assertFalse(ThreadQuickActionLogic.ruleMatches(ThreadBlockRule.Keyword("不存在"), target))

        val latin = thread(title = "New Phone Case Review", contentText = null)
        assertTrue(ThreadQuickActionLogic.ruleMatches(ThreadBlockRule.Keyword("phone case"), latin))
        assertFalse(ThreadQuickActionLogic.ruleMatches(ThreadBlockRule.Keyword(""), latin))
    }

    @Test
    fun blockAuthorRejectsNonPositiveUidAndKeywordRuleMatchesNormalizedText() {
        val blockRepo = mockk<BlockRepository>(relaxed = true)
        val historyRepo = mockk<HistoryRepository>(relaxed = true)
        val vm = ThreadQuickActionViewModel(blockRepo, historyRepo)

        var callbackInvoked = false
        vm.blockAuthor(thread(authorId = 0L)) { callbackInvoked = true }
        vm.blockAuthor(thread(authorId = -1L)) { callbackInvoked = true }
        assertFalse(callbackInvoked)
        coVerify(exactly = 0) { blockRepo.upsertUser(any()) }

        val normalizedKeyword = ThreadQuickActionLogic.normalizeKeyword("手\u0000机\u0007壳")
        assertEquals("手机壳", normalizedKeyword)
        assertTrue(
            ThreadQuickActionLogic.ruleMatches(
                ThreadBlockRule.Keyword(normalizedKeyword!!),
                thread(title = "手机壳推荐", contentText = null),
            )
        )
        assertFalse(ThreadQuickActionLogic.ruleMatches(ThreadBlockRule.Author(0L), thread(authorId = 0L)))
    }

    @Test
    fun viewModelBlockActionsCallRepositoriesAndInvokeCallbacks() {
        val blockRepo = mockk<BlockRepository>(relaxed = true)
        val historyRepo = mockk<HistoryRepository>(relaxed = true)
        val vm = ThreadQuickActionViewModel(blockRepo, historyRepo)
        val target = thread()

        var forumRule: ThreadBlockRule.Forum? = null
        vm.blockForum(target) { forumRule = it }
        assertEquals(ThreadBlockRule.Forum("测试"), forumRule)
        coVerify { blockRepo.upsertForum(BlockForum("测试")) }

        var authorRule: ThreadBlockRule.Author? = null
        vm.blockAuthor(target) { authorRule = it }
        assertEquals(ThreadBlockRule.Author(99L), authorRule)
        coVerify { blockRepo.upsertUser(BlockUser(uid = 99L, name = "张三", whitelisted = false)) }

        var keywordRule: ThreadBlockRule.Keyword? = null
        vm.blockKeyword(" 手机壳 ") { keywordRule = it }
        assertEquals(ThreadBlockRule.Keyword("手机壳"), keywordRule)
        coVerify { blockRepo.addKeyword("手机壳", isRegex = false, whitelisted = false) }

        var blankCalled = false
        vm.blockKeyword("   ") { blankCalled = true }
        assertFalse(blankCalled)

        var markDone = false
        vm.markRead(target) { markDone = true }
        assertTrue(markDone)
        coVerify { historyRepo.markThreadRead(target) }

        var clearDone = false
        vm.clearRead(target) { clearDone = true }
        assertTrue(clearDone)
        coVerify { historyRepo.clearThreadRead(1L) }
    }


}
