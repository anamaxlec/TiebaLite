package com.huanchengfly.tieba.post.ui.widgets.compose.preference

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItemColors
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.ListItemShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.NonRestartableComposable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.huanchengfly.tieba.post.core.designsystem.theme.M3EGroupPosition
import com.huanchengfly.tieba.post.core.designsystem.theme.M3ERadius
import com.huanchengfly.tieba.post.core.designsystem.theme.m3eGroupedItemContainer
import com.huanchengfly.tieba.post.core.common.ktx.unsafeLazy
import com.huanchengfly.tieba.post.core.designsystem.theme.m3eGroupedShape

val PreferenceItemPaddingCompact = PaddingValues(horizontal = 16.dp, vertical = 10.dp)

val PreferenceItemPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp)

/** Trailing padding reserved by Material 3 [Switch] for its built-in minimum touch-target expansion. */
val PreferenceSwitchTrailingCompensation: Dp = (-3).dp

/** Diameter of the tonal circular leading-icon container used by settings rows. */
val PreferenceLeadingIconSize = 40.dp

/**
 * M3E tonal container colors for leading icons inside preference rows.
 */
enum class PreferenceIconTone {
    Primary,
    Secondary,
    Tertiary,
    Error;

    @Composable
    fun containerColor(): Color = when (this) {
        Primary -> MaterialTheme.colorScheme.primaryContainer
        Secondary -> MaterialTheme.colorScheme.secondaryContainer
        Tertiary -> MaterialTheme.colorScheme.tertiaryContainer
        Error -> MaterialTheme.colorScheme.errorContainer
    }

    @Composable
    fun contentColor(): Color = when (this) {
        Primary -> MaterialTheme.colorScheme.onPrimaryContainer
        Secondary -> MaterialTheme.colorScheme.onSecondaryContainer
        Tertiary -> MaterialTheme.colorScheme.onTertiaryContainer
        Error -> MaterialTheme.colorScheme.onErrorContainer
    }
}

/**
 * Circular tonal leading-icon container for M3E grouped preference rows.
 */
@Composable
fun PreferenceLeadingIcon(
    imageVector: ImageVector,
    modifier: Modifier = Modifier,
    tone: PreferenceIconTone = PreferenceIconTone.Secondary,
) {
    PreferenceLeadingIconContainer(
        modifier = modifier,
        containerColor = tone.containerColor(),
        contentColor = tone.contentColor(),
    ) {
        Icon(
            imageVector = imageVector,
            contentDescription = null,
            modifier = Modifier.size(22.dp),
        )
    }
}

