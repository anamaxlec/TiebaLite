package com.huanchengfly.tieba.post.ui.page.photoview

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SubsamplingGeometryTest {

    @Test
    fun shouldSubsampleOnlyForLongOrLargeNonGifImages() {
        assertTrue(SubsamplingGeometry.shouldSubsample(isGif = false, isLongPic = true, originByteSize = 0))
        assertTrue(
            SubsamplingGeometry.shouldSubsample(
                isGif = false,
                isLongPic = false,
                originByteSize = SubsamplingGeometry.LARGE_IMAGE_BYTES,
            )
        )
        assertFalse(
            SubsamplingGeometry.shouldSubsample(
                isGif = false,
                isLongPic = false,
                originByteSize = SubsamplingGeometry.LARGE_IMAGE_BYTES - 1,
            )
        )
        assertFalse(SubsamplingGeometry.shouldSubsample(isGif = true, isLongPic = true, originByteSize = 9_000_000))
    }

    @Test
    fun longImageDecisionAndSizeGuardsHandleBoundaries() {
        assertFalse(SubsamplingGeometry.isLongImage(0, 100))
        assertFalse(SubsamplingGeometry.isLongImage(1080, 0))
        assertFalse(SubsamplingGeometry.isLongImage(1080, 4320)) // exactly 4x is not long
        assertTrue(SubsamplingGeometry.isLongImage(1080, 4321))

        assertFalse(SubsamplingGeometry.isValidImageSize(0, 10))
        assertFalse(SubsamplingGeometry.isValidImageSize(-1, 10))
        assertFalse(SubsamplingGeometry.isValidImageSize(SubsamplingGeometry.MAX_IMAGE_SIDE + 1, 10))
        assertFalse(SubsamplingGeometry.isValidImageSize(50_000, 50_000)) // over pixel budget
        assertTrue(SubsamplingGeometry.isValidImageSize(1080, 20_000))
    }

    @Test
    fun baseSampleSizeKeepsLongestSideWithinBudgetAsPowerOfTwo() {
        assertEquals(2, SubsamplingGeometry.baseSampleSize(1080, 1024, maxDimension = 1024))
        assertEquals(1, SubsamplingGeometry.baseSampleSize(1080, 1024, maxDimension = 2048))
        assertEquals(2, SubsamplingGeometry.baseSampleSize(1080, 2000, maxDimension = 1024))
        assertEquals(32, SubsamplingGeometry.baseSampleSize(1080, 20_000))
        assertEquals(1, SubsamplingGeometry.baseSampleSize(0, 20_000))
        assertEquals(1, SubsamplingGeometry.baseSampleSize(1080, 20_000, maxDimension = 0))
    }

    @Test
    fun tileSampleSizeDropsAsZoomDecidesDetailAndRespectsCap() {
        // A 512px tile of a 1080x20000 long image shown in a 1080x2400 box fits very small at 1x.
        val atOne = SubsamplingGeometry.tileSampleSize(
            tileWidth = 512, tileHeight = 512,
            dstWidthPx = 130f, dstHeightPx = 2400f,
            imageWidth = 1080, imageHeight = 20_000,
            scale = 1f,
        )
        assertTrue(atOne > 1)
        assertTrue(atOne <= 64)

        val atHighZoom = SubsamplingGeometry.tileSampleSize(
            tileWidth = 512, tileHeight = 512,
            dstWidthPx = 130f, dstHeightPx = 2400f,
            imageWidth = 1080, imageHeight = 20_000,
            scale = 32f,
        )
        assertTrue(atHighZoom < atOne)
        assertEquals(1, atHighZoom)

        // Never choose a sample size smaller than 1, and invalid inputs stay safe.
        assertEquals(1, SubsamplingGeometry.tileSampleSize(0, 512, 100f, 100f, 100, 100, 1f))
        assertEquals(1, SubsamplingGeometry.tileSampleSize(512, 512, 0f, 100f, 100, 100, 1f))
        assertEquals(1, SubsamplingGeometry.tileSampleSize(512, 512, 100f, 100f, 100, 100, Float.NaN))
        // Extreme zoom is capped by maxDecodeDimension rather than requesting huge tiles.
        val capped = SubsamplingGeometry.tileSampleSize(
            tileWidth = 512, tileHeight = 512,
            dstWidthPx = 1080f, dstHeightPx = 1080f,
            imageWidth = 512, imageHeight = 512,
            scale = 100f,
            maxDecodeDimension = 1024,
        )
        assertEquals(1, capped)
    }

    @Test
    fun visibleTilesCoverOnlyViewportIntersection() {
        val tiles = SubsamplingGeometry.visibleTiles(
            imageWidth = 1080,
            imageHeight = 20_000,
            boxWidthPx = 130f,
            boxHeightPx = 2400f,
            viewportWidthPx = 1080f,
            viewportHeightPx = 2400f,
            scale = 1f,
            translationX = 0f,
            translationY = 0f,
        )
        assertTrue(tiles.isNotEmpty())
        // At 1x the whole long image fits the viewport height, so every tile is reachable.
        assertEquals(120, tiles.size)
        val cols = tiles.map { it.col }.toSet()
        val rows = tiles.map { it.row }.toSet()
        assertTrue(cols.all { it in 0..2 })
        assertTrue(rows.all { it in 0..39 })
        tiles.forEach {
            assertTrue(it.left >= 0 && it.top >= 0)
            assertTrue(it.right <= 1080 && it.bottom <= 20_000)
            assertTrue(it.right > it.left && it.bottom > it.top)
        }

        // Zoomed in 8x only the visible window of rows is requested.
        val zoomed = SubsamplingGeometry.visibleTiles(
            imageWidth = 1080,
            imageHeight = 20_000,
            boxWidthPx = 130f,
            boxHeightPx = 2400f,
            viewportWidthPx = 1080f,
            viewportHeightPx = 2400f,
            scale = 8f,
            translationX = 0f,
            translationY = 0f,
        )
        assertTrue(zoomed.isNotEmpty())
        assertTrue(zoomed.size < tiles.size)
        assertEquals(3, zoomed.map { it.col }.toSet().size)

        // Invalid viewport/inputs degrade to an empty list.
        assertTrue(
            SubsamplingGeometry.visibleTiles(0, 20_000, 130f, 2400f, 1080f, 2400f, 1f, 0f, 0f).isEmpty()
        )
        assertTrue(
            SubsamplingGeometry.visibleTiles(1080, 20_000, 0f, 2400f, 1080f, 2400f, 1f, 0f, 0f).isEmpty()
        )
    }

    @Test
    fun visibleTilesPanAndZoomStayWithinImage() {
        // Panned to the bottom edge at 4x should request only the bottom tiles of the image.
        val panned = SubsamplingGeometry.visibleTiles(
            imageWidth = 1080,
            imageHeight = 20_000,
            boxWidthPx = 1080f,
            boxHeightPx = 2400f,
            viewportWidthPx = 1080f,
            viewportHeightPx = 2400f,
            scale = 4f,
            translationX = 0f,
            translationY = -3600f,
        )
        assertTrue(panned.isNotEmpty())
        assertTrue(panned.map { it.row }.max() >= 38)
        panned.forEach {
            assertTrue(it.left >= 0 && it.right <= 1080 && it.top >= 0 && it.bottom <= 20_000)
        }

        // Viewport panned completely off the image yields no tiles.
        val offscreen = SubsamplingGeometry.visibleTiles(
            imageWidth = 1080,
            imageHeight = 20_000,
            boxWidthPx = 1080f,
            boxHeightPx = 2400f,
            viewportWidthPx = 1080f,
            viewportHeightPx = 2400f,
            scale = 4f,
            translationX = 100_000f,
            translationY = -100_000f,
        )
        assertTrue(offscreen.isEmpty())

        // Empty when viewport lies completely outside the panned image.
        val outside = SubsamplingGeometry.visibleSourceRect(
            imageWidth = 100,
            imageHeight = 100,
            boxWidthPx = 100f,
            boxHeightPx = 100f,
            viewportWidthPx = 100f,
            viewportHeightPx = 100f,
            scale = 1f,
            translationX = 5000f,
            translationY = 0f,
        )
        assertNull(outside)
    }

    @Test
    fun basePreviewStaysAtFitAndTilesStartOnlyWhenZoomedOrBlurry() {
        // Long image 1080x20000, base preview sampled to ~1024 longest side, displayed in 130x2400 box.
        assertFalse(
            SubsamplingGeometry.shouldDecodeTiles(
                baseWidth = 54,
                baseHeight = 1000,
                imageWidth = 1080,
                imageHeight = 20_000,
                dstWidthPx = 130f,
                dstHeightPx = 2400f,
                scale = 1f,
            )
        )
        // Zooming in enough triggers tiles.
        assertTrue(
            SubsamplingGeometry.shouldDecodeTiles(
                baseWidth = 54,
                baseHeight = 1000,
                imageWidth = 1080,
                imageHeight = 20_000,
                dstWidthPx = 130f,
                dstHeightPx = 2400f,
                scale = 2f,
            )
        )
        // A base decode already at full source resolution never needs tiles.
        assertFalse(
            SubsamplingGeometry.shouldDecodeTiles(
                baseWidth = 800,
                baseHeight = 600,
                imageWidth = 800,
                imageHeight = 600,
                dstWidthPx = 1000f,
                dstHeightPx = 1500f,
                scale = 4f,
            )
        )
        // When the base preview is larger than the zoomed display, no tiles are needed.
        assertFalse(
            SubsamplingGeometry.shouldDecodeTiles(
                baseWidth = 1024,
                baseHeight = 1024,
                imageWidth = 5000,
                imageHeight = 5000,
                dstWidthPx = 1080f,
                dstHeightPx = 1080f,
                scale = 1.5f,
            )
        )
        // Invalid inputs degrade to base-only instead of spawning decodes.
        assertFalse(SubsamplingGeometry.shouldDecodeTiles(0, 100, 100, 100, 100f, 100f, 2f))
        assertFalse(SubsamplingGeometry.shouldDecodeTiles(10, 10, 100, 100, 0f, 100f, 2f))
    }

    @Test
    fun visibleTilesCanBeCappedToClosestTilesAroundViewportCenter() {
        val capped = SubsamplingGeometry.visibleTiles(
            imageWidth = 1080,
            imageHeight = 20_000,
            boxWidthPx = 130f,
            boxHeightPx = 2400f,
            viewportWidthPx = 1080f,
            viewportHeightPx = 2400f,
            scale = 1f,
            translationX = 0f,
            translationY = 0f,
            maxTiles = 10,
        )
        assertEquals(10, capped.size)
        assertTrue(capped.size <= SubsamplingGeometry.MAX_VISIBLE_TILES)
        capped.forEach {
            assertTrue(it.left >= 0 && it.right <= 1080 && it.top >= 0 && it.bottom <= 20_000)
        }
        assertTrue(
            SubsamplingGeometry.visibleTiles(
                imageWidth = 1080,
                imageHeight = 20_000,
                boxWidthPx = 130f,
                boxHeightPx = 2400f,
                viewportWidthPx = 1080f,
                viewportHeightPx = 2400f,
                scale = 1f,
                translationX = 0f,
                translationY = 0f,
                maxTiles = 0,
            ).isEmpty()
        )
    }

    @Test
    fun exifRotationOnlySupportsLosslessRotations() {
        assertEquals(0, SubsamplingGeometry.rotationDegreesForExif(0))
        assertEquals(0, SubsamplingGeometry.rotationDegreesForExif(1))
        assertEquals(180, SubsamplingGeometry.rotationDegreesForExif(3))
        assertEquals(90, SubsamplingGeometry.rotationDegreesForExif(6))
        assertEquals(270, SubsamplingGeometry.rotationDegreesForExif(8))
        // Mirrored / transposed variants must fall back to the normal Coil painter.
        listOf(2, 4, 5, 7).forEach { orientation ->
            assertNull(SubsamplingGeometry.rotationDegreesForExif(orientation))
        }
        assertNull(SubsamplingGeometry.rotationDegreesForExif(99))
    }

    @Test
    fun tileRectAndCountHandleEdgesAndInvalidInputs() {
        assertEquals(6, SubsamplingGeometry.tileCount(1080, 1000, tileSize = 512))
        assertEquals(0, SubsamplingGeometry.tileCount(0, 1000))
        assertNull(SubsamplingGeometry.tileRect(-1, 0, 1080, 1000))
        assertNull(SubsamplingGeometry.tileRect(3, 0, 1080, 1000))
        val lastCol = SubsamplingGeometry.tileRect(2, 1, 1080, 1000, tileSize = 512)
        assertEquals(1024, lastCol!!.left)
        assertEquals(1080, lastCol.right)
        assertEquals(1000, lastCol.bottom)
    }
}
