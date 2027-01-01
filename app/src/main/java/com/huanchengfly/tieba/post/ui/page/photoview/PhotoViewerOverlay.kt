package com.huanchengfly.tieba.post.ui.page.photoview

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.SaveAlt
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.fastAny
import androidx.compose.ui.util.lerp
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.media3.common.MimeTypes
import coil3.compose.AsyncImagePainter
import coil3.compose.rememberAsyncImagePainter
import coil3.memory.MemoryCache
import coil3.request.ImageRequest
import coil3.size.Size as CoilSize
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.core.data.model.LoadPicPageData
import com.huanchengfly.tieba.post.core.data.model.PhotoViewData
import com.huanchengfly.tieba.post.core.data.repository.PhotoRepository
import com.huanchengfly.tieba.post.core.designsystem.component.rememberM3EReduceMotion
import com.huanchengfly.tieba.post.core.designsystem.theme.M3ERadius
import com.huanchengfly.tieba.post.core.designsystem.theme.computeFloatingDockBottomPadding
import com.huanchengfly.tieba.post.core.media.util.ImageDownloadUtil
import com.huanchengfly.tieba.post.core.network.exception.getErrorMessage
import com.huanchengfly.tieba.post.core.network.model.PicPageBean
import com.huanchengfly.tieba.post.core.network.model.bestQualitySrc
import com.huanchengfly.tieba.post.core.network.model.isGif
import com.huanchengfly.tieba.post.core.network.model.isLongPic
import com.huanchengfly.tieba.post.core.ui.photoview.PhotoLaunchSource
import com.huanchengfly.tieba.post.core.ui.photoview.PhotoViewerController
import com.huanchengfly.tieba.post.core.ui.photoview.PhotoViewerRequest
import com.huanchengfly.tieba.post.core.ui.util.PermissionUtils
import com.huanchengfly.tieba.post.core.ui.util.PermissionUtils.askPermission
import com.huanchengfly.tieba.post.core.ui.util.findActivity
import com.huanchengfly.tieba.post.core.ui.util.queryPhotoEditors
import com.huanchengfly.tieba.post.core.ui.util.toShareIntent
import com.huanchengfly.tieba.post.core.ui.util.toastShort
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import com.huanchengfly.tieba.post.core.ui.R as CoreUiR

private val ExcludedEditors = listOf(
    "com.google.android.apps.photos",
    "com.google.android.markup",
)

// Always-dark translucent M3E HUD palette so controls over the pure-black photo canvas
// never inherit jarring bright light-theme surfaces.
private val PhotoViewerHudSurface = Color(0xC71B1D22)
private val PhotoViewerHudBorder = Color.White.copy(alpha = 0.10f)
private val PhotoViewerHudOnSurface = Color(0xFFF3F4F6)
private val PhotoViewerHudOnSurfaceVariant = Color(0xFFD0D5DD)
private val PhotoViewerHudAccent = Color(0xFFB4C8FF)
private val PhotoViewerHudAccentContainer = Color(0xCC26324A)
private val PhotoViewerHudAccentBorder = Color.White.copy(alpha = 0.12f)
private val PhotoViewerHudOnAccentContainer = Color(0xFFE0EBFF)
private val PhotoViewerActionHeight = 48.dp

/**
 * Pure geometry helpers for the 120Hz shared-bounds photo zoom transition, extracted for JVM tests.
 */
object PhotoZoomGeometry {
    /**
     * Computes the centered Aspect-Fit destination rect inside a viewport of size `(viewW, viewH)`.
     */
    fun computeFitRect(viewW: Float, viewH: Float, aspectRatio: Float): Rect {
        if (viewW <= 0f || viewH <= 0f) return Rect.Zero
        val safeAspect = aspectRatio.takeIf { it.isFinite() && it > 0.05f && it < 20f } ?: (viewW / viewH)
        val viewAspect = viewW / viewH
        val dstW: Float
        val dstH: Float
        if (safeAspect > viewAspect) {
            dstW = viewW
            dstH = viewW / safeAspect
        } else {
            dstH = viewH
            dstW = viewH * safeAspect
        }
        val left = (viewW - dstW) * 0.5f
        val top = (viewH - dstH) * 0.5f
        return Rect(left = left, top = top, right = left + dstW, bottom = top + dstH)
    }

    /**
     * Interpolates between `src` thumbnail rect and `dst` fullscreen fit rect.
     */
    fun interpolateRect(src: Rect, dst: Rect, progress: Float): Rect {
        val p = progress
        return Rect(
            left = lerp(src.left, dst.left, p),
            top = lerp(src.top, dst.top, p),
            right = lerp(src.right, dst.right, p),
            bottom = lerp(src.bottom, dst.bottom, p),
        )
    }

    /**
     * Computes the uniform cover scale required so the uncropped `dst` layer completely covers the
     * interpolated `cur` rect with zero letterboxing or aspect distortion.
     */
    fun computeCoverScale(dst: Rect, cur: Rect): Float {
        if (dst.width <= 0f || dst.height <= 0f) return 1f
        return max(cur.width / dst.width, cur.height / dst.height).coerceAtLeast(0.01f)
    }

    /**
     * Computes drag-to-dismiss progress `0f..1f` from vertical drag distance.
     */
    fun computeDragFraction(dragY: Float, viewportHeight: Float): Float {
        if (viewportHeight <= 0f) return 0f
        return (abs(dragY) / (viewportHeight * 0.35f)).coerceIn(0f, 1f)
    }

