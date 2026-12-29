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
import androidx.compose.animation.core.LinearEasing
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
 * Pure geometry, phased cross-fade timing, and lifecycle gates for the official M3E bidirectional
 * `sharedBounds` thread container transform (`FeedCard <-> ThreadPage`).
 * Kept free of Compose composition so all invariants are directly unit-testable.
 */
object ThreadSharedContainerGeometry {
    const val CARD_CORNER_DP: Float = 20f
    const val PAGE_CORNER_DP: Float = 0f
    const val CONTAINER_DURATION_MS: Int = 380

    // Official Material 3 Emphasized deceleration curve: by ~160ms (~42% elapsed), bounds have
    // already contracted ~78% toward the originating FeedCard slot (well below status bar & top cards)
    // before the solid shell unveils FeedCard underneath.
    val CONTAINER_BOUNDS_EASING: androidx.compose.animation.core.Easing = CubicBezierEasing(0.2f, 0f, 0f, 1f)

    // Forward open (FeedCard [z=4f] -> ThreadPage [z=5f]) inside the 100% opaque shell:
    // Phase 1 (0..70ms): FeedCard inner content dissolves into its solid m3eCardContainer shell.
    // Phase 2 (45..155ms): ThreadPage (solid m3ePageCanvas + instant 1L preview) emerges on top.
    const val OPEN_CARD_CONTENT_FADE_OUT_MS: Int = 70
    const val OPEN_PAGE_FADE_IN_DELAY_MS: Int = 45
    const val OPEN_PAGE_FADE_IN_DURATION_MS: Int = 110

    // Return collapse (ThreadPage [z=5f] -> FeedCard [z=4f]) inside the 100% opaque shell:
    // - FeedCard (bottom, z=4f) stays alpha = 1f (100% solid m3eCardContainer + content) safely occluded.
    // - Phase 1 (0..150ms): ThreadPage inner content dissolves into its solid m3ePageCanvas shell while
    //   ThreadPage's outer shell stays 100% opaque alpha = 1f and contracts ~78% toward the card slot
    //   (zero status-bar overlap, zero double-image stacking, zero translucent white wash over Home).
    // - Phase 2 (160..290ms): Once ThreadPage content is gone and bounds have contracted close to
    //   FeedCard's slot, ThreadPage's solid shell fades 1 -> 0, unveiling crisp opaque FeedCard underneath!
    const val RETURN_PAGE_CONTENT_FADE_OUT_MS: Int = 150
    const val RETURN_SHELL_UNVEIL_DELAY_MS: Int = 160
    const val RETURN_SHELL_UNVEIL_DURATION_MS: Int = 130

    const val CONTAINER_Z_INDEX_IN_OVERLAY: Float = 4f
    const val PAGE_Z_INDEX_IN_OVERLAY: Float = 5f
    const val AVATAR_Z_INDEX_IN_OVERLAY: Float = 6f

