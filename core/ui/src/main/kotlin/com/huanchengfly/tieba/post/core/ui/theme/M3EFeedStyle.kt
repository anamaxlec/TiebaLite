package com.huanchengfly.tieba.post.core.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import com.huanchengfly.tieba.post.core.designsystem.theme.M3EFeedTokens
import com.huanchengfly.tieba.post.core.designsystem.theme.M3EGroupPosition
import com.huanchengfly.tieba.post.core.designsystem.theme.m3eFeedItemShape
import com.huanchengfly.tieba.post.core.ui.context.LocalUISettings

/** Live feed card outer horizontal margin driven by [LocalUISettings] `fullWidthCard`. */
val m3eFeedOuterHorizontalPadding: Dp
    @Composable @ReadOnlyComposable
    get() = M3EFeedTokens.outerHorizontalPadding(LocalUISettings.current.fullWidthCard)

/** Live feed card vertical cadence (3.dp Flare vs 2.dp full-width). */
val m3eFeedCardVerticalGap: Dp
    @Composable @ReadOnlyComposable
    get() = M3EFeedTokens.cardVerticalGap(LocalUISettings.current.fullWidthCard)

/** Live feed card shape: Flare rounded corners or RectangleShape when full-width is enabled. */
@Composable
@ReadOnlyComposable
fun m3eFeedCardShape(position: M3EGroupPosition): Shape =
    m3eFeedItemShape(position, LocalUISettings.current.fullWidthCard)

@Composable
@ReadOnlyComposable
fun m3eFeedCardShapeOf(index: Int, count: Int): Shape =
    m3eFeedCardShape(M3EGroupPosition.of(index, count))
