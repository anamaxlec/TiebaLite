package com.huanchengfly.tieba.post.core.ui.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LargeFlexibleTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MediumFlexibleTopAppBar
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetState
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarColors
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.huanchengfly.tieba.post.core.designsystem.component.m3eFloatingDockBottomPadding
import com.huanchengfly.tieba.post.core.designsystem.component.m3eFloatingToolbarBottomPadding
import com.huanchengfly.tieba.post.core.designsystem.theme.M3EElevation
import com.huanchengfly.tieba.post.core.designsystem.theme.M3ERadius
import com.huanchengfly.tieba.post.core.designsystem.theme.M3ESpacing
import com.huanchengfly.tieba.post.core.designsystem.theme.m3ePageCanvas

/**
 * Unified Material 3 Expressive [ModalBottomSheet] with 28dp top corners, `surfaceContainerLow` tone,
 * refined drag handle, optional header, and built-in navigation bar inset handling.
 */
@Composable
fun M3EModalBottomSheet(
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    sheetState: SheetState = rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
    ),
    title: String? = null,
    subtitle: String? = null,
    headerAction: (@Composable RowScope.() -> Unit)? = null,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainerLow,
    contentPadding: PaddingValues = PaddingValues(
        start = M3ESpacing.Xl,
        end = M3ESpacing.Xl,
        bottom = M3ESpacing.Xl,
    ),
    content: @Composable ColumnScope.() -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        modifier = modifier,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = M3ERadius.Sheet, topEnd = M3ERadius.Sheet),
        containerColor = containerColor,
        contentColor = MaterialTheme.colorScheme.onSurface,
        tonalElevation = M3EElevation.Sheet,
        dragHandle = {
            BottomSheetDefaults.DragHandle(
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.36f),
            )
        },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(contentPadding),
        ) {
            if (title != null || subtitle != null || headerAction != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        if (title != null) {
                            Text(
                                text = title,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        if (subtitle != null) {
                            Text(
                                text = subtitle,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    if (headerAction != null) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(M3ESpacing.Xs),
                            content = headerAction,
                        )
                    }
                }
                Spacer(modifier = Modifier.height(M3ESpacing.Lg))
            }
            content()
        }
    }
}

/**
 * Unified Material 3 Expressive [AlertDialog] with 28dp shape, `surfaceContainerHigh` surface,
 * pill confirm button, and restrained cancel action.
 */
@Composable
fun M3EAlertDialog(
    onDismissRequest: () -> Unit,
    title: String,
    confirmText: String,
    onConfirm: () -> Unit,
    modifier: Modifier = Modifier,
    cancelText: String? = null,
    onCancel: (() -> Unit)? = null,
    icon: ImageVector? = null,
    confirmEnabled: Boolean = true,
    destructive: Boolean = false,
    text: @Composable () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismissRequest,
        modifier = modifier,
        shape = RoundedCornerShape(M3ERadius.Dialog),
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        tonalElevation = M3EElevation.Dialog,
        icon = icon?.let {
            {
                Icon(
                    imageVector = it,
                    contentDescription = null,
                    tint = if (destructive) {
                        MaterialTheme.colorScheme.error
                    } else {
                        MaterialTheme.colorScheme.primary
                    },
                )
            }
        },
        title = {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.SemiBold,
            )
        },
        text = text,
        confirmButton = {
            Button(
                onClick = onConfirm,
                enabled = confirmEnabled,
                shape = CircleShape,
                colors = if (destructive) {
                    ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError,
                    )
                } else {
                    ButtonDefaults.buttonColors()
                },
            ) {
                Text(text = confirmText, fontWeight = FontWeight.SemiBold)
            }
        },
        dismissButton = cancelText?.let { label ->
            {
                TextButton(
                    onClick = {
                        onCancel?.invoke()
                        onDismissRequest()
                    },
                    shape = CircleShape,
                ) {
                    Text(text = label)
                }
            }
        },
    )
}

/**
 * Restrained M3E circular tonal back button matching the floating capsule aesthetic.
 */
@Composable
fun M3EBackButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    contentDescription: String = "Back",
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainerHigh,
    contentColor: Color = MaterialTheme.colorScheme.onSurface,
) {
    FilledTonalIconButton(
        onClick = onClick,
        modifier = modifier,
        shape = CircleShape,
        colors = IconButtonDefaults.filledTonalIconButtonColors(
            containerColor = containerColor,
            contentColor = contentColor,
        ),
    ) {
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
            contentDescription = contentDescription,
        )
    }
}

