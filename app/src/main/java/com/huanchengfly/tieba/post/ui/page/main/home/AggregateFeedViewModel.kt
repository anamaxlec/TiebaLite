package com.huanchengfly.tieba.post.ui.page.main.home

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.huanchengfly.tieba.post.components.SessionManager
import com.huanchengfly.tieba.post.core.common.Dispatcher
import com.huanchengfly.tieba.post.core.common.TbDispatchers.Default
import com.huanchengfly.tieba.post.core.common.TbDispatchers.IO
import com.huanchengfly.tieba.post.core.data.model.settings.AggregateFeedSettings
import com.huanchengfly.tieba.post.core.data.model.settings.ForumSortType
import com.huanchengfly.tieba.post.core.data.repository.user.SettingsRepository
import com.huanchengfly.tieba.post.core.network.exception.NoConnectivityException
import com.huanchengfly.tieba.post.repository.ForumRepository
import com.huanchengfly.tieba.post.repository.HistoryRepository
import com.huanchengfly.tieba.post.repository.HomeRepository
import com.huanchengfly.tieba.post.ui.models.ThreadItem
import com.huanchengfly.tieba.post.ui.models.ThreadItemList
import com.huanchengfly.tieba.post.ui.models.ThreadReadUiState
import com.huanchengfly.tieba.post.ui.models.ThreadReadStateResolver
import com.huanchengfly.tieba.post.ui.models.observeThreadReadState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import javax.inject.Inject

@Immutable
data class AggregateFeedUiState(
    val sourcePlan: AggregateFeedMerger.SourcePlan = AggregateFeedMerger.SourcePlan.Pinned(emptyList()),
    val data: List<ThreadItem> = emptyList(),
    val isRefreshing: Boolean = false,
    /**
     * True from cold-start creation until the first non-empty source plan has finished its initial
     * load (or resolved to a genuinely empty source / explicit error). Keeps [AggregateFeedPage] on
     * the loading indicator instead of flashing `这里什么都没有` while sources/session are warming up.
     */
    val isInitialLoading: Boolean = true,
    val isLoadingMore: Boolean = false,
    val hasMore: Boolean = true,
    val error: Throwable? = null,
    val refreshTimestamp: Long = 0L,
    /** Unfiltered source plan (before user exclusions) used by the per-forum management sheet. */
    val allForums: List<AggregateFeedMerger.SourceForum> = emptyList(),
    val excludedForums: Set<String> = emptySet(),
    val maxItemsPerForum: Int = 0,
    val maxSharePercent: Int = 0,
    /** In-place "filter by forum" chip selection; null = 全部. */
    val selectedForumFilter: String? = null,
    val readStates: Map<Long, ThreadReadUiState> = emptyMap(),
)

/** Result of a single forum page fetch for the pure refresh/merge engine. */
data class ForumPageFetchResult(
    val forum: AggregateFeedMerger.SourceForum,
    val pageLoaded: Int,
    val threads: List<ThreadItem>?,
    val hasMore: Boolean,
) {
    val succeeded: Boolean get() = threads != null
}

/**
 * Pure, dispatcher-independent page merge + cursor calculation for AggregateFeed.
 * Used directly by unit tests and by [AggregateFeedViewModel].
 */
object AggregateRefreshEngine {

    data class RefreshOutcome(
        val items: List<ThreadItem>,
        val cursors: Map<String, AggregateFeedMerger.ForumCursor>,
        val hasMore: Boolean,
        val error: Throwable?,
    )

