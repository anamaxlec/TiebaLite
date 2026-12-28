package com.huanchengfly.tieba.post.ui.page.thread

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import com.huanchengfly.tieba.post.core.ui.component.M3ECircularWavyProgress
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.plus
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyItemScope
import androidx.compose.foundation.lazy.LazyListItemInfo
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AlignVerticalTop
import androidx.compose.material.icons.rounded.Poll
import androidx.compose.material.icons.sharp.AccessTime
import androidx.compose.material.icons.sharp.Check
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.NonRestartableComposable
import androidx.compose.runtime.computedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateSetOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.fastForEachIndexed
import androidx.compose.ui.util.fastMap
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.huanchengfly.tieba.post.MacrobenchmarkConstant.testColumn
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.core.designsystem.theme.TiebaLiteTheme
import com.huanchengfly.tieba.post.core.designsystem.theme.M3ERadius
import com.huanchengfly.tieba.post.core.designsystem.theme.M3ESpacing
import com.huanchengfly.tieba.post.core.designsystem.theme.m3eCardContainer
import com.huanchengfly.tieba.post.core.designsystem.theme.m3eElevatedContainer
import com.huanchengfly.tieba.post.core.designsystem.theme.m3eGroupedItemContainer
import com.huanchengfly.tieba.post.core.designsystem.component.m3eFloatingToolbarBottomPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.background
import com.huanchengfly.tieba.post.core.navigation.LocalNavigator
import com.huanchengfly.tieba.post.core.navigation.Navigator
import com.huanchengfly.tieba.post.core.network.model.protos.PollOption
import com.huanchengfly.tieba.post.core.ui.context.LocalHabitSettings
import com.huanchengfly.tieba.post.core.ui.ProvideContentColor
import com.huanchengfly.tieba.post.core.ui.component.OutlinedIconTextButton
import com.huanchengfly.tieba.post.core.ui.modifier.clickableNoIndication
import com.huanchengfly.tieba.post.core.ui.modifier.onNotNull
import com.huanchengfly.tieba.post.ui.models.PostData
import com.huanchengfly.tieba.post.ui.models.ThreadPollInfo
import com.huanchengfly.tieba.post.ui.page.Destination.CopyText
import com.huanchengfly.tieba.post.ui.page.Destination.Thread
import com.huanchengfly.tieba.post.ui.page.Destination.UserProfile
import com.huanchengfly.tieba.post.ui.widgets.compose.LoadMoreIndicator
import com.huanchengfly.tieba.post.ui.widgets.compose.OriginThreadCard
import com.huanchengfly.tieba.post.ui.widgets.compose.SwipeUpLazyLoadColumn
import com.huanchengfly.tieba.post.ui.widgets.compose.defaultBottomIndicator
import com.huanchengfly.tieba.post.ui.widgets.compose.states.DefaultEmptyScreen
import com.huanchengfly.tieba.post.ui.widgets.compose.states.StateScreenScope
import com.huanchengfly.tieba.post.ui.widgets.compose.stickyHeaderBackground
import com.huanchengfly.tieba.post.utils.DateTimeUtils
import java.text.NumberFormat
import kotlin.time.Instant

sealed class Type(val key: String) {
    object FirstPost: Type("FirstPost")
    object Header: Type("ThreadHeader")
    object LoadPrevious: Type("LoadPreviousBtn")
    object Post: Type("") // Use PostData.id as item key
}

/**
 * Get [LazyListItemInfo.offset] of first visible post.
 *
 * @see ThreadViewModel.requestLoadPrevious
 * */
private fun LazyListState.firstVisiblePostOffset(): Int {
    val postItem = layoutInfo.visibleItemsInfo.firstOrNull { it.contentType === Type.Post }
    return postItem?.offset ?: 0
}

