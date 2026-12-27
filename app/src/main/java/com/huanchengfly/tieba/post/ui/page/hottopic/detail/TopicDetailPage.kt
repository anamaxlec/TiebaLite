package com.huanchengfly.tieba.post.ui.page.hottopic.detail

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.runtime.Composable
import androidx.compose.runtime.computedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.ui.LocalNavAnimatedContentScope
import coil3.compose.AsyncImage
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.arch.CommonUiEvent
import com.huanchengfly.tieba.post.arch.collectUiEventWithLifecycle
import com.huanchengfly.tieba.post.arch.isOverlapping
import com.huanchengfly.tieba.post.core.designsystem.theme.TiebaLiteTheme
import com.huanchengfly.tieba.post.core.designsystem.util.isTranslucent
import com.huanchengfly.tieba.post.core.network.model.TopicInfoBean
import com.huanchengfly.tieba.post.core.ui.component.M3EBackButton
import com.huanchengfly.tieba.post.core.ui.component.M3ETopAppBar
import com.huanchengfly.tieba.post.core.ui.component.m3eTopAppBarColors
import com.huanchengfly.tieba.post.core.ui.util.isListDetail
import com.huanchengfly.tieba.post.core.ui.util.m3eSmoothScrollToTop
import com.huanchengfly.tieba.post.core.ui.util.toastShort
import com.huanchengfly.tieba.post.ui.page.hottopic.detail.TopicDetailViewModel.Companion.TopicDetailVmFactory
import com.huanchengfly.tieba.post.ui.page.hottopic.detail.TopicDetailViewModel.Companion.feedId
import com.huanchengfly.tieba.post.ui.page.main.explore.ThreadClickListeners
import com.huanchengfly.tieba.post.ui.page.main.explore.personalized.ThreadBlockedTip
import com.huanchengfly.tieba.post.ui.page.thread.ThreadLikeUiEvent
import com.huanchengfly.tieba.post.ui.utils.rememberScrollOrientationConnection
import com.huanchengfly.tieba.post.ui.widgets.compose.BlockableContent
import com.huanchengfly.tieba.post.ui.widgets.compose.BlurScaffold
import com.huanchengfly.tieba.post.ui.widgets.compose.CollapsingTopAppBar
import com.huanchengfly.tieba.post.ui.widgets.compose.Container
import com.huanchengfly.tieba.post.ui.widgets.compose.DefaultBackToTopFAB
import com.huanchengfly.tieba.post.ui.widgets.compose.FeedCard
import com.huanchengfly.tieba.post.core.designsystem.theme.m3eCardContainer
import com.huanchengfly.tieba.post.core.designsystem.theme.m3ePageCanvas
import com.huanchengfly.tieba.post.core.designsystem.theme.M3ERadius
import com.huanchengfly.tieba.post.core.designsystem.theme.m3eGroupedShape
import com.huanchengfly.tieba.post.core.designsystem.theme.M3EGroupPosition
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.ui.unit.Dp
import androidx.compose.foundation.layout.plus
import com.huanchengfly.tieba.post.core.ui.component.M3EPillTag
import com.huanchengfly.tieba.post.ui.widgets.compose.PullToRefreshBox
import com.huanchengfly.tieba.post.ui.widgets.compose.SwipeUpLazyLoadColumn
import com.huanchengfly.tieba.post.ui.widgets.compose.defaultBottomIndicator
import com.huanchengfly.tieba.post.ui.widgets.compose.states.StateScreen
import com.huanchengfly.tieba.post.utils.StringUtil.getShortNumString
import kotlinx.coroutines.launch

