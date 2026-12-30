package com.huanchengfly.tieba.post.ui.common

import androidx.compose.animation.BoundsTransform
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.SharedTransitionScope.OverlayClip
import androidx.compose.animation.SharedTransitionScope.PlaceholderSize
import androidx.compose.animation.SharedTransitionScope.ResizeMode
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.graphicsLayer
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
 * Pure geometry, solid-surface fade-through timing, and lifecycle gates for the official M3E
 * bidirectional `sharedBounds` thread container transform (`FeedCard <-> ThreadPage`).
 *
 * Layering invariant (zero white void, zero double-image stacking, zero bleed-through replies,
 * zero status-bar overlap):
 * - **Bottom full-bounds solid shell (`ThreadPage` root, `z = 4f`, ALWAYS `alpha = 1f`)**:
 *   Uses `EnterTransition.None` / `ExitTransition.None` and draws an opaque `m3eCardContainer`
 *   surface filling 100% of the animated `bounds` rect (clipped to `20dp <-> 0dp`). Because it
 *   never fades, underlying `HomePage` cards can NEVER bleed through the bottom tail of a
 *   shrinking container even when `FeedCard` is much shorter than the animated bounds.
 * - **Inner `ThreadPage` content (`MyScaffold` inside [ThreadSharedContainerRoot])**:
 *   - Open (`PreEnter -> Visible`): stays `alpha = 1f` right beneath the fading `FeedCard`,
 *     so the expanding bottom half immediately shows real content (never a blank slab).
 *   - Return (`Visible -> PostExit`, ONLY when `sharedContentState.isMatchFound == true`):
 *     stays `1f` until `FeedCard` (`z = 5f`) has already reached high opacity, then fades
 *     `1 -> 0` in `85..145ms` into the solid `m3eCardContainer` shell (zero white wash AND
 *     zero semi-transparent replies overlapping `HomePage`). Unmatched fallback slides stay `1f`.
 * - **Top `FeedCard` (`z = 5f`, clipped by the exact same `CardToPageOverlayClip`)**:
 *   - Open (`Visible -> PostExit`): starts `1f` on frame 0 and fades `1 -> 0` in `0..95ms`.
 *   - Return (`PreEnter -> Visible`): waits `0..40ms` (while `ThreadPage` clears the status bar),
 *     then fades `0 -> 1` in `40..125ms` directly over the vivid `ThreadPage` (guaranteeing
 *     `cardAlpha + pageAlpha >= 1f` at every millisecond — zero blank white flash).
 */
object ThreadSharedContainerGeometry {
    const val CARD_CORNER_DP: Float = 20f
    const val PAGE_CORNER_DP: Float = 0f
    const val CONTAINER_DURATION_MS: Int = 300

    // Material 3 Emphasized deceleration curve: snappy contraction (~65% by 85ms, ~92% by 195ms).
    val CONTAINER_BOUNDS_EASING: Easing = CubicBezierEasing(0.2f, 0f, 0f, 1f)

    // Forward open (FeedCard [z=5f] -> ThreadPage [z=4f]):
    // FeedCard fades 1 -> 0 immediately on top of vivid ThreadPage (zero white mist wash).
    const val OPEN_CARD_FADE_OUT_DELAY_MS: Int = 0
    const val OPEN_CARD_FADE_OUT_DURATION_MS: Int = 95

    // Return collapse (ThreadPage solid shell [z=4f] -> FeedCard [z=5f]):
    // 0..40ms: Pure vivid ThreadPage contracts ~30% (top edge clears status bar cleanly).
    // 40..125ms: FeedCard fades 0 -> 1 directly over vivid ThreadPage (card+page >= 1.0, zero white wash).
    // 85..145ms: ThreadPage inner content fades 1 -> 0 beneath FeedCard into opaque m3eCardContainer shell.
    // 145..300ms: 100% crisp FeedCard finishes silky deceleration into its exact feed slot.
    const val RETURN_CARD_FADE_IN_DELAY_MS: Int = 40
    const val RETURN_CARD_FADE_IN_DURATION_MS: Int = 85
    const val RETURN_PAGE_CONTENT_FADE_DELAY_MS: Int = 85
    const val RETURN_PAGE_CONTENT_FADE_DURATION_MS: Int = 60

    // Reveal MainPage's outer floating dock during the final ~90ms landing tail.
    const val RETURN_DOCK_REVEAL_DELAY_MS: Long = 210L

    // ThreadPage root owns the full-bounds opaque solid backing (z=4f); FeedCard sits on top (z=5f).
    const val PAGE_Z_INDEX_IN_OVERLAY: Float = 4f
    const val CONTAINER_Z_INDEX_IN_OVERLAY: Float = 5f
    const val AVATAR_Z_INDEX_IN_OVERLAY: Float = 6f

    /**
     * Gate for keeping MainPage's outer floating bottom dock hidden while a detail page
     * covers the screen or is actively finger-dragged via predictive back, then revealing it
     * in sync with the final landing tail of a shared thread container return.
     */
    fun shouldShowMainFloatingDock(
        isOnMainDestination: Boolean,
        isPredictiveBackActive: Boolean,
        isReturnSettling: Boolean = false,
    ): Boolean {
        if (!isOnMainDestination) return false
        if (isPredictiveBackActive || isReturnSettling) return false
        return true
    }

