package com.huanchengfly.tieba.post.ui.page.photoview

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.BitmapRegionDecoder
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.media.ExifInterface
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.huanchengfly.tieba.post.core.ui.util.CoilUtil
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.coroutines.coroutineContext

private data class TileCacheKey(
    val left: Int,
    val top: Int,
    val right: Int,
    val bottom: Int,
    val sampleSize: Int,
)

/**
 * True tiled subsampling renderer for long / very large thread pictures.
 *
 * - Downloads the original once into Coil's disk cache (never decodes it full-size).
 * - Decodes one downscaled base preview (longest side <= [SubsamplingGeometry.MAX_BASE_DIMENSION]).
 * - Asynchronously decodes only the tiles intersecting the current viewport, with a sample size
 *   matched to the live zoom scale, and recycles tiles that scroll out of view / on dispose.
 * - Keeps the existing Compose gesture layer (pager swipe, pinch zoom, double-tap, drag-dismiss)
 *   because the image is drawn inside a plain Compose [Canvas].
 */
@Composable
internal fun OverlaySubsamplingPhoto(
    photoItem: PhotoViewItem,
    fallbackPainter: Painter?,
    dstRect: androidx.compose.ui.geometry.Rect,
    viewportSize: Size,
    scale: () -> Float,
    translationX: () -> Float,
    translationY: () -> Float,
    onIntrinsicAspectRatio: (Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val recycleScope = rememberCoroutineScope()
    var session by remember(photoItem.picId, photoItem.originUrl) { mutableStateOf<SubsamplingSession?>(null) }
    var failed by remember(photoItem.picId, photoItem.originUrl) { mutableStateOf(false) }
    var tiles by remember(photoItem.picId, photoItem.originUrl) { mutableStateOf<Map<TileCacheKey, Bitmap>>(emptyMap()) }

    LaunchedEffect(photoItem.picId, photoItem.originUrl) {
        failed = false
        var created: SubsamplingSession? = null
        try {
            created = withContext(Dispatchers.IO) {
                runCatching { loadSubsamplingSession(context, photoItem.originUrl) }.getOrNull()
            }
            if (created != null) {
                session = created
                onIntrinsicAspectRatio(
                    created.logicalWidth.toFloat() / created.logicalHeight.toFloat()
                )
                created = null
            } else {
                failed = true
            }
        } finally {
            created?.close()
        }
    }

    DisposableEffect(session) {
        val current = session
        onDispose {
            current?.close()
        }
    }

    val currentSession = session
    val boxW = dstRect.width
    val boxH = dstRect.height
    LaunchedEffect(currentSession, boxW, boxH, viewportSize.width, viewportSize.height) {
        val active = currentSession ?: return@LaunchedEffect
        snapshotFlow {
            val currentScale = scale()
            val visible = SubsamplingGeometry.visibleTiles(
                imageWidth = active.logicalWidth,
                imageHeight = active.logicalHeight,
                boxWidthPx = boxW,
                boxHeightPx = boxH,
                viewportWidthPx = viewportSize.width,
                viewportHeightPx = viewportSize.height,
                scale = currentScale,
                translationX = translationX(),
                translationY = translationY(),
            )
            visible.map { tile ->
                val sample = SubsamplingGeometry.tileSampleSize(
                    tileWidth = tile.width,
                    tileHeight = tile.height,
                    dstWidthPx = boxW,
                    dstHeightPx = boxH,
                    imageWidth = active.logicalWidth,
                    imageHeight = active.logicalHeight,
                    scale = currentScale,
                )
                TileCacheKey(tile.left, tile.top, tile.right, tile.bottom, sample)
            }
        }
            .distinctUntilChanged()
            .collectLatest { keys ->
                val wantSet = keys.toSet()
                val removed = tiles.filterKeys { it !in wantSet }
                if (removed.isNotEmpty()) {
                    tiles = tiles - wantSet
                    // Wait for the next frame(s) before recycling so the renderer is no longer
                    // drawing these bitmaps when their native memory is released.
                    recycleScope.launch(Dispatchers.IO) {
                        delay(120)
                        removed.values.forEach { recycleQuietly(it) }
                    }
                }
                for (key in keys) {
                    val job = coroutineContext[Job]
                    if (job?.isActive != true) return@collectLatest
                    if (tiles.containsKey(key)) continue
                    val decoded: Bitmap? = withContext(Dispatchers.IO) {
                        active.decodeTile(
                            tileLeft = key.left,
                            tileTop = key.top,
                            tileRight = key.right,
                            tileBottom = key.bottom,
                            sampleSize = key.sampleSize,
                        )
                    }
                    if (decoded == null) continue
                    val activeJob = coroutineContext[Job]
                    if (activeJob?.isActive != true) {
                        recycleQuietly(decoded)
                        continue
                    }
                    if (key in tiles) {
                        recycleQuietly(decoded)
                    } else {
                        tiles = tiles + (key to decoded)
                    }
                }
            }
    }

    // Release any decoded tile bitmaps when this page leaves composition.
    DisposableEffect(Unit) {
        onDispose {
            tiles.values.forEach { recycleQuietly(it) }
            tiles = emptyMap()
        }
    }

    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center,
    ) {
        if (fallbackPainter != null) {
            Image(
                painter = fallbackPainter,
                contentDescription = photoItem.text,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }

        if (currentSession != null) {
            val tileSnapshot = tiles
            Canvas(modifier = Modifier.fillMaxSize()) {
                val canvasW = size.width
                val canvasH = size.height
                if (canvasW <= 0f || canvasH <= 0f) return@Canvas
                val paint = Paint(Paint.FILTER_BITMAP_FLAG or Paint.DITHER_FLAG)
                drawIntoCanvas { canvas ->
                    val native = canvas.nativeCanvas
                    val base = currentSession.base
                    if (!base.isRecycled) {
                        native.drawBitmap(base, null, RectF(0f, 0f, canvasW, canvasH), paint)
                    }
                    val sx = canvasW / currentSession.logicalWidth
                    val sy = canvasH / currentSession.logicalHeight
                    tileSnapshot.forEach { (key, bitmap) ->
                        if (bitmap.isRecycled) return@forEach
                        val dst = RectF(
                            key.left * sx,
                            key.top * sy,
                            key.right * sx,
                            key.bottom * sy,
                        )
                        native.drawBitmap(bitmap, null, dst, paint)
                    }
                }
            }
        } else if (fallbackPainter == null && !failed) {
            CircularProgressIndicator(
                color = Color.White,
                strokeWidth = 2.5.dp,
                modifier = Modifier.size(32.dp),
            )
        }
    }
}

private suspend fun loadSubsamplingSession(context: android.content.Context, url: String): SubsamplingSession {
    val file = CoilUtil.downloadCancelable(context.applicationContext, url)
    val decoder = BitmapRegionDecoder.newInstance(file.absolutePath, false)
        ?: throw IllegalStateException("Unable to open image decoder")
    try {
        val rawWidth = decoder.width
        val rawHeight = decoder.height
        if (!SubsamplingGeometry.isValidImageSize(rawWidth, rawHeight)) {
            throw IllegalStateException("Unsupported image size: ${rawWidth}x$rawHeight")
        }
        val orientation = runCatching {
            ExifInterface(file.absolutePath).getAttributeInt(
                ExifInterface.TAG_ORIENTATION,
                ExifInterface.ORIENTATION_NORMAL,
            )
        }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)
        val rotation = when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> 90
            ExifInterface.ORIENTATION_ROTATE_180 -> 180
            ExifInterface.ORIENTATION_ROTATE_270 -> 270
            else -> 0
        }
        val sample = SubsamplingGeometry.baseSampleSize(rawWidth, rawHeight)
        val options = BitmapFactory.Options().apply { inSampleSize = sample }
        val rawBase = decoder.decodeRegion(Rect(0, 0, rawWidth, rawHeight), options)
            ?: throw IllegalStateException("Unable to decode image preview")
        val base = rotateBitmap(rawBase, rotation)
        return SubsamplingSession(
            decoder = decoder,
            rawWidth = rawWidth,
            rawHeight = rawHeight,
            logicalWidth = if (rotation == 90 || rotation == 270) rawHeight else rawWidth,
            logicalHeight = if (rotation == 90 || rotation == 270) rawWidth else rawHeight,
            rotationDegrees = rotation,
            base = base,
        )
    } catch (e: Throwable) {
        runCatching { decoder.recycle() }
        throw e
    }
}

