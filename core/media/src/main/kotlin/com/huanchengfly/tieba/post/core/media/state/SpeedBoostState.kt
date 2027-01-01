package com.huanchengfly.tieba.post.core.media.state

/**
 * Pure state machine for hold-to-boost 2x playback.
 *
 * - Starting saves the speed that was active before the long press and boosts to at least 2x.
 * - If the current speed is already >= 2x, the boost keeps it as-is instead of slowing down.
 * - Stopping restores the saved speed.
 * - Repeated start/stop calls are idempotent.
 */
data class SpeedBoostState(
    val isBoosting: Boolean = false,
    val savedSpeed: Float = 1.0f,
) {
    fun start(currentSpeed: Float): SpeedBoostState {
        if (isBoosting) return this
        val safeCurrent = if (currentSpeed.isFinite() && currentSpeed > 0f) currentSpeed else 1.0f
        return SpeedBoostState(isBoosting = true, savedSpeed = safeCurrent)
    }

    fun stop(): SpeedBoostState = if (!isBoosting) this else copy(isBoosting = false)

    /** Speed that should be applied while boosting. */
    fun boostedSpeed(): Float = if (savedSpeed >= BOOST_SPEED) savedSpeed else BOOST_SPEED

    /** Speed to restore when the press is released. */
    fun restoreSpeed(): Float = savedSpeed

    companion object {
        const val BOOST_SPEED = 2.0f
    }
}
