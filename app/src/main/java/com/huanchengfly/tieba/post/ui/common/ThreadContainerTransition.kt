package com.huanchengfly.tieba.post.ui.common

import androidx.compose.animation.ContentTransform
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.ui.graphics.TransformOrigin

/**
 * Lightweight registry recording the most recent on-screen bounds of a tapped thread card.
 * Deliberately NOT a shared-element / sharedBounds system:
 * - No text or image node is lifted into an overlay -> zero text ghosting, zero image stretch,
 *   zero layout reflow jumps on return.
 * - The transition is an anchor-rect spatial container transition: Thread expands (uniform scale +
 *   outer rounded-corner container) from the tapped card's spatial center origin, and contracts
 *   back toward that same origin on pop, with a clean fallback to screen center when the anchor is
 *   missing, stale, mismatched, or scrolled off screen.
 */
data class ThreadAnchorSnapshot(
    val threadId: Long,
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float,
    val timestampMillis: Long,
) {
    val width: Float get() = right - left
    val height: Float get() = bottom - top
    val centerX: Float get() = (left + right) * 0.5f
    val centerY: Float get() = (top + bottom) * 0.5f
}

object ThreadTransitionAnchorStore {
    private const val MAX_TRACKED_THREADS = 24

    private val lock = Any()
    private val snapshotsByThread = LinkedHashMap<Long, ThreadAnchorSnapshot>(
        MAX_TRACKED_THREADS,
        0.75f,
        true,
    )

    @Volatile
    var latest: ThreadAnchorSnapshot? = null
        private set

    fun record(
        threadId: Long,
        left: Float,
        top: Float,
        right: Float,
        bottom: Float,
        timestampMillis: Long = System.currentTimeMillis(),
    ) {
        if (right > left && bottom > top) {
            val snapshot = ThreadAnchorSnapshot(threadId, left, top, right, bottom, timestampMillis)
            synchronized(lock) {
                snapshotsByThread[threadId] = snapshot
                while (snapshotsByThread.size > MAX_TRACKED_THREADS) {
                    val eldestKey = snapshotsByThread.keys.firstOrNull() ?: break
                    snapshotsByThread.remove(eldestKey)
                }
            }
            latest = snapshot
        }
    }

    fun record(threadId: Long, left: Float, top: Float, right: Float, bottom: Float) {
        record(threadId, left, top, right, bottom, System.currentTimeMillis())
    }

    fun snapshotFor(threadId: Long): ThreadAnchorSnapshot? {
        synchronized(lock) {
            snapshotsByThread[threadId]?.let { return it }
        }
        val current = latest ?: return null
        return if (current.threadId == threadId) current else null
    }

    fun clear() {
        synchronized(lock) { snapshotsByThread.clear() }
        latest = null
    }
}

/**
 * Pure geometry & validation for the Thread anchor container transition (unit-testable without Android).
 */
object ThreadContainerTransitionGeometry {
    const val MAX_ANCHOR_AGE_MS: Long = 600L
    const val ANCHOR_INITIAL_SCALE: Float = 0.90f
    const val MIN_ANCHOR_INITIAL_SCALE: Float = 0.86f
    const val MAX_ANCHOR_INITIAL_SCALE: Float = 0.94f
    const val FALLBACK_INITIAL_SCALE: Float = 0.88f
    const val FALLBACK_ORIGIN_X: Float = 0.5f
    const val FALLBACK_ORIGIN_Y: Float = 0.45f
    const val MAX_CORNER_DP: Float = 26f

    data class ResolvedOrigin(
        val originX: Float,
        val originY: Float,
        val initialScale: Float,
        val anchorBacked: Boolean,
    ) {
        val transformOrigin: TransformOrigin get() = TransformOrigin(originX, originY)
    }

