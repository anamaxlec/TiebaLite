package com.huanchengfly.tieba.post.ui.page.subposts

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.plus
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.VerticalAlignTop
import androidx.compose.runtime.derivedStateOf
import com.huanchengfly.tieba.post.core.designsystem.component.M3ECapsuleAction
import com.huanchengfly.tieba.post.core.designsystem.component.M3ECapsuleStatusChip
import com.huanchengfly.tieba.post.core.designsystem.component.M3EContextualCapsuleBar
import com.huanchengfly.tieba.post.core.designsystem.component.M3EDualIslandActionFab
import com.huanchengfly.tieba.post.core.designsystem.component.rememberM3EReduceMotion
import com.huanchengfly.tieba.post.core.designsystem.theme.M3EMetrics
import com.huanchengfly.tieba.post.core.ui.util.m3eSmoothScrollToTop
import com.huanchengfly.tieba.post.ui.page.thread.ThreadReadingProgress
import com.huanchengfly.tieba.post.ui.page.thread.ThreadViewportSnapshot
import androidx.compose.material3.Button
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.material3.animateFloatingActionButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.NonRestartableComposable
import androidx.compose.runtime.computedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.fastForEach
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.ui.LocalNavAnimatedContentScope
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.arch.CommonUiEvent
import com.huanchengfly.tieba.post.arch.collectUiEventWithLifecycle
import com.huanchengfly.tieba.post.arch.isFullyCollapsed
import com.huanchengfly.tieba.post.arch.isOverlapping
import com.huanchengfly.tieba.post.core.designsystem.theme.TiebaLiteTheme
import com.huanchengfly.tieba.post.core.designsystem.theme.M3ERadius
import com.huanchengfly.tieba.post.core.designsystem.theme.M3ESpacing
import com.huanchengfly.tieba.post.core.designsystem.theme.m3eCardContainer
import com.huanchengfly.tieba.post.core.designsystem.theme.m3ePageCanvas
import com.huanchengfly.tieba.post.core.ui.component.M3EBackButton
import com.huanchengfly.tieba.post.core.ui.component.M3EPillTag
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.shape.CircleShape
import com.huanchengfly.tieba.post.core.navigation.LocalBackButtonState
import com.huanchengfly.tieba.post.core.navigation.Navigator
import com.huanchengfly.tieba.post.core.ui.animation.FadedVisibility
import com.huanchengfly.tieba.post.core.ui.animation.LocalSharedTransitionScope
import com.huanchengfly.tieba.post.core.ui.component.ActionItem
import com.huanchengfly.tieba.post.core.ui.component.FavoriteButton
import com.huanchengfly.tieba.post.core.ui.component.PlainTooltipBox
import com.huanchengfly.tieba.post.core.ui.context.LocalHabitSettings
import com.huanchengfly.tieba.post.core.ui.context.LocalUISettings
import com.huanchengfly.tieba.post.ui.page.thread.PostIndentWidth
import com.huanchengfly.tieba.post.core.ui.layout.AdaptiveThreadContainer
import com.huanchengfly.tieba.post.core.ui.modifier.clickableNoIndication
import com.huanchengfly.tieba.post.core.ui.modifier.withNonNull
import com.huanchengfly.tieba.post.core.ui.util.isPostExitAniRunning
import com.huanchengfly.tieba.post.core.ui.util.toastShort
import com.huanchengfly.tieba.post.ui.models.Like
import com.huanchengfly.tieba.post.ui.models.PostData
import com.huanchengfly.tieba.post.ui.models.SubPostItemData
import com.huanchengfly.tieba.post.ui.models.UserData
import com.huanchengfly.tieba.post.ui.page.Destination
import com.huanchengfly.tieba.post.ui.page.Destination.CopyText
import com.huanchengfly.tieba.post.ui.page.Destination.Reply
import com.huanchengfly.tieba.post.ui.page.subposts.SubPostsViewModel.Companion.SubPostsVmFactory
import com.huanchengfly.tieba.post.ui.page.thread.PostCard
import com.huanchengfly.tieba.post.ui.page.thread.PostClickListeners
import com.huanchengfly.tieba.post.ui.page.thread.PostContainerPadding
import com.huanchengfly.tieba.post.ui.page.thread.ThreadAvatarSize
import com.huanchengfly.tieba.post.ui.page.thread.ThreadLikeUiEvent
import com.huanchengfly.tieba.post.ui.page.user.sharedUserAvatar
import com.huanchengfly.tieba.post.ui.utils.rememberScrollOrientationConnection
import com.huanchengfly.tieba.post.ui.widgets.compose.Avatar
import com.huanchengfly.tieba.post.ui.widgets.compose.BlockTip
import com.huanchengfly.tieba.post.ui.widgets.compose.BlockableContent
import com.huanchengfly.tieba.post.ui.widgets.compose.BlurScaffold
import com.huanchengfly.tieba.post.ui.widgets.compose.CenterAlignedTopAppBar
import com.huanchengfly.tieba.post.ui.widgets.compose.Dialog
import com.huanchengfly.tieba.post.ui.widgets.compose.DialogNegativeButton
import com.huanchengfly.tieba.post.ui.widgets.compose.DialogState
import com.huanchengfly.tieba.post.ui.widgets.compose.LongClickMenu
import com.huanchengfly.tieba.post.ui.widgets.compose.SharedTransitionUserName
import com.huanchengfly.tieba.post.ui.widgets.compose.SwipeUpLazyLoadColumn
import com.huanchengfly.tieba.post.ui.widgets.compose.UserHeader
import com.huanchengfly.tieba.post.ui.widgets.compose.defaultBottomIndicator
import com.huanchengfly.tieba.post.ui.widgets.compose.dialogs.AnyPopDialogProperties
import com.huanchengfly.tieba.post.ui.widgets.compose.dialogs.DirectionState
import com.huanchengfly.tieba.post.ui.widgets.compose.fixedTopBarPadding
import com.huanchengfly.tieba.post.ui.widgets.compose.rememberDialogState
import com.huanchengfly.tieba.post.ui.widgets.compose.states.StateScreen
import com.huanchengfly.tieba.post.utils.DateTimeUtils.getRelativeTimeString
import com.huanchengfly.tieba.post.utils.LocalAccount
import com.huanchengfly.tieba.post.utils.StringUtil.getShortNumString
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

