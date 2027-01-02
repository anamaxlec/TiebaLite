package com.huanchengfly.tieba.post.ui.page.forum.threadlist

import androidx.lifecycle.viewModelScope
import com.huanchengfly.tieba.post.core.data.model.settings.BlockSettings
import com.huanchengfly.tieba.post.core.data.model.settings.ForumSortType
import com.huanchengfly.tieba.post.core.data.model.settings.HabitSettings
import com.huanchengfly.tieba.post.core.data.model.settings.Settings
import com.huanchengfly.tieba.post.core.data.repository.user.SettingsRepository
import com.huanchengfly.tieba.post.repository.ForumRepository
import com.huanchengfly.tieba.post.repository.HistoryRepository
import com.huanchengfly.tieba.post.repository.PbPageRepository
import com.huanchengfly.tieba.post.ui.models.Author
import com.huanchengfly.tieba.post.ui.models.ThreadItem
import com.huanchengfly.tieba.post.ui.models.ThreadItemList
import com.huanchengfly.tieba.post.ui.page.forum.ForumListRefreshLogic
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.util.concurrent.atomic.AtomicInteger

@OptIn(ExperimentalCoroutinesApi::class)
class ForumThreadListViewModelTest {

    private class FakeSettings<T>(initial: T) : Settings<T>(MutableStateFlow(initial)) {
        private val state = flow as MutableStateFlow<T>
        override fun set(new: T) { state.value = new }
        override fun save(transform: (old: T) -> T) { state.value = transform(state.value) }
    }

    private lateinit var forumRepo: ForumRepository
    private lateinit var threadRepo: PbPageRepository
    private lateinit var historyRepo: HistoryRepository
    private lateinit var settingsRepo: SettingsRepository
    private val createdVms = mutableListOf<ForumThreadListViewModel>()
    private val mainDispatcher = UnconfinedTestDispatcher()

    private fun thread(id: Long) = ThreadItem(
        id = id,
        author = Author(id = 1L, name = "楼主", avatarUrl = ""),
        title = "标题$id",
        lastTimeMill = 100L * id,
        simpleForum = Triple(1L, "测试吧", "avatar.png"),
    )

    @Before
    fun setUp() {
        Dispatchers.setMain(mainDispatcher)
        forumRepo = mockk()
        threadRepo = mockk(relaxed = true)
        historyRepo = mockk(relaxed = true)
        settingsRepo = mockk(relaxed = true)
        every { settingsRepo.blockSettings } returns FakeSettings(BlockSettings())
        every { settingsRepo.habitSettings } returns FakeSettings(HabitSettings())
        every { historyRepo.observeThreadReadBaselines() } returns MutableStateFlow(emptyMap())
    }

    @After
    fun tearDown() {
        createdVms.forEach { runCatching { it.viewModelScope.cancel() } }
        createdVms.clear()
        Dispatchers.resetMain()
    }

    private fun createVm(initialSortType: Int = ForumSortType.BY_REPLY): ForumThreadListViewModel {
        val vm = ForumThreadListViewModel(
            forumName = "测试吧",
            forumId = 1L,
            type = ForumType.Latest,
            initialSortType = initialSortType,
            forumRepo = forumRepo,
            threadRepo = threadRepo,
            historyRepo = historyRepo,
            settingsRepo = settingsRepo,
        )
        createdVms.add(vm)
        return vm
    }

    @Test
    fun firstLoadEmptyListUsesCenterLoadingOnly() = runTest(mainDispatcher) {
        val gate = CompletableDeferred<ThreadItemList>()
        coEvery { forumRepo.loadPage("测试吧", 1, any(), any()) } coAnswers { gate.await() }

        val vm = createVm()
        val loading = vm.uiState.value
        assertTrue(loading.isRefreshing)
        assertTrue(loading.threads.isEmpty())
        assertTrue(ForumListRefreshLogic.showCenterLoading(loading.isRefreshing, loading.threads.isNotEmpty()))
        assertFalse(ForumListRefreshLogic.showPullRefreshIndicator(loading.isRefreshing, loading.threads.isNotEmpty()))

        gate.complete(ThreadItemList(listOf(thread(1L)), emptyList(), hasMore = true))
        advanceUntilIdle()
        val loaded = vm.uiState.value
        assertFalse(loaded.isRefreshing)
        assertEquals(listOf(1L), loaded.threads.map { it.id })
    }

