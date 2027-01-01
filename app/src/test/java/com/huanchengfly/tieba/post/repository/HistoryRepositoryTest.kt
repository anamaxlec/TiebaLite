package com.huanchengfly.tieba.post.repository

import androidx.paging.PagingSource
import com.huanchengfly.tieba.post.core.data.model.settings.PrivacySettings
import com.huanchengfly.tieba.post.core.data.model.settings.Settings
import com.huanchengfly.tieba.post.core.data.repository.user.SettingsRepository
import com.huanchengfly.tieba.post.core.database.dao.ForumHistoryDao
import com.huanchengfly.tieba.post.core.database.dao.ThreadFloorHistoryPojo
import com.huanchengfly.tieba.post.core.database.dao.ThreadHistoryDao
import com.huanchengfly.tieba.post.core.database.dao.ThreadReadBaseline
import com.huanchengfly.tieba.post.core.database.dao.TransactionRunner
import com.huanchengfly.tieba.post.core.database.dao.UserProfileDao
import com.huanchengfly.tieba.post.core.database.model.ThreadHistory
import com.huanchengfly.tieba.post.ui.models.Author
import com.huanchengfly.tieba.post.ui.models.ThreadItem
import com.huanchengfly.tieba.post.ui.models.ThreadReadStateResolver
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class HistoryRepositoryTest {

    private class FakeSettings<T>(initial: T) : Settings<T>(MutableStateFlow(initial)) {
        private val state = flow as MutableStateFlow<T>
        override fun set(new: T) { state.value = new }
        override fun save(transform: (old: T) -> T) { state.value = transform(state.value) }
    }

    private class FakeThreadHistoryDao : ThreadHistoryDao {
        val rows = linkedMapOf<Long, ThreadHistory>()

        override suspend fun upsert(history: ThreadHistory) {
            rows[history.id] = history
        }

        override suspend fun deleteAll() { rows.clear() }
        override suspend fun deleteById(threadId: Long): Int = if (rows.remove(threadId) != null) 1 else 0
        override suspend fun deleteByIdList(idList: List<Long>): Int =
            idList.count { rows.remove(it) != null }

        override fun pagingSourceSorted(): PagingSource<Int, ThreadHistory> =
            throw UnsupportedOperationException()

        override suspend fun getAllSorted(): List<ThreadHistory> =
            rows.values.sortedByDescending { it.timestamp }

        override suspend fun getFloorHistoryByThreadId(threadId: Long): ThreadFloorHistoryPojo? =
            rows[threadId]?.let { ThreadFloorHistoryPojo(it.floor, it.pid, it.isSeeLz) }

        override suspend fun updateLastReplyNum(threadId: Long, replyNum: Int?): Int {
            val existing = rows[threadId] ?: return 0
            if (replyNum != null && replyNum > 0) {
                rows[threadId] = existing.copy(lastReplyNum = replyNum)
            }
            return 1
        }

        override suspend fun getLastReplyNum(threadId: Long): Int? = rows[threadId]?.lastReplyNum

        override fun observeReadBaselines(): Flow<List<ThreadReadBaseline>> = flowOf(
            rows.values.map { ThreadReadBaseline(it.id, it.lastReplyNum) }
        )

        override fun pagingSourceSearch(keyword: String): PagingSource<Int, ThreadHistory> =
            throw UnsupportedOperationException()
    }

    private fun createRepository(dao: FakeThreadHistoryDao, keepHistory: Boolean = true): HistoryRepository {
        val settingsRepo = mockk<SettingsRepository>()
        every { settingsRepo.privacySettings } returns FakeSettings(PrivacySettings(keepHistory = keepHistory))
        return HistoryRepository(
            threadHistoryDao = dao,
            forumHistoryDao = mockk<ForumHistoryDao>(relaxed = true),
            userProfileDao = mockk<UserProfileDao>(relaxed = true),
            transactionRunner = mockk<TransactionRunner>(relaxed = true),
            settingsRepository = settingsRepo,
        )
    }

    private fun thread(replyNum: Int = 120) = ThreadItem(
        id = 1L,
        author = Author(id = 7L, name = "楼主", avatarUrl = ""),
        title = "标题",
        lastTimeMill = 0L,
        replyNum = replyNum,
        simpleForum = Triple(1L, "测试吧", null),
    )

    private fun existingHistory(lastReplyNum: Int? = 80) = ThreadHistory(
        id = 1L,
        avatar = "avatar",
        name = "楼主",
        forum = "测试吧",
        floor = 80,
        thumbnail = "thumb",
        title = "标题",
        isSeeLz = true,
        pid = 200L,
        timestamp = 12345L,
        lastReplyNum = lastReplyNum,
    )

    @Test
    fun markThreadReadPreservesExistingResumeFloorPidSeeLzThumbnailAndTimestamp() = runTest {
        val dao = FakeThreadHistoryDao()
        dao.upsert(existingHistory())
        val repo = createRepository(dao)

        repo.markThreadRead(thread(replyNum = 120))

        val saved = dao.rows.getValue(1L)
        assertEquals(80, saved.floor)
        assertEquals(200L, saved.pid)
        assertTrue(saved.isSeeLz)
        assertEquals("thumb", saved.thumbnail)
        assertEquals(12345L, saved.timestamp)
        assertEquals(120, saved.lastReplyNum)

        // Zero (proto3 default) must never lower an existing positive baseline.
        repo.markThreadRead(thread(replyNum = 0))
        val savedAgain = dao.rows.getValue(1L)
        assertEquals(120, savedAgain.lastReplyNum)
        assertEquals(80, savedAgain.floor)
        assertEquals(12345L, savedAgain.timestamp)
    }

    @Test
    fun markThreadReadInsertsBaselineRowWhenThreadHasNoHistory() = runTest {
        val dao = FakeThreadHistoryDao()
        val repo = createRepository(dao)

        repo.markThreadRead(thread(replyNum = 66))

        val inserted = dao.rows.getValue(1L)
        assertEquals(0, inserted.floor)
        assertEquals(0L, inserted.pid)
        assertFalse(inserted.isSeeLz)
        assertEquals(66, inserted.lastReplyNum)
    }

    @Test
    fun saveHistoryNeverOverwritesPositiveBaselineWithZeroOrNull() = runTest {
        val dao = FakeThreadHistoryDao()
        dao.upsert(existingHistory(lastReplyNum = 80))
        val repo = createRepository(dao)

        repo.saveHistory(
            existingHistory(lastReplyNum = 0).copy(floor = 12, pid = 300L, timestamp = 22222L)
        )
        val afterZero = dao.rows.getValue(1L)
        assertEquals(80, afterZero.lastReplyNum)
        assertEquals(12, afterZero.floor)
        assertEquals(300L, afterZero.pid)
        assertEquals(22222L, afterZero.timestamp)

        repo.saveHistory(
            existingHistory(lastReplyNum = null).copy(floor = 14, timestamp = 33333L)
        )
        assertEquals(80, dao.rows.getValue(1L).lastReplyNum)

        repo.saveHistory(
            existingHistory(lastReplyNum = 150).copy(floor = 15, timestamp = 44444L)
        )
        assertEquals(150, dao.rows.getValue(1L).lastReplyNum)
    }

    @Test
    fun newHistoryWithZeroBaselineStaysLegacyAndNeverReportsNewReplies() = runTest {
        val dao = FakeThreadHistoryDao()
        val repo = createRepository(dao)

        repo.saveHistory(existingHistory(lastReplyNum = 0))

        val saved = dao.rows.getValue(1L)
        assertNull(saved.lastReplyNum)
        val readState = ThreadReadStateResolver.resolve(
            hasRecord = true,
            lastReplyNum = saved.lastReplyNum,
            currentReplyNum = 500,
            readStateEnabled = true,
        )
        assertNull(readState.newReplyBadge)
        assertTrue(readState.legacyBaselineMissing)
    }
}
