package com.huanchengfly.tieba.post.core.media.state

/**
 * Pure Picture-in-Picture aspect ratio helpers.
 *
 * Android rejects PiP aspect ratios outside the [1/2.39, 2.39] window and throws
 * [IllegalArgumentException]; clamping here guarantees a safe value for every video shape while
 * keeping the helper unit-testable without Android runtime classes.
 */
object PipGeometry {
    const val MIN_ASPECT_RATIO = 1f / 2.39f
    const val MAX_ASPECT_RATIO = 2.39f
    const val DEFAULT_ASPECT_RATIO = 16f / 9f
    const val MIN_RATIONAL_NUMERATOR = 100
    const val MIN_RATIONAL_DENOMINATOR = 239

    fun isWithinRange(aspectRatio: Float): Boolean =
        aspectRatio.isFinite() && aspectRatio >= MIN_ASPECT_RATIO && aspectRatio <= MAX_ASPECT_RATIO

    fun clampAspectRatio(aspectRatio: Float): Float? {
        if (!aspectRatio.isFinite() || aspectRatio <= 0f) return null
        return aspectRatio.coerceIn(MIN_ASPECT_RATIO, MAX_ASPECT_RATIO)
    }

    fun clampAspectRatio(width: Int, height: Int): Float? {
        if (width <= 0 || height <= 0) return null
        return clampAspectRatio(width.toFloat() / height.toFloat())
    }

    /** Always returns a valid PiP ratio, falling back to [fallback] then 16:9. */
    fun effectiveAspectRatio(width: Int, height: Int, fallback: Float? = null): Float {
        return clampAspectRatio(width, height)
            ?: fallback?.let(::clampAspectRatio)
            ?: DEFAULT_ASPECT_RATIO
    }
}
