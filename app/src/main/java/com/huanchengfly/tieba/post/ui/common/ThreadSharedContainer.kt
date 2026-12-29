package com.huanchengfly.tieba.post.ui.common

import androidx.compose.animation.BoundsTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.SharedTransitionScope.OverlayClip
import androidx.compose.animation.SharedTransitionScope.PlaceholderSize
import androidx.compose.animation.SharedTransitionScope.ResizeMode
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.navigation3.ui.LocalNavAnimatedContentScope
import com.huanchengfly.tieba.post.core.designsystem.component.rememberM3EReduceMotion
import com.huanchengfly.tieba.post.core.designsystem.theme.m3eCardContainer
import com.huanchengfly.tieba.post.core.designsystem.theme.m3ePageCanvas
import com.huanchengfly.tieba.post.core.ui.animation.LocalHeroTransitionCoordinator
import com.huanchengfly.tieba.post.core.ui.animation.LocalSharedTransitionScope

/**
 * Pure geometry, direct cross-dissolve timing, and lifecycle gates for the official M3E
 * bidirectional `sharedBounds` thread container transform (`FeedCard <-> ThreadPage`).
 *
 * Design invariant (zero white blank hole, zero double-image stacking, zero status-bar overlap):
 * - Bottom `FeedCard` (`z = 4f`) ALWAYS stays 100% vivid and opaque (`alpha = 1f`), never faded to blank.
 * - Top `ThreadPage` (`z = 5f`) keeps a 100% solid `m3ePageCanvas` backing clipped by `20dp <-> 0dp`
 *   [CardToPageOverlayClip] and NEVER fades its inner content independently into a blank white shell:
 *   - Open (`FeedCard -> ThreadPage`): `ThreadPage` cross-dissolves directly `0 -> 1` in `0..100ms`
 *     (`delay = 0`) on top of the vivid `FeedCard` underneath (zero white mist wash).
 *   - Return (`ThreadPage -> FeedCard`): `ThreadPage` stays 100% vivid opaque (`alpha = 1f`) during
 *     `0..85ms` while Emphasized deceleration contracts bounds ~70% straight toward `FeedCard`'s slot
 *     (occluding `FeedCard` so it never overlaps the status bar or double-stacks), then directly
 *     cross-dissolves `1 -> 0` in `85..185ms` onto the already-vivid `FeedCard` underneath.
 */
object ThreadSharedContainerGeometry {
    const val CARD_CORNER_DP: Float = 20f
    const val PAGE_CORNER_DP: Float = 0f
    const val CONTAINER_DURATION_MS: Int = 290

    // Material 3 Emphasized deceleration curve: fast, snappy contraction (~70% by 85ms, ~93% by 185ms).
    val CONTAINER_BOUNDS_EASING: androidx.compose.animation.core.Easing = CubicBezierEasing(0.2f, 0f, 0f, 1f)

    // Forward open (FeedCard [z=4f] -> ThreadPage [z=5f]): immediate crisp cross-dissolve (zero white mist).
    const val OPEN_PAGE_FADE_IN_DELAY_MS: Int = 0
    const val OPEN_PAGE_FADE_IN_DURATION_MS: Int = 100

    // Return collapse (ThreadPage [z=5f] -> FeedCard [z=4f]):
    // 0..85ms: ThreadPage stays 100% vivid opaque while contracting ~70% toward FeedCard's slot.
    // 85..185ms: Direct 100ms cross-dissolve from vivid ThreadPage onto already-vivid FeedCard underneath.
    // 185..290ms: 100% crisp FeedCard finishes final silky deceleration pixels into its list slot.
    const val RETURN_CROSS_DISSOLVE_DELAY_MS: Int = 85
    const val RETURN_CROSS_DISSOLVE_DURATION_MS: Int = 100

    // Reveal MainPage's outer floating dock during the final ~80ms landing tail (when FeedCard is
    // already >95% landed and ThreadPage is alpha=0) instead of waiting 400ms after landing.
    const val RETURN_DOCK_REVEAL_DELAY_MS: Long = 200L