/**
 * Default M3E TopAppBar colors: blends seamlessly with page canvas when resting at top,
 * shifts to `surfaceContainer` smoothly when scrolled, without hairline divider clutter.
 */
@Composable
fun m3eTopAppBarColors(
    containerColor: Color = MaterialTheme.colorScheme.m3ePageCanvas,
    scrolledContainerColor: Color = MaterialTheme.colorScheme.m3ePageCanvas,
): TopAppBarColors = TopAppBarDefaults.topAppBarColors(
    containerColor = containerColor,
    scrolledContainerColor = scrolledContainerColor,
    navigationIconContentColor = MaterialTheme.colorScheme.onSurface,
    titleContentColor = MaterialTheme.colorScheme.onSurface,
    actionIconContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
)

/**
 * Standard single-row M3E TopAppBar.
 */
@Composable
fun M3ETopAppBar(
    title: String,
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null,
    navigationIcon: (@Composable () -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {},
    colors: TopAppBarColors = m3eTopAppBarColors(),
    scrollBehavior: TopAppBarScrollBehavior? = null,
) {
    TopAppBar(
        title = {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        },
        modifier = modifier,
        navigationIcon = navigationIcon ?: {
            if (onBack != null) {
                M3EBackButton(
                    onClick = onBack,
                    modifier = Modifier.padding(start = 8.dp),
                )
            }
        },
        actions = actions,
        colors = colors,
        scrollBehavior = scrollBehavior,
    )
}

/**
 * Expressive M3E [LargeFlexibleTopAppBar] with optional subtitle and collapsing spring behavior.
 * Ideal for SettingsPage, HistoryPage, ThreadStorePage, UserPage, and Forum detail headers.
 */
@Composable
fun M3ELargeTopAppBar(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    onBack: (() -> Unit)? = null,
    navigationIcon: (@Composable () -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {},
    colors: TopAppBarColors = m3eTopAppBarColors(),
    scrollBehavior: TopAppBarScrollBehavior? = null,
) {
    LargeFlexibleTopAppBar(
        title = {
            Text(
                text = title,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        },
        subtitle = subtitle?.let { sub ->
            {
                Text(
                    text = sub,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        },
        modifier = modifier,
        navigationIcon = navigationIcon ?: {
            if (onBack != null) {
                M3EBackButton(
                    onClick = onBack,
                    modifier = Modifier.padding(start = 8.dp),
                )
            }
        },
        actions = actions,
        colors = colors,
        scrollBehavior = scrollBehavior,
    )
}

/**
 * Expressive M3E [MediumFlexibleTopAppBar] for secondary screens needing moderate vertical breathing room.
 */
@Composable
fun M3EMediumTopAppBar(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    onBack: (() -> Unit)? = null,
    navigationIcon: (@Composable () -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {},
    colors: TopAppBarColors = m3eTopAppBarColors(),
    scrollBehavior: TopAppBarScrollBehavior? = null,
) {
    MediumFlexibleTopAppBar(
        title = {
            Text(
                text = title,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        },
        subtitle = subtitle?.let { sub ->
            {
                Text(
                    text = sub,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        },
        modifier = modifier,
        navigationIcon = navigationIcon ?: {
            if (onBack != null) {
                M3EBackButton(
                    onClick = onBack,
                    modifier = Modifier.padding(start = 8.dp),
                )
            }
        },
        actions = actions,
        colors = colors,
        scrollBehavior = scrollBehavior,
    )
}

/**
 * Convenience edge-to-edge [PaddingValues] helper for scrollable content.
 *
 * Set [hasFloatingNavDock] = true on top-level tabs (Home / Explore / Notifications / User),
 * or [hasFloatingToolbar] = true on inner pages using `M3EFloatingActionToolbar` (Forum / Thread).
 */
@Composable
fun m3eScreenContentPadding(
    top: Dp = M3ESpacing.Sm,
    horizontal: Dp = M3ESpacing.ScreenHorizontal,
    hasFloatingNavDock: Boolean = false,
    hasFloatingToolbar: Boolean = false,
    extraBottom: Dp = M3ESpacing.Lg,
): PaddingValues {
    val bottom = when {
        hasFloatingNavDock -> m3eFloatingDockBottomPadding(extra = extraBottom)
        hasFloatingToolbar -> m3eFloatingToolbarBottomPadding(extra = extraBottom)
        else -> extraBottom
    }
    return PaddingValues(
        start = horizontal,
        top = top,
        end = horizontal,
        bottom = bottom,
    )
}
