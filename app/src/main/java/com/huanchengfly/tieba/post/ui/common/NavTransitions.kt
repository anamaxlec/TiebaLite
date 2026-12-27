package com.huanchengfly.tieba.post.ui.common

import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.FiniteAnimationSpec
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
import androidx.compose.material3.MotionScheme
import androidx.compose.runtime.Immutable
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
 *   and fading cleanly to `0f`, and the underlying previous page returns below it.
 *
 * All specs settle at exact resting values (`offset = 0`, `scale = 1f`, `alpha = 1f` for incoming;
 * `alpha = 0f` at end for outgoing) with `sizeTransform = null`, leaving zero residue after finish/cancel.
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

        private val predictiveOffsetSpec: FiniteAnimationSpec<IntOffset>
            get() = spring(
                dampingRatio = Spring.DampingRatioNoBouncy,
                stiffness = Spring.StiffnessMedium,
                visibilityThreshold = IntOffset.VisibilityThreshold,
            )

        private val predictiveEffectsSpec: FiniteAnimationSpec<Float>
            get() = spring(
                dampingRatio = Spring.DampingRatioNoBouncy,
                stiffness = Spring.StiffnessMediumLow,
            )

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
                // Pop: underlying previous page returns from the left (-8% -> 0) with fade-in below.
                popEnterTransition = slideInHorizontally(
                    animationSpec = spatialSpec,
                    initialOffsetX = { -it * 8 / 100 },
                ) + fadeIn(animationSpec = effectsSpec, initialAlpha = 0f),
                // Pop outgoing: leaving page slides right (0 -> +22%) and fades completely to 0f on top.
                popExitTransition = slideOutHorizontally(
                    animationSpec = spatialSpec,
                    targetOffsetX = { it * 22 / 100 },
                ) + fadeOut(animationSpec = effectsSpec, targetAlpha = 0f),
                targetContentZIndex = 1f,
                popTargetContentZIndex = -1f,
            )
        }

        /**
         * Predictive back transition driven by [swipeEdge]:
         * - EDGE_LEFT (0, finger pulls right from left edge): leaving page moves right (+offsetX),
         *   scales toward TransformOrigin(1f, 0.5f), fading cleanly; previous page returns from -6% -> 0.
         * - EDGE_RIGHT (1, finger pulls left from right edge): leaving page moves left (-offsetX),
         *   scales toward TransformOrigin(0f, 0.5f), fading cleanly; previous page returns from +6% -> 0.
         */
        fun predictivePopContentTransform(
            @NavigationEvent.SwipeEdge swipeEdge: Int,
        ): ContentTransform {
            val offsetDirection = PredictiveBackGeometry.outgoingDirection(swipeEdge)
            val transformOrigin = TransformOrigin(
                PredictiveBackGeometry.transformOriginX(swipeEdge),
                0.5f,
            )
            return ContentTransform(
                targetContentEnter = slideInHorizontally(
                    animationSpec = predictiveOffsetSpec,
                    initialOffsetX = { offsetDirection * it * 6 / 100 },
                ) + fadeIn(animationSpec = predictiveEffectsSpec, initialAlpha = 0.7f),
                initialContentExit = scaleOut(
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioNoBouncy,
                        stiffness = Spring.StiffnessMediumLow,
                    ),
                    targetScale = 0.90f,
                    transformOrigin = transformOrigin,
                ) + slideOutHorizontally(
                    animationSpec = predictiveOffsetSpec,
                    targetOffsetX = { offsetDirection * it * 22 / 100 },
                ) + fadeOut(animationSpec = predictiveEffectsSpec, targetAlpha = 0f),
                targetContentZIndex = -1f,
                sizeTransform = null,
            )
        }

        /**
         * Search bloom expansion from the bottom-right search FAB anchor (`TransformOrigin(0.88f, 0.96f)`).
         */
        fun searchEnterContentTransform(): ContentTransform {
            val spatial = MotionScheme.expressive().defaultSpatialSpec<androidx.compose.ui.unit.IntOffset>()
            val floatSpec = MotionScheme.expressive().defaultSpatialSpec<Float>()
            val effects = MotionScheme.expressive().defaultEffectsSpec<Float>()
            return ContentTransform(
                targetContentEnter = scaleIn(
                    animationSpec = floatSpec,
                    initialScale = 0.92f,
                    transformOrigin = TransformOrigin(0.88f, 0.96f),
                ) + slideInHorizontally(animationSpec = spatial, initialOffsetX = { it / 20 }) +
                    fadeIn(animationSpec = effects, initialAlpha = 0f),
                initialContentExit = slideOutHorizontally(
                    animationSpec = spatial,
                    targetOffsetX = { -it * 8 / 100 },
                ) + fadeOut(animationSpec = effects, targetAlpha = 0.0f),
                targetContentZIndex = 1f,
                sizeTransform = null,
            )
        }

        /**
         * Search collapse back toward the bottom-right FAB anchor, fading cleanly to `0f`.
         */
        fun searchPopContentTransform(): ContentTransform {
            val floatSpec = MotionScheme.expressive().defaultSpatialSpec<Float>()
            val effects = MotionScheme.expressive().defaultEffectsSpec<Float>()
            return ContentTransform(
                targetContentEnter = fadeIn(animationSpec = effects, initialAlpha = 0f) +
                    scaleIn(animationSpec = floatSpec, initialScale = 0.96f),
                initialContentExit = scaleOut(
                    animationSpec = floatSpec,
                    targetScale = 0.92f,
                    transformOrigin = TransformOrigin(0.88f, 0.96f),
                ) + fadeOut(animationSpec = effects, targetAlpha = 0f),
                targetContentZIndex = -1f,
                sizeTransform = null,
            )
        }

        fun predictiveSearchPopContentTransform(
            @NavigationEvent.SwipeEdge swipeEdge: Int,
        ): ContentTransform {
            val offsetDirection = PredictiveBackGeometry.outgoingDirection(swipeEdge)
            val transformOrigin = TransformOrigin(
                PredictiveBackGeometry.transformOriginX(swipeEdge),
                0.5f,
            )
            val floatSpec = spring<Float>(
                dampingRatio = Spring.DampingRatioNoBouncy,
                stiffness = Spring.StiffnessMediumLow,
            )
            val offsetSpec = spring<IntOffset>(
                dampingRatio = Spring.DampingRatioNoBouncy,
                stiffness = Spring.StiffnessMedium,
                visibilityThreshold = IntOffset.VisibilityThreshold,
            )
            return ContentTransform(
                targetContentEnter = slideInHorizontally(
                    animationSpec = offsetSpec,
                    initialOffsetX = { offsetDirection * it * 6 / 100 },
                ) + fadeIn(animationSpec = predictiveEffectsSpec, initialAlpha = 0.5f),
                initialContentExit = scaleOut(
                    animationSpec = floatSpec,
                    targetScale = 0.90f,
                    transformOrigin = transformOrigin,
                ) + slideOutHorizontally(
                    animationSpec = offsetSpec,
                    targetOffsetX = { offsetDirection * it * 22 / 100 },
                ) + fadeOut(animationSpec = predictiveEffectsSpec, targetAlpha = 0f),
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
 * Pure horizontal predictive back preview offset factor (`-0.06..0` for incoming, `0..0.22` for outgoing)
 * exposed for unit tests verifying left/right edge direction mapping and resting convergence.
 */
object PredictiveBackGeometry {
    /**
     * Direction of the LEAVING (outgoing) page offset:
     * - EDGE_LEFT (0, swipe right from left edge): +1 (moves right).
     * - EDGE_RIGHT (1, swipe left from right edge): -1 (moves left).
     * - EDGE_NONE (2): defaults to left-edge (+1).
     */
    fun outgoingDirection(@NavigationEvent.SwipeEdge swipeEdge: Int): Int =
        if (swipeEdge == NavigationEvent.EDGE_RIGHT) -1 else 1

    /**
     * Horizontal pivot of the leaving page's scale-to-edge contraction:
     * EDGE_LEFT -> 1f (right side contracts/left side pulls away from left bezel), EDGE_RIGHT -> 0f.
     */
    fun transformOriginX(@NavigationEvent.SwipeEdge swipeEdge: Int): Float =
        if (swipeEdge == NavigationEvent.EDGE_RIGHT) 0f else 1f

    fun incomingInitialOffsetFraction(swipeEdge: Int): Float =
        -outgoingDirection(swipeEdge) * 0.06f

    fun outgoingTargetOffsetFraction(swipeEdge: Int): Float =
        outgoingDirection(swipeEdge) * 0.22f

    const val RESTING_SCALE = 1f
    const val RESTING_ALPHA = 1f
    const val RESTING_OFFSET = 0f
}
