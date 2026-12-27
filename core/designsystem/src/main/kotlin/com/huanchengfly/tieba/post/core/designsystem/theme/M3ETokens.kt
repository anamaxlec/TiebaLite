package com.huanchengfly.tieba.post.core.designsystem.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.runtime.Stable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.huanchengfly.tieba.post.core.designsystem.util.isDarkScheme

/**
 * Consistent M3E spacing tokens across all screens.
 */
object M3ESpacing {
    val GroupItemGap: Dp = 2.dp
    val Xs: Dp = 4.dp
    val Sm: Dp = 8.dp
    val Md: Dp = 12.dp
    val Lg: Dp = 16.dp
    val Xl: Dp = 20.dp
    val Xxl: Dp = 24.dp

    val ScreenHorizontal: Dp = 16.dp
    val SectionGap: Dp = 16.dp
    val CardPadding: Dp = 16.dp
    val ListItemVertical: Dp = 12.dp
}

/**
 * Computes the effective bottom padding from the bottom edge of the screen for floating
 * bottom docks, contextual capsule bars, and the bottom search capsule.
 *
 * - Gesture-bar devices (e.g. `navBarBottom = 24.dp`): `24.dp + 10.dp = 34.dp`.
 * - Gestureless full-screen devices (`navBarBottom = 0.dp` or `< 16.dp`): lifted to `26.dp`.
 */
fun computeFloatingDockBottomPadding(
    navBarBottom: Dp,
    standardExtra: Dp = 10.dp,
    gesturelessFloor: Dp = 26.dp,
): Dp = maxOf(navBarBottom + standardExtra, gesturelessFloor)

/**
 * Dimensional metrics for floating bars, FABs and edge-to-edge bottom clearance.
 */
object M3EMetrics {
    val FloatingDockStandardBottomExtra: Dp = 10.dp
    val FloatingDockGesturelessBottomFloor: Dp = 26.dp

    /** Floating dock height when labels are shown (companion FAB is 10dp smaller for optical balance). */
    val FloatingDockHeight: Dp = 64.dp
    val FloatingDockLabeledFabSize: Dp = 54.dp

    /** Default icon-only floating dock height: sleek 56dp capsule paired with a 50dp optical-balance FAB (6dp smaller). */
    val FloatingDockCompactHeight: Dp = 56.dp
    val FloatingDockCompactFabSize: Dp = 50.dp
    val FloatingDockIndicatorHeight: Dp = 48.dp
    val FloatingFabSize: Dp = 56.dp
    val FloatingDockToFabGap: Dp = 10.dp
    val FloatingDockHorizontalMargin: Dp = 16.dp
    val FloatingDockBottomMargin: Dp = 10.dp

    /** Contextual status capsule (Forum / Thread / SubPosts bottom bar): 54dp capsule + 48dp FAB (6dp smaller). */
    val ContextualCapsuleHeight: Dp = 54.dp
    val ContextualCapsuleBottomMargin: Dp = 10.dp
    val ContextualPrimaryActionSize: Dp = 48.dp

    val FloatingToolbarHeight: Dp = 48.dp
    val FloatingToolbarBottomMargin: Dp = 10.dp

    /**
     * Base scrollable clearance above system navigation bar insets (before gestureless floor lift)
     * so the last list item always clears the floating nav dock comfortably without visual clipping.
     */
    val FloatingDockBottomClearance: Dp = FloatingDockCompactHeight + FloatingDockBottomMargin + 16.dp

    /**
     * Base scrollable clearance above system navigation bar insets (before gestureless floor lift)
     * for inner pages using [com.huanchengfly.tieba.post.core.designsystem.component.M3EContextualCapsuleBar].
     */
    val FloatingToolbarBottomClearance: Dp = ContextualCapsuleHeight + FloatingToolbarBottomMargin + 16.dp

    /**
     * Base bottom offset for Snackbars when a floating dock or floating toolbar is visible
     * (pair with `rememberFloatingSnackbarBottomOffset` on gestureless devices).
     */
    val FloatingSnackbarBottomOffset: Dp = FloatingDockCompactHeight + FloatingDockBottomMargin + 10.dp
}

/**
 * Restrained elevation tokens. M3E establishes depth primarily via tonal surface container steps
 * rather than heavy drop shadows or harsh dividers.
 */
object M3EElevation {
    val Flat: Dp = 0.dp
    val Card: Dp = 0.dp
    val Sheet: Dp = 0.dp
    val FloatingBar: Dp = 0.dp
    val FloatingFab: Dp = 0.dp
    val Dialog: Dp = 6.dp
}

/**
 * Semantic surface container hierarchy roles.
 * Prefer these roles over hardcoded colors or hairline dividers.
 */
/**
 * Feed-level outer horizontal inset: 4.dp gives Flare-like ~97% card width on phones.
 */
object M3EFeedTokens {
    val OuterHorizontalPadding: Dp = 4.dp
    val CardVerticalGap: Dp = 3.dp
    val CardOuterRadius: Dp = 14.dp
    val CardInnerRadius: Dp = 4.dp
    val CardSingleRadius: Dp = 12.dp
    val CardContentHorizontal: Dp = 12.dp
    val CardContentVertical: Dp = 11.dp

    /** Card outer horizontal inset is always Flare 4.dp (independent of content-indent preference). */
    fun outerHorizontalPadding(fullWidthContent: Boolean): Dp = OuterHorizontalPadding

    /** Card vertical cadence is always the compact Flare 3.dp. */
    fun cardVerticalGap(fullWidthContent: Boolean): Dp = CardVerticalGap

    /** Card container shape is always the Flare rounded group shape (never 0.dp square corners). */
    fun cardShape(position: M3EGroupPosition, fullWidthContent: Boolean): androidx.compose.ui.graphics.Shape =
        m3eFeedItemShape(position)

    /** Extra start indent applied to body/media/action rows when fullWidthContent == false. */
    val IndentedContentStartPadding: Dp = 42.dp // 32.dp FeedCard avatar + 10.dp gap

    fun contentStartIndent(fullWidthContent: Boolean, avatarWidth: Dp = IndentedContentStartPadding - 10.dp, avatarGap: Dp = 10.dp): Dp =
        if (fullWidthContent) 0.dp else avatarWidth + avatarGap
}

@Stable
val ColorScheme.m3ePageCanvas: Color
    get() = if (isDarkScheme) background else surfaceContainerLow

@Stable
val ColorScheme.m3eCardContainer: Color
    get() = if (isDarkScheme) surfaceContainerLow else surfaceContainerLowest

@Stable
val ColorScheme.m3eGroupedItemContainer: Color
    get() = surfaceContainer

@Stable
val ColorScheme.m3eFloatingContainer: Color
    get() = surfaceContainerHigh

@Stable
val ColorScheme.m3eElevatedContainer: Color
    get() = surfaceContainerHighest

@Stable
val ColorScheme.m3eFloatingBorder: Color
    get() = outlineVariant.copy(alpha = 0.42f)

@Stable
val ColorScheme.m3eSubtleOutline: Color
    get() = outlineVariant.copy(alpha = 0.32f)
