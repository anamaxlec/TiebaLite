package com.huanchengfly.tieba.post.ui.common

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.SharedTransitionScope.OverlayClip
import androidx.compose.animation.SharedTransitionScope.PlaceholderSize
import androidx.compose.animation.SharedTransitionScope.ResizeMode
import androidx.compose.animation.BoundsTransform
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import com.huanchengfly.tieba.post.core.designsystem.theme.m3eCardContainer
import com.huanchengfly.tieba.post.core.designsystem.theme.m3ePageCanvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.navigation3.ui.LocalNavAnimatedContentScope
import com.huanchengfly.tieba.post.core.designsystem.component.rememberM3EReduceMotion
import com.huanchengfly.tieba.post.core.ui.animation.LocalHeroTransitionCoordinator
import com.huanchengfly.tieba.post.core.ui.animation.LocalSharedTransitionScope

/**
 * Pure geometry & gate helpers for the official M3E `sharedBounds` thread container transition.
 * Kept free of Compose composition so they are trivially unit-testable.
 */
object ThreadSharedContainerGeometry {
    const val CARD_CORNER_DP: Float = 14f
    const val PAGE_CORNER_DP: Float = 0f
    const val BOUNDS_SPRING_DAMPING: Float = 0.84f
    const val BOUNDS_SPRING_STIFFNESS: Float = 360f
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
     * Thread sharedBounds is strictly forward-open (FeedCard -> ThreadPage).
     * Once the open flight settles or the user navigates away from ThreadPage, the active
     * thread card key must be cleared so every return (unloaded, fully loaded, or scrolled)
     * uses consistent solid M3E pop / predictive-back transitions with zero double-stacking.
     */
    fun shouldKeepThreadSharedKey(
        isOnThreadDestination: Boolean,
        isSharedTransitionActive: Boolean,
    ): Boolean = isOnThreadDestination && isSharedTransitionActive

