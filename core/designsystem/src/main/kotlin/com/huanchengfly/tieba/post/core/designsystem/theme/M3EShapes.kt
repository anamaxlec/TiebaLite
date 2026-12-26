package com.huanchengfly.tieba.post.core.designsystem.theme

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.Stable
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Material 3 Expressive (M3E) corner radius constants for TiebaLite-M3E.
 *
 * Keeps grouped lists, cards, sheets, dialogs and floating controls visually cohesive
 * with Android 16 Pixel M3E geometry.
 */
object M3ERadius {
    val None: Dp = 0.dp
    val GroupInner: Dp = 4.dp
    val ExtraSmall: Dp = 8.dp
    val Small: Dp = 12.dp
    val Medium: Dp = 16.dp
    val Media: Dp = 16.dp
    val Card: Dp = 20.dp
    val GroupOuter: Dp = 22.dp
    val Large: Dp = 24.dp
    val Dialog: Dp = 28.dp
    val Sheet: Dp = 28.dp
    val Pill: Shape = CircleShape
}

/**
 * Global Material 3 Expressive [Shapes] scale installed by [TiebaLiteTheme] and [MainActivityV2].
 */
val M3EShapes = Shapes(
    extraSmall = RoundedCornerShape(M3ERadius.ExtraSmall),
    small = RoundedCornerShape(M3ERadius.Small),
    medium = RoundedCornerShape(M3ERadius.Medium),
    large = RoundedCornerShape(M3ERadius.Large),
    extraLarge = RoundedCornerShape(M3ERadius.Dialog),
)

/**
 * Structural position of an item inside a Pixel-style M3E grouped list or card stack.
 */
@Immutable
enum class M3EGroupPosition {
    Single,
    Top,
    Middle,
    Bottom;

    companion object {
        @Stable
        fun of(index: Int, count: Int): M3EGroupPosition = when {
            count <= 1 -> Single
            index <= 0 -> Top
            index >= count - 1 -> Bottom
            else -> Middle
        }
    }
}

/**
 * Returns the expressive rounded shape for a grouped item at [position].
 */
@Stable
fun m3eGroupedShape(
    position: M3EGroupPosition,
    outerRadius: Dp = M3ERadius.GroupOuter,
    innerRadius: Dp = M3ERadius.GroupInner,
): RoundedCornerShape = when (position) {
    M3EGroupPosition.Single -> RoundedCornerShape(outerRadius)
    M3EGroupPosition.Top -> RoundedCornerShape(
        topStart = outerRadius,
        topEnd = outerRadius,
        bottomStart = innerRadius,
        bottomEnd = innerRadius,
    )
    M3EGroupPosition.Middle -> RoundedCornerShape(innerRadius)
    M3EGroupPosition.Bottom -> RoundedCornerShape(
        topStart = innerRadius,
        topEnd = innerRadius,
        bottomStart = outerRadius,
        bottomEnd = outerRadius,
    )
}

@Stable
fun m3eGroupedShape(
    index: Int,
    count: Int,
    outerRadius: Dp = M3ERadius.GroupOuter,
    innerRadius: Dp = M3ERadius.GroupInner,
): RoundedCornerShape = m3eGroupedShape(
    position = M3EGroupPosition.of(index = index, count = count),
    outerRadius = outerRadius,
    innerRadius = innerRadius,
)