    fun computeRefreshOutcome(
        planForums: List<AggregateFeedMerger.SourceForum>,
        fetchResults: List<ForumPageFetchResult>,
        previousData: List<ThreadItem>,
        fallbackToExistingOnAllFailed: Boolean = true,
    ): RefreshOutcome {
        val allFailed = fetchResults.isNotEmpty() && fetchResults.none { it.succeeded }
        if (allFailed) {
            return RefreshOutcome(
                items = previousData,
                cursors = emptyMap(),
                hasMore = previousData.isNotEmpty(),
                error = NoConnectivityException("聚合源贴吧请求全部失败，请稍后重试"),
            )
        }
        val resultByForum = fetchResults.associateBy { it.forum.name }
        val batches = planForums.map { resultByForum[it.name]?.threads }
        val effectivePreserve = false

        val merged = AggregateFeedMerger.mergeBatch(
            batches = batches,
            existing = if (effectivePreserve) previousData else emptyList(),
            idSelector = { it.id },
            forumKeySelector = { it.simpleForum.first },
            timeSelector = { it.lastTimeMill },
            isPinned = { it.isTop },
            preserveExistingPrefix = effectivePreserve,
        )

        val cursors = linkedMapOf<String, AggregateFeedMerger.ForumCursor>()
        planForums.forEach { forum ->
            val r = resultByForum[forum.name]
            cursors[forum.name] = if (r != null && r.succeeded) {
                AggregateFeedMerger.ForumCursor(forum.name, r.pageLoaded + 1, r.hasMore)
            } else {
                // Keep a failed source eligible for the next load-more retry.
                AggregateFeedMerger.ForumCursor(forum.name, 1, hasMore = true)
            }
        }

        return RefreshOutcome(
            items = merged.items,
            cursors = cursors,
            hasMore = cursors.values.any { it.hasMore },
            error = null,
        )
    }

    fun computeLoadMoreOutcome(
        planForums: List<AggregateFeedMerger.SourceForum>,
        currentCursors: Map<String, AggregateFeedMerger.ForumCursor>,
        fetchResults: List<ForumPageFetchResult>,
        currentData: List<ThreadItem>,
    ): RefreshOutcome {
        val resultByForum = fetchResults.associateBy { it.forum.name }
        val requestedNames = fetchResults.map { it.forum.name }.distinct()
        val batches = requestedNames.map { resultByForum[it]?.threads }

        val merged = AggregateFeedMerger.mergeBatch(
            batches = batches,
            existing = currentData,
            idSelector = { it.id },
            forumKeySelector = { it.simpleForum.first },
            timeSelector = { it.lastTimeMill },
            isPinned = { it.isTop },
            preserveExistingPrefix = true,
        )

        val nextCursors = currentCursors.toMutableMap()
        fetchResults.forEach { r ->
            if (r.succeeded) {
                nextCursors[r.forum.name] = AggregateFeedMerger.ForumCursor(
                    r.forum.name,
                    r.pageLoaded + 1,
                    r.hasMore,
                )
            }
        }
        return RefreshOutcome(
            items = merged.items,
            cursors = nextCursors,
            hasMore = nextCursors.values.any { it.hasMore },
            error = null,
        )
    }
}

/**
 * Re:Source / Flare multi-pinned-forum aggregate feed ViewModel.
 *
 * Refresh guarantees:
 * - Source plans combine REAL first emissions of pinned/liked/history flows (no synthetic `onStart`
 *   `emptyList()`), so cold start never launches a bogus guest/empty plan that cancels the real one.
 * - For logged-in users, first-screen fetches await `SessionManager.currentAccount` to emit the
 *   matching account credentials (BDUSS/stoken) before hitting `frsPage`, bounded by a timeout.
 * - A cancelled `refreshJob` (`refreshGeneration` mismatch) NEVER resets `isRefreshing` or
 *   `isInitialLoading`, never clears `data`, and never overwrites the newer job's state.
 * - Cold-start auto-load gets ONE bounded retry if every source fails transiently; if all sources
 *   still fail and `data` is empty, `error` is surfaced (never swallowed as `这里什么都没有`).
 * - Manual refresh always forces fresh network (`forceNew = true`), matching auto-load semantics.
 */
