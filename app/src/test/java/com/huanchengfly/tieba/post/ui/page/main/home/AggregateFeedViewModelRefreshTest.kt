package com.huanchengfly.tieba.post.ui.page.main.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.huanchengfly.tieba.post.core.data.model.settings.Settings
import com.huanchengfly.tieba.post.core.data.repository.user.SettingsRepository
import com.huanchengfly.tieba.post.repository.ForumRepository
import com.huanchengfly.tieba.post.repository.HistoryRepository
import com.huanchengfly.tieba.post.repository.HomeRepository
import com.huanchengfly.tieba.post.ui.models.Author
import com.huanchengfly.tieba.post.ui.models.ThreadItem
import com.huanchengfly.tieba.post.ui.models.ThreadItemList
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.util.concurrent.atomic.AtomicInteger

@OptIn(ExperimentalCoroutinesApi::class)
class AggregateFeedViewModelRefreshTest {

    private class FakeSettingsLong(initial: Long) : Settings<Long>(MutableStateFlow(initial)) {
        private val state = flow as MutableStateFlow<Long>
        override fun set(new: Long) { state.value = new }
        override fun save(transform: (old: Long) -> Long) { state.value = transform(state.value) }
        fun emit(value: Long) { state.value = value }
    }

    private lateinit var accountUidSetting: FakeSettingsLong
    private lateinit var homeRepo: HomeRepository
    private lateinit var historyRepo: HistoryRepository
    private lateinit var settingsRepo: SettingsRepository
    private val createdVms = mutableListOf<AggregateFeedViewModel>()

    private lateinit var mainDispatcher: TestDispatcher

    @Before
    fun setUp() {
        // Use UnconfinedTestDispatcher for Main so viewModelScope coroutines launch eagerly and
        // deterministically without depending on test body dispatcher, while still controlled by scheduler.
        mainDispatcher = UnconfinedTestDispatcher()
        Dispatchers.setMain(mainDispatcher)
        accountUidSetting = FakeSettingsLong(-1L)
        homeRepo = mockk(relaxed = true)
        historyRepo = mockk(relaxed = true)
        settingsRepo = mockk(relaxed = true)
        io.mockk.every { settingsRepo.accountUid } returns accountUidSetting
        io.mockk.every { homeRepo.observePinnedForumsList() } returns
            MutableStateFlow(listOf(com.huanchengfly.tieba.post.ui.models.LikedForum(id = 10L, name = "测试吧A", avatar = "", level = "12")))
        io.mockk.every { homeRepo.getLikedForums() } returns MutableStateFlow(emptyList())
        io.mockk.every { historyRepo.getForumHistoryTop10() } returns MutableStateFlow(emptyList())
        accountUidSetting.emit(42L)
    }

    @After
    fun tearDown() {
        createdVms.forEach { runCatching { it.viewModelScope.cancel() } }
        createdVms.clear()
        Dispatchers.resetMain()
    }

    private fun thread(id: Long, time: Long) = ThreadItem(
        id = id,
        author = Author(id = 1L, name = "楼主", avatarUrl = ""),
        title = "标题$id",
        lastTimeMill = time,
        simpleForum = Triple(10L, "测试吧A", "avatar.png"),
    )

    private fun createVm(forumRepo: ForumRepository): AggregateFeedViewModel {
        val dispatcher = StandardTestDispatcher(mainDispatcher.scheduler)
        // UnconfinedTestDispatcher backed by the same TestCoroutineScheduler ensures child async(ioDispatcher)
        // and withContext(defaultDispatcher) execute deterministically under advanceUntilIdle without
        // racing the Android/IO thread pool.
        val vm = AggregateFeedViewModel(
            forumRepo = forumRepo,
            homeRepo = homeRepo,
            historyRepo = historyRepo,
            settingsRepo = settingsRepo,
            ioDispatcher = UnconfinedTestDispatcher(mainDispatcher.scheduler),
            defaultDispatcher = dispatcher,
        )
        createdVms.add(vm)
        return vm
    }

