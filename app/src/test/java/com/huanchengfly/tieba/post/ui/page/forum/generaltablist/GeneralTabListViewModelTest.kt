package com.huanchengfly.tieba.post.ui.page.forum.generaltablist

import androidx.lifecycle.viewModelScope
import com.huanchengfly.tieba.post.core.data.model.settings.BlockSettings
import com.huanchengfly.tieba.post.core.data.model.settings.ForumSortType
import com.huanchengfly.tieba.post.core.data.model.settings.HabitSettings
import com.huanchengfly.tieba.post.core.data.model.settings.Settings
import com.huanchengfly.tieba.post.core.data.repository.user.SettingsRepository
import com.huanchengfly.tieba.post.core.network.model.protos.FrsTabInfo
import com.huanchengfly.tieba.post.repository.ForumRepository
import com.huanchengfly.tieba.post.repository.PbPageRepository
import com.huanchengfly.tieba.post.ui.models.Author
import com.huanchengfly.tieba.post.ui.models.ThreadItem
import com.huanchengfly.tieba.post.ui.models.ThreadItemList
import com.huanchengfly.tieba.post.ui.page.forum.ForumListRefreshLogic
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.UnconfinedTestDispatcher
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
class GeneralTabListViewModelTest {

    private class FakeSettings<T>(initial: T) : Settings<T>(MutableStateFlow(initial)) {
        private val state = flow as MutableStateFlow<T>
        override fun set(new: T) { state.value = new }
        override fun save(transform: (old: T) -> T) { state.value = transform(state.value) }
    }

    private lateinit var forumRepo: ForumRepository
    private lateinit var threadRepo: PbPageRepository
    private lateinit var settingsRepo: SettingsRepository
    private val createdVms = mutableListOf<GeneralTabListViewModel>()
    private val mainDispatcher = UnconfinedTestDispatcher()