private const val PostContentType = 0
// SubpostContentType use Null by default

@Composable
fun SubPostsPage(
    navKey: Destination.SubPosts,
    navigator: Navigator,
    viewModel: SubPostsViewModel = hiltViewModel<SubPostsViewModel, SubPostsVmFactory> { factory ->
        factory.create(navKey)
    },
) {
    val threadId: Long = navKey.threadId
    val isSheet: Boolean = navKey.isSheet
    val animatedContentScope = LocalNavAnimatedContentScope.current
    val context = LocalContext.current
    val useStickyHeader = LocalHabitSettings.current.stickyHeader
    val account = LocalAccount.current
    val myUid = account?.uid
    val canReply = account != null && !LocalHabitSettings.current.hideReply

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val isLoadingMore = uiState.isLoadingMore
    val hasMore = uiState.page.hasMore
    val forumName = uiState.forumName
    val forumId = viewModel.forumId
    val postId = uiState.post?.id ?: navKey.postId

    val lazyListState = rememberLazyListState()

    viewModel.uiEvent.collectUiEventWithLifecycle {
        when (it) {
            is ThreadLikeUiEvent -> toastShort(text = it.toMessage(context))

            is CommonUiEvent.Toast -> toastShort(text = it.message)

            is SubPostsUiEvent.ScrollToSubPosts -> {
                lazyListState.animateScrollToItem(it.index)
            }

            is SubPostsUiEvent.DeletePostFailed -> toastShort(R.string.toast_delete_failure, it.message)

            else -> toastShort(it::class.java.simpleName) // or throw
        }
    }

    val deleteTarget by viewModel.delete.collectAsStateWithLifecycle()
    DeletePostSubPostDialog(
        deleteTarget = deleteTarget,
        onCancel = viewModel::onDeleteCancelled,
        onConfirm = viewModel::onDeleteConfirmed
    )

//    onGlobalEvent<GlobalEvent.ReplySuccess>(
//        filter = { it.threadId == threadId && it.postId == postId }
//    ) { event ->
//        viewModel.send(
//            SubPostsUiIntent.Load(
//                forumId,
//                threadId,
//                postId,
//                subPostId.takeIf { loadFromSubPost } ?: 0L
//            )
//        )
//    }

    val heroCoordinator = com.huanchengfly.tieba.post.core.ui.animation.LocalHeroTransitionCoordinator.current
    val topAppBarScrollBehavior = if (useStickyHeader) {
        TopAppBarDefaults.pinnedScrollBehavior()
    } else {
        TopAppBarDefaults.enterAlwaysScrollBehavior()
    }

    BlurScaffold(
        modifier = Modifier.background(MaterialTheme.colorScheme.m3ePageCanvas),
        backgroundColor = MaterialTheme.colorScheme.m3ePageCanvas,
        topHazeBlock = {
            blurEnabled = !topAppBarScrollBehavior.isFullyCollapsed &&
                    !animatedContentScope.isPostExitAniRunning &&
                    (lazyListState.canScrollBackward || topAppBarScrollBehavior.isOverlapping)
        },
        topBar = {
            TitleBar(
                post = uiState.post,
                postNum = uiState.page.postCount,
                onBack = navigator::navigateUp,
                onOpenThread = {
                    navigator.navigate(key = Destination.Thread(threadId, forumId, postId = postId))
                }.takeIf { !isSheet },
                onScrollToTop = null,
                scrollBehavior = topAppBarScrollBehavior,
            )
        },
        bottomBar = {},
        bottomHazeBlock = { blurEnabled = false },
    ) { padding ->
        StateScreen(
            modifier = Modifier.fillMaxSize(),
            isEmpty = uiState.subPosts.isEmpty(),
            isLoading = uiState.isRefreshing,
            error = uiState.error,
            onReload = viewModel::onRefresh,
            screenPadding = padding,
        ) {
        val coroutineScope = rememberCoroutineScope()
        val scrollOrientationConnection = rememberScrollOrientationConnection()

        val reduceMotion = rememberM3EReduceMotion()
        val onScrollToTopClicked: () -> Unit = {
            coroutineScope.launch {
                lazyListState.m3eSmoothScrollToTop(reduceMotion = reduceMotion)
            }
            topAppBarScrollBehavior.state.contentOffset = 0f
            topAppBarScrollBehavior.state.heightOffset = 0f
        }

        // Initialize nullable click listeners:
        val onReplySubPostClickedListener: ((SubPostItemData) -> Unit)? = { item: SubPostItemData ->
            navigator.navigate(
                Reply(
                    forumId = forumId,
                    forumName = forumName.orEmpty(),
                    threadId = threadId,
                    postId = postId,
                    subPostId = item.id,
                    replyUserId = item.author.id,
                    replyUserName = item.author.nameShow,
                    replyUserPortrait = item.author.portrait,
                )
            )
        }.takeIf { canReply && forumId > 0 }

        val onReplyPostClickedListener: ((PostData) -> Unit)? =  { it: PostData ->
            navigator.navigate(
                Reply(
                    forumId = forumId,
                    forumName = forumName.orEmpty(),
                    threadId = threadId,
                    postId = postId,
                    replyUserId = it.author.id,
                    replyUserName = it.author.nameShow,
                    replyUserPortrait = it.author.portrait
                )
            )
        }.takeIf { canReply && forumId > 0 }

        val onOpenThreadClickedListener: () -> Unit = {
            navigator.navigate(key = Destination.Thread(threadId, forumId, postId = postId))
        }

        // non-nullable, initialize here for convenience
        val onCopyClickedListener: (String) -> Unit = { navigator.navigate(CopyText(it)) }

            val contentPadding = padding.fixedTopBarPadding() + PaddingValues(
                bottom = M3EMetrics.ContextualCapsuleHeight +
                    com.huanchengfly.tieba.post.core.designsystem.component.rememberFloatingDockExtraAboveNavBar() + 40.dp,
            )
            var refreshSpinDegrees by remember { mutableIntStateOf(0) }
            val canScrollBack by remember { derivedStateOf { lazyListState.canScrollBackward } }
            val readingProgress by remember {
                derivedStateOf {
                    val info = lazyListState.layoutInfo
                    val visible = info.visibleItemsInfo
                    val first = visible.firstOrNull()
                    ThreadReadingProgress.calculateProgress(
                        ThreadViewportSnapshot(
                            totalItemsCount = info.totalItemsCount,
                            firstVisibleIndex = lazyListState.firstVisibleItemIndex,
                            firstVisibleScrollOffset = lazyListState.firstVisibleItemScrollOffset,
                            firstVisibleItemSize = first?.size ?: 0,
                            visibleItemsCount = visible.size,
                            canScrollBackward = lazyListState.canScrollBackward,
                            canScrollForward = lazyListState.canScrollForward,
                            firstVisibleFloor = null,
                            lastVisibleFloor = null,
                            visibleFloors = emptyList(),
                            isFirstPostVisibleAtTop = lazyListState.firstVisibleItemIndex == 0,
                        )
                    )
                }
            }
            val subStatusText = buildString {
                uiState.post?.let { append("${it.floor}L · ") }
                val totalCount = uiState.page.postCount.takeIf { it > 0 } ?: uiState.subPosts.size
                append("$totalCount 条")
            }

            Box(modifier = Modifier.fillMaxSize()) {
            AdaptiveThreadContainer {
            SwipeUpLazyLoadColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .nestedScroll(scrollOrientationConnection)
                    .nestedScroll(topAppBarScrollBehavior.nestedScrollConnection),
                state = lazyListState,
                contentPadding = contentPadding,
                verticalArrangement = Arrangement.spacedBy(com.huanchengfly.tieba.post.core.ui.theme.m3eFeedCardVerticalGap),
                isLoading = isLoadingMore,
                onLazyLoad = viewModel::onLoadMore.takeIf { hasMore },
                bottomIndicator = defaultBottomIndicator,
            ) {
                val postItem = uiState.post ?: return@SwipeUpLazyLoadColumn
                item(key = "Post$postId", contentType = PostContentType) {
                    CompositionLocalProvider(LocalSharedTransitionScope provides null) {
                        Column {
                            PostCard(
                                post = postItem,
                                position = com.huanchengfly.tieba.post.core.designsystem.theme.M3EGroupPosition.Single,
                                clickListeners = PostClickListeners(
                                    onUserClick = {
                                        navigator.navigate(Destination.UserProfile(postItem.author))
                                    },
                                    onReplyClick = onReplyPostClickedListener,
                                    onMenuCopyClick = onCopyClickedListener,
                                    onMenuDeleteClick = { _: PostData ->
                                        viewModel.onDeletePost()
                                    }.takeIf { postItem.author.id == myUid } // Check is my Post
                                ),
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                        }
                    }
                }
                if (uiState.subPosts.isNotEmpty()) {
                    item(key = "SubPostsSectionHeader", contentType = "Header") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 12.dp, end = 12.dp, top = 2.dp, bottom = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = stringResource(R.string.title_sub_posts_header, uiState.subPosts.size),
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }

                itemsIndexed(items = uiState.subPosts, key = { _, subPost -> subPost.id }) { index, item ->
                    SubPostItem(
                        item = item,
                        position = com.huanchengfly.tieba.post.core.designsystem.theme.M3EGroupPosition.of(index, uiState.subPosts.size),
                        modifier = Modifier.padding(horizontal = 0.dp, vertical = 0.dp),
                        onUserClick = { user ->
                            val transitionKey = com.huanchengfly.tieba.post.core.ui.animation.HeroTransitionKeys.subPostUser(item.id, user.id)
                            heroCoordinator?.activateUser(transitionKey)
                            navigator.navigate(key = Destination.UserProfile(user, transitionKey))
                        },
                        onAgree = viewModel::onSubPostLikeClicked,
                        onMenuReplyClick = onReplySubPostClickedListener,
                        onMenuCopyClick = onCopyClickedListener,
                        onMenuReportClick = {
                            navigator.navigate(key = Destination.Report(postId = it.id))
                        },
                        onMenuDeleteClick = viewModel::onDeleteSubPost.takeIf { item.authorId == myUid } // Check is my SubPost
                    )
                }
            } } // End of Adaptive Container

            // Re:Source x M3E dual-island dock for SubPosts: 54dp capsule + detached 48dp smart circle FAB.
            val isRtl = androidx.compose.ui.platform.LocalLayoutDirection.current == androidx.compose.ui.unit.LayoutDirection.Rtl
            M3EContextualCapsuleBar(
                modifier = Modifier.align(Alignment.BottomCenter),
                floatingActionButton = {
                    if (canReply && !forumName.isNullOrEmpty()) {
                        M3EDualIslandActionFab(
                            icon = Icons.Rounded.Edit,
                            contentDescription = stringResource(R.string.tip_reply_thread),
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            contentKey = "sub_reply",
                            onClick = {
                                if (uiState.post != null && onReplyPostClickedListener != null) {
                                    onReplyPostClickedListener(uiState.post!!)
                                }
                            },
                        )
                    } else {
                        // Geometric 90° rotation morph: <- (0°) rotates smoothly into ^ (90°) on scroll.
                        M3EDualIslandActionFab(
                            icon = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(if (canScrollBack) R.string.btn_back_to_top else R.string.button_back),
                            containerColor = if (canScrollBack) MaterialTheme.colorScheme.tertiaryContainer else MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = if (canScrollBack) MaterialTheme.colorScheme.onTertiaryContainer else MaterialTheme.colorScheme.onSecondaryContainer,
                            iconRotationDegrees = if (canScrollBack) (if (isRtl) -90f else 90f) else 0f,
                            contentKey = "sub_smart_back_top",
                            onClick = if (canScrollBack) onScrollToTopClicked else navigator::navigateUp,
                        )
                    }
                },
            ) {
                // Single back button lives exclusively in the right 52dp smart FAB when hideReply=true
                // (no duplicate back button in the main capsule).
                M3ECapsuleStatusChip(
                    text = subStatusText,
                    progress = { readingProgress },
                    rollIndex = uiState.post?.floor,
                    onClick = onScrollToTopClicked,
                )

                Spacer(modifier = Modifier.weight(1f))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    M3ECapsuleAction(
                        icon = Icons.Rounded.Refresh,
                        contentDescription = stringResource(R.string.btn_refresh),
                        iconRotationDegrees = refreshSpinDegrees.toFloat(),
                        onClick = {
                            refreshSpinDegrees += 360
                            viewModel.onRefresh()
                        },
                    )
                    if (canReply) {
                        AnimatedVisibility(
                            visible = canScrollBack,
                            enter = if (reduceMotion) fadeIn(tween(120)) else expandHorizontally(
                                animationSpec = spring(
                                    dampingRatio = Spring.DampingRatioMediumBouncy,
                                    stiffness = Spring.StiffnessMediumLow,
                                ),
                                expandFrom = Alignment.End,
                            ) + fadeIn(tween(120)),
                            exit = if (reduceMotion) fadeOut(tween(90)) else shrinkHorizontally(
                                animationSpec = spring(
                                    dampingRatio = Spring.DampingRatioNoBouncy,
                                    stiffness = Spring.StiffnessMedium,
                                ),
                                shrinkTowards = Alignment.End,
                            ) + fadeOut(tween(90)),
                        ) {
                            M3ECapsuleAction(
                                icon = Icons.Rounded.ArrowUpward,
                                contentDescription = stringResource(R.string.btn_back_to_top),
                                onClick = onScrollToTopClicked,
                            )
                        }
                    }
                }
            }
            } // End of root Box
        }
    }
}