    const val CONTAINER_Z_INDEX_IN_OVERLAY: Float = 4f
    const val PAGE_Z_INDEX_IN_OVERLAY: Float = 5f
    const val AVATAR_Z_INDEX_IN_OVERLAY: Float = 6f

    /**
     * Gate for keeping MainPage's outer floating bottom dock hidden while a detail page
     * is still covering the screen or actively being finger-dragged via predictive back,
     * then syncing its reveal into the final landing tail so it never lags behind.
     */
    fun shouldShowMainFloatingDock(
        isOnMainDestination: Boolean,
        isPredictiveBackActive: Boolean,
        isSharedTransitionActive: Boolean,
        isReturnSettling: Boolean = false,
    ): Boolean {
        if (!isOnMainDestination) return false
        if (isPredictiveBackActive || isSharedTransitionActive || isReturnSettling) return false
        return true
    }

    /**
     * Bidirectional container transform lifecycle gate:
     * - Keep [activeThreadCardKey] alive for the ENTIRE stay on `Destination.Thread` (whether unloaded,
     *   fully loaded for 10s+, or scrolled down many floors) so returning always matches the originating card.
     * - While leaving `Destination.Thread`, keep it alive until both the shared transition AND any active
     *   predictive-back gesture have fully settled, then clear it.
     */
    fun shouldKeepThreadSharedKey(
        isOnThreadDestination: Boolean,
        isSharedTransitionActive: Boolean,
        isPredictiveBackActive: Boolean = false,
    ): Boolean = isOnThreadDestination || isSharedTransitionActive || isPredictiveBackActive

    /**
     * Single-instance gate: returns the sharedBounds key ONLY for the single card/page matching
     * [activeThreadCardKey]. Kept active during edge-swipe predictive back too so both quick edge
     * swipes and tap backs collapse cleanly into the originating FeedCard.
     */
    fun resolveSharedCardKey(
        candidateCardKey: String?,
        activeThreadCardKey: String?,
        hasPreviewOrTarget: Boolean = true,
        predictiveBackActive: Boolean = false,
    ): String? {
        if (!hasPreviewOrTarget) return null
        if (candidateCardKey.isNullOrEmpty()) return null
        return if (candidateCardKey == activeThreadCardKey) candidateCardKey else null
    }

    /** Avatar sharedElement gate: avatar key must belong to the currently active card container key. */
    fun resolveSharedAvatarKey(
        candidateAvatarKey: String?,
        activeThreadAvatarKey: String?,
    ): String? {
        if (candidateAvatarKey.isNullOrEmpty()) return null
        return if (candidateAvatarKey == activeThreadAvatarKey) candidateAvatarKey else null
    }

    /**
     * Interpolates the overlay clip corner radius (in dp) from card corner (20dp) toward page corner (0dp).
     */
    fun overlayCornerRadiusDp(
        progress: Float,
        startDp: Float = CARD_CORNER_DP,
        endDp: Float = PAGE_CORNER_DP,
    ): Float {
        val p = progress.coerceIn(0f, 1f)
        val inv = (1f - p).coerceIn(0f, 1f)
        val weight = inv * kotlin.math.sqrt(inv)
        return endDp + (startDp - endDp) * weight
    }

    /**
     * Progress estimate of an in-flight container from card aspect (~0.95+ feed card, including tall
     * single-photo cards) to full-screen portrait page aspect (~0.46).
     */
    fun estimateAspectProgress(width: Float, height: Float): Float {
        if (width <= 0f || height <= 0f) return 1f
        val aspect = width / height
        val cardAspect = 0.95f
        val pageAspect = 0.46f
        return ((cardAspect - aspect) / (cardAspect - pageAspect)).coerceIn(0f, 1f)
    }

    val ThreadBoundsTransform: BoundsTransform = BoundsTransform { _, _ ->
        tween(
            durationMillis = CONTAINER_DURATION_MS,
            easing = CONTAINER_BOUNDS_EASING,
        )
    }

