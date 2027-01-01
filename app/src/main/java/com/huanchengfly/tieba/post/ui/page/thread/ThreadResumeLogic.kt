package com.huanchengfly.tieba.post.ui.page.thread

import com.huanchengfly.tieba.post.core.database.dao.ThreadFloorHistoryPojo

/**
 * Decision for resuming a thread from its saved floor history.
 *
 * @param seeLz the `只看楼主` state to restore before jumping
 * @param needsReload true when the page must reload its posts (seeLz toggled or target page not loaded)
 * @param targetPid the pid of the floor to jump back to
 * @param targetFloor the human-readable floor number
 */
data class ThreadResumeDecision(
    val seeLz: Boolean,
    val needsReload: Boolean,
    val targetPid: Long,
    val targetFloor: Int,
)

object ThreadResumeLogic {

    /**
     * Resolves a resume request from [history]. Returns null when the history has no usable floor
     * (floor <= 0) or no target post (pid <= 0), e.g. a legacy read-only record created by
     * "标记已读" or pre-v1.0.4 rows.
     */
    fun decide(
        currentSeeLz: Boolean,
        loadedPostIds: Set<Long>,
        history: ThreadFloorHistoryPojo,
    ): ThreadResumeDecision? {
        if (history.floor <= 0 || history.pid <= 0L) return null
        val seeLzChanged = currentSeeLz != history.isSeeLz
        val needsReload = seeLzChanged || history.pid !in loadedPostIds
        return ThreadResumeDecision(
            seeLz = history.isSeeLz,
            needsReload = needsReload,
            targetPid = history.pid,
            targetFloor = history.floor,
        )
    }
}
