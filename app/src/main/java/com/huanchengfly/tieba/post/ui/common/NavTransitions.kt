package com.huanchengfly.tieba.post.ui.common

import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.VisibilityThreshold
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.animation.unveilIn
import androidx.compose.material3.MotionScheme
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.unit.IntOffset
import androidx.navigationevent.NavigationEvent
import com.huanchengfly.tieba.post.core.common.ktx.unsafeLazy

/**
 * Authentic Material 3 Expressive horizontal Shared Axis X navigation transitions, driven by
 * [MotionScheme.expressive] physics specs.
 *
 * Z-ordering contract (`targetContentZIndex` is the incoming target's layer; outgoing initial stays at `0f`):
 * - Push: `targetContentZIndex = 1f` -> new page enters above the outgoing page.
 * - Pop: `targetContentZIndex = -1f` -> outgoing page stays on the higher Z layer while sliding out
 *   cleanly on top of the previous page.
 *
 * Note on NavDisplay 1.2.2: `NavDisplay` overrides `ContentTransform.targetContentZIndex` with its own
 * internal `MutableObjectFloatMap` (`zIndices`) at render time; for any pop/predictive target it assigns
 * `min(existing) - 1f` (so the leaving page stays above the returning page) and prunes stale entries once
 * `transition.isRunning == false`. We still declare consistent `targetContentZIndex` values here for
 * non-NavDisplay callers and documentation clarity.
 *
 * All specs settle at exact resting values (`offset = 0`, `scale = 1f`, `alpha = 1f` for incoming) with
 * `sizeTransform = null`, leaving zero residue after finish/cancel.
 */