@Composable
private fun PollOption(
    title: String,
    percentage: String,
    num: Long,
    total: Long,
    polled: Boolean,
    onClick: (() -> Unit)? = null,
) {
    val colorScheme = MaterialTheme.colorScheme
    val progressColor = if (polled) colorScheme.secondaryContainer else colorScheme.m3eElevatedContainer.copy(alpha = 0.65f)

    Row(
        modifier = Modifier
            .clip(shape = CircleShape)
            .onNotNull(onClick) { clickable(onClick = it) }
            .drawBehind {
                drawRect(color = colorScheme.m3eGroupedItemContainer)
                if (num > 0 && total > 0) {
                    drawRect(
                        color = progressColor,
                        size = size.copy(width = size.width * num / total.toFloat()),
                    )
                }
            }
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AnimatedVisibility(polled) {
            Icon(
                imageVector = Icons.Sharp.Check,
                contentDescription = null,
                modifier = Modifier.padding(end = ButtonDefaults.IconSpacing).size(14.dp),
                tint = colorScheme.onSecondaryContainer,
            )
        }
        Text(
            text = title,
            modifier = Modifier.weight(1.0f),
            color = if (polled) colorScheme.onSecondaryContainer else LocalContentColor.current,
            maxLines = 1,
            style = MaterialTheme.typography.labelLarge,
        )

        Text(text = percentage, style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
private fun ThreadPoll(modifier: Modifier = Modifier, info: ThreadPollInfo, onPull: ((List<Int>) -> Unit)? = null) {
    val context = LocalContext.current
    val colorScheme = MaterialTheme.colorScheme
    val percentages = remember(info.options) {
        val numberFormat = NumberFormat.getNumberInstance()
        numberFormat.maximumFractionDigits = 0
        info.options.fastMap {
            "${numberFormat.format(it.num / info.totalPoll.toDouble() * 100)}%"
        }
    }
    // ID of polled option
    val polledIds = remember(info.polledValue) {
        mutableStateSetOf<Int>().apply {
            if (!info.polledValue.isNullOrEmpty()) addAll(info.polledValue)
        }
    }
    val pollEnabled = !info.isPolled && onPull != null && !info.isTimeExpired

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(M3ERadius.Card),
        color = MaterialTheme.colorScheme.m3eCardContainer,
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
        ) {
            Text(
                text = info.title ?: stringResource(R.string.text_poll_title),
                style = MaterialTheme.typography.titleMedium
            )
            Row {
                if (info.totalPoll > 0) {
                    Text(
                        text = stringResource(R.string.text_poll_votes, info.totalPoll),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }

                Text(
                    text = stringResource(if (info.isMulti) R.string.text_poll_multi else R.string.text_poll_single),
                    modifier = Modifier.padding(horizontal = 6.dp),
                    style = MaterialTheme.typography.bodyMedium
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            Column(
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                info.options.fastForEachIndexed { i, it ->
                    PollOption(
                        title = it.text,
                        percentage = percentages[i],
                        num = it.num,
                        total = info.totalPoll,
                        polled = polledIds.contains(it.id),
                        onClick = {
                            if (!pollEnabled || info.isLoading) return@PollOption
                            if (polledIds.contains(it.id)) {
                                polledIds -= it.id
                            } else {
                                if (!info.isMulti) polledIds.clear()
                                polledIds += it.id
                            }
                        },
                    )
                }
            }

            if (info.endTime > 0) {
                val endTime = remember {
                    DateTimeUtils.getRelativeTimeString(context, info.endTime)
                }
                ProvideContentColor(color = colorScheme.onSurfaceVariant) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.align(Alignment.End),
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Sharp.AccessTime, null, modifier = Modifier.size(14.dp))

                        Text(
                            text = stringResource(R.string.text_poll_end_time, endTime),
                            style = MaterialTheme.typography.labelMedium,
                        )
                    }
                }
            }

            if (pollEnabled) {
                AnimatedVisibility(
                    visible = remember { computedStateOf { polledIds.isNotEmpty() } }.value,
                    modifier = Modifier.align(Alignment.End),
                ) {
                    OutlinedIconTextButton(
                        onClick = { onPull(polledIds.toList()) },
                        modifier = Modifier.padding(top = 8.dp),
                        enabled = !info.isLoading,
                        border = ButtonDefaults.outlinedButtonBorder(enabled = true),
                        icon = {
                            if (info.isLoading) {
                                CircularProgressIndicator()
                            } else {
                                Icon(Icons.Rounded.Poll, contentDescription = null)
                            }
                        },
                    ) {
                        Text(text = stringResource(id = R.string.text_poll_title))
                    }
                }
            }
        }
    }
}

@Composable
internal fun StateScreenScope.ThreadContent(
    modifier: Modifier = Modifier,
    viewModel: ThreadViewModel,
    lazyListState: LazyListState,
    contentPadding: PaddingValues = PaddingValues.Zero,
    topAppBarScrollBehavior: TopAppBarScrollBehavior,
    useStickyHeader: Boolean, // Bug: StickyHeader doesn't respect content padding
    highlightedPostId: Long? = null,
) {
    val navigator = LocalNavigator.current
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val collectPid = state.thread?.collectMarkPid ?: -1
    val latestPosts = state.latestPosts
    val isLoadingMore = state.isLoadingMore
    val hasMore = state.pageData.hasMore
    val localUid = state.user?.id
    val immersiveMode = viewModel.isImmersiveMode
    val hideReply = LocalHabitSettings.current.hideReply
    val hideLike = LocalHabitSettings.current.hideLike
    val heroCoordinator = com.huanchengfly.tieba.post.core.ui.animation.LocalHeroTransitionCoordinator.current
    val clickListeners = remember(viewModel, navigator, localUid, collectPid, hideReply, hideLike, heroCoordinator) {
        createPostClickListeners(viewModel, navigator, localUid, collectPid, hideReply, hideLike, heroCoordinator)
    }

    val onSwipeUpRefresh: (() -> Unit)? = viewModel::requestLoadLatestPosts.takeIf {
        state.data.isNotEmpty() && state.sortType == ThreadSortType.BY_ASC
    }

    run {
        SwipeUpLazyLoadColumn(
            modifier = modifier
                .fillMaxSize()
                .testColumn(),
            state = lazyListState,
            contentPadding = contentPadding + PaddingValues(top = 4.dp),
            verticalArrangement = Arrangement.spacedBy(com.huanchengfly.tieba.post.core.ui.theme.m3eFeedCardVerticalGap),
            isLoading = isLoadingMore,
            onLoad = onSwipeUpRefresh,
            onLazyLoad = viewModel::requestLoadMore.takeIf { hasMore && state.data.isNotEmpty() },
            bottomIndicator = {
                if (onSwipeUpRefresh == null) {
                    defaultBottomIndicator(this, it)
                } else {
                    LoadMoreIndicator(noMore = !hasMore, onThreshold = it)
                }
            }
        ) {
            val replyCount = state.data.size + (latestPosts?.size ?: 0)
            val postItemContent: @Composable LazyItemScope.(index: Int, item: PostData) -> Unit = { index, post ->
                val pos = if (state.data.isEmpty()) com.huanchengfly.tieba.post.core.designsystem.theme.M3EGroupPosition.Single
                else com.huanchengfly.tieba.post.core.designsystem.theme.M3EGroupPosition.of(index, state.data.size)
                PostCard(
                    post = post,
                    immersiveMode = immersiveMode,
                    isCollected = post.id == collectPid,
                    clickListeners = clickListeners,
                    position = pos,
                    isHighlighted = highlightedPostId != null && post.id == highlightedPostId,
                )
            }

            item(key = Type.FirstPost.key, contentType = Type.FirstPost) {
                val firstPost = state.firstPost ?: return@item
                val isCollected = firstPost.id == collectPid
                Column {
                    PostCard(firstPost, immersiveMode, isCollected, clickListeners, position = com.huanchengfly.tieba.post.core.designsystem.theme.M3EGroupPosition.Single)

                    state.thread?.originThreadInfo?.let { info ->
                        OriginThreadCard(
                            originThreadInfo = info,
                            modifier = Modifier.padding(start = com.huanchengfly.tieba.post.core.ui.theme.m3eFeedOuterHorizontalPadding, end = com.huanchengfly.tieba.post.core.ui.theme.m3eFeedOuterHorizontalPadding, bottom = 0.dp)
                        ) {
                            val threadId = info.item.tid.toLong()
                            navigator.navigate(Thread(threadId, forumId = info.get { fid }))
                        }
                    }

                    state.thread?.pollInfo?.let { pollInfo ->
                        ThreadPoll(
                            modifier = Modifier.padding(start = com.huanchengfly.tieba.post.core.ui.theme.m3eFeedOuterHorizontalPadding, end = com.huanchengfly.tieba.post.core.ui.theme.m3eFeedOuterHorizontalPadding, bottom = 0.dp),
                            info = pollInfo,
                            onPull = viewModel::requestPollPost.takeIf { localUid != null },
                        )
                    }

                    Spacer(modifier = Modifier.height(1.dp))
                }
            }

            if (state.thread != null) {
                if (useStickyHeader) {
                    stickyHeader(key = Type.Header.key, contentType = Type.Header) {
                        val appbarState = topAppBarScrollBehavior.state
                        val colors = TiebaLiteTheme.topAppBarColors
                        ThreadHeader(
                            modifier = Modifier.stickyHeaderBackground(appbarState, colors, lazyListState),
                            uiState = state,
                            viewModel = viewModel
                        )
                    }
                } else {
                    item(key = Type.Header.key, contentType = Type.Header) {
                        ThreadHeader(uiState = state, viewModel = viewModel)
                    }
                }
            }

            if (state.sortType == ThreadSortType.BY_DESC && !latestPosts.isNullOrEmpty()) {
                itemsIndexed(latestPosts, key = { _, post -> "LatestPost_${post.id}" }) { idx, post -> postItemContent(idx, post) }
                postTipItem(isDesc = true)    // DESC tip on bottom
            }

            if (state.pageData.hasPrevious) {
                item(key = Type.LoadPrevious.key, contentType = Type.LoadPrevious) {
                    val prevPage = (state.pageData.current - 1).coerceAtLeast(1)
                    LoadPreviousButton(
                        isLoading = state.isLoadingMore,
                        previousPage = prevPage,
                    ) {
                        viewModel.requestLoadPrevious(offset = lazyListState.firstVisiblePostOffset())
                    }
                }
            }

            if (state.data.isEmpty()) {
                item(key = "EmptyTip") {
                    DefaultEmptyScreen(
                        modifier = Modifier.fillParentMaxHeight(fraction = 0.9f),
                        titleRes = if (state.seeLz) R.string.title_lz_empty else R.string.title_empty,
                        messageRes = R.string.message_turn_off_see_lz.takeIf { state.seeLz },
                    )
                }
            } else {
                itemsIndexed(items = state.data, key = { _, it -> it.id }, contentType = { _, _ -> Type.Post }) { index, post -> postItemContent(index, post) }
            }

            if (state.sortType != ThreadSortType.BY_DESC && !latestPosts.isNullOrEmpty()) {
                postTipItem(isDesc = false)  // ASC Tip on top
                itemsIndexed(items = latestPosts, key = { _, post -> "LatestPost_${post.id}" }) { idx, post -> postItemContent(idx, post) }
            }
        }
    }
}

/**
 * Original M3E centered tonal capsule chip for expanding previous thread pages.
 * Morphs cleanly in-place between the prompt state and an expressive wavy progress indicator.
 */
@Composable
private fun LoadPreviousButton(
    isLoading: Boolean,
    previousPage: Int = 1,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            onClick = onClick,
            enabled = !isLoading,
            shape = CircleShape,
            color = MaterialTheme.colorScheme.secondaryContainer,
            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
            shadowElevation = 0.dp,
            tonalElevation = 0.dp,
        ) {
            AnimatedContent(
                targetState = isLoading,
                transitionSpec = {
                    fadeIn(tween(140)) togetherWith fadeOut(tween(110))
                },
                label = "LoadPreviousCapsuleState",
            ) { loading ->
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (loading) {
                        M3ECircularWavyProgress(modifier = Modifier.size(16.dp))
                        Text(
                            text = "加载前序楼层中…",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Medium,
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.KeyboardArrowUp,
                            contentDescription = stringResource(id = R.string.btn_load_previous),
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = "展开前序楼层 · 第 $previousPage 页",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }
        }
    }
}

private fun LazyListScope.postTipItem(isDesc: Boolean) = this.item("LatestPostsTip") {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .weight(1f)
                .height(0.5.dp)
                .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
        )
        Text(
            text = stringResource(if (isDesc) R.string.above_is_latest_post else R.string.below_is_latest_post),
            color = MaterialTheme.colorScheme.secondary,
            style = MaterialTheme.typography.bodySmall,
        )
        Box(
            modifier = Modifier
                .weight(1f)
                .height(0.5.dp)
                .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
        )
    }
}