    @Test
    fun refreshFetchesFreshNetworkDataTwiceAndReplacesListAndResetsRefreshing() = runTest(mainDispatcher) {
        val forumRepo = mockk<ForumRepository>()
        val callCount = AtomicInteger(0)
        coEvery { forumRepo.loadPage("测试吧A", 1, any(), true) } answers {
            val n = callCount.incrementAndGet()
            assertTrue("forceNew must be true for fresh network fetch", arg<Boolean>(3))
            ThreadItemList(listOf(thread(n.toLong(), 100L + n)), emptyList(), hasMore = true)
        }

        val vm = createVm(forumRepo)
        // Settle init auto-load deterministically on the test scheduler
        advanceUntilIdle()
        assertFalse(vm.uiState.value.isRefreshing)
        assertTrue(vm.uiState.value.data.isNotEmpty())

        // First explicit refresh: resets callCount baseline deterministically via a fresh fetch
        val callsBeforeFirst = callCount.get()
        vm.refresh(forceReload = true)
        advanceUntilIdle()
        val afterFirst = vm.uiState.value
        assertFalse(afterFirst.isRefreshing)
        assertTrue(afterFirst.data.isNotEmpty())
        assertTrue(callCount.get() > callsBeforeFirst)
        // Exactly one latest fetch replaces the list (id = callCount after first refresh)
        val callsAfterFirst = callCount.get()
        assertEquals(listOf(callsAfterFirst.toLong()), afterFirst.data.map { it.id })

        // Second refresh: MUST hit network again with forceNew=true and replace items
        vm.refresh(forceReload = true)
        advanceUntilIdle()
        val afterSecond = vm.uiState.value
        assertFalse("isRefreshing must be false after refresh completes", afterSecond.isRefreshing)
        assertTrue(callCount.get() > callsAfterFirst)
        assertEquals(callCount.get().toLong(), afterSecond.data.single().id)
        assertNull(afterSecond.error)

        coVerify(atLeast = 2) { forumRepo.loadPage("测试吧A", 1, any(), true) }
    }

    @Test
    fun refreshResetsIsRefreshingEvenWhenAllSourcesFail() = runTest(mainDispatcher) {
        val forumRepo = mockk<ForumRepository>()
        var shouldFail = false
        coEvery { forumRepo.loadPage(any(), any(), any(), any()) } answers {
            if (shouldFail) throw RuntimeException("network down")
            ThreadItemList(listOf(thread(10L, 500L)), emptyList(), hasMore = true)
        }

        val vm = createVm(forumRepo)
        advanceUntilIdle()
        assertFalse(vm.uiState.value.isRefreshing)
        assertTrue(vm.uiState.value.data.isNotEmpty())

        vm.refresh(forceReload = true)
        advanceUntilIdle()
        assertFalse(vm.uiState.value.isRefreshing)
        assertTrue(vm.uiState.value.data.isNotEmpty())

        // Now fail every forum request -> must still finish refreshing and never spin forever
        shouldFail = true
        vm.refresh(forceReload = true)
        advanceUntilIdle()
        assertFalse("isRefreshing stuck after all sources failed", vm.uiState.value.isRefreshing)
        assertNotNull(vm.uiState.value.error)
        // Existing data must not be wiped by partial/total refresh failure when non-empty
        assertTrue(vm.uiState.value.data.isNotEmpty())
    }

    @Test
    fun rapidRepeatedRefreshesCancelPreviousJobAndNeverDropLatestRequest() = runTest(mainDispatcher) {
        val forumRepo = mockk<ForumRepository>()
        val invocation = AtomicInteger(0)
        coEvery { forumRepo.loadPage(any(), any(), any(), any()) } answers {
            ThreadItemList(listOf(thread(invocation.incrementAndGet().toLong() + 100L, 100L)), emptyList(), hasMore = true)
        }

        val vm = createVm(forumRepo)
        vm.refresh(forceReload = true)
        vm.refresh(forceReload = true)
        vm.refresh(forceReload = true)
        advanceUntilIdle()
        assertFalse(vm.uiState.value.isRefreshing)
        assertEquals(1, vm.uiState.value.data.size)
    }

    @Test
    fun pureEngineRefreshAndLoadMoreReplaceAndAppendCorrectly() {
        val f = AggregateFeedMerger.SourceForum(1L, "A")
        val fetch1 = listOf(ForumPageFetchResult(f, 1, listOf(thread(1, 300), thread(2, 200)), hasMore = true))
        val r1 = AggregateRefreshEngine.computeRefreshOutcome(listOf(f), fetch1, emptyList())
        assertEquals(listOf(1L, 2L), r1.items.map { it.id })
        assertEquals(2, r1.cursors["A"]!!.nextPage)
        assertTrue(r1.hasMore)
        assertNull(r1.error)

        val fetch2 = listOf(ForumPageFetchResult(f, 2, listOf(thread(2, 200), thread(3, 100)), hasMore = false))
        val r2 = AggregateRefreshEngine.computeLoadMoreOutcome(listOf(f), r1.cursors, fetch2, r1.items)
        assertEquals(listOf(1L, 2L, 3L), r2.items.map { it.id })
        assertFalse(r2.hasMore)
        assertEquals(3, r2.cursors["A"]!!.nextPage)

        // Full failure outcome sets error cleanly
        val failed = listOf(ForumPageFetchResult(f, 1, null, hasMore = false))
        val failedOutcome = AggregateRefreshEngine.computeRefreshOutcome(listOf(f), failed, emptyList())
        assertTrue(failedOutcome.items.isEmpty())
        assertNotNull(failedOutcome.error)
    }
}
