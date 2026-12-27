package com.huanchengfly.tieba.post.ui.page.main.notifications.list

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.plus
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.Badge
import androidx.compose.material3.Surface
import com.huanchengfly.tieba.post.core.designsystem.theme.M3ERadius
import com.huanchengfly.tieba.post.core.designsystem.theme.M3ESpacing
import com.huanchengfly.tieba.post.core.designsystem.theme.m3eCardContainer
import com.huanchengfly.tieba.post.core.designsystem.theme.m3eElevatedContainer
import com.huanchengfly.tieba.post.core.designsystem.theme.m3ePageCanvas
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.size
import com.huanchengfly.tieba.post.core.designsystem.theme.M3EGroupPosition
import com.huanchengfly.tieba.post.core.designsystem.theme.m3eGroupedShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.NavKey
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.arch.LoadStatus
import com.huanchengfly.tieba.post.arch.PagerState
import com.huanchengfly.tieba.post.core.data.model.NotificationsType
import com.huanchengfly.tieba.post.core.network.Error
import com.huanchengfly.tieba.post.core.network.exception.getErrorCode
import com.huanchengfly.tieba.post.ui.models.message.MessageItemData
import com.huanchengfly.tieba.post.ui.page.Destination
import com.huanchengfly.tieba.post.ui.page.main.notifications.list.NotificationsListViewModel.Companion.NotificationsListVmFactory
import com.huanchengfly.tieba.post.ui.widgets.compose.BasicPbContentText
import com.huanchengfly.tieba.post.ui.widgets.compose.BlockTip
import com.huanchengfly.tieba.post.ui.widgets.compose.BlockableContent
import com.huanchengfly.tieba.post.ui.widgets.compose.PullToRefreshBox
import com.huanchengfly.tieba.post.ui.widgets.compose.SwipeUpLazyLoadColumn
import com.huanchengfly.tieba.post.ui.widgets.compose.UserHeader
import com.huanchengfly.tieba.post.ui.widgets.compose.defaultBottomIndicator
import com.huanchengfly.tieba.post.ui.widgets.compose.states.StateScreen
import com.huanchengfly.tieba.post.utils.DateTimeUtils
import com.huanchengfly.tieba.post.utils.LocalAccount
import java.util.Objects

@Composable
fun NotificationsListPage(
    modifier: Modifier = Modifier,
    type: NotificationsType,
    onNavigate: (NavKey) -> Unit,
    listState: LazyListState = rememberLazyListState(),
    contentPadding: PaddingValues = PaddingValues.Zero,
    viewModel: NotificationsListViewModel = hiltViewModel<NotificationsListViewModel, NotificationsListVmFactory>(
        key = Objects.hash(type.name, LocalAccount.current?.uid).toString(),
        creationCallback = { factory -> factory.create(type) }
    ),
) {
    val uiState by viewModel.state.collectAsStateWithLifecycle()
    val isRefreshing = uiState.refresh == LoadStatus.Loading
    val error = (uiState.refresh as? LoadStatus.Error)?.error

    StateScreen(
        isLoading = isRefreshing,
        isEmpty = uiState.items.isEmpty(),
        error = error,
        onReload = viewModel::refresh.takeIf { error?.getErrorCode() != Error.ERROR_NOT_LOGGED_IN },
        screenPadding = contentPadding,
    ) {
        val hideBlocked by viewModel.hideBlocked.collectAsStateWithLifecycle()

        NotificationsListContent(
            modifier = modifier,
            type = type,
            onNavigate = onNavigate,
            listState = listState,
            hideBlocked = hideBlocked,
            contentPadding = contentPadding,
            uiState = uiState,
            onRefresh = viewModel::refresh,
            onLoadMore = viewModel::loadMore
        )
    }
}

