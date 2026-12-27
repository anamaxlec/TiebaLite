package com.huanchengfly.tieba.post.core.designsystem.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class M3EFeedTokensTest {
    @Test
    fun feedTokensMatchFlareLikeHighScreenShare() {
        assertEquals(4.dp, M3EFeedTokens.OuterHorizontalPadding)
        assertEquals(3.dp, M3EFeedTokens.CardVerticalGap)
        assertEquals(14.dp, M3EFeedTokens.CardOuterRadius)
        assertEquals(4.dp, M3EFeedTokens.CardInnerRadius)
        assertEquals(12.dp, M3EFeedTokens.CardContentHorizontal)
        assertEquals(11.dp, M3EFeedTokens.CardContentVertical)
    }

    @Test
    fun feedItemShapesUseCompactCorners() {
        val density = Density(1f)
        val size = androidx.compose.ui.geometry.Size(400f, 800f)

        val single = m3eFeedItemShape(M3EGroupPosition.Single)
        assertEquals(12f, single.topStart.toPx(size, density))

        val middle = m3eFeedItemShape(M3EGroupPosition.Middle)
        assertEquals(4f, middle.topStart.toPx(size, density))

        val top = m3eFeedItemShape(M3EGroupPosition.Top)
        assertEquals(14f, top.topStart.toPx(size, density))
        assertEquals(4f, top.bottomStart.toPx(size, density))

        val bottom = m3eFeedItemShape(M3EGroupPosition.Bottom)
        assertEquals(4f, bottom.topStart.toPx(size, density))
        assertEquals(14f, bottom.bottomStart.toPx(size, density))
    }

    @Test
    fun groupedTokensMatchCompactSheetElevation() {
        assertEquals(0.dp, M3EElevation.Sheet)
        assertEquals(0.dp, M3EElevation.Card)
        assertEquals(2.dp, M3ESpacing.GroupItemGap)
        assertTrue(m3eFeedItemShape(M3EGroupPosition.Single) is RoundedCornerShape)
    }

    @Test
    fun cardChromeAlwaysStaysFlare4DpWhileContentIndentToggles() {
        // fullWidthContent = true/false never strips card outer 4.dp margin or rounds corners to 0.
        assertEquals(4.dp, M3EFeedTokens.outerHorizontalPadding(true))
        assertEquals(4.dp, M3EFeedTokens.outerHorizontalPadding(false))
        assertEquals(3.dp, M3EFeedTokens.cardVerticalGap(true))
        assertEquals(3.dp, M3EFeedTokens.cardVerticalGap(false))
        assertTrue(M3EFeedTokens.cardShape(M3EGroupPosition.Single, true) is RoundedCornerShape)
        assertTrue(M3EFeedTokens.cardShape(M3EGroupPosition.Single, false) is RoundedCornerShape)

        // Content indentation: 0.dp when fullWidthContent=true, avatarWidth + gap when false.
        assertEquals(0.dp, M3EFeedTokens.contentStartIndent(true))
        assertEquals(46.dp, M3EFeedTokens.contentStartIndent(false, avatarWidth = 36.dp, avatarGap = 10.dp))
        assertEquals(42.dp, M3EFeedTokens.contentStartIndent(false, avatarWidth = 32.dp, avatarGap = 10.dp))
    }
}
