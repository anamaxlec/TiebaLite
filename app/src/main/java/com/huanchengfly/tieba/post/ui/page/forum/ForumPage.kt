package com.huanchengfly.tieba.post.ui.page.forum

import android.content.Context
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationConstants
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.shrinkVertically
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.runtime.mutableStateMapOf
import com.huanchengfly.tieba.post.core.data.model.settings.ForumSortType
import com.huanchengfly.tieba.post.core.designsystem.component.M3EDualIslandActionFab
import com.huanchengfly.tieba.post.core.designsystem.component.rememberM3EReduceMotion
import com.huanchengfly.tieba.post.core.ui.photoview.LocalPhotoViewerController
import com.huanchengfly.tieba.post.core.ui.photoview.PhotoLaunchSource
import com.huanchengfly.tieba.post.core.ui.util.m3eSmoothScrollToTop
import com.huanchengfly.tieba.post.ui.sharedForumAvatar
import com.huanchengfly.tieba.post.utils.ImageUtil
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerDefaults
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.PostAdd
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.NonRestartableComposable
import androidx.compose.runtime.computedStateOf
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.movableContentOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.fastForEach
import androidx.compose.ui.util.lerp
import androidx.core.util.getOrDefault
import androidx.core.util.set
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.arch.GlobalEvent
import com.huanchengfly.tieba.post.arch.collectCommonUiEventWithLifecycle
import com.huanchengfly.tieba.post.arch.collectUiEventWithLifecycle
import com.huanchengfly.tieba.post.arch.emitGlobalEvent
import com.huanchengfly.tieba.post.arch.isOverlapping
import com.huanchengfly.tieba.post.arch.isScrolling
import com.huanchengfly.tieba.post.arch.onGlobalEvent
import com.huanchengfly.tieba.post.core.data.model.settings.ForumFAB
import com.huanchengfly.tieba.post.core.designsystem.theme.TiebaLiteTheme
import com.huanchengfly.tieba.post.core.designsystem.theme.M3EMetrics
import com.huanchengfly.tieba.post.core.designsystem.theme.M3ESpacing
import com.huanchengfly.tieba.post.core.designsystem.theme.m3ePageCanvas
import com.huanchengfly.tieba.post.core.designsystem.component.M3ECapsuleAction
import com.huanchengfly.tieba.post.core.designsystem.component.M3ECapsuleStatusChip
import com.huanchengfly.tieba.post.core.designsystem.component.M3EContextualCapsuleBar
import com.huanchengfly.tieba.post.core.designsystem.component.M3EShapeBurst
import com.huanchengfly.tieba.post.core.designsystem.component.M3EFloatingToolbarPrimaryFab
import com.huanchengfly.tieba.post.core.designsystem.component.m3eFloatingToolbarBottomPadding
import com.huanchengfly.tieba.post.core.ui.component.M3ELinearWavyProgress
import com.huanchengfly.tieba.post.core.ui.component.M3ESplitActionButton
import com.huanchengfly.tieba.post.core.ui.component.M3EBackButton
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.plus
import com.huanchengfly.tieba.post.core.navigation.LocalBackButtonState
import com.huanchengfly.tieba.post.core.navigation.Navigator
import com.huanchengfly.tieba.post.core.network.model.protos.FrsTabInfo
import com.huanchengfly.tieba.post.core.ui.FloatProducer
import com.huanchengfly.tieba.post.core.ui.animation.localSharedBounds
import com.huanchengfly.tieba.post.core.ui.component.ActionItem
import com.huanchengfly.tieba.post.core.ui.context.LocalHabitSettings
import com.huanchengfly.tieba.post.core.ui.layout.isWindowHeightCompact
import com.huanchengfly.tieba.post.core.ui.modifier.clickableNoIndication
import com.huanchengfly.tieba.post.core.ui.modifier.onCase
import com.huanchengfly.tieba.post.core.ui.util.isListDetail
import com.huanchengfly.tieba.post.core.ui.util.toastShort
import com.huanchengfly.tieba.post.ui.models.forum.ForumData
import com.huanchengfly.tieba.post.ui.models.forum.GoodClassify
import com.huanchengfly.tieba.post.ui.page.Destination
import com.huanchengfly.tieba.post.ui.page.Destination.ForumDetail
import com.huanchengfly.tieba.post.ui.page.Destination.ForumSearchPost
import com.huanchengfly.tieba.post.ui.page.forum.ForumViewModel.Companion.ForumViewVmFactory
import com.huanchengfly.tieba.post.ui.page.forum.generaltablist.GeneralTabListPage
import com.huanchengfly.tieba.post.ui.page.forum.generaltablist.GeneralTabListUiEvent
import com.huanchengfly.tieba.post.ui.page.forum.threadlist.ForumThreadList
import com.huanchengfly.tieba.post.ui.page.forum.threadlist.ForumThreadListUiEvent
import com.huanchengfly.tieba.post.ui.page.forum.threadlist.ForumType
import com.huanchengfly.tieba.post.ui.page.main.explore.createThreadClickListeners
import com.huanchengfly.tieba.post.ui.page.photoview.PhotoViewActivity
import com.huanchengfly.tieba.post.ui.page.thread.ThreadLikeUiEvent
import com.huanchengfly.tieba.post.ui.utils.rememberScrollOrientationConnection
import com.huanchengfly.tieba.post.ui.widgets.compose.Avatar
import com.huanchengfly.tieba.post.ui.widgets.compose.BlurScaffold
import com.huanchengfly.tieba.post.ui.widgets.compose.ClickMenu
import com.huanchengfly.tieba.post.ui.widgets.compose.CollapsingAvatarTopAppBar
import com.huanchengfly.tieba.post.ui.widgets.compose.ConfirmDialog
import com.huanchengfly.tieba.post.ui.widgets.compose.Container
import com.huanchengfly.tieba.post.ui.widgets.compose.FeedCardPlaceholder
import com.huanchengfly.tieba.post.ui.widgets.compose.MenuScope
import com.huanchengfly.tieba.post.ui.widgets.compose.MoreMenuItem
import com.huanchengfly.tieba.post.ui.widgets.compose.SwipeToDismissSnackbarHost
import com.huanchengfly.tieba.post.ui.widgets.compose.placeholder
import com.huanchengfly.tieba.post.ui.widgets.compose.rememberDialogState
import com.huanchengfly.tieba.post.ui.widgets.compose.rememberPagerListStates
import com.huanchengfly.tieba.post.ui.widgets.compose.rememberSnackbarHostState
import com.huanchengfly.tieba.post.ui.widgets.compose.scrollToTop
import com.huanchengfly.tieba.post.ui.widgets.compose.states.StateScreen
import com.huanchengfly.tieba.post.utils.LocalAccount
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.milliseconds
import com.huanchengfly.tieba.post.core.ui.R as CoreUiR

