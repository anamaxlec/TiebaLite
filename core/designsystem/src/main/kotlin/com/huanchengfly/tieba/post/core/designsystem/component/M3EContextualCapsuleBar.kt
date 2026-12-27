package com.huanchengfly.tieba.post.core.designsystem.component

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.util.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.huanchengfly.tieba.post.core.designsystem.theme.M3EMetrics
import com.huanchengfly.tieba.post.core.designsystem.theme.m3eElevatedContainer
import com.huanchengfly.tieba.post.core.designsystem.theme.m3eFloatingContainer

private val LocalM3EFabIconChoreoRotation = compositionLocalOf<() -> Float> { { 0f } }

/**
 * Pure tonal M3E Re:Source-family dual-island floating dock bar (zero shadow, zero border).
 *
 * A 54dp floating capsule pairs a live left-side status/sort chip with curated actions,
 * alongside an optional detached 48dp circular accent FAB (`M3EDualIslandActionFab`, strictly
 * 6dp smaller for optical balance) spaced 10dp to its right.
 */
@Composable
fun M3EContextualCapsuleBar(
    modifier: Modifier = Modifier,
    visible: Boolean = true,
    containerColor: Color = MaterialTheme.colorScheme.m3eFloatingContainer,
    contentColor: Color = MaterialTheme.colorScheme.onSurface,
    floatingActionButton: (@Composable () -> Unit)? = null,
    capsuleModifier: Modifier = Modifier,
    capsuleHeight: Dp = M3EMetrics.ContextualCapsuleHeight,
    fabSize: Dp = M3EMetrics.ContextualPrimaryActionSize,
    content: @Composable RowScope.() -> Unit,
) {
    val reduceMotion = rememberM3EReduceMotion()
    // Choreographed staggered Animatables in graphicsLayer (120Hz zero recomposition):
    // - Enter: main capsule floats up first; right FAB blooms 45ms later with spring overshoot + icon settle.
    // - Exit: right FAB tucks away first; main capsule sinks softly 35ms later.
    val capsuleProgress = remember { Animatable(0f) }
    val fabProgress = remember { Animatable(0f) }
    val capsuleEnterSpec = MaterialTheme.motionScheme.defaultSpatialSpec<Float>()
    val fabEnterSpring = remember { spring<Float>(dampingRatio = 0.62f, stiffness = 380f) }
    val fabExitSpring = remember { spring<Float>(dampingRatio = 0.85f, stiffness = 460f) }
    val capsuleExitSpring = remember { spring<Float>(dampingRatio = 0.88f, stiffness = 420f) }

    LaunchedEffect(visible, reduceMotion) {
        if (reduceMotion) {
            val target = if (visible) 1f else 0f
            launch { capsuleProgress.animateTo(target, tween(130)) }
            launch { fabProgress.animateTo(target, tween(130)) }
        } else if (visible) {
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

    val effectiveBottomPadding = rememberFloatingDockBottomPadding()
    if (!visible && capsuleProgress.value <= 0.01f && fabProgress.value <= 0.01f) return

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
        Row(
            modifier = Modifier
                .widthIn(max = 460.dp)
                .fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(M3EMetrics.FloatingDockToFabGap),
        ) {
            Surface(
                modifier = Modifier
                    .weight(1f)
                    .height(capsuleHeight)
                    .graphicsLayer {
                        val p = capsuleProgress.value
                        if (reduceMotion) {
                            translationY = 0f
                            scaleX = 1f
                            scaleY = 1f
                        } else {
                            translationY = (1f - p) * (if (visible) 26.dp else 32.dp).toPx()
                            val s = lerp(if (visible) 0.94f else 0.95f, 1f, p)
                            scaleX = s
                            scaleY = s
                        }
                        alpha = p.coerceIn(0f, 1f)
                    },
                shape = CircleShape,
                color = containerColor,
                contentColor = contentColor,
                shadowElevation = 0.dp,
                tonalElevation = 0.dp,
                border = null,
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(CircleShape)
                        .background(color = containerColor, shape = CircleShape)
                        .then(capsuleModifier),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                        content = content,
                    )
                }
            }

            if (floatingActionButton != null) {
                val iconRotProvider: () -> Float = remember(visible, reduceMotion) {
                    {
                        if (reduceMotion) 0f
                        else (1f - fabProgress.value) * (if (visible) -20f else 15f)
                    }
                }
                CompositionLocalProvider(LocalM3EFabIconChoreoRotation provides iconRotProvider) {
                    Box(
                        modifier = Modifier
                            .size(fabSize)
                            .graphicsLayer {
                                val fp = fabProgress.value
                                if (reduceMotion) {
                                    scaleX = 1f
                                    scaleY = 1f
                                    translationY = 0f
                                } else {
                                    val s = lerp(if (visible) 0.52f else 0.58f, 1f, fp)
                                    scaleX = s
                                    scaleY = s
                                    translationY = (1f - fp) * (if (visible) 20.dp else 22.dp).toPx()
                                }
                                alpha = fp.coerceIn(0f, 1f)
                            },
                        contentAlignment = Alignment.Center,
                        content = { floatingActionButton() },
                    )
                }
            }
        }
    }
}

