package com.huanchengfly.tieba.post.ui.page.forum.threadlist

import androidx.compose.runtime.Stable
import androidx.lifecycle.viewModelScope
import com.huanchengfly.tieba.post.arch.BaseStateViewModel
import com.huanchengfly.tieba.post.arch.CommonUiEvent
import com.huanchengfly.tieba.post.arch.GlobalEvent
import com.huanchengfly.tieba.post.arch.TbLiteExceptionHandler
import com.huanchengfly.tieba.post.arch.UiEvent
import com.huanchengfly.tieba.post.arch.UiState
import com.huanchengfly.tieba.post.arch.emitGlobalEventSuspend
import com.huanchengfly.tieba.post.arch.onGlobalEvent
import com.huanchengfly.tieba.post.arch.stateInViewModel
import com.huanchengfly.tieba.post.core.data.model.settings.ForumSortType
import com.huanchengfly.tieba.post.core.data.repository.user.SettingsRepository
import com.huanchengfly.tieba.post.repository.ExploreRepository.Companion.distinctById
import com.huanchengfly.tieba.post.repository.ForumRepository
import com.huanchengfly.tieba.post.repository.HistoryRepository
import com.huanchengfly.tieba.post.repository.PbPageRepository
import com.huanchengfly.tieba.post.ui.models.ThreadItem
import com.huanchengfly.tieba.post.ui.models.ThreadReadUiState
import com.huanchengfly.tieba.post.ui.models.ThreadReadStateResolver
import com.huanchengfly.tieba.post.ui.models.observeThreadReadState
import com.huanchengfly.tieba.post.ui.page.forum.threadlist.ForumThreadListViewModel.Companion.ForumVMFactory
import com.huanchengfly.tieba.post.ui.page.main.explore.concern.ConcernViewModel.Companion.updateLikeStatus
import com.huanchengfly.tieba.post.ui.page.main.explore.concern.ConcernViewModel.Companion.updateLikeStatusUiStateCommon
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.flow.updateAndGet
import kotlinx.coroutines.launch
import kotlin.math.min

