package com.huanchengfly.tieba.post.ui.page.main.home

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.huanchengfly.tieba.post.core.data.model.settings.ForumSortType
import com.huanchengfly.tieba.post.core.data.repository.user.SettingsRepository
import com.huanchengfly.tieba.post.repository.ForumRepository
import com.huanchengfly.tieba.post.repository.HistoryRepository
import com.huanchengfly.tieba.post.repository.HomeRepository
import com.huanchengfly.tieba.post.ui.models.ThreadItem
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.coroutines.Dispatchers
import javax.inject.Inject

@Immutable
data class AggregateFeedUiState(
    val sourcePlan: AggregateFeedMerger.SourcePlan = AggregateFeedMerger.SourcePlan.Pinned(emptyList()),
    val data: List<ThreadItem> = emptyList(),
    val isRefreshing: Boolean = false,
    val isLoadingMore: Boolean = false,
    val hasMore: Boolean = true,
    val error: Throwable? = null,
) {
    val isInitialLoading: Boolean get() = isRefreshing && data.isEmpty()
}

/**
 * Re:Source / Flare multi-pinned-forum aggregate feed ViewModel.
 *
 * Sources:
 * 1. Logged in + pinned forums -> all pinned forums.
 * 2. Logged in + no pinned -> top 8 followed forums (by level desc) + guide banner.
 * 3. Guest -> recent `forum_history` (or native guide card when empty).
 *
 * State is kept in the ViewModel across tab switches and push-to-thread/back. Network fetches run
 * on [Dispatchers.IO] with bounded concurrency ([Semaphore](4)) and per-forum timeouts so a single
 * failing forum never blanks the feed; dedupe + interleaving run on [Dispatchers.Default].
 */