@Immutable
class NavTransitions(
    val enterTransition: EnterTransition,
    val exitTransition: ExitTransition,
    val popEnterTransition: EnterTransition = enterTransition,
    val popExitTransition: ExitTransition = exitTransition,
    val targetContentZIndex: Float = 1f,
    val popTargetContentZIndex: Float = -1f,
) {

    val transitionSpec: ContentTransform
        get() = ContentTransform(
            targetContentEnter = enterTransition,
            initialContentExit = exitTransition,
            targetContentZIndex = targetContentZIndex,
            sizeTransform = null,
        )

    val popTransitionSpec: ContentTransform
        get() = ContentTransform(
            targetContentEnter = popEnterTransition,
            initialContentExit = popExitTransition,
            targetContentZIndex = popTargetContentZIndex,
            sizeTransform = null,
        )

    companion object {
        private val spatialSpec: FiniteAnimationSpec<IntOffset>
            get() = MotionScheme.expressive().defaultSpatialSpec()

        private val effectsSpec: FiniteAnimationSpec<Float>
            get() = MotionScheme.expressive().defaultEffectsSpec()

        /**
         * Predictive back scrim tint (`0.24` alpha at rest under the finger -> `0` at full return).
         * Rendered via [unveilIn] which draws a scrim OVER the incoming page without touching the
         * incoming page's own alpha, avoiding cross-fade ghosting.
         */
        val PredictiveScrimColor: Color = Color.Black.copy(alpha = PredictiveBackGeometry.SCRIM_MAX_ALPHA)

        @Suppress("UNCHECKED_CAST")
        fun <T> defaultAnimationSpec(): FiniteAnimationSpec<T> {
            return MotionScheme.expressive().defaultSpatialSpec<T>()
        }

        val DefaultTransitions: NavTransitions by unsafeLazy {
            NavTransitions(
                // Push: new page enters from the right (+18% -> 0) with soft fade-in on top (Z = 1).
                enterTransition = slideInHorizontally(
                    animationSpec = spatialSpec,
                    initialOffsetX = { it * 18 / 100 },
                ) + fadeIn(animationSpec = effectsSpec, initialAlpha = 0f),
                // Push outgoing: previous page retreats left (0 -> -8%) with subtle fade on lower layer.
                exitTransition = slideOutHorizontally(
                    animationSpec = spatialSpec,
                    targetOffsetX = { -it * 8 / 100 },
                ) + fadeOut(animationSpec = effectsSpec, targetAlpha = 0f),
                // Pop: 100% solid opaque full-width horizontal slide-out (alpha stays 1f throughout —
                // zero 50% translucent text ghosting over dense feeds). Underlying page glides smoothly
                // from -18% -> 0% with a subtle dimming veil fading out cleanly.
                popEnterTransition = slideInHorizontally(
                    animationSpec = spatialSpec,
                    initialOffsetX = { -it * 18 / 100 },
                ) + unveilIn(
                    animationSpec = tween(durationMillis = 260, easing = FastOutSlowInEasing),
                    initialColor = Color.Black.copy(alpha = 0.14f),
                ),
                popExitTransition = slideOutHorizontally(
                    animationSpec = spatialSpec,
                    targetOffsetX = { it },
                ),
                targetContentZIndex = 1f,
                popTargetContentZIndex = -1f,
            )
        }

        /**
         * Predictive back transition driven by [swipeEdge].
         *
         * Why linear `tween` with `LinearEasing` instead of springs:
         * During an active edge drag, `NavDisplay` calls `SeekableTransitionState.seekTo(progress, previous)`
         * which maps finger `progress` to `playTime = fraction * transition.totalDurationNanos` and evaluates
         * every animation through `TargetBasedAnimation.getValueFromNanos(playTime)`. With a spring spec,
         * `getValueFromNanos` follows the non-linear spring curve (reaching ~0.85 at 50% play time and
         * overshooting), so finger tracking feels jumpy and fades complete way too early.
         * With `tween(320, easing = LinearEasing)` and `sizeTransform = null`, `totalDurationNanos` is
         * deterministic (320ms) and seeked values are exact linear interpolations of finger progress,
         * making release-commit and release-cancel smooth linear continuation of the finger position.
         *
         * Geometry during predictive drag:
         * - Outgoing (leaving) page: stays **fully opaque (`alpha = 1f`)**, scales symmetrically around
         *   its center (`TransformOrigin(0.5f, 0.5f)`) from `1f -> 0.88f` with a slight swipe-direction
         *   horizontal drift (`0 -> ±22%`), while [PredictiveBackSceneDecorator] adds rounded corners
         *   (`0 -> 28dp`) and soft elevation shadow — a crisp floating card above the previous page.
         * - Incoming (underlying) page: subtle parallax offset (`-5%` left / `+5%` right -> `0`) and
         *   scale (`0.96f -> 1f`) with **no alpha fade** (`alpha = 1f`), and a dim scrim that fades out
         *   via [unveilIn] from `0.24` alpha to transparent.
         */
        fun predictivePopContentTransform(
            @NavigationEvent.SwipeEdge swipeEdge: Int,
            durationMillis: Int = PredictiveBackGeometry.SEEK_DURATION_MS,
        ): ContentTransform {
            val offsetDirection = PredictiveBackGeometry.outgoingDirection(swipeEdge)
            val offsetSpec: FiniteAnimationSpec<IntOffset> = tween(
                durationMillis = durationMillis,
                easing = LinearEasing,
            )
            val scaleSpec: FiniteAnimationSpec<Float> = tween(
                durationMillis = durationMillis,
                easing = LinearEasing,
            )
            val colorSpec: FiniteAnimationSpec<Color> = tween(
                durationMillis = durationMillis,
                easing = LinearEasing,
            )
            // Keep the floating card 100% solid opaque (alpha = 1f) from 0% to 100% — zero fadeOut
            // and zero mid-screen translucent text ghosting. During active drag (0..72%), the card
            // tracks the finger gently (±0% -> ±6% width); on release commit (72..100%), it whips
            // cleanly off the swipe exit edge (±6% -> ±105% width) at full opacity.
            val exitOffsetSpec: FiniteAnimationSpec<IntOffset> = tween(
                durationMillis = durationMillis,
                easing = PredictiveBackGeometry.ExitOffsetEasing,
            )
            return ContentTransform(
                targetContentEnter = slideInHorizontally(
                    animationSpec = offsetSpec,
                    initialOffsetX = { (PredictiveBackGeometry.incomingInitialOffsetFraction(swipeEdge) * it).toInt() },
                ) + scaleIn(
                    animationSpec = scaleSpec,
                    initialScale = PredictiveBackGeometry.INCOMING_INITIAL_SCALE,
                ) + unveilIn(
                    animationSpec = colorSpec,
                    initialColor = PredictiveScrimColor,
                ),
                initialContentExit = scaleOut(
                    animationSpec = scaleSpec,
                    targetScale = PredictiveBackGeometry.OUTGOING_TARGET_SCALE,
                    transformOrigin = TransformOrigin(PredictiveBackGeometry.outgoingTransformOriginX(), 0.5f),
                ) + slideOutHorizontally(
                    animationSpec = exitOffsetSpec,
                    targetOffsetX = {
                        (PredictiveBackGeometry.outgoingCommitExitOffsetFraction(swipeEdge) * it).toInt()
                    },
                ),
                targetContentZIndex = -1f,
                sizeTransform = null,
            )
        }

        /**
         * Cross-tab predictive back (leaving a detail page back to a top-level tab): clean horizontal
         * axis + late tail fade on outgoing only, with linear specs for exact finger tracking.
         */
        fun predictiveCrossTabPopContentTransform(
            @NavigationEvent.SwipeEdge swipeEdge: Int,
        ): ContentTransform {
            val dir = PredictiveBackGeometry.outgoingDirection(swipeEdge)
            val offsetSpec: FiniteAnimationSpec<IntOffset> = tween(
                durationMillis = PredictiveBackGeometry.SEEK_DURATION_MS,
                easing = LinearEasing,
            )
            return ContentTransform(
                targetContentEnter = slideInHorizontally(
                    animationSpec = offsetSpec,
                    initialOffsetX = { -dir * it * 6 / 100 },
                ),
                initialContentExit = slideOutHorizontally(
                    animationSpec = offsetSpec,
                    targetOffsetX = { dir * it * 28 / 100 },
                ) + fadeOut(
                    animationSpec = tween(
                        durationMillis = PredictiveBackGeometry.SEEK_DURATION_MS * 35 / 100,
                        delayMillis = PredictiveBackGeometry.SEEK_DURATION_MS * 65 / 100,
                        easing = LinearEasing,
                    ),
                    targetAlpha = 0f,
                ),
                targetContentZIndex = -1f,
                sizeTransform = null,
            )
        }

        /**
         * Search enter transition: clean atmospheric fade for the page backdrop while [SearchPage]
         * drives the genuine horizontal capsule expansion anchored at the bottom-right 52dp search
         * circle FAB via `LocalNavAnimatedContentScope.current.transition`.
         */
        fun searchEnterContentTransform(): ContentTransform {
            val effects = MotionScheme.expressive().defaultEffectsSpec<Float>()
            return ContentTransform(
                targetContentEnter = fadeIn(animationSpec = effects, initialAlpha = 0f),
                initialContentExit = fadeOut(animationSpec = effects, targetAlpha = 0f),
                targetContentZIndex = 1f,
                sizeTransform = null,
            )
        }

        /**
         * Search pop transition: clean fade out while the bottom search capsule smoothly collapses
         * horizontally back into the bottom-right 52dp search circle FAB.
         */
        fun searchPopContentTransform(): ContentTransform {
            val effects = MotionScheme.expressive().defaultEffectsSpec<Float>()
            return ContentTransform(
                targetContentEnter = fadeIn(animationSpec = effects, initialAlpha = 0f),
                initialContentExit = fadeOut(animationSpec = effects, targetAlpha = 0f),
                targetContentZIndex = -1f,
                sizeTransform = null,
            )
        }

        /**
         * Predictive back transition for Search: swipeEdge-aware subtle horizontal offset with linear
         * seek specs so the bottom search capsule scrubs reversibly back toward the 52dp right-anchored
         * circle via the live seekable nav transition. Search is excluded from rounded card clipping.
         */
        fun predictiveSearchPopContentTransform(
            @NavigationEvent.SwipeEdge swipeEdge: Int,
        ): ContentTransform {
            val offsetDirection = PredictiveBackGeometry.outgoingDirection(swipeEdge)
            val offsetSpec: FiniteAnimationSpec<IntOffset> = tween(
                durationMillis = PredictiveBackGeometry.SEEK_DURATION_MS,
                easing = LinearEasing,
            )
            val fadeSpec: FiniteAnimationSpec<Float> = tween(
                durationMillis = PredictiveBackGeometry.SEEK_DURATION_MS * 45 / 100,
                delayMillis = PredictiveBackGeometry.SEEK_DURATION_MS * 55 / 100,
                easing = LinearEasing,
            )
            return ContentTransform(
                targetContentEnter = slideInHorizontally(
                    animationSpec = offsetSpec,
                    initialOffsetX = { -offsetDirection * it * 4 / 100 },
                ),
                initialContentExit = slideOutHorizontally(
                    animationSpec = offsetSpec,
                    targetOffsetX = { offsetDirection * it * 18 / 100 },
                ) + fadeOut(animationSpec = fadeSpec, targetAlpha = 0f),
                targetContentZIndex = -1f,
                sizeTransform = null,
            )
        }

        /**
         * Lightweight horizontal Shared Axis X for reduced-motion users (no scale, pure offset + fade).
         */
        val SlideTransitions: NavTransitions by unsafeLazy {
            NavTransitions(
                enterTransition = slideInHorizontally(
                    animationSpec = spatialSpec,
                    initialOffsetX = { it / 12 },
                ) + fadeIn(animationSpec = effectsSpec),
                exitTransition = slideOutHorizontally(
                    animationSpec = spatialSpec,
                    targetOffsetX = { -it / 24 },
                ) + fadeOut(animationSpec = effectsSpec, targetAlpha = 0f),
                popEnterTransition = slideInHorizontally(
                    animationSpec = spatialSpec,
                    initialOffsetX = { -it / 24 },
                ) + fadeIn(animationSpec = effectsSpec),
                popExitTransition = slideOutHorizontally(
                    animationSpec = spatialSpec,
                    targetOffsetX = { it / 12 },
                ) + fadeOut(animationSpec = effectsSpec, targetAlpha = 0f),
                targetContentZIndex = 1f,
                popTargetContentZIndex = -1f,
            )
        }
    }
}