@Stable
@HiltViewModel(assistedFactory = ForumVMFactory::class)
class ForumThreadListViewModel @AssistedInject constructor(
    @Assisted val forumName: String,
    @Assisted val forumId: Long,
    @Assisted val type: ForumType,
    @Assisted val initialSortType: Int,
    private val forumRepo: ForumRepository,
    private val threadRepo: PbPageRepository,
    private val historyRepo: HistoryRepository,
    settingsRepo: SettingsRepository,
) : BaseStateViewModel<ForumThreadListUiState>() {

    @Volatile
    private var latestBaselines: Map<Long, Int?> = emptyMap()
    @Volatile
    private var readStateEnabled: Boolean = true

    /**
     * Single cancellable job for first-page loads (initial load / refresh / sort switch /
     * classify switch). A new request always cancels the previous one so rapid sort taps
     * never get silently dropped by an `isRefreshing` guard.
     */
    private var refreshJob: Job? = null

    private fun withReadState(state: ForumThreadListUiState): ForumThreadListUiState = state.copy(
        readStates = ThreadReadStateResolver.resolveMap(latestBaselines, state.threads, readStateEnabled),
    )

    override val errorHandler = TbLiteExceptionHandler(TAG) { _, e, suppressed ->
        // Allow user browse existing content on suppressed exceptions
        if (suppressed && currentState.threads.isNotEmpty()) {
            _uiState.update { it.copy(isRefreshing = false, isLoadingMore = false, error = null) }
            sendUiEvent(CommonUiEvent.ToastError(e))
        } else {
            _uiState.update { it.copy(isRefreshing = false, isLoadingMore = false, error = e) }
        }
    }

    override fun createInitialState(): ForumThreadListUiState = ForumThreadListUiState(isRefreshing = true)

    val hideBlocked: StateFlow<Boolean> = settingsRepo.blockSettings
        .map { it.hideBlocked }
        .stateInViewModel(initialValue = true)

    init {
        val sortType = if (type == ForumType.Latest) initialSortType else 0
        loadInternal(sortType, classifyId = null)
        observeThreadEvent()
        viewModelScope.launch {
            historyRepo.observeThreadReadState(settingsRepo)
                .collect { snapshot ->
                    latestBaselines = snapshot.baselines
                    readStateEnabled = snapshot.readStateEnabled
                    _uiState.update { withReadState(it) }
                }
        }
    }

    fun onThreadBlocked(predicate: (ThreadItem) -> Boolean) {
        _uiState.update { state ->
            withReadState(state.copy(threads = state.threads.map { if (predicate(it)) it.copy(blocked = true) else it }))
        }
    }

    private fun loadInternal(
        sortType: Int,
        classifyId: Int?,
        forceNew: Boolean = false,
        resetScrollOnComplete: Boolean = false,
    ) {
        val effectiveSortType = if (type == ForumType.Latest) sortType else 0
        refreshJob?.cancel()
        // Keep the current threads visible while loading; only isRefreshing flips.
        _uiState.update { it.copy(isRefreshing = true, sortType = effectiveSortType) }
        refreshJob = launchJobInVM {
            val data = if (type == ForumType.Latest) {
                forumRepo.loadPage(forumName, page = 1, sortType = effectiveSortType, forceNew)
            } else {
                forumRepo.loadGoodPage(forumName, page = 1, classifyId, forceNew)
            }
            _uiState.update { state ->
                withReadState(ForumThreadListUiState(
                    isRefreshing = false,
                    goodClassifyId = state.goodClassifyId,
                    sortType = effectiveSortType,
                    threads = data.threads,
                    threadIds = data.threadIds,
                    currentPage = 1,
                    hasMore = data.hasMore,
                    scrollResetSignal = if (resetScrollOnComplete) {
                        state.scrollResetSignal + 1
                    } else {
                        state.scrollResetSignal
                    },
                ))
            }
        }
    }

    fun onClassifyIdChanged(classifyId: Int) {
        val state = _uiState.updateAndGet { it.copy(goodClassifyId = classifyId) }
        // Load cached result if id classifyId is 0
        loadInternal(state.sortType, classifyId, forceNew = classifyId != 0)
    }

    fun onSortTypeChanged(@ForumSortType sortType: Int) {
        // Cancel any in-flight load so the latest sort tap always wins.
        loadInternal(sortType = sortType, classifyId = null, forceNew = false, resetScrollOnComplete = true)
    }

    fun onRefresh() {
        if (type == ForumType.Latest) {
            loadInternal(sortType = currentState.sortType, classifyId = null, forceNew = true)
        } else {
            val currentClassifyId = currentState.goodClassifyId ?: 0
            loadInternal(sortType = 0, classifyId = currentClassifyId, forceNew = true)
        }
    }

    fun loadMore() {
        val state = currentState
        if (state.isRefreshing || state.isLoadingMore) return else _uiState.update { it.copy(isLoadingMore = true) }

        launchInVM {
            val sortType = if (type == ForumType.Latest) currentState.sortType else 0
            if (state.threadIds.isNotEmpty()) {
                val size = min(state.threadIds.size, 30)
                val threadIds = state.threadIds.subList(0, size)
                val newList = forumRepo.threadList(forumId, forumName, state.currentPage, sortType, threadIds)
                val threadList = (state.threads + newList).distinctById()

                _uiState.update {
                    withReadState(it.copy(
                        isRefreshing = false,
                        isLoadingMore = false,
                        threads = threadList,
                        threadIds = state.threadIds.drop(size),
                        hasMore = threadList.isNotEmpty()
                    ))
                }
            } else {
                val page = state.currentPage + 1
                val data = if (type == ForumType.Latest) {
                    forumRepo.loadMorePage(forumName, page, sortType)
                } else {
                    forumRepo.loadMoreGood(forumName, page, state.goodClassifyId)
                }
                val threadList = (state.threads + data.threads).distinctById()
                _uiState.update {
                    withReadState(it.copy(
                        isRefreshing = false,
                        isLoadingMore = false,
                        threads = threadList,
                        threadIds = data.threadIds,
                        currentPage = page,
                        hasMore = data.hasMore
                    ))
                }
            }
        }
    }

    fun onThreadLikeClicked(thread: ThreadItem) = launchInVM {
        updateLikeStatusUiStateCommon(
            thread = thread,
            onRequestLikeThread = threadRepo::requestLikeThread,
            onEvent = ::emitGlobalEventSuspend
        ) { threadId, liked, loading ->
            _uiState.update { withReadState(it.copy(threads = it.threads.updateLikeStatus(threadId, liked, loading))) }
        }
    }

    /**
     * Observe thread like event from thread page
     * */
    private fun observeThreadEvent() = viewModelScope.onGlobalEvent<GlobalEvent.ThreadLike>(
        filter = { it.forumId == this.forumId }
    ) {
        val newThreads = currentState.threads.updateLikeStatus(threadId = it.threadId, like = it.like)
        if (newThreads != null) {
            _uiState.update { s -> withReadState(s.copy(threads = newThreads)) }
        }
    }

    companion object {
        private const val TAG = "ForumThreadListViewMode"

        @AssistedFactory
        interface ForumVMFactory {
            fun create(forumName: String, forumId: Long, type: ForumType, initialSortType: Int): ForumThreadListViewModel
        }
    }
}

enum class ForumType {
    Latest, Good
}

data class ForumThreadListUiState(
    val isRefreshing: Boolean = false,
    val isLoadingMore: Boolean = false,
    val goodClassifyId: Int? = null,
    val threads: List<ThreadItem> = emptyList(),
    val threadIds: List<Long> = emptyList(),
    val currentPage: Int = 1,
    val hasMore: Boolean = true,
    @ForumSortType val sortType: Int = ForumSortType.BY_REPLY,
    val error: Throwable? = null,
    val readStates: Map<Long, ThreadReadUiState> = emptyMap(),
    /** Incremented whenever a sort switch finishes so the list can jump back to the top. */
    val scrollResetSignal: Long = 0L,
) : UiState

sealed interface ForumThreadListUiEvent : UiEvent {

    data class SortTypeChanged(val sortType: Int): ForumThreadListUiEvent

    data class ClassifyChanged(val goodClassifyId: Int) : ForumThreadListUiEvent

    data class Refresh(
        val type: ForumType,
    ) : ForumThreadListUiEvent {

        constructor(isGood: Boolean) : this(if (isGood) ForumType.Good else ForumType.Latest)
    }
}