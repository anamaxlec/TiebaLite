package com.huanchengfly.tieba.post.core.designsystem.component

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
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
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.fastForEach
import androidx.compose.ui.util.lerp
import com.huanchengfly.tieba.post.core.designsystem.theme.M3EElevation
import com.huanchengfly.tieba.post.core.designsystem.theme.M3EMetrics
import com.huanchengfly.tieba.post.core.designsystem.theme.M3ESpacing
import com.huanchengfly.tieba.post.core.designsystem.theme.computeFloatingDockBottomPadding
import com.huanchengfly.tieba.post.core.designsystem.theme.m3eFloatingContainer
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt
import kotlin.math.sin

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
 * Returns the effective bottom padding from the bottom edge of the screen for floating bars
 * (lifts gestureless full-screen devices to 26.dp while keeping 10.dp extra on gesture-bar devices).
 */
@Composable
fun rememberFloatingDockBottomPadding(
    standardExtra: Dp = M3EMetrics.FloatingDockStandardBottomExtra,
    gesturelessFloor: Dp = M3EMetrics.FloatingDockGesturelessBottomFloor,
): Dp {
    val navBarBottom = with(LocalDensity.current) {
        WindowInsets.navigationBars.getBottom(this).toDp()
    }
    return computeFloatingDockBottomPadding(
        navBarBottom = navBarBottom,
        standardExtra = standardExtra,
        gesturelessFloor = gesturelessFloor,
    )
}

/**
 * Returns the extra margin needed above `WindowInsets.navigationBars` so that the combined
 * bottom offset equals [computeFloatingDockBottomPadding] (e.g. 26.dp when navBar is 0.dp,
 * 10.dp when navBar is 24.dp).
 */
@Composable
fun rememberFloatingDockExtraAboveNavBar(
    standardExtra: Dp = M3EMetrics.FloatingDockStandardBottomExtra,
    gesturelessFloor: Dp = M3EMetrics.FloatingDockGesturelessBottomFloor,
): Dp {
    val navBarBottom = with(LocalDensity.current) {
        WindowInsets.navigationBars.getBottom(this).toDp()
    }
    return (computeFloatingDockBottomPadding(navBarBottom, standardExtra, gesturelessFloor) - navBarBottom)
        .coerceAtLeast(0.dp)
}

/**
 * Returns the Snackbar bottom offset above `navigationBars` insets so Snackbars sit cleanly
 * above the elevated floating dock/capsule bar on both gestureless and gesture-bar devices.
 */
@Composable
fun rememberFloatingSnackbarBottomOffset(
    barHeight: Dp = M3EMetrics.FloatingDockCompactHeight,
    gap: Dp = 10.dp,
): Dp = barHeight + rememberFloatingDockExtraAboveNavBar() + gap