    /**
     * Smooth image shrink factor during interactive pull-to-dismiss (`1f -> 0.58f`).
     */
    fun computeDragScale(dragFraction: Float): Float = lerp(1f, 0.58f, dragFraction.coerceIn(0f, 1f))

    /**
     * Backdrop scrim alpha during interactive pull-to-dismiss (`1f -> 0.2f`).
     */
    fun computeDragBackdropAlpha(dragFraction: Float): Float = lerp(1f, 0.2f, dragFraction.coerceIn(0f, 1f))
}

@Immutable
private data class OverlayPhotoTransform(
    val scale: Float,
    val translationX: Float,
    val translationY: Float,
    val cropWidthPx: Float,
    val cropHeightPx: Float,
    val cropRadiusPx: Float,
)

/**
 * GPU-only rounded crop shape applied directly in `graphicsLayer` so the flying image morphs
 * smoothly from its exact cropped thumbnail geometry (`12dp` or circle) to uncropped fullscreen
 * (`0dp`) with zero relayout per frame.
 */
private class DynamicCenteredCropShape(
    private val cropWidthPx: Float,
    private val cropHeightPx: Float,
    private val cornerRadiusPx: Float,
) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val w = cropWidthPx.coerceIn(0f, size.width)
        val h = cropHeightPx.coerceIn(0f, size.height)
        val left = (size.width - w) * 0.5f
        val top = (size.height - h) * 0.5f
        val r = cornerRadiusPx.coerceIn(0f, min(w, h) * 0.5f)
        return Outline.Rounded(RoundRect(left, top, left + w, top + h, r, r))
    }
}

