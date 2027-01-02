package com.huanchengfly.tieba.post.core.designsystem.component

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.huanchengfly.tieba.post.core.designsystem.icon.TbIcons

/** Default optical size of the unified M3E dropdown triangle. */
val M3EDropdownTriangleDefaultSize: Dp = 20.dp

/** Shared expressive spring for the 0° ↔ 180° dropdown triangle flip. */
private const val TriangleRotationDamping = 0.62f
private const val TriangleRotationStiffness = 500f

/** Pure target rotation for the unified dropdown triangle: 0° collapsed → 180° expanded. */
fun dropdownTriangleRotationTarget(expanded: Boolean): Float = if (expanded) 180f else 0f

/**
 * Unified M3E dropdown / expand-collapse triangle.
 *
 * Renders [TbIcons.DropdownTriangle] (a plump rounded solid triangle) and smoothly flips it
 * 180° with an expressive spring whenever [expanded] changes. Automatically respects
 * [rememberM3EReduceMotion]: rotation snaps instantly with no bounce when reduced motion is on.
 *
 * Use this everywhere a menu opens downward or a section expands/collapses; do not use it for
 * directional navigation arrows (back-to-top, jump-to-previous-floor, etc.).
 */
@Composable
fun M3EDropdownTriangleIcon(
    expanded: Boolean,
    modifier: Modifier = Modifier,
    contentDescription: String? = null,
    tint: Color = LocalContentColor.current,
    size: Dp = M3EDropdownTriangleDefaultSize,
) {
    val reduceMotion = rememberM3EReduceMotion()
    val rotation by animateFloatAsState(
        targetValue = dropdownTriangleRotationTarget(expanded),
        animationSpec = if (reduceMotion) {
            snap()
        } else {
            spring(
                dampingRatio = TriangleRotationDamping,
                stiffness = TriangleRotationStiffness,
            )
        },
        label = "M3EDropdownTriangleRotation",
    )
    Icon(
        imageVector = TbIcons.DropdownTriangle,
        contentDescription = contentDescription,
        tint = tint,
        modifier = modifier
            .size(size)
            .graphicsLayer { rotationZ = rotation },
    )
}
