package com.huanchengfly.tieba.post.ui.page.thread

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ChromeReaderMode
import androidx.compose.material.icons.automirrored.rounded.ChromeReaderMode
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Face6
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.FaceRetouchingOff
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Report
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material.icons.rounded.VerticalAlignTop
import androidx.compose.material3.Button
import androidx.compose.material3.FloatingToolbarDefaults
import androidx.compose.material3.FloatingToolbarExitDirection.Companion.Bottom
import androidx.compose.material3.FloatingToolbarScrollBehavior
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SheetValue
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.computedStateOf
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.fastFirstOrNull
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.ui.LocalNavAnimatedContentScope
import com.huanchengfly.tieba.post.MacrobenchmarkConstant
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.arch.CommonUiEvent
import com.huanchengfly.tieba.post.arch.GlobalEvent
import com.huanchengfly.tieba.post.arch.collectUiEventWithLifecycle
import com.huanchengfly.tieba.post.arch.isFullyCollapsed
import com.huanchengfly.tieba.post.arch.isOverlapping
import com.huanchengfly.tieba.post.arch.onGlobalEvent
import com.huanchengfly.tieba.post.core.common.ktx.fastIndexOf
import com.huanchengfly.tieba.post.core.designsystem.theme.TiebaLiteTheme
import com.huanchengfly.tieba.post.core.designsystem.util.isTranslucent
import dev.chrisbanes.haze.HazeTint
import com.huanchengfly.tieba.post.core.designsystem.theme.M3EMetrics
import com.huanchengfly.tieba.post.core.designsystem.theme.M3ERadius
import com.huanchengfly.tieba.post.core.designsystem.theme.M3ESpacing
import com.huanchengfly.tieba.post.core.designsystem.theme.m3eCardContainer
import com.huanchengfly.tieba.post.core.designsystem.theme.m3ePageCanvas
import com.huanchengfly.tieba.post.core.designsystem.component.M3EFloatingActionToolbar
import com.huanchengfly.tieba.post.core.designsystem.component.M3EFloatingToolbarAction
import com.huanchengfly.tieba.post.core.designsystem.component.M3EFloatingToolbarPrimaryFab
import com.huanchengfly.tieba.post.core.designsystem.component.m3eFloatingToolbarBottomPadding
import com.huanchengfly.tieba.post.core.designsystem.component.rememberM3EFloatingToolbarScrollBehavior
import com.huanchengfly.tieba.post.core.ui.component.M3EModalBottomSheet
import com.huanchengfly.tieba.post.core.designsystem.component.M3ESegmentedItem
import androidx.compose.foundation.layout.PaddingValues
import com.huanchengfly.tieba.post.core.ui.component.M3EPillTag
import com.huanchengfly.tieba.post.core.designsystem.theme.M3EGroupPosition
import androidx.compose.foundation.layout.plus
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Face
import androidx.compose.material.icons.rounded.SwapVert
import com.huanchengfly.tieba.post.core.media.state.LocalVoicePlaybackStateState
import com.huanchengfly.tieba.post.core.navigation.LocalBackButtonState
import com.huanchengfly.tieba.post.core.navigation.Navigator
import com.huanchengfly.tieba.post.core.navigation.popUpNavigate
import com.huanchengfly.tieba.post.core.ui.ProvideContentColor
import com.huanchengfly.tieba.post.core.ui.animation.FadedVisibility
import com.huanchengfly.tieba.post.core.ui.animation.LocalSharedTransitionScope
import com.huanchengfly.tieba.post.core.ui.animation.animateEnterExit
import com.huanchengfly.tieba.post.core.ui.animation.defaultVerticalEnterTransition
import com.huanchengfly.tieba.post.core.ui.animation.defaultVerticalExitTransition
import com.huanchengfly.tieba.post.core.ui.component.ActionItem
import com.huanchengfly.tieba.post.core.ui.context.LocalHabitSettings
import com.huanchengfly.tieba.post.core.ui.layout.AdaptiveThreadContainer
import com.huanchengfly.tieba.post.core.ui.modifier.clickableNoIndication
import com.huanchengfly.tieba.post.core.ui.modifier.onNotNull
import com.huanchengfly.tieba.post.core.ui.modifier.withNonNull
import com.huanchengfly.tieba.post.core.ui.util.isPostExitAniRunning
import com.huanchengfly.tieba.post.core.ui.util.toastShort
import com.huanchengfly.tieba.post.ui.models.Like
import com.huanchengfly.tieba.post.ui.models.LikeZero
import com.huanchengfly.tieba.post.ui.models.PostData
import com.huanchengfly.tieba.post.ui.models.SimpleForum
import com.huanchengfly.tieba.post.ui.models.UserData
import com.huanchengfly.tieba.post.ui.page.Destination
import com.huanchengfly.tieba.post.ui.page.thread.ThreadViewModel.Companion.ThreadVmFactory
import com.huanchengfly.tieba.post.ui.page.threadstore.ThreadStoreUiEvent
import com.huanchengfly.tieba.post.ui.widgets.compose.Avatar
import com.huanchengfly.tieba.post.ui.widgets.compose.CardHorizontalSpacing
import com.huanchengfly.tieba.post.ui.widgets.compose.CenterAlignedTopAppBar
import com.huanchengfly.tieba.post.ui.widgets.compose.ConfirmDialog
import com.huanchengfly.tieba.post.ui.widgets.compose.Dialog
import com.huanchengfly.tieba.post.ui.widgets.compose.DialogNegativeButton
import com.huanchengfly.tieba.post.ui.widgets.compose.MyScaffold
import com.huanchengfly.tieba.post.ui.widgets.compose.PromptDialog
import com.huanchengfly.tieba.post.ui.widgets.compose.StickyHeaderOverlay
import com.huanchengfly.tieba.post.ui.widgets.compose.StrongBox
import com.huanchengfly.tieba.post.ui.widgets.compose.SwipeToDismissSnackbarHost
import com.huanchengfly.tieba.post.ui.widgets.compose.TbHazeState
import com.huanchengfly.tieba.post.ui.widgets.compose.collapsedFraction
import com.huanchengfly.tieba.post.ui.widgets.compose.dialogs.AnyPopDialogProperties
import com.huanchengfly.tieba.post.ui.widgets.compose.dialogs.DirectionState
import com.huanchengfly.tieba.post.ui.widgets.compose.fixedTopBarPadding
import com.huanchengfly.tieba.post.ui.widgets.compose.hazeSource
import com.huanchengfly.tieba.post.ui.widgets.compose.isHazeBlurEnabled
import com.huanchengfly.tieba.post.ui.widgets.compose.rememberDialogState
import com.huanchengfly.tieba.post.ui.widgets.compose.rememberSnackbarHostState
import com.huanchengfly.tieba.post.ui.widgets.compose.rememberTbHazeState
import com.huanchengfly.tieba.post.ui.widgets.compose.scrollToTop
import com.huanchengfly.tieba.post.ui.widgets.compose.states.StateScreen
import com.huanchengfly.tieba.post.ui.widgets.compose.useStickyHeaderWorkaround
import com.huanchengfly.tieba.post.utils.StringUtil.getShortNumString
import com.huanchengfly.tieba.post.utils.trace
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.huanchengfly.tieba.post.core.ui.R as CoreUiR


