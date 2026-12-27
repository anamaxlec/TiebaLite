package com.huanchengfly.tieba.post.ui.common

import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.navigationevent.NavigationEvent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class NavTransitionsPredictiveTest {
    @Test
    fun predictiveDirectionMapsSwipeEdgesCorrectly() {
        assertEquals(1, PredictiveBackGeometry.directionForSwipeEdge(NavigationEvent.EDGE_LEFT))
        assertEquals(-1, PredictiveBackGeometry.directionForSwipeEdge(NavigationEvent.EDGE_RIGHT))

        // Left edge swipe: incoming from left (-6% -> 0), outgoing leaves right (0 -> +22%)
        assertEquals(-0.06f, PredictiveBackGeometry.incomingInitialOffsetFraction(NavigationEvent.EDGE_LEFT))
        assertEquals(0.22f, PredictiveBackGeometry.outgoingTargetOffsetFraction(NavigationEvent.EDGE_LEFT))

        // Right edge swipe: incoming from right (+6% -> 0), outgoing leaves left (0 -> -22%)
        assertEquals(0.06f, PredictiveBackGeometry.incomingInitialOffsetFraction(NavigationEvent.EDGE_RIGHT))
        assertEquals(-0.22f, PredictiveBackGeometry.outgoingTargetOffsetFraction(NavigationEvent.EDGE_RIGHT))
    }

    @Test
    fun restingValuesConvergeToExactIdentity() {
        assertEquals(1f, PredictiveBackGeometry.RESTING_SCALE)
        assertEquals(1f, PredictiveBackGeometry.RESTING_ALPHA)
        assertEquals(0f, PredictiveBackGeometry.RESTING_OFFSET)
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
    fun searchBloomAndPredictiveTransformsHaveCleanZIndexAndNoSizeTransform() {
        val bloom = NavTransitions.searchEnterContentTransform()
        assertEquals(1f, bloom.targetContentZIndex)
        assertNull(bloom.sizeTransform)

        val collapse = NavTransitions.searchPopContentTransform()
        assertEquals(-1f, collapse.targetContentZIndex)
        assertNull(collapse.sizeTransform)

        val predLeft = NavTransitions.predictiveSearchPopContentTransform(NavigationEvent.EDGE_LEFT)
        val predRight = NavTransitions.predictiveSearchPopContentTransform(NavigationEvent.EDGE_RIGHT)
        assertEquals(-1f, predLeft.targetContentZIndex)
        assertEquals(-1f, predRight.targetContentZIndex)
        assertNull(predLeft.sizeTransform)
        assertNull(predRight.sizeTransform)
    }
}
