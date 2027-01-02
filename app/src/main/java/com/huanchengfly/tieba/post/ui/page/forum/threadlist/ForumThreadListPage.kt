package com.huanchengfly.tieba.post.ui.page.forum.threadlist

import androidx.compose.foundation.background
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.plus
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.arch.collectCommonUiEventWithLifecycle
import com.huanchengfly.tieba.post.arch.onGlobalEvent
import com.huanchengfly.tieba.post.core.navigation.LocalBackButtonState
import com.huanchengfly.tieba.post.core.designsystem.component.M3EGroupedCard
import com.huanchengfly.tieba.post.core.designsystem.theme.m3eGroupedShape
import com.huanchengfly.tieba.post.core.designsystem.theme.M3EFeedTokens
import com.huanchengfly.tieba.post.core.designsystem.theme.M3EGroupPosition
import com.huanchengfly.tieba.post.core.designsystem.theme.M3ERadius
import com.huanchengfly.tieba.post.core.designsystem.theme.M3ESpacing
import com.huanchengfly.tieba.post.core.designsystem.theme.m3eCardContainer
import com.huanchengfly.tieba.post.core.ui.component.M3EPillTag
import com.huanchengfly.tieba.post.ui.models.ThreadItem
import com.huanchengfly.tieba.post.ui.page.forum.ForumListRefreshLogic
import com.huanchengfly.tieba.post.ui.page.forum.threadlist.ForumThreadListViewModel.Companion.ForumVMFactory
import com.huanchengfly.tieba.post.ui.page.main.explore.ThreadClickListeners
import com.huanchengfly.tieba.post.ui.widgets.compose.BlockTip
import com.huanchengfly.tieba.post.ui.widgets.compose.BlockableContent
import com.huanchengfly.tieba.post.ui.widgets.compose.Container
import com.huanchengfly.tieba.post.ui.models.ThreadReadUiState
import com.huanchengfly.tieba.post.ui.widgets.compose.FeedCard
import com.huanchengfly.tieba.post.ui.widgets.compose.ThreadQuickActionHost
import com.huanchengfly.tieba.post.ui.widgets.compose.ThreadQuickActionLogic
import com.huanchengfly.tieba.post.ui.widgets.compose.LoadMoreIndicator
import com.huanchengfly.tieba.post.ui.widgets.compose.SwipeUpLazyLoadColumn
import com.huanchengfly.tieba.post.ui.widgets.compose.ThreadContentType
import com.huanchengfly.tieba.post.ui.widgets.compose.PullToRefreshBox
import com.huanchengfly.tieba.post.ui.widgets.compose.states.StateScreen
import java.util.Objects

