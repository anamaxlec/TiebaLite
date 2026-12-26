package com.huanchengfly.tieba.post.core.designsystem.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchColors
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.contentColorFor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.huanchengfly.tieba.post.core.designsystem.theme.M3EGroupPosition
import com.huanchengfly.tieba.post.core.designsystem.theme.M3ERadius
import com.huanchengfly.tieba.post.core.designsystem.theme.M3ESpacing
import com.huanchengfly.tieba.post.core.designsystem.theme.m3eGroupedItemContainer
import com.huanchengfly.tieba.post.core.designsystem.theme.m3eGroupedShape

/**
 * Expressive grouped section with optional section header and trailing action.
 *
 * Matches Android 16 Pixel M3E grouped settings/content lists:
 * outer corners = 22dp, inner seam = 4dp, gap between items = 2dp, zero hairline dividers.
 */
@Composable
fun M3EGroupedSection(
    modifier: Modifier = Modifier,
    title: String? = null,
    headerAction: (@Composable RowScope.() -> Unit)? = null,
    itemSpacing: Dp = M3ESpacing.GroupItemGap,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        if (title != null || headerAction != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = M3ESpacing.Xs, vertical = M3ESpacing.Sm),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                if (title != null) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary,
                    )
                } else {
                    Spacer(modifier = Modifier.width(1.dp))
                }
                if (headerAction != null) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(M3ESpacing.Xs),
                        content = headerAction,
                    )
                }
            }
        }
        M3EGroupedColumn(
            itemSpacing = itemSpacing,
            content = content,
        )
    }
}

/**
 * Container column for [M3EGroupedCard] and [M3ESegmentedItem] stacks with standard 2dp seam spacing.
 */
@Composable
fun M3EGroupedColumn(
    modifier: Modifier = Modifier,
    itemSpacing: Dp = M3ESpacing.GroupItemGap,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(itemSpacing),
        content = content,
    )
}

/**
 * Expressive M3E grouped card surface whose corners automatically adapt to [position].
 *
 * Use for forum pinned posts, feed cards, user profile quick entries, notifications, and settings blocks.
 */
@Composable
fun M3EGroupedCard(
    position: M3EGroupPosition = M3EGroupPosition.Single,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    enabled: Boolean = true,
    containerColor: Color = MaterialTheme.colorScheme.m3eGroupedItemContainer,
    contentColor: Color = contentColorFor(containerColor),
    border: BorderStroke? = null,
    outerRadius: Dp = M3ERadius.GroupOuter,
    innerRadius: Dp = M3ERadius.GroupInner,
    contentPadding: PaddingValues = PaddingValues(M3ESpacing.CardPadding),
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape = m3eGroupedShape(
        position = position,
        outerRadius = outerRadius,
        innerRadius = innerRadius,
    )
    if (onClick != null) {
        Surface(
            onClick = onClick,
            modifier = modifier.fillMaxWidth(),
            enabled = enabled,
            shape = shape,
            color = containerColor,
            contentColor = contentColor,
            border = border,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(contentPadding),
                content = content,
            )
        }
    } else {
        Surface(
            modifier = modifier.fillMaxWidth(),
            shape = shape,
            color = containerColor,
            contentColor = contentColor,
            border = border,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(contentPadding),
                content = content,
            )
        }
    }
}

/**
 * Expressive M3E segmented list item for settings rows, account actions, forum metadata rows, etc.
 */
@Composable
fun M3ESegmentedItem(
    position: M3EGroupPosition,
    headlineContent: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    supportingContent: (@Composable () -> Unit)? = null,
    leadingContent: (@Composable () -> Unit)? = null,
    trailingContent: (@Composable () -> Unit)? = null,
    onClick: (() -> Unit)? = null,
    enabled: Boolean = true,
    containerColor: Color = MaterialTheme.colorScheme.m3eGroupedItemContainer,
    contentColor: Color = contentColorFor(containerColor),
    outerRadius: Dp = M3ERadius.GroupOuter,
    innerRadius: Dp = M3ERadius.GroupInner,
    contentPadding: PaddingValues = PaddingValues(
        horizontal = M3ESpacing.Lg,
        vertical = if (supportingContent != null) M3ESpacing.Md else 14.dp,
    ),
    interactionSource: MutableInteractionSource? = null,
) {
    val shape = m3eGroupedShape(
        position = position,
        outerRadius = outerRadius,
        innerRadius = innerRadius,
    )
    val resolvedInteractionSource = interactionSource ?: remember { MutableInteractionSource() }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .alpha(if (enabled) 1f else 0.56f),
        shape = shape,
        color = containerColor,
        contentColor = contentColor,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp)
                .then(
                    if (onClick != null) {
                        Modifier.clickable(
                            interactionSource = resolvedInteractionSource,
                            indication = androidx.compose.material3.ripple(),
                            enabled = enabled,
                            role = Role.Button,
                            onClick = onClick,
                        )
                    } else {
                        Modifier
                    }
                )
                .padding(contentPadding),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(M3ESpacing.Lg),
        ) {
            if (leadingContent != null) {
                CompositionLocalProvider(
                    LocalContentColor provides MaterialTheme.colorScheme.onSurfaceVariant,
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        leadingContent()
                    }
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                ProvideTextStyle(MaterialTheme.typography.titleMedium) {
                    headlineContent()
                }
                if (supportingContent != null) {
                    CompositionLocalProvider(
                        LocalContentColor provides MaterialTheme.colorScheme.onSurfaceVariant,
                    ) {
                        ProvideTextStyle(MaterialTheme.typography.bodyMedium) {
                            supportingContent()
                        }
                    }
                }
            }

            if (trailingContent != null) {
                CompositionLocalProvider(
                    LocalContentColor provides MaterialTheme.colorScheme.onSurfaceVariant,
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        trailingContent()
                    }
                }
            }
        }
    }
}

/**
 * Convenience [M3ESegmentedItem] with a Material 3 Expressive icon-thumb [Switch] and haptic feedback.
 */
@Composable
fun M3ESegmentedSwitchItem(
    position: M3EGroupPosition,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    headlineContent: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    supportingContent: (@Composable () -> Unit)? = null,
    leadingContent: (@Composable () -> Unit)? = null,
    enabled: Boolean = true,
    containerColor: Color = MaterialTheme.colorScheme.m3eGroupedItemContainer,
    switchColors: SwitchColors = SwitchDefaults.colors(),
) {
    val haptic = LocalHapticFeedback.current
    val toggle: (Boolean) -> Unit = { newValue ->
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        onCheckedChange(newValue)
    }

    M3ESegmentedItem(
        position = position,
        headlineContent = headlineContent,
        supportingContent = supportingContent,
        leadingContent = leadingContent,
        modifier = modifier,
        enabled = enabled,
        containerColor = containerColor,
        onClick = { toggle(!checked) },
        trailingContent = {
            Switch(
                checked = checked,
                onCheckedChange = toggle,
                enabled = enabled,
                colors = switchColors,
                thumbContent = {
                    Icon(
                        imageVector = if (checked) Icons.Rounded.Check else Icons.Rounded.Close,
                        contentDescription = null,
                        modifier = Modifier.size(SwitchDefaults.IconSize),
                    )
                },
            )
        },
    )
}