/**
 * Pure geometry & interpolation constants for predictive back preview, exposed for unit tests verifying
 * linear progress mapping, symmetric edge offsets, and exact resting convergence.
 */
object PredictiveBackGeometry {
    /** Duration used by linear seek specs so `fraction` maps 1:1 onto interpolated geometry. */
    const val SEEK_DURATION_MS: Int = 320

    /** Symmetric outgoing card contraction target (`1f -> 0.90f`, ~5% margin on left & right edges). */
    const val OUTGOING_TARGET_SCALE: Float = 0.86f

    /** Gentle horizontal follow of the finger at full drag (`±4%` of width), keeping both rounded edges on-screen. */
    const val OUTGOING_DRIFT_FRACTION: Float = 0.04f

    /** Parallax scale on the underlying page (`0.96f -> 1f`). */
    const val INCOMING_INITIAL_SCALE: Float = 0.95f

    /** Maximum scrim alpha drawn on top of the underlying page at `fraction = 0`. */
    const val SCRIM_MAX_ALPHA: Float = 0.24f

    /** Floating card corner radius at full drag (in dp). */
    const val CARD_MAX_CORNER_DP: Float = 28f

    /** Progress fraction where active drag drift hands off to solid off-screen commit slide-out. */
    const val COMMIT_SLIDE_OUT_START_FRACTION: Float = 0.72f

