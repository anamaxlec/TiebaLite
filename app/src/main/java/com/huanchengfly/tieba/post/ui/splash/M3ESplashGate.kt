package com.huanchengfly.tieba.post.ui.splash

/**
 * Process-wide one-shot gate for the Compose M3E splash stage.
 *
 * The splash animation must run at most once per cold process: Activity recreation (config
 * change, dark/light toggle, returning from background) calls [claim] again and gets `false`,
 * so the overlay never replays.
 */
object M3ESplashGate {

    @Volatile
    private var claimed = false

    /**
     * Claims the cold-start splash playback for this process.
     *
     * @return true only for the first claim in the process when motion is allowed; reduce-motion
     * users and Macrobenchmark runs (`reduceEffect` / trace builds) skip the animation.
     */
    fun claim(
        reduceMotion: Boolean,
        reduceEffect: Boolean,
        traceEnabled: Boolean,
    ): Boolean {
        if (claimed) return false
        claimed = true
        return !reduceMotion && !reduceEffect && !traceEnabled
    }

    internal fun resetForTest() {
        claimed = false
    }
}

/** Deterministic timing budget shared by the splash overlay and the content scale hand-off. */
object M3ESplashTiming {
    /** Time for the spring entrance (petals / bubble / wordmark) before the exit starts. */
    const val EnterHoldMs = 460L

    /** Fade + slight scale-up exit of the overlay while the feed springs back to 1f. */
    const val ExitMs = 220L

    const val TotalMs = EnterHoldMs + ExitMs

    const val ContentScaleFrom = 0.97f
}

/**
 * Maps an incoming progress value onto a staged sub-interval [start]..[end] without clamping the
 * upper bound so spring overshoot (progress > 1) carries through to elastic pops.
 */
internal fun stagedProgress(progress: Float, start: Float, end: Float): Float {
    if (end <= start) return if (progress >= end) 1f else 0f
    return (progress - start) / (end - start)
}

/**
 * Scale factor mapping the hand-drawn 108-unit bubble badge (icon circle radius 44) onto the
 * splash canvas where the petal mat has radius [baseRadiusPx], combined with the elastic pop-in
 * [bubbleProgress]. Keeps the bubble sized like the launcher icon instead of shrinking to a dot.
 */
internal fun splashBubbleVectorScale(baseRadiusPx: Float, bubbleProgress: Float): Float =
    (baseRadiusPx / 44f) * (0.52f + 0.48f * bubbleProgress).coerceAtLeast(0.001f)
