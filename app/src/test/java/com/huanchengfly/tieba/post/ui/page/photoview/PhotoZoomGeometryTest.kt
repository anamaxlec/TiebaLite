package com.huanchengfly.tieba.post.ui.page.photoview

import androidx.compose.ui.geometry.Rect
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PhotoZoomGeometryTest {

    @Test
    fun computeFitRectMatchesViewportAspectForLandscapeAndPortrait() {
        val landscape = PhotoZoomGeometry.computeFitRect(viewW = 1080f, viewH = 2400f, aspectRatio = 2f)
        assertEquals(1080f, landscape.width, 0.01f)
        assertEquals(540f, landscape.height, 0.01f)
        assertEquals(0f, landscape.left, 0.01f)
        assertEquals(930f, landscape.top, 0.01f)

        val portrait = PhotoZoomGeometry.computeFitRect(viewW = 1080f, viewH = 2400f, aspectRatio = 0.25f)
        assertEquals(600f, portrait.width, 0.01f)
        assertEquals(2400f, portrait.height, 0.01f)
        assertEquals(240f, portrait.left, 0.01f)
        assertEquals(0f, portrait.top, 0.01f)
    }

    @Test
    fun interpolateRectMatchesSourceAtZeroAndDestinationAtOne() {
        val src = Rect(40f, 300f, 340f, 600f)
        val dst = Rect(0f, 660f, 1080f, 1740f)

        assertEquals(src, PhotoZoomGeometry.interpolateRect(src, dst, 0f))
        assertEquals(dst, PhotoZoomGeometry.interpolateRect(src, dst, 1f))

        val mid = PhotoZoomGeometry.interpolateRect(src, dst, 0.5f)
        assertEquals(20f, mid.left, 0.01f)
        assertEquals(480f, mid.top, 0.01f)
        assertEquals(710f, mid.right, 0.01f)
        assertEquals(1170f, mid.bottom, 0.01f)
    }

    @Test
    fun coverScaleAlwaysCoversInterpolatedRect() {
        val dst = Rect(0f, 660f, 1080f, 1740f) // 1080x1080 square
        val wideThumb = Rect(100f, 200f, 500f, 400f) // 400x200
        val scale = PhotoZoomGeometry.computeCoverScale(dst, wideThumb)
        assertTrue(dst.width * scale >= wideThumb.width - 0.01f)
        assertTrue(dst.height * scale >= wideThumb.height - 0.01f)
    }

    @Test
    fun dragToDismissScalesAndFadesMonotonically() {
        val f0 = PhotoZoomGeometry.computeDragFraction(0f, 2400f)
        val fMid = PhotoZoomGeometry.computeDragFraction(420f, 2400f)
        val fFull = PhotoZoomGeometry.computeDragFraction(1200f, 2400f)

        assertEquals(0f, f0, 0.001f)
        assertTrue(fMid in 0.4f..0.6f)
        assertEquals(1f, fFull, 0.001f)

        assertEquals(1f, PhotoZoomGeometry.computeDragScale(f0), 0.001f)
        assertTrue(PhotoZoomGeometry.computeDragScale(fMid) < 1f)
        assertEquals(0.58f, PhotoZoomGeometry.computeDragScale(fFull), 0.001f)

        assertEquals(1f, PhotoZoomGeometry.computeDragBackdropAlpha(f0), 0.001f)
        assertTrue(PhotoZoomGeometry.computeDragBackdropAlpha(fMid) < 1f)
        assertEquals(0.2f, PhotoZoomGeometry.computeDragBackdropAlpha(fFull), 0.001f)
    }
}