/**
 * Detached 48dp family circular action button paired with the 54dp [M3EContextualCapsuleBar].
 *
 * Strictly 6dp smaller than its companion capsule to counter circular optical overshoot:
 * zero shadow, zero border, Circle -> Expressive Squircle (14dp) press morph, smooth color
 * crossfade, optional 90° elastic rotation morph + breathing scale pulse when switching roles.
 */
@Composable
fun M3EDualIslandActionFab(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.tertiaryContainer,
    contentColor: Color = MaterialTheme.colorScheme.onTertiaryContainer,
    size: Dp = M3EMetrics.ContextualPrimaryActionSize,
    iconRotationDegrees: Float = 0f,
    contentKey: Any = icon,
) {
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val reduceMotion = rememberM3EReduceMotion()
    val choreoRotProvider = LocalM3EFabIconChoreoRotation.current

    val pressMorph by animateFloatAsState(
        targetValue = if (isPressed) 1f else 0f,
        animationSpec = if (reduceMotion) tween(100) else spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow,
        ),
        label = "M3EDualIslandFabMorph",
    )
    val pressScale by animateFloatAsState(
        targetValue = if (isPressed && !reduceMotion) 0.90f else 1f,
        animationSpec = if (reduceMotion) tween(100) else spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow,
        ),
        label = "M3EDualIslandFabScale",
    )
    val bgColor by animateColorAsState(
        targetValue = containerColor,
        animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
        label = "M3EDualIslandFabBg",
    )
    val fgColor by animateColorAsState(
        targetValue = contentColor,
        animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
        label = "M3EDualIslandFabFg",
    )
    val rot by animateFloatAsState(
        targetValue = iconRotationDegrees,
        animationSpec = if (reduceMotion) tween(120) else MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "M3EDualIslandFabRot",
    )
    // Soft elastic breathing pulse (1f -> 1.09f -> 1f) + light haptic when rotation role changes (e.g. <- <-> ^).
    val morphPulse = remember { Animatable(1f) }
    var lastRotation by remember { mutableFloatStateOf(iconRotationDegrees) }
    LaunchedEffect(iconRotationDegrees, reduceMotion) {
        if (lastRotation != iconRotationDegrees) {
            lastRotation = iconRotationDegrees
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            if (!reduceMotion) {
                morphPulse.snapTo(1f)
                morphPulse.animateTo(
                    targetValue = 1.09f,
                    animationSpec = spring(dampingRatio = 0.72f, stiffness = 520f),
                )
                morphPulse.animateTo(
                    targetValue = 1f,
                    animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow),
                )
            }
        }
    }
    val fabDiameter = size
    val fabShape: Shape = remember(fabDiameter) {
        object : Shape {
            override fun createOutline(
                size: androidx.compose.ui.geometry.Size,
                layoutDirection: androidx.compose.ui.unit.LayoutDirection,
                density: androidx.compose.ui.unit.Density,
            ): androidx.compose.ui.graphics.Outline {
                val restPx = with(density) { (fabDiameter / 2f).toPx() }
                val pressedPx = with(density) { 14.dp.toPx() }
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
                .size(size)
                .graphicsLayer {
                    if (!reduceMotion) {
                        val combined = pressScale * morphPulse.value
                        scaleX = combined
                        scaleY = combined
                    }
                    shape = fabShape
                    clip = true
                }
                .drawBehind { drawRect(color = bgColor) }
                .clickable(
                    interactionSource = interactionSource,
                    indication = ripple(bounded = true),
                    role = Role.Button,
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.KeyboardTap)
                        onClick()
                    },
                ),
            contentAlignment = Alignment.Center,
        ) {
            AnimatedContent(
                targetState = Pair(contentKey, icon),
                contentKey = { it.first },
                transitionSpec = {
                    if (reduceMotion) {
                        fadeIn(tween(110)) togetherWith fadeOut(tween(90))
                    } else {
                        (scaleIn(
                            initialScale = 0.65f,
                            animationSpec = spring(
                                dampingRatio = Spring.DampingRatioMediumBouncy,
                                stiffness = Spring.StiffnessMedium,
                            ),
                        ) + fadeIn(tween(120))) togetherWith fadeOut(tween(90))
                    }
                },
                label = "M3EDualIslandFabIcon",
            ) { (_, targetIcon) ->
                Icon(
                    imageVector = targetIcon,
                    contentDescription = contentDescription,
                    tint = fgColor,
                    modifier = Modifier
                        .size(21.dp)
                        .graphicsLayer { rotationZ = rot + choreoRotProvider() },
                )
            }
        }
    }
}

