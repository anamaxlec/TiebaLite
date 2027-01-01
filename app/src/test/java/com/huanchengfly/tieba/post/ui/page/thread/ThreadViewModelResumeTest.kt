package com.huanchengfly.tieba.post.ui.page.thread

import android.content.Context
import androidx.lifecycle.viewModelScope
import com.huanchengfly.tieba.post.core.data.model.settings.HabitSettings
import com.huanchengfly.tieba.post.core.data.model.settings.Settings
import com.huanchengfly.tieba.post.core.data.repository.user.SettingsRepository
import com.huanchengfly.tieba.post.core.database.dao.ThreadFloorHistoryPojo
import com.huanchengfly.tieba.post.core.network.model.protos.Page
import com.huanchengfly.tieba.post.repository.HistoryRepository
import com.huanchengfly.tieba.post.repository.PbPageRepository
import com.huanchengfly.tieba.post.repository.PbPageUiResponse
import com.huanchengfly.tieba.post.repository.ThreadStoreRepository
import com.huanchengfly.tieba.post.ui.models.LikeZero
import com.huanchengfly.tieba.post.ui.models.PostData
import com.huanchengfly.tieba.post.ui.models.ThreadInfoData
import com.huanchengfly.tieba.post.ui.models.ThreadReadStateResolver
import com.huanchengfly.tieba.post.ui.models.UserData
import com.huanchengfly.tieba.post.ui.page.Destination
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ThreadViewModelResumeTest {

    private class FakeSettings<T>(initial: T) : Settings<T>(MutableStateFlow(initial)) {
        private val state = flow as MutableStateFlow<T>
        override fun set(new: T) { state.value = new }
        override fun save(transform: (old: T) -> T) { state.value = transform(state.value) }
    }

    private lateinit var dispatcher: TestDispatcher
    private lateinit var appScope: CoroutineScope
    private val createdVms = mutableListOf<ThreadViewModel>()

    @Before
    fun setUp() {
        dispatcher = StandardTestDispatcher()
        Dispatchers.setMain(dispatcher)
        appScope = CoroutineScope(dispatcher + SupervisorJob())
    }

    @After
    fun tearDown() {
        createdVms.forEach { runCatching { it.viewModelScope.cancel() } }
        createdVms.clear()
        appScope.cancel()
        Dispatchers.resetMain()
    }

    private fun pageResponse(title: String, replyNum: Int, firstPost: PostData? = null): PbPageUiResponse {
        val page = mockk<Page>(relaxed = true)
        every { page.current_page } returns 1
        every { page.total_page } returns 1
        every { page.total_count } returns 1
        every { page.has_prev } returns 0
        val thread = ThreadInfoData(
            id = 1L,
            title = title,
            collectMarkPid = null,
            firstPostId = 1L,
            like = LikeZero,
            originThreadInfo = null,
            replyNum = replyNum,
            simpleForum = Triple(1L, "测试吧", ""),
            pollInfo = null,
        )
        return PbPageUiResponse(
            user = null,
            firstPost = firstPost,
            posts = emptyList(),
            tbs = "tbs",
            thread = thread,
            page = page,
            nextPagePostId = 0L,
        )
    }

    private fun createVm(threadRepo: PbPageRepository): ThreadViewModel {
        val historyRepo = mockk<HistoryRepository>(relaxed = true)
        coEvery { historyRepo.getThreadReadingHistory(any()) } returns null
        val storeRepo = mockk<ThreadStoreRepository>(relaxed = true)
        val settingsRepo = mockk<SettingsRepository>(relaxed = true)
        every { settingsRepo.habitSettings } returns FakeSettings(HabitSettings())
        val vm = ThreadViewModel(
            navKey = Destination.Thread(threadId = 1L, forumId = 1L, postId = 0),
            context = mockk<Context>(relaxed = true),
            coroutineScope = appScope,
            historyRepo = historyRepo,
            storeRepo = storeRepo,
            threadRepo = threadRepo,
            settingsRepository = settingsRepo,
        )
        createdVms.add(vm)
        return vm
    }

    @Test
    fun resumeWhileInitialLoadInFlightForcesReloadAndKeepsSeeLzConsistent() = runTest(dispatcher) {
        val calls = mutableListOf<Triple<Int, Long, Boolean>>()
        val firstGate = CompletableDeferred<Unit>()
        val threadRepo = mockk<PbPageRepository>()
        coEvery {
            threadRepo.pbPage(any(), any(), any(), any(), any(), any(), any(), any(), any())
        } coAnswers {
            val page = arg<Int>(1)
            val postId = arg<Long>(2)
            val seeLz = arg<Boolean>(4)
            calls += Triple(page, postId, seeLz)
            if (calls.size == 1) {
                firstGate.await()
                pageResponse("first", 10)
            } else {
                pageResponse("second", 10)
            }
        }

        val vm = createVm(threadRepo)
        runCurrent()
        assertTrue("initial page load must be in flight", vm.uiState.value.isRefreshing)
        assertFalse(vm.uiState.value.seeLz)

        val needsReload = vm.onResumeReading(
            ThreadFloorHistoryPojo(floor = 80, pid = 999L, isSeeLz = true)
        )
        assertTrue(needsReload)
        runCurrent()

        assertTrue("resume must restore seeLz", vm.uiState.value.seeLz)
        assertEquals("resume must not be dropped while refreshing", 2, calls.size)
        assertEquals(0, calls[1].first)
        assertEquals(999L, calls[1].second)
        assertTrue("resume reload must request seeLz=true", calls[1].third)
        assertEquals("second", vm.uiState.value.thread?.title)
        assertFalse(vm.uiState.value.isRefreshing)

        // Completing the superseded initial request must not overwrite the resume result.
        firstGate.complete(Unit)
        advanceUntilIdle()
        assertEquals("second", vm.uiState.value.thread?.title)
        assertTrue(vm.uiState.value.seeLz)
    }

    @Test
    fun resumeRestoringSeeLzClearsOnlyAuthorFilter() = runTest(dispatcher) {
        val threadRepo = mockk<PbPageRepository>()
        coEvery {
            threadRepo.pbPage(any(), any(), any(), any(), any(), any(), any(), any(), any())
        } returns pageResponse("标题", 10)

        val vm = createVm(threadRepo)
        runCurrent()

        val author = UserData(
            id = 42L,
            name = "层主",
            nameShow = "层主",
            showBothName = false,
            avatarUrl = "",
            portrait = "",
            ip = "",
            levelId = 1,
            bawuType = null,
            isLz = false,
        )
        vm.onOnlyAuthorSelected(author)
        assertTrue(vm.uiState.value.onlyAuthor.isActive)
        assertFalse(vm.uiState.value.seeLz)

        vm.onResumeReading(
            ThreadFloorHistoryPojo(floor = 10, pid = 999L, isSeeLz = true)
        )
        runCurrent()

        assertTrue(vm.uiState.value.seeLz)
        assertFalse("restoring seeLz must clear only-author filter", vm.uiState.value.onlyAuthor.isActive)
    }

    @Test
    fun onSaveHistoryUsesNullBaselineWhenThreadReplyNumIsZero() = runTest(dispatcher) {
        val author = UserData(
            id = 7L,
            name = "楼主",
            nameShow = "楼主",
            showBothName = false,
            avatarUrl = "",
            portrait = "",
            ip = "",
            levelId = 0,
            bawuType = null,
            isLz = true,
        )
        val firstPost = mockk<PostData>(relaxed = true)
        every { firstPost.author } returns author
        every { firstPost.contentRenders } returns emptyList()

        val threadRepo = mockk<PbPageRepository>()
        coEvery {
            threadRepo.pbPage(any(), any(), any(), any(), any(), any(), any(), any(), any())
        } returns pageResponse("标题", replyNum = 0, firstPost = firstPost)

        val historyRepo = mockk<HistoryRepository>(relaxed = true)
        var savedHistory: com.huanchengfly.tieba.post.core.database.model.ThreadHistory? = null
        coEvery { historyRepo.saveHistory(any()) } answers {
            savedHistory = firstArg()
        }
        val storeRepo = mockk<ThreadStoreRepository>(relaxed = true)
        val settingsRepo = mockk<SettingsRepository>(relaxed = true)
        every { settingsRepo.habitSettings } returns FakeSettings(HabitSettings())
        val vm = ThreadViewModel(
            navKey = Destination.Thread(threadId = 1L, forumId = 1L, postId = 0),
            context = mockk<Context>(relaxed = true),
            coroutineScope = appScope,
            historyRepo = historyRepo,
            storeRepo = storeRepo,
            threadRepo = threadRepo,
            settingsRepository = settingsRepo,
        )
        createdVms.add(vm)

        runCurrent()
        vm.onSaveHistory(null)
        runCurrent()

        val saved = savedHistory!!
        assertNull("zero replyNum must not be persisted as a baseline", saved.lastReplyNum)
        val readState = ThreadReadStateResolver.resolve(
            hasRecord = true,
            lastReplyNum = saved.lastReplyNum,
            currentReplyNum = 300,
            readStateEnabled = true,
        )
        assertNull(readState.newReplyBadge)
    }
}