@Composable
fun TopicDetailPage(
    topicId: Long,
    topicName: String,
    onBack: () -> Unit = {},
    threadClickListeners: ThreadClickListeners,
    viewModel: TopicDetailViewModel = hiltViewModel<TopicDetailViewModel, TopicDetailVmFactory> {
        it.create(topicId, topicName)
    }
) {
    val animatedContentScope = LocalNavAnimatedContentScope.current
    val lazyListState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    viewModel.uiEvent.collectUiEventWithLifecycle {
        when (it) {
            is TopicDetailUiEvent.RefreshSuccess -> coroutineScope.launch {
                lazyListState.m3eSmoothScrollToTop()
            }

            is ThreadLikeUiEvent -> toastShort(it.toMessage(context = this))

            is CommonUiEvent.ToastError -> toastShort(R.string.toast_exception, it.message)
        }
    }
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    val scrollOrientationConnection = rememberScrollOrientationConnection()

    BlurScaffold(
        backgroundColor = MaterialTheme.colorScheme.m3ePageCanvas,
        topHazeBlock = {
            blurEnabled = scrollBehavior.isOverlapping && !animatedContentScope.transition.isRunning
        },
        topBar = {
            val info = uiState.topicInfo
            if (info != null) {
                TopicToolbar(topicInfo = info, onBack = onBack, scrollBehavior = scrollBehavior)
            } else {
                M3ETopAppBar(
                    title = stringResource(id = R.string.title_topic, topicName),
                    onBack = onBack,
                    scrollBehavior = scrollBehavior,
                )
            }
        },
        floatingActionButton = {
            val fabVisible by remember {
                computedStateOf { lazyListState.canScrollBackward && scrollOrientationConnection.isScrollingForward }
            }
            DefaultBackToTopFAB(visible = fabVisible) {
                coroutineScope.launch {
                    lazyListState.m3eSmoothScrollToTop()
                    scrollBehavior.state.contentOffset = 0f
                }
            }
        },
    ) { contentPadding ->
        StateScreen(
            modifier = Modifier.fillMaxSize(),
            isEmpty = uiState.isEmpty,
            isLoading = uiState.isRefreshing && uiState.isEmpty,
            error = uiState.error,
            onReload = viewModel::onRefresh
        ) {
            val hideBlockedContent by viewModel.hideBlockedContent.collectAsStateWithLifecycle()
            PullToRefreshBox(
                isRefreshing = uiState.isRefreshing,
                onRefresh = viewModel::onRefresh,
                contentPadding = contentPadding,
            ) {
                Container(
                    modifier = Modifier
                        .nestedScroll(connection = scrollOrientationConnection)
                        .nestedScroll(scrollBehavior.nestedScrollConnection),
                    fluid = isListDetail(),
                ) {
                    SwipeUpLazyLoadColumn(
                        modifier = Modifier.fillMaxSize(),
                        state = lazyListState,
                        contentPadding = contentPadding + PaddingValues(top = 4.dp, bottom = 88.dp),
                        verticalArrangement = Arrangement.spacedBy(com.huanchengfly.tieba.post.core.ui.theme.m3eFeedCardVerticalGap),
                        isLoading = uiState.isLoadingMore,
                        onLazyLoad = viewModel::onLoadMore.takeIf { uiState.hasMore },
                        bottomIndicator = defaultBottomIndicator,
                    ) {
                        itemsIndexed(
                            items = uiState.threads,
                            key = { _, item -> item.feedId },
                        ) { index, item ->
                            BlockableContent(
                                blocked = item.blocked,
                                blockedTip = ThreadBlockedTip,
                                modifier = Modifier.fillMaxWidth(),
                                hideBlockedContent = hideBlockedContent
                            ) {
                                FeedCard(
                                    modifier = Modifier
                                        .padding(horizontal = com.huanchengfly.tieba.post.core.ui.theme.m3eFeedOuterHorizontalPadding)
                                        .clip(com.huanchengfly.tieba.post.core.ui.theme.m3eFeedCardShape(M3EGroupPosition.of(index, uiState.threads.size)))
                                        .background(MaterialTheme.colorScheme.m3eCardContainer),
                                    thread = item,
                                    onClick = threadClickListeners.onClicked,
                                    onLike = viewModel::onThreadLikeClicked,
                                    onClickReply = threadClickListeners.onReplyClicked,
                                    onClickUser = threadClickListeners.onAuthorClicked,
                                    onClickForum = threadClickListeners.onForumClicked,
                                    cardDivider = false,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private val TopicToolbarExpandedHeight = 180.dp

@Composable
private fun TopicToolbar(
    modifier: Modifier = Modifier,
    topicInfo: TopicInfoBean,
    scrollBehavior: TopAppBarScrollBehavior? = null,
    onBack: () -> Unit = {},
) {
    val topAppBarColors = m3eTopAppBarColors()

    Box(
        modifier = modifier,
    ) {
        if (!TiebaLiteTheme.colorScheme.isTranslucent && !isListDetail()) {
            val gradientColors = listOf(
                Color.Transparent,
                topAppBarColors.containerColor.copy(alpha = 0.5f),
                topAppBarColors.containerColor.copy(alpha = 0.9f),
                topAppBarColors.containerColor,
            )

            AsyncImage(
                model = topicInfo.topicImage,
                contentDescription = null,
                modifier = Modifier
                    .matchParentSize()
                    .drawWithContent {
                        if (scrollBehavior == null || scrollBehavior.state.collapsedFraction < 1) {
                            drawContent()
                            drawRect(brush = Brush.verticalGradient(colors = gradientColors))
                        }
                    }
                ,
                contentScale = ContentScale.Crop
            )
        }

        CollapsingTopAppBar(
            title = {
                Text(
                    text = stringResource(id = R.string.title_topic, topicInfo.topicName),
                    autoSize = TextAutoSize.StepBased(8.sp, LocalTextStyle.current.fontSize),
                    overflow = TextOverflow.Ellipsis,
                    maxLines = 1,
                )
            },
            subtitle = {
                Row(
                    modifier = Modifier.padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    if (topicInfo.idxNum > 0) {
                        M3EPillTag(text = stringResource(id = R.string.topic_index, topicInfo.idxNum))
                    }

                    M3EPillTag(text = stringResource(id = R.string.hot_num, topicInfo.discussNum.getShortNumString()))
                }
            },
            navigationIcon = {
                M3EBackButton(
                    onClick = onBack,
                    modifier = Modifier.padding(start = 8.dp),
                )
            },
            expandedHeight = TopicToolbarExpandedHeight,
            colors = topAppBarColors.copy(
                containerColor = topAppBarColors.containerColor.copy(0.01f) // 99% Transparent
            ),
            scrollBehavior = scrollBehavior,
            collapsibleExtraContent = true,
        ) {
            if (topicInfo.topicDesc.isNotEmpty()) {
                Text(
                    text = topicInfo.topicDesc,
                    modifier = Modifier.padding(start = 8.dp, end = 8.dp, bottom = 8.dp),
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }
    }
}