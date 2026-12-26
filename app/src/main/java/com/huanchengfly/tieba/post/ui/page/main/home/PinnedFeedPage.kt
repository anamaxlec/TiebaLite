package com.huanchengfly.tieba.post.ui.page.main.home

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.plus
import androidx.compose.foundation.lazy.staggeredgrid.LazyStaggeredGridState
import androidx.compose.foundation.lazy.staggeredgrid.itemsIndexed
import androidx.compose.foundation.lazy.staggeredgrid.rememberLazyStaggeredGridState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.arch.collectUiEventWithLifecycle
import com.huanchengfly.tieba.post.core.designsystem.theme.M3EGroupPosition
import com.huanchengfly.tieba.post.core.designsystem.theme.M3ERadius
import com.huanchengfly.tieba.post.core.ui.component.FeedLazyVerticalStaggeredGrid
import com.huanchengfly.tieba.post.core.ui.component.defaultGridCells
import com.huanchengfly.tieba.post.core.ui.component.isList
import com.huanchengfly.tieba.post.core.ui.component.singleLineItem
import com.huanchengfly.tieba.post.core.ui.util.toastShort
import com.huanchengfly.tieba.post.ui.page.main.explore.ThreadClickListeners
import com.huanchengfly.tieba.post.ui.page.main.explore.exploreFeedItemModifier
import com.huanchengfly.tieba.post.ui.page.thread.ThreadLikeUiEvent
import com.huanchengfly.tieba.post.ui.widgets.compose.FeedCard
import com.huanchengfly.tieba.post.ui.widgets.compose.FeedCardPlaceholder
import com.huanchengfly.tieba.post.ui.widgets.compose.PullToRefreshBox
import com.huanchengfly.tieba.post.ui.widgets.compose.ThreadContentType
import com.huanchengfly.tieba.post.ui.widgets.compose.states.StateScreen

/**
 * Aggregate "置顶" feed mixing the latest active threads from the user's pinned forums.
 * Renders pure Flare segmented cards without any top bar of its own.
 */
@Composable
fun PinnedFeedPage(
    contentPadding: PaddingValues,
    threadClickListeners: ThreadClickListeners,
    onGoToForums: () -> Unit,
    modifier: Modifier = Modifier,
    gridState: LazyStaggeredGridState = rememberLazyStaggeredGridState(),
    viewModel: PinnedFeedViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    viewModel.uiEvent.collectUiEventWithLifecycle { event ->
        if (event is ThreadLikeUiEvent) {
            context.toastShort(event.toMessage(context))
        }
    }

    StateScreen(
        isEmpty = false,
        isLoading = false,
        error = uiState.error.takeIf { uiState.data.isEmpty() },
        onReload = viewModel::onRefresh,
        screenPadding = contentPadding,
    ) {
        val gridColumns = defaultGridCells()
        val isCardLayout = !gridColumns.isList

        PullToRefreshBox(
            isRefreshing = uiState.isLoading,
            onRefresh = viewModel::onRefresh,
            modifier = Modifier.padding(horizontal = 8.dp),
            contentPadding = contentPadding,
        ) {
            MaterialTheme(shapes = MaterialTheme.shapes.copy(
                small = RoundedCornerShape(M3ERadius.Media),
                extraSmall = RoundedCornerShape(M3ERadius.ExtraSmall),
            )) {
                FeedLazyVerticalStaggeredGrid(
                    columns = gridColumns,
                    state = gridState,
                    modifier = modifier.fillMaxSize(),
                    contentPadding = contentPadding + PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                    verticalItemSpacing = if (isCardLayout) 8.dp else 2.dp,
                    horizontalArrangement = Arrangement.spacedBy(if (isCardLayout) 8.dp else 0.dp),
                    isLoading = { uiState.isLoadingMore },
                    onLazyLoad = viewModel::onLoadMore.takeIf { uiState.hasMore && !uiState.isLoading },
                ) {
                    when {
                        uiState.data.isEmpty() && uiState.isLoading -> {
                            items(6, key = { "pinned_placeholder_$it" }, contentType = { ThreadContentType }) {
                                FeedCardPlaceholder()
                            }
                        }
                        uiState.data.isEmpty() -> {
                            singleLineItem(key = "pinned_empty_hint") {
                                Text(
                                    text = stringResource(R.string.tip_pin_feed_empty),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 48.dp, horizontal = 16.dp)
                                        .clickable(onClick = onGoToForums),
                                    textAlign = TextAlign.Center,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        else -> {
                            itemsIndexed(uiState.data, key = { _, it -> it.id }, ThreadContentType) { index, thread ->
                                FeedCard(
                                    modifier = Modifier.exploreFeedItemModifier(
                                        cardLayout = isCardLayout,
                                        position = M3EGroupPosition.of(index, uiState.data.size),
                                    ),
                                    thread = thread,
                                    onClick = threadClickListeners.onClicked,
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
        }
    }
}