/**
 * Returns the total bottom padding (effective dock bottom margin + dock clearance) for edge-to-edge lists.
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
 * - Detached matching-height circular tonal FAB (primaryContainer, 0dp shadow, 0dp border) on the
 *   trailing side (10dp gap), hosting the persistent global search action.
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
    fabShape: Shape = CircleShape,
    dockModifier: Modifier = Modifier,
) {
    val isShown = visible && (dockState?.expanded ?: true)
    val reduceMotion = rememberM3EReduceMotion()
    // Choreographed staggered Animatables driven purely in graphicsLayer (120Hz zero recomposition):
    // - Enter: main capsule floats up first; trailing FAB blooms 45ms later with spring overshoot + icon settle.
    // - Exit: trailing FAB tucks away first; main capsule sinks softly 35ms later.
    val capsuleProgress = remember { Animatable(0f) }
    val fabProgress = remember { Animatable(0f) }
    val capsuleEnterSpec = MaterialTheme.motionScheme.defaultSpatialSpec<Float>()
    val fabEnterSpring = remember { spring<Float>(dampingRatio = 0.62f, stiffness = 380f) }
    val fabExitSpring = remember { spring<Float>(dampingRatio = 0.85f, stiffness = 460f) }
    val capsuleExitSpring = remember { spring<Float>(dampingRatio = 0.88f, stiffness = 420f) }

    LaunchedEffect(isShown, reduceMotion) {
        if (reduceMotion) {
            val target = if (isShown) 1f else 0f
            launch { capsuleProgress.animateTo(target, tween(130)) }
            launch { fabProgress.animateTo(target, tween(130)) }
        } else if (isShown) {
            launch { capsuleProgress.animateTo(1f, capsuleEnterSpec) }
            launch {
                delay(45L)
                fabProgress.animateTo(1f, fabEnterSpring)
            }
        } else {
            launch { fabProgress.animateTo(0f, fabExitSpring) }
            launch {
                delay(35L)
                capsuleProgress.animateTo(0f, capsuleExitSpring)
            }
        }
    }

    val dockHeight = if (showLabels) M3EMetrics.FloatingDockHeight else M3EMetrics.FloatingDockCompactHeight
    val effectiveBottomPadding = rememberFloatingDockBottomPadding()

    if (!isShown && capsuleProgress.value <= 0.01f && fabProgress.value <= 0.01f) return

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(
                start = M3EMetrics.FloatingDockHorizontalMargin,
                end = M3EMetrics.FloatingDockHorizontalMargin,
                bottom = effectiveBottomPadding,
            ),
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
            Surface(
                modifier = Modifier
                    .weight(1f)
                    .height(dockHeight)
                    .graphicsLayer {
                        val p = capsuleProgress.value
                        val clamped = p.coerceIn(0f, 1f)
                        if (reduceMotion) {
                            translationY = 0f
                            scaleX = 1f
                            scaleY = 1f
                        } else {
                            val enterOffset = (if (isShown) 26.dp else 32.dp).toPx()
                            translationY = (1f - p) * enterOffset
                            val s = lerp(if (isShown) 0.94f else 0.95f, 1f, p)
                            scaleX = s
                            scaleY = s
                        }
                        alpha = clamped
                    },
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
                    val reduceMotion = rememberM3EReduceMotion()
                    val selectedIndex = items.indexOfFirst { it.key == selectedKey }.coerceAtLeast(0)
                    val liquidProgress: Animatable<Float, AnimationVector1D> = remember { Animatable(selectedIndex.toFloat()) }
                    var prevIndex by remember { mutableIntStateOf(selectedIndex) }
                    LaunchedEffect(selectedIndex, reduceMotion) {
                        if (reduceMotion) {
                            liquidProgress.snapTo(selectedIndex.toFloat())
                        } else if (prevIndex != selectedIndex) {
                            liquidProgress.animateTo(
                                targetValue = selectedIndex.toFloat(),
                                animationSpec = spring(
                                    dampingRatio = Spring.DampingRatioLowBouncy,
                                    stiffness = Spring.StiffnessMediumLow,
                                ),
                            )
                        } else {
                            liquidProgress.snapTo(selectedIndex.toFloat())
                        }
                        prevIndex = selectedIndex
                    }

                    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                        val horizontalPadding = if (showLabels) 6.dp else 4.dp
                        val itemSpacing = if (showLabels) 4.dp else 0.dp
                        val innerWidth = maxWidth - horizontalPadding * 2
                        val count = items.size.coerceAtLeast(1)
                        // width of each weight(1f) child including spacing share: (innerWidth - spacing*(n-1))/n + spacing
                        val slotPitch = (innerWidth - itemSpacing * (count - 1)) / count + itemSpacing
                        val pillWidth = slotPitch - itemSpacing - (if (showLabels) 4.dp else 8.dp)

                        // Shared liquid jelly indicator capsule: slides on spring + stretches horizontally mid-flight
                        if (count > 0) {
                            Box(
                                modifier = Modifier
                                    .padding(horizontal = horizontalPadding)
                                    .offset {
                                        val pos = liquidProgress.value
                                        val x = pos * slotPitch.toPx() + (slotPitch - pillWidth).toPx() * 0.5f
                                        IntOffset(x.roundToInt(), 0)
                                    }
                                    .padding(top = if (showLabels) 5.dp else 4.dp, bottom = if (showLabels) 5.dp else 4.dp)
                                    .width(pillWidth)
                                    .fillMaxHeight()
                                    .graphicsLayer {
                                        if (!reduceMotion) {
                                            val pos = liquidProgress.value
                                            // Liquid jelly stretch mid-flight, settling cleanly at 1f
                                            val frac = pos - kotlin.math.floor(pos)
                                            val travel = sin(frac * Math.PI).toFloat()
                                            val isMidFlight = liquidProgress.isRunning
                                            scaleX = if (isMidFlight) 1f + 0.20f * travel else 1f
                                            scaleY = if (isMidFlight) 1f - 0.09f * travel else 1f
                                        }
                                    }
                                    .clip(CircleShape)
                                    .background(color = indicatorColor, shape = CircleShape)
                            )
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .selectableGroup()
                                .padding(if (showLabels) PaddingValues(horizontal = 6.dp, vertical = 5.dp) else PaddingValues(4.dp)),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(itemSpacing),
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
                                    drawOwnIndicator = false,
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
                    val fabContainer = action.containerColor ?: MaterialTheme.colorScheme.tertiaryContainer
                    val fabContent = action.contentColor ?: MaterialTheme.colorScheme.onTertiaryContainer
                    val haptic = LocalHapticFeedback.current
                    val fabInteractionSource = remember { MutableInteractionSource() }
                    val isFabPressed by fabInteractionSource.collectIsPressedAsState()
                    val reduceMotion = rememberM3EReduceMotion()

                    val fabSize = if (showLabels) M3EMetrics.FloatingDockLabeledFabSize else M3EMetrics.FloatingDockCompactFabSize
                    val isCircleFab = fabShape == CircleShape
                    val pressMorph by animateFloatAsState(
                        targetValue = if (isFabPressed) 1f else 0f,
                        animationSpec = if (reduceMotion) {
                            tween(durationMillis = 100)
                        } else {
                            spring(
                                dampingRatio = Spring.DampingRatioMediumBouncy,
                                stiffness = Spring.StiffnessMediumLow,
                            )
                        },
                        label = "M3EFabPressMorph",
                    )
                    val fabScale by animateFloatAsState(
                        targetValue = if (isFabPressed && !reduceMotion) 0.90f else 1f,
                        animationSpec = if (reduceMotion) {
                            tween(durationMillis = 100)
                        } else {
                            spring(
                                dampingRatio = Spring.DampingRatioMediumBouncy,
                                stiffness = Spring.StiffnessMediumLow,
                            )
                        },
                        label = "M3EFabPressScale",
                    )
                    // Zero-allocation Shape morphing Circle (fabSize/2) -> Expressive Squircle (14.dp) on press.
                    val animatedFabShape: Shape = remember(fabShape, isCircleFab, fabSize) {
                        if (fabShape == RectangleShape) {
                            RectangleShape
                        } else {
                            object : Shape {
                                override fun createOutline(
                                    size: androidx.compose.ui.geometry.Size,
                                    layoutDirection: androidx.compose.ui.unit.LayoutDirection,
                                    density: androidx.compose.ui.unit.Density,
                                ): androidx.compose.ui.graphics.Outline {
                                    val restPx = with(density) { (if (isCircleFab) fabSize / 2f else 16.dp).toPx() }
                                    val pressedPx = with(density) { (if (isCircleFab) 14.dp else 22.dp).toPx() }
                                    val r = lerp(restPx, pressedPx, pressMorph.coerceIn(0f, 1.15f))
                                        .coerceIn(0f, size.minDimension * 0.5f)
                                    return androidx.compose.ui.graphics.Outline.Rounded(
                                        androidx.compose.ui.geometry.RoundRect(
                                            left = 0f,
                                            top = 0f,
                                            right = size.width,
                                            bottom = size.height,
                                            cornerRadius = androidx.compose.ui.geometry.CornerRadius(r, r),
                                        )
                                    )
                                }
                            }
                        }
                    }

                    Box(
                        modifier = Modifier
                            .size(fabSize)
                            .graphicsLayer {
                                val fp = fabProgress.value
                                val fpClamped = fp.coerceIn(0f, 1f)
                                if (reduceMotion) {
                                    scaleX = 1f
                                    scaleY = 1f
                                    translationY = 0f
                                } else {
                                    val choreoScale = lerp(if (isShown) 0.52f else 0.58f, 1f, fp)
                                    val combined = choreoScale * fabScale
                                    scaleX = combined
                                    scaleY = combined
                                    translationY = (1f - fp) * (if (isShown) 20.dp else 22.dp).toPx()
                                }
                                alpha = fpClamped
                                shape = animatedFabShape
                                clip = true
                            }
                            .background(color = fabContainer)
                            .clickable(
                                interactionSource = fabInteractionSource,
                                indication = ripple(bounded = true),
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
                            modifier = Modifier.size(21.dp),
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
                                modifier = Modifier
                                    .size(21.dp)
                                    .graphicsLayer {
                                        if (!reduceMotion) {
                                            val fp = fabProgress.value
                                            rotationZ = (1f - fp) * (if (isShown) -20f else 15f)
                                        }
                                    },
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
    drawOwnIndicator: Boolean = true,
    onClick: () -> Unit,
) {
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }

    val indicatorProgress by animateFloatAsState(
        targetValue = if (selected && drawOwnIndicator) 1f else 0f,
        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "M3EDockItemIndicator",
    )
    val reduceMotion = rememberM3EReduceMotion()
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
        if (drawOwnIndicator) {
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
        }

        CompositionLocalProvider(LocalContentColor provides contentTint) {
            Column(
                modifier = Modifier.padding(
                    horizontal = if (showLabel) 14.dp else 12.dp,
                    vertical = if (showLabel) 6.dp else 10.dp,
                ),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                val iconBounce = remember { Animatable(1f) }
                LaunchedEffect(selected, reduceMotion) {
                    if (selected && !reduceMotion) {
                        iconBounce.snapTo(0.84f)
                        iconBounce.animateTo(
                            targetValue = 1.06f,
                            animationSpec = spring(
                                dampingRatio = Spring.DampingRatioLowBouncy,
                                stiffness = Spring.StiffnessMedium,
                            ),
                        )
                    } else {
                        iconBounce.animateTo(
                            targetValue = 1f,
                            animationSpec = if (reduceMotion) tween(90) else spring(
                                dampingRatio = Spring.DampingRatioNoBouncy,
                                stiffness = Spring.StiffnessMedium,
                            ),
                        )
                    }
                }
                if (item.badgeText != null) {
                    Box(
                        modifier = Modifier.graphicsLayer {
                            if (!reduceMotion) {
                                val s = iconBounce.value
                                scaleX = s
                                scaleY = s
                            }
                        },
                    ) {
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
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .size(24.dp)
                            .graphicsLayer {
                                if (!reduceMotion) {
                                    val s = iconBounce.value
                                    scaleX = s
                                    scaleY = s
                                }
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
