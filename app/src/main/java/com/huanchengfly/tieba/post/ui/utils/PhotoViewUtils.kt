package com.huanchengfly.tieba.post.ui.utils

import com.huanchengfly.tieba.post.core.data.model.LoadPicPageData
import com.huanchengfly.tieba.post.core.data.model.PhotoViewData
import com.huanchengfly.tieba.post.core.data.model.PicItem
import com.huanchengfly.tieba.post.core.network.model.protos.Media
import com.huanchengfly.tieba.post.core.network.model.protos.Post
import com.huanchengfly.tieba.post.ui.common.PicContentRender
import com.huanchengfly.tieba.post.ui.page.photoview.SubsamplingGeometry
import com.huanchengfly.tieba.post.utils.ImageUtil

private fun isGifUrl(url: String): Boolean {
    val path = url.substringBefore('?').substringBefore('#')
    return path.endsWith(".gif", ignoreCase = true)
}

private fun isLongDimensions(width: Int, height: Int): Boolean =
    SubsamplingGeometry.isLongImage(width, height)

private fun PicContentRender.toPicItem(postId: Long, picIndex: Int): PicItem {
    val longPic = isLongPic || dimensions?.let { isLongDimensions(it.width, it.height) } == true
    return PicItem(
        picId = picId,
        picIndex = picIndex,
        originUrl = originUrl,
        postId = postId,
        isGif = isGifUrl(originUrl) || isGifUrl(picUrl),
        isLongPic = longPic,
        originSize = originSize,
    )
}

private fun Media.toPicItem(picIndex: Int): PicItem {
    val longPic = isLongPic == 1 || isLongDimensions(width, height)
    return PicItem(
        picId = ImageUtil.getPicId(originPic),
        picIndex = picIndex,
        originUrl = originPic,
        postId = postId,
        isGif = isGifUrl(originPic) || isGifUrl(bigPic) || isGifUrl(srcPic),
        isLongPic = longPic,
        originSize = originSize,
    )
}

fun getPhotoViewData(
    post: Post,
    content: PicContentRender,
    seeLz: Boolean = false
): PhotoViewData? {
    val fromForum = post.from_forum ?: return null
    return PhotoViewData(
        data = LoadPicPageData(
            forumId = fromForum.id,
            forumName = fromForum.name,
            threadId = post.tid,
            postId = post.id,
            objType = "pb",
            picId = content.picId,
            picIndex = 1,
            seeLz = seeLz,
            originUrl = content.originUrl,
        ),
        picItems = listOf(content.toPicItem(postId = post.id, picIndex = 1))
    )
}

fun getPhotoViewData(
    medias: List<Media>,
    forumId: Long,
    forumName: String,
    threadId: Long,
    index: Int
): PhotoViewData {
    val media = medias[index]
    return PhotoViewData(
        data = LoadPicPageData(
            forumId = forumId,
            forumName = forumName,
            threadId = threadId,
            postId = media.postId,
            seeLz = false,
            objType = "index",
            picId = ImageUtil.getPicId(media.originPic),
            picIndex = index + 1,
            originUrl = media.originPic
        ),
        picItems = medias.mapIndexed { mediaIndex, mediaItem ->
            mediaItem.toPicItem(picIndex = mediaIndex + 1)
        },
        index = index
    )
}