/**
 * Live status pulse chip placed at the start of [M3EContextualCapsuleBar].
 *
 * Displays a slim [progress]-driven micro track (2.5dp) above compact tabular readout text with
 * a vertical odometer digit roll animation driven by [rollIndex] (or the leading numeric token),
 * and triggers [onClick] on tap or on an upward swipe gesture (open command sheet / jump).
 */
@Composable
fun M3ECapsuleStatusChip(
    text: String,
    progress: Float,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null,
    active: Boolean = false,
    rollIndex: Int? = null,
    showProgressRail: Boolean = true,
    leadingIconRotationDegrees: Float = 0f,
) = M3ECapsuleStatusChip(
    text = text,
    progress = { progress },
    onClick = onClick,
    modifier = modifier,
    leadingIcon = leadingIcon,
    active = active,
    rollIndex = rollIndex,
    showProgressRail = showProgressRail,
    leadingIconRotationDegrees = leadingIconRotationDegrees,
)

private fun extractLeadingNumber(text: String): Int? {
    var value = 0
    var found = false
    for (ch in text) {
        if (ch in '0'..'9') {
            value = value * 10 + (ch - '0')
            found = true
        } else if (found) {
            break
        }
    }
    return if (found) value else null
}

private data class CapsuleRollState(val text: String, val index: Int?)

