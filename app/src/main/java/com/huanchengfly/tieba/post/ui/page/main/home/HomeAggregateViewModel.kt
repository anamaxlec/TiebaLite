package com.huanchengfly.tieba.post.ui.page.main.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.huanchengfly.tieba.post.core.database.model.ForumHistory
import com.huanchengfly.tieba.post.repository.ForumRepository
import com.huanchengfly.tieba.post.repository.HistoryRepository
import com.huanchengfly.tieba.post.repository.HomeRepository
import com.huanchengfly.tieba.post.ui.models.LikedForum
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject

/**
 * Supplies reactive pinned forums (for top pills) and high-level liked forums (for empty-state
 * quick suggestions) to the Aggregate Home page.
 *
 * Tieba's liked-forum API frequently omits forum avatars in the local DB, so blank avatars are
 * enriched on demand from the forum's cached FRS page info (which always carries `forum.avatar`).
 */
@HiltViewModel
class HomeAggregateViewModel @Inject constructor(
    homeRepo: HomeRepository,
    private val forumRepo: ForumRepository,
    historyRepo: HistoryRepository,
) : ViewModel() {

    private val avatarOverrides = MutableStateFlow<Map<Long, String>>(emptyMap())
    private val requestedForumIds = ConcurrentHashMap.newKeySet<Long>()

    private val rawPinned: StateFlow<List<LikedForum>?> = homeRepo.observePinnedForumsList()
        .catch { emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    private val rawSuggested: StateFlow<List<LikedForum>> = homeRepo.getLikedForums()
        .map { all -> all.sortedByDescending { it.level.filter(Char::isDigit).toIntOrNull() ?: 0 } }
        .catch { emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val pinnedForums: StateFlow<List<LikedForum>?> = combine(rawPinned, avatarOverrides) { list, avatars ->
        list?.map { forum -> forum.applyAvatar(avatars[forum.id]) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val suggestedForums: StateFlow<List<LikedForum>> = combine(rawSuggested, avatarOverrides) { list, avatars ->
        list.take(6).map { forum -> forum.applyAvatar(avatars[forum.id]) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    /** Recent visited forums from the dedicated forum_history table (never threads). */
    private val recentHistory: StateFlow<List<ForumHistory>> = historyRepo.getForumHistoryTop10()
        .map { list -> list.distinctBy { it.name }.take(8) }
        .catch { emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val recentForums: StateFlow<List<LikedForum>> = combine(recentHistory, avatarOverrides) { list, avatars ->
        list.map { history ->
            val level = ""
            LikedForum(
                id = history.id,
                name = history.name,
                avatar = avatars[history.id].orEmpty().ifBlank { history.avatar },
                level = level,
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        combine(rawPinned, rawSuggested, recentHistory) { pinned, suggested, history ->
            pinned.orEmpty() + suggested + history.map {
                LikedForum(id = it.id, name = it.name, avatar = it.avatar)
            }
        }
            .map { forums -> forums.distinctBy { it.id } }
            .distinctUntilChangedByIdList()
            .onEach { forums -> enrichAvatars(forums) }
            .launchIn(viewModelScope)
    }

    private fun enrichAvatars(forums: List<LikedForum>) {
        val toFetch = forums.filter { forum ->
            forum.avatar.isBlank() &&
                avatarOverrides.value[forum.id].isNullOrBlank() &&
                requestedForumIds.add(forum.id)
        }
        if (toFetch.isEmpty()) return

        viewModelScope.launch {
            val updates = toFetch.map { forum ->
                async {
                    val fetched = runCatching {
                        forumRepo.loadForumInfo(forum.name, forceNew = false).avatar
                    }.getOrNull().orEmpty()
                    forum.id to fetched
                }
            }.awaitAll().filter { it.second.isNotBlank() }

            if (updates.isNotEmpty()) {
                avatarOverrides.value = avatarOverrides.value + updates.toMap()
            }
        }
    }

    private fun LikedForum.applyAvatar(fetched: String?): LikedForum =
        if (avatar.isBlank() && !fetched.isNullOrBlank()) {
            LikedForum(avatar = fetched, id = id, name = name, signed = signed, level = level)
        } else {
            this
        }

    private fun kotlinx.coroutines.flow.Flow<List<LikedForum>>.distinctUntilChangedByIdList() =
        this.distinctUntilChanged { old, new -> old.map { it.id to it.avatar } == new.map { it.id to it.avatar } }
}
