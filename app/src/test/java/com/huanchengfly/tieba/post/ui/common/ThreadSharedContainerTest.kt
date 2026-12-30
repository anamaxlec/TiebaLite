package com.huanchengfly.tieba.post.ui.common

import com.huanchengfly.tieba.post.core.network.model.protos.Media
import com.huanchengfly.tieba.post.ui.models.Author
import com.huanchengfly.tieba.post.ui.models.SimpleForum
import com.huanchengfly.tieba.post.ui.models.ThreadItem
import com.huanchengfly.tieba.post.ui.page.ThreadPreview
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ThreadSharedContainerTest {

    private fun sampleThread() = ThreadItem(
        id = 12345L,
        firstPostId = 99L,
        author = Author(id = 777L, name = "楼主小明", avatarUrl = "http://avatar.example/777.png"),
        // Same format produced by buildThreadContent(title, abstractText): "$title\n$abstract"
        content = androidx.compose.ui.text.AnnotatedString("影之刃最终boss战体验如何\n今天刚通关，这左殇做的好烂，一阶段还行二阶段黄金甲太页游了"),
        title = "影之刃最终boss战体验如何",
        lastTimeMill = 1_700_000_000_000L,
        medias = listOf(
            Media(width = 1080, height = 720, srcPic = "http://pic.example/medium.jpg", bigPic = "http://pic.example/thumb.jpg")
        ),
        simpleForum = SimpleForum(707597L, "steam", "http://forum.example/avatar.jpg"),
    )

    @Test
    fun threadPreviewFromThreadMapsTitleAuthorAbstractImageAndForum() {
        val thread = sampleThread()
        val preview = ThreadPreview.fromThread(
            thread = thread,
            replyTime = "10分钟前",
            cardKey = "thread_card_container_12345",
        )
        assertEquals("影之刃最终boss战体验如何", preview.title)
        assertEquals("楼主小明", preview.authorName)
        assertEquals("http://avatar.example/777.png", preview.avatarUrl)
        assertEquals("10分钟前", preview.replyTime)
        assertTrue(preview.abstractText!!.contains("今天刚通关"))
        assertFalse("abstract must NOT duplicate title line", preview.abstractText!!.contains("影之刃最终boss战体验如何"))
        assertTrue(preview.firstImageUrl!!.contains("medium.jpg"))
        assertEquals(1080, preview.firstImageWidth)
        assertEquals(720, preview.firstImageHeight)
        assertEquals("steam", preview.forumName)
        assertEquals("http://forum.example/avatar.jpg", preview.forumAvatarUrl)
        assertEquals("thread_card_container_12345", preview.cardKey)
        assertTrue(preview.hasRichContent)
    }

    @Test
    fun previewExtractAbstractHandlesMissingAbstractAndTitleOnlyCases() {
        assertEquals("正文摘要", ThreadPreview.extractAbstract("标题A\n正文摘要", "标题A"))
        assertEquals("正文摘要", ThreadPreview.extractAbstract("标题A正文摘要".let { "标题A\n正文摘要" }, "标题A"))
        assertNull(ThreadPreview.extractAbstract("只有标题", "只有标题"))
        assertNull(ThreadPreview.extractAbstract("   ", "标题"))
        assertNull(ThreadPreview.extractAbstract(null, "标题"))
        assertEquals("没有标题分隔的摘要", ThreadPreview.extractAbstract("没有标题分隔的摘要", "完全不同的标题"))
    }

    @Test
    fun previewWithoutMediaOrForumDegradesGracefully() {
        val thread = ThreadItem(
            id = 9L,
            author = Author(1L, "作者", ""),
            title = "纯文本帖",
            content = null,
            lastTimeMill = 0L,
            simpleForum = SimpleForum(0L, "test吧", null),
        )
        val pv = ThreadPreview.fromThread(thread)
        assertEquals("纯文本帖", pv.title)
        assertNull(pv.abstractText)
        assertNull(pv.firstImageUrl)
        assertNull(pv.forumAvatarUrl)
        assertTrue(pv.hasRichContent) // title alone is rich enough to avoid empty screen
    }

    @Test
    fun uniqueInstanceGateOnlyActivatesExactMatchingCardKey() {
        val active = "thread_card_container_100"
        assertEquals(active, ThreadSharedContainerGeometry.resolveSharedCardKey(active, active))
        assertNull(ThreadSharedContainerGeometry.resolveSharedCardKey("thread_card_container_101", active))
        assertNull(ThreadSharedContainerGeometry.resolveSharedCardKey(active, null))
        assertNull(ThreadSharedContainerGeometry.resolveSharedCardKey(null, active))
        assertNull(ThreadSharedContainerGeometry.resolveSharedCardKey("", ""))
        assertNull(ThreadSharedContainerGeometry.resolveSharedCardKey(active, active, hasPreviewOrTarget = false))
        // Bidirectional container transform stays active on edge-swipe back too so everyday swipe-back
        // collapses cleanly back into the originating FeedCard.
        assertEquals(
            active,
            ThreadSharedContainerGeometry.resolveSharedCardKey(active, active, predictiveBackActive = true),
        )
    }

    @Test
    fun avatarGateBindsOnlyActiveAvatarKey() {
        val avatarKey = "thread_card_container_100_avatar"
        assertEquals(avatarKey, ThreadSharedContainerGeometry.resolveSharedAvatarKey(avatarKey, avatarKey))
        assertNull(ThreadSharedContainerGeometry.resolveSharedAvatarKey("other_avatar", avatarKey))
        assertNull(ThreadSharedContainerGeometry.resolveSharedAvatarKey(avatarKey, null))
        assertNull(ThreadSharedContainerGeometry.resolveSharedAvatarKey(null, avatarKey))
    }

    @Test
    fun overlayCornerRadiusInterpolatesFromCardCornerToSquarePage() {
        assertEquals(20f, ThreadSharedContainerGeometry.overlayCornerRadiusDp(0f), 1e-4f)
        assertEquals(0f, ThreadSharedContainerGeometry.overlayCornerRadiusDp(1f), 1e-4f)
        val mid = ThreadSharedContainerGeometry.overlayCornerRadiusDp(0.5f)
        assertTrue(mid in 0.1f..20f)
        // Monotonic decrease from 0 -> 1
        var prev = 20f
        for (i in 1..10) {
            val r = ThreadSharedContainerGeometry.overlayCornerRadiusDp(i / 10f)
            assertTrue(r <= prev + 1e-5f)
            prev = r
        }
    }

    @Test
    fun aspectProgressEstimationMapsCardAspectToPageAspect() {
        assertEquals(1f, ThreadSharedContainerGeometry.estimateAspectProgress(0f, 100f))
        assertEquals(0f, ThreadSharedContainerGeometry.estimateAspectProgress(420f, 300f), 1e-4f)
        assertEquals(0f, ThreadSharedContainerGeometry.estimateAspectProgress(1032f, 1000f), 1e-4f)
        assertEquals(1f, ThreadSharedContainerGeometry.estimateAspectProgress(450f, 1000f), 1e-4f)
    }

    @Test
    fun predictiveSeekProgressRemainsLinearAndBounded() {
        val total = 320_000_000L
        assertEquals(0f, predictiveSeekProgress(0L, total))
        assertEquals(0.25f, predictiveSeekProgress(total / 4, total), 1e-5f)
        assertEquals(0.5f, predictiveSeekProgress(total / 2, total), 1e-5f)
        assertEquals(0.75f, predictiveSeekProgress(total * 3 / 4, total), 1e-5f)
        assertEquals(1f, predictiveSeekProgress(total, total))
        assertEquals(0f, predictiveSeekProgress(100L, 0L))
        assertEquals(1f, predictiveSeekProgress(total * 2, total))
        assertEquals(0f, predictiveSeekProgress(-10L, total))
    }

    @Test
    fun threadPreviewSerializationRoundTripPreservesAllFields() {
        val preview = ThreadPreview(
            title = "标题",
            authorName = "作者",
            avatarUrl = "https://a/1.png",
            replyTime = "刚刚",
            abstractText = "摘要正文",
            firstImageUrl = "https://p/1.jpg",
            firstImageWidth = 1080,
            firstImageHeight = 720,
            forumName = "steam",
            forumAvatarUrl = "https://f/1.png",
            cardKey = "thread_card_container_42",
        )
        val json = kotlinx.serialization.json.Json.encodeToString(ThreadPreview.serializer(), preview)
        val decoded = kotlinx.serialization.json.Json.decodeFromString(ThreadPreview.serializer(), json)
        assertEquals(preview, decoded)
        // Default null preview is serializable and decodes as null field
        val minimal = ThreadPreview()
        val minimalDecoded = kotlinx.serialization.json.Json.decodeFromString(
            ThreadPreview.serializer(),
            kotlinx.serialization.json.Json.encodeToString(ThreadPreview.serializer(), minimal),
        )
        assertNotNull(minimalDecoded)
        assertNull(minimalDecoded.title)
    }

    @Test
    fun previewImageUrlResolutionMatchesImageLoadPolicyPurely() {
        val src = "https://tiebapic.baidu.com/forum/src.jpg"
        val small = "https://tiebapic.baidu.com/forum/thumb.jpg"
        assertEquals(src, ThreadPreview.resolvePreviewImageUrl(src, small, loadType = 0, isMeteredNetwork = false))
        assertEquals(small, ThreadPreview.resolvePreviewImageUrl(src, small, loadType = 0, isMeteredNetwork = true))
        assertEquals(small, ThreadPreview.resolvePreviewImageUrl(src, small, loadType = 1, isMeteredNetwork = false))
        assertEquals(src, ThreadPreview.resolvePreviewImageUrl(src, small, loadType = 2, isMeteredNetwork = true))
        assertEquals(small, ThreadPreview.resolvePreviewImageUrl("", small, loadType = 0, isMeteredNetwork = false))
    }

    @Test
    fun sharedBoundsGeometryDurationDirectCrossDissolveAndOverlayDefaultsAreM3E() {
        val spec = ThreadSharedContainerGeometry.ThreadBoundsTransform.createAnimationSpec(
            androidx.compose.ui.geometry.Rect(0f, 0f, 100f, 80f),
            androidx.compose.ui.geometry.Rect(0f, 0f, 400f, 900f),
        ) as androidx.compose.animation.core.TweenSpec
        assertEquals(ThreadSharedContainerGeometry.CONTAINER_DURATION_MS, spec.durationMillis)
        assertTrue(ThreadSharedContainerGeometry.CONTAINER_DURATION_MS in 260..320)
        // Open invariant: FeedCard fades out immediately (delay == 0, <= 120ms) on top of vivid ThreadPage.
        assertEquals(0, ThreadSharedContainerGeometry.OPEN_CARD_FADE_OUT_DELAY_MS)
        assertTrue(ThreadSharedContainerGeometry.OPEN_CARD_FADE_OUT_DURATION_MS in 70..120)
        // Return invariant: FeedCard (z=5f) fades in (40..125ms) BEFORE ThreadPage inner content fades
        // out (85..145ms) so cardAlpha + pageAlpha >= 1f at every millisecond (zero white wash/void,
        // zero bleed-through replies).
        assertTrue(ThreadSharedContainerGeometry.RETURN_CARD_FADE_IN_DELAY_MS in 30..60)
        assertTrue(ThreadSharedContainerGeometry.RETURN_CARD_FADE_IN_DURATION_MS in 70..105)
        assertTrue(ThreadSharedContainerGeometry.RETURN_PAGE_CONTENT_FADE_DELAY_MS in 70..105)
        assertTrue(ThreadSharedContainerGeometry.RETURN_PAGE_CONTENT_FADE_DURATION_MS in 45..80)
        assertTrue(
            ThreadSharedContainerGeometry.RETURN_PAGE_CONTENT_FADE_DELAY_MS >=
                ThreadSharedContainerGeometry.RETURN_CARD_FADE_IN_DELAY_MS +
                ThreadSharedContainerGeometry.RETURN_CARD_FADE_IN_DURATION_MS / 2,
        )
        assertTrue(
            ThreadSharedContainerGeometry.RETURN_PAGE_CONTENT_FADE_DELAY_MS +
                ThreadSharedContainerGeometry.RETURN_PAGE_CONTENT_FADE_DURATION_MS <
                ThreadSharedContainerGeometry.CONTAINER_DURATION_MS,
        )
        // Dock reveal syncs into final landing tail.
        assertTrue(ThreadSharedContainerGeometry.RETURN_DOCK_REVEAL_DELAY_MS in 160L..240L)
        // Solid ThreadPage backing stays below FeedCard so FeedCard always cross-dissolves cleanly on top.
        assertTrue(ThreadSharedContainerGeometry.CONTAINER_Z_INDEX_IN_OVERLAY > ThreadSharedContainerGeometry.PAGE_Z_INDEX_IN_OVERLAY)
    }

    @Test
    fun homeScrollPersistenceRoundTripsGridPositionsAndKeepsCollapsedPills() {
        val positions = listOf(4 to 312, 0 to 0, 11 to 88)
        val encoded = com.huanchengfly.tieba.post.ui.page.main.home.HomeScrollPersistence.encodePositions(positions)
        val decoded = com.huanchengfly.tieba.post.ui.page.main.home.HomeScrollPersistence.decodePositions(encoded, 3)
        assertEquals(positions, decoded)
        // Negative/truncated inputs clamp cleanly to 0 without throwing.
        assertEquals(
            listOf(0 to 0, 0 to 0, 0 to 0),
            com.huanchengfly.tieba.post.ui.page.main.home.HomeScrollPersistence.decodePositions(listOf(-5), 3),
        )
        // Scrolled feed always restores collapsed pill tray (1f); top-of-list preserves saved fraction.
        assertEquals(
            1f,
            com.huanchengfly.tieba.post.ui.page.main.home.HomeScrollPersistence.resolveRestoredCollapseFraction(
                savedFraction = 0f,
                firstVisibleItemIndex = 3,
                firstVisibleItemScrollOffset = 0,
            ),
            1e-5f,
        )
        assertEquals(
            0f,
            com.huanchengfly.tieba.post.ui.page.main.home.HomeScrollPersistence.resolveRestoredCollapseFraction(
                savedFraction = 0f,
                firstVisibleItemIndex = 0,
                firstVisibleItemScrollOffset = 0,
            ),
            1e-5f,
        )
    }

    @Test
    fun mainFloatingDockHidesDuringDetailPopAndPredictiveBackReturn() {
        assertTrue(
            ThreadSharedContainerGeometry.shouldShowMainFloatingDock(
                isOnMainDestination = true,
                isPredictiveBackActive = false,
                isReturnSettling = false,
            )
        )
        assertFalse(
            ThreadSharedContainerGeometry.shouldShowMainFloatingDock(
                isOnMainDestination = false,
                isPredictiveBackActive = false,
                isReturnSettling = false,
            )
        )
        assertFalse(
            ThreadSharedContainerGeometry.shouldShowMainFloatingDock(
                isOnMainDestination = true,
                isPredictiveBackActive = true,
                isReturnSettling = false,
            )
        )
        assertFalse(
            ThreadSharedContainerGeometry.shouldShowMainFloatingDock(
                isOnMainDestination = true,
                isPredictiveBackActive = false,
                isReturnSettling = true,
            )
        )
    }

    @Test
    fun threadSharedKeySurvivesThreadStayAndClearsAfterReturnSettles() {
        // Stays alive during entire ThreadPage stay (even when transition is idle after 4.5s+ load).
        assertTrue(
            ThreadSharedContainerGeometry.shouldKeepThreadSharedKey(
                isOnThreadDestination = true,
                isSharedTransitionActive = true,
            )
        )
        assertTrue(
            ThreadSharedContainerGeometry.shouldKeepThreadSharedKey(
                isOnThreadDestination = true,
                isSharedTransitionActive = false,
            )
        )
        // Stays alive while leaving ThreadPage until sharedBounds / predictive back finishes.
        assertTrue(
            ThreadSharedContainerGeometry.shouldKeepThreadSharedKey(
                isOnThreadDestination = false,
                isSharedTransitionActive = true,
            )
        )
        assertTrue(
            ThreadSharedContainerGeometry.shouldKeepThreadSharedKey(
                isOnThreadDestination = false,
                isSharedTransitionActive = false,
                isPredictiveBackActive = true,
            )
        )
        // Clears cleanly once back on feed and all return transitions are idle.
        assertFalse(
            ThreadSharedContainerGeometry.shouldKeepThreadSharedKey(
                isOnThreadDestination = false,
                isSharedTransitionActive = false,
                isPredictiveBackActive = false,
            )
        )
    }

    @Test
    fun multiImagePreviewKeepsUrlsWidthsAndHeightsAlignedAcrossBlanksAndDuplicates() {
        val thread = ThreadItem(
            id = 555L,
            author = Author(1L, "多图楼主", ""),
            title = "四图实测",
            content = null,
            lastTimeMill = 0L,
            medias = listOf(
                Media(width = 0, height = 0, srcPic = "", bigPic = "", originPic = ""), // blank skipped
                Media(width = 1200, height = 900, srcPic = "https://img/1.jpg", bigPic = "https://img/1_s.jpg"),
                Media(width = 800, height = 1600, srcPic = "https://img/1.jpg", bigPic = "https://img/1_s.jpg"), // duplicate skipped
                Media(width = 720, height = 1280, srcPic = "https://img/2.jpg", bigPic = "https://img/2_s.jpg"),
                Media(width = 1920, height = 1080, srcPic = "https://img/3.jpg", bigPic = "https://img/3_s.jpg"),
            ),
            simpleForum = SimpleForum(1L, "steam", null),
        )
        val preview = ThreadPreview.fromThread(thread, imageLoadType = 0, isMeteredNetwork = false)
        assertEquals(
            listOf("https://img/1.jpg", "https://img/2.jpg", "https://img/3.jpg"),
            preview.effectiveImageUrls,
        )
        assertEquals(listOf(1200, 720, 1920), preview.imageWidths)
        assertEquals(listOf(900, 1280, 1080), preview.imageHeights)
        assertEquals("https://img/1.jpg", preview.firstImageUrl)
        assertEquals(1200, preview.firstImageWidth)
        assertEquals(900, preview.firstImageHeight)
        // Metered/low-res policy propagates cleanly through imageLoadType = 1.
        val lowRes = ThreadPreview.fromThread(thread, imageLoadType = 1)
        assertEquals(
            listOf("https://img/1_s.jpg", "https://img/2_s.jpg", "https://img/3_s.jpg"),
            lowRes.effectiveImageUrls,
        )
    }

    @Test
    fun resolveImageAspectRatioHandlesMalformedAndExtremeDimensions() {
        assertEquals(1f, ThreadSharedContainerGeometry.resolveImageAspectRatio(0, 0), 1e-4f)
        assertEquals(1.6f, ThreadSharedContainerGeometry.resolveImageAspectRatio(-10, 100, fallback = 1.6f), 1e-4f)
        assertEquals(1.5f, ThreadSharedContainerGeometry.resolveImageAspectRatio(1200, 800), 1e-4f)
        assertEquals(0.05f, ThreadSharedContainerGeometry.resolveImageAspectRatio(1, 1000), 1e-4f)
        assertEquals(20f, ThreadSharedContainerGeometry.resolveImageAspectRatio(1000, 1), 1e-4f)
    }

    @Test
    fun heroCoordinatorBridgesPicCacheKeysAcrossUrlFormsByPicId() {
        val coord = com.huanchengfly.tieba.post.core.ui.animation.HeroTransitionCoordinator()
        val key = coil3.memory.MemoryCache.Key("https://tiebapic.baidu.com/src_abc.jpg#1080x720")
        coord.recordPicCacheKey("https://tiebapic.baidu.com/src_abc.jpg", "abc", key)
        // Lookup by different URL form (bigCdnSrc) sharing the same picId must hit the exact same key.
        assertEquals(key, coord.lookupPicCacheKey("https://tiebapic.baidu.com/big_abc.jpg", "abc"))
        // Lookup by original URL without picId still hits via picIdByUrl bridge.
        assertEquals(key, coord.lookupPicCacheKey("https://tiebapic.baidu.com/src_abc.jpg", null))
        // Different image extension (.webp vs .jpg) and query parameters must still hit by canonical picId.
        assertEquals(key, coord.lookupPicCacheKey("https://tiebapic.baidu.com/forum/pic/item/abc.webp?tbpicau=1", "abc.webp"))
        assertNull(coord.lookupPicCacheKey("https://tiebapic.baidu.com/other.jpg", "xyz"))
    }

    @Test
    fun heroCoordinatorBridgesAvatarCacheKeysAcrossPortraitUrlVariants() {
        val coord = com.huanchengfly.tieba.post.core.ui.animation.HeroTransitionCoordinator()
        val key = coil3.memory.MemoryCache.Key("http://tb.himg.baidu.com/sys/portrait/item/tb.1.abc123?t=1700000000")
        coord.recordAvatarCacheKey(
            "http://tb.himg.baidu.com/sys/portrait/item/tb.1.abc123?t=1700000000",
            key,
        )
        // Different query timestamp, https scheme, portraith path, and bare portrait ID must all hit.
        assertEquals(
            key,
            coord.lookupAvatarCacheKey("http://tb.himg.baidu.com/sys/portrait/item/tb.1.abc123"),
        )
        assertEquals(
            key,
            coord.lookupAvatarCacheKey("https://himg.bdimg.com/sys/portraith/item/tb.1.abc123?t=1799999999"),
        )
        assertEquals(key, coord.lookupAvatarCacheKey("tb.1.abc123"))
        assertNull(coord.lookupAvatarCacheKey("http://tb.himg.baidu.com/sys/portrait/item/tb.1.other"))
    }
}
