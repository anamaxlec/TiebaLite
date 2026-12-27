package com.huanchengfly.tieba.post.core.designsystem.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.huanchengfly.tieba.post.core.designsystem.theme.colorscheme.BlueColorScheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class M3EFeedTokensTest {
    @Test
    fun feedTokensMatchFlareLikeHighScreenShare() {
        assertEquals(4.dp, M3EFeedTokens.OuterHorizontalPadding)
        assertTrue(M3EFeedTokens.CardVerticalGap in 2.dp..3.dp)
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
    fun fullWidthTokensDisableMarginsRoundingAndTightenGap() {
        assertEquals(4.dp, M3EFeedTokens.outerHorizontalPadding(false))
        assertEquals(0.dp, M3EFeedTokens.outerHorizontalPadding(true))

        assertEquals(3.dp, M3EFeedTokens.cardVerticalGap(false))
        assertEquals(2.dp, M3EFeedTokens.cardVerticalGap(true))

        val position = M3EGroupPosition.Single
        val defaultShape = M3EFeedTokens.cardShape(position, fullWidth = false)
        assertTrue(defaultShape is RoundedCornerShape)

        val fullShape = M3EFeedTokens.cardShape(position, fullWidth = true)
        assertEquals(RoundedCornerShape(0.dp), fullShape)
        assertEquals(RoundedCornerShape(0.dp), m3eFeedItemShape(position, fullWidth = true))
        assertTrue(m3eFeedItemShape(position, fullWidth = false) is RoundedCornerShape)

        // Inner card content padding stays symmetric 12dp / 11dp in both modes.
        assertEquals(12.dp, M3EFeedTokens.CardContentHorizontal)
        assertEquals(11.dp, M3EFeedTokens.CardContentVertical)
    }
}
