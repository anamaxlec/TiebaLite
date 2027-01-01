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
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import coil3.compose.AsyncImagePainter
import coil3.compose.rememberAsyncImagePainter
import coil3.request.ImageRequest
import com.huanchengfly.tieba.post.core.ui.util.CoilUtil
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext

private data class TileCacheKey(
    val left: Int,
    val top: Int,
    val right: Int,
    val bottom: Int,
    val sampleSize: Int,
)

private class SubsamplingUiState {
    var session by mutableStateOf<SubsamplingSession?>(null)
    var failed by mutableStateOf(false)
    var tiles by mutableStateOf<Map<TileCacheKey, Bitmap>>(emptyMap())

    fun release() {
        session?.close()
        session = null
        tiles.values.forEach { recycleQuietly(it) }
        tiles = emptyMap()
    }
}

/**
 * True tiled subsampling renderer for long / very large thread pictures.
 *
 * - Downloads the original once into Coil's disk cache (never decodes it full-size).
 * - Decodes one downscaled base preview (longest side <= [SubsamplingGeometry.MAX_BASE_DIMENSION]).
 * - At fit / low zoom the base preview is drawn alone; only when zoomed in enough does it decode
 *   tiles intersecting the current viewport (with a safe per-pass tile cap).
 * - Tiles dropped from the viewport are simply released to Android 8+ native GC; all decoder /
 *   bitmap cleanup is scoped to DisposableEffect(picId, originUrl) so stale resources are freed
 *   when the URL changes (initial originPic -> merged bestQualitySrc) or the page leaves.
 * - Unsupported EXIF orientations / decode failures fall back to a size-capped Coil painter.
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
    val uiState = remember(photoItem.picId, photoItem.originUrl) { SubsamplingUiState() }

    DisposableEffect(photoItem.picId, photoItem.originUrl) {
        onDispose {
            uiState.release()
        }
    }

    LaunchedEffect(photoItem.picId, photoItem.originUrl) {
        uiState.failed = false
        var pending: SubsamplingSession? = null
        try {
            withContext(Dispatchers.IO) {
                pending = loadSubsamplingSession(context.applicationContext, photoItem.originUrl)
            }
            currentCoroutineContext().ensureActive()
            val ready = pending ?: return@LaunchedEffect
            pending = null
            uiState.session = ready
            onIntrinsicAspectRatio(
                ready.logicalWidth.toFloat() / ready.logicalHeight.toFloat()
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            uiState.failed = true
        } finally {
            pending?.close()
        }
    }

    val currentSession = uiState.session
    val boxW = dstRect.width
    val boxH = dstRect.height
    LaunchedEffect(currentSession, boxW, boxH, viewportSize.width, viewportSize.height) {
        val active = currentSession ?: return@LaunchedEffect
        snapshotFlow {
            val currentScale = scale()
            if (!SubsamplingGeometry.shouldDecodeTiles(
                    baseWidth = active.base.width,
                    baseHeight = active.base.height,
                    imageWidth = active.logicalWidth,
                    imageHeight = active.logicalHeight,
                    dstWidthPx = boxW,
                    dstHeightPx = boxH,
                    scale = currentScale,
                )
            ) {
                emptyList()
            } else {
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
                    maxTiles = SubsamplingGeometry.MAX_VISIBLE_TILES,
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
        }
            .distinctUntilChanged()
            .collectLatest { keys ->
                val wantSet = keys.toSet()
                val retained = uiState.tiles.filterKeys { it in wantSet }
                if (retained.size != uiState.tiles.size) {
                    // Dropped tiles are left to Android 8+ native GC instead of racing draws with
                    // Bitmap.recycle() after an arbitrary delay.
                    uiState.tiles = retained
                }
                for (key in keys) {
                    if (!currentCoroutineContext().isActive) return@collectLatest
                    if (uiState.tiles.containsKey(key)) continue
                    val decoded: Bitmap? = withContext(Dispatchers.IO) {
                        active.decodeTile(
                            tileLeft = key.left,
                            tileTop = key.top,
                            tileRight = key.right,
                            tileBottom = key.bottom,
                            sampleSize = key.sampleSize,
                        )
                    }
                    if (!currentCoroutineContext().isActive) return@collectLatest
                    if (decoded == null) continue
                    if (key in uiState.tiles) {
                        // Duplicate / stale result: drop the reference and let GC reclaim it.
                        continue
                    }
                    uiState.tiles = uiState.tiles + (key to decoded)
                }
            }
    }

    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center,
    ) {
        if (uiState.failed) {
            SubsamplingFallbackPhoto(
                photoItem = photoItem,
                placeholderPainter = fallbackPainter,
                onIntrinsicAspectRatio = onIntrinsicAspectRatio,
            )
        } else {
            if (fallbackPainter != null) {
                Image(
                    painter = fallbackPainter,
                    contentDescription = photoItem.text,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            }

            if (currentSession != null) {
                val tileSnapshot = uiState.tiles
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
            } else if (fallbackPainter == null) {
                CircularProgressIndicator(
                    color = Color.White,
                    strokeWidth = 2.5.dp,
                    modifier = Modifier.size(32.dp),
                )
            }
        }
    }
}

/**
 * Clean fallback when tiled decoding is unavailable (corrupt files, unsupported EXIF
 * orientation, etc.). Uses a normal Coil painter with a bounded decode size so huge originals
 * cannot trigger another full-resolution OOM/deadlock.
 */
