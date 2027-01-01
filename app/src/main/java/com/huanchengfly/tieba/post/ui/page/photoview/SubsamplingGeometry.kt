package com.huanchengfly.tieba.post.ui.page.photoview

import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min

/**
 * Pure geometry + sizing rules for on-demand tiled decoding of long / huge photos.
 *
 * The overlay never asks Coil for a full-resolution bitmap of a long screenshot. Instead it
 * decodes a small downscaled base preview once, then decodes only the source tiles intersecting
 * the current viewport at a sample size matched to the current zoom level.
 */
object SubsamplingGeometry {
    const val TILE_SIZE = 512
    const val MAX_BASE_DIMENSION = 1024
    const val MAX_TILE_DECODE_DIMENSION = 1024
    const val MAX_FALLBACK_DECODE_DIMENSION = 2048
    const val MAX_VISIBLE_TILES = 24
    const val MAX_IMAGE_SIDE = 100_000
    const val MAX_IMAGE_PIXELS = 200_000_000L
    const val LARGE_IMAGE_BYTES = 2 * 1024 * 1024
    private const val MAX_SAMPLE_SIZE = 64
    private const val BASE_PREVIEW_FIT_SCALE = 1.05f
    private const val BASE_PREVIEW_MAX_UPSCALE = 2.5f

    data class FloatRect(
        val left: Float,
        val top: Float,
        val right: Float,
        val bottom: Float,
    ) {
        val width: Float get() = right - left
        val height: Float get() = bottom - top
        val isEmpty: Boolean get() = width <= 0f || height <= 0f
    }

    data class TileRect(
        val col: Int,
        val row: Int,
        val left: Int,
        val top: Int,
        val right: Int,
        val bottom: Int,
    ) {
        val width: Int get() = right - left
        val height: Int get() = bottom - top
    }

    /**
     * Whether a thread picture should go through the tiled subsampling renderer.
     * GIFs stay on the normal painter path (they must animate).
     */
    fun shouldSubsample(isGif: Boolean, isLongPic: Boolean, originByteSize: Int): Boolean {
        if (isGif) return false
        return isLongPic || originByteSize >= LARGE_IMAGE_BYTES
    }

    /** A long image is one whose height is strictly more than 4x its width. */
    fun isLongImage(width: Int, height: Int): Boolean {
        if (width <= 0 || height <= 0) return false
        return height.toLong() > width.toLong() * 4L
    }

    /** Guards against corrupt/absurd metadata before allocating decoders. */
    fun isValidImageSize(width: Int, height: Int): Boolean {
        if (width <= 0 || height <= 0) return false
        if (width > MAX_IMAGE_SIDE || height > MAX_IMAGE_SIDE) return false
        return width.toLong() * height.toLong() <= MAX_IMAGE_PIXELS
    }

    /**
     * Whether the base preview should be replaced/augmented with per-tile decodes.
     *
     * At fit / low zoom the base bitmap already spans the viewport; decoding every intersecting
     * tile there would launch dozens of region decodes for no visible gain. Tiles are only decoded
     * once the user zooms enough that the base preview becomes noticeably blurred. Images whose
     * base decode is already full resolution never need tiles at all.
     */
    fun shouldDecodeTiles(
        baseWidth: Int,
        baseHeight: Int,
        imageWidth: Int,
        imageHeight: Int,
        dstWidthPx: Float,
        dstHeightPx: Float,
        scale: Float,
        maxBaseUpscale: Float = BASE_PREVIEW_MAX_UPSCALE,
    ): Boolean {
        if (baseWidth <= 0 || baseHeight <= 0 || imageWidth <= 0 || imageHeight <= 0 ||
            dstWidthPx <= 0f || dstHeightPx <= 0f || !dstWidthPx.isFinite() || !dstHeightPx.isFinite()
        ) {
            return false
        }
        if (baseWidth >= imageWidth && baseHeight >= imageHeight) return false
        val safeScale = if (scale.isFinite() && scale > 0f) scale else 1f
        if (safeScale <= BASE_PREVIEW_FIT_SCALE) return false
        val upscaleX = dstWidthPx * safeScale / baseWidth
        val upscaleY = dstHeightPx * safeScale / baseHeight
        val upscale = max(upscaleX, upscaleY)
        return upscale.isFinite() && upscale > maxBaseUpscale
    }