    /**
     * Single-instance gate: returns the sharedBounds key ONLY for the one card matching
     * [activeThreadCardKey], and yields immediately during active predictive-back drags so
     * `TbThemeScene`'s `predictiveBackCardModifier` can render a solid rounded floating card
     * without being lifted into the SharedTransition overlay.
     */
    fun resolveSharedCardKey(
        candidateCardKey: String?,
        activeThreadCardKey: String?,
        hasPreviewOrTarget: Boolean = true,
        predictiveBackActive: Boolean = false,
    ): String? {
        if (predictiveBackActive) return null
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
     * Interpolates the overlay clip corner radius (in dp) from card corner (14dp) toward page corner (0dp).
     * Uses an easing curve that keeps generous corners through most of the expansion and rounds off to 0
     * at full landing so the settled page has crisp square corners.
     */
    fun overlayCornerRadiusDp(progress: Float, startDp: Float = CARD_CORNER_DP, endDp: Float = PAGE_CORNER_DP): Float {
        val p = progress.coerceIn(0f, 1f)
        // Stay rounded early, ease smoothly to square at the end: (1-p)^1.5
        val inv = (1f - p).coerceIn(0f, 1f)
        val weight = inv * kotlin.math.sqrt(inv)
        return endDp + (startDp - endDp) * weight
    }

    /**
     * Progress estimate of an in-flight container from card aspect (~1.4 landscape-ish feed card)
     * to page aspect (~0.45 portrait screen). Purely geometric so it works directly with [OverlayClip].
     */
    fun estimateAspectProgress(width: Float, height: Float): Float {
        if (width <= 0f || height <= 0f) return 1f
        val aspect = width / height
        val cardAspect = 1.4f
        val pageAspect = 0.45f
        val t = ((cardAspect - aspect) / (cardAspect - pageAspect)).coerceIn(0f, 1f)
        return t
    }

    val ThreadBoundsTransform: BoundsTransform = BoundsTransform { _, _ ->
        spring(
            dampingRatio = BOUNDS_SPRING_DAMPING,
            stiffness = BOUNDS_SPRING_STIFFNESS,
        )
    }

    /**
     * OverlayClip using an animated rounded rect that transitions from 14dp card corner to 0dp page corner.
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
            val localRect = bounds
            if (r <= 0.01f) {
                path.addRect(localRect)
            } else {
                val cr = androidx.compose.ui.geometry.CornerRadius(r, r)
                path.addRoundRect(androidx.compose.ui.geometry.RoundRect(localRect, cr, cr, cr, cr))
            }
            return path
        }
        private val path = Path()
    }

    fun containerEnter(): EnterTransition = fadeIn(androidx.compose.animation.core.tween(durationMillis = 60), initialAlpha = 0.92f)
    fun containerExit(): ExitTransition = fadeOut(androidx.compose.animation.core.tween(durationMillis = 60), targetAlpha = 0.92f)
}

@Composable
fun Modifier.threadContainerSharedBounds(
    candidateCardKey: String?,
    zIndexInOverlay: Float = ThreadSharedContainerGeometry.CONTAINER_Z_INDEX_IN_OVERLAY,
): Modifier = composed {
    if (rememberM3EReduceMotion()) return@composed Modifier
    val predictiveActive = LocalPredictiveBackVisualState.current?.activeEdge != null
    val coordinator = LocalHeroTransitionCoordinator.current ?: return@composed Modifier
    val activeKey = coordinator.activeThreadCardKey
    val resolvedKey = ThreadSharedContainerGeometry.resolveSharedCardKey(
        candidateCardKey = candidateCardKey,
        activeThreadCardKey = activeKey,
        predictiveBackActive = predictiveActive,
    ) ?: return@composed Modifier
    val sharedTransitionScope = LocalSharedTransitionScope.current ?: return@composed Modifier
    with(sharedTransitionScope) {
        Modifier.sharedBounds(
            sharedContentState = rememberSharedContentState(key = resolvedKey),
            animatedVisibilityScope = LocalNavAnimatedContentScope.current,
            enter = androidx.compose.animation.EnterTransition.None,
            exit = androidx.compose.animation.ExitTransition.None,
            boundsTransform = ThreadSharedContainerGeometry.ThreadBoundsTransform,
            resizeMode = ResizeMode.scaleToBounds(
                contentScale = androidx.compose.ui.layout.ContentScale.FillWidth,
                alignment = androidx.compose.ui.Alignment.TopCenter,
            ),
            placeholderSize = PlaceholderSize.ContentSize,
            renderInOverlayDuringTransition = true,
            zIndexInOverlay = zIndexInOverlay,
            clipInOverlayDuringTransition = ThreadSharedContainerGeometry.CardToPageOverlayClip,
        )
            // Opaque surface INSIDE sharedBounds so the flying overlay copy never has transparent backing
            .background(MaterialTheme.colorScheme.m3eCardContainer)
    }
}

/**
 * Shared container bounds specifically for the ThreadPage target root, which is also allowed to render
 * when `candidateCardKey` matches the active key (same strict gate, named distinctly for call-site clarity).
 */
@Composable
fun Modifier.threadPageTargetSharedBounds(
    candidateCardKey: String?,
): Modifier = composed {
    val pageCanvas = MaterialTheme.colorScheme.m3ePageCanvas
    if (rememberM3EReduceMotion()) return@composed Modifier.background(pageCanvas)
    val predictiveActive = LocalPredictiveBackVisualState.current?.activeEdge != null
    val coordinator = LocalHeroTransitionCoordinator.current ?: return@composed Modifier.background(pageCanvas)
    val activeKey = coordinator.activeThreadCardKey
    val resolvedKey = ThreadSharedContainerGeometry.resolveSharedCardKey(
        candidateCardKey = candidateCardKey,
        activeThreadCardKey = activeKey,
        predictiveBackActive = predictiveActive,
    ) ?: return@composed Modifier.background(pageCanvas)
    val sharedTransitionScope = LocalSharedTransitionScope.current ?: return@composed Modifier.background(pageCanvas)
    with(sharedTransitionScope) {
        Modifier.sharedBounds(
            sharedContentState = rememberSharedContentState(key = resolvedKey),
            animatedVisibilityScope = LocalNavAnimatedContentScope.current,
            enter = androidx.compose.animation.EnterTransition.None,
            exit = androidx.compose.animation.ExitTransition.None,
            boundsTransform = ThreadSharedContainerGeometry.ThreadBoundsTransform,
            resizeMode = ResizeMode.scaleToBounds(
                contentScale = androidx.compose.ui.layout.ContentScale.FillWidth,
                alignment = androidx.compose.ui.Alignment.TopCenter,
            ),
            placeholderSize = PlaceholderSize.ContentSize,
            renderInOverlayDuringTransition = true,
            zIndexInOverlay = ThreadSharedContainerGeometry.PAGE_Z_INDEX_IN_OVERLAY,
            clipInOverlayDuringTransition = ThreadSharedContainerGeometry.CardToPageOverlayClip,
        )
            // Target page backing inside sharedBounds so the expanding/collapsing page surface is solid
            // from frame 0 (drawn inside the sharedBounds layer so OverlayClip shapes it cleanly).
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
    // Active when a shared transition is currently in progress (or active key is matching)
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

