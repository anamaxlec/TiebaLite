package com.huanchengfly.tieba.post.ui.page.main.home

import com.huanchengfly.tieba.post.ui.page.main.home.HomeScrollPersistence.CollapseGuardDecision
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class HomeCollapseGuardLogicTest {

    // ---- decideCollapseGuard ----

    @Test
    fun refreshHeadInsertionDriftDoesNotAutoCollapseWhenSuppressed() {
        // Refresh committed new data at top: LazyStaggeredGrid key-anchors the old head ->
        // scrolledAway=true while the user never scrolled and pills are fully expanded.
        val decision = HomeScrollPersistence.decideCollapseGuard(
            scrolledAway = true,
            isScrolling = false,
            collapseFraction = 0f,
            reduceMotion = false,
            refreshGuardSuppressed = true,
        )
        assertEquals(CollapseGuardDecision.NONE, decision)
    }

    @Test
    fun userScrolledAwayAfterRefreshSettlesStillAutoCollapses() {
        val decision = HomeScrollPersistence.decideCollapseGuard(
            scrolledAway = true,
            isScrolling = false,
            collapseFraction = 0f,
            reduceMotion = false,
            refreshGuardSuppressed = false,
        )
        assertEquals(CollapseGuardDecision.COLLAPSE, decision)
    }

    @Test
    fun noAutoCollapseWhileActivelyScrolling() {
        val decision = HomeScrollPersistence.decideCollapseGuard(
            scrolledAway = true,
            isScrolling = true,
            collapseFraction = 0.3f,
            reduceMotion = false,
            refreshGuardSuppressed = false,
        )
        assertEquals(CollapseGuardDecision.NONE, decision)
    }

    @Test
    fun restingAtTopRevealsDockAndKeepsExpanded() {
        assertEquals(
            CollapseGuardDecision.REVEAL_DOCK,
            HomeScrollPersistence.decideCollapseGuard(
                scrolledAway = false,
                isScrolling = false,
                collapseFraction = 0f,
                reduceMotion = false,
                refreshGuardSuppressed = false,
            ),
        )
        assertEquals(
            CollapseGuardDecision.REVEAL_DOCK,
            HomeScrollPersistence.decideCollapseGuard(
                scrolledAway = false,
                isScrolling = false,
                collapseFraction = 0f,
                reduceMotion = false,
                refreshGuardSuppressed = true,
            ),
        )
    }

    @Test
    fun reduceMotionSnapsWithoutAnimationButNotDuringRefreshSuppression() {
        // Caller runs COLLAPSE immediately (no spring) when reduceMotion is true.
        assertEquals(
            CollapseGuardDecision.COLLAPSE,
            HomeScrollPersistence.decideCollapseGuard(
                scrolledAway = true,
                isScrolling = false,
                collapseFraction = 0.4f,
                reduceMotion = true,
                refreshGuardSuppressed = false,
            ),
        )
        assertEquals(
            CollapseGuardDecision.FORCE_EXPANDED,
            HomeScrollPersistence.decideCollapseGuard(
                scrolledAway = false,
                isScrolling = false,
                collapseFraction = 0.4f,
                reduceMotion = true,
                refreshGuardSuppressed = false,
            ),
        )
        assertEquals(
            CollapseGuardDecision.NONE,
            HomeScrollPersistence.decideCollapseGuard(
                scrolledAway = true,
                isScrolling = false,
                collapseFraction = 0.4f,
                reduceMotion = true,
                refreshGuardSuppressed = true,
            ),
        )
    }

    // ---- resolveFlingCollapseTarget (pull-to-refresh micro-jitter guard) ----

    @Test
    fun tinyJitterUpwardFlingAtTopExpandsInsteadOfCollapsing() {
        // Finger micro-jitter on release after pull-to-refresh: tiny fraction + upward velocity.
        assertEquals(
            0f,
            HomeScrollPersistence.resolveFlingCollapseTarget(
                atListTop = true,
                collapseFraction = 0.05f,
                velocityY = -600f,
            ),
        )
        assertEquals(
            0f,
            HomeScrollPersistence.resolveFlingCollapseTarget(
                atListTop = true,
                collapseFraction = 0.02f,
                velocityY = -150f,
            ),
        )
    }

    @Test
    fun topUpwardFlingCommitBoundary() {
        val below = HomeScrollPersistence.TopFlingCollapseMinFraction - 0.001f
        val at = HomeScrollPersistence.TopFlingCollapseMinFraction
        assertEquals(
            0f,
            HomeScrollPersistence.resolveFlingCollapseTarget(true, below, -800f),
        )
        assertEquals(
            1f,
            HomeScrollPersistence.resolveFlingCollapseTarget(true, at, -800f),
        )
        assertEquals(
            1f,
            HomeScrollPersistence.resolveFlingCollapseTarget(true, 0.6f, -800f),
        )
    }

    @Test
    fun weakVelocityFallsBackToHalfFractionRuleAtTop() {
        assertEquals(0f, HomeScrollPersistence.resolveFlingCollapseTarget(true, 0.3f, -60f))
        assertEquals(0f, HomeScrollPersistence.resolveFlingCollapseTarget(true, 0.3f, 0f))
        assertEquals(1f, HomeScrollPersistence.resolveFlingCollapseTarget(true, 0.7f, 60f))
    }

    @Test
    fun downwardFlingAtTopAlwaysExpands() {
        assertEquals(0f, HomeScrollPersistence.resolveFlingCollapseTarget(true, 0.9f, 400f))
        assertEquals(0f, HomeScrollPersistence.resolveFlingCollapseTarget(true, 0.3f, 400f))
    }

    @Test
    fun awayFromTopFlingTucksRegardlessOfVelocity() {
        assertEquals(1f, HomeScrollPersistence.resolveFlingCollapseTarget(false, 0.2f, 0f))
        assertEquals(1f, HomeScrollPersistence.resolveFlingCollapseTarget(false, 0.2f, -900f))
        assertEquals(1f, HomeScrollPersistence.resolveFlingCollapseTarget(false, 0.2f, 900f))
    }

    @Test
    fun fullyExpandedOrFullyCollapsedNeedsNoFlingSettle() {
        assertNull(HomeScrollPersistence.resolveFlingCollapseTarget(true, 0f, -800f))
        assertNull(HomeScrollPersistence.resolveFlingCollapseTarget(true, 1f, -800f))
        assertNull(HomeScrollPersistence.resolveFlingCollapseTarget(false, 0f, 0f))
        assertNull(HomeScrollPersistence.resolveFlingCollapseTarget(false, 1f, 0f))
    }
}