    /**
     * Maps EXIF orientation to clockwise rotation for the supported lossless cases.
     * Mirrored / transposed orientations (2, 4, 5, 7) return null so the caller can cleanly
     * fall back to the normal Coil painter instead of rendering a wrongly oriented image.
     */
    fun rotationDegreesForExif(orientation: Int): Int? = when (orientation) {
        0, 1 -> 0
        3 -> 180
        6 -> 90
        8 -> 270
        else -> null
    }

    fun tileCount(imageWidth: Int, imageHeight: Int, tileSize: Int = TILE_SIZE): Int {
        if (imageWidth <= 0 || imageHeight <= 0 || tileSize <= 0) return 0
        val cols = (imageWidth + tileSize - 1) / tileSize
        val rows = (imageHeight + tileSize - 1) / tileSize
        return cols * rows
    }

    fun tileRect(
        col: Int,
        row: Int,
        imageWidth: Int,
        imageHeight: Int,
        tileSize: Int = TILE_SIZE,
    ): TileRect? {
        if (col < 0 || row < 0 || imageWidth <= 0 || imageHeight <= 0 || tileSize <= 0) return null
        val left = col.toLong() * tileSize.toLong()
        val top = row.toLong() * tileSize.toLong()
        if (left >= imageWidth || top >= imageHeight) return null
        val right = min(imageWidth.toLong(), left + tileSize).toInt()
        val bottom = min(imageHeight.toLong(), top + tileSize).toInt()
        return TileRect(col, row, left.toInt(), top.toInt(), right, bottom)
    }

    /**
     * Smallest power-of-two sample size that brings the longest base side within [maxDimension].
     */
    fun baseSampleSize(
        width: Int,
        height: Int,
        maxDimension: Int = MAX_BASE_DIMENSION,
    ): Int {
        if (width <= 0 || height <= 0 || maxDimension <= 0) return 1
        val longest = max(width, height)
        var sample = 1
        while (sample * 2 <= MAX_SAMPLE_SIZE && longest / sample > maxDimension) {
            sample *= 2
        }
        return sample
    }

    /**
     * Power-of-two sample size for one tile at [scale]. Decoded tile resolution aims to match the
     * rendered on-screen tile size, capped at [maxDecodeDimension] to keep per-tile memory bounded.
     */
    fun tileSampleSize(
        tileWidth: Int,
        tileHeight: Int,
        dstWidthPx: Float,
        dstHeightPx: Float,
        imageWidth: Int,
        imageHeight: Int,
        scale: Float,
        maxDecodeDimension: Int = MAX_TILE_DECODE_DIMENSION,
    ): Int {
        if (tileWidth <= 0 || tileHeight <= 0 || dstWidthPx <= 0f || dstHeightPx <= 0f ||
            imageWidth <= 0 || imageHeight <= 0 || maxDecodeDimension <= 0
        ) {
            return 1
        }
        val safeScale = if (scale.isFinite() && scale > 0f) scale else 1f
        val baseTileWidth = tileWidth * (dstWidthPx / imageWidth)
        val baseTileHeight = tileHeight * (dstHeightPx / imageHeight)
        val displayedMax = max(baseTileWidth, baseTileHeight) * safeScale
        if (!displayedMax.isFinite() || displayedMax <= 0f) return 1

        val srcMax = max(tileWidth, tileHeight)
        val desired = min(ceil(displayedMax).toInt().coerceAtLeast(1), maxDecodeDimension)
        if (desired <= 1) return MAX_SAMPLE_SIZE
        var sample = 1
        while (sample * 2 <= MAX_SAMPLE_SIZE && srcMax / (sample * 2) >= desired) {
            sample *= 2
        }
        return sample
    }