@Composable
private fun NotificationsListContent(
    modifier: Modifier = Modifier,
    type: NotificationsType,
    onNavigate: (NavKey) -> Unit,
    listState: LazyListState = rememberLazyListState(),
    hideBlocked: Boolean = false,
    contentPadding: PaddingValues = PaddingValues.Zero,
    uiState: PagerState<MessageItemData>,
    onRefresh: () -> Unit,
    onLoadMore: () -> Unit,
) {
    val context = LocalContext.current
    val isRefreshing = uiState.refresh == LoadStatus.Loading
    val isAppending = uiState.append == LoadStatus.Loading

    PullToRefreshBox(
        isRefreshing = isRefreshing,
        onRefresh = onRefresh,
        modifier = Modifier.fillMaxSize(),
        contentPadding = contentPadding,
    ) {
        val blockedTip: @Composable BoxScope.() -> Unit = {
            BlockTip { Text(text = stringResource(id = R.string.tip_blocked_message)) }
        }

        val groupedItems = uiState.items
        SwipeUpLazyLoadColumn(
            modifier = modifier.fillMaxSize(),
            state = listState,
            contentPadding = contentPadding + PaddingValues(horizontal = M3ESpacing.ScreenHorizontal, vertical = M3ESpacing.Sm),
            verticalArrangement = Arrangement.spacedBy(M3ESpacing.GroupItemGap),
            isLoading = isAppending,
            onLazyLoad = onLoadMore.takeIf { uiState.hasMore && !isAppending },
            bottomIndicator = defaultBottomIndicator,
        ) {
            itemsIndexed(items = groupedItems, key = { _, it -> it.lazyListItemKey }) { index, info ->
                val isRecent = (System.currentTimeMillis() / 1000 - info.time) in 0..86400
                val containerColor = if (isRecent) {
                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
                } else {
                    MaterialTheme.colorScheme.m3eCardContainer
                }
                BlockableContent(
                    blocked = info.isBlocked,
                    blockedTip = blockedTip,
                    hideBlockedContent = hideBlocked
                ) {
                    Surface(
                        onClick = {
                            val route = if (info.isFloor) {
                                Destination.SubPosts(
                                    threadId = info.threadId,
                                    postId = 0,
                                    subPostId = info.postId,
                                    isSheet = false,
                                )
                            } else {
                                Destination.Thread(threadId = info.threadId, postId = info.postId)
                            }
                            onNavigate(route)
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = m3eGroupedShape(
                            position = M3EGroupPosition.of(index = index, count = groupedItems.size),
                        ),
                        color = containerColor,
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = M3ESpacing.Lg, vertical = M3ESpacing.Md),
                            verticalArrangement = Arrangement.spacedBy(M3ESpacing.Sm),
                        ) {
                            UserHeader(
                                name = info.replyUser.nameShow,
                                avatar = info.replyUser.avatarUrl,
                                onClick = {
                                    onNavigate(Destination.UserProfile(info.replyUser.id))
                                },
                                desc = remember { DateTimeUtils.getRelativeTimeString(context, info.time) }
                            ) {
                                if (isRecent) {
                                    Box(
                                        modifier = Modifier
                                            .padding(start = 8.dp)
                                            .size(8.dp)
                                            .background(MaterialTheme.colorScheme.primary, CircleShape),
                                    )
                                }
                            }

                            if (info.content != null) {
                                BasicPbContentText(text = info.content)
                            }

                            val quoteText = if (type == NotificationsType.ReplyMe && info.isFloor) {
                                info.quoteContent
                            } else {
                                info.title
                            }
                            if (!quoteText.isNullOrEmpty()) {
                                BasicPbContentText(
                                    text = quoteText,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(M3ERadius.Small))
                                        .clickable {
                                            val route = if (info.isFloor) {
                                                Destination.SubPosts(
                                                    threadId = info.threadId,
                                                    postId = info.quotePid ?: 0,
                                                    subPostId = info.postId,
                                                    isSheet = false,
                                                )
                                            } else {
                                                Destination.Thread(info.threadId)
                                            }
                                            onNavigate(route)
                                        }
                                        .background(MaterialTheme.colorScheme.m3eElevatedContainer.copy(alpha = 0.65f))
                                        .padding(M3ESpacing.Md),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontSize = 12.sp,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
