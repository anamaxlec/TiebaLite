package com.huanchengfly.tieba.post.core.designsystem.component

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.FloatingToolbarColors
import androidx.compose.material3.FloatingToolbarDefaults
import androidx.compose.material3.FloatingToolbarExitDirection
import androidx.compose.material3.FloatingToolbarScrollBehavior
import androidx.compose.material3.HorizontalFloatingToolbar
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TooltipAnchorPosition
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.rememberTooltipState
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.huanchengfly.tieba.post.core.designsystem.shape.SquircleShape
import com.huanchengfly.tieba.post.core.designsystem.theme.M3EElevation
import com.huanchengfly.tieba.post.core.designsystem.theme.M3EMetrics
import com.huanchengfly.tieba.post.core.designsystem.theme.M3ESpacing
import com.huanchengfly.tieba.post.core.designsystem.theme.m3eFloatingBorder
import com.huanchengfly.tieba.post.core.designsystem.theme.m3eFloatingContainer

/**
 * Creates a default bottom-exiting [FloatingToolbarScrollBehavior] for [M3EFloatingActionToolbar].
 * Attach `Modifier.nestedScroll(scrollBehavior)` to the screen's scrollable container.
 */
@Composable
fun rememberM3EFloatingToolbarScrollBehavior(): FloatingToolbarScrollBehavior =
    FloatingToolbarDefaults.exitAlwaysScrollBehavior(
        exitDirection = FloatingToolbarExitDirection.Bottom,
    )

/**
 * Total bottom padding (navigation bars + floating toolbar height + breathing clearance)
 * for inner screens (ForumPage, ThreadPage, etc.) using [M3EFloatingActionToolbar].
 */
@Composable
fun m3eFloatingToolbarBottomPadding(extra: Dp = 0.dp): Dp {
    val navBarBottom = with(LocalDensity.current) {
        WindowInsets.navigationBars.getBottom(this).toDp()
    }
    return com.huanchengfly.tieba.post.core.designsystem.theme.computeFloatingDockBottomPadding(navBarBottom) +
        M3EMetrics.ContextualCapsuleHeight + 16.dp + extra
}

/**
 * Bottom spacer item for LazyColumn / LazyGrid footers on inner screens with [M3EFloatingActionToolbar].
 */
@Composable
fun M3EFloatingToolbarSpacer(extra: Dp = 0.dp) {
    Spacer(modifier = Modifier.height(m3eFloatingToolbarBottomPadding(extra)))
}

/**
 * Material 3 Expressive inner-page Floating Action Toolbar with optional detached primary FAB.
 *
 * Designed for ForumPage (search/sort/refresh + post FAB), ThreadPage (see-LZ/sort/collect/jump/share + reply FAB),
 * and PhotoViewPage (save/share/jump-floor pill controls).
 *
 * Wraps Material 3 1.5.0 [HorizontalFloatingToolbar] with unified M3E tonal colors, navigation bar
 * inset avoidance, and consistent spacing between toolbar and detached FAB.
 */
@Composable
fun M3EFloatingActionToolbar(
    modifier: Modifier = Modifier,
    expanded: Boolean = true,
    scrollBehavior: FloatingToolbarScrollBehavior? = null,
    vibrant: Boolean = false,
    colors: FloatingToolbarColors = if (vibrant) {
        FloatingToolbarDefaults.vibrantFloatingToolbarColors()
    } else {
        FloatingToolbarDefaults.standardFloatingToolbarColors(
            toolbarContainerColor = MaterialTheme.colorScheme.m3eFloatingContainer,
            toolbarContentColor = MaterialTheme.colorScheme.onSurface,
        )
    },
    contentPadding: PaddingValues = PaddingValues(horizontal = 6.dp),
    floatingActionButton: (@Composable () -> Unit)? = null,
    content: @Composable RowScope.() -> Unit,
) {
    val containerModifier = modifier
        .windowInsetsPadding(WindowInsets.navigationBars)
        .padding(
            horizontal = 12.dp,
            vertical = M3EMetrics.FloatingToolbarBottomMargin,
        )

    if (floatingActionButton != null) {
        HorizontalFloatingToolbar(
            expanded = expanded,
            floatingActionButton = floatingActionButton,
            modifier = containerModifier,
            colors = colors,
            contentPadding = contentPadding,
            scrollBehavior = scrollBehavior,
            expandedShadowElevation = 0.dp,
            collapsedShadowElevation = 0.dp,
            content = content,
        )
    } else {
        HorizontalFloatingToolbar(
            expanded = expanded,
            modifier = containerModifier,
            colors = colors,
            contentPadding = contentPadding,
            scrollBehavior = scrollBehavior,
            expandedShadowElevation = 0.dp,
            collapsedShadowElevation = 0.dp,
            content = content,
        )
    }
}

/**
 * Detached primary FAB paired with [M3EFloatingActionToolbar] (e.g., New Post in ForumPage, Reply in ThreadPage).
 */