private class SubsamplingSession(
    private val decoder: BitmapRegionDecoder,
    private val rawWidth: Int,
    private val rawHeight: Int,
    val logicalWidth: Int,
    val logicalHeight: Int,
    private val rotationDegrees: Int,
    val base: Bitmap,
) {
    @Volatile
    private var closed = false

    fun decodeTile(
        tileLeft: Int,
        tileTop: Int,
        tileRight: Int,
        tileBottom: Int,
        sampleSize: Int,
    ): Bitmap? {
        if (closed) return null
        val raw = logicalToRawRect(tileLeft, tileTop, tileRight, tileBottom) ?: return null
        val options = BitmapFactory.Options().apply { inSampleSize = sampleSize.coerceAtLeast(1) }
        val decoded = try {
            decoder.decodeRegion(Rect(raw[0], raw[1], raw[2], raw[3]), options)
        } catch (e: Throwable) {
            null
        } ?: return null
        return rotateBitmap(decoded, rotationDegrees)
    }

    private fun logicalToRawRect(left: Int, top: Int, right: Int, bottom: Int): IntArray? {
        val raw = when (rotationDegrees) {
            90 -> intArrayOf(top, rawHeight - right, bottom, rawHeight - left)
            180 -> intArrayOf(rawWidth - right, rawHeight - bottom, rawWidth - left, rawHeight - top)
            270 -> intArrayOf(rawWidth - bottom, left, rawWidth - top, right)
            else -> intArrayOf(left, top, right, bottom)
        }
        raw[0] = raw[0].coerceIn(0, rawWidth)
        raw[1] = raw[1].coerceIn(0, rawHeight)
        raw[2] = raw[2].coerceIn(0, rawWidth)
        raw[3] = raw[3].coerceIn(0, rawHeight)
        if (raw[2] <= raw[0] || raw[3] <= raw[1]) return null
        return raw
    }

    fun close() {
        if (closed) return
        closed = true
        if (!base.isRecycled) recycleQuietly(base)
        runCatching { decoder.recycle() }
    }
}

private fun rotateBitmap(source: Bitmap, rotationDegrees: Int): Bitmap {
    val normalized = ((rotationDegrees % 360) + 360) % 360
    if (normalized == 0) return source
    val matrix = Matrix().apply { postRotate(normalized.toFloat()) }
    val rotated = try {
        Bitmap.createBitmap(source, 0, 0, source.width, source.height, matrix, true)
    } catch (e: Throwable) {
        null
    }
    if (rotated == null) return source
    if (rotated !== source) recycleQuietly(source)
    return rotated
}

private fun recycleQuietly(bitmap: Bitmap) {
    runCatching { if (!bitmap.isRecycled) bitmap.recycle() }
}