    /**
     * OverlayClip using a dynamic rounded rect transitioning seamlessly between 20dp card corners
     * and 0dp full-screen page corners, strictly clipping all overflowing content inside the shell.
     */
    val CardToPageOverlayClip: OverlayClip = object : OverlayClip {
        override fun getClipPath(
            sharedContentState: SharedTransitionScope.SharedContentState,
            bounds: Rect,
            layoutDirection: LayoutDirection,
            density: Density,
        ): Path {
            val progress = estimateAspectProgress(bounds.width, bounds.height)
            val radiusDp = overlayCornerRadiusDp(progress)
            val r = with(density) { radiusDp.dp.toPx() }
            path.rewind()
            if (r <= 0.01f) {
                path.addRect(bounds)
            } else {
                val cr = CornerRadius(r, r)
                path.addRoundRect(RoundRect(bounds, cr, cr, cr, cr))
            }
            return path
        }

        private val path = Path()
    }

    fun pageOpenEnterTransition(): EnterTransition = fadeIn(
        animationSpec = tween(
            durationMillis = OPEN_PAGE_FADE_IN_DURATION_MS,
            delayMillis = OPEN_PAGE_FADE_IN_DELAY_MS,
            easing = FastOutSlowInEasing,
        ),
        initialAlpha = 0f,
    )

    fun pageReturnCrossDissolveExitTransition(): ExitTransition = fadeOut(
        animationSpec = tween(
            durationMillis = RETURN_CROSS_DISSOLVE_DURATION_MS,
            delayMillis = RETURN_CROSS_DISSOLVE_DELAY_MS,
            easing = FastOutSlowInEasing,
        ),
        targetAlpha = 0f,
    )
}

/**
 * Bottom shared container on [FeedCard] (`z = 4f`):
 * Always stays 100% vivid and opaque (`EnterTransition.None`, `ExitTransition.None`) with solid
 * `m3eCardContainer` backing so there is never a blank white void on either open or return.
 */
@Composable
fun Modifier.threadContainerSharedBounds(
    candidateCardKey: String?,
    zIndexInOverlay: Float = ThreadSharedContainerGeometry.CONTAINER_Z_INDEX_IN_OVERLAY,
): Modifier = composed {
    if (rememberM3EReduceMotion()) return@composed Modifier
    val coordinator = LocalHeroTransitionCoordinator.current ?: return@composed Modifier
    val resolvedKey = ThreadSharedContainerGeometry.resolveSharedCardKey(
        candidateCardKey = candidateCardKey,
        activeThreadCardKey = coordinator.activeThreadCardKey,
    ) ?: return@composed Modifier
    val sharedTransitionScope = LocalSharedTransitionScope.current ?: return@composed Modifier
    with(sharedTransitionScope) {
        Modifier.sharedBounds(
            sharedContentState = rememberSharedContentState(key = resolvedKey),
            animatedVisibilityScope = LocalNavAnimatedContentScope.current,
            enter = EnterTransition.None,
            exit = ExitTransition.None,
            boundsTransform = ThreadSharedContainerGeometry.ThreadBoundsTransform,
            resizeMode = ResizeMode.scaleToBounds(
                contentScale = ContentScale.FillWidth,
                alignment = Alignment.TopCenter,
            ),
            placeholderSize = PlaceholderSize.ContentSize,
            renderInOverlayDuringTransition = true,
            zIndexInOverlay = zIndexInOverlay,
            clipInOverlayDuringTransition = ThreadSharedContainerGeometry.CardToPageOverlayClip,
        )
            .background(MaterialTheme.colorScheme.m3eCardContainer)
    }
}

/**
 * Top shared container on [ThreadPage] (`z = 5f`):
 * - Open: immediately cross-dissolves (`0..100ms`, `delay = 0`) over the vivid `FeedCard` below.
 * - Return: stays 100% vivid opaque during `0..85ms` while contracting ~70% toward `FeedCard`'s
 *   exact slot (zero status-bar overlap, zero double-image stacking), then directly cross-dissolves
 *   (`85..185ms`) onto the vivid `FeedCard` below (zero 200ms blank white void).
 * - When `activeThreadCardKey == null` (no originating card), returns plain `.background(pageCanvas)`
 *   so fallback full-width right slide stays 100% vivid opaque.
 */