    /**
     * Maps the current viewport into source-image coordinates using the same transform used to
     * draw the photo: scaled around the image box center, then translated inside the viewport.
     */
    fun visibleSourceRect(
        imageWidth: Int,
        imageHeight: Int,
        boxWidthPx: Float,
        boxHeightPx: Float,
        viewportWidthPx: Float,
        viewportHeightPx: Float,
        scale: Float,
        translationX: Float,
        translationY: Float,
    ): FloatRect? {
        if (imageWidth <= 0 || imageHeight <= 0 || boxWidthPx <= 0f || boxHeightPx <= 0f ||
            viewportWidthPx <= 0f || viewportHeightPx <= 0f
        ) {
            return null
        }
        val safeScale = if (scale.isFinite() && scale > 0.001f) scale else 0.001f
        val tx = if (translationX.isFinite()) translationX else 0f
        val ty = if (translationY.isFinite()) translationY else 0f
        val halfW = viewportWidthPx * 0.5f
        val halfH = viewportHeightPx * 0.5f
        val localLeft = (boxWidthPx * 0.5f + (-halfW - tx) / safeScale).coerceIn(0f, boxWidthPx)
        val localRight = (boxWidthPx * 0.5f + (halfW - tx) / safeScale).coerceIn(0f, boxWidthPx)
        val localTop = (boxHeightPx * 0.5f + (-halfH - ty) / safeScale).coerceIn(0f, boxHeightPx)
        val localBottom = (boxHeightPx * 0.5f + (halfH - ty) / safeScale).coerceIn(0f, boxHeightPx)
        if (localRight <= localLeft || localBottom <= localTop) return null
        val scaleX = imageWidth / boxWidthPx
        val scaleY = imageHeight / boxHeightPx
        return FloatRect(
            left = (localLeft * scaleX).coerceIn(0f, imageWidth.toFloat()),
            top = (localTop * scaleY).coerceIn(0f, imageHeight.toFloat()),
            right = (localRight * scaleX).coerceIn(0f, imageWidth.toFloat()),
            bottom = (localBottom * scaleY).coerceIn(0f, imageHeight.toFloat()),
        )
    }

    /** Returns every tile intersecting the visible source rect, clamped to the image bounds. */
    fun visibleTiles(
        imageWidth: Int,
        imageHeight: Int,
        boxWidthPx: Float,
        boxHeightPx: Float,
        viewportWidthPx: Float,
        viewportHeightPx: Float,
        scale: Float,
        translationX: Float,
        translationY: Float,
        tileSize: Int = TILE_SIZE,
        maxTiles: Int = Int.MAX_VALUE,
    ): List<TileRect> {
        if (tileSize <= 0 || imageWidth <= 0 || imageHeight <= 0 || maxTiles <= 0) return emptyList()
        val src = visibleSourceRect(
            imageWidth, imageHeight, boxWidthPx, boxHeightPx,
            viewportWidthPx, viewportHeightPx, scale, translationX, translationY,
        ) ?: return emptyList()
        if (src.isEmpty) return emptyList()
        val maxCol = (imageWidth - 1) / tileSize
        val maxRow = (imageHeight - 1) / tileSize
        val startCol = floor(src.left / tileSize).toInt().coerceIn(0, maxCol)
        val endCol = floor(((src.right - 0.001f).coerceAtLeast(0f)) / tileSize).toInt().coerceIn(0, maxCol)
        val startRow = floor(src.top / tileSize).toInt().coerceIn(0, maxRow)
        val endRow = floor(((src.bottom - 0.001f).coerceAtLeast(0f)) / tileSize).toInt().coerceIn(0, maxRow)
        if (endCol < startCol || endRow < startRow) return emptyList()
        val result = ArrayList<TileRect>((endCol - startCol + 1) * (endRow - startRow + 1))
        for (row in startRow..endRow) {
            for (col in startCol..endCol) {
                tileRect(col, row, imageWidth, imageHeight, tileSize)?.let(result::add)
            }
        }
        if (result.size <= maxTiles) return result
        val centerX = (src.left + src.right) * 0.5f
        val centerY = (src.top + src.bottom) * 0.5f
        return result.sortedBy { tile ->
            val dx = (tile.left + tile.right) * 0.5f - centerX
            val dy = (tile.top + tile.bottom) * 0.5f - centerY
            dx * dx + dy * dy
        }.take(maxTiles)
    }
}
