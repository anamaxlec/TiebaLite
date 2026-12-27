package com.huanchengfly.tieba.post.ui.page.main.home

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.huanchengfly.tieba.post.core.data.model.settings.ForumSortType
import com.huanchengfly.tieba.post.core.data.model.settings.Settings
import com.huanchengfly.tieba.post.core.data.repository.user.SettingsRepository
import com.huanchengfly.tieba.post.repository.ForumRepository
import com.huanchengfly.tieba.post.repository.HistoryRepository
import com.huanchengfly.tieba.post.repository.HomeRepository
import com.huanchengfly.tieba.post.ui.models.ThreadItem
import com.huanchengfly.tieba.post.ui.models.ThreadItemList
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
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
    val isLoadingMore: Boolean = false,
    val hasMore: Boolean = true,
    val error: Throwable? = null,
    val refreshTimestamp: Long = 0L,
) {
    val isInitialLoading: Boolean get() = isRefreshing && data.isEmpty()
}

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
                hasMore = false,
                error = IllegalStateException("All aggregate forum sources failed"),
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
 * - A manual pull-to-refresh ALWAYS starts a fresh network fetch (`forceNew = true` on `frsPage`),
 *   cancelling any in-flight refresh job instead of being ignored by a stale `isRefreshing` guard.
 * - Source-plan changes (e.g. DataStore `accountUid` emitting after login) cancel the previous job
 *   and restart cleanly, and stale jobs never leave `isRefreshing` stuck at `true`.
 * - `isRefreshing` is always reset in `finally` (on success, partial failure, full failure, or cancel).
 */