    /**
     * Validates [anchor] for [threadId] against visible viewport `[0, screenWidth] x [0, screenHeight]`
     * and [nowMillis]. Returns a valid [ResolvedOrigin] or `null` when invalid (caller uses fallback).
     */
    fun resolveValidAnchor(
        anchor: ThreadAnchorSnapshot?,
        threadId: Long,
        screenWidth: Float,
        screenHeight: Float,
        nowMillis: Long,
        maxAgeMillis: Long = MAX_ANCHOR_AGE_MS,
    ): ResolvedOrigin? {
        if (anchor == null || screenWidth <= 0f || screenHeight <= 0f) return null
        if (anchor.threadId != threadId) return null
        val age = nowMillis - anchor.timestampMillis
        if (age < 0L || age > maxAgeMillis) return null
        if (anchor.width <= 0f || anchor.height <= 0f) return null
        val cx = anchor.centerX
        val cy = anchor.centerY
        if (cx !in 0f..screenWidth || cy !in 0f..screenHeight) return null
        // A tiny card edge peeking into viewport (<10% of its height visible) is not a meaningful anchor.
        val visibleHeight = minOf(anchor.bottom, screenHeight) - maxOf(anchor.top, 0f)
        if (visibleHeight < anchor.height * 0.25f) return null

        val originX = (cx / screenWidth).coerceIn(0.12f, 0.88f)
        val originY = (cy / screenHeight).coerceIn(0.10f, 0.90f)
        val widthFraction = (anchor.width / screenWidth)
            .coerceIn(MIN_ANCHOR_INITIAL_SCALE, MAX_ANCHOR_INITIAL_SCALE)
        // Blend slightly toward a uniform pleasant card scale (0.90f) to keep text crisp during flight.
        val scale = (widthFraction * 0.4f + ANCHOR_INITIAL_SCALE * 0.6f)
            .coerceIn(MIN_ANCHOR_INITIAL_SCALE, MAX_ANCHOR_INITIAL_SCALE)
        return ResolvedOrigin(originX, originY, scale, anchorBacked = true)
    }

    fun fallbackOrigin(): ResolvedOrigin = ResolvedOrigin(
        originX = FALLBACK_ORIGIN_X,
        originY = FALLBACK_ORIGIN_Y,
        initialScale = FALLBACK_INITIAL_SCALE,
        anchorBacked = false,
    )

    fun resolveOrigin(
        anchor: ThreadAnchorSnapshot?,
        threadId: Long,
        screenWidth: Float,
        screenHeight: Float,
        nowMillis: Long,
    ): ResolvedOrigin =
        resolveValidAnchor(anchor, threadId, screenWidth, screenHeight, nowMillis)
            ?: fallbackOrigin()

    fun cornerRadiusDp(progress: Float): Float =
        (1f - progress.coerceIn(0f, 1f)) * MAX_CORNER_DP
}

object ThreadContainerTransitions {
    private val spatialSpec: FiniteAnimationSpec<Float>
        get() = tween(durationMillis = 360, easing = FastOutSlowInEasing)

    /**
     * Thread enter: uniform scale expansion anchored at the tapped card's center at FULL opacity
     * (alpha stays 1f — zero fade means zero cross-exposure of feed text and zero white flash).
     * Underlying feed stays solid underneath (`scaleOut` 1 -> 0.97, no alpha fade).
     */
    fun enterSpec(origin: ThreadContainerTransitionGeometry.ResolvedOrigin): ContentTransform {
        return ContentTransform(
            targetContentEnter = scaleIn(
                animationSpec = spatialSpec,
                initialScale = origin.initialScale,
                transformOrigin = origin.transformOrigin,
            ),
            initialContentExit = scaleOut(
                animationSpec = spatialSpec,
                targetScale = 0.97f,
                transformOrigin = TransformOrigin(0.5f, 0.5f),
            ),
            targetContentZIndex = 1f,
            sizeTransform = null,
        )
    }

    /**
     * Thread pop: symmetric contraction of Thread back toward the stored anchor origin (or center
     * fallback) while the underlying feed restores cleanly underneath at full opacity — no white
     * flash, no text cross-exposure, no jump on settle.
     */
    fun popSpec(origin: ThreadContainerTransitionGeometry.ResolvedOrigin): ContentTransform {
        return ContentTransform(
            targetContentEnter = scaleIn(
                animationSpec = spatialSpec,
                initialScale = 0.97f,
                transformOrigin = TransformOrigin(0.5f, 0.5f),
            ),
            initialContentExit = scaleOut(
                animationSpec = spatialSpec,
                targetScale = origin.initialScale,
                transformOrigin = origin.transformOrigin,
            ) + fadeOut(
                animationSpec = tween(durationMillis = 150, delayMillis = 165, easing = LinearEasing),
                targetAlpha = 0f,
            ),
            targetContentZIndex = -1f,
            sizeTransform = null,
        )
    }
}
