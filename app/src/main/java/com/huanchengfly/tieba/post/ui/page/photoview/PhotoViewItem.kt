package com.huanchengfly.tieba.post.ui.page.photoview

import androidx.compose.runtime.Immutable
import com.huanchengfly.tieba.post.core.data.model.PicItem

/**
 * Pure UI model rendered by the in-window Compose [PhotoViewerOverlay].
 *
 * [isSubsampling] marks very large / long screenshots that must be decoded on demand through
 * [SubsamplingGeometry] tiles instead of allocating a single full-resolution bitmap.
 */
@Immutable
data class PhotoViewItem(
    val picId: String,
    val originUrl: String,
    val overallIndex: Int,
    val postId: Long = 0,
    val author: String? = null,
    val text: String? = null,
    val isSubsampling: Boolean = false,
) {
    constructor(item: PicItem, overallIndex: Int) : this(
        picId = item.picId,
        originUrl = item.originUrl,
        overallIndex = overallIndex,
        postId = item.postId ?: 0,
        isSubsampling = SubsamplingGeometry.shouldSubsample(
            isGif = item.isGif,
            isLongPic = item.isLongPic,
            originByteSize = item.originSize,
        ),
    )
}
