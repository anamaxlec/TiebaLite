package com.huanchengfly.tieba.post.core.designsystem.component

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color

/**
 * Unified Material 3 Expressive pull-to-refresh indicator backed by
 * [PullToRefreshDefaults.LoadingIndicator] — polygon morphing (circle -> flower -> soft square)
 * driven by [PullToRefreshState.distanceFraction], on a clean tonal surface container.
 */
@Composable
fun M3EPullRefreshIndicator(
    state: PullToRefreshState,
    isRefreshing: Boolean,
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainerHigh,
    color: Color = MaterialTheme.colorScheme.primary,
) {
    PullToRefreshDefaults.LoadingIndicator(
        state = state,
        isRefreshing = isRefreshing,
        modifier = modifier,
        containerColor = containerColor,
        color = color,
        elevation = PullToRefreshDefaults.Elevation,
    )
}