/**
 * Offset from the edge of the screen used for [ThreadFloatingToolbar].
 * */

@Composable
private fun ToggleButton(
    text: String,
    checked: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector,
) {
    val colorScheme = MaterialTheme.colorScheme

    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = MaterialTheme.shapes.small,
        color = if (checked) colorScheme.secondaryContainer else colorScheme.surfaceContainerHigh,
        contentColor = if (checked) colorScheme.onSecondaryContainer else colorScheme.onSurface,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp, alignment = Alignment.CenterHorizontally)
        ) {
            Icon(imageVector = icon, contentDescription = text)
            Text(
                text = text,
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.labelLarge
            )
        }
    }
}

private fun LazyListState.middleVisiblePost(uiState: ThreadUiState): PostData? = layoutInfo.run {
    var postItem = visibleItemsInfo.getOrNull(visibleItemsInfo.size / 2)
    if (postItem == null || postItem.contentType !== Type.Post) {
        // Not found, search last visible post
        postItem = visibleItemsInfo.lastOrNull { it.contentType === Type.Post } ?: return uiState.firstPost
    }
    // item key is Post ID
    val postId = postItem.key as Long
    return uiState.data.fastFirstOrNull { p -> p.id == postId } ?: uiState.firstPost
}

@Composable
fun ThreadPage(
    navKey: Destination.Thread,
    navigator: Navigator,
    modifier: Modifier = Modifier,
    viewModel: ThreadViewModel = hiltViewModel<ThreadViewModel, ThreadVmFactory> { factory ->
        factory.create(navKey)
    },
) = trace(MacrobenchmarkConstant.TRACE_THREAD) {
    val threadId: Long = navKey.threadId
    val postId: Long = navKey.postId
    val extra: ThreadFrom? = navKey.from
    val animatedContentScope = LocalNavAnimatedContentScope.current
    val voicePlaybackStateState = LocalVoicePlaybackStateState.current
    val coroutineScope = rememberCoroutineScope()
    val context = LocalContext.current
    val snackbarHostState = rememberSnackbarHostState()
    val hazeState = if (isHazeBlurEnabled()) rememberTbHazeState() else null

    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val isEmpty by remember {
        computedStateOf { state.data.isEmpty() && state.firstPost == null }
    }

    val lazyListState = rememberLazyListState()
    val useStickyHeader = LocalHabitSettings.current.stickyHeader
    val useStickyHeaderWorkaround = useStickyHeaderWorkaround()
    val threadStickyAvatarState = remember(lazyListState) { ThreadStickyAvatarState(lazyListState) }
    val topAppBarScrollBehavior = if (useStickyHeader) {
        TopAppBarDefaults.pinnedScrollBehavior()
    } else {
        TopAppBarDefaults.enterAlwaysScrollBehavior()
    }
    val toolbarScrollBehavior = rememberM3EFloatingToolbarScrollBehavior()

    var showBottomSheet by remember { mutableStateOf(false) }
    val bottomSheetState = rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded), // skipPartiallyExpanded
    )
    LaunchedEffect(showBottomSheet) {
        if (showBottomSheet) bottomSheetState.show() else bottomSheetState.hide()
    }

    viewModel.uiEvent.collectUiEventWithLifecycle {
        val message = when (it) {
            is CommonUiEvent.Toast -> it.message.toString()

            is CommonUiEvent.NavigateUp -> navigator.navigateUp()

            is ThreadUiEvent.DeletePostFailed -> getString(R.string.toast_delete_failure, it.message)

            is ThreadUiEvent.DeletePostSuccess -> getString(R.string.toast_delete_success)

            is ThreadUiEvent.ScrollToFirstReply -> lazyListState.scrollToItem(1)

            is ThreadUiEvent.ScrollToLatestReply -> {
                if (state.sortType != ThreadSortType.BY_DESC) {
                    lazyListState.animateScrollToItem(2 + state.data.size)
                } else {
                    lazyListState.animateScrollToItem(1)
                }
            }

            // Workaround for broken scroll position preservation
            is ThreadUiEvent.LoadPreviousSuccess -> {
                val nonDataItems = if (state.pageData.hasPrevious) 3 else 2 // FirstPost + StickyHeader + PreviousButton
                lazyListState.scrollToItem(nonDataItems + it.previousIndex, it.offset)
            }

            is ThreadUiEvent.LoadSuccess -> {
                if (it.postId != 0L || it.page > 1) {
                    lazyListState.animateScrollToItem(1)
                } else {
                    // Scroll to bottom when sorting by DESC
                    val index = if (state.sortType != ThreadSortType.BY_DESC) 1 else 2 + state.data.size
                    lazyListState.animateScrollToItem(index)
                }
            }

            is ThreadUiEvent.ToReplyDestination -> navigator.navigate(it.direction)

            is ThreadUiEvent.ToSubPostsDestination -> {
                navigator.popUpNavigate<Destination.Thread>(it.direction)
            }

            is ThreadLikeUiEvent -> it.toMessage(context)

            is ThreadStoreUiEvent -> it.toMessage(context)

            else -> Unit
        }
        if (message is String) {
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(message)
        }
    }

    onGlobalEvent<GlobalEvent.ReplySuccess>(coroutineScope, filter = { it.threadId == threadId }) { event ->
        viewModel.requestLoadMyLatestReply(event.newPostId)
    }

    onGlobalEvent<GlobalEvent.ThreadFloor>(coroutineScope, filter = { it.threadId == threadId }) { (_, postId) ->
        if (postId == state.firstPost?.id) {
            lazyListState.scrollToTop(scrollBehavior = topAppBarScrollBehavior)
        } else {
            val index = withContext(Dispatchers.Default) { state.data.fastIndexOf { it.id == postId } }
            if (index != -1) {
                lazyListState.animateScrollToItem(index + 1/* First post */)
            } else {
                viewModel.requestLoad(0, postId)
            }
        }
    }

    if (extra != null && extra is ThreadFrom.Store && extra.maxPid != postId) {
        CollectionsUpdatedSnack(snackbarHostState, extra) {
            viewModel.requestLoad(page = 0, postId = extra.maxPid)
        }
    }

    var newMarkedCollectionPost: PostData? by remember { mutableStateOf(null) }

    newMarkedCollectionPost?.let {
        CollectionsUpdateDialog(
            markedPost = it,
            onUpdate = viewModel::updateCollections,
            onBack = navigator::navigateUp
        )
    }

    val markedDeletionPost: PostData? by viewModel.deletePost.collectAsStateWithLifecycle()
    ThreadOrPostDeleteDialog(
        deletePost = markedDeletionPost,
        firstPost = state.firstPost,
        onConfirm = viewModel::onDeleteConfirmed,
        onCancel = viewModel::onDeleteCancelled
    )

    val jumpToPageDialogState = rememberDialogState()
    PromptDialog(
        onConfirm = {
            viewModel.requestLoad(it.toInt())
        },
        dialogState = jumpToPageDialogState,
        keyboardType = KeyboardType.Number,
        isError = {
            it.isEmpty() || (it.toIntOrNull() ?: -1) !in 1..state.pageData.total
        },
        title = { Text(text = stringResource(id = R.string.title_jump_page)) },
        content = {
            with(state.pageData) {
                Text(text = stringResource(R.string.tip_jump_page, current, total))
            }
        }
    )

    val onRefreshClicked: () -> Unit = {
        viewModel.requestLoad(0, postId)
    }

    val onBackPressedCallback: () -> Unit = {
        if (bottomSheetState.isVisible) {
            showBottomSheet = false
        } else {
            val lastVisiblePost = lazyListState.middleVisiblePost(state)
            // 更新收藏楼层
            val collectMarkPid: Long? = state.thread?.collectMarkPid
            val newCollectMarkPid: Long? = lastVisiblePost?.id
            if (collectMarkPid != null && collectMarkPid != newCollectMarkPid) {
                // Show CollectionsUpdateDialog now
                newMarkedCollectionPost = lastVisiblePost
            } else {
                navigator.navigateUp()
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            val lastVisiblePost = lazyListState.middleVisiblePost(state)
            viewModel.onSaveHistory(lastVisiblePost)
            voicePlaybackStateState.stop()
        }
    }

    state.thread?.collectMarkPid?.let { collectMarkPid ->
        StrongBox {
            val interceptBack by remember {
                derivedStateOf {
                    bottomSheetState.isVisible || collectMarkPid != lazyListState.middleVisiblePost(state)?.id
                }
            }
            BackHandler(enabled = interceptBack, onBack = onBackPressedCallback)
        }
    }

    StateScreen(
        modifier = Modifier.background(MaterialTheme.colorScheme.surface) then modifier,
        isEmpty =  isEmpty,
        isLoading = state.isRefreshing,
        error = state.error,
        onReload = onRefreshClicked,
    ) {
        MyScaffold(
            useMD2Layout = MaterialTheme.colorScheme.isTranslucent,
            topBar = {
                CenterAlignedTopAppBar(
                    modifier = Modifier.withNonNull(hazeState) {
                        Modifier.defaultHazeEffect(
                            fallbackTint = if (useStickyHeader) fallbackTint else HazeTint.Unspecified
                        ) {
                            blurEnabled = !topAppBarScrollBehavior.isFullyCollapsed &&
                                    !animatedContentScope.isPostExitAniRunning &&
                                    (lazyListState.canScrollBackward || topAppBarScrollBehavior.isOverlapping)
                        }
                    },
                    title = {
                        state.forum?.let { forum ->
                            ForumTitleChip(forum = forum) {
                                navigator.navigate(Destination.Forum(forumName = forum.second))
                            }
                        }
                    },
                    navigationIcon = {
                        if (LocalBackButtonState.current) {
                            com.huanchengfly.tieba.post.core.ui.component.M3EBackButton(
                                onClick = onBackPressedCallback,
                                modifier = Modifier.padding(start = 8.dp),
                            )
                        }
                    },
                    actions = {
                        val scrollToTopVisible by remember { // Not on top or Toolbar is collapsed
                            computedStateOf { lazyListState.canScrollBackward || toolbarScrollBehavior.state.collapsedFraction >= 0.9f }
                        }
                        FadedVisibility(visible = scrollToTopVisible) {
                            ActionItem(
                                icon = Icons.Rounded.VerticalAlignTop,
                                contentDescription = R.string.btn_back_to_top
                            ) {
                                if (scrollToTopVisible) {
                                    coroutineScope.launch { lazyListState.scrollToItem(0) }
                                    topAppBarScrollBehavior.state.contentOffset = 0f
                                    toolbarScrollBehavior.state.contentOffset = 0f
                                    toolbarScrollBehavior.state.offset = 0f
                                }
                            }
                        }

                        IconButton(onClick = { viewModel.onThreadLikeClicked() }) {
                            Icon(
                                imageVector = if (state.thread?.like?.liked == true) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                contentDescription = stringResource(CoreUiR.string.core_ui_btn_like),
                                tint = if (state.thread?.like?.liked == true) MaterialTheme.colorScheme.primary else LocalContentColor.current,
                            )
                        }
                        IconButton(onClick = { showBottomSheet = true }) {
                            Icon(
                                imageVector = Icons.Rounded.MoreVert,
                                contentDescription = stringResource(R.string.btn_more),
                            )
                        }
                    },
                    scrollBehavior = topAppBarScrollBehavior
                ) {
                    if (useStickyHeaderWorkaround && state.thread?.replyNum != null) {
                        AdaptiveThreadContainer {
                            StickyHeaderOverlay(state = lazyListState) {
                                ThreadHeader(
                                    modifier = with(threadStickyAvatarState) {
                                        Modifier.measureStickyHeader()
                                    },
                                    uiState = state,
                                    viewModel = viewModel,
                                )
                            }
                        }
                    }
                }
            },
            bottomBar = {},
            bottomBarAtop = true,
            snackbarHostState = snackbarHostState,
            snackbarHost = {
                SwipeToDismissSnackbarHost(
                    hostState = snackbarHostState,
                    modifier = Modifier.padding(bottom = M3EMetrics.FloatingSnackbarBottomOffset),
                )
            },
            backgroundColor = MaterialTheme.colorScheme.m3ePageCanvas,
        ) { padding ->
            // Draw list first so floating toolbar & FAB layer above content
            val contentPadding = padding.fixedTopBarPadding()
            AdaptiveThreadContainer {
                ThreadContent(
                    modifier = Modifier
                        .hazeSource(hazeState?.state)
                        .nestedScroll(topAppBarScrollBehavior.nestedScrollConnection)
                        .nestedScroll(toolbarScrollBehavior),
                    viewModel = viewModel,
                    lazyListState = lazyListState,
                    threadStickyAvatarState = threadStickyAvatarState,
                    contentPadding = contentPadding + PaddingValues(bottom = M3EMetrics.FloatingToolbarBottomClearance),
                    topAppBarScrollBehavior = topAppBarScrollBehavior,
                    useStickyHeader = useStickyHeader && !useStickyHeaderWorkaround,
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(contentPadding),
                contentAlignment = Alignment.BottomCenter,
            ) {
                M3EFloatingActionToolbar(
                    scrollBehavior = toolbarScrollBehavior,
                    modifier = Modifier
                        .withNonNull(LocalSharedTransitionScope.current) {
                            Modifier.animateEnterExit(
                                animatedVisibilityScope = animatedContentScope,
                                enter = defaultVerticalEnterTransition(topToBottom = false),
                                exit = defaultVerticalExitTransition(topToBottom = false),
                            )
                        },
                    floatingActionButton = {
                        if (!viewModel.hideReply) {
                            M3EFloatingToolbarPrimaryFab(
                                icon = Icons.Rounded.Edit,
                                contentDescription = stringResource(R.string.tip_reply_thread),
                                onClick = { viewModel.onReplyThread() },
                            )
                        }
                    },
                ) {
                    M3EFloatingToolbarAction(
                        icon = if (state.seeLz) Icons.Rounded.Face6 else Icons.Rounded.FaceRetouchingOff,
                        contentDescription = stringResource(R.string.title_see_lz),
                        selected = state.seeLz,
                        onClick = viewModel::onSeeLzChanged,
                    )
                    M3EFloatingToolbarAction(
                        icon = Icons.AutoMirrored.Rounded.Sort,
                        contentDescription = stringResource(R.string.title_sort),
                        selected = state.sortType == ThreadSortType.BY_DESC,
                        onClick = {
                            val sortType = if (state.sortType != ThreadSortType.BY_DESC) ThreadSortType.BY_DESC else ThreadSortType.DEFAULT
                            viewModel.onSortChanged(sortType)
                        },
                    )
                    M3EFloatingToolbarAction(
                        icon = if (state.thread?.collected == true) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                        contentDescription = stringResource(if (state.thread?.collected == true) R.string.title_collected else R.string.title_uncollected),
                        selected = state.thread?.collected == true,
                        onClick = {
                            if (state.user == null) {
                                context.toastShort(R.string.title_not_logged_in)
                            } else if (state.thread?.collected == true) {
                                viewModel.removeFromCollections()
                            } else {
                                lazyListState.middleVisiblePost(state)?.let { post ->
                                    viewModel.updateCollections(markedPost = post)
                                }
                            }
                        },
                    )
                    M3EFloatingToolbarAction(
                        icon = Icons.Rounded.RocketLaunch,
                        contentDescription = stringResource(R.string.title_jump_page),
                        onClick = jumpToPageDialogState::show,
                    )
                }
            }

            if (showBottomSheet) {
                M3EModalBottomSheet(
                    onDismissRequest = { showBottomSheet = false },
                    sheetState = bottomSheetState,
                    title = stringResource(R.string.title_thread),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 0.dp),
                ) {
                    val isMyThread by remember(state.lz) {
                        derivedStateOf { state.user != null && state.lz?.id == state.user?.id }
                    }
                    val isDesc by remember { derivedStateOf { state.sortType == ThreadSortType.BY_DESC } }

                    ThreadMenu(
                        isSeeLz = state.seeLz,
                        isCollected = state.thread?.collected == true,
                        isImmersiveMode = viewModel.isImmersiveMode,
                        isDesc = isDesc,
                        onSeeLzClick = viewModel::onSeeLzChanged,
                        onCollectClick = {
                            if (state.user == null) {
                                context.toastShort(R.string.title_not_logged_in)
                            } else if (state.thread!!.collected) {
                                viewModel.removeFromCollections()
                            } else {
                                lazyListState.middleVisiblePost(state)?.let { post ->
                                    viewModel.updateCollections(markedPost = post)
                                }
                            }
                        },
                        onImmersiveModeClick = {
                            if (!viewModel.isImmersiveMode && !state.seeLz) {
                                viewModel.onSeeLzChanged()
                            }
                            viewModel.onImmersiveModeChanged()
                        },
                        onDescClick = {
                            val notDesc = state.sortType != ThreadSortType.BY_DESC
                            val sortType = if (notDesc) ThreadSortType.BY_DESC else ThreadSortType.DEFAULT
                            viewModel.onSortChanged(sortType)
                        },
                        onShareClick = {
                            viewModel.onShareThread(context)
                        },
                        onCopyLinkClick = viewModel::onCopyThreadLink,
                        onReportClick = {
                            val postId = state.firstPost!!.id
                            navigator.navigate(Destination.Report(postId))
                        },
                        onDeleteClick = viewModel::onDeleteThread.takeIf { isMyThread },
                        requestCloseMenu = { showBottomSheet = false },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                }
            }

            viewModel.readingProgressHistory?.takeIf { it.floor > 0 }?.let { (floor, postId) ->
                LaunchedEffect(Unit) {
                    val result = snackbarHostState.showSnackbar(
                        message = context.getString(R.string.toast_thread_read_progress, floor),
                        actionLabel = context.getString(R.string.btn_continue),
                        duration = SnackbarDuration.Short,
                    )
                    if (result == SnackbarResult.ActionPerformed) {
                        coroutineScope.launch {
                            val index = withContext(Dispatchers.Default) { state.data.fastIndexOf { it.id == postId } }
                            if (index != -1) {
                                lazyListState.animateScrollToItem(index + 1/* First Post */)
                            } else {
                                viewModel.requestLoad(0, postId)
                            }
                        }
                    }
                    viewModel.readingProgressHistory = null
                }
            }
        }
    }
}

@Composable
private fun ForumTitleChip(forum: SimpleForum, onForumClick: () -> Unit) {
    Surface(
        onClick = onForumClick,
        modifier = Modifier
            .semantics(mergeDescendants = true) {
                role = Role.Button
                contentDescription = forum.second
            },
        shape = CircleShape,
        color = MaterialTheme.colorScheme.secondaryContainer
    ) {
        Row(
            modifier = Modifier
                .height(intrinsicSize = IntrinsicSize.Min)
                .padding(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Avatar(
                data = forum.third,
                modifier = Modifier
                    .fillMaxHeight()
                    .aspectRatio(1f)
            )

            val forumStyle = MaterialTheme.typography.titleMedium
            Text(
                text = stringResource(id = R.string.title_forum, forum.second),
                modifier = Modifier.padding(horizontal = 8.dp),
                autoSize = TextAutoSize.StepBased(8.sp, forumStyle.fontSize),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = forumStyle
            )
        }
    }
}

@Composable
private fun ThreadMenu(
    isSeeLz: Boolean,
    isCollected: Boolean,
    isImmersiveMode: Boolean,
    isDesc: Boolean,
    onSeeLzClick: () -> Unit,
    onCollectClick: () -> Unit,
    onImmersiveModeClick: () -> Unit,
    onDescClick: () -> Unit,
    onShareClick: () -> Unit,
    onCopyLinkClick: () -> Unit,
    onReportClick: () -> Unit,
    onDeleteClick: (() -> Unit)?,
    requestCloseMenu: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(M3ESpacing.Md),
    ) {
        com.huanchengfly.tieba.post.core.ui.component.M3EConnectedButtonGroup(
            options = listOf(
                com.huanchengfly.tieba.post.core.ui.component.M3EConnectedOption(
                    value = "lz",
                    label = stringResource(id = R.string.title_see_lz),
                    icon = if (isSeeLz) Icons.Rounded.Face6 else Icons.Rounded.FaceRetouchingOff,
                ),
                com.huanchengfly.tieba.post.core.ui.component.M3EConnectedOption(
                    value = "collect",
                    label = stringResource(id = if (isCollected) R.string.title_collected else R.string.title_uncollected),
                    icon = if (isCollected) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                ),
            ),
            selectedValue = when {
                isSeeLz -> "lz"
                isCollected -> "collect"
                else -> ""
            },
            onSelect = { key ->
                requestCloseMenu()
                if (key == "lz") onSeeLzClick() else if (key == "collect") onCollectClick()
            },
            modifier = Modifier.fillMaxWidth(),
            fillWidth = true,
        )

        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            M3ESegmentedItem(
                position = M3EGroupPosition.Top,
                headlineContent = { Text(stringResource(id = R.string.title_pure_read)) },
                leadingContent = { Icon(if (isImmersiveMode) Icons.AutoMirrored.Rounded.ChromeReaderMode else Icons.AutoMirrored.Outlined.ChromeReaderMode, null) },
                trailingContent = { com.huanchengfly.tieba.post.core.ui.component.M3ESwitch(checked = isImmersiveMode, onCheckedChange = null) },
                onClick = {
                    requestCloseMenu()
                    onImmersiveModeClick()
                },
            )
            M3ESegmentedItem(
                position = if (onDeleteClick != null) M3EGroupPosition.Middle else M3EGroupPosition.Bottom,
                headlineContent = { Text(stringResource(CoreUiR.string.core_ui_title_share)) },
                leadingContent = { Icon(Icons.Rounded.Share, null) },
                onClick = { requestCloseMenu(); onShareClick() },
            )
            M3ESegmentedItem(
                position = if (onDeleteClick != null) M3EGroupPosition.Middle else M3EGroupPosition.Bottom,
                headlineContent = { Text(stringResource(id = R.string.title_copy_link)) },
                leadingContent = { Icon(Icons.Rounded.ContentCopy, null) },
                onClick = { requestCloseMenu(); onCopyLinkClick() },
            )
            M3ESegmentedItem(
                position = if (onDeleteClick != null) M3EGroupPosition.Middle else M3EGroupPosition.Bottom,
                headlineContent = { Text(stringResource(id = R.string.title_report)) },
                leadingContent = { Icon(Icons.Rounded.Report, null) },
                onClick = { requestCloseMenu(); onReportClick() },
            )
            if (onDeleteClick != null) {
                M3ESegmentedItem(
                    position = M3EGroupPosition.Bottom,
                    headlineContent = { Text(stringResource(id = R.string.title_delete)) },
                    leadingContent = { Icon(Icons.Rounded.Delete, null, tint = MaterialTheme.colorScheme.error) },
                    onClick = { requestCloseMenu(); onDeleteClick() },
                )
            }
        }
    }
}