@Composable
fun PhotoViewerOverlay(
    controller: PhotoViewerController,
    photoRepository: PhotoRepository,
    restoreLightStatusBars: Boolean,
    onOpenThread: (threadId: Long, postId: Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val activeRequest = controller.request ?: return

    PhotoViewerOverlayContent(
        request = activeRequest,
        controller = controller,
        photoRepository = photoRepository,
        restoreLightStatusBars = restoreLightStatusBars,
        onOpenThread = onOpenThread,
        modifier = modifier,
    )
}

@Composable
private fun PhotoViewerOverlayContent(
    request: PhotoViewerRequest,
    controller: PhotoViewerController,
    photoRepository: PhotoRepository,
    restoreLightStatusBars: Boolean,
    onOpenThread: (threadId: Long, postId: Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val view = LocalView.current
    val density = LocalDensity.current
    val coroutineScope = rememberCoroutineScope()
    val reduceMotion = rememberM3EReduceMotion()

    // Switch system bar icons to white while the immersive black viewer is open and restore cleanly.
    DisposableEffect(view, restoreLightStatusBars) {
        val window = context.findActivity()?.window
        val insetsController = window?.let { WindowCompat.getInsetsController(it, view) }
        val prevLightStatus = insetsController?.isAppearanceLightStatusBars ?: restoreLightStatusBars
        val prevLightNav = insetsController?.isAppearanceLightNavigationBars ?: restoreLightStatusBars
        insetsController?.isAppearanceLightStatusBars = false
        insetsController?.isAppearanceLightNavigationBars = false
        onDispose {
            insetsController?.isAppearanceLightStatusBars = prevLightStatus
            insetsController?.isAppearanceLightNavigationBars = prevLightNav
        }
    }

    // Immediate frame-0 photo list built from PhotoViewData (zero waiting on network).
    val initialItems = remember(request.id) {
        request.data.picItems.mapIndexed { idx, item ->
            PhotoViewItem(item = item, overallIndex = idx + 1)
        }
    }
    var items by remember(request.id) { mutableStateOf(initialItems) }
    var totalAmount by remember(request.id) { mutableIntStateOf(initialItems.size) }
    var hasPrev by remember(request.id) { mutableStateOf(false) }
    var hasNext by remember(request.id) { mutableStateOf(false) }
    var loadingMore by remember(request.id) { mutableStateOf(false) }
    var batchSaveProgress by remember(request.id) { mutableStateOf<ImageBatchSaveLogic.BatchProgress?>(null) }
    var batchSaveJob by remember(request.id) { mutableStateOf<Job?>(null) }
    var permissionRequestInFlight by remember(request.id) { mutableStateOf(false) }

    val startSaveAll: () -> Unit = startSave@{
        val urls = ImageBatchSaveLogic.distinctUrls(items.map { it.originUrl })
        if (urls.isEmpty() || batchSaveJob?.isActive == true || permissionRequestInFlight) {
            return@startSave
        }
        val beginSave: () -> Unit = begin@{
            if (batchSaveJob?.isActive == true) return@begin
            val initial = ImageBatchSaveLogic.start(urls.size)
            batchSaveProgress = initial
            batchSaveJob = coroutineScope.launch {
                var progress = initial
                try {
                    for (url in urls) {
                        ensureActive()
                        val result = ImageDownloadUtil.saveToGallery(context.applicationContext, url)
                        progress = ImageBatchSaveLogic.record(progress, result.isSuccess)
                        batchSaveProgress = progress
                    }
                    val summary = ImageBatchSaveLogic.summary(progress)
                    if (summary.allSucceeded) {
                        context.toastShort(R.string.save_all_done, summary.saved, summary.total)
                    } else {
                        context.toastShort(R.string.save_all_partial, summary.saved, summary.total, summary.failed)
                    }
                } catch (e: CancellationException) {
                    val summary = ImageBatchSaveLogic.summary(progress)
                    context.toastShort(R.string.save_all_cancelled, summary.saved, summary.total)
                    throw e
                } catch (e: Exception) {
                    val summary = ImageBatchSaveLogic.summary(progress)
                    context.toastShort(R.string.save_all_failed, summary.saved, summary.total)
                } finally {
                    batchSaveProgress = null
                }
            }
        }
        val needsLegacyStoragePermission = Build.VERSION.SDK_INT < Build.VERSION_CODES.Q &&
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.WRITE_EXTERNAL_STORAGE,
            ) != PackageManager.PERMISSION_GRANTED
        if (!needsLegacyStoragePermission) {
            beginSave()
        } else {
            // Android 9 and below need the runtime storage permission before writing to Pictures.
            permissionRequestInFlight = true
            coroutineScope.launch {
                try {
                    val permissionResult = try {
                        context.askPermission(
                            R.string.save_all_permission_tip,
                            Manifest.permission.WRITE_EXTERNAL_STORAGE,
                        )
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        null
                    }
                    if (permissionResult is PermissionUtils.Result.Grant) {
                        beginSave()
                    } else {
                        context.toastShort(R.string.save_all_permission_required)
                    }
                } finally {
                    permissionRequestInFlight = false
                }
            }
        }
    }

    val safeInitialIndex = request.data.index.coerceIn(0, (initialItems.size - 1).coerceAtLeast(0))
    val pagerState = rememberPagerState(initialPage = safeInitialIndex) { items.size }

    // Per-image intrinsic aspect ratios populated as painters decode.
    val aspectRatios = remember(request.id) {
        mutableStateMapOf<String, Float>().apply {
            val initialItem = initialItems.getOrNull(safeInitialIndex)
            val srcAspect = request.source?.aspectRatio
            if (initialItem != null && srcAspect != null && srcAspect.isFinite() && srcAspect > 0f) {
                put(initialItem.picId, srcAspect)
            }
        }
    }

    // Load surrounding thread images in background without disturbing the current visible photo.
    LaunchedEffect(request.id) {
        val pageData: LoadPicPageData = request.data.data ?: return@LaunchedEffect
        runCatching {
            val bean = withContext(Dispatchers.IO) {
                photoRepository.picturePage(pageData, prev = false)
            }
            val amount = bean.picAmount ?: return@runCatching
            val existingIds = items.mapTo(HashSet()) { it.picId }
            val fetched = bean.picList
                .filterNot { existingIds.contains(it.img.original.id) }
                .map { it.toOverlayPhotoItem() }
            if (fetched.isEmpty()) {
                totalAmount = max(totalAmount, amount)
                return@runCatching
            }
            val firstFetchedIdx = bean.picList.firstOrNull()?.overAllIndex?.toInt() ?: 1
            val currentLocalIdx = pagerState.currentPage
            val currentPicId = items.getOrNull(currentLocalIdx)?.picId

            val localBefore = if (pageData.picIndex <= 1) emptyList() else request.data.picItems.subList(
                0,
                (pageData.picIndex - 1).coerceAtMost(request.data.picItems.size),
            )
            val mergedBefore = localBefore.mapIndexed { idx, pic ->
                PhotoViewItem(pic, overallIndex = (firstFetchedIdx - (localBefore.size - idx)).coerceAtLeast(1))
            }
            val allFetched = bean.picList.map { it.toOverlayPhotoItem() }
            val seen = HashSet<String>()
            val merged = (mergedBefore + allFetched).filter { seen.add(it.picId) }
            if (merged.isNotEmpty()) {
                val targetIndex = currentPicId?.let { id -> merged.indexOfFirst { it.picId == id } }
                    ?.takeIf { it >= 0 }
                    ?: (pageData.picIndex - 1).coerceIn(0, merged.lastIndex)
                items = merged
                totalAmount = max(amount, merged.size)
                hasPrev = merged.first().overallIndex > 1
                hasNext = merged.last().overallIndex < amount
                if (targetIndex != pagerState.currentPage) {
                    pagerState.scrollToPage(targetIndex)
                }
            }
        }.onFailure {
            if (it is CancellationException) throw it
        }
    }

    // Load next / previous page when user swipes near edges.
    LaunchedEffect(pagerState, items, hasNext, hasPrev) {
        snapshotFlow { pagerState.currentPage }.distinctUntilChanged().collect { page ->
            val currentItem = items.getOrNull(page)
            val initialSourceKey = request.source?.sourceKey
            controller.updateActivePage(
                index = page,
                sourceKeyForPage = currentItem?.let {
                    if (page == safeInitialIndex && initialSourceKey != null) {
                        initialSourceKey
                    } else {
                        controller.lookupThumbnailSource(it.picId)?.sourceKey
                    }
                },
            )
            val pageData = request.data.data ?: return@collect
            if (loadingMore || currentItem == null) return@collect
            if (hasNext && page >= items.lastIndex - 1) {
                loadingMore = true
                runCatching {
                    val bean = withContext(Dispatchers.IO) {
                        photoRepository.picturePage(
                            data = pageData,
                            picId = currentItem.picId,
                            picIndex = currentItem.overallIndex,
                            prev = false,
                        )
                    }
                    val existing = items.mapTo(HashSet()) { it.picId }
                    val appended = bean.picList
                        .filterNot { existing.contains(it.img.original.id) }
                        .map { it.toOverlayPhotoItem() }
                    val amount = bean.picAmount ?: totalAmount
                    if (appended.isNotEmpty()) {
                        items = items + appended
                    }
                    totalAmount = max(totalAmount, amount)
                    hasNext = bean.picList.lastOrNull()?.overAllIndex?.toInt()?.let { it < amount } ?: false
                }.onFailure {
                    if (it is CancellationException) throw it
                }
                loadingMore = false
            } else if (hasPrev && page <= 1) {
                loadingMore = true
                runCatching {
                    val bean = withContext(Dispatchers.IO) {
                        photoRepository.picturePage(
                            data = pageData,
                            picId = currentItem.picId,
                            picIndex = currentItem.overallIndex,
                            prev = true,
                        )
                    }
                    val existing = items.mapTo(HashSet()) { it.picId }
                    val prepended = bean.picList
                        .filterNot { existing.contains(it.img.original.id) }
                        .map { it.toOverlayPhotoItem() }
                    if (prepended.isNotEmpty()) {
                        val oldPage = pagerState.currentPage
                        items = prepended + items
                        pagerState.scrollToPage(oldPage + prepended.size)
                    }
                    hasPrev = bean.picList.firstOrNull()?.overAllIndex?.toInt()?.let { it > 1 } ?: false
                }.onFailure {
                    if (it is CancellationException) throw it
                }
                loadingMore = false
            }
        }
    }

    // Core animation state: 0f = resting inside sourceRect, 1f = fully open fullscreen.
    val openProgress = remember(request.id) { Animatable(0f) }
    var isDismissing by remember(request.id) { mutableStateOf(false) }

    // Interactive pull-to-dismiss state.
    val dragOffsetX = remember(request.id) { Animatable(0f) }
    val dragOffsetY = remember(request.id) { Animatable(0f) }
    var isDraggingToDismiss by remember(request.id) { mutableStateOf(false) }

    // Track whether the currently displayed page is zoomed > 1f so pager & drag-to-dismiss yield.
    var isCurrentPageZoomed by remember(request.id) { mutableStateOf(false) }

    val spatialSpec = MotionScheme.expressive().defaultSpatialSpec<Float>()

    LaunchedEffect(request.id, reduceMotion) {
        if (reduceMotion) {
            openProgress.animateTo(1f, tween(durationMillis = 180))
        } else {
            openProgress.animateTo(1f, spatialSpec)
        }
    }

    val currentItem = items.getOrNull(pagerState.currentPage)
    val initialSource = request.source
    val hasSwipedAway = currentItem != null &&
        initialItems.getOrNull(safeInitialIndex)?.picId != currentItem.picId

    val dismissTargetSource: PhotoLaunchSource? = remember(currentItem?.picId, hasSwipedAway, initialSource) {
        when {
            !hasSwipedAway -> initialSource
            else -> controller.lookupThumbnailSource(currentItem?.picId)
        }
    }

    fun triggerDismiss() {
        if (isDismissing) return
        isDismissing = true
        coroutineScope.launch {
            if (reduceMotion || dismissTargetSource == null) {
                openProgress.animateTo(0f, tween(durationMillis = 180))
            } else {
                // Smoothly fly back from the current dragged offset/scale into sourceRect.
                launch { dragOffsetX.animateTo(0f, spatialSpec) }
                launch { dragOffsetY.animateTo(0f, spatialSpec) }
                openProgress.animateTo(0f, spatialSpec)
            }
            controller.dismissComplete(request.id)
        }
    }

    BackHandler(enabled = true) {
        triggerDismiss()
    }

    val isPhotoEditorInstalled = remember(context) {
        context.queryPhotoEditors().fastAny { it.packageName !in ExcludedEditors }
    }
    val threadId = request.data.data?.threadId ?: -1L

    BoxWithConstraints(
        modifier = modifier.fillMaxSize(),
    ) {
        val viewW = with(density) { maxWidth.toPx() }
        val viewH = with(density) { maxHeight.toPx() }
        val currentDragY = dragOffsetY.value
        val currentDragX = dragOffsetX.value
        val dragFraction = PhotoZoomGeometry.computeDragFraction(currentDragY, viewH)
        val progress = openProgress.value

        val backdropAlpha = progress.coerceIn(0f, 1f) * PhotoZoomGeometry.computeDragBackdropAlpha(dragFraction)

        // Pure black immersive backdrop fading cleanly to reveal the live page underneath.
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { alpha = backdropAlpha }
                .background(Color.Black),
        )

        // Photo pager layer with GPU-only shared-bounds open/close transform & interactive pull-to-dismiss.
        HorizontalPager(
            state = pagerState,
            key = { index -> items.getOrNull(index)?.picId ?: index },
            userScrollEnabled = !isCurrentPageZoomed && !isDraggingToDismiss && !isDismissing,
            beyondViewportPageCount = 1,
            modifier = Modifier.fillMaxSize(),
        ) { page ->
            val photoItem = items.getOrNull(page) ?: return@HorizontalPager
            val isPageActive = page == pagerState.currentPage
            val pageSource = if (page == safeInitialIndex) initialSource else controller.lookupThumbnailSource(photoItem.picId)
            val pageAspect = aspectRatios[photoItem.picId] ?: pageSource?.aspectRatio ?: (viewW / viewH).coerceAtLeast(0.5f)
            val dstRect = remember(viewW, viewH, pageAspect) {
                PhotoZoomGeometry.computeFitRect(viewW, viewH, pageAspect)
            }

            // Compute shared-bounds transform only for the active source/target photo during open/close.
            val applySharedTransform = isPageActive && !reduceMotion && dismissTargetSource != null && progress < 0.999f
            val transform: OverlayPhotoTransform? = if (applySharedTransform && dismissTargetSource != null) {
                val srcRect = dismissTargetSource.boundsInWindow
                val curRect = PhotoZoomGeometry.interpolateRect(srcRect, dstRect, progress)
                val coverScale = PhotoZoomGeometry.computeCoverScale(dstRect, curRect)
                val srcRadiusPx = if (dismissTargetSource.isCircle) {
                    min(srcRect.width, srcRect.height) * 0.5f
                } else {
                    with(density) { dismissTargetSource.cornerRadiusDp.toPx() }
                }
                val curRadiusPx = lerp(srcRadiusPx, 0f, progress.coerceIn(0f, 1f))
                OverlayPhotoTransform(
                    scale = coverScale,
                    translationX = curRect.center.x - viewW * 0.5f + currentDragX * progress,
                    translationY = curRect.center.y - viewH * 0.5f + currentDragY * progress,
                    cropWidthPx = curRect.width / coverScale,
                    cropHeightPx = curRect.height / coverScale,
                    cropRadiusPx = curRadiusPx / coverScale,
                )
            } else {
                null
            }

            val dragScale = if (isPageActive && !reduceMotion) {
                PhotoZoomGeometry.computeDragScale(dragFraction)
            } else {
                1f
            }

            val fadeFallbackAlpha = if (isPageActive && (reduceMotion || dismissTargetSource == null)) {
                progress.coerceIn(0f, 1f)
            } else {
                1f
            }
            val fadeFallbackScale = if (isPageActive && !reduceMotion && dismissTargetSource == null) {
                lerp(0.90f, 1f, progress.coerceIn(0f, 1f)) * dragScale
            } else {
                dragScale
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        if (transform != null) {
                            scaleX = transform.scale * dragScale
                            scaleY = transform.scale * dragScale
                            translationX = transform.translationX
                            translationY = transform.translationY
                            clip = true
                            shape = DynamicCenteredCropShape(
                                cropWidthPx = transform.cropWidthPx,
                                cropHeightPx = transform.cropHeightPx,
                                cornerRadiusPx = transform.cropRadiusPx,
                            )
                        } else {
                            alpha = fadeFallbackAlpha
                            scaleX = fadeFallbackScale
                            scaleY = fadeFallbackScale
                            if (isPageActive) {
                                translationX = currentDragX
                                translationY = currentDragY
                            }
                        }
                    },
                contentAlignment = Alignment.Center,
            ) {
                ZoomableOverlayPhoto(
                    photoItem = photoItem,
                    placeholderMemoryCacheKey = pageSource?.memoryCacheKey,
                    thumbnailFallbackUrl = pageSource?.thumbnailUrl,
                    dstRect = dstRect,
                    viewportSize = Size(viewW, viewH),
                    isActivePage = isPageActive,
                    isDismissing = isDismissing,
                    onIntrinsicAspectRatio = { ratio ->
                        if (ratio.isFinite() && ratio > 0.05f && ratio < 20f) {
                            aspectRatios[photoItem.picId] = ratio
                        }
                    },
                    onZoomChanged = { zoomed ->
                        if (isPageActive) isCurrentPageZoomed = zoomed
                    },
                    onSingleTap = { triggerDismiss() },
                    onVerticalDragStart = {
                        isDraggingToDismiss = true
                    },
                    onVerticalDrag = { dx, dy ->
                        coroutineScope.launch {
                            dragOffsetX.snapTo(dragOffsetX.value + dx)
                            dragOffsetY.snapTo(dragOffsetY.value + dy)
                        }
                    },
                    onVerticalDragEnd = { velocityY ->
                        val threshold = viewH * 0.14f
                        val shouldDismiss = abs(dragOffsetY.value) > threshold || abs(velocityY) > 1200f
                        isDraggingToDismiss = false
                        if (shouldDismiss) {
                            triggerDismiss()
                        } else {
                            val springBack = spring<Float>(
                                dampingRatio = Spring.DampingRatioLowBouncy,
                                stiffness = Spring.StiffnessMediumLow,
                            )
                            coroutineScope.launch { dragOffsetX.animateTo(0f, springBack) }
                            coroutineScope.launch { dragOffsetY.animateTo(0f, springBack) }
                        }
                    },
                )
            }
        }

        batchSaveProgress?.let { progress ->
            Surface(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .padding(bottom = 132.dp),
                shape = CircleShape,
                color = PhotoViewerHudSurface,
                contentColor = PhotoViewerHudOnSurface,
                border = BorderStroke(1.dp, PhotoViewerHudBorder),
                shadowElevation = 0.dp,
            ) {
                Row(
                    modifier = Modifier.padding(start = 14.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    CircularProgressIndicator(
                        progress = { progress.fraction },
                        color = PhotoViewerHudAccent,
                        trackColor = PhotoViewerHudBorder,
                        strokeWidth = 2.5.dp,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = stringResource(R.string.save_all_progress, progress.completed, progress.total),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                    )
                    IconButton(
                        onClick = { batchSaveJob?.cancel() },
                        modifier = Modifier.size(34.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.save_all_cancel),
                            tint = PhotoViewerHudOnSurface,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
        }

        // Top & bottom chrome bars: softly fade in after zoom starts and fade out during drag/zoom.
        val chromeAlpha = ((progress - 0.35f) / 0.65f).coerceIn(0f, 1f) *
            (1f - dragFraction * 2.5f).coerceIn(0f, 1f) *
            (if (isCurrentPageZoomed) 0f else 1f)

        if (chromeAlpha > 0.01f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { alpha = chromeAlpha },
            ) {
                OverlayTopBar(
                    title = "${currentItem?.overallIndex ?: (pagerState.currentPage + 1)} / ${max(totalAmount, items.size)}",
                    onBack = { triggerDismiss() },
                    modifier = Modifier.align(Alignment.TopCenter),
                )

                if (currentItem != null) {
                    OverlayBottomBar(
                        item = currentItem,
                        onEdit = if (isPhotoEditorInstalled) {
                            { item ->
                                coroutineScope.launch {
                                    ImageDownloadUtil.downloadForShare(context, item.originUrl)
                                        .onSuccess { uri ->
                                            val title = context.getString(R.string.title_edit_pic)
                                            runCatching { context.startActivity(uri.toOverlayPhotoEditIntent(context, title)) }
                                                .onFailure { context.toastShort(it.getErrorMessage()) }
                                        }
                                        .onFailure { context.toastShort(it.getErrorMessage()) }
                                }
                            }
                        } else {
                            null
                        },
                        onDownload = { item ->
                            ImageDownloadUtil.download(context, url = item.originUrl)
                        },
                        onShare = { item ->
                            coroutineScope.launch {
                                context.toastShort(R.string.toast_preparing_share_pic)
                                ImageDownloadUtil.downloadForShare(context, item.originUrl)
                                    .onSuccess { uri ->
                                        val msg = context.getString(R.string.title_share_pic)
                                        runCatching {
                                            context.startActivity(uri.toShareIntent(context, MimeTypes.IMAGE_JPEG, msg))
                                        }.onFailure { context.toastShort(it.getErrorMessage()) }
                                    }
                                    .onFailure { context.toastShort(it.getErrorMessage()) }
                            }
                        },
                        onOpenThread = if (threadId > 0 && currentItem.postId > 0) {
                            {
                                val targetPostId = currentItem.postId
                                triggerDismiss()
                                onOpenThread(threadId, targetPostId)
                            }
                        } else {
                            null
                        },
                        onSaveAll = if (threadId > 0 && items.size > 1 && batchSaveJob?.isActive != true) {
                            { startSaveAll() }
                        } else {
                            null
                        },
                        modifier = Modifier.align(Alignment.BottomCenter),
                    )
                }
            }
        }
    }
}

@Composable
private fun ZoomableOverlayPhoto(
    photoItem: PhotoViewItem,
    placeholderMemoryCacheKey: MemoryCache.Key?,
    thumbnailFallbackUrl: String?,
    dstRect: Rect,
    viewportSize: Size,
    isActivePage: Boolean,
    isDismissing: Boolean,
    onIntrinsicAspectRatio: (Float) -> Unit,
    onZoomChanged: (Boolean) -> Unit,
    onSingleTap: () -> Unit,
    onVerticalDragStart: () -> Unit,
    onVerticalDrag: (dx: Float, dy: Float) -> Unit,
    onVerticalDragEnd: (velocityY: Float) -> Unit,
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val density = LocalDensity.current

    val scale = remember(photoItem.picId) { Animatable(1f) }
    val offsetX = remember(photoItem.picId) { Animatable(0f) }
    val offsetY = remember(photoItem.picId) { Animatable(0f) }

    LaunchedEffect(scale.value) {
        onZoomChanged(scale.value > 1.02f)
    }

    LaunchedEffect(isActivePage) {
        if (!isActivePage && scale.value != 1f) {
            scale.snapTo(1f)
            offsetX.snapTo(0f)
            offsetY.snapTo(0f)
        }
    }

    val request = remember(context, photoItem.originUrl, placeholderMemoryCacheKey) {
        ImageRequest.Builder(context)
            .data(photoItem.originUrl)
            .size(CoilSize.ORIGINAL)
            .apply {
                if (placeholderMemoryCacheKey != null) {
                    placeholderMemoryCacheKey(placeholderMemoryCacheKey)
                }
            }
            .build()
    }
    // Large / long pictures are rendered by the tiled subsampling canvas instead of decoding the
    // full-resolution bitmap through Coil.
    val painter = rememberAsyncImagePainter(model = if (photoItem.isSubsampling) null else request)
    val painterState by painter.state.collectAsState()

    val fallbackPainter = if (thumbnailFallbackUrl != null && thumbnailFallbackUrl != photoItem.originUrl) {
        val fallbackReq = remember(context, thumbnailFallbackUrl, placeholderMemoryCacheKey) {
            ImageRequest.Builder(context)
                .data(thumbnailFallbackUrl)
                .apply {
                    if (placeholderMemoryCacheKey != null) {
                        placeholderMemoryCacheKey(placeholderMemoryCacheKey)
                    }
                }
                .build()
        }
        rememberAsyncImagePainter(model = fallbackReq)
    } else {
        null
    }

    LaunchedEffect(painterState) {
        val success = painterState as? AsyncImagePainter.State.Success ?: return@LaunchedEffect
        val intrinsic = success.painter.intrinsicSize
        if (intrinsic.width > 0f && intrinsic.height > 0f && intrinsic.width.isFinite() && intrinsic.height.isFinite()) {
            onIntrinsicAspectRatio(intrinsic.width / intrinsic.height)
        }
    }

    fun clampOffset(rawX: Float, rawY: Float, currentScale: Float): Offset {
        val maxX = ((dstRect.width * currentScale - viewportSize.width) * 0.5f).coerceAtLeast(0f)
        val maxY = ((dstRect.height * currentScale - viewportSize.height) * 0.5f).coerceAtLeast(0f)
        return Offset(
            x = rawX.coerceIn(-maxX, maxX),
            y = rawY.coerceIn(-maxY, maxY),
        )
    }

    val widthDp = with(density) { dstRect.width.toDp() }
    val heightDp = with(density) { dstRect.height.toDp() }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(photoItem.picId, isDismissing) {
                if (isDismissing) return@pointerInput
                detectTapGestures(
                    onTap = { onSingleTap() },
                    onDoubleTap = { tapOffset ->
                        val targetScale = if (scale.value > 1.3f) 1f else 2.5f
                        val center = Offset(size.width * 0.5f, size.height * 0.5f)
                        val rel = if (targetScale > 1f) (center - tapOffset) * (targetScale - 1f) else Offset.Zero
                        val clamped = clampOffset(rel.x, rel.y, targetScale)
                        val spec = spring<Float>(
                            dampingRatio = Spring.DampingRatioNoBouncy,
                            stiffness = Spring.StiffnessMediumLow,
                        )
                        coroutineScope.launch { scale.animateTo(targetScale, spec) }
                        coroutineScope.launch { offsetX.animateTo(clamped.x, spec) }
                        coroutineScope.launch { offsetY.animateTo(clamped.y, spec) }
                    },
                )
            }
            .pointerInput(photoItem.picId, isDismissing, dstRect) {
                if (isDismissing) return@pointerInput
                val touchSlop = viewConfiguration.touchSlop
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    var totalDx = 0f
                    var totalDy = 0f
                    var draggingDismiss = false
                    var transforming = false
                    val velocityTracker = VelocityTracker()

                    do {
                        val event = awaitPointerEvent()
                        val pressedCount = event.changes.count { it.pressed }
                        if (pressedCount >= 2 || scale.value > 1.02f) {
                            transforming = true
                            val zoomChange = event.calculateZoom()
                            val panChange = event.calculatePan()
                            val newScale = (scale.value * zoomChange).coerceIn(1f, 4f)
                            val clamped = clampOffset(
                                offsetX.value + panChange.x,
                                offsetY.value + panChange.y,
                                newScale,
                            )
                            coroutineScope.launch {
                                scale.snapTo(newScale)
                                offsetX.snapTo(clamped.x)
                                offsetY.snapTo(clamped.y)
                            }
                            event.changes.forEach { if (it.positionChanged()) it.consume() }
                        } else if (pressedCount == 1 && !transforming) {
                            val change = event.changes.first()
                            val delta = change.position - change.previousPosition
                            totalDx += delta.x
                            totalDy += delta.y
                            if (!draggingDismiss && abs(totalDy) > touchSlop && abs(totalDy) > abs(totalDx) * 1.15f) {
                                draggingDismiss = true
                                onVerticalDragStart()
                            }
                            if (draggingDismiss) {
                                velocityTracker.addPosition(change.uptimeMillis, change.position)
                                onVerticalDrag(delta.x, delta.y)
                                change.consume()
                            }
                        }
                    } while (event.changes.any { it.pressed })

                    if (draggingDismiss) {
                        val velocityY = velocityTracker.calculateVelocity().y
                        onVerticalDragEnd(velocityY)
                    } else if (transforming && scale.value <= 1.02f) {
                        coroutineScope.launch { scale.animateTo(1f) }
                        coroutineScope.launch { offsetX.animateTo(0f) }
                        coroutineScope.launch { offsetY.animateTo(0f) }
                    }
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        val activePainter = when {
            painterState is AsyncImagePainter.State.Success -> painter
            fallbackPainter != null -> fallbackPainter
            else -> painter
        }

        val imageModifier = Modifier
            .size(width = widthDp, height = heightDp)
            .graphicsLayer {
                scaleX = scale.value
                scaleY = scale.value
                translationX = offsetX.value
                translationY = offsetY.value
            }

        if (photoItem.isSubsampling) {
            OverlaySubsamplingPhoto(
                photoItem = photoItem,
                fallbackPainter = fallbackPainter,
                dstRect = dstRect,
                viewportSize = viewportSize,
                scale = { scale.value },
                translationX = { offsetX.value },
                translationY = { offsetY.value },
                onIntrinsicAspectRatio = onIntrinsicAspectRatio,
                modifier = imageModifier,
            )
        } else {
            Image(
                painter = activePainter,
                contentDescription = photoItem.text,
                contentScale = ContentScale.Crop,
                modifier = imageModifier,
            )
        }

        if (!photoItem.isSubsampling && painterState is AsyncImagePainter.State.Loading && fallbackPainter == null && placeholderMemoryCacheKey == null) {
            CircularProgressIndicator(
                color = Color.White,
                strokeWidth = 2.5.dp,
                modifier = Modifier.size(32.dp),
            )
        }
    }
}

@Composable
private fun OverlayTopBar(
    title: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.statusBars)
            .padding(horizontal = 16.dp, vertical = 10.dp),
    ) {
        Surface(
            onClick = onBack,
            modifier = Modifier
                .align(Alignment.CenterStart)
                .size(44.dp),
            shape = CircleShape,
            color = PhotoViewerHudSurface,
            contentColor = PhotoViewerHudOnSurface,
            border = BorderStroke(1.dp, PhotoViewerHudBorder),
            shadowElevation = 0.dp,
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Back",
                    modifier = Modifier.size(22.dp),
                )
            }
        }

        Surface(
            modifier = Modifier
                .align(Alignment.Center)
                .heightIn(min = 36.dp),
            shape = CircleShape,
            color = PhotoViewerHudSurface,
            contentColor = PhotoViewerHudOnSurface,
            border = BorderStroke(1.dp, PhotoViewerHudBorder),
            shadowElevation = 0.dp,
        ) {
            Box(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = PhotoViewerHudOnSurface,
                )
            }
        }
    }
}

