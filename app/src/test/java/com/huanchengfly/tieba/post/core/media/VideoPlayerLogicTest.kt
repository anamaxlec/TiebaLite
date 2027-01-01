package com.huanchengfly.tieba.post.core.media

import com.huanchengfly.tieba.post.core.media.state.PipGeometry
import com.huanchengfly.tieba.post.core.media.state.SpeedBoostState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class VideoPlayerLogicTest {

    @Test
    fun speedBoostSavesCurrentSpeedAndRestoresOnRelease() {
        val idle = SpeedBoostState()
        assertFalse(idle.isBoosting)

        val boosting = idle.start(1.25f)
        assertTrue(boosting.isBoosting)
        assertEquals(1.25f, boosting.savedSpeed, 0.0001f)
        assertEquals(2.0f, boosting.boostedSpeed(), 0.0001f)

        // Repeated start while boosting must not overwrite the originally saved speed.
        val again = boosting.start(0.75f)
        assertEquals(boosting, again)
        assertEquals(1.25f, again.restoreSpeed(), 0.0001f)

        val stopped = again.stop()
        assertFalse(stopped.isBoosting)
        assertEquals(1.25f, stopped.restoreSpeed(), 0.0001f)

        // Stopping when not boosting is a no-op.
        assertEquals(stopped, stopped.stop())
    }

    @Test
    fun speedBoostKeepsSpeedWhenAlreadyAtOrAboveTwoX() {
        val atTwo = SpeedBoostState().start(2.0f)
        assertEquals(2.0f, atTwo.boostedSpeed(), 0.0001f)
        assertEquals(2.0f, atTwo.restoreSpeed(), 0.0001f)

        val aboveTwo = SpeedBoostState().start(2.5f)
        assertEquals(2.5f, aboveTwo.boostedSpeed(), 0.0001f)
        assertEquals(2.5f, aboveTwo.restoreSpeed(), 0.0001f)
    }

    @Test
    fun speedBoostHandlesInvalidCurrentSpeed() {
        val nan = SpeedBoostState().start(Float.NaN)
        assertEquals(1.0f, nan.savedSpeed, 0.0001f)
        assertEquals(2.0f, nan.boostedSpeed(), 0.0001f)

        val zero = SpeedBoostState().start(0f)
        assertEquals(1.0f, zero.restoreSpeed(), 0.0001f)

        val negative = SpeedBoostState().start(-3f)
        assertEquals(1.0f, negative.restoreSpeed(), 0.0001f)
    }

    @Test
    fun pipAspectRatioClampsToValidWindow() {
        assertEquals(PipGeometry.MAX_ASPECT_RATIO, PipGeometry.clampAspectRatio(4000, 1000)!!, 0.0001f)
        assertEquals(PipGeometry.MIN_ASPECT_RATIO, PipGeometry.clampAspectRatio(500, 4000)!!, 0.0001f)

        val normal = PipGeometry.clampAspectRatio(1920, 1080)!!
        assertEquals(1920f / 1080f, normal, 0.0001f)

        // Exact boundary values stay valid.
        assertTrue(PipGeometry.isWithinRange(PipGeometry.MIN_ASPECT_RATIO))
        assertTrue(PipGeometry.isWithinRange(PipGeometry.MAX_ASPECT_RATIO))
        assertFalse(PipGeometry.isWithinRange(0.4f))
        assertFalse(PipGeometry.isWithinRange(2.5f))
        assertFalse(PipGeometry.isWithinRange(Float.NaN))
    }

    @Test
    fun pipEffectiveAspectRatioFallsBackSafely() {
        assertNull(PipGeometry.clampAspectRatio(0, 1080))
        assertNull(PipGeometry.clampAspectRatio(1080, -1))
        assertNull(PipGeometry.clampAspectRatio(Float.NaN))
        assertNull(PipGeometry.clampAspectRatio(0f))

        val fallback = PipGeometry.effectiveAspectRatio(0, 0, fallback = 4f / 3f)
        assertEquals(4f / 3f, fallback, 0.0001f)

        val extremeFallback = PipGeometry.effectiveAspectRatio(0, 0, fallback = 10f)
        assertEquals(PipGeometry.MAX_ASPECT_RATIO, extremeFallback, 0.0001f)

        val default = PipGeometry.effectiveAspectRatio(0, 0)
        assertEquals(PipGeometry.DEFAULT_ASPECT_RATIO, default, 0.0001f)

        // Clamped values never escape the system-supported window.
        listOf(
            PipGeometry.effectiveAspectRatio(100, 10000),
            PipGeometry.effectiveAspectRatio(10000, 100),
            PipGeometry.effectiveAspectRatio(1080, 1920),
        ).forEach { ratio ->
            assertNotNull(ratio)
            assertTrue(PipGeometry.isWithinRange(ratio))
        }
    }
}
