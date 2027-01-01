package com.huanchengfly.tieba.post.ui.models

import com.huanchengfly.tieba.post.core.data.repository.user.SettingsRepository
import com.huanchengfly.tieba.post.repository.HistoryRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

data class ThreadReadStateSnapshot(
    val baselines: Map<Long, Int?>,
    val readStateEnabled: Boolean,
)

/**
 * Shared feed read-state pipeline: combines persisted read baselines with the
 * "已读置灰与新回复提示" habit toggle and tolerates storage failures.
 */
fun HistoryRepository.observeThreadReadState(
    settingsRepository: SettingsRepository,
): Flow<ThreadReadStateSnapshot> = combine(
    observeThreadReadBaselines(),
    settingsRepository.habitSettings.map { it.readStateEnabled }.distinctUntilChanged(),
) { baselines, enabled ->
    ThreadReadStateSnapshot(baselines = baselines, readStateEnabled = enabled)
}.catch {
    emit(ThreadReadStateSnapshot(baselines = emptyMap(), readStateEnabled = true))
}
