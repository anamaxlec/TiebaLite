package com.huanchengfly.tieba.post.core.designsystem.component

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.fastForEach
import androidx.compose.ui.util.lerp
import com.huanchengfly.tieba.post.core.designsystem.theme.M3EElevation
import com.huanchengfly.tieba.post.core.designsystem.theme.M3EMetrics
import com.huanchengfly.tieba.post.core.designsystem.theme.M3ESpacing
import com.huanchengfly.tieba.post.core.designsystem.theme.m3eFloatingContainer

/**
 * Scroll-reactive visibility state for [M3EFloatingNavDock].
 *
 * Attach [nestedScrollConnection] to any scrollable list inside a top-level destination
 * to let the floating dock settle smoothly downward on scroll-down and spring back on scroll-up.
 */
@Stable
class M3EFloatingDockState(
    initialExpanded: Boolean = true,
) {
    /** Whether the dock is currently expanded (shown) vs collapsed (tucked down during scroll). */
    var expanded by mutableStateOf(initialExpanded)

    private var accumulatedDelta by mutableFloatStateOf(0f)

    fun show() {
        accumulatedDelta = 0f
        expanded = true
    }

    fun hide() {
        accumulatedDelta = 0f
        expanded = false
    }

    /**
     * NestedScrollConnection that smoothly hides the floating dock on intentional downward scroll
     * and brings it back immediately on upward scroll.
     */
    val nestedScrollConnection: NestedScrollConnection = object : NestedScrollConnection {
        override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
            val dy = available.y
            if (dy == 0f) return Offset.Zero
            // Reset accumulator on direction reversal
            if ((dy > 0f && accumulatedDelta < 0f) || (dy < 0f && accumulatedDelta > 0f)) {
                accumulatedDelta = 0f
            }
            accumulatedDelta += dy
            if (accumulatedDelta < -36f && expanded) {
                expanded = false
                accumulatedDelta = 0f
            } else if (accumulatedDelta > 20f && !expanded) {
                expanded = true
                accumulatedDelta = 0f
            }
            return Offset.Zero
        }
    }
}

@Composable
fun rememberM3EFloatingDockState(initialExpanded: Boolean = true): M3EFloatingDockState =
    remember { M3EFloatingDockState(initialExpanded = initialExpanded) }

/**
 * CompositionLocal exposing the active [M3EFloatingDockState] to top-level destinations.
 */
val LocalM3EFloatingDockState = compositionLocalOf<M3EFloatingDockState?> { null }

/**
 * CompositionLocal exposing the exact bottom clearance (in Dp, excluding system navigation bar inset)
 * required so scrollable content never gets obscured by [M3EFloatingNavDock].
 */
val LocalM3EFloatingDockClearance = compositionLocalOf { M3EMetrics.FloatingDockBottomClearance }

/**
 * Returns the total bottom padding (system navigation bar + floating dock clearance) for edge-to-edge lists.
 */
@Composable
fun m3eFloatingDockBottomPadding(extra: Dp = 0.dp): Dp {
    val navBarBottom = with(LocalDensity.current) {
        WindowInsets.navigationBars.getBottom(this).toDp()
    }
    return navBarBottom + LocalM3EFloatingDockClearance.current + extra
}

/**
 * Navigation destination descriptor for [M3EFloatingNavDock].
 */
@Immutable
data class M3EFloatingNavItem(
    val key: Any,
    val label: String,
    val contentDescription: String = label,
    val badgeText: String? = null,
    val icon: @Composable (selected: Boolean) -> Unit,
)

/**
 * Detached contextual primary FAB descriptor placed to the right of [M3EFloatingNavDock].
 */
@Immutable
data class M3EFloatingDockAction(
    val key: Any,
    val icon: ImageVector,
    val contentDescription: String,
    val onClick: () -> Unit,
    val containerColor: Color? = null,
    val contentColor: Color? = null,
    val visible: Boolean = true,
)

/**
 * Primary Material 3 Expressive Floating Capsule Navigation Dock with a detached contextual FAB.
 *
 * Design highlights:
 * - Pure tonal floating capsule (`surfaceContainerHigh`) with zero shadow and zero border,
 *   relying on M3E surface color steps for crisp separation from the canvas.
 * - Default icon-only 56dp height with concentric 48dp inner selection pills, spring scale, and haptics.
 * - Detached matching-height tonal FAB (primaryContainer, 0dp shadow, 0dp border) on the trailing side
 *   (10dp gap), smoothly morphing icon as the active top-level tab changes.
 * - Scroll-reactive spring slide down/up via [dockState] and full edge-to-edge `navigationBars` inset handling.
 */