/** The default expanded height of a Forum TopAppBar */
private val ForumAppbarExpandHeight: Dp = 144.dp

/** The default subtitle enter transition of a Forum TopAppBar */
private val TopBarSubtitleEnterTransition: EnterTransition =
    fadeIn(animationSpec = tween(delayMillis = 50)) + expandVertically(animationSpec = tween(delayMillis = 50))

/** The default subtitle exit transition of a Forum TopAppBar */
private val TopBarSubtitleExitTransition: ExitTransition
    get() = ExitTransition.None

/** DefaultTabs(Latest, Good) + NavTab */
private fun Context.buildForumTabs(navTabInfo: List<FrsTabInfo>?): List<FrsTabInfo> {
    val defaultTabs = listOf(
        FrsTabInfo(tabId = TAB_FORUM_LATEST, tabName = getString(R.string.tab_forum_latest)),
        FrsTabInfo(tabId = TAB_FORUM_GOOD, tabName = getString(R.string.tab_forum_good)),
    )
    return if (navTabInfo.isNullOrEmpty()) defaultTabs else defaultTabs + navTabInfo
}

@Composable
private fun ForumAvatar(
    modifier: Modifier = Modifier,
    avatar: String?,
    forum: String,
    transitionKey: String?
) {
    if (avatar.isNullOrEmpty()) {
        Box(modifier = modifier.placeholder(shape = CircleShape))
    } else {
        val context = LocalContext.current
        val photoViewer = LocalPhotoViewerController.current
        var boundsInWindow by remember { mutableStateOf<Rect?>(null) }
        val sourceKey = remember(forum, avatar) { "forum_avatar_${forum}_${avatar.hashCode()}" }
        val isHiddenByViewer = photoViewer?.activeSourceKey == sourceKey
        Avatar(
            data = avatar,
            modifier = modifier
                .onGloballyPositioned { coords ->
                    if (coords.isAttached) boundsInWindow = coords.boundsInWindow()
                }
                .graphicsLayer { alpha = if (isHiddenByViewer) 0f else 1f }
                .clickable {
                    if (photoViewer != null) {
                        photoViewer.openSinglePhoto(
                            url = avatar,
                            picId = ImageUtil.getPicId(avatar),
                            source = boundsInWindow?.let {
                                PhotoLaunchSource(
                                    boundsInWindow = it,
                                    isCircle = true,
                                    thumbnailUrl = avatar,
                                    aspectRatio = 1f,
                                    sourceKey = sourceKey,
                                )
                            },
                        )
                    } else {
                        PhotoViewActivity.launchSinglePhoto(context, url = avatar)
                    }
                }
                .onCase(!isListDetail()) {
                    sharedForumAvatar(transitionKey)
                },
        )
    }
}