@Composable
private fun OverlayBottomBar(
    item: PhotoViewItem,
    onEdit: ((PhotoViewItem) -> Unit)?,
    onDownload: (PhotoViewItem) -> Unit,
    onShare: (PhotoViewItem) -> Unit,
    onOpenThread: (() -> Unit)?,
    onSaveAll: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val navBarBottom = with(LocalDensity.current) {
        WindowInsets.navigationBars.getBottom(this).toDp()
    }
    val bottomPadding = computeFloatingDockBottomPadding(navBarBottom = navBarBottom)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = bottomPadding),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (!item.author.isNullOrEmpty() || !item.text.isNullOrEmpty()) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(M3ERadius.Card),
                color = PhotoViewerHudSurface,
                contentColor = PhotoViewerHudOnSurface,
                border = BorderStroke(1.dp, PhotoViewerHudBorder),
                shadowElevation = 0.dp,
            ) {
                Column(
                    modifier = Modifier
                        .padding(14.dp)
                        .animateContentSize(),
                ) {
                    if (!item.author.isNullOrEmpty()) {
                        Text(
                            text = item.author,
                            overflow = TextOverflow.MiddleEllipsis,
                            maxLines = 1,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = PhotoViewerHudAccent,
                        )
                    }
                    if (!item.text.isNullOrEmpty()) {
                        Text(
                            text = item.text,
                            modifier = Modifier.padding(top = 6.dp),
                            overflow = TextOverflow.Ellipsis,
                            maxLines = 3,
                            style = MaterialTheme.typography.bodyMedium,
                            color = PhotoViewerHudOnSurfaceVariant,
                        )
                    }
                }
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Surface(
                modifier = Modifier.height(PhotoViewerActionHeight),
                shape = CircleShape,
                color = PhotoViewerHudSurface,
                contentColor = PhotoViewerHudOnSurface,
                border = BorderStroke(1.dp, PhotoViewerHudBorder),
                shadowElevation = 0.dp,
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    if (onSaveAll != null) {
                        IconButton(onClick = onSaveAll) {
                            Icon(
                                imageVector = Icons.Rounded.SaveAlt,
                                contentDescription = stringResource(R.string.save_all_thread_images),
                                tint = PhotoViewerHudOnSurface,
                            )
                        }
                    }
                    if (onEdit != null) {
                        IconButton(onClick = { onEdit(item) }) {
                            Icon(
                                imageVector = Icons.Rounded.Edit,
                                contentDescription = stringResource(R.string.btn_edit),
                                tint = PhotoViewerHudOnSurface,
                            )
                        }
                    }
                    IconButton(onClick = { onDownload(item) }) {
                        Icon(
                            imageVector = Icons.Rounded.FileDownload,
                            contentDescription = stringResource(CoreUiR.string.core_ui_btn_download),
                            tint = PhotoViewerHudOnSurface,
                        )
                    }
                    IconButton(onClick = { onShare(item) }) {
                        Icon(
                            imageVector = Icons.Rounded.Share,
                            contentDescription = stringResource(R.string.title_share_pic),
                            tint = PhotoViewerHudOnSurface,
                        )
                    }
                }
            }

            if (onOpenThread != null) {
                Surface(
                    onClick = onOpenThread,
                    modifier = Modifier.height(PhotoViewerActionHeight),
                    shape = CircleShape,
                    color = PhotoViewerHudAccentContainer,
                    contentColor = PhotoViewerHudOnAccentContainer,
                    border = BorderStroke(1.dp, PhotoViewerHudAccentBorder),
                    shadowElevation = 0.dp,
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 18.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                            tint = PhotoViewerHudOnAccentContainer,
                        )
                        Text(
                            text = stringResource(id = R.string.btn_go_to_floor),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = PhotoViewerHudOnAccentContainer,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

private fun PicPageBean.PicBean.toOverlayPhotoItem(): PhotoViewItem {
    val originSize = img.original.size.toIntOrNull() ?: 0
    return PhotoViewItem(
        picId = img.original.id,
        originUrl = img.bestQualitySrc,
        overallIndex = overAllIndex.toInt(),
        postId = postId?.toLongOrNull() ?: 0,
        author = userName.takeUnless { it.isNullOrEmpty() },
        text = descr.joinToString("") { part -> part.text }.trim().takeIf(String::isNotEmpty),
        isSubsampling = SubsamplingGeometry.shouldSubsample(
            isGif = img.isGif,
            isLongPic = img.original.isLongPic(),
            originByteSize = originSize,
        ),
    )
}

private fun Uri.toOverlayPhotoEditIntent(context: Context, title: String): Intent {
    val editIntent = Intent(Intent.ACTION_EDIT).apply {
        setDataAndType(this@toOverlayPhotoEditIntent, "image/*")
        flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
    }
    val chooserIntent = Intent.createChooser(editIntent, title)
    val excludedEditors = context.queryPhotoEditors().filter { it.packageName in ExcludedEditors }
    if (excludedEditors.isNotEmpty()) {
        chooserIntent.putExtra(Intent.EXTRA_EXCLUDE_COMPONENTS, excludedEditors.toTypedArray())
    }
    return chooserIntent
}
