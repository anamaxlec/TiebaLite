package com.huanchengfly.tieba.post.ui.page.main.home

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.Stable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.huanchengfly.tieba.post.arch.GlobalEvent
import com.huanchengfly.tieba.post.arch.UiState
import com.huanchengfly.tieba.post.arch.onGlobalEvent
import com.huanchengfly.tieba.post.core.data.model.settings.ForumSortType
import com.huanchengfly.tieba.post.repository.ExploreRepository
import com.huanchengfly.tieba.post.repository.ForumRepository
import com.huanchengfly.tieba.post.repository.HomeRepository
import com.huanchengfly.tieba.post.ui.models.LikedForum
import com.huanchengfly.tieba.post.ui.models.ThreadItem
import com.huanchengfly.tieba.post.ui.models.explore.ExploreType
import com.huanchengfly.tieba.post.ui.page.main.explore.concern.ConcernViewModel.Companion.updateLikeStatus
import com.huanchengfly.tieba.post.ui.page.main.explore.concern.ConcernViewModel.Companion.updateLikeStatusUiStateCommon
import com.huanchengfly.tieba.post.ui.page.thread.ThreadLikeUiEvent
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicLong
import javax.inject.Inject

@Immutable
data class PinnedFeedUiState(
    val isLoading: Boolean = false,
    val isLoadingMore: Boolean = false,
    val hasMore: Boolean = false,
    val data: List<ThreadItem> = emptyList(),
    val pinnedForums: List<LikedForum> = emptyList(),
    val failedForumCount: Int = 0,
    val error: Throwable? = null,
) : UiState {
    val isEmpty: Boolean get() = data.isEmpty()
}

/**
 * ViewModel for the aggregate "置顶" (Re:Mix) stream on the home page.
 *
 * Observes [HomeRepository.observePinnedForumsList] as the single source of truth so toggling a pin
 * on the All Forums page immediately refreshes both the top pills and this feed.
 */
