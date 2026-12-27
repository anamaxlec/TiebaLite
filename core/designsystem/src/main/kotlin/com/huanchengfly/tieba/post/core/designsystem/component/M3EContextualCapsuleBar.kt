package com.huanchengfly.tieba.post.core.designsystem.component

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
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

/**
 * Pure tonal M3E contextual status capsule bar (zero shadow, zero border).
 *
 * A slim 48dp floating capsule pairs a live left-side status chip (floor/page progress pulse,
 * or forum sort/scroll state) with at most 1–2 high-frequency micro actions, plus an optional
 * detached 48dp primary action button (reply / new post) aligned 10dp to its right.
 *
 * Elevation is expressed purely through [containerColor] (`surfaceContainerHigh`) vs page canvas;
 * optional Haze blur is clipped strictly inside the [CircleShape] before background drawing.
 */
@Composable
fun M3EContextualCapsuleBar(
    modifier: Modifier = Modifier,
    visible: Boolean = true,
    containerColor: Color = MaterialTheme.colorScheme.m3eFloatingContainer,
    contentColor: Color = MaterialTheme.colorScheme.onSurface,
    floatingActionButton: (@Composable () -> Unit)? = null,
    capsuleModifier: Modifier = Modifier,
    content: @Composable RowScope.() -> Unit,
) {
    if (!visible) return

    Box(
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(
                start = M3EMetrics.FloatingDockHorizontalMargin,
                end = M3EMetrics.FloatingDockHorizontalMargin,
                bottom = M3EMetrics.ContextualCapsuleBottomMargin,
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
                    .height(M3EMetrics.ContextualCapsuleHeight),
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
                            .padding(horizontal = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                        content = content,
                    )
                }
            }

            if (floatingActionButton != null) {
                Box(
                    modifier = Modifier.size(M3EMetrics.ContextualPrimaryActionSize),
                    contentAlignment = Alignment.Center,
                    content = { floatingActionButton() },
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
) = M3ECapsuleStatusChip(
    text = text,
    progress = { progress },
    onClick = onClick,
    modifier = modifier,
    leadingIcon = leadingIcon,
    active = active,
    rollIndex = rollIndex,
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

    Row(
        modifier = modifier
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
            .padding(horizontal = 12.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            // Micro progress rail (2.5dp) — drawn on canvas, progress read in draw phase only (0 recomposition)
            val trackColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.18f)
            val fillColor = MaterialTheme.colorScheme.primary
            Box(
                modifier = Modifier
                    .width(36.dp)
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
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                if (leadingIcon != null) {
                    Icon(
                        imageVector = leadingIcon,
                        contentDescription = null,
                        modifier = Modifier.size(13.dp),
                        tint = MaterialTheme.colorScheme.onSurface,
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
                .height(38.dp)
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
