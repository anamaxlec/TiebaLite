package com.huanchengfly.tieba.post.ui.splash

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class M3ESplashGateTest {

    @Before
    fun setUp() = M3ESplashGate.resetForTest()

    @After
    fun tearDown() = M3ESplashGate.resetForTest()

    @Test
    fun firstColdStartClaimPlaysSplash() {
        assertTrue(M3ESplashGate.claim(reduceMotion = false, reduceEffect = false, traceEnabled = false))
    }

    @Test
    fun splashNeverReplaysWithinTheSameProcess() {
        assertTrue(M3ESplashGate.claim(reduceMotion = false, reduceEffect = false, traceEnabled = false))
        // Activity recreation (rotation / theme switch / returning from background) re-claims.
        assertFalse(M3ESplashGate.claim(reduceMotion = false, reduceEffect = false, traceEnabled = false))
        assertFalse(M3ESplashGate.claim(reduceMotion = false, reduceEffect = false, traceEnabled = false))
    }

    @Test
    fun reduceMotionSkipsSplashAndConsumesTheProcessClaim() {
        assertFalse(M3ESplashGate.claim(reduceMotion = true, reduceEffect = false, traceEnabled = false))
        // Even if the preference is flipped later in the same process, never replay.
        assertFalse(M3ESplashGate.claim(reduceMotion = false, reduceEffect = false, traceEnabled = false))
    }

    @Test
    fun macrobenchmarkReduceEffectSkipsSplash() {
        assertFalse(M3ESplashGate.claim(reduceMotion = false, reduceEffect = true, traceEnabled = false))
        assertFalse(M3ESplashGate.claim(reduceMotion = false, reduceEffect = false, traceEnabled = false))
    }

    @Test
    fun traceBuildsSkipSplash() {
        assertFalse(M3ESplashGate.claim(reduceMotion = false, reduceEffect = false, traceEnabled = true))
        assertFalse(M3ESplashGate.claim(reduceMotion = false, reduceEffect = false, traceEnabled = false))
    }

    @Test
    fun splashTimingBudgetStaysWithinTargetWindow() {
        assertEquals(680L, M3ESplashTiming.TotalMs)
        assertTrue(M3ESplashTiming.TotalMs in 650L..720L)
        assertTrue(M3ESplashTiming.EnterHoldMs > 0L)
        assertTrue(M3ESplashTiming.ExitMs > 0L)
        assertTrue(M3ESplashTiming.ContentScaleFrom in 0.95f..0.99f)
    }

    @Test
    fun stagedProgressMapsSubIntervalAndKeepsSpringOvershoot() {
        assertEquals(0f, stagedProgress(0.2f, 0.2f, 0.6f), 0.0001f)
        assertEquals(0.5f, stagedProgress(0.4f, 0.2f, 0.6f), 0.0001f)
        assertEquals(1f, stagedProgress(0.6f, 0.2f, 0.6f), 0.0001f)
        // Below the start is negative (callers clamp where a hard 0..1 is needed).
        assertEquals(-0.5f, stagedProgress(0f, 0.2f, 0.6f), 0.0001f)
        // Spring overshoot above 1 is preserved so elements can pop elastically.
        assertTrue(stagedProgress(1.08f, 0.2f, 0.6f) > 1f)
        // Degenerate interval behaves like a step.
        assertEquals(1f, stagedProgress(0.5f, 0.5f, 0.5f), 0f)
        assertEquals(0f, stagedProgress(0.4f, 0.5f, 0.5f), 0f)
    }
}