@HiltViewModel
class AggregateFeedViewModel @Inject constructor(
    private val forumRepo: ForumRepository,
    homeRepo: HomeRepository,
    historyRepo: HistoryRepository,
    settingsRepo: SettingsRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(AggregateFeedUiState())
    val uiState: StateFlow<AggregateFeedUiState> = _uiState

    private val cursors = mutableMapOf<String, AggregateFeedMerger.ForumCursor>()
    private var requestedSourceKey: String? = null

    private val loggedInFlow: StateFlow<Boolean> = settingsRepo.accountUid
        .map { it != -1L }
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    private val pinnedFlow: StateFlow<List<AggregateFeedMerger.SourceForum>> = homeRepo.observePinnedForumsList()
        .map { list -> list.map { AggregateFeedMerger.SourceForum(it.id, it.name, it.avatar, AggregateFeedMerger.parseLevel(it.level)) } }
        .catch { emit(emptyList()) }
        .onStart { emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val likedFlow: StateFlow<List<AggregateFeedMerger.SourceForum>> = homeRepo.getLikedForums()
        .map { list -> list.map { AggregateFeedMerger.SourceForum(it.id, it.name, it.avatar, AggregateFeedMerger.parseLevel(it.level)) } }
        .catch { emit(emptyList()) }
        .onStart { emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val recentFlow: StateFlow<List<AggregateFeedMerger.SourceForum>> = historyRepo.getForumHistoryTop10()
        .map { list -> list.map { AggregateFeedMerger.SourceForum(it.id, it.name, it.avatar, 0) } }
        .catch { emit(emptyList()) }
        .onStart { emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        combine(loggedInFlow, pinnedFlow, likedFlow, recentFlow) { loggedIn, pinned, liked, recent ->
            AggregateFeedMerger.selectSourcePlan(
                isLoggedIn = loggedIn,
                pinned = pinned,
                liked = liked,
                recent = recent,
            )
        }
            .distinctUntilChanged { old, new -> old.sourceKey() == new.sourceKey() }
            .collectInViewModel { plan ->
                _uiState.update { it.copy(sourcePlan = plan) }
                if (plan.forums.isNotEmpty()) {
                    if (requestedSourceKey != plan.sourceKey()) {
                        refresh(forceReload = true)
                    }
                } else {
                    requestedSourceKey = plan.sourceKey()
                    cursors.clear()
                    _uiState.update {
                        it.copy(data = emptyList(), isRefreshing = false, hasMore = false, error = null)
                    }
                }
            }
    }

    private fun kotlinx.coroutines.flow.Flow<AggregateFeedMerger.SourcePlan>.collectInViewModel(
        block: suspend (AggregateFeedMerger.SourcePlan) -> Unit,
    ) {
        viewModelScope.launch { collect { block(it) } }
    }

    fun refresh(forceReload: Boolean = false) {
        val plan = _uiState.value.sourcePlan
        if (plan.forums.isEmpty()) {
            _uiState.update { it.copy(isRefreshing = false, data = emptyList(), hasMore = false) }
            return
        }
        if (_uiState.value.isRefreshing) return

        val planKey = plan.sourceKey()
        requestedSourceKey = planKey
        viewModelScope.launch {
            _uiState.update { it.copy(isRefreshing = true, error = null) }

            val (results, failures, anySourceFailed) = fetchPages(plan.forums.map { it.toPage(1) }, page = 1, isLoadMore = false)

            // Ignore stale refresh if the source list changed while we were fetching.
            if (_uiState.value.sourcePlan.sourceKey() != planKey) return@launch

            val (mergedItems, newCursors, isHardFailure) = withContext(Dispatchers.Default) {
                val existing = if (forceReload) emptyList() else _uiState.value.data
                val batches: List<List<ThreadItem>?> = plan.forums.map { forum -> results[forum.name] }
                val merged = AggregateFeedMerger.mergeBatch(
                    batches = batches,
                    existing = existing,
                    idSelector = { it.id },
                    forumKeySelector = { it.simpleForum.first },
                    timeSelector = { it.lastTimeMill },
                    isPinned = { it.isTop },
                    preserveExistingPrefix = existing.isNotEmpty(),
                )
                val nextCursors = mutableMapOf<String, AggregateFeedMerger.ForumCursor>()
                plan.forums.forEach { forum ->
                    val fetchedPage = resultsPageNumbers[forum.name]
                    nextCursors[forum.name] = AggregateFeedMerger.ForumCursor(
                        forumName = forum.name,
                        nextPage = fetchedPage?.plus(1) ?: 1,
                        hasMore = fetchedPage?.let { resultsHasMoreCache[forum.name] ?: true } ?: true,
                    )
                }
                val hardFail = existing.isEmpty() && merged.items.isEmpty() &&
                    failures == plan.forums.size
                Triple(merged.items, nextCursors, hardFail)
            }
            if (_uiState.value.sourcePlan.sourceKey() != planKey) return@launch

            cursors.clear()
            cursors.putAll(newCursors)
            _uiState.update {
                it.copy(
                    data = mergedItems,
                    isRefreshing = false,
                    hasMore = newCursors.values.any { c -> c.hasMore },
                    error = if (isHardFailure) RuntimeException("Aggregate sources unreachable") else null,
                )
            }
        }
    }

    private val resultsPageNumbers = mutableMapOf<String, Int>()
    private val resultsHasMoreCache = mutableMapOf<String, Boolean>()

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

        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingMore = true) }
            val forumByName = plan.forums.associateBy { it.name }
            val sourceForums = requests.mapNotNull { (req, page) -> forumByName[req.forumName]?.toPage(page) }
            val (results, _, _) = fetchPages(sourceForums, page = 0, isLoadMore = true)

            val (mergedItems, nextCursors) = withContext(Dispatchers.Default) {
                val batches = sourceForums.map { forum -> results[forum.name] }
                val merged = AggregateFeedMerger.mergeBatch(
                    batches = batches,
                    existing = _uiState.value.data,
                    idSelector = { it.id },
                    forumKeySelector = { it.simpleForum.first },
                    timeSelector = { it.lastTimeMill },
                    isPinned = { it.isTop },
                    preserveExistingPrefix = true,
                )
                val updated = cursors.toMutableMap()
                sourceForums.forEach { forum ->
                    val pageLoaded = loadedPagesInBatch[forum.name]
                    if (pageLoaded != null) {
                        updated[forum.name] = AggregateFeedMerger.ForumCursor(
                            forumName = forum.name,
                            nextPage = pageLoaded + 1,
                            hasMore = resultsHasMoreCache[forum.name] ?: true,
                        )
                    }
                }
                Pair(merged.items, updated)
            }

            cursors.clear()
            cursors.putAll(nextCursors)
            _uiState.update {
                it.copy(
                    data = mergedItems,
                    isLoadingMore = false,
                    hasMore = nextCursors.values.any { c -> c.hasMore },
                )
            }
        }
    }

    private val loadedPagesInBatch = mutableMapOf<String, Int>()

    private data class ForumFetchSpec(val name: String, val id: Long, val avatar: String, val page: Int)
    private fun AggregateFeedMerger.SourceForum.toPage(page: Int) =
        ForumFetchSpec(name = name, id = id, avatar = avatar, page = page)

    private suspend fun fetchPages(
        forums: List<ForumFetchSpec>,
        page: Int,
        isLoadMore: Boolean,
    ): Triple<Map<String, List<ThreadItem>>, Int, Boolean> {
        resultsPageNumbers.clear()
        resultsHasMoreCache.clear()
        loadedPagesInBatch.clear()
        val semaphore = Semaphore(4)
        val outcomes = kotlinx.coroutines.coroutineScope {
            forums.map { forum ->
                val targetPage = if (isLoadMore) {
                    (cursors[forum.name]?.nextPage ?: 1)
                } else {
                    page
                }
                async(Dispatchers.IO) {
                    val result = semaphore.withPermit {
                        runCatching {
                            withTimeoutOrNull(12_000L) {
                                if (targetPage == 1) {
                                    forumRepo.loadPage(
                                        forum = forum.name,
                                        page = 1,
                                        sortType = ForumSortType.BY_REPLY,
                                        forceNew = true,
                                    )
                                } else {
                                    forumRepo.loadMorePage(
                                        forum = forum.name,
                                        page = targetPage,
                                        sortType = ForumSortType.BY_REPLY,
                                    )
                                }
                            }
                        }.getOrNull()
                    }
                    Triple(forum, targetPage, result)
                }
            }.awaitAll()
        }

        val map = mutableMapOf<String, List<ThreadItem>>()
        var failures = 0
        outcomes.forEach { (forum, targetPage, threadList) ->
            if (threadList == null) {
                failures++
            } else {
                map[forum.name] = threadList.threads.map { t ->
                    if (t.simpleForum.second.isBlank() || t.simpleForum.third.isNullOrBlank()) {
                        t.copy(simpleForum = Triple(forum.id, forum.name.ifBlank { t.simpleForum.second }, forum.avatar))
                    } else {
                        t
                    }
                }
                resultsPageNumbers[forum.name] = targetPage
                loadedPagesInBatch[forum.name] = targetPage
                resultsHasMoreCache[forum.name] = threadList.hasMore
            }
        }
        return Triple(map, failures, failures > 0)
    }

}