@Composable
private fun TitleBar(
    post: PostData?,
    postNum: Int,
    onBack: () -> Unit,
    onOpenThread: (() -> Unit)? = null,
    onScrollToTop: (() -> Unit)? = null,
    isSheet: Boolean = onOpenThread != null,
    scrollBehavior: TopAppBarScrollBehavior?,
) {
    CenterAlignedTopAppBar(
        title = {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = if (post != null) {
                        stringResource(id = R.string.title_sub_posts, post.floor)
                    } else {
                        stringResource(id = R.string.title_sub_posts_default)
                    }
                )
                if (postNum > 0) {
                    Text(
                        text = stringResource(R.string.title_sub_posts_header, postNum),
                        style = MaterialTheme.typography.labelMedium,
                    )
                }
            }
        },
        navigationIcon = {
            if (!isSheet && !LocalBackButtonState.current) return@CenterAlignedTopAppBar
            ActionItem(
                icon = if (isSheet) Icons.Rounded.Close else Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = R.string.btn_close,
                onClick = onBack
            )
        },
        actions = {
            FadedVisibility(visible = onScrollToTop != null) {
                ActionItem(
                    icon = Icons.Rounded.VerticalAlignTop,
                    contentDescription = R.string.btn_back_to_top,
                    onClick = onScrollToTop ?: {}
                )
            }

            if (onOpenThread != null) {
                ActionItem(
                    icon = Icons.AutoMirrored.Rounded.OpenInNew,
                    contentDescription = R.string.btn_open_origin_thread,
                    onClick = onOpenThread
                )
            }
        },
        scrollBehavior = scrollBehavior,
    )
}