@Composable
fun M3EFloatingToolbarPrimaryFab(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    label: String? = null,
    size: Dp = M3EMetrics.ContextualPrimaryActionSize,
    shape: Shape = RoundedCornerShape(16.dp),
    containerColor: Color = MaterialTheme.colorScheme.primaryContainer,
    contentColor: Color = MaterialTheme.colorScheme.onPrimaryContainer,
) {
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val reduceMotion = rememberM3EReduceMotion()
    val pressCorner by animateDpAsState(
        targetValue = if (isPressed) 11.dp else 16.dp,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow,
        ),
        label = "M3EPrimaryFabPressCorner",
    )
    val pressScale by animateFloatAsState(
        targetValue = if (isPressed && !reduceMotion) 0.94f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow,
        ),
        label = "M3EPrimaryFabPressScale",
    )
    val activeShape = if (shape is RoundedCornerShape) RoundedCornerShape(pressCorner) else shape
    if (label == null) {
        Box(
            modifier = modifier
                .size(size)
                .graphicsLayer {
                    if (!reduceMotion) {
                        scaleX = pressScale
                        scaleY = pressScale
                    }
                }
                .clip(activeShape)
                .background(color = containerColor, shape = activeShape)
                .clickable(
                    interactionSource = interactionSource,
                    role = Role.Button,
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.KeyboardTap)
                        onClick()
                    },
                ),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = contentColor,
                modifier = Modifier.size(22.dp),
            )
        }
    } else {
        Surface(
            onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.KeyboardTap)
                onClick()
            },
            modifier = modifier.height(M3EMetrics.ContextualPrimaryActionSize),
            shape = activeShape,
            color = containerColor,
            contentColor = contentColor,
            shadowElevation = 0.dp,
            border = null,
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = contentDescription,
                    modifier = Modifier.size(20.dp),
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                )
            }
        }
    }
}

/**
 * Expressive pill action button inside [M3EFloatingActionToolbar].
 *
 * Supports active/selected tonal pill highlight, optional short label or counter, badge, and tooltip.
 */
@Composable
fun M3EFloatingToolbarAction(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    enabled: Boolean = true,
    label: String? = null,
    badgeText: String? = null,
    selectedContainerColor: Color = MaterialTheme.colorScheme.secondaryContainer,
    selectedContentColor: Color = MaterialTheme.colorScheme.onSecondaryContainer,
) {
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }

    val bgColor by animateColorAsState(
        targetValue = if (selected) selectedContainerColor else Color.Transparent,
        animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
        label = "M3EToolbarActionBg",
    )
    val fgColor by animateColorAsState(
        targetValue = if (selected) selectedContentColor else LocalContentColor.current,
        animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
        label = "M3EToolbarActionFg",
    )

    TooltipBox(
        positionProvider = TooltipDefaults.rememberTooltipPositionProvider(
            positioning = TooltipAnchorPosition.Above,
            spacingBetweenTooltipAndAnchor = 8.dp,
        ),
        tooltip = { PlainTooltip { Text(text = contentDescription) } },
        state = rememberTooltipState(),
    ) {
        Box(
            modifier = modifier
                .defaultMinSize(minWidth = 42.dp, minHeight = 42.dp)
                .clip(CircleShape)
                .background(color = bgColor, shape = CircleShape)
                .clickable(
                    interactionSource = interactionSource,
                    indication = ripple(bounded = true),
                    enabled = enabled,
                    role = Role.Button,
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onClick()
                    },
                )
                .padding(horizontal = if (label != null) 10.dp else 8.dp, vertical = 8.dp),
            contentAlignment = Alignment.Center,
        ) {
            CompositionLocalProvider(LocalContentColor provides fgColor) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    if (badgeText != null) {
                        BadgedBox(
                            badge = {
                                Badge {
                                    Text(text = badgeText, fontSize = 10.sp, maxLines = 1)
                                }
                            },
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = contentDescription,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                    } else {
                        Icon(
                            imageVector = icon,
                            contentDescription = contentDescription,
                            modifier = Modifier.size(22.dp),
                        )
                    }

                    if (label != null) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}

/**
 * Lightweight standalone pill toolbar container (useful for PhotoView top/bottom overlay bars
 * or custom floating strips where a compact bordered capsule is preferred).
 */
@Composable
fun M3EFloatingPillContainer(
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.m3eFloatingContainer,
    contentColor: Color = MaterialTheme.colorScheme.onSurface,
    borderColor: Color = MaterialTheme.colorScheme.m3eFloatingBorder,
    shadowElevation: Dp = M3EElevation.FloatingBar,
    contentPadding: PaddingValues = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
    content: @Composable RowScope.() -> Unit,
) {
    Surface(
        modifier = modifier,
        shape = CircleShape,
        color = containerColor,
        contentColor = contentColor,
        shadowElevation = shadowElevation,
        border = BorderStroke(0.5.dp, borderColor),
    ) {
        Row(
            modifier = Modifier.padding(contentPadding),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(M3ESpacing.Xs),
            content = content,
        )
    }
}
