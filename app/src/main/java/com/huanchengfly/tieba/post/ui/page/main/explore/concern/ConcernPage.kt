package com.huanchengfly.tieba.post.ui.page.main.explore.concern

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.staggeredgrid.LazyStaggeredGridState
import androidx.compose.foundation.lazy.staggeredgrid.itemsIndexed
import androidx.compose.foundation.lazy.staggeredgrid.rememberLazyStaggeredGridState
import androidx.compose.foundation.layout.plus
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.shape.RoundedCornerShape
import com.huanchengfly.tieba.post.core.designsystem.theme.M3ERadius
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import kotlinx.coroutines.flow.Flow
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.huanchengfly.tieba.post.arch.collectCommonUiEventWithLifecycle
import com.huanchengfly.tieba.post.core.ui.component.FeedGridItemSpacing
import com.huanchengfly.tieba.post.core.ui.component.FeedLazyVerticalStaggeredGrid
import com.huanchengfly.tieba.post.core.ui.component.defaultGridCells
import com.huanchengfly.tieba.post.core.ui.component.isList
import com.huanchengfly.tieba.post.core.ui.modifier.onCase
import com.huanchengfly.tieba.post.ui.page.main.explore.LaunchedFabStateEffect
import com.huanchengfly.tieba.post.ui.page.main.explore.ThreadClickListeners
import com.huanchengfly.tieba.post.ui.page.main.explore.exploreFeedItemModifier
import com.huanchengfly.tieba.post.ui.page.main.explore.exploreFeedItemShape
import com.huanchengfly.tieba.post.ui.models.ThreadItem
import com.huanchengfly.tieba.post.ui.widgets.compose.FeedCard
import com.huanchengfly.tieba.post.ui.widgets.compose.FeedRefreshSnapEffect
import com.huanchengfly.tieba.post.ui.widgets.compose.ThreadQuickActionHost
import com.huanchengfly.tieba.post.ui.widgets.compose.ThreadQuickActionLogic
import com.huanchengfly.tieba.post.ui.widgets.compose.PullToRefreshBox
import com.huanchengfly.tieba.post.ui.widgets.compose.ThreadContentType
import com.huanchengfly.tieba.post.ui.widgets.compose.states.StateScreen

@Composable
fun ConcernPage(
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues,
    threadClickListeners: ThreadClickListeners,
    gridState: LazyStaggeredGridState = rememberLazyStaggeredGridState(),
    onHideFab: (Boolean) -> Unit,
    refreshRequests: Flow<Unit>? = null,
    isRefreshTarget: Boolean = true,
    onRefreshGuardSuppressedChange: (Boolean) -> Unit = {},
    viewModel: ConcernViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var quickActionThread by remember { mutableStateOf<ThreadItem?>(null) }

    LaunchedEffect(viewModel, refreshRequests, isRefreshTarget) {
        val requests = refreshRequests ?: return@LaunchedEffect
        if (!isRefreshTarget) return@LaunchedEffect
        requests.collect { viewModel.onRefresh() }
    }
    val isRefreshing = uiState.isRefreshing
    FeedRefreshSnapEffect(
        gridState = gridState,
        isRefreshing = isRefreshing,
        refreshToken = uiState.data.firstOrNull()?.id ?: 0L,
        onGuardSuppressedChange = onRefreshGuardSuppressedChange,
    )
    val isEmpty = uiState.isEmpty
    val error = uiState.error

    viewModel.uiEvent.collectCommonUiEventWithLifecycle()

    LaunchedFabStateEffect(gridState, onHideFab, isRefreshing, isError = error != null)

    StateScreen(
        isEmpty = isEmpty,
        isLoading = isRefreshing && isEmpty,
        error = error,
        onReload = viewModel::onRefresh,
        screenPadding = contentPadding,
    ) {
        val gridColumns = defaultGridCells()
        val isCardLayout = !gridColumns.isList
        

        PullToRefreshBox(
            isRefreshing = isRefreshing,
            onRefresh = viewModel::onRefresh,
            contentPadding = contentPadding
        ) {
            MaterialTheme(shapes = MaterialTheme.shapes.copy(
                small = RoundedCornerShape(M3ERadius.Media),
                extraSmall = RoundedCornerShape(M3ERadius.ExtraSmall),
            )) {
            FeedLazyVerticalStaggeredGrid(
                columns = gridColumns,
                state = gridState,
                modifier = modifier.fillMaxSize(),
                contentPadding = contentPadding + PaddingValues(horizontal = com.huanchengfly.tieba.post.core.ui.theme.m3eFeedOuterHorizontalPadding, vertical = 2.dp),
                verticalItemSpacing = if (isCardLayout) 8.dp else com.huanchengfly.tieba.post.core.ui.theme.m3eFeedCardVerticalGap,
                horizontalArrangement = Arrangement.spacedBy(if (isCardLayout) 8.dp else 0.dp),
                isLoading = { uiState.isLoadingMore },
                onLazyLoad = viewModel::onLoadMore.takeIf { uiState.hasMore },
            ) {
                itemsIndexed(uiState.data, key = { _, it -> it.id }, ThreadContentType) { index, thread ->
                    FeedCard(
                        modifier = Modifier.exploreFeedItemModifier(
                            cardLayout = isCardLayout,
                            position = com.huanchengfly.tieba.post.core.designsystem.theme.M3EGroupPosition.of(index, uiState.data.size),
                        ),
                        containerShape = exploreFeedItemShape(
                            cardLayout = isCardLayout,
                            position = com.huanchengfly.tieba.post.core.designsystem.theme.M3EGroupPosition.of(index, uiState.data.size),
                        ),
                        thread = thread,
                        readState = uiState.readStates[thread.id],
                        onClick = threadClickListeners.onClicked,
                        onLongClick = { quickActionThread = thread },
                        onLike = viewModel::onThreadLikeClicked,
                        onClickReply = threadClickListeners.onReplyClicked,
                        onClickUser = threadClickListeners.onAuthorClicked,
                        onClickForum = threadClickListeners.onForumClicked,
                        onClickOriginThread = threadClickListeners.onOriginThreadClicked,
                    )
                }
            }
            }
        }
    }

    ThreadQuickActionHost(
        thread = quickActionThread,
        onDismissRequest = { quickActionThread = null },
        onBlocked = { rule ->
            viewModel.onThreadBlocked { thread -> ThreadQuickActionLogic.ruleMatches(rule, thread) }
        },
    )
}
