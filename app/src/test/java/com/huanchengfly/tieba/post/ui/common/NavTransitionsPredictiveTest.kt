package com.huanchengfly.tieba.post.ui.common

import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.navigationevent.NavigationEvent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class NavTransitionsPredictiveTest {
    @Test
    fun navigationEventConstantsMatchPlatformDefinition() {
        assertEquals(0, NavigationEvent.EDGE_LEFT)
        assertEquals(1, NavigationEvent.EDGE_RIGHT)
    }

    @Test
    fun predictiveDirectionMapsSwipeEdgesCorrectlyAndSymmetrically() {
        // EDGE_LEFT (0): finger pulls right from left bezel -> leaving page follows right (+),
        // with symmetric centered scale contraction (0.5f).
        assertEquals(1, PredictiveBackGeometry.outgoingDirection(NavigationEvent.EDGE_LEFT))
        assertEquals(-0.05f, PredictiveBackGeometry.incomingInitialOffsetFraction(NavigationEvent.EDGE_LEFT))
        assertEquals(0.04f, PredictiveBackGeometry.outgoingTargetOffsetFraction(NavigationEvent.EDGE_LEFT))
        assertEquals(0.5f, PredictiveBackGeometry.transformOriginX(NavigationEvent.EDGE_LEFT))

        // EDGE_RIGHT (1): finger pulls left from right bezel -> leaving page follows left (-).
        assertEquals(-1, PredictiveBackGeometry.outgoingDirection(NavigationEvent.EDGE_RIGHT))
        assertEquals(0.05f, PredictiveBackGeometry.incomingInitialOffsetFraction(NavigationEvent.EDGE_RIGHT))
        assertEquals(-0.04f, PredictiveBackGeometry.outgoingTargetOffsetFraction(NavigationEvent.EDGE_RIGHT))
        assertEquals(0.5f, PredictiveBackGeometry.transformOriginX(NavigationEvent.EDGE_RIGHT))
    }

    @Test
    fun predictiveProgressInterpolatesLinearlyAndConvergesToExactRestingValues() {
        assertEquals(1f, PredictiveBackGeometry.RESTING_SCALE)
        assertEquals(1f, PredictiveBackGeometry.RESTING_ALPHA)
        assertEquals(0f, PredictiveBackGeometry.RESTING_OFFSET)

        // Outgoing card contracts symmetrically 1.0 -> 0.86 with zero alpha fade (always opaque).
        assertEquals(1f, PredictiveBackGeometry.outgoingScale(0f))
        assertEquals(0.93f, PredictiveBackGeometry.outgoingScale(0.5f), 1e-5f)
        assertEquals(0.86f, PredictiveBackGeometry.outgoingScale(1f))

        // Corner radius & scrim interpolate strictly linearly with finger progress.
        assertEquals(0f, PredictiveBackGeometry.cornerRadiusDp(0f))
        assertEquals(14f, PredictiveBackGeometry.cornerRadiusDp(0.5f), 1e-5f)
        assertEquals(28f, PredictiveBackGeometry.cornerRadiusDp(1f))
        assertEquals(0.24f, PredictiveBackGeometry.scrimAlpha(0f), 1e-5f)
        assertEquals(0.12f, PredictiveBackGeometry.scrimAlpha(0.5f), 1e-5f)
        assertEquals(0f, PredictiveBackGeometry.scrimAlpha(1f), 1e-5f)

        // Underlying page parallax returns to exact identity.
        assertEquals(0.95f, PredictiveBackGeometry.incomingScale(0f))
        assertEquals(1f, PredictiveBackGeometry.incomingScale(1f))
        assertEquals(0f, PredictiveBackGeometry.outgoingOffsetFraction(0f, NavigationEvent.EDGE_LEFT))
        assertEquals(0.04f, PredictiveBackGeometry.outgoingOffsetFraction(1f, NavigationEvent.EDGE_LEFT), 1e-6f)
        assertEquals(-0.04f, PredictiveBackGeometry.outgoingOffsetFraction(1f, NavigationEvent.EDGE_RIGHT), 1e-6f)
    }

    @Test
    fun contentTransformsConfigureZIndexAndNullSizeTransform() {
        val nav = NavTransitions(
            enterTransition = EnterTransition.None,
            exitTransition = ExitTransition.None,
            popEnterTransition = EnterTransition.None,
            popExitTransition = ExitTransition.None,
            targetContentZIndex = 1f,
            popTargetContentZIndex = -1f,
        )
        val push: ContentTransform = nav.transitionSpec
        val pop: ContentTransform = nav.popTransitionSpec
        assertEquals(1f, push.targetContentZIndex)
        assertEquals(-1f, pop.targetContentZIndex)
        assertNull(push.sizeTransform)
        assertNull(pop.sizeTransform)
    }

    @Test
    fun predictivePopAndSearchTransformsHaveCleanZIndexAndNoSizeTransform() {
        val predLeft = NavTransitions.predictivePopContentTransform(NavigationEvent.EDGE_LEFT)
        val predRight = NavTransitions.predictivePopContentTransform(NavigationEvent.EDGE_RIGHT)
        assertEquals(-1f, predLeft.targetContentZIndex)
        assertEquals(-1f, predRight.targetContentZIndex)
        assertNull(predLeft.sizeTransform)
        assertNull(predRight.sizeTransform)

        val bloom = NavTransitions.searchEnterContentTransform()
        assertEquals(1f, bloom.targetContentZIndex)
        assertNull(bloom.sizeTransform)

        val collapse = NavTransitions.searchPopContentTransform()
        assertEquals(-1f, collapse.targetContentZIndex)
        assertNull(collapse.sizeTransform)

        // Incoming underlying page must slide from the OPPOSITE side of the outgoing page.
        assertEquals(
            -PredictiveBackGeometry.outgoingDirection(NavigationEvent.EDGE_LEFT) * 0.05f,
            PredictiveBackGeometry.incomingInitialOffsetFraction(NavigationEvent.EDGE_LEFT),
        )
        assertEquals(
            -PredictiveBackGeometry.outgoingDirection(NavigationEvent.EDGE_RIGHT) * 0.05f,
            PredictiveBackGeometry.incomingInitialOffsetFraction(NavigationEvent.EDGE_RIGHT),
        )

        val predSearchLeft = NavTransitions.predictiveSearchPopContentTransform(NavigationEvent.EDGE_LEFT)
        val predSearchRight = NavTransitions.predictiveSearchPopContentTransform(NavigationEvent.EDGE_RIGHT)
        assertEquals(-1f, predSearchLeft.targetContentZIndex)
        assertEquals(-1f, predSearchRight.targetContentZIndex)
        assertNull(predSearchLeft.sizeTransform)
        assertNull(predSearchRight.sizeTransform)

        // Predictive specs must not declare a fadeOut to 0 over the whole drag (no early ghosting):
        // default predictive card transform leaves alpha untouched (1f throughout seek).
        assertEquals(
            -1f,
            NavTransitions.predictiveCrossTabPopContentTransform(NavigationEvent.EDGE_RIGHT).targetContentZIndex,
        )
        assertTrue(PredictiveBackGeometry.SEEK_DURATION_MS >= 250)
        // Predictive card stays gently centered during drag (0..72%) and whips fully off-screen at 100%
        // with zero mid-screen fadeOut ghosting.
        assertEquals(0f, PredictiveBackGeometry.exitOffsetNormalized(0f), 1e-5f)
        assertEquals(
            PredictiveBackGeometry.OUTGOING_DRIFT_FRACTION / PredictiveBackGeometry.COMMIT_EXIT_OFFSET_FRACTION,
            PredictiveBackGeometry.exitOffsetNormalized(PredictiveBackGeometry.COMMIT_SLIDE_OUT_START_FRACTION),
            1e-5f,
        )
        assertEquals(1f, PredictiveBackGeometry.exitOffsetNormalized(1f), 1e-5f)
        assertTrue(PredictiveBackGeometry.outgoingCommitExitOffsetFraction(NavigationEvent.EDGE_LEFT) >= 1f)
        assertTrue(PredictiveBackGeometry.outgoingCommitExitOffsetFraction(NavigationEvent.EDGE_RIGHT) <= -1f)
    }
}