    /**
     * Gate for keeping MainPage's outer floating bottom dock hidden while a detail page
     * (such as ThreadPage) is still animating out via predictive back or sharedBounds pop.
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
     * - While leaving `Destination.Thread` (returning to Home/Forum), keep it alive until both the
     *   shared transition AND any active predictive-back gesture have fully settled, then clear it.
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
     * Keeps generous card rounding through most of the contraction/expansion and settles to crisp 0dp at
     * full-screen landing.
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
     * single-photo cards) to full-screen portrait page aspect (~0.46). Purely geometric so [OverlayClip]
     * rounds smoothly in both directions without needing extra state.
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

    fun cardReturnEnterTransition(): EnterTransition = EnterTransition.None

    fun cardOpenContentExitTransition(): ExitTransition = fadeOut(
        animationSpec = tween(
            durationMillis = OPEN_CARD_CONTENT_FADE_OUT_MS,
            easing = LinearEasing,
        ),
        targetAlpha = 0f,
    )

    fun pageOpenEnterTransition(): EnterTransition = fadeIn(
        animationSpec = tween(
            durationMillis = OPEN_PAGE_FADE_IN_DURATION_MS,
            delayMillis = OPEN_PAGE_FADE_IN_DELAY_MS,
            easing = FastOutSlowInEasing,
        ),
        initialAlpha = 0f,
    )

    fun pageReturnShellExitTransition(): ExitTransition = fadeOut(
        animationSpec = tween(
            durationMillis = RETURN_SHELL_UNVEIL_DURATION_MS,
            delayMillis = RETURN_SHELL_UNVEIL_DELAY_MS,
            easing = FastOutSlowInEasing,
        ),
        targetAlpha = 0f,
    )

    fun pageReturnContentExitTransition(): ExitTransition = fadeOut(
        animationSpec = tween(
            durationMillis = RETURN_PAGE_CONTENT_FADE_OUT_MS,
            easing = LinearEasing,
        ),
        targetAlpha = 0f,
    )
}

/**
 * Outer shared container shell on [FeedCard]:
 * - Forward open (exiting on bottom): `exit = ExitTransition.None` + `RemeasureToBounds` + solid
 *   `m3eCardContainer` background guarantees a 100% opaque expanding rounded shell filling all bounds.
 * - Return collapse (entering on top): stays `alpha = 0f` during Phase 1 (`0..135ms`) while
 *   `ThreadPage` contracts and dissolves into its solid shell, then smoothly fades in (`135..275ms`)
 *   once bounds are close to the target FeedCard slot.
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
 * Inner content phased fade on [FeedCard]: dissolves card text/media into the solid outer card shell
 * during Phase 1 (`0..85ms`) of forward open so FeedCard and ThreadPage content never overlap.
 */
@Composable
fun Modifier.threadCardContentFade(
    candidateCardKey: String?,
): Modifier = composed {
    if (rememberM3EReduceMotion()) return@composed Modifier
    val coordinator = LocalHeroTransitionCoordinator.current ?: return@composed Modifier
    ThreadSharedContainerGeometry.resolveSharedCardKey(
        candidateCardKey = candidateCardKey,
        activeThreadCardKey = coordinator.activeThreadCardKey,
    ) ?: return@composed Modifier
    if (LocalSharedTransitionScope.current == null) return@composed Modifier
    with(LocalNavAnimatedContentScope.current) {
        Modifier.animateEnterExit(
            enter = EnterTransition.None,
            exit = ThreadSharedContainerGeometry.cardOpenContentExitTransition(),
        )
    }
}

/**
 * Outer shared container shell on [ThreadPage]:
 * - Forward open (entering on top): waits during Phase 1 (`0..80ms`), then emerges smoothly (`80..220ms`)
 *   with its solid `m3ePageCanvas` surface and instant 1L preview on top of the solid card shell.
 * - Return collapse (exiting on bottom): `exit = ExitTransition.None` keeps its solid `m3ePageCanvas`
 *   surface 100% opaque throughout the entire return while `OverlayClip` rounds & clips the shrinking box.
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
            exit = ThreadSharedContainerGeometry.pageReturnShellExitTransition(),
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

/**
 * Inner content phased fade on [ThreadPage]: dissolves TopAppBar + 1L + comments + bottom capsule
 * into the solid `m3ePageCanvas` outer shell during Phase 1 (`0..130ms`) of return collapse, before
 * `FeedCard` begins fading in at `135ms`.
 */
@Composable
fun Modifier.threadPageContentFade(
    candidateCardKey: String?,
): Modifier = composed {
    if (rememberM3EReduceMotion()) return@composed Modifier
    val coordinator = LocalHeroTransitionCoordinator.current ?: return@composed Modifier
    ThreadSharedContainerGeometry.resolveSharedCardKey(
        candidateCardKey = candidateCardKey,
        activeThreadCardKey = coordinator.activeThreadCardKey,
    ) ?: return@composed Modifier
    if (LocalSharedTransitionScope.current == null) return@composed Modifier
    with(LocalNavAnimatedContentScope.current) {
        Modifier.animateEnterExit(
            enter = EnterTransition.None,
            exit = ThreadSharedContainerGeometry.pageReturnContentExitTransition(),
        )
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