@Composable
private fun SubpostsFAB(
    modifier: Modifier = Modifier,
    visible: Boolean,
    onScrollToTop: () -> Unit,
    onReply: (() -> Unit)?,
) {
    val canReply = onReply != null
    val tip = stringResource(if (canReply) R.string.tip_reply_thread else R.string.btn_back_to_top)
    val icon = if (canReply) Icons.Rounded.Edit else Icons.Rounded.VerticalAlignTop

    PlainTooltipBox(
        modifier = modifier,
        contentDescription = tip,
    ) {
        FloatingActionButton(
            modifier = Modifier.animateFloatingActionButton(visible, alignment = Alignment.Center),
            onClick = if (canReply) onReply else onScrollToTop,
            elevation = androidx.compose.material3.FloatingActionButtonDefaults.elevation(defaultElevation = 0.dp, pressedElevation = 0.dp, focusedElevation = 0.dp, hoveredElevation = 0.dp),
            shape = RoundedCornerShape(16.dp),
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        ) {
            Icon(imageVector = icon, contentDescription = tip)
        }
    }
}

@Composable
private fun SubPostItem(
    item: SubPostItemData,
    modifier: Modifier = Modifier,
    position: com.huanchengfly.tieba.post.core.designsystem.theme.M3EGroupPosition = com.huanchengfly.tieba.post.core.designsystem.theme.M3EGroupPosition.Single,
    onUserClick: (UserData) -> Unit = {},
    onAgree: (SubPostItemData) -> Unit = {},
    onMenuReplyClick: ((SubPostItemData) -> Unit)?,
    onMenuCopyClick: ((String) -> Unit)? = null,
    onMenuReportClick: (SubPostItemData) -> Unit = {},
    onMenuDeleteClick: ((SubPostItemData) -> Unit)? = null,
) {
    val context = LocalContext.current
    BlockableContent(
        blocked = item.blocked,
        blockedTip = {
            SubPostBlockedTip(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp))
        },
        hideBlockedContent = false,
    ) {
        LongClickMenu(
            indication = null,
            menuContent = {
                if (onMenuReplyClick != null) {
                    TextMenuItem(text = stringResource(id = R.string.btn_reply)) {
                        onMenuReplyClick(item)
                    }
                }

                if (onMenuCopyClick != null) {
                    TextMenuItem(text = stringResource(id = R.string.menu_copy)) {
                        onMenuCopyClick(item.plainText)
                    }
                }

                TextMenuItem(text = R.string.title_report) {
                    onMenuReportClick(item)
                }

                if (onMenuDeleteClick != null) {
                    TextMenuItem(text = R.string.title_delete) {
                        onMenuDeleteClick(item)
                    }
                }
            }
        ) {
            var floorHeight by remember { mutableIntStateOf(0) }
            val author = item.author
            androidx.compose.material3.Surface(
                modifier = modifier
                    .padding(horizontal = com.huanchengfly.tieba.post.core.ui.theme.m3eFeedOuterHorizontalPadding)
                    .fillMaxWidth(),
                shape = com.huanchengfly.tieba.post.core.ui.theme.m3eFeedCardShape(position = position),
                color = MaterialTheme.colorScheme.m3eCardContainer,
                shadowElevation = 0.dp,
                tonalElevation = 0.dp,
            ) {
                Column(
                    modifier = Modifier
                        .padding(horizontal = 12.dp, vertical = 11.dp)
                        .onSizeChanged { floorHeight = it.height },
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        val subUserKey = remember(item.id, author.id) {
                            com.huanchengfly.tieba.post.core.ui.animation.HeroTransitionKeys.subPostUser(item.id, author.id)
                        }
                        Avatar(
                            data = author.avatarUrl,
                            size = ThreadAvatarSize,
                            modifier = Modifier
                                .size(ThreadAvatarSize)
                                .sharedUserAvatar(subUserKey)
                                .clickableNoIndication(onClick = { onUserClick(author) })
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(com.huanchengfly.tieba.post.core.ui.theme.m3eFeedCardVerticalGap),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Text(
                                    text = item.author.userShowBothName ?: item.author.nameShow,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false),
                                )
                                if (author.isLz) {
                                    Text(
                                        text = stringResource(id = R.string.tip_lz),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontSize = 10.sp,
                                        fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier
                                            .background(
                                                MaterialTheme.colorScheme.primaryContainer,
                                                RoundedCornerShape(4.dp),
                                            )
                                            .padding(horizontal = 4.dp, vertical = 1.dp),
                                    )
                                }
                            }
                            Text(
                                text = getRelativeTimeString(context, item.time),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        if (!LocalHabitSettings.current.hideLike) {
                            PostLikeButton(like = item.like, onClick = { onAgree(item) })
                        }
                    }

                    val indentContent = !LocalUISettings.current.fullWidthContent
                    Column(
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .then(
                                if (indentContent) Modifier.padding(start = PostIndentWidth)
                                else Modifier
                            ),
                    ) {
                        CompositionLocalProvider(
                            com.huanchengfly.tieba.post.ui.common.LocalThreadReadingLineHeight provides 22.sp,
                        ) {
                            item.content!!.fastForEach { it.Render() }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DeletePostSubPostDialog(
    dialogState: DialogState = rememberDialogState(),
    deleteTarget: Any?, // Post or Subpost
    onCancel: () -> Unit,
    onConfirm: () -> Job
) {
    LaunchedEffect(deleteTarget) {
        if (deleteTarget != null) dialogState.show()
    }

    if (!dialogState.show) return

    var deleting by remember { mutableStateOf(false) }

    Dialog(
        dialogState = dialogState,
        dialogProperties = AnyPopDialogProperties(
            direction = DirectionState.CENTER,
            dismissOnBackPress = false,
            dismissOnClickOutside = false
        ),
        title = { Text(text = stringResource(R.string.title_delete)) },
        buttons = {
            AnimatedVisibility(visible = !deleting) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)
                ) {
                    DialogNegativeButton(text = stringResource(R.string.button_cancel), onClick = onCancel)

                    Button(
                        onClick = {
                            deleting = true
                            onConfirm().invokeOnCompletion {
                                dismiss()
                                deleting = false
                            }
                        },
                        content = { Text(text = stringResource(R.string.button_sure)) }
                    )
                }
            }
        }
    ) {
        if (deleteTarget == null || deleting) {
            Text(text = stringResource(id = R.string.dialog_content_wait))
        } else {
            val type = if (deleteTarget is PostData) {
                stringResource(R.string.tip_post_floor, deleteTarget.floor)
            } else {
                stringResource(R.string.this_reply)
            }
            Text(text = stringResource(R.string.message_confirm_delete, type))
        }
    }
}

@NonRestartableComposable
@Composable
private fun SubPostBlockedTip(modifier: Modifier = Modifier) {
    BlockTip(modifier = modifier) {
        Text(
            text = stringResource(id = R.string.tip_blocked_sub_post),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@NonRestartableComposable
@Composable
fun PostLikeButton(like: Like, modifier: Modifier = Modifier, onClick: () -> Unit) {
    FavoriteButton(modifier, iconSize = 18.dp, favorite = like.liked, onClick = onClick) {
        if (like.count > 0) {
            Text(
                text = remember(like.count) { like.count.getShortNumString() },
                modifier = Modifier.padding(horizontal = 4.dp),
                style = MaterialTheme.typography.bodySmall
            )
        }
    }
}

@Preview("PostFavoriteButton")
@Composable
private fun PostAgreeBtnPreview() = TiebaLiteTheme {
    PostLikeButton(like = Like(true, 99999), onClick = {})
}
