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
    fun navigationEventConstantsMatchPlatformDefinition() {
        assertEquals(0, NavigationEvent.EDGE_LEFT)
        assertEquals(1, NavigationEvent.EDGE_RIGHT)
    }

    @Test
    fun predictiveDirectionMapsSwipeEdgesCorrectly() {
        // EDGE_LEFT (0): finger pulls right from left bezel -> leaving page moves right (+), pivot right (1f).
        assertEquals(1, PredictiveBackGeometry.outgoingDirection(NavigationEvent.EDGE_LEFT))
        assertEquals(-0.06f, PredictiveBackGeometry.incomingInitialOffsetFraction(NavigationEvent.EDGE_LEFT))
        assertEquals(0.22f, PredictiveBackGeometry.outgoingTargetOffsetFraction(NavigationEvent.EDGE_LEFT))
        assertEquals(1f, PredictiveBackGeometry.transformOriginX(NavigationEvent.EDGE_LEFT))

        // EDGE_RIGHT (1): finger pulls left from right bezel -> leaving page moves left (-), pivot left (0f).
        assertEquals(-1, PredictiveBackGeometry.outgoingDirection(NavigationEvent.EDGE_RIGHT))
        assertEquals(0.06f, PredictiveBackGeometry.incomingInitialOffsetFraction(NavigationEvent.EDGE_RIGHT))
        assertEquals(-0.22f, PredictiveBackGeometry.outgoingTargetOffsetFraction(NavigationEvent.EDGE_RIGHT))
        assertEquals(0f, PredictiveBackGeometry.transformOriginX(NavigationEvent.EDGE_RIGHT))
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
            -PredictiveBackGeometry.outgoingDirection(NavigationEvent.EDGE_LEFT) * 0.06f,
            PredictiveBackGeometry.incomingInitialOffsetFraction(NavigationEvent.EDGE_LEFT),
        )
        assertEquals(
            -PredictiveBackGeometry.outgoingDirection(NavigationEvent.EDGE_RIGHT) * 0.06f,
            PredictiveBackGeometry.incomingInitialOffsetFraction(NavigationEvent.EDGE_RIGHT),
        )

        val predSearchLeft = NavTransitions.predictiveSearchPopContentTransform(NavigationEvent.EDGE_LEFT)
        val predSearchRight = NavTransitions.predictiveSearchPopContentTransform(NavigationEvent.EDGE_RIGHT)
        assertEquals(-1f, predSearchLeft.targetContentZIndex)
        assertEquals(-1f, predSearchRight.targetContentZIndex)
        assertNull(predSearchLeft.sizeTransform)
        assertNull(predSearchRight.sizeTransform)
    }
}