private fun createPostClickListeners(
    viewModel: ThreadViewModel,
    navigator: Navigator,
    localUid: Long?,
    collectPid: Long,
    hideReply: Boolean,
    hideLike: Boolean,
    heroCoordinator: com.huanchengfly.tieba.post.core.ui.animation.HeroTransitionCoordinator?,
): PostClickListeners {
    val loggedIn = localUid != null
    val onUserClickedListener: (PostData) -> Unit = {
        if (it.author.id > 0) {
            val transitionKey = com.huanchengfly.tieba.post.core.ui.animation.HeroTransitionKeys.postUser(it.id, it.author.id)
            heroCoordinator?.activateUser(transitionKey)
            navigator.navigate(UserProfile(user = it.author, transitionKey = transitionKey))
        }
    }

    return if (loggedIn) {
        PostClickListeners(
            onUserClick = onUserClickedListener,
            onLikeClick = viewModel::onPostLikeClicked.takeUnless { hideLike },
            onReplyClick = viewModel::onReplyClicked.takeUnless { hideReply },
            onSubPostReplyClick = viewModel::onReplySubPost.takeUnless { hideReply },
            onOpenSubPosts = viewModel::onOpenSubPost,
            onMenuCopyClick = {
                navigator.navigate(CopyText(it))
            },
            onMenuFavoriteClick = { post ->
                val isPostCollected = post.id == collectPid
                if (isPostCollected) {
                    viewModel.removeFromCollections()
                } else {
                    viewModel.updateCollections(markedPost = post)
                }
            },
            onMenuDeleteClick = viewModel::onDeletePost
        )
    } else {
        PostClickListeners(
            onUserClick = onUserClickedListener,
            onLikeClick = viewModel::onPostLikeClicked.takeUnless { hideLike },
            onOpenSubPosts = viewModel::onOpenSubPost,
            onMenuCopyClick = {
                navigator.navigate(CopyText(it))
            }
        )
    }
}