@HiltViewModel
class AggregateFeedViewModel @Inject constructor(
    private val forumRepo: ForumRepository,
    homeRepo: HomeRepository,
    historyRepo: HistoryRepository,
    private val settingsRepo: SettingsRepository,
    @Dispatcher(IO) private val ioDispatcher: CoroutineDispatcher,
    @Dispatcher(Default) private val defaultDispatcher: CoroutineDispatcher,
    private val sessionManager: SessionManager,
) : ViewModel() {

    private val _uiState = MutableStateFlow(AggregateFeedUiState())
    val uiState: StateFlow<AggregateFeedUiState> = _uiState

    private var cursors = mapOf<String, AggregateFeedMerger.ForumCursor>()
    private var refreshJob: Job? = null
    private var loadMoreJob: Job? = null
    private var refreshGeneration: Long = 0L
    private var lastAutoRefreshedPlanKey: String? = null
    private var latestAccountUid: Long = -1L

    /**
     * Cold source-plan pipeline over REAL first emissions (all upstream Room/Settings flows are
     * cold flows backed by database queries — none of them needs a synthetic `onStart` placeholder).
     */
    private val planWithUidFlow: Flow<AggregatePlanSnapshot> = run {
        val accountUid = settingsRepo.accountUid
            .map { it }
            .distinctUntilChanged()
        val pinned = homeRepo.observePinnedForumsList()
            .map { list ->
                list.map {
                    AggregateFeedMerger.SourceForum(it.id, it.name, it.avatar, AggregateFeedMerger.parseLevel(it.level))
                }
            }
            .catch { emit(emptyList()) }
        val liked = homeRepo.getLikedForums()
            .map { list ->
                list.map {
                    AggregateFeedMerger.SourceForum(it.id, it.name, it.avatar, AggregateFeedMerger.parseLevel(it.level))
                }
            }
            .catch { emit(emptyList()) }
        val recent = historyRepo.getForumHistoryTop10()
            .map { list -> list.map { AggregateFeedMerger.SourceForum(it.id, it.name, it.avatar, 0) } }
            .catch { emit(emptyList()) }

        val basePlan = combine(accountUid, pinned, liked, recent) { uid, p, l, r ->
            uid to AggregateFeedMerger.selectSourcePlan(
                isLoggedIn = uid > 0L,
                pinned = p,
                liked = l,
                recent = r,
            )
        }
        combine(
            basePlan,
            settingsRepo.aggregateFeedSettings.map { it.excludedForums }.distinctUntilChanged(),
        ) { (uid, plan), excluded ->
            AggregatePlanSnapshot(
                uid = uid,
                basePlan = plan,
                activePlan = AggregateFeedMerger.run { plan.withExcludedForums(excluded) },
                excluded = excluded,
            )
        }
            .distinctUntilChanged { old, new ->
                old.uid == new.uid &&
                    old.basePlan.sourceKey() == new.basePlan.sourceKey() &&
                    old.activePlan.sourceKey() == new.activePlan.sourceKey() &&
                    old.excluded == new.excluded
            }
            .catch { emit(AggregatePlanSnapshot(-1L, AggregateFeedMerger.SourcePlan.GuestEmpty, AggregateFeedMerger.SourcePlan.GuestEmpty)) }
    }

    private data class AggregatePlanSnapshot(
        val uid: Long,
        val basePlan: AggregateFeedMerger.SourcePlan,
        val activePlan: AggregateFeedMerger.SourcePlan,
        val excluded: Set<String> = emptySet(),
    )

    @Volatile
    private var feedSettings: AggregateFeedSettings = AggregateFeedSettings()
    @Volatile
    private var latestBaselines: Map<Long, Int?> = emptyMap()
    @Volatile
    private var readStateEnabled: Boolean = true
    private var rawItems: List<ThreadItem> = emptyList()

    private fun withReadState(state: AggregateFeedUiState): AggregateFeedUiState = state.copy(
        readStates = ThreadReadStateResolver.resolveMap(latestBaselines, state.data, readStateEnabled)
    )

    private fun applyCaps(items: List<ThreadItem>): List<ThreadItem> = AggregateFeedMerger.applyFeedLimits(
        items = items,
        maxItemsPerForum = feedSettings.maxItemsPerForum,
        maxSharePercent = feedSettings.maxSharePercent,
        forumKeySelector = { it.simpleForum.second },
    )

    init {
        viewModelScope.launch {
            settingsRepo.aggregateFeedSettings.collect { settings ->
                val capsChanged = settings.maxItemsPerForum != feedSettings.maxItemsPerForum ||
                    settings.maxSharePercent != feedSettings.maxSharePercent
                feedSettings = settings
                _uiState.update { state -> withReadState(state.copy(
                    excludedForums = settings.excludedForums,
                    maxItemsPerForum = settings.maxItemsPerForum,
                    maxSharePercent = settings.maxSharePercent,
                )) }
                if (capsChanged) {
                    _uiState.update { state ->
                        withReadState(state.copy(data = applyCaps(rawItems), selectedForumFilter = state.selectedForumFilter?.takeIf { name ->
                            state.sourcePlan.forums.any { it.name == name }
                        }))
                    }
                }
            }
        }
        viewModelScope.launch {
            historyRepo.observeThreadReadState(settingsRepo)
                .collect { snapshot ->
                    latestBaselines = snapshot.baselines
                    readStateEnabled = snapshot.readStateEnabled
                    _uiState.update { withReadState(it) }
                }
        }
        viewModelScope.launch {
            planWithUidFlow.collect { snapshot ->
                val uid = snapshot.uid
                val plan = snapshot.activePlan
                latestAccountUid = uid
                val previousKey = _uiState.value.sourcePlan.sourceKey()
                _uiState.update { state ->
                    withReadState(state.copy(
                        sourcePlan = plan,
                        allForums = snapshot.basePlan.forums,
                        excludedForums = snapshot.excluded,
                        selectedForumFilter = state.selectedForumFilter?.takeIf { name ->
                            plan.forums.any { it.name == name }
                        },
                    ))
                }
                val key = plan.sourceKey()
                if (plan.forums.isEmpty()) {
                    lastAutoRefreshedPlanKey = null
                    // Invalidate in-flight refresh so its `finally` cannot touch state, then cancel.
                    ++refreshGeneration
                    refreshJob?.cancel()
                    loadMoreJob?.cancel()
                    cursors = emptyMap()
                    // GuestEmpty renders its own guide card; logged-in empty sources are truly empty.
                    rawItems = emptyList()
                    val guestEmpty = plan is AggregateFeedMerger.SourcePlan.GuestEmpty
                    _uiState.update {
                        withReadState(it.copy(
                            data = emptyList(),
                            isRefreshing = false,
                            isInitialLoading = false,
                            hasMore = if (guestEmpty) it.hasMore else false,
                            error = null,
                        ))
                    }
                } else if (key != lastAutoRefreshedPlanKey) {
                    lastAutoRefreshedPlanKey = key
                    val silent = _uiState.value.data.isNotEmpty() && previousKey == key
                    startRefresh(
                        silent = silent,
                        allowAutoRetry = true,
                        expectedUidHint = uid.takeIf { it > 0L },
                    )
                }
            }
        }
    }

    /**
     * Pull-to-refresh or programmatic refresh.
     * Never skips because `isRefreshing == true`: cancels the old job and starts a new page-1 fetch.
     */
    fun refresh(forceReload: Boolean = true, silent: Boolean = false) {
        // forceReload is kept for call-site compatibility; page-1 refresh always fetches forceNew = true.
        startRefresh(
            silent = silent,
            allowAutoRetry = false,
            expectedUidHint = latestAccountUid.takeIf { it > 0L },
        )
    }

    /**
     * Double-tap on the Home bottom-bar item.
     * Silently ignores the request while a refresh is already in flight (no reentry), and when
     * there are no feed sources to refresh (guest empty state).
     */
    fun onReselectRefresh() {
        val state = _uiState.value
        if (state.isRefreshing || state.isInitialLoading) return
        if (state.sourcePlan.forums.isEmpty()) return
        refresh(forceReload = true)
    }

    fun onForumFilterSelected(forumName: String?) {
        _uiState.update { state ->
            val resolved = forumName?.takeIf { name -> state.sourcePlan.forums.any { it.name == name } }
            state.copy(selectedForumFilter = resolved)
        }
    }

    fun onForumExcludedChanged(forumName: String, excluded: Boolean) {
        if (forumName.isBlank()) return
        viewModelScope.launch {
            settingsRepo.aggregateFeedSettings.save { current ->
                val updated = if (excluded) current.excludedForums + forumName else current.excludedForums - forumName
                current.copy(excludedForums = updated)
            }
        }
    }

    fun onMaxItemsPerForumSelected(value: Int) {
        viewModelScope.launch {
            settingsRepo.aggregateFeedSettings.save { it.copy(maxItemsPerForum = value.coerceAtLeast(0)) }
        }
    }

    fun onMaxSharePercentSelected(percent: Int) {
        viewModelScope.launch {
            settingsRepo.aggregateFeedSettings.save { it.copy(maxSharePercent = percent.coerceIn(0, 100)) }
        }
    }

    /** Immediately removes threads matching a freshly created block rule from the current feed. */
    fun onThreadBlocked(predicate: (ThreadItem) -> Boolean) {
        rawItems = rawItems.filterNot(predicate)
        _uiState.update { state ->
            withReadState(state.copy(data = state.data.filterNot(predicate)))
        }
    }

    private fun startRefresh(
        silent: Boolean,
        allowAutoRetry: Boolean,
        expectedUidHint: Long?,
    ) {
        val snapshot = _uiState.value
        if (snapshot.sourcePlan.forums.isEmpty() && snapshot.allForums.isNotEmpty()) {
            // Every source forum has been manually excluded: keep the "all excluded" empty state
            // instead of waiting 8s for a plan that can never become non-empty and timing out.
            _uiState.update {
                it.copy(isRefreshing = false, isInitialLoading = false, error = null)
            }
            return
        }
        refreshJob?.cancel()
        loadMoreJob?.cancel()
        val gen = ++refreshGeneration

        val job = viewModelScope.launch {
            try {
                val currentPlan = _uiState.value.sourcePlan.takeIf { it.forums.isNotEmpty() }
                val resolvedPair = currentPlan?.let {
                    (expectedUidHint ?: latestAccountUid.takeIf { u -> u > 0L } ?: 0L) to it
                } ?: withTimeoutOrNull(PLAN_AWAIT_TIMEOUT_MS) {
                    planWithUidFlow.first { it.activePlan.forums.isNotEmpty() }
                        .let { it.uid to it.activePlan }
                }

                if (refreshGeneration != gen) return@launch
                if (resolvedPair == null) {
                    // Sources never arrived (e.g. slow cold DB read): do not pretend success or empty.
                    _uiState.update {
                        it.copy(
                            isRefreshing = false,
                            isInitialLoading = false,
                            error = if (it.data.isEmpty()) NoConnectivityException("加载超时，请重试") else null,
                        )
                    }
                    return@launch
                }

                val (resolvedUid, plan) = resolvedPair
                val planKey = plan.sourceKey()
                lastAutoRefreshedPlanKey = planKey
                val showLoading = !silent || _uiState.value.data.isEmpty()
                _uiState.update {
                    it.copy(
                        sourcePlan = plan,
                        isRefreshing = showLoading,
                        isInitialLoading = it.data.isEmpty(),
                        error = null,
                    )
                }

                // Ensure the session's currentAccount SharedFlow has loaded the account row
                // (BDUSS / stoken / tbs) for this uid before firing concurrent frsPage requests.
                awaitSessionReady(expectedUid = expectedUidHint ?: resolvedUid.takeIf { it > 0L })
                if (refreshGeneration != gen) return@launch

                var outcome = executeRefreshOnce(plan, planKey, gen) ?: return@launch
                if (
                    allowAutoRetry &&
                    outcome.error != null &&
                    _uiState.value.data.isEmpty() &&
                    refreshGeneration == gen
                ) {
                    // One restrained retry for transient cold-start network / credential / client-sync races.
                    delay(AUTO_RETRY_DELAY_MS)
                    if (refreshGeneration != gen) return@launch
                    outcome = executeRefreshOnce(plan, planKey, gen) ?: return@launch
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (t: Throwable) {
                if (refreshGeneration == gen) {
                    _uiState.update {
                        it.copy(error = if (it.data.isEmpty()) t else it.error)
                    }
                }
            } finally {
                if (refreshGeneration == gen) {
                    _uiState.update { it.copy(isRefreshing = false, isInitialLoading = false) }
                }
            }
        }
        refreshJob = job
    }

    private suspend fun awaitSessionReady(expectedUid: Long?) {
        val sm = sessionManager
        if (sm.currentAccount.replayCache.isNotEmpty()) {
            val current = sm.currentAccount.replayCache.firstOrNull()
            // Already resolved to the right account (or guest logged out): nothing to wait for.
            if (current?.uid == expectedUid || (expectedUid == null && current == null)) return
        }
        withTimeoutOrNull(SESSION_READY_TIMEOUT_MS) {
            if (expectedUid != null && expectedUid > 0L) {
                // Wait until currentAccount has emitted the account row for this uid (or emitted null
                // so we never deadlock if the account row is absent from Room).
                val cached = sm.currentAccount.replayCache.firstOrNull()
                if (cached != null && cached.uid == expectedUid) return@withTimeoutOrNull
                sm.currentAccount.first { account ->
                    account == null || account.uid == expectedUid
                }
            } else {
                // Guest: just ensure session has emitted once so isLoggedIn() reflects current state.
                sm.currentAccount.first()
            }
        }
    }

    private suspend fun executeRefreshOnce(
        plan: AggregateFeedMerger.SourcePlan,
        planKey: String,
        gen: Long,
    ): AggregateRefreshEngine.RefreshOutcome? {
        val fetchResults = fetchPages(
            forums = plan.forums,
            pageProvider = { 1 },
            forceNetwork = true,
        )
        if (refreshGeneration != gen) return null
        if (_uiState.value.sourcePlan.sourceKey() != planKey) return null

        val previous = rawItems
        val outcome = withContext(defaultDispatcher) {
            AggregateRefreshEngine.computeRefreshOutcome(
                planForums = plan.forums,
                fetchResults = fetchResults,
                previousData = previous,
                fallbackToExistingOnAllFailed = true,
            )
        }
        if (refreshGeneration != gen) return null
        cursors = outcome.cursors
        rawItems = outcome.items
        _uiState.update {
            withReadState(it.copy(
                data = applyCaps(outcome.items),
                hasMore = outcome.hasMore,
                error = outcome.error,
                refreshTimestamp = it.refreshTimestamp + 1,
            ))
        }
        return outcome
    }

    fun loadMore() {
        val state = _uiState.value
        if (state.isLoadingMore || state.isRefreshing || !state.hasMore) return
        val plan = state.sourcePlan
        if (plan.forums.isEmpty()) return

        val requests = AggregateFeedMerger.nextPageRequests(
            cursors = cursors,
            pinnedOrder = plan.forums.map { it.name },
        )
        if (requests.isEmpty()) {
            _uiState.update { it.copy(hasMore = false) }
            return
        }
        val targetPageByForum = requests.associate { (req, page) -> req.forumName to page }
        val requestedForums = plan.forums.filter { targetPageByForum.containsKey(it.name) }

        loadMoreJob = viewModelScope.launch {
            try {
                _uiState.update { it.copy(isLoadingMore = true) }
                val fetchResults = fetchPages(
                    forums = requestedForums,
                    pageProvider = { targetPageByForum[it] ?: 2 },
                    forceNetwork = false,
                )
                val outcome = withContext(defaultDispatcher) {
                    AggregateRefreshEngine.computeLoadMoreOutcome(
                        planForums = plan.forums,
                        currentCursors = cursors,
                        fetchResults = fetchResults,
                        currentData = rawItems,
                    )
                }
                cursors = outcome.cursors
                rawItems = outcome.items
                _uiState.update {
                    withReadState(it.copy(data = applyCaps(outcome.items), hasMore = outcome.hasMore))
                }
            } catch (ce: CancellationException) {
                throw ce
            } finally {
                _uiState.update { it.copy(isLoadingMore = false) }
            }
        }
    }

    companion object {
        private const val SESSION_READY_TIMEOUT_MS = 5_000L
        private const val PLAN_AWAIT_TIMEOUT_MS = 8_000L
        private const val AUTO_RETRY_DELAY_MS = 1_500L
    }

    private suspend fun fetchPages(
        forums: List<AggregateFeedMerger.SourceForum>,
        pageProvider: (String) -> Int,
        forceNetwork: Boolean,
    ): List<ForumPageFetchResult> {
        val semaphore = Semaphore(4)
        return coroutineScope {
            forums.map { forum ->
                val targetPage = pageProvider(forum.name)
                async(ioDispatcher) {
                    val list: ThreadItemList? = semaphore.withPermit {
                        runCatching {
                            withTimeoutOrNull(12_000L) {
                                if (targetPage <= 1) {
                                    forumRepo.loadPage(
                                        forum = forum.name,
                                        page = 1,
                                        sortType = ForumSortType.BY_REPLY,
                                        forceNew = forceNetwork,
                                    )
                                } else {
                                    forumRepo.loadMorePage(
                                        forum = forum.name,
                                        page = targetPage,
                                        sortType = ForumSortType.BY_REPLY,
                                    )
                                }
                            }
                        }.onFailure {
                            if (it is CancellationException) throw it
                        }.getOrNull()
                    }
                    ForumPageFetchResult(
                        forum = forum,
                        pageLoaded = targetPage,
                        threads = list?.threads?.filterNot { it.blocked }?.map { t ->
                            if (t.simpleForum.second.isBlank() || t.simpleForum.third.isNullOrBlank()) {
                                t.copy(
                                    simpleForum = Triple(
                                        forum.id,
                                        forum.name.ifBlank { t.simpleForum.second },
                                        forum.avatar,
                                    ),
                                )
                            } else {
                                t
                            }
                        },
                        hasMore = list?.hasMore ?: false,
                    )
                }
            }.awaitAll()
        }
    }
}

