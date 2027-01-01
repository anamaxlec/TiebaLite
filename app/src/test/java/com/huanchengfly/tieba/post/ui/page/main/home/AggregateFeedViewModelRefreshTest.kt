package com.huanchengfly.tieba.post.ui.page.main.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.huanchengfly.tieba.post.components.SessionManager
import com.huanchengfly.tieba.post.core.data.model.settings.Settings
import com.huanchengfly.tieba.post.core.data.repository.user.SettingsRepository
import com.huanchengfly.tieba.post.core.database.model.Account
import com.huanchengfly.tieba.post.repository.ForumRepository
import com.huanchengfly.tieba.post.repository.HistoryRepository
import com.huanchengfly.tieba.post.repository.HomeRepository
import com.huanchengfly.tieba.post.ui.models.Author
import com.huanchengfly.tieba.post.ui.models.LikedForum
import com.huanchengfly.tieba.post.ui.models.ThreadItem
import com.huanchengfly.tieba.post.ui.models.ThreadItemList
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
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

    private class FakeSettings<T>(initial: T) : Settings<T>(MutableStateFlow(initial)) {
        private val state = flow as MutableStateFlow<T>
        override fun set(new: T) { state.value = new }
        override fun save(transform: (old: T) -> T) { state.value = transform(state.value) }
        fun emit(value: T) { state.value = value }
    }

    private lateinit var accountUidSetting: FakeSettings<Long>
    private lateinit var aggregateSettings: FakeSettings<com.huanchengfly.tieba.post.core.data.model.settings.AggregateFeedSettings>
    private lateinit var habitSettings: FakeSettings<com.huanchengfly.tieba.post.core.data.model.settings.HabitSettings>
    private lateinit var pinnedFlow: MutableStateFlow<List<LikedForum>>
    private lateinit var likedFlow: MutableStateFlow<List<LikedForum>>
    private lateinit var historyFlow: MutableStateFlow<List<com.huanchengfly.tieba.post.core.database.model.ForumHistory>>
    private lateinit var baselinesFlow: MutableStateFlow<Map<Long, Int?>>
    private lateinit var homeRepo: HomeRepository
    private lateinit var historyRepo: HistoryRepository
    private lateinit var settingsRepo: SettingsRepository
    private val createdVms = mutableListOf<AggregateFeedViewModel>()

    private lateinit var mainDispatcher: TestDispatcher

    private fun account(uid: Long) = Account(
        uid = uid,
        name = "user$uid",
        bduss = "bduss-$uid",
        tbs = "tbs-$uid",
        portrait = "",
        sToken = "stoken-$uid",
        cookie = "BDUSS=bduss-$uid",
    )

    private fun fakeSession(initial: Account?): Pair<SessionManager, MutableSharedFlow<Account?>> {
        val sessionFlow = MutableSharedFlow<Account?>(replay = 1)
        if (initial != null) sessionFlow.tryEmit(initial)
        val sm = mockk<SessionManager>(relaxed = true)
        every { sm.currentAccount } returns sessionFlow
        return sm to sessionFlow
    }

    @Before
    fun setUp() {
        mainDispatcher = UnconfinedTestDispatcher()
        kotlinx.coroutines.Dispatchers.setMain(mainDispatcher)
        accountUidSetting = FakeSettings(42L)
        aggregateSettings = FakeSettings(com.huanchengfly.tieba.post.core.data.model.settings.AggregateFeedSettings())
        habitSettings = FakeSettings(com.huanchengfly.tieba.post.core.data.model.settings.HabitSettings())
        pinnedFlow = MutableStateFlow(listOf(LikedForum(id = 10L, name = "测试吧A", avatar = "", level = "12")))
        likedFlow = MutableStateFlow(emptyList())
        historyFlow = MutableStateFlow(emptyList())
        baselinesFlow = MutableStateFlow(emptyMap())
        homeRepo = mockk(relaxed = true)
        historyRepo = mockk(relaxed = true)
        settingsRepo = mockk(relaxed = true)
        every { settingsRepo.accountUid } returns accountUidSetting
        every { settingsRepo.aggregateFeedSettings } returns aggregateSettings
        every { settingsRepo.habitSettings } returns habitSettings
        every { homeRepo.observePinnedForumsList() } returns pinnedFlow
        every { homeRepo.getLikedForums() } returns likedFlow
        every { historyRepo.getForumHistoryTop10() } returns historyFlow
        every { historyRepo.observeThreadReadBaselines() } returns baselinesFlow
    }

    @After
    fun tearDown() {
        createdVms.forEach { runCatching { it.viewModelScope.cancel() } }
        createdVms.clear()
        kotlinx.coroutines.Dispatchers.resetMain()
    }

    private fun thread(
        id: Long,
        time: Long,
        forumName: String = "测试吧A",
        replyNum: Int = 0,
        blocked: Boolean = false,
    ) = ThreadItem(
        id = id,
        author = Author(id = 1L, name = "楼主", avatarUrl = ""),
        title = "标题$id",
        lastTimeMill = time,
        replyNum = replyNum,
        blocked = blocked,
        simpleForum = Triple(10L, forumName, "avatar.png"),
    )

    private fun createVm(
        forumRepo: ForumRepository,
        sessionManager: SessionManager? = null,
    ): AggregateFeedViewModel {
        val sm = sessionManager ?: fakeSession(account(42L)).first
        val vm = AggregateFeedViewModel(
            forumRepo = forumRepo,
            homeRepo = homeRepo,
            historyRepo = historyRepo,
            settingsRepo = settingsRepo,
            ioDispatcher = UnconfinedTestDispatcher(mainDispatcher.scheduler),
            defaultDispatcher = StandardTestDispatcher(mainDispatcher.scheduler),
            sessionManager = sm,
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
        advanceUntilIdle()
        assertFalse(vm.uiState.value.isRefreshing)
        assertFalse(vm.uiState.value.isInitialLoading)
        assertTrue(vm.uiState.value.data.isNotEmpty())

        val callsBeforeFirst = callCount.get()
        vm.refresh(forceReload = true)
        advanceUntilIdle()
        val afterFirst = vm.uiState.value
        assertFalse(afterFirst.isRefreshing)
        assertTrue(afterFirst.data.isNotEmpty())
        assertTrue(callCount.get() > callsBeforeFirst)
        val callsAfterFirst = callCount.get()
        assertEquals(listOf(callsAfterFirst.toLong()), afterFirst.data.map { it.id })

        vm.refresh(forceReload = true)
        advanceUntilIdle()
        val afterSecond = vm.uiState.value
        assertFalse(afterSecond.isRefreshing)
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

        shouldFail = true
        vm.refresh(forceReload = true)
        advanceUntilIdle()
        assertFalse("isRefreshing stuck after all sources failed", vm.uiState.value.isRefreshing)
        assertFalse("isInitialLoading stuck after failure", vm.uiState.value.isInitialLoading)
        assertNotNull(vm.uiState.value.error)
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

        val failed = listOf(ForumPageFetchResult(f, 1, null, hasMore = false))
        val failedOutcome = AggregateRefreshEngine.computeRefreshOutcome(listOf(f), failed, emptyList())
        assertTrue(failedOutcome.items.isEmpty())
        assertNotNull(failedOutcome.error)
    }

    // ------------------------------------------------------------------
    // Cold-start regressions for S24+ "loading 一会后显示 这里什么都没有"
    // ------------------------------------------------------------------

    /**
     * Root-cause A reproduction:
     * On cold start, `planFlow` used to emit a synthetic `onStart { emit(emptyList()) }` empty plan
     * (logged-in `FollowedFallback(empty)` -> `plan.forums.isEmpty()` branch sets `isInitialLoading=false`,
     * `data=emptyList()`, `isRefreshing=false`) before the real pinned list arrived from Room.
     * Worse, if a pinned forum's avatar/level enrich pass or DB write briefly emitted an empty/different
     * list or two distinct `pinned` snapshots, a cancelled job or empty intermediate emission could leave
     * `isInitialLoading == false && data.isEmpty() && error == null` -> `StateScreen` shows `这里什么都没有`.
     */
    @Test
    fun coldStartSyntheticEmptyThenRealPinnedNeverLandsInFalseEmptyState() = runTest(mainDispatcher) {
        // Model real HomeRepositoryImpl.observePinnedForumsList(): cold Flow that emits nothing
        // until Room DAO query returns (no synthetic empty placeholder).
        val sixNames = listOf("都市传说", "f1", "哀伤雪刃", "台风", "电纸书", "开源掌机")
        every { homeRepo.observePinnedForumsList() } returns flow {
            kotlinx.coroutines.delay(120)
            emit(sixNames.mapIndexed { i, n -> LikedForum(id = (i + 1).toLong(), name = n, avatar = "a$i", level = "Lv.11") })
        }
        val forumRepo = mockk<ForumRepository>()
        coEvery { forumRepo.loadPage(any(), any(), any(), true) } answers {
            ThreadItemList(listOf(thread(firstArg<String>().hashCode().toLong(), 1000L, firstArg())), emptyList(), hasMore = true)
        }

        val vm = createVm(forumRepo)
        // At cold-start t=0 before Room query returns, must remain on loading indicator, NOT empty.
        assertTrue("must stay in initial loading before real pinned plan arrives", vm.uiState.value.isInitialLoading)
        assertTrue(vm.uiState.value.data.isEmpty())

        advanceUntilIdle()
        val s = vm.uiState.value
        assertFalse(s.isInitialLoading)
        assertFalse(s.isRefreshing)
        assertNull(s.error)
        assertEquals(6, s.data.size)
    }

    @Test
    fun cancelledColdStartPlanJobNeverClearsLoadingForNewPlan() = runTest(mainDispatcher) {
        val six = listOf("都市传说", "f1", "哀伤雪刃", "台风", "电纸书", "开源掌机")
        val gate = kotlinx.coroutines.CompletableDeferred<Unit>()
        val planBEntered = AtomicInteger(0)
        val forumRepo = mockk<ForumRepository>()
        coEvery { forumRepo.loadPage(any(), any(), any(), true) } coAnswers {
            val forum = firstArg<String>()
            if (forum.endsWith("1")) {
                // Plan A forum ("吧1") suspends until cancelled.
                gate.await()
            } else {
                planBEntered.incrementAndGet()
            }
            ThreadItemList(listOf(thread(forum.hashCode().toLong(), 5000L, forum)), emptyList(), hasMore = true)
        }

        val vm = createVm(forumRepo)
        // Replace initial single pinned plan with Plan A whose requests all block on the gate.
        pinnedFlow.value = listOf(LikedForum(id = 101L, name = "吧1", level = "Lv.1"))
        runCurrent()
        assertTrue(vm.uiState.value.isInitialLoading)
        // Baseline calls from the transient initial 测试吧A plan before Plan A replaced it.
        val baseline = planBEntered.get()

        // Plan A gets cancelled mid-flight by a plan change to Plan B ("吧2", ...).
        pinnedFlow.value = six.mapIndexed { i, n -> LikedForum(id = (i + 1).toLong(), name = "吧${i + 2}", level = "Lv.2") }
        advanceUntilIdle()
        gate.complete(Unit)

        val s = vm.uiState.value
        assertFalse(s.isInitialLoading)
        assertFalse(s.isRefreshing)
        assertNull(s.error)
        assertEquals(6, planBEntered.get() - baseline)
        assertEquals(6, s.data.size)
        assertTrue("new plan must produce non-empty merged feed after old job cancelled: $s", s.data.isNotEmpty())
    }

    /**
     * Root-cause C reproduction: all 6 forum requests fail on cold start (e.g. session/BDUSS not yet in
     * `currentAccount` replayCache or transient network drop). Must NOT swallow into `error == null` +
     * `data.isEmpty()` empty state. After ONE bounded auto-retry succeeds, feed must render automatically
     * without the user tapping 刷新.
     */
    @Test
    fun coldStartAllForumsFailOnceThenAutoRetrySucceedsWithoutManualRefresh() = runTest(mainDispatcher) {
        val forumRepo = mockk<ForumRepository>()
        var batch = 0
        coEvery { forumRepo.loadPage(any(), any(), any(), any()) } answers {
            val currentBatch = if (arg<String>(0) == "都市传说") ++batch else batch
            if (currentBatch == 1) throw RuntimeException("cold start transient failure")
            ThreadItemList(listOf(thread(currentBatch * 100L, 900L, firstArg())), emptyList(), hasMore = true)
        }

        val vm = createVm(forumRepo)
        advanceUntilIdle()

        // Retry delay (1500ms) elapses via virtual scheduler; verify no manual refresh() was called.
        assertTrue("cold-start auto-retry should recover automatically", vm.uiState.value.data.isNotEmpty())
        assertNull(vm.uiState.value.error)
        assertFalse(vm.uiState.value.isInitialLoading)
        assertFalse(vm.uiState.value.isRefreshing)
    }

    @Test
    fun coldStartAllForumsFailPermanentlySurfacesErrorNotEmptyState() = runTest(mainDispatcher) {
        pinnedFlow.value = listOf(
            "都市传说", "f1", "哀伤雪刃", "台风", "电纸书", "开源掌机"
        ).mapIndexed { i, n -> LikedForum(id = (i + 1).toLong(), name = n, level = "Lv.1") }
        val forumRepo = mockk<ForumRepository>()
        val calls = AtomicInteger(0)
        coEvery { forumRepo.loadPage(any(), any(), any(), any()) } answers {
            calls.incrementAndGet()
            throw RuntimeException("persistent auth/network failure")
        }

        val vm = createVm(forumRepo)
        advanceUntilIdle()

        val s = vm.uiState.value
        assertFalse(s.isInitialLoading)
        assertFalse(s.isRefreshing)
        assertTrue("cold-start load should retry once (6 + 6 = 12 calls), got ${calls.get()}", calls.get() == 12)
        assertTrue(s.data.isEmpty())
        assertNotNull("all-forums-failed must surface error instead of 这里什么都没有", s.error)
        assertEquals("guest_empty" != s.sourcePlan.sourceKey(), true)

        // Manual refresh also forces fresh network (forceNew = true) and clears error on success.
        coEvery { forumRepo.loadPage(any(), any(), any(), true) } answers {
            ThreadItemList(listOf(thread(77L, 1000L, firstArg())), emptyList(), hasMore = true)
        }
        vm.refresh(forceReload = true)
        advanceUntilIdle()
        assertNull(vm.uiState.value.error)
        assertTrue(vm.uiState.value.data.isNotEmpty())
    }

    @Test
    fun coldStartWaitsForSessionCurrentAccountBeforeFetchingLoggedInForums() = runTest(mainDispatcher) {
        val sessionState = MutableSharedFlow<Account?>(replay = 1)
        val sm = mockk<SessionManager>(relaxed = true)
        every { sm.currentAccount } returns sessionState

        val forumRepo = mockk<ForumRepository>()
        val fetchCountAtAccountReady = mutableListOf<Int>()
        coEvery { forumRepo.loadPage(any(), any(), any(), true) } answers {
            fetchCountAtAccountReady.add(if (sessionState.replayCache.firstOrNull()?.uid == 42L) 1 else 0)
            ThreadItemList(listOf(thread(55L, 1000L, firstArg())), emptyList(), hasMore = true)
        }

        val vm = createVm(forumRepo, sessionManager = sm)
        runCurrent()
        // Session has not emitted account row yet -> zero network requests fired prematurely.
        assertEquals(0, fetchCountAtAccountReady.size)
        assertTrue(vm.uiState.value.isInitialLoading)

        sessionState.emit(account(42L))
        advanceUntilIdle()
        assertTrue(fetchCountAtAccountReady.isNotEmpty())
        assertTrue("every fetch must observe session account ready", fetchCountAtAccountReady.all { it == 1 })
        assertTrue(vm.uiState.value.data.isNotEmpty())
        assertFalse(vm.uiState.value.isInitialLoading)
    }

    @Test
    fun guestPlanWithoutSessionAccountStillAutoLoadsHistoryForums() = runTest(mainDispatcher) {
        accountUidSetting.emit(-1L)
        historyFlow.value = listOf(
            com.huanchengfly.tieba.post.core.database.model.ForumHistory(
                id = 99L, name = "历史吧", avatar = "h.png", timestamp = System.currentTimeMillis(),
            )
        )
        val sessionState = MutableSharedFlow<Account?>(replay = 1)
        sessionState.emit(null)
        val sm = mockk<SessionManager>(relaxed = true)
        every { sm.currentAccount } returns sessionState

        val forumRepo = mockk<ForumRepository>()
        coEvery { forumRepo.loadPage("历史吧", 1, any(), true) } returns
            ThreadItemList(listOf(thread(88L, 800L, "历史吧")), emptyList(), hasMore = true)

        val vm = createVm(forumRepo, sessionManager = sm)
        advanceUntilIdle()

        assertTrue(vm.uiState.value.sourcePlan is AggregateFeedMerger.SourcePlan.RecentHistory)
        assertEquals(listOf(88L), vm.uiState.value.data.map { it.id })
        assertFalse(vm.uiState.value.isInitialLoading)
        assertNull(vm.uiState.value.error)
    }

    @Test
    fun partialForumFailureStillDisplaysSuccessfulForumsThreads() = runTest(mainDispatcher) {
        pinnedFlow.value = listOf(
            LikedForum(id = 1L, name = "A吧", level = "Lv.5"),
            LikedForum(id = 2L, name = "B吧", level = "Lv.5"),
        )
        val forumRepo = mockk<ForumRepository>()
        coEvery { forumRepo.loadPage("A吧", 1, any(), true) } throws RuntimeException("A failed")
        coEvery { forumRepo.loadPage("B吧", 1, any(), true) } returns
            ThreadItemList(listOf(thread(101L, 500L, "B吧")), emptyList(), hasMore = true)

        val vm = createVm(forumRepo)
        advanceUntilIdle()

        val s = vm.uiState.value
        assertEquals(listOf(101L), s.data.map { it.id })
        assertNull(s.error)
        assertFalse(s.isInitialLoading)
        assertFalse(s.isRefreshing)
    }

    @Test
    fun reselectRefreshIsIgnoredWhileRefreshInFlightAndRunsWhenIdle() = runTest(mainDispatcher) {
        val forumRepo = mockk<ForumRepository>()
        val invocation = AtomicInteger(0)
        val gate = CompletableDeferred<Unit>()
        coEvery { forumRepo.loadPage("测试吧A", 1, any(), true) } coAnswers {
            val n = invocation.incrementAndGet()
            if (n == 2) gate.await()
            ThreadItemList(listOf(thread(n.toLong(), 1000L + n)), emptyList(), hasMore = true)
        }
        val vm = createVm(forumRepo)
        advanceUntilIdle()
        assertFalse(vm.uiState.value.isRefreshing)
        val initialCalls = invocation.get()

        vm.onReselectRefresh()
        runCurrent()
        assertTrue(vm.uiState.value.isRefreshing)
        assertEquals(initialCalls + 1, invocation.get())

        // Reentry while refreshing must not start a second fetch or restart the indicator.
        vm.onReselectRefresh()
        runCurrent()
        assertEquals(initialCalls + 1, invocation.get())

        gate.complete(Unit)
        advanceUntilIdle()
        assertFalse(vm.uiState.value.isRefreshing)
        val callsAfterFirst = invocation.get()

        vm.onReselectRefresh()
        advanceUntilIdle()
        assertEquals(callsAfterFirst + 1, invocation.get())
        assertFalse(vm.uiState.value.isRefreshing)
    }

    @Test
    fun manualRefreshBeforePlanArrivesAwaitsRealPinnedPlanInsteadOfResolvingEmpty() = runTest(mainDispatcher) {
        pinnedFlow.value = emptyList()
        // Slow pinned Room query emits non-empty only after 300ms so manual refresh arrives first.
        every { homeRepo.observePinnedForumsList() } returns flow {
            kotlinx.coroutines.delay(300)
            emit(listOf(LikedForum(id = 1L, name = "慢吧", level = "Lv.9")))
        }
        accountUidSetting.emit(42L)

        val forumRepo = mockk<ForumRepository>()
        coEvery { forumRepo.loadPage("慢吧", 1, any(), true) } returns
            ThreadItemList(listOf(thread(66L, 600L, "慢吧")), emptyList(), hasMore = true)

        val vm = createVm(forumRepo)
        vm.refresh(forceReload = true)
        advanceUntilIdle()

        val s = vm.uiState.value
        assertFalse(s.isInitialLoading)
        assertFalse(s.isRefreshing)
        assertEquals(listOf(66L), s.data.map { it.id })
    }

    @Test
    fun readStatesResolveFromBaselinesAndRespectHabitSetting() = runTest(mainDispatcher) {
        val forumRepo = mockk<ForumRepository>()
        coEvery { forumRepo.loadPage("测试吧A", 1, any(), true) } returns ThreadItemList(
            listOf(
                thread(1L, 300L, replyNum = 10),
                thread(2L, 200L, replyNum = 20),
                thread(3L, 100L, replyNum = 30),
                thread(4L, 50L, replyNum = 40),
            ),
            emptyList(),
            hasMore = false,
        )
        baselinesFlow.value = mapOf(1L to 10, 2L to 15, 3L to null)
        val vm = createVm(forumRepo)
        advanceUntilIdle()

        val states = vm.uiState.value.readStates
        assertEquals(com.huanchengfly.tieba.post.ui.models.ThreadTitleVisual.Dimmed, states[1L]!!.titleVisual)
        assertNull(states[1L]!!.newReplyBadge)
        assertEquals("+5", states[2L]!!.newReplyBadge)
        assertEquals(com.huanchengfly.tieba.post.ui.models.ThreadTitleVisual.Normal, states[2L]!!.titleVisual)
        assertTrue(states[3L]!!.legacyBaselineMissing)
        assertEquals(com.huanchengfly.tieba.post.ui.models.ThreadTitleVisual.Dimmed, states[3L]!!.titleVisual)
        assertNull(states[3L]!!.newReplyBadge)
        assertEquals(com.huanchengfly.tieba.post.ui.models.ThreadTitleVisual.Normal, states[4L]!!.titleVisual)
        assertFalse(states[4L]!!.isRead)

        habitSettings.emit(com.huanchengfly.tieba.post.core.data.model.settings.HabitSettings(readStateEnabled = false))
        advanceUntilIdle()
        assertTrue(vm.uiState.value.readStates.values.all {
            it.titleVisual == com.huanchengfly.tieba.post.ui.models.ThreadTitleVisual.Normal &&
                it.newReplyBadge == null && !it.isRead
        })
    }

    @Test
    fun excludingForumPersistsAndRemovesItFromActivePlanButKeepsAllForums() = runTest(mainDispatcher) {
        val forumRepo = mockk<ForumRepository>()
        coEvery { forumRepo.loadPage(any(), any(), any(), any()) } returns ThreadItemList(
            listOf(thread(1L, 100L)), emptyList(), hasMore = false
        )
        val vm = createVm(forumRepo)
        advanceUntilIdle()
        vm.onForumFilterSelected("测试吧A")
        assertEquals("测试吧A", vm.uiState.value.selectedForumFilter)

        vm.onForumExcludedChanged("测试吧A", true)
        advanceUntilIdle()

        val state = vm.uiState.value
        assertTrue("测试吧A" in state.excludedForums)
        assertTrue(state.allForums.any { it.name == "测试吧A" })
        assertTrue(state.sourcePlan.forums.none { it.name == "测试吧A" })
        assertNull(state.selectedForumFilter)
        assertTrue(state.data.isEmpty())
        assertTrue(aggregateSettings.snapshot().excludedForums.contains("测试吧A"))

        vm.onForumExcludedChanged("测试吧A", false)
        advanceUntilIdle()
        assertEquals(listOf("测试吧A"), vm.uiState.value.sourcePlan.forums.map { it.name })
        assertFalse(aggregateSettings.snapshot().excludedForums.contains("测试吧A"))
    }

    @Test
    fun maxItemsPerForumSettingCapsFeedImmediately() = runTest(mainDispatcher) {
        val forumRepo = mockk<ForumRepository>()
        val items = (1..8).map { index -> thread(index.toLong(), 1000L - index, replyNum = index) }
        coEvery { forumRepo.loadPage(any(), any(), any(), any()) } returns ThreadItemList(
            items, emptyList(), hasMore = false
        )
        val vm = createVm(forumRepo)
        advanceUntilIdle()
        assertEquals(8, vm.uiState.value.data.size)

        aggregateSettings.save { it.copy(maxItemsPerForum = 3) }
        advanceUntilIdle()
        val state = vm.uiState.value
        assertEquals(3, state.maxItemsPerForum)
        assertEquals(3, state.data.size)
        assertEquals(listOf(1L, 2L, 3L), state.data.map { it.id })

        vm.onMaxItemsPerForumSelected(0)
        advanceUntilIdle()
        assertEquals(0, vm.uiState.value.maxItemsPerForum)
        assertEquals(8, vm.uiState.value.data.size)
    }

    @Test
    fun sharePercentSettingAndForumFilterValidation() = runTest(mainDispatcher) {
        val forumRepo = mockk<ForumRepository>()
        val items = (1..6).map { index -> thread(index.toLong(), 1000L - index) } +
            (7..10).map { index -> thread(index.toLong(), 1000L - index, forumName = "测试吧B") }
        coEvery { forumRepo.loadPage("测试吧A", 1, any(), true) } returns ThreadItemList(
            items.filter { it.simpleForum.second == "测试吧A" }, emptyList(), hasMore = false
        )
        val vm = createVm(forumRepo)
        advanceUntilIdle()
        assertTrue(vm.uiState.value.data.isNotEmpty())

        vm.onMaxSharePercentSelected(150)
        advanceUntilIdle()
        assertEquals(100, aggregateSettings.snapshot().maxSharePercent)

        vm.onMaxSharePercentSelected(-5)
        advanceUntilIdle()
        assertEquals(0, aggregateSettings.snapshot().maxSharePercent)

        vm.onForumFilterSelected("不存在的吧")
        assertNull(vm.uiState.value.selectedForumFilter)
        vm.onForumFilterSelected("测试吧A")
        assertEquals("测试吧A", vm.uiState.value.selectedForumFilter)
    }

    @Test
    fun refreshAndLoadMoreDropThreadsBlockedByForumAuthorOrKeyword() = runTest(mainDispatcher) {
        val forumRepo = mockk<ForumRepository>()
        coEvery { forumRepo.loadPage(any(), any(), any(), any()) } answers {
            val page = arg<Int>(1)
            ThreadItemList(
                listOf(
                    thread(1L, 1000L, replyNum = 5, blocked = true),
                    thread(2L, 900L, replyNum = 5),
                ),
                emptyList(),
                hasMore = page == 1,
            )
        }
        val vm = createVm(forumRepo)
        advanceUntilIdle()
        assertEquals(listOf(2L), vm.uiState.value.data.map { it.id })

        vm.refresh(forceReload = true)
        advanceUntilIdle()
        assertEquals(listOf(2L), vm.uiState.value.data.map { it.id })

        vm.loadMore()
        advanceUntilIdle()
        assertEquals(listOf(2L), vm.uiState.value.data.map { it.id })
    }

    @Test
    fun allForumsExcludedRefreshAndReselectNeverSurfaceTimeoutError() = runTest(mainDispatcher) {
        val forumRepo = mockk<ForumRepository>()
        val calls = AtomicInteger(0)
        coEvery { forumRepo.loadPage(any(), any(), any(), any()) } answers {
            calls.incrementAndGet()
            ThreadItemList(listOf(thread(1L, 1000L)), emptyList(), hasMore = false)
        }
        val vm = createVm(forumRepo)
        advanceUntilIdle()

        vm.onForumExcludedChanged("测试吧A", true)
        advanceUntilIdle()
        val excludedState = vm.uiState.value
        assertTrue(excludedState.sourcePlan.forums.isEmpty())
        assertTrue(excludedState.allForums.isNotEmpty())
        val callsAfterExclude = calls.get()

        vm.onReselectRefresh()
        advanceUntilIdle()
        assertNull("all-excluded reselect refresh must not set timeout error", vm.uiState.value.error)
        assertFalse(vm.uiState.value.isRefreshing)
        assertTrue(vm.uiState.value.sourcePlan.forums.isEmpty())
        assertEquals(callsAfterExclude, calls.get())

        vm.refresh(forceReload = true)
        advanceUntilIdle()
        val refreshedState = vm.uiState.value
        assertNull("all-excluded manual refresh must not set timeout error", refreshedState.error)
        assertFalse(refreshedState.isRefreshing)
        assertFalse(refreshedState.isInitialLoading)
        assertTrue(refreshedState.sourcePlan.forums.isEmpty())
        assertTrue(refreshedState.allForums.isNotEmpty())
        assertEquals(callsAfterExclude, calls.get())
    }

    @Test
    fun onThreadBlockedRemovesMatchingThreadsImmediately() = runTest(mainDispatcher) {
        val forumRepo = mockk<ForumRepository>()
        coEvery { forumRepo.loadPage(any(), any(), any(), any()) } returns ThreadItemList(
            listOf(thread(1L, 300L), thread(2L, 200L), thread(3L, 100L)),
            emptyList(),
            hasMore = false,
        )
        val vm = createVm(forumRepo)
        advanceUntilIdle()
        assertEquals(3, vm.uiState.value.data.size)

        vm.onThreadBlocked { it.id == 2L }
        assertEquals(listOf(1L, 3L), vm.uiState.value.data.map { it.id })
    }
}