@Stable
@HiltViewModel
class PinnedFeedViewModel @Inject constructor(
    homeRepo: HomeRepository,
    private val forumRepo: ForumRepository,
    private val exploreRepo: ExploreRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(PinnedFeedUiState())
    val uiState: StateFlow<PinnedFeedUiState> = _uiState

    private val _uiEvent = kotlinx.coroutines.flow.MutableSharedFlow<com.huanchengfly.tieba.post.arch.UiEvent>(extraBufferCapacity = 8)
    val uiEvent = _uiEvent.asSharedFlow()

    private val pinnedListFlow: StateFlow<List<LikedForum>> = homeRepo.observePinnedForumsList()
        .catch { emit(emptyList()) }
        .map { PinnedFeedMerger.selectAggregateForums(it, MAX_AGGREGATE_FORUMS) }
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private val currentPage = AtomicInteger(1)
    private val requestToken = AtomicLong(0L)
    private var loadJob: Job? = null
    private val fetchSemaphore = Semaphore(MAX_CONCURRENT_REQUESTS)

    init {
        viewModelScope.launch {
            var previousKey: List<Long> = emptyList()
            pinnedListFlow.collect { forums ->
                val key = forums.map { it.id }
                _uiState.value = _uiState.value.copy(pinnedForums = forums)
                when {
                    forums.isEmpty() -> {
                        previousKey = key
                        loadJob?.cancel()
                        requestToken.incrementAndGet()
                        _uiState.value = _uiState.value.copy(
                            isLoading = false,
                            isLoadingMore = false,
                            data = emptyList(),
                            hasMore = false,
                            failedForumCount = 0,
                            error = null,
                        )
                    }
                    // Load cached pages on first observe or when pin set changes; explicit pull-to-refresh
                    // forces a network refresh.
                    key != previousKey -> {
                        previousKey = key
                        refresh(forceNew = _uiState.value.data.isEmpty())
                    }
                }
            }
        }

        viewModelScope.onGlobalEvent<GlobalEvent.ThreadLike> { event ->
            val newList = _uiState.value.data.updateLikeStatus(event.threadId, event.like)
            if (newList != null) {
                _uiState.value = _uiState.value.copy(data = newList)
            }
        }
    }

    fun onRefresh() {
        if (!_uiState.value.isLoading) {
            refresh(forceNew = true)
        }
    }

    fun refresh(forceNew: Boolean = true) {
        val forums = pinnedListFlow.value
        if (forums.isEmpty()) {
            _uiState.value = _uiState.value.copy(pinnedForums = emptyList(), data = emptyList(), isLoading = false)
            return
        }

        val token = requestToken.incrementAndGet()
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            _uiState.value = _uiState.value.copy(
                isLoading = true,
                isLoadingMore = false,
                pinnedForums = forums,
                error = null,
            )
            val pageResults = forums.map { forum ->
                async {
                    fetchSemaphore.withPermit {
                        runCatching {
                            val list = forumRepo.loadPage(
                                forum = forum.name,
                                page = 1,
                                sortType = ForumSortType.BY_REPLY,
                                forceNew = forceNew,
                            )
                            PinnedFeedMerger.ForumPageResult(
                                forum = forum,
                                page = 1,
                                threads = list.threads,
                                hasMore = list.hasMore,
                            )
                        }
                    }
                }
            }.awaitAll()

            currentCoroutineContext().ensureActive()
            if (token != requestToken.get()) return@launch

            val merged = PinnedFeedMerger.mergePage(pageResults)
            currentPage.set(1)
            _uiState.value = _uiState.value.copy(
                isLoading = false,
                isLoadingMore = false,
                data = merged.threads,
                hasMore = merged.hasMore && merged.failedForumCount < forums.size,
                failedForumCount = merged.failedForumCount,
                error = if (merged.threads.isEmpty() && merged.failedForumCount == forums.size) {
                    IllegalStateException("加载置顶贴吧帖子失败")
                } else {
                    null
                },
            )
        }
    }

    fun onLoadMore() {
        val state = _uiState.value
        if (state.isLoading || state.isLoadingMore || !state.hasMore) return
        val forums = pinnedListFlow.value
        if (forums.isEmpty()) return

        val nextPage = currentPage.get() + 1
        _uiState.value = state.copy(isLoadingMore = true)
        viewModelScope.launch {
            val pageResults = forums.map { forum ->
                async {
                    fetchSemaphore.withPermit {
                        runCatching {
                            val list = forumRepo.loadPage(
                                forum = forum.name,
                                page = nextPage,
                                sortType = ForumSortType.BY_REPLY,
                                forceNew = false,
                            )
                            PinnedFeedMerger.ForumPageResult(
                                forum = forum,
                                page = nextPage,
                                threads = list.threads,
                                hasMore = list.hasMore,
                            )
                        }
                    }
                }
            }.awaitAll()

            currentCoroutineContext().ensureActive()
            val merged = PinnedFeedMerger.mergePage(
                results = pageResults,
                existing = _uiState.value.data,
            )
            currentPage.set(nextPage)
            _uiState.value = _uiState.value.copy(
                isLoadingMore = false,
                data = merged.threads,
                hasMore = merged.hasMore,
            )
        }
    }

    fun onThreadLikeClicked(thread: ThreadItem) {
        viewModelScope.launch {
            updateLikeStatusUiStateCommon(
                thread = thread,
                onRequestLikeThread = { exploreRepo.onLikeThread(it, ExploreType.PERSONALIZED) },
                onEvent = { event ->
                    _uiEvent.emit(event)
                },
            ) { threadId, liked, loading ->
                _uiState.value = _uiState.value.copy(
                    data = _uiState.value.data.updateLikeStatus(threadId, liked, loading)
                )
            }
        }
    }

    companion object {
        private const val MAX_CONCURRENT_REQUESTS = 4
        private const val MAX_AGGREGATE_FORUMS = 6
    }
}
