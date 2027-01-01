package com.huanchengfly.tieba.post.ui.page.thread

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.scaleIn
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import com.huanchengfly.tieba.post.core.designsystem.component.M3EDualIslandActionFab
import com.huanchengfly.tieba.post.core.designsystem.theme.m3eFloatingContainer
import com.huanchengfly.tieba.post.core.designsystem.component.rememberM3EReduceMotion
import com.huanchengfly.tieba.post.core.ui.animation.HeroTransitionKeys
import com.huanchengfly.tieba.post.core.ui.animation.LocalHeroTransitionCoordinator
import com.huanchengfly.tieba.post.core.ui.util.m3eSmoothScrollToTop
import com.huanchengfly.tieba.post.ui.sharedForumAvatar
import androidx.compose.foundation.layout.width
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.material.icons.rounded.Close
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
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material.icons.rounded.VerticalAlignTop
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.material3.Button
import androidx.compose.material3.FloatingToolbarDefaults
import androidx.compose.material3.FloatingToolbarExitDirection.Companion.Bottom
import androidx.compose.material3.FloatingToolbarScrollBehavior
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Slider
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.computedStateOf
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Density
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
import com.huanchengfly.tieba.post.core.designsystem.component.M3ECapsuleAction
import com.huanchengfly.tieba.post.core.designsystem.component.M3ECapsuleStatusChip
import com.huanchengfly.tieba.post.core.designsystem.component.M3EContextualCapsuleBar
import com.huanchengfly.tieba.post.core.designsystem.component.M3EShapeBurst
import com.huanchengfly.tieba.post.core.designsystem.component.M3EFloatingToolbarPrimaryFab
import com.huanchengfly.tieba.post.core.designsystem.component.m3eFloatingToolbarBottomPadding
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
import com.huanchengfly.tieba.post.core.database.dao.ThreadFloorHistoryPojo
import com.huanchengfly.tieba.post.core.navigation.LocalBackButtonState
import com.huanchengfly.tieba.post.core.navigation.Navigator
import com.huanchengfly.tieba.post.core.navigation.popUpNavigate
import com.huanchengfly.tieba.post.core.ui.ProvideContentColor
import com.huanchengfly.tieba.post.core.ui.animation.FadedVisibility
import com.huanchengfly.tieba.post.core.ui.animation.LocalSharedTransitionScope
import com.huanchengfly.tieba.post.ui.common.ThreadSharedContainerRoot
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
import com.huanchengfly.tieba.post.ui.page.search.M3ESearchField
import com.huanchengfly.tieba.post.ui.page.Destination
import com.huanchengfly.tieba.post.ui.page.thread.ThreadViewModel.Companion.ThreadVmFactory
import com.huanchengfly.tieba.post.ui.page.threadstore.ThreadStoreUiEvent
import com.huanchengfly.tieba.post.ui.widgets.compose.PullToRefreshBox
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
import kotlin.math.roundToInt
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