@Composable
fun M3EFloatingNavDock(
    items: List<M3EFloatingNavItem>,
    selectedKey: Any,
    onSelect: (M3EFloatingNavItem) -> Unit,
    modifier: Modifier = Modifier,
    onReselect: (M3EFloatingNavItem) -> Unit = {},
    showLabels: Boolean = false,
    showLabelOnlyWhenSelected: Boolean = false,
    visible: Boolean = true,
    dockState: M3EFloatingDockState? = LocalM3EFloatingDockState.current,
    contextualAction: M3EFloatingDockAction? = null,
    containerColor: Color = MaterialTheme.colorScheme.m3eFloatingContainer,
    contentColor: Color = MaterialTheme.colorScheme.onSurface,
    indicatorColor: Color = MaterialTheme.colorScheme.secondaryContainer,
    selectedContentColor: Color = MaterialTheme.colorScheme.onSecondaryContainer,
    unselectedContentColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    shadowElevation: Dp = 0.dp,
    fabShape: Shape = RoundedCornerShape(19.dp),
    dockModifier: Modifier = Modifier,
) {
    val isShown = visible && (dockState?.expanded ?: true)
    val visibilityProgress by animateFloatAsState(
        targetValue = if (isShown) 1f else 0f,
        animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec(),
        label = "M3EFloatingNavDockVisibility",
    )

    val density = LocalDensity.current
    val navBarInsetPx = WindowInsets.navigationBars.getBottom(density)
    val dockHeight = if (showLabels) M3EMetrics.FloatingDockHeight else M3EMetrics.FloatingDockCompactHeight
    val hiddenTranslationPx = with(density) {
        (dockHeight + M3EMetrics.FloatingDockBottomMargin + 36.dp).toPx() + navBarInsetPx
    }

    if (visibilityProgress <= 0.01f && !isShown) return

    Box(
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(
                start = M3EMetrics.FloatingDockHorizontalMargin,
                end = M3EMetrics.FloatingDockHorizontalMargin,
                bottom = M3EMetrics.FloatingDockBottomMargin,
            )
            .graphicsLayer {
                translationY = lerp(hiddenTranslationPx, 0f, visibilityProgress)
                alpha = visibilityProgress.coerceIn(0f, 1f)
            },
        contentAlignment = Alignment.BottomCenter,
    ) {
        val showAction = contextualAction != null && contextualAction.visible
        Row(
            modifier = Modifier
                .widthIn(max = 460.dp)
                .fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(M3EMetrics.FloatingDockToFabGap, Alignment.CenterHorizontally),
        ) {
            // Floating Navigation Capsule — pure tonal surface, zero border, zero shadow.
            // Backdrop blur is clipped strictly inside CircleShape before background drawing.
            Surface(
                modifier = Modifier
                    .weight(1f)
                    .height(dockHeight),
                shape = CircleShape,
                color = Color.Transparent,
                contentColor = contentColor,
                shadowElevation = shadowElevation,
                border = null,
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(CircleShape)
                        .background(color = containerColor, shape = CircleShape)
                        .then(dockModifier),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .selectableGroup()
                            .padding(if (showLabels) PaddingValues(horizontal = 6.dp, vertical = 5.dp) else PaddingValues(4.dp)),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(if (showLabels) 4.dp else 0.dp),
                    ) {
                        items.fastForEach { item ->
                            val selected = item.key == selectedKey
                            val itemShowLabel = showLabels && (!showLabelOnlyWhenSelected || selected)
                            M3EFloatingNavDockItemView(
                                item = item,
                                selected = selected,
                                showLabel = itemShowLabel,
                                indicatorColor = indicatorColor,
                                selectedContentColor = selectedContentColor,
                                unselectedContentColor = unselectedContentColor,
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight(),
                                onClick = {
                                    if (selected) onReselect(item) else onSelect(item)
                                },
                            )
                        }
                    }
                }
            }

            // Detached Contextual Primary FAB (matches dock height, pure tonal, zero shadow/border)
            AnimatedVisibility(
                visible = showAction,
                enter = scaleIn(
                    initialScale = 0.72f,
                    animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
                ) + fadeIn(animationSpec = MaterialTheme.motionScheme.fastEffectsSpec()),
                exit = scaleOut(
                    targetScale = 0.72f,
                    animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
                ) + fadeOut(animationSpec = MaterialTheme.motionScheme.fastEffectsSpec()),
            ) {
                contextualAction?.let { action ->
                    val fabContainer = action.containerColor ?: MaterialTheme.colorScheme.primaryContainer
                    val fabContent = action.contentColor ?: MaterialTheme.colorScheme.onPrimaryContainer
                    val haptic = LocalHapticFeedback.current

                    Box(
                        modifier = Modifier
                            .size(dockHeight)
                            .clip(fabShape)
                            .background(color = fabContainer, shape = fabShape)
                            .clickable(
                                role = Role.Button,
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.KeyboardTap)
                                    action.onClick()
                                },
                            )
                            .semantics(mergeDescendants = true) {
                                contentDescription = action.contentDescription
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        val iconSpatialSpec = MaterialTheme.motionScheme.fastSpatialSpec<Float>()
                        val iconEffectsSpec = MaterialTheme.motionScheme.fastEffectsSpec<Float>()
                        AnimatedContent(
                            targetState = action,
                            contentKey = { it.key },
                            modifier = Modifier.size(22.dp),
                            transitionSpec = {
                                (scaleIn(
                                    initialScale = 0.7f,
                                    animationSpec = iconSpatialSpec,
                                ) + fadeIn(iconEffectsSpec)) togetherWith
                                    (scaleOut(
                                        targetScale = 0.7f,
                                        animationSpec = iconSpatialSpec,
                                    ) + fadeOut(iconEffectsSpec))
                            },
                            label = "M3EFloatingDockFabIcon",
                        ) { target ->
                            Icon(
                                imageVector = target.icon,
                                contentDescription = null,
                                tint = fabContent,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun M3EFloatingNavDockItemView(
    item: M3EFloatingNavItem,
    selected: Boolean,
    showLabel: Boolean,
    indicatorColor: Color,
    selectedContentColor: Color,
    unselectedContentColor: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }

    val indicatorProgress by animateFloatAsState(
        targetValue = if (selected) 1f else 0f,
        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "M3EDockItemIndicator",
    )
    val contentTint by animateColorAsState(
        targetValue = if (selected) selectedContentColor else unselectedContentColor,
        animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
        label = "M3EDockItemTint",
    )

    Box(
        modifier = modifier
            .defaultMinSize(minWidth = if (showLabel) 56.dp else 48.dp, minHeight = if (showLabel) 48.dp else 44.dp)
            .clip(CircleShape)
            .selectable(
                selected = selected,
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onClick()
                },
                role = Role.Tab,
                interactionSource = interactionSource,
                indication = ripple(bounded = true),
            ),
        contentAlignment = Alignment.Center,
    ) {
        // Concentric spring-animated selection pill: 48dp tall inside the 56dp (4dp inset) outer capsule.
        Box(
            modifier = Modifier
                .padding(horizontal = if (showLabel) 2.dp else 4.dp)
                .fillMaxHeight()
                .widthIn(max = if (showLabel) 140.dp else 96.dp)
                .fillMaxWidth()
                .graphicsLayer {
                    scaleX = lerp(0.72f, 1f, indicatorProgress)
                    alpha = indicatorProgress.coerceIn(0f, 1f)
                }
                .background(color = indicatorColor, shape = CircleShape),
        )

        CompositionLocalProvider(LocalContentColor provides contentTint) {
            Column(
                modifier = Modifier.padding(
                    horizontal = if (showLabel) 14.dp else 12.dp,
                    vertical = if (showLabel) 6.dp else 10.dp,
                ),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                if (item.badgeText != null) {
                    BadgedBox(
                        badge = {
                            Badge {
                                Text(
                                    text = item.badgeText,
                                    fontSize = 10.sp,
                                    maxLines = 1,
                                )
                            }
                        },
                    ) {
                        item.icon(selected)
                    }
                } else {
                    val iconScale by animateFloatAsState(
                        targetValue = if (selected) 1.06f else 1f,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioMediumBouncy,
                            stiffness = Spring.StiffnessMedium,
                        ),
                        label = "M3EDockIconSpringScale",
                    )
                    Box(
                        modifier = Modifier
                            .size(24.dp)
                            .graphicsLayer {
                                scaleX = iconScale
                                scaleY = iconScale
                            },
                        contentAlignment = Alignment.Center,
                        propagateMinConstraints = true,
                    ) {
                        item.icon(selected)
                    }
                }

                if (showLabel) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = item.label,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}