@Composable
fun M3ECapsuleStatusChip(
    text: String,
    progress: () -> Float,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null,
    active: Boolean = false,
    rollIndex: Int? = null,
    showProgressRail: Boolean = true,
    leadingIconRotationDegrees: Float = 0f,
) {
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val animatedProgress = remember { androidx.compose.animation.core.Animatable(progress().coerceIn(0f, 1f)) }
    LaunchedEffect(animatedProgress) {
        // React to snapshot state changes via progress() and animate purely on draw — zero per-frame recomposition
        androidx.compose.runtime.snapshotFlow { progress().coerceIn(0f, 1f) }
            .distinctUntilChanged()
            .collectLatest { target ->
                animatedProgress.animateTo(
                    targetValue = target,
                    animationSpec = spring(dampingRatio = 0.86f, stiffness = Spring.StiffnessMediumLow),
                )
            }
    }
    val isPressed by interactionSource.collectIsPressedAsState()
    val reduceMotion = rememberM3EReduceMotion()
    val pressScale by animateFloatAsState(
        targetValue = if (isPressed && !reduceMotion) 0.96f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow,
        ),
        label = "M3ECapsulePressScale",
    )
    val pressCornerValue by animateDpAsState(
        targetValue = if (isPressed) 20.dp else 28.dp,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium,
        ),
        label = "M3ECapsulePressCorner",
    )
    val chipShape = remember(pressCornerValue) { RoundedCornerShape(pressCornerValue) }
    val bgColor = if (active) {
        MaterialTheme.colorScheme.secondaryContainer
    } else {
        MaterialTheme.colorScheme.m3eElevatedContainer.copy(alpha = 0.7f)
    }

    val effectiveRollIndex = rollIndex ?: remember(text) { extractLeadingNumber(text) }
    val rollState = remember(text, effectiveRollIndex) { CapsuleRollState(text, effectiveRollIndex) }
    val animatedLeadingRot by animateFloatAsState(
        targetValue = leadingIconRotationDegrees,
        animationSpec = if (reduceMotion) tween(120) else spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow,
        ),
        label = "M3ECapsuleStatusLeadingRot",
    )

    Row(
        modifier = modifier
            .height(42.dp)
            .graphicsLayer {
                if (!reduceMotion) {
                    scaleX = pressScale
                    scaleY = pressScale
                }
            }
            .clip(chipShape)
            .background(color = bgColor, shape = chipShape)
            .pointerInput(Unit) {
                var upwardDelta = 0f
                detectVerticalDragGestures(
                    onVerticalDrag = { change, dragAmount ->
                        change.consume()
                        upwardDelta += dragAmount
                        if (upwardDelta < -28f) {
                            upwardDelta = 0f
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onClick()
                        } else if (upwardDelta > 36f) {
                            upwardDelta = 0f
                        }
                    },
                )
            }
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(bounded = true),
                role = Role.Button,
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onClick()
                },
            )
            .padding(horizontal = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            if (showProgressRail) {
                // Micro progress rail (2.5dp) — drawn on canvas, progress read in draw phase only (0 recomposition)
                val trackColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.20f)
                val fillColor = MaterialTheme.colorScheme.primary
                Box(
                    modifier = Modifier
                        .width(42.dp)
                        .height(2.5.dp)
                        .drawBehind {
                            val r = size.height * 0.5f
                            val cr = androidx.compose.ui.geometry.CornerRadius(r, r)
                            drawRoundRect(color = trackColor, cornerRadius = cr)
                            val pw = (size.width * animatedProgress.value).coerceIn(0f, size.width)
                            if (pw > 0f) {
                                drawRoundRect(color = fillColor, size = androidx.compose.ui.geometry.Size(pw, size.height), cornerRadius = cr)
                            }
                        },
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                if (leadingIcon != null) {
                    Icon(
                        imageVector = leadingIcon,
                        contentDescription = null,
                        modifier = Modifier
                            .size(16.dp)
                            .graphicsLayer { rotationZ = animatedLeadingRot },
                        tint = if (active) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.primary,
                    )
                }
                AnimatedContent(
                    targetState = rollState,
                    contentKey = { it.text },
                    transitionSpec = {
                        if (reduceMotion) {
                            fadeIn(tween(110)) togetherWith fadeOut(tween(90))
                        } else {
                            val targetIdx = targetState.index
                            val initialIdx = initialState.index
                            val dir = if (targetIdx != null && initialIdx != null && targetIdx < initialIdx) -1 else 1
                            (slideInVertically(
                                animationSpec = spring(
                                    dampingRatio = 0.80f,
                                    stiffness = Spring.StiffnessMedium,
                                ),
                                initialOffsetY = { (it * 0.85f * dir).toInt() },
                            ) + fadeIn(tween(130))) togetherWith (slideOutVertically(
                                animationSpec = spring(
                                    dampingRatio = 0.86f,
                                    stiffness = Spring.StiffnessMedium,
                                ),
                                targetOffsetY = { (-it * 0.85f * dir).toInt() },
                            ) + fadeOut(tween(100))) using SizeTransform(clip = true) { _, _ ->
                                spring(dampingRatio = 0.86f, stiffness = Spring.StiffnessMediumLow)
                            }
                        }
                    },
                    label = "M3ECapsuleStatusText",
                ) { target ->
                    Text(
                        text = target.text,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFeatureSettings = "tnum",
                        ),
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

/**
 * Micro icon / compact pill action button for inside [M3EContextualCapsuleBar].
 *
 * Supports animated pill label expansion ([label] + [animateLabel]), expressive container/content
 * color overrides when [selected], and an optional [iconRotationDegrees] driven in `graphicsLayer`
 * (e.g. 180° spring flip for sort direction toggles).
 */
@Composable
fun M3ECapsuleAction(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    enabled: Boolean = true,
    label: String? = null,
    tintOverride: Color? = null,
    selectedContainerColor: Color? = null,
    selectedContentColor: Color? = null,
    iconRotationDegrees: Float = 0f,
    animateIconSwap: Boolean = false,
) {
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val reduceMotion = rememberM3EReduceMotion()
    val actionCorner by animateDpAsState(
        targetValue = if (isPressed) 14.dp else 19.dp,
        animationSpec = if (reduceMotion) {
            tween(100)
        } else {
            spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessMedium,
            )
        },
        label = "M3ECapsuleActionCorner",
    )
    val actionScale by animateFloatAsState(
        targetValue = if (isPressed && !reduceMotion) 0.91f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow,
        ),
        label = "M3ECapsuleActionScale",
    )
    val animatedIconRotation by animateFloatAsState(
        targetValue = iconRotationDegrees,
        animationSpec = if (reduceMotion) {
            tween(120)
        } else {
            spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessMediumLow,
            )
        },
        label = "M3ECapsuleActionRotation",
    )
    val bgColor by animateColorAsState(
        targetValue = if (selected) {
            selectedContainerColor ?: MaterialTheme.colorScheme.secondaryContainer
        } else {
            Color.Transparent
        },
        animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
        label = "M3ECapsuleActionBg",
    )
    val fgColor by animateColorAsState(
        targetValue = tintOverride ?: if (selected) {
            selectedContentColor ?: MaterialTheme.colorScheme.onSecondaryContainer
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        },
        animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
        label = "M3ECapsuleActionFg",
    )
    val actionShape: Shape = remember {
        object : Shape {
            override fun createOutline(
                size: androidx.compose.ui.geometry.Size,
                layoutDirection: androidx.compose.ui.unit.LayoutDirection,
                density: androidx.compose.ui.unit.Density,
            ): androidx.compose.ui.graphics.Outline {
                val r = with(density) { actionCorner.toPx() }.coerceAtMost(size.minDimension * 0.5f)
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
                .height(42.dp)
                .graphicsLayer {
                    if (!reduceMotion) {
                        scaleX = actionScale
                        scaleY = actionScale
                    }
                    shape = actionShape
                    clip = true
                }
                .drawBehind {
                    drawRect(color = bgColor)
                }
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
                .padding(horizontal = if (label != null) 11.dp else 9.dp),
            contentAlignment = Alignment.Center,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Start,
            ) {
                if (animateIconSwap) {
                    AnimatedContent(
                        targetState = icon,
                        transitionSpec = {
                            if (reduceMotion) {
                                fadeIn(tween(110)) togetherWith fadeOut(tween(90))
                            } else {
                                (scaleIn(
                                    initialScale = 0.65f,
                                    animationSpec = spring(
                                        dampingRatio = Spring.DampingRatioMediumBouncy,
                                        stiffness = Spring.StiffnessMedium,
                                    ),
                                ) + fadeIn(tween(110))) togetherWith fadeOut(tween(90))
                            }
                        },
                        label = "M3ECapsuleActionIconSwap",
                    ) { targetIcon ->
                        Icon(
                            imageVector = targetIcon,
                            contentDescription = contentDescription,
                            modifier = Modifier
                                .size(if (label != null) 18.dp else 20.dp)
                                .graphicsLayer { rotationZ = animatedIconRotation },
                            tint = fgColor,
                        )
                    }
                } else {
                    Icon(
                        imageVector = icon,
                        contentDescription = contentDescription,
                        modifier = Modifier
                            .size(if (label != null) 18.dp else 20.dp)
                            .graphicsLayer { rotationZ = animatedIconRotation },
                        tint = fgColor,
                    )
                }

                AnimatedVisibility(
                    visible = label != null,
                    enter = if (reduceMotion) {
                        fadeIn(tween(110))
                    } else {
                        expandHorizontally(
                            animationSpec = spring(
                                dampingRatio = Spring.DampingRatioMediumBouncy,
                                stiffness = Spring.StiffnessMediumLow,
                            ),
                            expandFrom = Alignment.Start,
                        ) + fadeIn(tween(120))
                    },
                    exit = if (reduceMotion) {
                        fadeOut(tween(90))
                    } else {
                        shrinkHorizontally(
                            animationSpec = spring(
                                dampingRatio = Spring.DampingRatioNoBouncy,
                                stiffness = Spring.StiffnessMedium,
                            ),
                            shrinkTowards = Alignment.Start,
                        ) + fadeOut(tween(90))
                    },
                ) {
                    val lastLabel = remember { androidx.compose.runtime.mutableStateOf(label.orEmpty()) }
                    if (label != null) lastLabel.value = label
                    Text(
                        text = label ?: lastLabel.value,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = fgColor,
                        maxLines = 1,
                        modifier = Modifier.padding(start = 4.dp),
                    )
                }
            }
        }
    }
}
