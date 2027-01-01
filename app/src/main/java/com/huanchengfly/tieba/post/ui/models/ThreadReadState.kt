package com.huanchengfly.tieba.post.ui.models

import androidx.compose.runtime.Immutable

@Immutable
enum class ThreadTitleVisual {
    /** Unread or has new replies: keep the feed's normal highlighted title. */
    Normal,

    /** Read and caught up: softly dim the title. */
    Dimmed,
}

/**
 * Presentation state derived from [com.huanchengfly.tieba.post.core.database.model.ThreadHistory].
 */
@Immutable
data class ThreadReadUiState(
    val titleVisual: ThreadTitleVisual = ThreadTitleVisual.Normal,
    val newReplyBadge: String? = null,
    val isRead: Boolean = false,
    /** Legacy history row without `last_reply_num`: dimmed but never falsely reports new replies. */
    val legacyBaselineMissing: Boolean = false,
) {
    val hasNewReplies: Boolean get() = newReplyBadge != null
}

object ThreadReadStateResolver {

    const val MAX_BADGE_COUNT = 99

    fun formatNewReplyBadge(newReplies: Int): String = when {
        newReplies <= 0 -> ""
        newReplies > MAX_BADGE_COUNT -> "+$MAX_BADGE_COUNT+"
        else -> "+$newReplies"
    }

    /**
     * @param lastReplyNum reply count saved when the thread was left; `null` when the thread has a
     *   legacy history record without a baseline, or when [hasRecord] is false.
     * @param hasRecord whether the thread exists in history at all.
     */
    fun resolve(
        hasRecord: Boolean,
        lastReplyNum: Int?,
        currentReplyNum: Int,
        readStateEnabled: Boolean,
    ): ThreadReadUiState {
        if (!readStateEnabled || !hasRecord) return ThreadReadUiState()
        if (lastReplyNum == null) {
            return ThreadReadUiState(
                titleVisual = ThreadTitleVisual.Dimmed,
                isRead = true,
                legacyBaselineMissing = true,
            )
        }
        if (currentReplyNum <= lastReplyNum) {
            return ThreadReadUiState(
                titleVisual = ThreadTitleVisual.Dimmed,
                isRead = true,
            )
        }
        val diff = (currentReplyNum - lastReplyNum).coerceAtLeast(1)
        return ThreadReadUiState(
            titleVisual = ThreadTitleVisual.Normal,
            newReplyBadge = formatNewReplyBadge(diff),
            isRead = true,
        )
    }

    fun resolveMap(
        baselines: Map<Long, Int?>,
        items: List<ThreadItem>,
        readStateEnabled: Boolean,
    ): Map<Long, ThreadReadUiState> = items.associate { thread ->
        thread.id to resolve(
            hasRecord = baselines.containsKey(thread.id),
            lastReplyNum = baselines[thread.id],
            currentReplyNum = thread.replyNum,
            readStateEnabled = readStateEnabled,
        )
    }
}