@Composable
private fun SubsamplingFallbackPhoto(
    photoItem: PhotoViewItem,
    placeholderPainter: Painter?,
    onIntrinsicAspectRatio: (Float) -> Unit,
) {
    val context = LocalContext.current
    val request = remember(photoItem.originUrl) {
        ImageRequest.Builder(context)
            .data(photoItem.originUrl)
            .size(SubsamplingGeometry.MAX_FALLBACK_DECODE_DIMENSION)
            .build()
    }
    val painter = rememberAsyncImagePainter(model = request)
    val painterState by painter.state.collectAsState()

    LaunchedEffect(painterState) {
        val success = painterState as? AsyncImagePainter.State.Success ?: return@LaunchedEffect
        val intrinsic = success.painter.intrinsicSize
        if (intrinsic.width > 0f && intrinsic.height > 0f &&
            intrinsic.width.isFinite() && intrinsic.height.isFinite()
        ) {
            onIntrinsicAspectRatio(intrinsic.width / intrinsic.height)
        }
    }

    val activePainter = when {
        painterState is AsyncImagePainter.State.Success -> painter
        placeholderPainter != null -> placeholderPainter
        else -> painter
    }
    Image(
        painter = activePainter,
        contentDescription = photoItem.text,
        contentScale = ContentScale.Crop,
        modifier = Modifier.fillMaxSize(),
    )
    if (placeholderPainter == null && painterState is AsyncImagePainter.State.Loading) {
        CircularProgressIndicator(
            color = Color.White,
            strokeWidth = 2.5.dp,
            modifier = Modifier.size(32.dp),
        )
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
        val rotation = SubsamplingGeometry.rotationDegreesForExif(orientation)
            ?: throw IllegalStateException("Unsupported EXIF orientation: $orientation")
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
    // BitmapRegionDecoder is not thread-safe: collectLatest can overlap a cancelled decode with
    // its replacement, and dispose can close the session while a decode is still running.
    // Serialize every decoder/base access so close() never recycles a decoder that is decoding.
    private val lock = Any()
    private var closed = false

    fun decodeTile(
        tileLeft: Int,
        tileTop: Int,
        tileRight: Int,
        tileBottom: Int,
        sampleSize: Int,
    ): Bitmap? = synchronized(lock) {
        if (closed) return@synchronized null
        val raw = logicalToRawRect(tileLeft, tileTop, tileRight, tileBottom)
            ?: return@synchronized null
        val options = BitmapFactory.Options().apply { inSampleSize = sampleSize.coerceAtLeast(1) }
        val decoded = try {
            decoder.decodeRegion(Rect(raw[0], raw[1], raw[2], raw[3]), options)
        } catch (e: Throwable) {
            null
        } ?: return@synchronized null
        rotateBitmap(decoded, rotationDegrees)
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
        synchronized(lock) {
            if (closed) return
            closed = true
            if (!base.isRecycled) recycleQuietly(base)
            runCatching { decoder.recycle() }
        }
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