    /** Final off-screen exit offset fraction so the solid card clears the viewport without fading. */
    const val COMMIT_EXIT_OFFSET_FRACTION: Float = 1.05f

    /**
     * Two-phase normalized offset curve for [predictivePopContentTransform]:
     * - `0..0.72`: gentle linear finger-follow drift (`0 -> OUTGOING_DRIFT_FRACTION` of screen width).
     * - `0.72..1.0`: smooth quadratic whip-out (`OUTGOING_DRIFT_FRACTION -> COMMIT_EXIT_OFFSET_FRACTION`)
     *   so the 100% opaque rounded card clears the screen edge with zero mid-screen translucent ghosting.
     */
    val ExitOffsetEasing: androidx.compose.animation.core.Easing =
        androidx.compose.animation.core.Easing { fraction ->
            exitOffsetNormalized(fraction)
        }

    fun exitOffsetNormalized(progress: Float): Float {
        val p = progress.coerceIn(0f, 1f)
        val driftRatio = OUTGOING_DRIFT_FRACTION / COMMIT_EXIT_OFFSET_FRACTION
        return if (p <= COMMIT_SLIDE_OUT_START_FRACTION) {
            driftRatio * (p / COMMIT_SLIDE_OUT_START_FRACTION)
        } else {
            val u = (p - COMMIT_SLIDE_OUT_START_FRACTION) / (1f - COMMIT_SLIDE_OUT_START_FRACTION)
            driftRatio + (1f - driftRatio) * (u * u)
        }
    }

