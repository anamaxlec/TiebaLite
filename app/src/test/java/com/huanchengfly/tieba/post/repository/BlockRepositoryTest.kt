package com.huanchengfly.tieba.post.repository

import com.huanchengfly.tieba.post.core.database.dao.BlockDao
import com.huanchengfly.tieba.post.core.database.dao.TypedKeyword
import com.huanchengfly.tieba.post.core.database.model.BlockUser
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BlockRepositoryTest {

    @Test
    fun threeArgIsBlockedMatchesForumRuleWithOrWithoutTrailingBa() = runTest {
        val dao = mockk<BlockDao>(relaxed = true)
        every { dao.observeTypedKeywords(any()) } returns flowOf(emptyList())
        coEvery { dao.getForum("测试") } returns "测试"
        coEvery { dao.getForum("测试吧") } returns null
        coEvery { dao.getUser(any()) } returns null
        val repo = BlockRepository(dao)

        assertTrue(repo.isBlocked("测试", 99L, *arrayOf("标题", "正文")))
        assertTrue(repo.isBlocked("测试吧", 99L, *arrayOf("标题", "正文")))
    }

    @Test
    fun threeArgIsBlockedFallsBackToAuthorBlacklist() = runTest {
        val dao = mockk<BlockDao>(relaxed = true)
        every { dao.observeTypedKeywords(any()) } returns flowOf(emptyList())
        coEvery { dao.getForum("测试") } returns null
        coEvery { dao.getForum("测试吧") } returns null
        coEvery { dao.getUser(99L) } returns BlockUser(uid = 99L, name = "作者", whitelisted = false)
        val repo = BlockRepository(dao)

        assertTrue(repo.isBlocked("测试吧", 99L, *arrayOf("标题", "正文")))
    }

    @Test
    fun threeArgIsBlockedMatchesKeywordBlacklistThroughThreeArgPath() = runTest {
        val dao = mockk<BlockDao>(relaxed = true)
        every { dao.observeTypedKeywords(false) } returns flowOf(listOf(TypedKeyword("手机壳", isRegex = false)))
        every { dao.observeTypedKeywords(true) } returns flowOf(emptyList())
        coEvery { dao.getForum(any()) } returns null
        coEvery { dao.getUser(99L) } returns null
        val repo = BlockRepository(dao)

        assertTrue(repo.isBlocked("测试吧", 99L, "新出的手机壳推荐", "正文"))
        assertFalse(repo.isBlocked("测试吧", 99L, "完全无关的标题", "正文"))
    }

    @Test
    fun nonBlockedForumAndAuthorAreNotBlocked() = runTest {
        val dao = mockk<BlockDao>(relaxed = true)
        every { dao.observeTypedKeywords(any()) } returns flowOf(emptyList())
        coEvery { dao.getForum(any()) } returns null
        coEvery { dao.getUser(99L) } returns BlockUser(uid = 99L, name = "作者", whitelisted = true)
        val repo = BlockRepository(dao)

        assertFalse(repo.isBlocked("测试吧", 99L, *arrayOf("标题", "正文")))
    }
}