    private val tabInfo: FrsTabInfo = FrsTabInfo(
        tabId = 99,
        tabName = "综合",
        isGeneralTab = 1,
    )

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
        settingsRepo = mockk(relaxed = true)
        every { settingsRepo.blockSettings } returns FakeSettings(BlockSettings())
        every { settingsRepo.habitSettings } returns FakeSettings(HabitSettings())
    }

    @After
    fun tearDown() {
        createdVms.forEach { runCatching { it.viewModelScope.cancel() } }
        createdVms.clear()
        Dispatchers.resetMain()
    }

    private fun stubGeneralTab(block: suspend (Int) -> ThreadItemList) {
        coEvery {
            forumRepo.generalTabList(
                forumId = 1L,
                forumName = "测试吧",
                tabInfo = tabInfo,
                pn = 1,
                sortType = any(),
                lastThreadId = 0,
                forceNew = any(),
            )
        } coAnswers { block(invocation.args[4] as Int) }
    }

    /**
     * `ForumRepository.distinctById()` hops to `Dispatchers.Default` inside the VM, so the
     * result lands on a real background thread; poll the StateFlow until the load settles.
     */
    private fun awaitState(
        vm: GeneralTabListViewModel,
        timeoutMs: Long = 5_000L,
        predicate: (GeneralTabListUiState) -> Boolean,
    ) {
        val deadline = System.nanoTime() + timeoutMs * 1_000_000L
        while (!predicate(vm.uiState.value)) {
            if (System.nanoTime() > deadline) {
                throw AssertionError("Timed out waiting for state, last=${vm.uiState.value}")
            }
            Thread.sleep(5)
        }
    }

    private fun createVm(initialSortType: Int = ForumSortType.BY_REPLY): GeneralTabListViewModel {
        val vm = GeneralTabListViewModel(
            forumName = "测试吧",
            forumId = 1L,
            tabInfo = tabInfo,
            initialSortType = initialSortType,
            forumRepo = forumRepo,
            threadRepo = threadRepo,
            settingsRepo = settingsRepo,
        )
        createdVms.add(vm)
        return vm
    }

    @Test
    fun refreshKeepsExistingThreadsVisibleSoOnlyTopIndicatorShows() = runTest(mainDispatcher) {
        val gate = CompletableDeferred<ThreadItemList>()
        val calls = AtomicInteger(0)
        stubGeneralTab { _ ->
            if (calls.incrementAndGet() == 1) {
                ThreadItemList(listOf(thread(1L)), emptyList(), hasMore = true)
            } else {
                gate.await()
                ThreadItemList(listOf(thread(2L)), emptyList(), hasMore = true)
            }
        }

        val vm = createVm()
        awaitState(vm) { !it.isRefreshing }
        assertEquals(listOf(1L), vm.uiState.value.threads.map { it.id })

        vm.onRefresh()
        val refreshing = vm.uiState.value
        assertTrue(refreshing.isRefreshing)
        assertEquals("Old threads must stay visible while refreshing", listOf(1L), refreshing.threads.map { it.id })
        assertFalse(ForumListRefreshLogic.showCenterLoading(refreshing.isRefreshing, refreshing.threads.isNotEmpty()))
        assertTrue(ForumListRefreshLogic.showPullRefreshIndicator(refreshing.isRefreshing, refreshing.threads.isNotEmpty()))

        gate.complete(ThreadItemList(listOf(thread(2L)), emptyList(), hasMore = true))
        awaitState(vm) { !it.isRefreshing }
        val done = vm.uiState.value
        assertFalse(done.isRefreshing)
        assertEquals(listOf(2L), done.threads.map { it.id })
    }

    @Test
    fun firstLoadEmptyListUsesCenterLoadingOnly() = runTest(mainDispatcher) {
        val gate = CompletableDeferred<ThreadItemList>()
        stubGeneralTab { gate.await() }

        val vm = createVm()
        val loading = vm.uiState.value
        assertTrue(loading.isRefreshing)
        assertTrue(loading.threads.isEmpty())
        assertTrue(ForumListRefreshLogic.showCenterLoading(loading.isRefreshing, loading.threads.isNotEmpty()))
        assertFalse(ForumListRefreshLogic.showPullRefreshIndicator(loading.isRefreshing, loading.threads.isNotEmpty()))

        gate.complete(ThreadItemList(listOf(thread(1L)), emptyList(), hasMore = true))
        awaitState(vm) { !it.isRefreshing }
        assertEquals(listOf(1L), vm.uiState.value.threads.map { it.id })
    }

    @Test
    fun sortTypeIsPreservedAfterSortSwitchAndRefresh() = runTest(mainDispatcher) {
        stubGeneralTab { sortType ->
            ThreadItemList(listOf(thread(100L + sortType)), emptyList(), hasMore = true)
        }

        val vm = createVm()
        awaitState(vm) { !it.isRefreshing }
        assertEquals(ForumSortType.BY_REPLY, vm.uiState.value.sortType)

        vm.onSortTypeChanged(ForumSortType.BY_SEND)
        awaitState(vm) { !it.isRefreshing }
        assertEquals(ForumSortType.BY_SEND, vm.uiState.value.sortType)
        assertEquals(listOf(101L), vm.uiState.value.threads.map { it.id })

        // A later pull refresh must keep BY_SEND instead of resetting to the default BY_REPLY.
        vm.onRefresh()
        awaitState(vm) { !it.isRefreshing }
        assertEquals(ForumSortType.BY_SEND, vm.uiState.value.sortType)
        assertEquals(listOf(101L), vm.uiState.value.threads.map { it.id })
    }

    @Test
    fun sortSwitchDuringLoadIsNotDroppedAndCancelsStaleRequest() = runTest(mainDispatcher) {
        val staleGate = CompletableDeferred<ThreadItemList>()
        val calls = AtomicInteger(0)
        stubGeneralTab { _ ->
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
        awaitState(vm) { !it.isRefreshing }

        vm.onSortTypeChanged(ForumSortType.BY_SEND)
        assertTrue(vm.uiState.value.isRefreshing)
        assertEquals(ForumSortType.BY_SEND, vm.uiState.value.sortType)

        // Tapping again while refreshing must cancel the stale request instead of being dropped.
        vm.onSortTypeChanged(ForumSortType.BY_REPLY)
        awaitState(vm) { !it.isRefreshing }

        val state = vm.uiState.value
        assertEquals(ForumSortType.BY_REPLY, state.sortType)
        assertEquals(listOf(3L), state.threads.map { it.id })
        assertFalse(state.isRefreshing)
        assertEquals(3, calls.get())

        staleGate.complete(ThreadItemList(listOf(thread(999L)), emptyList(), hasMore = true))
        Thread.sleep(50)
        assertEquals(listOf(3L), vm.uiState.value.threads.map { it.id })
        assertEquals(ForumSortType.BY_REPLY, vm.uiState.value.sortType)
    }

    @Test
    fun scrollResetSignalOnlyAdvancesWhenSortSwitchCompletes() = runTest(mainDispatcher) {
        stubGeneralTab { sortType ->
            ThreadItemList(listOf(thread(100L + sortType)), emptyList(), hasMore = true)
        }

        val vm = createVm()
        awaitState(vm) { !it.isRefreshing }
        assertEquals(0L, vm.uiState.value.scrollResetSignal)

        vm.onRefresh()
        awaitState(vm) { !it.isRefreshing }
        assertEquals(0L, vm.uiState.value.scrollResetSignal)

        vm.onSortTypeChanged(ForumSortType.BY_SEND)
        awaitState(vm) { !it.isRefreshing }
        assertEquals(1L, vm.uiState.value.scrollResetSignal)
    }
}
