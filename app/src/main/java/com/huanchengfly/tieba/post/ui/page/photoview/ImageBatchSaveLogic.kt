package com.huanchengfly.tieba.post.ui.page.photoview

/**
 * Pure batch image-save bookkeeping: URL de-duplication, progress and summary aggregation.
 */
object ImageBatchSaveLogic {
    data class BatchProgress(
        val total: Int,
        val completed: Int,
        val saved: Int,
        val failed: Int,
    ) {
        val fraction: Float
            get() = if (total <= 0) 0f else (completed.toFloat() / total).coerceIn(0f, 1f)
        val isComplete: Boolean get() = total <= 0 || completed >= total
    }

    data class BatchSummary(
        val total: Int,
        val saved: Int,
        val failed: Int,
    ) {
        val allSucceeded: Boolean get() = failed == 0 && saved == total && total > 0
    }

    /** Trims, drops blanks and removes duplicate URLs while keeping first-seen order. */
    fun distinctUrls(urls: List<String>): List<String> =
        urls.asSequence().map { it.trim() }.filter { it.isNotEmpty() }.distinct().toList()

    fun start(total: Int): BatchProgress =
        BatchProgress(total = total.coerceAtLeast(0), completed = 0, saved = 0, failed = 0)

    fun record(progress: BatchProgress, success: Boolean): BatchProgress {
        if (progress.isComplete) return progress
        return progress.copy(
            completed = progress.completed + 1,
            saved = progress.saved + if (success) 1 else 0,
            failed = progress.failed + if (success) 0 else 1,
        )
    }

    fun summary(progress: BatchProgress): BatchSummary =
        BatchSummary(total = progress.total, saved = progress.saved, failed = progress.failed)
}
