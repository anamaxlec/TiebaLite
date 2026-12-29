package com.huanchengfly.tieba.post.ui.common

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.navigation3.ui.LocalNavAnimatedContentScope
import androidx.navigationevent.NavigationEventTransitionState
import androidx.navigationevent.compose.LocalNavigationEventDispatcherOwner
import kotlinx.coroutines.flow.first

/**
 * Entry metadata key (Map key in NavEntry metadata) to opt a destination out of predictive-back rounded
 * card clipping (Search keeps its native bottom-capsule morph uncropped).
 */
const val PREDICTIVE_CARD_CLIP_DISABLED_METADATA_KEY: String =
    "com.huanchengfly.tieba.post.ui.common.PREDICTIVE_CARD_CLIP_DISABLED"

/**
 * Pure helper deriving fractional predictive-back progress (`0f..1f`) from the root navigation
 * `Transition`'s snapshot-backed `playTimeNanos` / `totalDurationNanos`.
 *
 * In Compose animation 1.13.1 + Navigation 3 1.2.2, `SeekableTransitionState.seekTo(fraction, target)`
 * calls `seekToFraction()` -> `Transition.seekAnimations(round(fraction * totalDurationNanos))` which stores
 * `playTimeNanos` in a snapshot `MutableLongState`. Both during finger drag and during release commit/cancel
 * (`NavDisplay` animates `fraction` and keeps calling `seekTo`/`seekToFraction`), this ratio equals the live
 * gesture fraction: rising `0 -> fingerFraction` while dragging, returning `fingerFraction -> 0` on cancel
 * bounce-back, and `fingerFraction -> 1` on commit. `Transition.isSeeking` is intentionally not used because
 * `SeekableTransitionState` never sets it (it drives `seekAnimations` directly).
 */
fun predictiveSeekProgress(
    playTimeNanos: Long,
    totalDurationNanos: Long,
): Float {
    if (totalDurationNanos <= 0L) return 0f
    return (playTimeNanos.toFloat() / totalDurationNanos.toFloat()).coerceIn(0f, 1f)
}

@Stable
class PredictiveBackVisualState internal constructor() {
    /** Non-null while a predictive back gesture (or its release settle) is active. */
    var activeEdge by mutableStateOf<Int?>(null)
    /** True while the user's finger is still down on the edge-drag gesture (`InProgress`). */
    var fingerDown by mutableStateOf(false)
}

val LocalPredictiveBackVisualState = staticCompositionLocalOf<PredictiveBackVisualState?> { null }

/**
 * Root-level tracker for predictive back lifecycle. Collects `NavigationEventDispatcher.transitionState`:
 * - `InProgress` -> sets `activeEdge = latestEvent.swipeEdge` and `fingerDown = true`.
 * - `Idle` -> sets `fingerDown = false`; `activeEdge` is cleared by the scene once the release settle
 *   animation finishes (`!parent.isRunning`), keeping rounded corners throughout bounce-back and commit.
 */
@Composable
fun rememberPredictiveBackVisualState(): PredictiveBackVisualState {
    val state = remember { PredictiveBackVisualState() }
    val owner = LocalNavigationEventDispatcherOwner.current
    val dispatcher = owner?.navigationEventDispatcher
    LaunchedEffect(dispatcher) {
        if (dispatcher == null) return@LaunchedEffect
        dispatcher.transitionState.collect { transitionState ->
            when (transitionState) {
                is NavigationEventTransitionState.InProgress -> {
                    state.activeEdge = transitionState.latestEvent.swipeEdge
                    state.fingerDown = true
                }
                is NavigationEventTransitionState.Idle -> {
                    state.fingerDown = false
                }
            }
        }
    }
    return state
}

/**
 * Rounded-corner floating card clip + soft elevation shadow for a scene during predictive back.
 * Scale and horizontal drift are driven by the linear `ContentTransform` spec so spatial motion is single-sourced;
 * this modifier adds the corner clipping and RenderNode shadow that `EnterTransition`/`ExitTransition` lack.
 *
 * At resting state (`activeEdge == null` or `progress <= 0.001f`) it is a complete no-op (`clip = false`,
 * `shadowElevation = 0`), guaranteeing pixel-identical resting pages, Hero flights, and back animations.
 */
@Composable
fun Modifier.predictiveBackCardModifier(
    predictiveState: PredictiveBackVisualState?,
    optOut: Boolean,
): Modifier {
    if (predictiveState == null || optOut) return this
    val scopeTransition = LocalNavAnimatedContentScope.current.transition
    val parent = scopeTransition.parentTransition ?: scopeTransition
    val density = LocalDensity.current
    val activeEdge = predictiveState.activeEdge

    LaunchedEffect(activeEdge, parent) {
        if (activeEdge != null) {
            // Wait until finger is up, give NavDisplay's release coroutine time to start its seek animation,
            // then wait until that animation settles so corners never pop abruptly mid-release.
            snapshotFlow { predictiveState.fingerDown }.first { !it }
            kotlinx.coroutines.delay(80)
            snapshotFlow { parent.isRunning }.first { !it }
            if (predictiveState.activeEdge == activeEdge) {
                predictiveState.activeEdge = null
            }
        }
    }

    val progressProvider = remember(parent, predictiveState) {
        {
            if (predictiveState.activeEdge == null) {
                0f
            } else {
                predictiveSeekProgress(parent.playTimeNanos, parent.totalDurationNanos)
            }
        }
    }

    return this.graphicsLayer {
        val progress = progressProvider()
        if (progress <= 0.001f) {
            clip = false
            shadowElevation = 0f
        } else {
            shape = RoundedCornerShape(PredictiveBackGeometry.cornerRadiusDp(progress).dp)
            clip = true
            shadowElevation = with(density) { (14f * progress).dp.toPx() }
        }
    }
}