    /**
     * Bidirectional container transform lifecycle gate:
     * - Keep [activeThreadCardKey] alive for the ENTIRE stay on `Destination.Thread` (unloaded,
     *   fully loaded for 10s+, or scrolled down) so returning always matches the originating card.
     * - While leaving `Destination.Thread`, keep it alive until both the shared transition AND any
     *   active predictive-back gesture have fully settled, then clear it.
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

    /**
     * Safe positive aspect ratio (`width / height`) matching `PicContentRender`'s layout ratio:
     * returns [fallback] when dimensions are missing or non-positive (prevents NaN/Infinity in
     * `Modifier.aspectRatio` from malformed `bsize` or proto metadata).
     */
    fun resolveImageAspectRatio(width: Int, height: Int, fallback: Float = 1f): Float {
        if (width <= 0 || height <= 0) return fallback.coerceIn(0.1f, 10f)
        val r = width.toFloat() / height.toFloat()
        return if (r.isFinite() && r > 0f) r.coerceIn(0.05f, 20f) else fallback.coerceIn(0.1f, 10f)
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

    fun cardOpenExitTransition(): ExitTransition = fadeOut(
        animationSpec = tween(
            durationMillis = OPEN_CARD_FADE_OUT_DURATION_MS,
            delayMillis = OPEN_CARD_FADE_OUT_DELAY_MS,
            easing = FastOutSlowInEasing,
        ),
        targetAlpha = 0f,
    )

    fun cardReturnEnterTransition(): EnterTransition = fadeIn(
        animationSpec = tween(
            durationMillis = RETURN_CARD_FADE_IN_DURATION_MS,
            delayMillis = RETURN_CARD_FADE_IN_DELAY_MS,
            easing = FastOutSlowInEasing,
        ),
        initialAlpha = 0f,
    )
}

/**
 * Top shared container on [FeedCard] (`z = 5f`):
 * - Open: starts 100% vivid opaque on frame 0 and fades directly `1 -> 0` in `0..95ms`.
 * - Return: waits `0..40ms` while the opaque `ThreadPage` clears the status bar, then
 *   cross-dissolves `0 -> 1` in `40..125ms` directly over vivid `ThreadPage` (zero white wash).
 * - Does NOT paint a square background outside `FeedCard`'s own rounded card shape.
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
            enter = ThreadSharedContainerGeometry.cardReturnEnterTransition(),
            exit = ThreadSharedContainerGeometry.cardOpenExitTransition(),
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
    }
}

/**
 * Root shared container wrapper for [ThreadPage]:
 * - Owns the 100% opaque, full-bounds `m3eCardContainer` backing at `z = 4f` with
 *   `EnterTransition.None` / `ExitTransition.None` so NO underlying feed card or semi-transparent
 *   reply can ever bleed through during either open or return.
 * - Fades ONLY its inner content (`1 -> 0` over `85..145ms` on exit) when `isMatchFound == true`,
 *   driven directly by `LocalNavAnimatedContentScope.current.transition` so both tap-back and
 *   predictive-back `SeekableTransitionState` finger dragging stay 1:1 synchronized and reversible.
 * - When `activeThreadCardKey == null` or `isMatchFound == false` (notifications/deep-links/off-screen
 *   fallback), inner content stays 100% vivid opaque (`alpha = 1f`) for crisp solid right slide-out.
 */
@Composable
fun ThreadSharedContainerRoot(
    candidateCardKey: String?,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    val pageCanvas = MaterialTheme.colorScheme.m3ePageCanvas
    val cardContainer = MaterialTheme.colorScheme.m3eCardContainer
    val reduceMotion = rememberM3EReduceMotion()
    val coordinator = LocalHeroTransitionCoordinator.current
    val resolvedKey = if (reduceMotion || coordinator == null) {
        null
    } else {
        ThreadSharedContainerGeometry.resolveSharedCardKey(
            candidateCardKey = candidateCardKey,
            activeThreadCardKey = coordinator.activeThreadCardKey,
        )
    }
    val sharedTransitionScope = LocalSharedTransitionScope.current
    if (resolvedKey == null || sharedTransitionScope == null) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(pageCanvas),
            content = content,
        )
        return
    }

    val navAnimatedScope = LocalNavAnimatedContentScope.current
    val contentAlpha by navAnimatedScope.transition.animateFloat(
        transitionSpec = {
            if (targetState == EnterExitState.PostExit) {
                tween(
                    durationMillis = ThreadSharedContainerGeometry.RETURN_PAGE_CONTENT_FADE_DURATION_MS,
                    delayMillis = ThreadSharedContainerGeometry.RETURN_PAGE_CONTENT_FADE_DELAY_MS,
                    easing = FastOutSlowInEasing,
                )
            } else {
                // Keep inner content crisp (1f) during open and cancel bounce-back.
                tween(durationMillis = 0)
            }
        },
        label = "ThreadSharedContentAlpha",
    ) { state ->
        if (state == EnterExitState.PostExit) 0f else 1f
    }

    with(sharedTransitionScope) {
        val sharedContentState = rememberSharedContentState(key = resolvedKey)
        Box(
            modifier = modifier
                .fillMaxSize()
                .sharedBounds(
                    sharedContentState = sharedContentState,
                    animatedVisibilityScope = navAnimatedScope,
                    enter = EnterTransition.None,
                    exit = ExitTransition.None,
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
                .background(cardContainer),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        // Only fade inner content when an actual FeedCard match exists on screen.
                        // Unmatched fallback slides (deep-link/notification) remain 100% vivid opaque.
                        alpha = if (sharedContentState.isMatchFound) contentAlpha else 1f
                    },
                content = content,
            )
        }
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
            clipInOverlayDuringTransition = OverlayClip(CircleShape),
        )
    }
}
