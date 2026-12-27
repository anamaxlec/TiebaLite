package com.huanchengfly.tieba.post.ui.page.search

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusEvent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import androidx.navigation3.ui.LocalNavAnimatedContentScope
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.core.designsystem.component.rememberM3EReduceMotion
import com.huanchengfly.tieba.post.core.designsystem.theme.M3EMetrics
import com.huanchengfly.tieba.post.core.designsystem.theme.M3ERadius
import com.huanchengfly.tieba.post.core.designsystem.theme.m3eFloatingContainer
import com.huanchengfly.tieba.post.core.designsystem.theme.m3eSubtleOutline
import com.huanchengfly.tieba.post.core.ui.component.M3EBackButton

/**
 * Material 3 Expressive capsule search field used on the global Search page and
 * inside the forum search entry. Replaces the legacy rounded-rect TextField box with
 * a tonal pill (`m3eFloatingContainer`) + subtle outline + trailing clear/search actions.
 */
@Composable
fun M3ESearchField(
    keyword: String,
    onKeywordChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    onKeywordSubmit: (String) -> Unit = {},
    placeholder: @Composable () -> Unit = {},
    onBack: (() -> Unit)? = null,
    backContentDescription: String = stringResource(id = R.string.button_back),
    leadingIcon: ImageVector? = null,
    focusRequester: FocusRequester? = null,
    containerColor: Color = MaterialTheme.colorScheme.m3eFloatingContainer,
    border: BorderStroke? = BorderStroke(0.5.dp, MaterialTheme.colorScheme.m3eSubtleOutline),
    shadowElevation: Dp = 0.dp,
) {
    var isFocused by remember { mutableStateOf(false) }
    val isKeywordNotEmpty = keyword.isNotEmpty()

    Surface(
        modifier = modifier,
        shape = CircleShape,
        color = containerColor,
        contentColor = MaterialTheme.colorScheme.onSurface,
        border = border,
        shadowElevation = shadowElevation,
        tonalElevation = 0.dp,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            if (onBack != null) {
                M3EBackButton(onClick = onBack, contentDescription = backContentDescription)
            } else if (leadingIcon != null) {
                Box(
                    modifier = Modifier
                        .padding(start = 10.dp)
                        .size(22.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = leadingIcon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 8.dp),
                contentAlignment = Alignment.CenterStart,
            ) {
                if (keyword.isEmpty()) {
                    androidx.compose.runtime.CompositionLocalProvider(
                        androidx.compose.material3.LocalContentColor provides MaterialTheme.colorScheme.onSurfaceVariant,
                        content = placeholder,
                    )
                }
                BasicTextField(
                    value = keyword,
                    onValueChange = onKeywordChange,
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(if (focusRequester != null) Modifier.focusRequester(focusRequester) else Modifier)
                        .onFocusEvent { isFocused = it.hasFocus },
                    textStyle = MaterialTheme.typography.bodyLarge.merge(
                        TextStyle(color = MaterialTheme.colorScheme.onSurface)
                    ),
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(
                        onSearch = {
                            if (isKeywordNotEmpty) onKeywordSubmit(keyword)
                        }
                    ),
                )
            }

            AnimatedVisibility(
                visible = isKeywordNotEmpty,
                enter = fadeIn(),
                exit = fadeOut(),
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .clickable { onKeywordChange("") },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Clear,
                        contentDescription = stringResource(id = R.string.button_clear),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }

            Surface(
                onClick = { if (isKeywordNotEmpty) onKeywordSubmit(keyword) },
                enabled = isKeywordNotEmpty,
                shape = CircleShape,
                color = if (isKeywordNotEmpty) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.secondaryContainer
                },
                contentColor = if (isKeywordNotEmpty) {
                    MaterialTheme.colorScheme.onPrimary
                } else {
                    MaterialTheme.colorScheme.onSecondaryContainer
                },
            ) {
                Box(
                    modifier = Modifier.size(40.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = stringResource(id = R.string.button_search),
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }
    }
}

/**
 * Shared bottom thumb-zone search bar with reversible, Predictive-Back-scrubbable horizontal
 * capsule expand/collapse morph anchored at the bottom-right circular Search FAB.
 *
 * Reused identically by both global [SearchPage] (`barHeight = 50.dp`) and in-forum
 * [ForumSearchPostPage] (`barHeight = 48.dp`) using the shared gestureless bottom floor lift
 * (`computeFloatingDockBottomPadding`) + `verticalCenterLift` so the collapsed circle aligns
 * pixel-for-pixel with the resting FAB center on both gesture-bar and gestureless devices.
 */
@Composable
fun M3EBottomSearchMorphBar(
    keyword: String,
    onKeywordChange: (String) -> Unit,
    onKeywordSubmit: (String) -> Unit,
    onBack: () -> Unit,
    placeholderText: String,
    modifier: Modifier = Modifier,
    focusRequester: FocusRequester? = null,
    barHeight: androidx.compose.ui.unit.Dp = M3EMetrics.FloatingDockCompactFabSize,
    verticalCenterLift: androidx.compose.ui.unit.Dp = (M3EMetrics.FloatingDockCompactHeight - M3EMetrics.FloatingDockCompactFabSize) / 2f,
) {
    val reduceMotion = rememberM3EReduceMotion()
    val navTransition = LocalNavAnimatedContentScope.current.transition
    val morphProgress by navTransition.animateFloat(
        transitionSpec = {
            if (reduceMotion) {
                tween(110)
            } else {
                when {
                    EnterExitState.PreEnter isTransitioningTo EnterExitState.Visible ->
                        spring(dampingRatio = 0.78f, stiffness = 400f)
                    else ->
                        spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMedium)
                }
            }
        },
        label = "SearchCapsuleMorph",
    ) { state ->
        if (reduceMotion || state == EnterExitState.Visible) 1f else 0f
    }

    val density = androidx.compose.ui.platform.LocalDensity.current
    val imeBottom = with(density) { WindowInsets.ime.getBottom(this).toDp() }
    val restBottomPadding = com.huanchengfly.tieba.post.core.designsystem.component.rememberFloatingDockBottomPadding() + verticalCenterLift
    val effectiveBottomPadding = maxOf(restBottomPadding, imeBottom + M3EMetrics.FloatingDockStandardBottomExtra)

    val fabStartColor = MaterialTheme.colorScheme.tertiaryContainer
    val fabStartContentColor = MaterialTheme.colorScheme.onTertiaryContainer
    val capsuleEndColor = MaterialTheme.colorScheme.surfaceContainerHigh
    val morphCapsuleShape: Shape = remember {
        object : Shape {
            override fun createOutline(
                size: Size,
                layoutDirection: LayoutDirection,
                density: Density,
            ): Outline {
                val p = morphProgress.coerceIn(0f, 1f)
                val collapsedWidth = size.height.coerceAtMost(size.width)
                val leftEdge = lerp(size.width - collapsedWidth, 0f, p)
                    .coerceIn(0f, (size.width - collapsedWidth).coerceAtLeast(0f))
                val r = size.height * 0.5f
                return Outline.Rounded(
                    RoundRect(
                        left = leftEdge,
                        top = 0f,
                        right = size.width,
                        bottom = size.height,
                        cornerRadius = CornerRadius(r, r),
                    )
                )
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(
                start = M3EMetrics.FloatingDockHorizontalMargin,
                end = M3EMetrics.FloatingDockHorizontalMargin,
                bottom = effectiveBottomPadding,
            ),
        contentAlignment = Alignment.CenterEnd,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(barHeight)
                .graphicsLayer {
                    shape = morphCapsuleShape
                    clip = true
                }
                .drawBehind {
                    val p = morphProgress.coerceIn(0f, 1f)
                    drawRect(color = lerp(fabStartColor, capsuleEndColor, p))
                },
            contentAlignment = Alignment.CenterEnd,
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        val p = morphProgress.coerceIn(0f, 1f)
                        if (reduceMotion) {
                            alpha = p
                            translationX = 0f
                        } else {
                            alpha = ((p - 0.22f) / 0.62f).coerceIn(0f, 1f)
                            translationX = (1f - p) * 20.dp.toPx()
                        }
                    },
                contentAlignment = Alignment.Center,
            ) {
                M3ESearchField(
                    keyword = keyword,
                    onKeywordChange = onKeywordChange,
                    modifier = Modifier.fillMaxSize(),
                    onKeywordSubmit = onKeywordSubmit,
                    onBack = onBack,
                    focusRequester = focusRequester,
                    containerColor = Color.Transparent,
                    border = null,
                    shadowElevation = 0.dp,
                    placeholder = {
                        Text(
                            text = placeholderText,
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    },
                )
            }

            if (!reduceMotion) {
                Box(
                    modifier = Modifier
                        .size(barHeight)
                        .graphicsLayer {
                            val p = morphProgress.coerceIn(0f, 1f)
                            alpha = (1f - p * 2.4f).coerceIn(0f, 1f)
                            val s = lerp(1f, 0.78f, p)
                            scaleX = s
                            scaleY = s
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = null,
                        tint = fabStartContentColor,
                        modifier = Modifier.size(21.dp),
                    )
                }
            }
        }
    }
}

/**
 * Trailing row content helper for result list header (history chips etc.).
 */
@Composable
fun SearchSectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    action: (@Composable RowScope.() -> Unit)? = null,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.primary,
        )
        if (action != null) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.End,
                content = action,
            )
        }
    }
}
