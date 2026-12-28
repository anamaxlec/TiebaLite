package com.huanchengfly.tieba.post.core.ui.photoview

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.memory.MemoryCache
import com.huanchengfly.tieba.post.core.data.model.PhotoViewData
import com.huanchengfly.tieba.post.core.data.model.PicItem

/**
 * Geometry and cache metadata captured from the tapped thumbnail in window coordinates,
 * enabling 120Hz pixel-matched in-place zoom-open and zoom-dismiss animations.
 */
@Immutable
data class PhotoLaunchSource(
    val boundsInWindow: Rect,
    val cornerRadiusDp: Dp = 12.dp,
    val isCircle: Boolean = false,
    val thumbnailUrl: String? = null,
    val memoryCacheKey: MemoryCache.Key? = null,
    val aspectRatio: Float? = null,
    val sourceKey: String? = null,
)

/**
 * Active request rendered by the root in-window `PhotoViewerOverlay`.
 */
@Immutable
data class PhotoViewerRequest(
    val id: Long,
    val data: PhotoViewData,
    val source: PhotoLaunchSource? = null,
)

/**
 * Lightweight controller hosted at `MainActivityV2`'s root Compose layer so any screen can open
 * the in-window `PhotoViewerOverlay` directly without launching a separate Activity.
 */
@Stable
class PhotoViewerController {
    private var nextId = 1L

    var request: PhotoViewerRequest? by mutableStateOf(null)
        private set

    var activeSourceKey: String? by mutableStateOf(null)
        private set

    var activePageIndex: Int by mutableIntStateOf(0)
        private set

    var requestVersion: Long by mutableLongStateOf(0L)
        private set

    /**
     * Live thumbnail registry keyed by picture ID / URL (for multi-image swipe-then-dismiss
     * zoom-back to the corresponding thumbnail). Cleared automatically on disposal.
     */
    private val thumbnailSources = mutableStateMapOf<String, PhotoLaunchSource>()

    val isOpen: Boolean get() = request != null

    fun open(data: PhotoViewData, source: PhotoLaunchSource? = null) {
        val id = nextId++
        activePageIndex = data.index.coerceAtLeast(0)
        activeSourceKey = source?.sourceKey
        requestVersion = id
        request = PhotoViewerRequest(id = id, data = data, source = source)
    }

    fun openSinglePhoto(url: String, picId: String, source: PhotoLaunchSource? = null) {
        if (url.isBlank()) return
        val data = PhotoViewData(
            data = null,
            picItems = listOf(PicItem(picId = picId, picIndex = 1, originUrl = url)),
            index = 0,
        )
        open(data = data, source = source)
    }

    fun updateActivePage(index: Int, sourceKeyForPage: String? = null) {
        activePageIndex = index
        if (sourceKeyForPage != null) {
            activeSourceKey = sourceKeyForPage
        }
    }

    fun registerThumbnailSource(key: String, source: PhotoLaunchSource) {
        thumbnailSources[key] = source
    }

    fun unregisterThumbnailSource(key: String) {
        thumbnailSources.remove(key)
    }

    fun lookupThumbnailSource(key: String?): PhotoLaunchSource? =
        if (key.isNullOrEmpty()) null else thumbnailSources[key]

    fun clearSourceMask() {
        activeSourceKey = null
    }

    fun dismissComplete(requestId: Long) {
        if (request?.id == requestId) {
            request = null
            activeSourceKey = null
        }
    }
}

val LocalPhotoViewerController = staticCompositionLocalOf<PhotoViewerController?> { null }

@Composable
fun rememberPhotoViewerController(): PhotoViewerController = remember {
    PhotoViewerController()
}