@Composable
fun Modifier.threadPageTargetSharedBounds(
    candidateCardKey: String?,
): Modifier = composed {
    val pageCanvas = MaterialTheme.colorScheme.m3ePageCanvas
    if (rememberM3EReduceMotion()) return@composed Modifier.background(pageCanvas)
    val coordinator = LocalHeroTransitionCoordinator.current ?: return@composed Modifier.background(pageCanvas)
    val resolvedKey = ThreadSharedContainerGeometry.resolveSharedCardKey(
        candidateCardKey = candidateCardKey,
        activeThreadCardKey = coordinator.activeThreadCardKey,
    ) ?: return@composed Modifier.background(pageCanvas)
    val sharedTransitionScope = LocalSharedTransitionScope.current ?: return@composed Modifier.background(pageCanvas)
    with(sharedTransitionScope) {
        Modifier.sharedBounds(
            sharedContentState = rememberSharedContentState(key = resolvedKey),
            animatedVisibilityScope = LocalNavAnimatedContentScope.current,
            enter = ThreadSharedContainerGeometry.pageOpenEnterTransition(),
            exit = ThreadSharedContainerGeometry.pageReturnCrossDissolveExitTransition(),
            boundsTransform = ThreadSharedContainerGeometry.ThreadBoundsTransform,
            resizeMode = ResizeMode.scaleToBounds(
                contentScale = ContentScale.FillWidth,
                alignment = Alignment.TopCenter,
            ),
            placeholderSize = PlaceholderSize.ContentSize,
            renderInOverlayDuringTransition = true,
            zIndexInOverlay = ThreadSharedContainerGeometry.PAGE_Z_INDEX_IN_OVERLAY,
            clipInOverlayDuringTransition = ThreadSharedContainerGeometry.CardToPageOverlayClip,
        )
            .background(pageCanvas)
    }
}

@Composable
fun isThreadSharedBoundsActive(candidateCardKey: String?): Boolean {
    val coordinator = LocalHeroTransitionCoordinator.current ?: return false
    val sharedScope = LocalSharedTransitionScope.current ?: return false
    if (rememberM3EReduceMotion()) return false
    val activeKey = ThreadSharedContainerGeometry.resolveSharedCardKey(
        candidateCardKey = candidateCardKey,
        activeThreadCardKey = coordinator.activeThreadCardKey,
    ) ?: return false
    return sharedScope.isTransitionActive || coordinator.isThreadCardActive(activeKey)
}

@Composable
fun Modifier.threadAvatarSharedElement(
    candidateAvatarKey: String?,
): Modifier = composed {
    if (rememberM3EReduceMotion()) return@composed Modifier
    val coordinator = LocalHeroTransitionCoordinator.current ?: return@composed Modifier
    val resolvedKey = ThreadSharedContainerGeometry.resolveSharedAvatarKey(
        candidateAvatarKey = candidateAvatarKey,
        activeThreadAvatarKey = coordinator.activeThreadAvatarKey,
    ) ?: return@composed Modifier
    val sharedTransitionScope = LocalSharedTransitionScope.current ?: return@composed Modifier
    with(sharedTransitionScope) {
        Modifier.sharedElement(
            sharedContentState = rememberSharedContentState(key = resolvedKey),
            animatedVisibilityScope = LocalNavAnimatedContentScope.current,
            boundsTransform = ThreadSharedContainerGeometry.ThreadBoundsTransform,
            placeholderSize = PlaceholderSize.ContentSize,
            renderInOverlayDuringTransition = true,
            zIndexInOverlay = ThreadSharedContainerGeometry.AVATAR_Z_INDEX_IN_OVERLAY,
            clipInOverlayDuringTransition = OverlayClip(androidx.compose.foundation.shape.CircleShape),
        )
    }
}