@Composable
private fun CollectionsUpdatedSnack(
    snackbarHostState: SnackbarHostState,
    extra: ThreadFrom.Store,
    onLoadLatest: () -> Unit
) {
    var showed by rememberSaveable { mutableStateOf(false) }
    if (showed) return // Display only once

    val context = LocalContext.current
    LaunchedEffect(Unit) {
        val result = snackbarHostState.showSnackbar(
            context.getString(R.string.message_store_thread_update, extra.maxFloor),
            context.getString(R.string.button_load_new),
            true,
            SnackbarDuration.Long
        )
        if (result == SnackbarResult.ActionPerformed) {
            onLoadLatest()
        }
        showed = true
    }
}

@Composable
private fun CollectionsUpdateDialog(markedPost: PostData, onUpdate: (PostData) -> Unit, onBack: () -> Unit) {
    val updateCollectMarkDialogState = rememberDialogState()
    LaunchedEffect(markedPost) {
        updateCollectMarkDialogState.show()
    }

    if (!updateCollectMarkDialogState.show) return
    ConfirmDialog(
        dialogState = updateCollectMarkDialogState,
        onConfirm = {
            onUpdate(markedPost)
        },
        onDismiss = onBack,
    ) {
        Text(stringResource(R.string.message_update_collect_mark, markedPost.floor))
    }
}

@Composable
private fun ThreadOrPostDeleteDialog(
    deletePost: PostData?,
    firstPost: PostData?,
    onConfirm: () -> Job,
    onCancel: () -> Unit
) {
    val dialogState = rememberDialogState()
    LaunchedEffect(deletePost) {
        if (deletePost != null) dialogState.show()
    }

    if (!dialogState.show || firstPost == null) return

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
        if (deletePost == null || deleting) {
            Text(text = stringResource(id = R.string.dialog_content_wait))
        } else {
            val postType = if (deletePost.id == firstPost.id) {
                stringResource(id = R.string.this_thread)
            } else {
                stringResource(R.string.tip_post_floor, deletePost.floor)
            }
            Text(text = stringResource(id = R.string.message_confirm_delete, postType))
        }
    }
}

