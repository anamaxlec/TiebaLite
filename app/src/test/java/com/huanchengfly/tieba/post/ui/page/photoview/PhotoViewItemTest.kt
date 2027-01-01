package com.huanchengfly.tieba.post.ui.page.photoview

import androidx.compose.ui.unit.IntSize
import com.huanchengfly.tieba.post.core.data.model.PicItem
import com.huanchengfly.tieba.post.core.network.model.protos.Post
import com.huanchengfly.tieba.post.core.network.model.protos.SimpleForum
import com.huanchengfly.tieba.post.ui.common.PicContentRender
import com.huanchengfly.tieba.post.ui.utils.getPhotoViewData
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PhotoViewItemTest {

    private fun post() = Post(
        id = 11L,
        tid = 22L,
        from_forum = SimpleForum(id = 33L, name = "测试吧"),
    )

    @Test
    fun initialAndMergedItemsSubsampleLongOrLargeNonGifAndNeverGif() {
        val longItem = PicItem(
            picId = "long",
            originUrl = "https://example.com/long.jpg",
            isLongPic = true,
        )
        val largeItem = PicItem(
            picId = "large",
            originUrl = "https://example.com/large.jpg",
            originSize = SubsamplingGeometry.LARGE_IMAGE_BYTES,
        )
        val gifItem = PicItem(
            picId = "gif",
            originUrl = "https://example.com/anim.gif",
            isGif = true,
            isLongPic = true,
            originSize = SubsamplingGeometry.LARGE_IMAGE_BYTES * 3,
        )
        val smallItem = PicItem(
            picId = "small",
            originUrl = "https://example.com/small.jpg",
            originSize = SubsamplingGeometry.LARGE_IMAGE_BYTES - 1,
        )

        // Initial item path (PhotoViewData.picItems -> initialItems).
        val initialItems = listOf(longItem, largeItem, gifItem, smallItem).mapIndexed { idx, item ->
            PhotoViewItem(item = item, overallIndex = idx + 1)
        }
        assertTrue(initialItems[0].isSubsampling)
        assertTrue(initialItems[1].isSubsampling)
        assertFalse(initialItems[2].isSubsampling)
        assertFalse(initialItems[3].isSubsampling)

        // MergedBefore path (local request.data.picItems mapped into the pager).
        val mergedBefore = listOf(longItem, largeItem, gifItem).mapIndexed { idx, item ->
            PhotoViewItem(item, overallIndex = idx + 1)
        }
        assertTrue(mergedBefore[0].isSubsampling)
        assertTrue(mergedBefore[1].isSubsampling)
        assertFalse(mergedBefore[2].isSubsampling)
    }

    @Test
    fun longPicFlagAloneTriggersSubsamplingWithoutDimensionsOrSize() {
        val data = getPhotoViewData(
            post = post(),
            content = PicContentRender(
                picUrl = "https://example.com/long-no-size.jpg",
                originUrl = "https://example.com/long-no-size.jpg",
                originSize = 0,
                dimensions = null,
                picId = "long-flag",
                isLongPic = true,
            ),
        )
        val pic = data!!.picItems.single()
        assertTrue(pic.isLongPic)
        assertFalse(pic.isGif)
        assertTrue(PhotoViewItem(item = pic, overallIndex = 1).isSubsampling)
    }

    @Test
    fun getPhotoViewDataCarriesMetadataFromPicContentRender() {
        val longData = getPhotoViewData(
            post = post(),
            content = PicContentRender(
                picUrl = "https://example.com/long.jpg",
                originUrl = "https://example.com/long.jpg",
                originSize = 1234,
                dimensions = IntSize(1080, 5000),
                picId = "long-id",
            ),
        )
        assertNotNull(longData)
        val longPic = longData!!.picItems.single()
        assertTrue(longPic.isLongPic)
        assertFalse(longPic.isGif)
        assertEquals(1234, longPic.originSize)
        assertTrue(PhotoViewItem(item = longPic, overallIndex = 1).isSubsampling)

        val largeData = getPhotoViewData(
            post = post(),
            content = PicContentRender(
                picUrl = "https://example.com/large.jpg",
                originUrl = "https://example.com/large.jpg",
                originSize = SubsamplingGeometry.LARGE_IMAGE_BYTES,
                dimensions = IntSize(1080, 1080),
                picId = "large-id",
            ),
        )
        val largePic = largeData!!.picItems.single()
        assertFalse(largePic.isLongPic)
        assertEquals(SubsamplingGeometry.LARGE_IMAGE_BYTES, largePic.originSize)
        assertTrue(PhotoViewItem(item = largePic, overallIndex = 1).isSubsampling)

        val gifData = getPhotoViewData(
            post = post(),
            content = PicContentRender(
                picUrl = "https://example.com/anim.gif",
                originUrl = "https://example.com/anim.gif",
                originSize = SubsamplingGeometry.LARGE_IMAGE_BYTES * 2,
                dimensions = IntSize(1000, 8000),
                picId = "gif-id",
            ),
        )
        val gifPic = gifData!!.picItems.single()
        assertTrue(gifPic.isGif)
        assertFalse(PhotoViewItem(item = gifPic, overallIndex = 1).isSubsampling)
    }
}