@Composable
private fun TopThreadItem(
    title: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    type: String = stringResource(id = R.string.content_top),
    isPinnedGroup: Boolean = true,
    position: M3EGroupPosition = M3EGroupPosition.Single,
) {
    if (isPinnedGroup) {
        M3EGroupedCard(
            position = position,
            onClick = onClick,
            modifier = modifier,
            containerColor = MaterialTheme.colorScheme.m3eCardContainer,
            contentPadding = PaddingValues(horizontal = M3ESpacing.Lg, vertical = M3ESpacing.Md),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(M3ESpacing.Md),
            ) {
                M3EPillTag(
                    text = type,
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    } else {
        Surface(
            onClick = onClick,
            modifier = modifier,
            shape = com.huanchengfly.tieba.post.core.ui.theme.m3eFeedCardShape(position),
            color = MaterialTheme.colorScheme.m3eCardContainer,
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(M3ESpacing.Md),
            ) {
                M3EPillTag(
                    text = type,
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

private val ThreadBlockedTip: @Composable BoxScope.() -> Unit = {
    BlockTip(
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
        text = {
            Text(text = stringResource(id = R.string.tip_blocked_thread))
        },
    )
}

@Composable
fun ForumThreadList(
    modifier: Modifier = Modifier,
    threadClickListeners: ThreadClickListeners,
    onForumRuleClicked: () -> Unit,
    forumId: Long,
    forumName: String,
    type: ForumType,
    initialSortType: Int,
    forumRuleTitle: String?,
    contentPadding: PaddingValues,
    listState: LazyListState = rememberLazyListState(),
    viewModel: ForumThreadListViewModel = hiltViewModel<ForumThreadListViewModel, ForumVMFactory>(
        key = Objects.hash(forumId, forumName, type).toString(),
    ) {
        it.create(forumName, forumId, type, initialSortType)
    },
) {
    viewModel.uiEvent.collectCommonUiEventWithLifecycle()

    onGlobalEvent<ForumThreadListUiEvent.Refresh>(
        filter = { it.type == type },
    ) {
        viewModel.onRefresh()
    }

    if (type == ForumType.Good) {
        onGlobalEvent<ForumThreadListUiEvent.ClassifyChanged> {
            viewModel.onClassifyIdChanged(classifyId = it.goodClassifyId)
        }
    } else {
        onGlobalEvent<ForumThreadListUiEvent.SortTypeChanged> {
            viewModel.onSortTypeChanged(sortType = it.sortType)
        }
    }

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var quickActionThread by remember { mutableStateOf<ThreadItem?>(null) }
    val hasThreads = uiState.threads.isNotEmpty()

    // Sort switch completed: jump back to the top only when the list had scrolled away.
    val initialScrollResetSignal = remember { uiState.scrollResetSignal }
    LaunchedEffect(uiState.scrollResetSignal) {
        if (uiState.scrollResetSignal != initialScrollResetSignal &&
            ForumListRefreshLogic.shouldScrollToTop(
                firstVisibleItemIndex = listState.firstVisibleItemIndex,
                firstVisibleItemScrollOffset = listState.firstVisibleItemScrollOffset,
            )
        ) {
            listState.scrollToItem(0)
        }
    }

    PullToRefreshBox(
        isRefreshing = ForumListRefreshLogic.showPullRefreshIndicator(uiState.isRefreshing, hasThreads),
        onRefresh = viewModel::onRefresh,
        modifier = Modifier.fillMaxSize(),
        contentPadding = contentPadding,
        enabled = hasThreads,
    ) {
    StateScreen(
        isEmpty = uiState.threads.isEmpty(),
        isLoading = ForumListRefreshLogic.showCenterLoading(uiState.isRefreshing, hasThreads),
        error = uiState.error,
        screenPadding = contentPadding,
    ) {
        val hideBlocked by viewModel.hideBlocked.collectAsStateWithLifecycle()

        Container(fluid = !LocalBackButtonState.current) {
                        val cardGap = com.huanchengfly.tieba.post.core.ui.theme.m3eFeedCardVerticalGap
            SwipeUpLazyLoadColumn(
                modifier = modifier.fillMaxSize(),
                state = listState,
                contentPadding = contentPadding + PaddingValues(top = 4.dp),
                verticalArrangement = Arrangement.spacedBy(cardGap),
                isLoading = uiState.isLoadingMore,
                onLoad = viewModel::loadMore,
                onLazyLoad = viewModel::loadMore.takeIf { uiState.hasMore },
                bottomIndicator = {
                    LoadMoreIndicator(noMore = !uiState.hasMore, onThreshold = it)
                },
            ) {
                val feedHorizontal = M3EFeedTokens.OuterHorizontalPadding
                forumRuleTitle?.let { rule ->
                    if (rule.isNotEmpty()) {
                        item(key = "ForumRule") {
                            androidx.compose.material3.Surface(
                                onClick = onForumRuleClicked,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = feedHorizontal, vertical = 2.dp),
                                shape = androidx.compose.foundation.shape.RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f),
                                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                shadowElevation = 0.dp,
                                tonalElevation = 0.dp,
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    androidx.compose.material3.Surface(
                                        shape = androidx.compose.foundation.shape.CircleShape,
                                        color = MaterialTheme.colorScheme.primaryContainer,
                                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                    ) {
                                        Text(
                                            text = stringResource(id = R.string.desc_forum_rule),
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                        )
                                    }
                                    Text(
                                        text = rule,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium,
                                        maxLines = 1,
                                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                            }
                        }
                    }
                }

                forumThreadList(
                    threads = uiState.threads,
                    threadClickListeners = threadClickListeners,
                    onLikeClicked = viewModel::onThreadLikeClicked,
                    hideBlocked = hideBlocked,
                    readStates = uiState.readStates,
                    onThreadLongClick = { quickActionThread = it },
                )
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

fun LazyListScope.forumThreadList(
    threads: List<ThreadItem>,
    threadClickListeners: ThreadClickListeners,
    onLikeClicked: (ThreadItem) -> Unit,
    hideBlocked: Boolean = false,
    readStates: Map<Long, ThreadReadUiState> = emptyMap(),
    onThreadLongClick: ((ThreadItem) -> Unit)? = null,
) {
    // Top pinned block and regular feed block each form their own continuous segmented group.
    val outerH = M3EFeedTokens.OuterHorizontalPadding
    val topCount = threads.takeWhile { it.isTop }.size
    val regularCount = threads.size - topCount
    itemsIndexed(threads, key = { _, it -> it.id }, ThreadContentType) { index, thread ->
        if (thread.isTop) {
            TopThreadItem(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        start = outerH,
                        end = outerH,
                        bottom = if (index == topCount - 1 && regularCount > 0) 2.dp else 0.dp,
                    ),
                title = thread.title,
                onClick = { threadClickListeners.onClicked(thread) },
                position = M3EGroupPosition.of(index = index, count = topCount),
            )
        } else {
            val regularIndex = index - topCount
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = outerH, end = outerH),
            ) {
                BlockableContent(
                    blocked = thread.blocked,
                    blockedTip = ThreadBlockedTip,
                    hideBlockedContent = hideBlocked,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(
                            com.huanchengfly.tieba.post.core.designsystem.theme.m3eFeedItemShape(
                                position = M3EGroupPosition.of(index = regularIndex, count = regularCount),
                            )
                        ),
                ) {
                    FeedCard(
                        thread = thread,
                        modifier = Modifier,
                        containerShape = com.huanchengfly.tieba.post.core.designsystem.theme.m3eFeedItemShape(
                            position = M3EGroupPosition.of(index = regularIndex, count = regularCount),
                        ),
                        readState = readStates[thread.id],
                        onClick = threadClickListeners.onClicked,
                        onLongClick = onThreadLongClick?.let { callback -> { callback(thread) } },
                        onLike = onLikeClicked,
                        onClickReply = threadClickListeners.onReplyClicked,
                        onClickUser = threadClickListeners.onAuthorClicked,
                        onClickForum = null, // Hide redundant forum badge inside forum thread list
                        cardDivider = false,
                        onClickOriginThread = threadClickListeners.onOriginThreadClicked,
                    )
                }
            }
        }
    }
}
