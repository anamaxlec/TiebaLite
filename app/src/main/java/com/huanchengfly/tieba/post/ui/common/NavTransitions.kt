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
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.material3.MotionScheme
import androidx.compose.runtime.Immutable
import androidx.compose.ui.unit.IntOffset
import com.huanchengfly.tieba.post.core.common.ktx.unsafeLazy

/**
 * Pure Material 3 Expressive spatial transitions (Shared Axis Z forward push / reverse retreat with
 * soft fade-through), driven by [MotionScheme.expressive] physics specs and free of scale/zoom or
 * shared-element bounds resizing. `sizeTransform = null` keeps full-screen surfaces from clipping
 * or measuring intermediate bounds during a route change.
 */
@Immutable
class NavTransitions(
    val enterTransition: EnterTransition,
    val exitTransition: ExitTransition,
    val popEnterTransition: EnterTransition = enterTransition,
    val popExitTransition: ExitTransition = exitTransition,
) {

    val transitionSpec: ContentTransform
        get() = ContentTransform(
            targetContentEnter = enterTransition,
            initialContentExit = exitTransition,
            sizeTransform = null,
        )

    val popTransitionSpec: ContentTransform
        get() = ContentTransform(
            targetContentEnter = popEnterTransition,
            initialContentExit = popExitTransition,
            sizeTransform = null,
        )

    companion object {
        private val spatialSpec: FiniteAnimationSpec<IntOffset>
            get() = MotionScheme.expressive().defaultSpatialSpec()

        private val effectsSpec: FiniteAnimationSpec<Float>
            get() = MotionScheme.expressive().defaultEffectsSpec()

        @Suppress("UNCHECKED_CAST")
        fun <T> defaultAnimationSpec(): FiniteAnimationSpec<T> {
            return MotionScheme.expressive().defaultSpatialSpec<T>()
        }

        val DefaultTransitions: NavTransitions by unsafeLazy {
            NavTransitions(
                // Forward (enter a Thread / Forum / SubPosts): subtle rise + clean fade in.
                enterTransition = slideInVertically(
                    animationSpec = spatialSpec,
                    initialOffsetY = { it / 14 },
                ) + fadeIn(animationSpec = effectsSpec, initialAlpha = 0.25f),
                // Outgoing screen settles slightly upward and holds opacity behind the opaque incoming sheet.
                exitTransition = slideOutVertically(
                    animationSpec = spatialSpec,
                    targetOffsetY = { -it / 28 },
                ) + fadeOut(animationSpec = effectsSpec, targetAlpha = 0.88f),
                // Predictive / back pop: incoming previous screen settles down from its raised position.
                popEnterTransition = slideInVertically(
                    animationSpec = spatialSpec,
                    initialOffsetY = { -it / 28 },
                ) + fadeIn(animationSpec = effectsSpec, initialAlpha = 0.88f),
                popExitTransition = slideOutVertically(
                    animationSpec = spatialSpec,
                    targetOffsetY = { it / 14 },
                ) + fadeOut(animationSpec = effectsSpec, targetAlpha = 0.15f),
            )
        }

        /**
         * Predictive back transition matching [DefaultTransitions] geometry so the in-progress drag
         * preview and release animation are geometrically continuous (no jump or scale distortion).
         */
        fun predictivePopContentTransform(): ContentTransform {
            val predictiveSpec = spring<IntOffset>(
                dampingRatio = Spring.DampingRatioNoBouncy,
                stiffness = Spring.StiffnessMedium,
                visibilityThreshold = IntOffset.VisibilityThreshold,
            )
            return ContentTransform(
                targetContentEnter = slideInVertically(
                    animationSpec = predictiveSpec,
                    initialOffsetY = { -it / 28 },
                ) + fadeIn(animationSpec = tween(220), initialAlpha = 0.88f),
                initialContentExit = slideOutVertically(
                    animationSpec = predictiveSpec,
                    targetOffsetY = { it / 14 },
                ) + fadeOut(animationSpec = tween(220), targetAlpha = 0.2f),
                sizeTransform = null,
            )
        }

        /**
         * Lightweight crossfade + tiny horizontal shared-axis-X for adjacent top-level tabs when needed.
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
                ) + fadeOut(animationSpec = effectsSpec, targetAlpha = 0.85f),
                popEnterTransition = slideInHorizontally(
                    animationSpec = spatialSpec,
                    initialOffsetX = { -it / 24 },
                ) + fadeIn(animationSpec = effectsSpec),
                popExitTransition = slideOutHorizontally(
                    animationSpec = spatialSpec,
                    targetOffsetX = { it / 12 },
                ) + fadeOut(animationSpec = effectsSpec, targetAlpha = 0.2f),
            )
        }
    }
}