    @Test
    fun refreshKeepsOldThreadsVisibleSoOnlyTopIndicatorShows() = runTest(mainDispatcher) {
        val gate = CompletableDeferred<ThreadItemList>()
        val calls = AtomicInteger(0)
        coEvery { forumRepo.loadPage("测试吧", 1, any(), any()) } coAnswers {
            if (calls.incrementAndGet() == 1) {
                ThreadItemList(listOf(thread(1L)), emptyList(), hasMore = true)
            } else {
                gate.await()
            }
        }

        val vm = createVm()
        advanceUntilIdle()
        assertEquals(listOf(1L), vm.uiState.value.threads.map { it.id })

        vm.onRefresh()
        val refreshing = vm.uiState.value
        assertTrue(refreshing.isRefreshing)
        assertEquals("Old threads must stay visible while refreshing", listOf(1L), refreshing.threads.map { it.id })
        assertFalse(ForumListRefreshLogic.showCenterLoading(refreshing.isRefreshing, refreshing.threads.isNotEmpty()))
        assertTrue(ForumListRefreshLogic.showPullRefreshIndicator(refreshing.isRefreshing, refreshing.threads.isNotEmpty()))

        gate.complete(ThreadItemList(listOf(thread(2L)), emptyList(), hasMore = true))
        advanceUntilIdle()
        val done = vm.uiState.value
        assertFalse(done.isRefreshing)
        assertEquals(listOf(2L), done.threads.map { it.id })
    }

    @Test
    fun sortTypeIsPreservedAfterSortSwitchAndRefresh() = runTest(mainDispatcher) {
        coEvery { forumRepo.loadPage("测试吧", 1, any(), any()) } answers {
            val sortType = arg<Int>(2)
            ThreadItemList(listOf(thread(100L + sortType)), emptyList(), hasMore = true)
        }

        val vm = createVm(initialSortType = ForumSortType.BY_REPLY)
        advanceUntilIdle()
        assertEquals(ForumSortType.BY_REPLY, vm.uiState.value.sortType)

        vm.onSortTypeChanged(ForumSortType.BY_SEND)
        advanceUntilIdle()
        val sorted = vm.uiState.value
        assertEquals(ForumSortType.BY_SEND, sorted.sortType)
        assertEquals(listOf(101L), sorted.threads.map { it.id })

        // A later pull refresh must request and keep BY_SEND, not silently fall back to BY_REPLY.
        vm.onRefresh()
        advanceUntilIdle()
        val refreshed = vm.uiState.value
        assertEquals(ForumSortType.BY_SEND, refreshed.sortType)
        assertEquals(listOf(101L), refreshed.threads.map { it.id })
        coVerify { forumRepo.loadPage("测试吧", 1, ForumSortType.BY_SEND, true) }
    }

    @Test
    fun sortSwitchDuringLoadIsNotDroppedAndCancelsStaleRequest() = runTest(mainDispatcher) {
        val staleGate = CompletableDeferred<ThreadItemList>()
        val calls = AtomicInteger(0)
        coEvery { forumRepo.loadPage("测试吧", 1, any(), any()) } coAnswers {
            when (calls.incrementAndGet()) {
                1 -> ThreadItemList(listOf(thread(1L)), emptyList(), hasMore = true)
                2 -> {
                    staleGate.await()
                    ThreadItemList(listOf(thread(999L)), emptyList(), hasMore = true)
                }
                else -> ThreadItemList(listOf(thread(3L)), emptyList(), hasMore = true)
            }
        }

        val vm = createVm()
        advanceUntilIdle()

        // First tap switches to BY_SEND and blocks on the network.
        vm.onSortTypeChanged(ForumSortType.BY_SEND)
        assertTrue(vm.uiState.value.isRefreshing)
        assertEquals(ForumSortType.BY_SEND, vm.uiState.value.sortType)

        // Second tap while still refreshing must not be silently ignored: it cancels the first.
        vm.onSortTypeChanged(ForumSortType.BY_REPLY)
        advanceUntilIdle()

        val state = vm.uiState.value
        assertEquals(ForumSortType.BY_REPLY, state.sortType)
        assertEquals(listOf(3L), state.threads.map { it.id })
        assertFalse(state.isRefreshing)
        assertEquals(3, calls.get())

        // Late completion of the cancelled request must never overwrite the latest result.
        staleGate.complete(ThreadItemList(listOf(thread(999L)), emptyList(), hasMore = true))
        advanceUntilIdle()
        assertEquals(listOf(3L), vm.uiState.value.threads.map { it.id })
        assertEquals(ForumSortType.BY_REPLY, vm.uiState.value.sortType)
    }

    @Test
    fun scrollResetSignalOnlyAdvancesWhenSortSwitchCompletes() = runTest(mainDispatcher) {
        coEvery { forumRepo.loadPage("测试吧", 1, any(), any()) } answers {
            ThreadItemList(listOf(thread(100L + arg<Int>(2))), emptyList(), hasMore = true)
        }

        val vm = createVm()
        advanceUntilIdle()
        assertEquals(0L, vm.uiState.value.scrollResetSignal)

        vm.onRefresh()
        advanceUntilIdle()
        assertEquals(0L, vm.uiState.value.scrollResetSignal)

        vm.onSortTypeChanged(ForumSortType.BY_SEND)
        advanceUntilIdle()
        assertEquals(1L, vm.uiState.value.scrollResetSignal)
    }
}