@Composable
fun PreferenceLeadingIconContainer(
    modifier: Modifier = Modifier,
    containerColor: Color = PreferenceIconTone.Secondary.containerColor(),
    contentColor: Color = PreferenceIconTone.Secondary.contentColor(),
    content: @Composable () -> Unit,
) {
    Box(
        modifier = modifier
            .size(PreferenceLeadingIconSize)
            .clip(CircleShape)
            .background(color = containerColor, shape = CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        androidx.compose.runtime.CompositionLocalProvider(
            androidx.compose.material3.LocalContentColor provides contentColor,
            content = content,
        )
    }
}

/**
 * M3E grouped list-item shapes for a row at [position]: 22dp outer corners + 4dp inner seams,
 * matching `M3EGroupedSection` / `M3ESegmentedItem`.
 */
private val DefaultListItemShapes: Map<M3EGroupPosition, ListItemShapes> by unsafeLazy {
    M3EGroupPosition.entries.associateWith { pos ->
        val shape = m3eGroupedShape(
            position = pos,
            outerRadius = M3ERadius.GroupOuter,
            innerRadius = M3ERadius.GroupInner,
        )
        ListItemShapes(
            shape = shape,
            selectedShape = shape,
            pressedShape = shape,
            focusedShape = shape,
            hoveredShape = shape,
            draggedShape = shape,
        )
    }
}

@Composable
fun m3eListItemShapes(position: M3EGroupPosition): ListItemShapes =
    DefaultListItemShapes[position] ?: remember(position) {
        val shape = m3eGroupedShape(position)
        ListItemShapes(
            shape = shape,
            selectedShape = shape,
            pressedShape = shape,
            focusedShape = shape,
            hoveredShape = shape,
            draggedShape = shape,
        )
    }

/**
 * Convenience overload computing the row position from its index inside a group of [count].
 */
@Composable
fun m3eListItemShapes(index: Int, count: Int): ListItemShapes =
    m3eListItemShapes(M3EGroupPosition.of(index = index, count = count))

val SegmentedListItemColors: ListItemColors
    @Composable get() = MaterialTheme.colorScheme.run {
        ListItemDefaults.segmentedColors(
            containerColor = m3eGroupedItemContainer,
            disabledContainerColor = m3eGroupedItemContainer,
        )
    }

/**
 * Trailing chevron used by clickable preference rows opening a sub-screen or picker.
 */
@Composable
fun PreferenceChevron(modifier: Modifier = Modifier) {
    Icon(
        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
        contentDescription = null,
        modifier = modifier,
        tint = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@NonRestartableComposable
@Composable
fun SegmentedPreference(
    modifier: Modifier = Modifier,
    title: @Composable () -> Unit,
    shapes: ListItemShapes = ListItemDefaults.shapes(),
    leadingIcon: @Composable (() -> Unit)? = null,
    trailingContent: @Composable (() -> Unit)? = null,
    colors: ListItemColors = SegmentedListItemColors,
    summary: @Composable (() -> Unit)? = null,
    contentPadding: PaddingValues = if (summary == null) {
        PreferenceItemPadding
    } else {
        PreferenceItemPaddingCompact
    },
    enabled: Boolean = true,
    interactionSource: MutableInteractionSource? = null,
    onClick: () -> Unit = {},
) =
    androidx.compose.material3.SegmentedListItem(
        onClick = onClick,
        shapes = shapes,
        modifier = modifier,
        enabled = enabled,
        leadingContent = leadingIcon,
        trailingContent = trailingContent,
        supportingContent = summary,
        verticalAlignment = Alignment.CenterVertically,
        colors = colors,
        contentPadding = contentPadding,
        interactionSource = interactionSource,
    ) {
        ProvideTextStyle(MaterialTheme.typography.titleMedium, content = title)
    }

@Composable
fun SegmentedPreference(
    modifier: Modifier = Modifier,
    title: String,
    shapes: ListItemShapes = ListItemDefaults.shapes(),
    leadingIcon: ImageVector? = null,
    trailingContent: @Composable (() -> Unit)? = null,
    colors: ListItemColors = SegmentedListItemColors,
    summary: String? = null,
    contentPadding: PaddingValues = if (summary == null) {
        PreferenceItemPadding
    } else {
        PreferenceItemPaddingCompact
    },
    enabled: Boolean = true,
    interactionSource: MutableInteractionSource? = null,
    onClick: () -> Unit = {},
) =
    SegmentedPreference(
        modifier = modifier,
        title = {
            Text(text = title, maxLines = 2, overflow = TextOverflow.Ellipsis)
        },
        shapes = shapes,
        leadingIcon = leadingIcon?.let { imageVector ->
            { PreferenceLeadingIcon(imageVector) }
        },
        trailingContent = trailingContent,
        colors = colors,
        summary = summary?.let { { Text(text = it, maxLines = 3, overflow = TextOverflow.Ellipsis) } },
        contentPadding = contentPadding,
        enabled = enabled,
        interactionSource = interactionSource,
        onClick = onClick,
    )

@Composable
fun SegmentedPreference(
    modifier: Modifier = Modifier,
    @StringRes title: Int,
    shapes: ListItemShapes = ListItemDefaults.shapes(),
    leadingIcon: ImageVector? = null,
    trailingContent: @Composable (() -> Unit)? = null,
    colors: ListItemColors = SegmentedListItemColors,
    @StringRes summary: Int? = null,
    contentPadding: PaddingValues = if (summary == null) {
        PreferenceItemPadding
    } else {
        PreferenceItemPaddingCompact
    },
    enabled: Boolean = true,
    interactionSource: MutableInteractionSource? = null,
    onClick: () -> Unit,
) =
    SegmentedPreference(
        modifier = modifier,
        title = {
            Text(text = stringResource(id = title), maxLines = 2, overflow = TextOverflow.Ellipsis)
        },
        shapes = shapes,
        leadingIcon = leadingIcon?.let { imageVector ->
            { PreferenceLeadingIcon(imageVector) }
        },
        trailingContent = trailingContent,
        colors = colors,
        summary = summary?.let {
            { Text(text = stringResource(id = it), maxLines = 3, overflow = TextOverflow.Ellipsis) }
        },
        contentPadding = contentPadding,
        enabled = enabled,
        interactionSource = interactionSource,
        onClick = onClick,
    )