@NonRestartableComposable
@Composable
private fun SelectableText(modifier: Modifier = Modifier, text: String, selected: Boolean) {
    Text(
        text = text,
        modifier = modifier,
        fontSize = 13.sp,
        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
        color = MaterialTheme.colorScheme.run { if (selected) onSurface else onSurfaceVariant },
    )
}

/**
 * Clean section header showing only the reply count — all reading controls (see-LZ, sort, collect)
 * live exclusively in the thumb-friendly floating bottom capsule dock with zero duplication.
 */
@Composable
fun ThreadHeader(
    modifier: Modifier = Modifier,
    replyNum: Int,
    @ThreadSortType sortType: Int = ThreadSortType.BY_ASC,
    onSortTypeChanged: (Int) -> Unit = {},
    isSeeLz: Boolean,
    onSeeLzChanged: () -> Unit = {},
) = Row(
    modifier = modifier
        .fillMaxWidth()
        .padding(start = 14.dp, end = 14.dp, top = 8.dp, bottom = 6.dp),
    verticalAlignment = Alignment.CenterVertically,
) {
    Text(
        text = stringResource(R.string.title_thread_header, replyNum.toString()),
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@NonRestartableComposable
@Composable
fun ThreadHeader(
    modifier: Modifier = Modifier,
    uiState: ThreadUiState,
    viewModel: ThreadViewModel,
) {
    ThreadHeader(
        modifier = modifier,
        replyNum = uiState.thread?.replyNum ?: 0,
        sortType = uiState.sortType,
        onSortTypeChanged = viewModel::onSortChanged,
        isSeeLz = uiState.seeLz,
        onSeeLzChanged = viewModel::onSeeLzChanged
    )
}

@Preview("LoadPreviousButton")
@Composable
private fun LoadPreviousButtonPreview() {
    TiebaLiteTheme {
        Column {
            LoadPreviousButton(isLoading = false, onClick = {})
            LoadPreviousButton(isLoading = true, onClick = {})
        }
    }
}

@Preview("PostTipItem")
@Composable
private fun PostTipItemPreview() {
    TiebaLiteTheme {
        LazyColumn {
            postTipItem(true)
        }
    }
}

@Preview("ThreadHeader")
@Composable
private fun ThreadHeaderPreview() {
    TiebaLiteTheme {
        ThreadHeader(replyNum = 999, isSeeLz = true, onSeeLzChanged = {})
    }
}

@Preview("ThreadPoll")
@Composable
private fun ThreadPollPreview() = TiebaLiteTheme {
    ThreadPoll(
        info = ThreadPollInfo(
            title = "来投票",
            totalPoll = 173,
            options = listOf(
                PollOption(id = 0, num=143, text="Test 1"),
                PollOption(id = 1, num=25, text="Test 2"),
                PollOption(id = 2, num=5, text="Test 3"),
            ),
            endTime = Instant.parse("2020-08-30T18:00:00Z").toEpochMilliseconds(),
            polledValue = listOf(0, 2),
        ),
    )
}