/** Fresh LazyColumn layout for event collectors that captured composition-local values. */
private fun ThreadUiState.toJumpLayout(): ThreadJumpLogic.Layout {
    val onlyAuthorId = onlyAuthor.authorId
    return ThreadJumpLogic.Layout(
        hasFirstPost = ThreadFilterLogic.filterFirstPost(firstPost, onlyAuthorId) != null,
        hasHeader = thread != null,
        hasPrevious = pageData.hasPrevious,
        isDescending = sortType == ThreadSortType.BY_DESC,
        latestPostsCount = latestPosts?.let { ThreadFilterLogic.filterPosts(it, onlyAuthorId).size } ?: 0,
    )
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
    val hazeState: com.huanchengfly.tieba.post.ui.widgets.compose.TbHazeState? = null

    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val isEmpty by remember {
        computedStateOf { state.data.isEmpty() && state.firstPost == null }
    }

    val lazyListState = rememberLazyListState()
    var showSearchBar by rememberSaveable { mutableStateOf(false) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    val onlyAuthorId = state.onlyAuthor.authorId
    val filteredFirstPost = remember(state.firstPost, onlyAuthorId) {
        ThreadFilterLogic.filterFirstPost(state.firstPost, onlyAuthorId)
    }
    val filteredPosts = remember(state.data, onlyAuthorId) {
        ThreadFilterLogic.filterPosts(state.data, onlyAuthorId)
    }
    val filteredLatestPosts = remember(state.latestPosts, onlyAuthorId) {
        state.latestPosts?.let { ThreadFilterLogic.filterPosts(it, onlyAuthorId) }
    }
    val jumpLayout = ThreadJumpLogic.Layout(
        hasFirstPost = filteredFirstPost != null,
        hasHeader = state.thread != null,
        hasPrevious = state.pageData.hasPrevious,
        isDescending = state.sortType == ThreadSortType.BY_DESC,
        latestPostsCount = filteredLatestPosts?.size ?: 0,
    )
    val useStickyHeader = LocalHabitSettings.current.stickyHeader
    val useStickyHeaderWorkaround = useStickyHeaderWorkaround()
    val topAppBarScrollBehavior = if (useStickyHeader) {
        TopAppBarDefaults.pinnedScrollBehavior()
    } else {
        TopAppBarDefaults.enterAlwaysScrollBehavior()
    }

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
                // This collector lives in a LaunchedEffect, so composition-local filtered lists
                // would be stale here; derive the layout from the latest state snapshot instead.
                val current = state
                val layout = current.toJumpLayout()
                val filtered = ThreadFilterLogic.filterPosts(current.data, current.onlyAuthor.authorId)
                val anchorId = current.data.getOrNull(it.previousIndex)?.id
                val filteredIndex = anchorId?.let { id -> filtered.fastIndexOf { p -> p.id == id } } ?: -1
                val targetIndex = ThreadJumpLogic.postItemIndex(layout, filteredIndex)
                    ?: (ThreadJumpLogic.postListStartIndex(layout) + it.previousIndex)
                lazyListState.scrollToItem(targetIndex, it.offset)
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
            val index = withContext(Dispatchers.Default) { filteredPosts.fastIndexOf { it.id == postId } }
            val targetIndex = ThreadJumpLogic.postItemIndex(jumpLayout, index)
            if (targetIndex != null) {
                lazyListState.animateScrollToItem(targetIndex)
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

    // Only modal bottom sheets intercept Back. Normal ThreadPage browsing must never swallow Back
    // so Android 14-16 Predictive Back finger-tracking pop remains active on every Thread visit.
    // While the in-thread search bar is open, system Back collapses it instead of leaving the page.
    BackHandler(enabled = showSearchBar) {
        showSearchBar = false
        searchQuery = ""
    }
    BackHandler(enabled = bottomSheetState.isVisible, onBack = onBackPressedCallback)

    val preview = navKey.preview
    val hasPreviewData = preview != null
    // Keep preview 1L card on screen for the ENTIRE duration until real firstPost arrives — never swap it
    // mid-flight for a blank grey screen, a centered spinner, or a full-screen error page.
    val showPreviewPlaceholder = hasPreviewData && state.firstPost == null
    val resolvedSharedCardKey = preview?.cardKey?.takeIf {
        it == com.huanchengfly.tieba.post.core.ui.animation.HeroTransitionKeys.threadCardContainer(threadId)
    } ?: com.huanchengfly.tieba.post.core.ui.animation.HeroTransitionKeys.threadCardContainer(threadId)

    // Single root sharedBounds container (solid opaque m3eCardContainer backing at z=4f with
    // 20dp<->0dp OverlayClip): fades inner content smoothly into the solid shell ONLY when a
    // matching FeedCard exists, preventing bleed-through replies and blank white voids.
    ThreadSharedContainerRoot(
        candidateCardKey = resolvedSharedCardKey,
        modifier = modifier,
    ) {
    MyScaffold(
        modifier = Modifier.fillMaxSize(),
        useMD2Layout = MaterialTheme.colorScheme.isTranslucent,
        topBar = {
            CenterAlignedTopAppBar(
                modifier = Modifier,
                title = {
                    val displayForum: SimpleForum? = state.forum ?: navKey.preview?.let { pv ->
                        if (pv.forumName.isNullOrBlank()) null
                        else SimpleForum(navKey.forumId ?: 0L, pv.forumName, pv.forumAvatarUrl)
                    }
                    displayForum?.let { forum ->
                        val heroCoordinator = LocalHeroTransitionCoordinator.current
                        val forumTransitionKey = remember(threadId, forum.second) {
                            HeroTransitionKeys.threadForum(threadId, forum.second)
                        }
                        ForumTitleChip(forum = forum, transitionKey = forumTransitionKey) {
                            heroCoordinator?.activateForum(forumTransitionKey)
                            navigator.navigate(
                                Destination.Forum(
                                    forumName = forum.second,
                                    avatar = forum.third,
                                    transitionKey = forumTransitionKey,
                                )
                            )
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
                    // Top bar keeps minimal controls; back-to-top lives solely in the bottom capsule dock.
                    IconButton(onClick = {
                        showSearchBar = !showSearchBar
                        if (!showSearchBar) searchQuery = ""
                    }) {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = stringResource(R.string.thread_search_action),
                        )
                    }
                    if (!LocalHabitSettings.current.hideLike) {
                        IconButton(onClick = { viewModel.onThreadLikeClicked() }) {
                            Icon(
                                imageVector = if (state.thread?.like?.liked == true) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                contentDescription = stringResource(CoreUiR.string.core_ui_btn_like),
                                tint = if (state.thread?.like?.liked == true) MaterialTheme.colorScheme.primary else LocalContentColor.current,
                            )
                        }
                    }
                    IconButton(onClick = { showBottomSheet = true }) {
                        Icon(
                            imageVector = Icons.Rounded.MoreVert,
                            contentDescription = stringResource(R.string.btn_more),
                        )
                    }
                },
                colors = TiebaLiteTheme.topAppBarColors.copy(
                    containerColor = MaterialTheme.colorScheme.m3ePageCanvas,
                    scrolledContainerColor = MaterialTheme.colorScheme.m3ePageCanvas,
                ),
                scrollBehavior = topAppBarScrollBehavior
            ) {
                if (useStickyHeaderWorkaround && !showPreviewPlaceholder && state.thread?.replyNum != null) {
                    AdaptiveThreadContainer {
                        StickyHeaderOverlay(state = lazyListState) {
                            ThreadHeader(
                                modifier = Modifier,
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
                modifier = Modifier.padding(
                    bottom = com.huanchengfly.tieba.post.core.designsystem.component.rememberFloatingSnackbarBottomOffset(
                        barHeight = M3EMetrics.ContextualCapsuleHeight,
                    ),
                ),
            )
        },
        backgroundColor = MaterialTheme.colorScheme.m3ePageCanvas,
    ) { padding ->
        val effectiveIsLoading = if (showPreviewPlaceholder) false else state.isRefreshing
        val effectiveIsEmpty = if (showPreviewPlaceholder) false else isEmpty
        val effectiveError = if (showPreviewPlaceholder) null else state.error
        StateScreen(
            modifier = Modifier.fillMaxSize(),
            isEmpty = effectiveIsEmpty,
            isLoading = effectiveIsLoading,
            error = effectiveError,
            onReload = onRefreshClicked,
            screenPadding = padding,
        ) {
                // Draw list first so floating toolbar & FAB layer above content
                val contentPadding = padding.fixedTopBarPadding()
                val density = LocalDensity.current
                val searchJumpScrollOffset = with(density) {
                    -((contentPadding.calculateTopPadding() + 112.dp).toPx()).roundToInt()
                }
                var highlightedPostId by remember { mutableStateOf<Long?>(null) }
                var pendingHighlightPostId by remember { mutableStateOf<Long?>(null) }
                val reduceMotion = rememberM3EReduceMotion()
                val filteredSearchPosts = filteredPosts
                val searchMatches = remember(filteredFirstPost, filteredSearchPosts, searchQuery) {
                    ThreadSearchLogic.findMatches(filteredFirstPost, filteredSearchPosts, searchQuery)
                }
                var searchCursor by remember(searchQuery) { mutableIntStateOf(0) }
                val currentSearchIndex = ThreadSearchLogic.clampIndex(searchCursor, searchMatches.size)
                val jumpToSearchMatch: (Int) -> Unit = { index ->
                    val match = searchMatches.getOrNull(index)
                    if (match != null) {
                        val postIndex = if (match.isFirstPost) {
                            if (filteredFirstPost != null) 0 else null
                        } else {
                            val filteredIndex = filteredSearchPosts.indexOfFirst { it.id == match.postId }
                            ThreadJumpLogic.postItemIndex(jumpLayout, filteredIndex)
                        }
                        if (postIndex != null) {
                            highlightedPostId = match.postId
                            coroutineScope.launch {
                                if (reduceMotion) {
                                    lazyListState.scrollToItem(postIndex, searchJumpScrollOffset)
                                } else {
                                    lazyListState.animateScrollToItem(postIndex, searchJumpScrollOffset)
                                }
                            }
                        }
                    }
                }
                var resumePromptFloor by remember { mutableStateOf<Int?>(null) }
                var resumePromptPostId by remember { mutableStateOf<Long?>(null) }
                var resumePromptSeeLz by remember { mutableStateOf(false) }
                val haptic = LocalHapticFeedback.current

                // Absorb readingProgressHistory into the left capsule chip (no black Snackbar toast).
                LaunchedEffect(viewModel.readingProgressHistory) {
                    viewModel.readingProgressHistory?.takeIf { it.floor > 0 && it.pid > 0L }?.let { history ->
                        resumePromptFloor = history.floor
                        resumePromptPostId = history.pid
                        resumePromptSeeLz = history.isSeeLz
                        viewModel.readingProgressHistory = null
                    }
                }

                // Never prompt to resume when the saved pid is the first post (首楼).
                LaunchedEffect(state.firstPost?.id, resumePromptPostId) {
                    val pid = resumePromptPostId ?: return@LaunchedEffect
                    if (state.firstPost?.id == pid) {
                        resumePromptFloor = null
                        resumePromptPostId = null
                    }
                }

                // Lightweight auto-fade after 10 seconds of inactivity.
                LaunchedEffect(resumePromptFloor) {
                    if (resumePromptFloor != null) {
                        kotlinx.coroutines.delay(10_000L)
                        resumePromptFloor = null
                        resumePromptPostId = null
                    }
                }

                // Smoothly fade away the tonal highlight after 600ms.
                LaunchedEffect(highlightedPostId) {
                    if (highlightedPostId != null) {
                        kotlinx.coroutines.delay(600L)
                        highlightedPostId = null
                    }
                }

                // After cross-page load brings target post into view, smoothly scroll & highlight it.
                LaunchedEffect(state.data, filteredPosts, filteredFirstPost, jumpLayout, pendingHighlightPostId) {
                    val targetId = pendingHighlightPostId ?: return@LaunchedEffect
                    val targetIndex = if (filteredFirstPost?.id == targetId) {
                        0
                    } else {
                        val index = withContext(Dispatchers.Default) { filteredPosts.fastIndexOf { it.id == targetId } }
                        ThreadJumpLogic.postItemIndex(jumpLayout, index)
                    }
                    if (targetIndex != null) {
                        if (reduceMotion) lazyListState.scrollToItem(targetIndex)
                        else lazyListState.animateScrollToItem(targetIndex)
                        highlightedPostId = targetId
                        pendingHighlightPostId = null
                    } else if (state.onlyAuthor.isActive &&
                        (state.firstPost?.id == targetId || state.data.fastFirstOrNull { it.id == targetId } != null)
                    ) {
                        // The target floor is hidden by the client-side "only TA" filter; clear it
                        // so the next recomposition can locate and scroll to the floor.
                        viewModel.onClearOnlyAuthor()
                    }
                }

                val pullRefreshState = rememberPullToRefreshState()
                PullToRefreshBox(
                    isRefreshing = if (showPreviewPlaceholder) false else (state.isRefreshing || (state.pageData.hasPrevious && state.isLoadingMore)),
                    enabled = !showPreviewPlaceholder,
                    onRefresh = {
                        if (state.pageData.hasPrevious) {
                            val firstPostOffset = lazyListState.layoutInfo.visibleItemsInfo
                                .firstOrNull { it.contentType === Type.Post }?.offset ?: 0
                            viewModel.requestLoadPrevious(offset = firstPostOffset)
                        } else {
                            viewModel.requestLoad(0, postId)
                        }
                    },
                    state = pullRefreshState,
                    contentPadding = PaddingValues(top = contentPadding.calculateTopPadding()),
                ) {
                AdaptiveThreadContainer {
                    val baseDensity = LocalDensity.current
                    CompositionLocalProvider(
                        LocalDensity provides Density(
                            density = baseDensity.density,
                            fontScale = baseDensity.fontScale * viewModel.readerFontScale,
                        )
                    ) {
                    ThreadContent(
                        modifier = Modifier
                            .hazeSource(hazeState?.state)
                            .nestedScroll(topAppBarScrollBehavior.nestedScrollConnection),
                        viewModel = viewModel,
                        lazyListState = lazyListState,
                        contentPadding = contentPadding + PaddingValues(
                            bottom = M3EMetrics.ContextualCapsuleHeight +
                                com.huanchengfly.tieba.post.core.designsystem.component.rememberFloatingDockExtraAboveNavBar() + 20.dp,
                        ),
                        topAppBarScrollBehavior = topAppBarScrollBehavior,
                        useStickyHeader = useStickyHeader && !useStickyHeaderWorkaround,
                        highlightedPostId = highlightedPostId,
                        preview = preview,
                        showPreviewPlaceholder = showPreviewPlaceholder,
                    )
                    }
                }

                }

                // Accurate viewport snapshot for floor number & progress rail (fixes bottom 19L / 100% bug).
                val totalPages = state.pageData.total.coerceAtLeast(1)
                val isDescending = state.sortType == ThreadSortType.BY_DESC
                val currentPage by remember {
                    derivedStateOf {
                        val cp = state.pageData.current
                        if (cp > 0) cp else 1
                    }
                }
                val viewportSnapshot by remember {
                    derivedStateOf {
                        val info = lazyListState.layoutInfo
                        val visible = info.visibleItemsInfo
                        val firstItem = visible.firstOrNull()
                        val visibleFloors = visible.mapNotNull { item ->
                            when (item.contentType) {
                                Type.FirstPost -> 1
                                Type.Post -> {
                                    val pid = item.key as? Long
                                    state.data.fastFirstOrNull { p -> p.id == pid }?.floor
                                }
                                else -> null
                            }
                        }
                        ThreadViewportSnapshot(
                            totalItemsCount = info.totalItemsCount,
                            firstVisibleIndex = lazyListState.firstVisibleItemIndex,
                            firstVisibleScrollOffset = lazyListState.firstVisibleItemScrollOffset,
                            firstVisibleItemSize = firstItem?.size ?: 0,
                            visibleItemsCount = visible.size,
                            canScrollBackward = lazyListState.canScrollBackward,
                            canScrollForward = lazyListState.canScrollForward,
                            firstVisibleFloor = visibleFloors.firstOrNull(),
                            lastVisibleFloor = visibleFloors.lastOrNull(),
                            visibleFloors = visibleFloors,
                            isFirstPostVisibleAtTop = firstItem?.contentType === Type.FirstPost,
                        )
                    }
                }
                val currentFloor by remember {
                    derivedStateOf {
                        ThreadReadingProgress.resolveCurrentFloor(
                            viewportSnapshot,
                            fallbackFloor = state.data.firstOrNull()?.floor ?: 1,
                        )
                    }
                }
                val readingProgress by remember {
                    derivedStateOf { ThreadReadingProgress.calculateProgress(viewportSnapshot) }
                }

                // Auto-dismiss the integrated "继续 xL" capsule if the user manually scrolls down near/past it.
                LaunchedEffect(currentFloor, resumePromptFloor) {
                    val targetFloor = resumePromptFloor ?: return@LaunchedEffect
                    if (lazyListState.canScrollBackward && currentFloor >= (targetFloor - 1).coerceAtLeast(2)) {
                        resumePromptFloor = null
                        resumePromptPostId = null
                    }
                }

                val onResumeClick: () -> Unit = {
                    val targetPid = resumePromptPostId
                    val targetFloor = resumePromptFloor
                    val targetSeeLz = resumePromptSeeLz
                    resumePromptFloor = null
                    resumePromptPostId = null
                    if (targetPid != null) {
                        haptic.performHapticFeedback(HapticFeedbackType.KeyboardTap)
                        val needsReload = if (targetFloor != null) {
                            viewModel.onResumeReading(
                                ThreadFloorHistoryPojo(floor = targetFloor, pid = targetPid, isSeeLz = targetSeeLz)
                            )
                        } else {
                            viewModel.requestLoad(0, targetPid)
                            true
                        }
                        coroutineScope.launch {
                            if (needsReload) {
                                pendingHighlightPostId = targetPid
                            } else {
                                val targetIndex = withContext(Dispatchers.Default) {
                                    if (filteredFirstPost?.id == targetPid) {
                                        0
                                    } else {
                                        val index = filteredPosts.fastIndexOf { it.id == targetPid }
                                        ThreadJumpLogic.postItemIndex(jumpLayout, index)
                                    }
                                }
                                if (targetIndex != null) {
                                    if (reduceMotion) lazyListState.scrollToItem(targetIndex)
                                    else lazyListState.animateScrollToItem(targetIndex)
                                    highlightedPostId = targetPid
                                } else {
                                    pendingHighlightPostId = targetPid
                                    val hiddenByOnlyAuthor = state.onlyAuthor.isActive && (
                                        state.firstPost?.id == targetPid ||
                                            state.data.fastFirstOrNull { it.id == targetPid } != null
                                    )
                                    if (hiddenByOnlyAuthor) {
                                        // Target floor is already loaded but hidden by the "only TA"
                                        // filter: clear it and let pendingHighlight scroll on recompose.
                                        viewModel.onClearOnlyAuthor()
                                    } else {
                                        viewModel.requestLoad(0, targetPid)
                                    }
                                }
                            }
                        }
                    }
                }
                var pendingCollectBurst by remember { mutableStateOf(false) }
                var collectBurstKey by remember { mutableIntStateOf(0) }
                LaunchedEffect(state.thread?.collected) {
                    if (state.thread?.collected == true && pendingCollectBurst) {
                        collectBurstKey += 1
                        pendingCollectBurst = false
                    }
                }
                val onToggleCollect: () -> Unit = {
                    if (state.user == null) {
                        context.toastShort(R.string.title_not_logged_in)
                    } else if (state.thread?.collected == true) {
                        pendingCollectBurst = false
                        viewModel.removeFromCollections()
                    } else {
                        pendingCollectBurst = true
                        lazyListState.middleVisiblePost(state)?.let { post ->
                            viewModel.updateCollections(markedPost = post)
                        }
                    }
                }


                val showReplyFab = !LocalHabitSettings.current.hideReply
                val canScrollBack by remember { derivedStateOf { lazyListState.canScrollBackward } }
                var sortFlipDegrees by remember { mutableIntStateOf(if (isDescending) 180 else 0) }
                LaunchedEffect(isDescending) {
                    val desiredParity = if (isDescending) 1 else 0
                    val currentParity = ((sortFlipDegrees / 180) % 2 + 2) % 2
                    if (currentParity != desiredParity) {
                        sortFlipDegrees += 180
                    }
                }
                val smoothScrollToTopAction: () -> Unit = {
                    coroutineScope.launch {
                        lazyListState.m3eSmoothScrollToTop(reduceMotion = reduceMotion)
                    }
                    topAppBarScrollBehavior.state.contentOffset = 0f
                }

                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.BottomCenter,
                ) {
                    // Re:Source x M3E dual-island dock: 54dp main capsule + detached 48dp family circle FAB (6dp smaller for optical balance).
                    val isRtl = androidx.compose.ui.platform.LocalLayoutDirection.current == androidx.compose.ui.unit.LayoutDirection.Rtl
                    M3EContextualCapsuleBar(
                        floatingActionButton = {
                            if (showReplyFab) {
                                M3EDualIslandActionFab(
                                    icon = Icons.Rounded.Edit,
                                    contentDescription = stringResource(R.string.tip_reply_thread),
                                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                    contentKey = "reply",
                                    onClick = { viewModel.onReplyThread() },
                                )
                            } else {
                                // Geometric 90° rotation morph: <- (0°) rotates smoothly into ^ (90°) on scroll.
                                M3EDualIslandActionFab(
                                    icon = Icons.AutoMirrored.Rounded.ArrowBack,
                                    contentDescription = stringResource(if (canScrollBack) R.string.btn_back_to_top else R.string.button_back),
                                    containerColor = if (canScrollBack) MaterialTheme.colorScheme.tertiaryContainer else MaterialTheme.colorScheme.secondaryContainer,
                                    contentColor = if (canScrollBack) MaterialTheme.colorScheme.onTertiaryContainer else MaterialTheme.colorScheme.onSecondaryContainer,
                                    iconRotationDegrees = if (canScrollBack) (if (isRtl) -90f else 90f) else 0f,
                                    contentKey = "thread_smart_back_top",
                                    onClick = if (canScrollBack) smoothScrollToTopAction else onBackPressedCallback,
                                )
                            }
                        },
                    ) {
                        // Left slot: seamlessly morphs between "继续 xL" tertiaryContainer pill and live odometer chip.
                        AnimatedContent(
                            targetState = resumePromptFloor,
                            transitionSpec = {
                                if (reduceMotion) {
                                    fadeIn(tween(120)) togetherWith fadeOut(tween(100))
                                } else {
                                    (scaleIn(
                                        initialScale = 0.88f,
                                        animationSpec = spring(
                                            dampingRatio = Spring.DampingRatioMediumBouncy,
                                            stiffness = Spring.StiffnessMediumLow,
                                        ),
                                    ) + fadeIn(tween(140))) togetherWith fadeOut(tween(100))
                                }
                            },
                            label = "ThreadLeftCapsuleResume",
                        ) { resumeFloor ->
                            if (resumeFloor != null) {
                                Surface(
                                    onClick = onResumeClick,
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.tertiaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                                    shadowElevation = 0.dp,
                                    tonalElevation = 0.dp,
                                    modifier = Modifier.height(42.dp),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 13.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                                    ) {
                                        Text(
                                            text = stringResource(R.string.thread_resume_prompt, resumeFloor),
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontFeatureSettings = "tnum",
                                            ),
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                        )
                                        Icon(
                                            imageVector = Icons.Rounded.ArrowDownward,
                                            contentDescription = null,
                                            modifier = Modifier.size(15.dp),
                                        )
                                    }
                                }
                            } else {
                                M3ECapsuleStatusChip(
                                    text = "${currentFloor}L · $currentPage/$totalPages",
                                    progress = { readingProgress },
                                    rollIndex = currentFloor,
                                    onClick = { showBottomSheet = true },
                                )
                            }
                        }

                        Spacer(modifier = Modifier.weight(1f))

                        // Balanced action cluster (concentric rounded pills, no clunky hairline dividers)
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            // 1. 只看楼主 — expands smoothly into a highlighted primaryContainer capsule when active
                            M3ECapsuleAction(
                                icon = if (state.seeLz) Icons.Rounded.Face6 else Icons.Rounded.FaceRetouchingOff,
                                contentDescription = stringResource(R.string.title_see_lz),
                                selected = state.seeLz,
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                label = if (state.seeLz) stringResource(R.string.tip_lz) else null,
                                animateIconSwap = true,
                                onClick = viewModel::onSeeLzChanged,
                            )

                            // 2. 正序 / 倒序 — one-tap toggle with 180° spring flip rotation
                            M3ECapsuleAction(
                                icon = Icons.Rounded.SwapVert,
                                contentDescription = stringResource(if (isDescending) R.string.title_desc else R.string.title_asc),
                                selected = isDescending,
                                selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                                selectedContentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                label = if (resumePromptFloor == null && !showReplyFab) {
                                    stringResource(if (isDescending) R.string.title_desc else R.string.title_asc)
                                } else {
                                    null
                                },
                                iconRotationDegrees = sortFlipDegrees.toFloat(),
                                onClick = {
                                    val nextSort = if (isDescending) ThreadSortType.DEFAULT else ThreadSortType.BY_DESC
                                    viewModel.onSortChanged(nextSort)
                                },
                            )

                            // 3. 收藏 — organic M3E petal burst + elastic icon swap
                            M3EShapeBurst(
                                burstKey = collectBurstKey,
                                color = MaterialTheme.colorScheme.primary,
                                canvasSize = 48.dp,
                            ) {
                                M3ECapsuleAction(
                                    icon = if (state.thread?.collected == true) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                                    contentDescription = stringResource(
                                        if (state.thread?.collected == true) R.string.title_collected else R.string.title_uncollected
                                    ),
                                    selected = state.thread?.collected == true,
                                    selectedContainerColor = MaterialTheme.colorScheme.tertiaryContainer,
                                    selectedContentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                                    animateIconSwap = true,
                                    onClick = onToggleCollect,
                                )
                            }

                            // 4. When reply FAB occupies the detached circle, keep smooth back-to-top in capsule
                            if (showReplyFab) {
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
                                        onClick = smoothScrollToTopAction,
                                    )
                                }
                            }
                        }
                    }
                }

                // Floating M3E search bar + only-author filter chip (never alters list/sort state).
                Column(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp)
                        .padding(top = contentPadding.calculateTopPadding() + 4.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    AnimatedVisibility(
                        visible = showSearchBar,
                        enter = fadeIn(tween(140)) + expandVertically(tween(180)),
                        exit = fadeOut(tween(110)) + shrinkVertically(tween(150)),
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            M3ESearchField(
                                keyword = searchQuery,
                                onKeywordChange = { searchQuery = it },
                                modifier = Modifier.fillMaxWidth(),
                                placeholder = { Text(stringResource(R.string.thread_search_hint)) },
                                onBack = {
                                    showSearchBar = false
                                    searchQuery = ""
                                },
                            )
                            if (searchQuery.isNotBlank()) {
                                Surface(
                                    shape = RoundedCornerShape(18.dp),
                                    color = MaterialTheme.colorScheme.m3eFloatingContainer,
                                    contentColor = MaterialTheme.colorScheme.onSurface,
                                    tonalElevation = 0.dp,
                                    shadowElevation = 0.dp,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(start = 14.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Text(
                                            text = if (searchMatches.isEmpty()) {
                                                stringResource(R.string.thread_search_no_result)
                                            } else {
                                                stringResource(
                                                    R.string.thread_search_count,
                                                    currentSearchIndex + 1,
                                                    searchMatches.size,
                                                )
                                            },
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.primary,
                                        )
                                        val activeMatch = searchMatches.getOrNull(currentSearchIndex)
                                        if (activeMatch != null) {
                                            Text(
                                                text = buildAnnotatedString {
                                                    val start = activeMatch.highlightStart.coerceIn(0, activeMatch.snippet.length)
                                                    val end = activeMatch.highlightEnd.coerceIn(start, activeMatch.snippet.length)
                                                    append(activeMatch.snippet.substring(0, start))
                                                    withStyle(
                                                        SpanStyle(
                                                            color = MaterialTheme.colorScheme.primary,
                                                            fontWeight = FontWeight.Bold,
                                                        )
                                                    ) {
                                                        append(activeMatch.snippet.substring(start, end))
                                                    }
                                                    append(activeMatch.snippet.substring(end))
                                                },
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f),
                                            )
                                        } else {
                                            Spacer(modifier = Modifier.weight(1f))
                                        }
                                        IconButton(
                                            onClick = {
                                                if (searchMatches.isNotEmpty()) {
                                                    val previous = ThreadSearchLogic.previousMatchIndex(currentSearchIndex, searchMatches.size)
                                                    searchCursor = previous
                                                    jumpToSearchMatch(previous)
                                                }
                                            },
                                            enabled = searchMatches.isNotEmpty(),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.ArrowUpward,
                                                contentDescription = stringResource(R.string.thread_search_previous),
                                            )
                                        }
                                        IconButton(
                                            onClick = {
                                                if (searchMatches.isNotEmpty()) {
                                                    val next = ThreadSearchLogic.nextMatchIndex(currentSearchIndex, searchMatches.size)
                                                    searchCursor = next
                                                    jumpToSearchMatch(next)
                                                }
                                            },
                                            enabled = searchMatches.isNotEmpty(),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.ArrowDownward,
                                                contentDescription = stringResource(R.string.thread_search_next),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                    AnimatedVisibility(
                        visible = state.onlyAuthor.isActive,
                        enter = fadeIn(tween(140)) + expandVertically(tween(180)),
                        exit = fadeOut(tween(110)) + shrinkVertically(tween(150)),
                    ) {
                        Surface(
                            onClick = viewModel::onClearOnlyAuthor,
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.tertiaryContainer,
                            contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                            tonalElevation = 0.dp,
                            shadowElevation = 0.dp,
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Text(
                                    text = stringResource(
                                        R.string.thread_only_author_active,
                                        state.onlyAuthor.authorName.orEmpty(),
                                    ),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                Text(
                                    text = stringResource(R.string.thread_only_author_clear),
                                    style = MaterialTheme.typography.labelMedium,
                                )
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        }
                    }
                }

                if (showBottomSheet) {
                    M3EModalBottomSheet(
                        onDismissRequest = { showBottomSheet = false },
                        sheetState = bottomSheetState,
                        title = stringResource(R.string.title_thread_command),
                        subtitle = "${currentFloor}L · " + stringResource(R.string.tip_thread_page_progress, currentPage, totalPages),
                        headerAction = {
                            IconButton(onClick = { showBottomSheet = false }) {
                                Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.btn_close))
                            }
                        },
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 16.dp),
                    ) {
                        val isMyThread by remember(state.lz) {
                            derivedStateOf { state.user != null && state.lz?.id == state.user?.id }
                        }
                        val isDesc by remember { derivedStateOf { state.sortType == ThreadSortType.BY_DESC } }

                        // 1. Jump & navigation card (grouped M3E surface)
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(M3ERadius.GroupOuter),
                            color = MaterialTheme.colorScheme.m3eCardContainer,
                            shadowElevation = 0.dp,
                            tonalElevation = 0.dp,
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(
                                        text = stringResource(R.string.title_jump_page) + " · ${currentPage} / $totalPages",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                    Text(
                                        text = stringResource(R.string.tip_thread_read_progress, (readingProgress * 100).toInt()),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                }

                                if (totalPages > 1) {
                                    var sliderPage by remember(currentPage) { mutableStateOf(currentPage.toFloat()) }
                                    Slider(
                                        value = sliderPage,
                                        onValueChange = { sliderPage = it },
                                        onValueChangeFinished = {
                                            val target = sliderPage.toInt().coerceIn(1, totalPages)
                                            if (target != currentPage) viewModel.requestLoad(target)
                                        },
                                        valueRange = 1f..totalPages.toFloat().coerceAtLeast(2f),
                                        steps = (totalPages - 1).coerceIn(0, 49).takeIf { totalPages in 2..50 } ?: 0,
                                    )
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Button(
                                        onClick = { viewModel.requestLoad(1); showBottomSheet = false },
                                        enabled = totalPages > 1,
                                        shape = RoundedCornerShape(12.dp),
                                        colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                                            containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                                            contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                            disabledContainerColor = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.45f),
                                            disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f),
                                        ),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                        modifier = Modifier.weight(1f),
                                    ) {
                                        Text(stringResource(R.string.thread_page_first), style = MaterialTheme.typography.labelLarge, maxLines = 1)
                                    }
                                    Button(
                                        onClick = {
                                            val prev = (currentPage - 1).coerceAtLeast(1)
                                            viewModel.requestLoad(prev)
                                            showBottomSheet = false
                                        },
                                        enabled = currentPage > 1,
                                        shape = RoundedCornerShape(12.dp),
                                        colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                                            containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                                            contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                            disabledContainerColor = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.45f),
                                            disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f),
                                        ),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                        modifier = Modifier.weight(1f),
                                    ) {
                                        Text(stringResource(R.string.thread_page_prev), style = MaterialTheme.typography.labelLarge, maxLines = 1)
                                    }
                                    Button(
                                        onClick = {
                                            val next = (currentPage + 1).coerceAtMost(totalPages)
                                            viewModel.requestLoad(next)
                                            showBottomSheet = false
                                        },
                                        enabled = currentPage < totalPages,
                                        shape = RoundedCornerShape(12.dp),
                                        colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                                            containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                                            contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                            disabledContainerColor = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.45f),
                                            disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f),
                                        ),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                        modifier = Modifier.weight(1f),
                                    ) {
                                        Text(stringResource(R.string.thread_page_next), style = MaterialTheme.typography.labelLarge, maxLines = 1)
                                    }
                                    Button(
                                        onClick = { viewModel.requestLoad(totalPages); showBottomSheet = false },
                                        enabled = totalPages > 1,
                                        shape = RoundedCornerShape(12.dp),
                                        colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                                            containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                                            contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                            disabledContainerColor = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.45f),
                                            disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f),
                                        ),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                        modifier = Modifier.weight(1f),
                                    ) {
                                        Text(stringResource(R.string.thread_page_last), style = MaterialTheme.typography.labelLarge, maxLines = 1)
                                    }
                                }

                                // Quick page chips when page count is reasonable
                                if (totalPages in 2..12) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().horizontalScroll(androidx.compose.foundation.rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        for (p in 1..totalPages) {
                                            val selected = p == currentPage
                                            com.huanchengfly.tieba.post.core.ui.component.M3EPillTag(
                                                text = p.toString(),
                                                onClick = {
                                                    if (p != currentPage) viewModel.requestLoad(p)
                                                    showBottomSheet = false
                                                },
                                                containerColor = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHighest,
                                                contentColor = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                    }
                                }

                                // Reading font size adjustment row
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Text(
                                        text = stringResource(R.string.title_thread_font_size),
                                        style = MaterialTheme.typography.labelLarge,
                                        modifier = Modifier.padding(end = 6.dp),
                                    )
                                    val fontScaleOptions = listOf(
                                        0.9f to "A−",
                                        1.0f to stringResource(R.string.thread_font_scale_standard),
                                        1.12f to "A+",
                                    )
                                    fontScaleOptions.forEach { (scale, label) ->
                                        val active = kotlin.math.abs(viewModel.readerFontScale - scale) < 0.03f
                                        com.huanchengfly.tieba.post.core.ui.component.M3EPillTag(
                                            text = label,
                                            onClick = { viewModel.onReaderFontScaleChanged(scale) },
                                            containerColor = if (active) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceContainerHighest,
                                            contentColor = if (active) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        // 2. Sort toggle card
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(M3ERadius.GroupOuter),
                            color = MaterialTheme.colorScheme.m3eCardContainer,
                            shadowElevation = 0.dp,
                            tonalElevation = 0.dp,
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        val sortType = if (!isDesc) ThreadSortType.BY_DESC else ThreadSortType.DEFAULT
                                        viewModel.onSortChanged(sortType)
                                        showBottomSheet = false
                                    }
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.Sort, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(stringResource(R.string.title_sort), style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        text = stringResource(
                                            if (isDesc) R.string.thread_sort_desc_summary else R.string.thread_sort_asc_summary
                                        ),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                com.huanchengfly.tieba.post.core.ui.component.M3EPillTag(
                                    text = stringResource(if (isDesc) R.string.title_desc else R.string.title_asc),
                                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        // 3. Existing complete ThreadMenu (see-LZ, collect, immersive, share, copy, report, delete)
                        ThreadMenu(
                            isSeeLz = state.seeLz,
                            isCollected = state.thread?.collected == true,
                            isImmersiveMode = viewModel.isImmersiveMode,
                            isDesc = isDesc,
                            onSeeLzClick = viewModel::onSeeLzChanged,
                            onCollectClick = onToggleCollect,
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
                                val pid = state.firstPost!!.id
                                navigator.navigate(Destination.Report(pid))
                            },
                            onDeleteClick = viewModel::onDeleteThread.takeIf { isMyThread },
                            requestCloseMenu = { showBottomSheet = false },
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                    }
                }

                // Reading progress resume is now integrated directly into the left capsule ("继续 xL").
        }
    }
    }
}

@Composable
private fun ForumTitleChip(forum: SimpleForum, transitionKey: String, onForumClick: () -> Unit) {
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
                    .sharedForumAvatar(transitionKey)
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
        // Two independent toggle buttons so both see-LZ and collect can be toggled on/off independently.
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            ToggleButton(
                text = stringResource(id = R.string.title_see_lz),
                checked = isSeeLz,
                icon = if (isSeeLz) Icons.Rounded.Face6 else Icons.Rounded.FaceRetouchingOff,
                onClick = { requestCloseMenu(); onSeeLzClick() },
                modifier = Modifier.weight(1f).height(46.dp),
            )
            ToggleButton(
                text = stringResource(id = if (isCollected) R.string.title_collected else R.string.title_uncollected),
                checked = isCollected,
                icon = if (isCollected) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                onClick = { requestCloseMenu(); onCollectClick() },
                modifier = Modifier.weight(1f).height(46.dp),
            )
        }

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