@HiltViewModel
class AggregateFeedViewModel @Inject constructor(
    private val forumRepo: ForumRepository,
    homeRepo: HomeRepository,
    historyRepo: HistoryRepository,
    settingsRepo: SettingsRepository,
) : ViewModel() {

    internal var ioDispatcher: CoroutineDispatcher = Dispatchers.IO
    internal var defaultDispatcher: CoroutineDispatcher = Dispatchers.Default

    private val _uiState = MutableStateFlow(AggregateFeedUiState())
    val uiState: StateFlow<AggregateFeedUiState> = _uiState

    private var cursors = mapOf<String, AggregateFeedMerger.ForumCursor>()
    private var refreshJob: Job? = null
    private var loadMoreJob: Job? = null
    private var refreshGeneration: Long = 0L

    private val loggedInFlow: StateFlow<Boolean> = settingsRepo.accountUid
        .map { it > 0L }
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.Eagerly, false)

    private val pinnedFlow: StateFlow<List<AggregateFeedMerger.SourceForum>> = homeRepo.observePinnedForumsList()
        .map { list ->
            list.map {
                AggregateFeedMerger.SourceForum(it.id, it.name, it.avatar, AggregateFeedMerger.parseLevel(it.level))
            }
        }
        .catch { emit(emptyList()) }
        .onStart { emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private val likedFlow: StateFlow<List<AggregateFeedMerger.SourceForum>> = homeRepo.getLikedForums()
        .map { list ->
            list.map {
                AggregateFeedMerger.SourceForum(it.id, it.name, it.avatar, AggregateFeedMerger.parseLevel(it.level))
            }
        }
        .catch { emit(emptyList()) }
        .onStart { emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private val recentFlow: StateFlow<List<AggregateFeedMerger.SourceForum>> = historyRepo.getForumHistoryTop10()
        .map { list -> list.map { AggregateFeedMerger.SourceForum(it.id, it.name, it.avatar, 0) } }
        .catch { emit(emptyList()) }
        .onStart { emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    init {
        // Start immediately (Eagerly stateIn above) so programmatic/user refresh is never delayed by UI subscription.
        combine(loggedInFlow, pinnedFlow, likedFlow, recentFlow) { loggedIn, pinned, liked, recent ->
            AggregateFeedMerger.selectSourcePlan(
                isLoggedIn = loggedIn,
                pinned = pinned,
                liked = liked,
                recent = recent,
            )
        }
            .distinctUntilChanged { old, new -> old.sourceKey() == new.sourceKey() }
            .also { flow: Flow<AggregateFeedMerger.SourcePlan> ->
                viewModelScope.launch {
                    flow.collect { plan ->
                        val previousKey = _uiState.value.sourcePlan.sourceKey()
                        val changed = previousKey != plan.sourceKey()
                        _uiState.update { it.copy(sourcePlan = plan) }
                        when {
                            plan.forums.isEmpty() -> {
                                refreshJob?.cancel()
                                cursors = emptyMap()
                                _uiState.update {
                                    it.copy(
                                        data = emptyList(),
                                        isRefreshing = false,
                                        hasMore = false,
                                        error = null,
                                    )
                                }
                            }

                            changed || _uiState.value.data.isEmpty() -> {
                                refresh(forceReload = true, silent = previousKey.isNotEmpty() && previousKey != AggregateFeedMerger.SourcePlan.GuestEmpty.sourceKey())
                            }
                        }
                    }
                }
            }
    }

    /**
     * Pull-to-refresh or programmatic refresh.
     * Never skips because `isRefreshing == true`: cancels the old job and starts a new page-1 fetch.
     */
    fun refresh(forceReload: Boolean = true, silent: Boolean = false) {
        val plan = _uiState.value.sourcePlan
        if (plan.forums.isEmpty()) {
            refreshJob?.cancel()
            cursors = emptyMap()
            _uiState.update {
                it.copy(data = emptyList(), isRefreshing = false, hasMore = false, error = null)
            }
            return
        }

        refreshJob?.cancel()
        loadMoreJob?.cancel()
        val gen = ++refreshGeneration
        val planKey = plan.sourceKey()

        val job = viewModelScope.launch {
            try {
                if (!silent) {
                    _uiState.update { it.copy(isRefreshing = true, error = null) }
                }
                executeRefreshIntoState(plan, forceReload, planKey, gen)
            } catch (ce: CancellationException) {
                throw ce
            } catch (t: Throwable) {
                if (refreshGeneration == gen) {
                    _uiState.update {
                        it.copy(error = if (it.data.isEmpty()) t else null)
                    }
                }
            } finally {
                if (refreshGeneration == gen) {
                    _uiState.update { it.copy(isRefreshing = false) }
                }
            }
        }
        refreshJob = job
    }

    private suspend fun executeRefreshIntoState(
        plan: AggregateFeedMerger.SourcePlan,
        forceReload: Boolean,
        planKey: String,
        gen: Long,
    ) {
        val fetchResults = fetchPages(
            forums = plan.forums,
            pageProvider = { 1 },
            forceNetwork = true,
        )
        if (refreshGeneration != gen) return
        if (_uiState.value.sourcePlan.sourceKey() != planKey) return

        val previous = _uiState.value.data
        val outcome = withContext(defaultDispatcher) {
            AggregateRefreshEngine.computeRefreshOutcome(
                planForums = plan.forums,
                fetchResults = fetchResults,
                previousData = previous,
                fallbackToExistingOnAllFailed = true,
            )
        }
        cursors = outcome.cursors
        _uiState.update {
            it.copy(
                data = outcome.items,
                hasMore = outcome.hasMore,
                error = outcome.error,
                refreshTimestamp = it.refreshTimestamp + 1,
            )
        }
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
                        currentData = _uiState.value.data,
                    )
                }
                cursors = outcome.cursors
                _uiState.update {
                    it.copy(data = outcome.items, hasMore = outcome.hasMore)
                }
            } catch (ce: CancellationException) {
                throw ce
            } finally {
                _uiState.update { it.copy(isLoadingMore = false) }
            }
        }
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
                        threads = list?.threads?.map { t ->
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