    fun outgoingCommitExitOffsetFraction(swipeEdge: Int): Float =
        outgoingDirection(swipeEdge) * COMMIT_EXIT_OFFSET_FRACTION

    /**
     * Direction of the LEAVING (outgoing) page offset:
     * - EDGE_LEFT (0, swipe right from left edge): +1 (moves right).
     * - EDGE_RIGHT (1, swipe left from right edge): -1 (moves left).
     * - EDGE_NONE (2): defaults to left-edge (+1).
     */
    fun outgoingDirection(@NavigationEvent.SwipeEdge swipeEdge: Int): Int =
        if (swipeEdge == NavigationEvent.EDGE_RIGHT) -1 else 1

    /**
     * Horizontal pivot of the leaving page's scale: symmetric centered contraction (`0.5f`) so both
     * left and right margins pull in equally rather than pulling only from one edge.
     */
    fun transformOriginX(@NavigationEvent.SwipeEdge swipeEdge: Int): Float = 0.5f

    fun outgoingTransformOriginX(): Float = 0.5f

    fun incomingInitialOffsetFraction(swipeEdge: Int): Float =
        -outgoingDirection(swipeEdge) * 0.05f

    fun outgoingTargetOffsetFraction(swipeEdge: Int): Float =
        outgoingDirection(swipeEdge) * OUTGOING_DRIFT_FRACTION

    fun lerp(start: Float, end: Float, progress: Float): Float =
        start + (end - start) * progress.coerceIn(0f, 1f)

    fun outgoingScale(progress: Float): Float =
        lerp(RESTING_SCALE, OUTGOING_TARGET_SCALE, progress)

    fun outgoingOffsetFraction(progress: Float, swipeEdge: Int): Float =
        lerp(RESTING_OFFSET, outgoingTargetOffsetFraction(swipeEdge), progress)

    fun incomingScale(progress: Float): Float =
        lerp(INCOMING_INITIAL_SCALE, RESTING_SCALE, progress)

    fun cornerRadiusDp(progress: Float, maxCornerDp: Float = CARD_MAX_CORNER_DP): Float =
        lerp(0f, maxCornerDp, progress)

    fun scrimAlpha(progress: Float, maxAlpha: Float = SCRIM_MAX_ALPHA): Float =
        lerp(maxAlpha, 0f, progress)

    const val RESTING_SCALE = 1f
    const val RESTING_ALPHA = 1f
    const val RESTING_OFFSET = 0f
}