@Composable
fun ForumPage(
    forumName: String,
    avatarUrl: String?,
    transitionKey: String?,
    navigator: Navigator,
    modifier: Modifier = Modifier,
    viewModel: ForumViewModel = hiltViewModel<ForumViewModel, ForumViewVmFactory> { factory ->
        factory.create(forumName)
    },
) {
    val context = LocalContext.current
    val loggedIn = LocalAccount.current != null
    val coroutineScope = rememberCoroutineScope()
    val snackbarHostState = rememberSnackbarHostState()
    val onShowSnackbarShort: (CharSequence) -> Unit = {
        coroutineScope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(message = it.toString())
        }
    }

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val forumData = uiState.forum
    val forumTabs: List<FrsTabInfo> by remember {
        derivedStateOf { context.buildForumTabs(uiState.forum?.navTabInfo) }
    }
    val forumSortTypes = viewModel.forumSortTypes
    val defaultSortType = LocalHabitSettings.current.forumSortType
    // Reactive SnapshotStateMap mirrors viewModel.forumSortTypes so the bottom sort capsule updates instantly.
    val reactiveSortTypes = remember { mutableStateMapOf<Int, Int>() }
    val reduceMotion = rememberM3EReduceMotion()
    var signBurstKey by remember { mutableIntStateOf(0) }
    var refreshSpinDegrees by remember { mutableIntStateOf(0) }
    var sortFlipDegrees by remember { mutableIntStateOf(0) }

    val pagerState = rememberPagerState { forumTabs.size }
    val listStates by rememberUpdatedState(rememberPagerListStates(pagerState.pageCount))
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    val scrollOrientationConnection = rememberScrollOrientationConnection()

    viewModel.uiEvent.collectUiEventWithLifecycle {
        val message = when (it) {
            is ForumUiEvent.AddThread -> when {
                !loggedIn -> toastShort(R.string.title_not_logged_in)

                it.forumId != null -> navigator.navigate(
                    key = Destination.Reply(forumId = it.forumId, forumName, threadId = 0L)
                )

                else -> getString(R.string.toast_add_thread_failed)
            }

            is ForumUiEvent.SignIn.Success -> {
                signBurstKey += 1
                getString(R.string.toast_sign_success, it.signBonusPoint, it.userSignRank)
            }

            is ForumUiEvent.SignIn.Failure -> getString(R.string.toast_sign_failed, it.errorMsg)

            is ForumUiEvent.Like.Success -> getString(R.string.toast_like_success, it.memberSum)

            is ForumUiEvent.Like.Failure -> getString(R.string.toast_like_failed, it.errorMsg)

            is ForumUiEvent.Dislike.Success -> getString(R.string.toast_unlike_success)

            is ForumUiEvent.Dislike.Failure -> getString(R.string.toast_unlike_failed, it.errorMsg)

            is ForumUiEvent.PinShortcut.Success -> getString(R.string.toast_send_to_desktop_success)

            is ForumUiEvent.PinShortcut.Failure -> getString(R.string.toast_send_to_desktop_failed, it.errorMsg)

            is ForumUiEvent.ScrollToTop -> {
                val index = forumTabs.indexOfFirst { tab -> tab.tabId == it.tabId }
                scrollBehavior.state.contentOffset = 0f
                scrollBehavior.state.heightOffset = 0f
                listStates.getOrNull(index)?.m3eSmoothScrollToTop(reduceMotion = reduceMotion)
            }

            else -> it.toString()
        }
        if (message is String) {
            onShowSnackbarShort(message)
        }
    }

    viewModel.uiEvent.collectCommonUiEventWithLifecycle(
        onToast = onShowSnackbarShort,
        onNavigateUp = navigator::navigateUp
    )

    onGlobalEvent<ThreadLikeUiEvent>(coroutineScope) {
        onShowSnackbarShort(it.toMessage(context))
    }

    val unlikeDialogState = rememberDialogState()
    if (unlikeDialogState.show) {
        ConfirmDialog(
            dialogState = unlikeDialogState,
            onConfirm = viewModel::onDislikeForum,
            title = {
                Text(text = stringResource(R.string.title_dialog_unfollow_forum, forumName))
            }
        )
    }

    val heroCoordinator = com.huanchengfly.tieba.post.core.ui.animation.LocalHeroTransitionCoordinator.current
    val threadClickListeners = remember(navigator, context, heroCoordinator, forumName) {
        createThreadClickListeners(
            onNavigate = navigator::navigate,
            heroScope = "forum_${forumName}",
            heroCoordinator = heroCoordinator,
            context = context,
        )
    }
    val forumThreadPages = remember(threadClickListeners) {
        ForumType.entries.map { forumType ->
            movableContentOf<PaddingValues, ForumData, Int> { contentPadding, forum, initialSortType ->
                ForumThreadList(
                    threadClickListeners = threadClickListeners,
                    onForumRuleClicked = { navigator.navigate(Destination.ForumRuleDetail(forum.id)) },
                    forumId = forum.id,
                    forumName = forum.name,
                    forumRuleTitle = forum.forumRuleTitle.takeUnless { forumType == ForumType.Good },
                    type = forumType,
                    contentPadding = contentPadding,
                    initialSortType = initialSortType,
                    listState = listStates[forumType.ordinal]
                )
            }
        }
    }

    onGlobalEvent<GlobalEvent.AddThreadSuccess>(coroutineScope) {
        val tabId = forumTabs[pagerState.currentPage].tabId
        val event = if (tabId == TAB_FORUM_LATEST || tabId == TAB_FORUM_GOOD) {
            ForumThreadListUiEvent.Refresh(isGood = tabId == TAB_FORUM_GOOD)
        } else {
            GeneralTabListUiEvent.Refresh(tabId = tabId)
        }
        coroutineScope.emitGlobalEvent(event)
    }


    BlurScaffold(
        modifier = modifier,
        backgroundColor = MaterialTheme.colorScheme.m3ePageCanvas,
        topHazeBlock = {
            blurEnabled = (listStates[pagerState.currentPage].canScrollBackward ||
                    scrollBehavior.isOverlapping) && uiState.error == null
        },
        topBar = {
            val onTitleClicked: () -> Unit = { navigator.navigate(key = ForumDetail(forumName)) }

            CollapsingAvatarTopAppBar(
                avatar = {
                    ForumAvatar(
                        modifier = Modifier.matchParentSize(),
                        avatar = forumData?.avatar ?: avatarUrl,
                        forum = forumName,
                        transitionKey = transitionKey
                    )
                },
                title = {
                    Text(
                        text = stringResource(id = R.string.title_forum, forumName),
                        modifier = Modifier
                            .clickableNoIndication(enabled = forumData != null, onClick = onTitleClicked),
                        maxLines = 1,
                        overflow = TextOverflow.MiddleEllipsis,
                    )
                },
                subtitle = {
                    AnimatedVisibility(
                        visible = forumData != null,
                        modifier = Modifier.clickableNoIndication(onClick = onTitleClicked),
                        enter = TopBarSubtitleEnterTransition,
                        exit = TopBarSubtitleExitTransition
                    ) {
                        forumData?.let { ForumSubtitle(forum = it) }
                    }
                },
                navigationIcon = {
                    if (LocalBackButtonState.current) {
                        M3EBackButton(onClick = navigator::navigateUp, modifier = Modifier.padding(start = 8.dp))
                    }
                },
                actions = {
                    if (forumData == null) return@CollapsingAvatarTopAppBar // Loading

                    val forumSignFollowVisibility by remember {
                        computedStateOf { scrollBehavior.state.collapsedFraction < SignActionVisibilityThreshold }
                    }
                    if (loggedIn && forumSignFollowVisibility) {
                        ForumSignFollowActionButton(
                            forum = forumData,
                            onFollow = viewModel::onLikeForum,
                            onSignIn = viewModel::onSignIn,
                            collapsedFraction = { scrollBehavior.state.collapsedFraction },
                            burstKey = signBurstKey,
                        )
                    }


                    ClickMenu(
                        menuContent = {
                            TextMenuItem(
                                text = CoreUiR.string.core_ui_title_share,
                                onClick = viewModel::shareForum
                            )

                            TextMenuItem(text = R.string.title_send_to_desktop) {
                                viewModel.sendToDesktop(context.getString(R.string.title_forum, forumData.name))
                            }

                            if (loggedIn && forumData.liked) {
                                TextMenuItem(text = R.string.button_unfollow, onClick = unlikeDialogState::show)
                            }

                            if (loggedIn && !forumSignFollowVisibility) {
                                ForumSignFollowMenuItem(forumData, viewModel::onLikeForum, viewModel::onSignIn)
                            }
                        },
                        triggerShape = CircleShape,
                        content = MoreMenuItem,
                    )
                },
                expandedHeight = ForumAppbarExpandHeight,
                colors = TiebaLiteTheme.topAppBarColors,
                scrollBehavior = scrollBehavior,
            )  {
                ForumTab(
                    modifier = Modifier.fillMaxWidth(),
                    pagerState = pagerState,
                    tabs = forumTabs,
                    sortTypes = forumSortTypes,
                    onSortTypeChanged = { newSortType ->
                        val currentTabId = forumTabs[pagerState.currentPage].tabId
                        viewModel.onSortTypeChanged(currentTabId, newSortType)
                        forumSortTypes[currentTabId] = newSortType
                        reactiveSortTypes[currentTabId] = newSortType
                    },
                )

                val classifyVisible by remember {
                    computedStateOf { pagerState.currentPage == TAB_FORUM_GOOD }
                }
                val goodClassifies = uiState.forum?.goodClassifies ?: return@CollapsingAvatarTopAppBar
                // Compose ClassifyTabs inside the TopAppBar for background blurring
                AnimatedVisibility(visible = classifyVisible) {
                    ClassifyTabs(
                        goodClassifies = goodClassifies,
                        selectedItem = uiState.goodClassifyId,
                        onSelected = viewModel::onGoodClassifyChanged
                    )
                }
            }
        },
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
    ) { contentPadding ->
        Box(modifier = Modifier.fillMaxSize()) {
        StateScreen(
            modifier = Modifier
                .fillMaxSize()
                .nestedScroll(connection = scrollOrientationConnection)
                .nestedScroll(connection = scrollBehavior.nestedScrollConnection),
            isLoading = forumData == null,
            error = uiState.error,
            loadingScreen = {
                ForumThreadsPlaceholder(threadCount = if (isWindowHeightCompact()) 4 else 8)
            },
            screenPadding = contentPadding
        ) {
            if (forumData != null) {
                val extraAboveNavBar = com.huanchengfly.tieba.post.core.designsystem.component.rememberFloatingDockExtraAboveNavBar()
                val listContentPadding = contentPadding + PaddingValues(bottom = M3EMetrics.ContextualCapsuleHeight + extraAboveNavBar + 20.dp)
                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier
                        .fillMaxSize(),
                    flingBehavior = PagerDefaults.flingBehavior(pagerState, snapPositionalThreshold = 0.75f),
                    key = { it },
                    beyondViewportPageCount = 0,
                    verticalAlignment = Alignment.Top,
                ) { page ->
                    val currentTab = forumTabs[page]
                    val initialSortType = forumSortTypes.getOrDefault(key = currentTab.tabId, defaultSortType)
                    when (currentTab.tabId) {
                        TAB_FORUM_LATEST, TAB_FORUM_GOOD -> {
                            forumThreadPages[page](listContentPadding, forumData, initialSortType)
                        }
                        else -> {
                            GeneralTabListPage(
                                forumId = forumData.id,
                                forumName = forumName,
                                initialSortType = initialSortType,
                                navTabInfo = currentTab,
                                threadClickListeners = threadClickListeners,
                                contentPadding = listContentPadding,
                                listState = listStates[page],
                            )
                        }
                    }
                }
            }
        }

        if (forumData != null) {
            val toolbarVisible by remember {
                computedStateOf {
                    uiState.error == null &&
                            navigator.state.currentKey is Destination.Forum &&
                            !pagerState.isScrolling
                }
            }
            val currentTabIndex = pagerState.currentPage.coerceIn(0, (forumTabs.size - 1).coerceAtLeast(0))
            val currentTab = forumTabs.getOrNull(currentTabIndex)
            val currentTabId = currentTab?.tabId ?: TAB_FORUM_LATEST
            val currentListState = listStates.getOrNull(currentTabIndex)
            val isScrolledDown = currentListState?.canScrollBackward == true
            val canSortCurrentTab = currentTabId != TAB_FORUM_GOOD
            val sortType = reactiveSortTypes[currentTabId] ?: forumSortTypes.getOrDefault(currentTabId, defaultSortType)
            val isSendSort = sortType == ForumSortType.BY_SEND
            val shortSortLabel = stringResource(
                if (isSendSort) R.string.sort_label_send else R.string.sort_label_reply
            )
            val chipTitle = currentTab?.tabName.orEmpty()
            val statusText = if (canSortCurrentTab) {
                "$chipTitle · $shortSortLabel"
            } else {
                chipTitle
            }
            val onToggleSortOrTop: () -> Unit = {
                if (canSortCurrentTab) {
                    val nextSort = if (isSendSort) ForumSortType.BY_REPLY else ForumSortType.BY_SEND
                    forumSortTypes[currentTabId] = nextSort
                    reactiveSortTypes[currentTabId] = nextSort
                    sortFlipDegrees += 180
                    viewModel.onSortTypeChanged(currentTabId, nextSort)
                } else if (isScrolledDown) {
                    coroutineScope.launch {
                        scrollBehavior.state.contentOffset = 0f
                        scrollBehavior.state.heightOffset = 0f
                        currentListState?.m3eSmoothScrollToTop(reduceMotion = reduceMotion)
                    }
                } else {
                    // On non-sortable tab already at top, jump straight back to 最新 tab.
                    coroutineScope.launch { pagerState.animateScrollToPage(TAB_FORUM_LATEST) }
                }
            }
            val showPostAction = !LocalHabitSettings.current.hideReply

            // Re:Source x M3E dual-island dock: interactive sort capsule + detached 52dp Search FAB
            // (exact visual parity with the Home dock's trailing search circle!).
            M3EContextualCapsuleBar(
                modifier = Modifier.align(Alignment.BottomCenter),
                visible = toolbarVisible,
                floatingActionButton = {
                    M3EDualIslandActionFab(
                        icon = Icons.Rounded.Search,
                        contentDescription = stringResource(R.string.btn_search_in_forum),
                        containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                        contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                        contentKey = "forum_search",
                        onClick = {
                            forumData?.let { navigator.navigate(ForumSearchPost(forumName, it.id)) }
                        },
                    )
                },
            ) {
                M3ECapsuleStatusChip(
                    text = statusText,
                    progress = 0f,
                    showProgressRail = false,
                    active = canSortCurrentTab && isSendSort,
                    leadingIcon = if (canSortCurrentTab) Icons.Rounded.SwapVert else if (isScrolledDown) Icons.Rounded.ArrowUpward else null,
                    leadingIconRotationDegrees = if (canSortCurrentTab) sortFlipDegrees.toFloat() else 0f,
                    onClick = onToggleSortOrTop,
                )

                Spacer(modifier = Modifier.weight(1f))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    if (showPostAction) {
                        M3ECapsuleAction(
                            icon = Icons.Rounded.PostAdd,
                            contentDescription = stringResource(R.string.btn_post),
                            selected = true,
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            onClick = { viewModel.onFabClicked(ForumFAB.POST, currentTabId) },
                        )
                    }

                    M3ECapsuleAction(
                        icon = Icons.Rounded.Refresh,
                        contentDescription = stringResource(R.string.btn_refresh),
                        iconRotationDegrees = refreshSpinDegrees.toFloat(),
                        onClick = {
                            refreshSpinDegrees += 360
                            viewModel.onFabClicked(ForumFAB.REFRESH, currentTabId)
                        },
                    )

                    AnimatedVisibility(
                        visible = isScrolledDown && canSortCurrentTab,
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
                            onClick = {
                                viewModel.onFabClicked(ForumFAB.BACK_TO_TOP, currentTabId)
                            },
                        )
                    }
                }
            }
        }
        }
    }
}

private const val SignActionVisibilityThreshold = 0.1f // 10% Collapsing

@Composable
private fun ForumSignFollowActionButton(
    modifier: Modifier = Modifier,
    forum: ForumData,
    onFollow: () -> Unit,
    onSignIn: () -> Unit,
    collapsedFraction: FloatProducer,
    burstKey: Int = 0,
) {
    val label = when {
        !forum.liked -> stringResource(R.string.button_follow)
        forum.signed -> stringResource(R.string.button_signed_in, forum.signedDays)
        else -> stringResource(R.string.button_sign_in)
    }
    M3EShapeBurst(burstKey = burstKey) {
    androidx.compose.material3.Button(
        onClick = if (forum.liked) onSignIn else onFollow,
        modifier = modifier.graphicsLayer {
            alpha = lerp(1f, 0f, collapsedFraction() * (1 / SignActionVisibilityThreshold))
        },
        enabled = !forum.signed || !forum.liked,
        shape = CircleShape,
        colors = if (!forum.liked) {
            ButtonDefaults.buttonColors()
        } else {
            ButtonDefaults.filledTonalButtonColors()
        },
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
    ) {
        val iconRes = when {
            !forum.liked -> R.drawable.ic_favorite
            forum.signed -> null
            else -> R.drawable.ic_oksign
        }
        if (iconRes != null) {
            Icon(
                imageVector = ImageVector.vectorResource(id = iconRes),
                contentDescription = null,
                modifier = Modifier.size(16.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
        }
        Text(text = label, style = MaterialTheme.typography.labelLarge)
    }
    }
}

/** Menu item version of [ForumSignFollowActionButton] */
@NonRestartableComposable
@Composable
private fun MenuScope.ForumSignFollowMenuItem(forum: ForumData, onFollow: () -> Unit, onSignIn: () -> Unit) {
    if (forum.liked && forum.signed) return // No thing to do

    TextMenuItem(
        text = stringResource(if (!forum.liked) R.string.button_follow else R.string.button_sign_in),
        onClick = if (forum.liked) onSignIn else onFollow,
    )
}

@Composable
private fun ForumSubtitle(modifier: Modifier = Modifier, forum: ForumData) {
    Column(modifier = modifier) {
        AnimatedVisibility(
            visible = forum.liked,
            modifier = Modifier.fillMaxWidth(),
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically(),
        ) {
            val progressAnimatable = remember { Animatable(forum.levelProgress) }

            Column(
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                M3ELinearWavyProgress(
                    progress = { progressAnimatable.value },
                    modifier = Modifier
                        .fillMaxWidth(0.75f)
                        .clip(CircleShape),
                )
                Text(
                    text = stringResource(R.string.tip_forum_header_liked, forum.level, forum.levelName),
                )
            }

            if (forum.signed) {
                LaunchedEffect(Unit) {
                    if (forum.levelProgress != progressAnimatable.targetValue) { // Skip signed forum
                        progressAnimatable.snapTo(0f)
                        delay(AnimationConstants.DefaultDurationMillis.milliseconds)
                        progressAnimatable.animateTo(forum.levelProgress, spring(stiffness = Spring.StiffnessLow))
                    }
                }
            }
        }

        if (!forum.liked && !forum.slogan.isNullOrEmpty()) {
            Text(text = forum.slogan, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun ClassifyTabs(
    goodClassifies: List<GoodClassify>,
    selectedItem: Int?,
    onSelected: (Int) -> Unit,
) {
    LazyRow(
        modifier = Modifier.padding(top = 0.dp, bottom = 6.dp),
        contentPadding = PaddingValues(horizontal = M3ESpacing.ScreenHorizontal),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        items(items = goodClassifies, key = { it.second /* class_id */ }) { (name, id) ->
            val isSelected = selectedItem == id
            val bg by androidx.compose.animation.animateColorAsState(
                targetValue = if (isSelected) {
                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                } else {
                    androidx.compose.ui.graphics.Color.Transparent
                },
                label = "GoodClassifyBg",
            )
            val fg by androidx.compose.animation.animateColorAsState(
                targetValue = if (isSelected) {
                    MaterialTheme.colorScheme.onPrimaryContainer
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f)
                },
                label = "GoodClassifyFg",
            )
            Box(
                modifier = Modifier
                    .height(30.dp)
                    .clip(CircleShape)
                    .background(bg, CircleShape)
                    .clickable(enabled = !isSelected) { onSelected(id) }
                    .padding(horizontal = 11.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = name,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                    color = fg,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun ForumThreadsPlaceholder(modifier: Modifier = Modifier, threadCount: Int) {
    Container(modifier = modifier) {
        Column {
            repeat(times = threadCount) {
                FeedCardPlaceholder()
            }
        }
    }
}