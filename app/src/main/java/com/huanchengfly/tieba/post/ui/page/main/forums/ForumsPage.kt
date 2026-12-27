package com.huanchengfly.tieba.post.ui.page.main.forums

import androidx.activity.compose.ReportDrawnWhen
import androidx.compose.animation.AnimatedContentScope
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.plus
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridItemSpanScope
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ViewAgenda
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.NonRestartableComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.paging.compose.LazyPagingItems
import androidx.paging.compose.collectAsLazyPagingItems
import androidx.paging.compose.itemContentType
import androidx.paging.compose.itemKey
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import com.airbnb.lottie.compose.LottieAnimation
import com.airbnb.lottie.compose.LottieCompositionSpec
import com.airbnb.lottie.compose.LottieConstants
import com.airbnb.lottie.compose.rememberLottieComposition
import com.google.accompanist.placeholder.PlaceholderDefaults
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.arch.isOverlapping
import com.huanchengfly.tieba.post.core.database.model.History
import com.huanchengfly.tieba.post.core.designsystem.component.M3EGroupedCard
import com.huanchengfly.tieba.post.core.designsystem.component.M3ESegmentedItem
import com.huanchengfly.tieba.post.core.designsystem.component.M3EShapeBurst
import com.huanchengfly.tieba.post.core.designsystem.component.navigationsuite.LocalNavSuiteScaffoldState
import com.huanchengfly.tieba.post.core.designsystem.component.navigationsuite.TbNavigationSuiteType.Companion.isFloatingNavigationBar
import com.huanchengfly.tieba.post.core.designsystem.component.navigationsuite.TbNavigationSuiteType.Companion.isNavigationBar
import com.huanchengfly.tieba.post.core.designsystem.theme.DefaultDarkColors
import com.huanchengfly.tieba.post.core.designsystem.theme.M3EGroupPosition
import com.huanchengfly.tieba.post.core.designsystem.theme.M3ERadius
import com.huanchengfly.tieba.post.core.designsystem.theme.M3ESpacing
import com.huanchengfly.tieba.post.core.designsystem.theme.TiebaLiteTheme
import com.huanchengfly.tieba.post.core.designsystem.theme.m3eCardContainer
import com.huanchengfly.tieba.post.core.designsystem.theme.m3eElevatedContainer
import com.huanchengfly.tieba.post.core.designsystem.theme.m3ePageCanvas
import com.huanchengfly.tieba.post.core.ui.animation.LocalSharedTransitionScope
import com.huanchengfly.tieba.post.core.ui.animation.localSharedBounds
import com.huanchengfly.tieba.post.core.ui.component.ActionItem
import com.huanchengfly.tieba.post.core.ui.component.M3EPillTag
import com.huanchengfly.tieba.post.core.ui.component.PositiveButton
import com.huanchengfly.tieba.post.core.ui.context.LocalUISettings
import com.huanchengfly.tieba.post.core.ui.layout.isWindowHeightCompact
import com.huanchengfly.tieba.post.core.ui.modifier.clickableNoIndication
import com.huanchengfly.tieba.post.core.ui.modifier.onCase
import com.huanchengfly.tieba.post.core.ui.modifier.onNotNull
import com.huanchengfly.tieba.post.ui.ForumAvatarSharedBoundsKey
import com.huanchengfly.tieba.post.ui.ForumTitleSharedBoundsKey
import com.huanchengfly.tieba.post.ui.models.LikedForum
import com.huanchengfly.tieba.post.ui.page.main.MainDestination
import com.huanchengfly.tieba.post.ui.page.main.OnMainNavigationScrollTopEvent
import com.huanchengfly.tieba.post.ui.page.main.bottomNavigationPlaceholder
import com.huanchengfly.tieba.post.ui.page.main.home.HomeViewModel
import com.huanchengfly.tieba.post.ui.page.main.explore.topAppBarBlurEffect
import com.huanchengfly.tieba.post.ui.widgets.compose.Avatar
import com.huanchengfly.tieba.post.ui.widgets.compose.ConfirmDialog
import com.huanchengfly.tieba.post.ui.widgets.compose.ErrorScreen
import com.huanchengfly.tieba.post.ui.widgets.compose.LocalHazeState
import com.huanchengfly.tieba.post.ui.widgets.compose.LongClickMenu
import com.huanchengfly.tieba.post.ui.widgets.compose.MyLazyVerticalGrid
import com.huanchengfly.tieba.post.ui.widgets.compose.MyScaffold
import com.huanchengfly.tieba.post.ui.widgets.compose.PullToRefreshBox
import com.huanchengfly.tieba.post.ui.widgets.compose.Sizes
import com.huanchengfly.tieba.post.ui.widgets.compose.TipScreen
import com.huanchengfly.tieba.post.ui.widgets.compose.TopAppBarPaged
import com.huanchengfly.tieba.post.ui.widgets.compose.color
import com.huanchengfly.tieba.post.ui.widgets.compose.placeholder
import com.huanchengfly.tieba.post.ui.widgets.compose.rememberDialogState
import com.huanchengfly.tieba.post.ui.widgets.compose.states.StateScreen
import com.huanchengfly.tieba.post.utils.LocalAccount
import com.huanchengfly.tieba.post.utils.TiebaUtil
import dev.chrisbanes.haze.hazeSource
import kotlin.random.Random

private val FORUM_AVATAR_SIZE = 26.dp

@Composable
private fun Header(
    text: String,
    modifier: Modifier = Modifier,
    trailingContent: (@Composable RowScope.() -> Unit)? = null,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = M3ESpacing.Xs, vertical = M3ESpacing.Sm),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.primary,
        )
        if (trailingContent != null) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(M3ESpacing.Xs),
                content = trailingContent,
            )
        }
    }
}

@Composable
private fun ForumItemPlaceholder(showAvatar: Boolean) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp),
        shape = RoundedCornerShape(M3ERadius.GroupOuter),
        color = MaterialTheme.colorScheme.m3eCardContainer,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val placeholderColor = PlaceholderDefaults.color()

            if (showAvatar) {
                Box(
                    modifier = Modifier
                        .size(FORUM_AVATAR_SIZE)
                        .placeholder(color = placeholderColor, shape = CircleShape),
                )
                Spacer(modifier = Modifier.width(14.dp))
            }

            Text(
                text = "",
                modifier = Modifier
                    .weight(1.0f)
                    .placeholder(color = placeholderColor),
            )

            Spacer(modifier = Modifier.width(8.dp))
            Box(
                modifier = Modifier
                    .width(48.dp)
                    .height(22.dp)
                    .placeholder(color = placeholderColor, shape = CircleShape),
            )
        }
    }
}

@Composable
fun HistoryItem(
    modifier: Modifier = Modifier,
    title: String,
    avatar: @Composable RowScope.() -> Unit,
    color: Color,
    contentColor: Color,
    onClick: () -> Unit = {},
) {
    Surface(
        onClick = onClick,
        modifier = modifier.height(IntrinsicSize.Min),
        shape = CircleShape,
        color = color,
        contentColor = contentColor,
    ) {
        Row(
            modifier = Modifier.padding(start = 12.dp, top = 4.dp, end = 14.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(M3ESpacing.Sm),
        ) {
            avatar()
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HistoryCard(
    modifier: Modifier = Modifier,
    history: List<History>,
    onClick: (History) -> Unit,
    onClear: () -> Unit,
) {
    var expandHistoryForum by rememberSaveable { mutableStateOf(true) }
    val degrees by animateFloatAsState(
        targetValue = if (expandHistoryForum) 180f else 0f,
        label = "ExpandRotateAnim",
    )

    M3EGroupedCard(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.m3eCardContainer,
        contentPadding = PaddingValues(horizontal = M3ESpacing.Lg, vertical = M3ESpacing.Sm),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .clickableNoIndication { expandHistoryForum = !expandHistoryForum }
                .padding(vertical = M3ESpacing.Xs),
        ) {
            Text(
                text = "最近逛的吧",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary,
            )
            Spacer(modifier = Modifier.weight(1f))
            TextButton(
                onClick = onClear,
                contentPadding = PaddingValues(horizontal = M3ESpacing.Sm, vertical = 0.dp),
                modifier = Modifier.heightIn(min = 28.dp),
            ) {
                Icon(
                    imageVector = Icons.Outlined.DeleteOutline,
                    contentDescription = null,
                    modifier = Modifier.size(14.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.width(3.dp))
                Text(
                    text = stringResource(R.string.button_clear),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Icon(
                imageVector = Icons.Rounded.KeyboardArrowDown,
                contentDescription = stringResource(id = R.string.desc_show),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.graphicsLayer { rotationZ = degrees },
            )
        }

        AnimatedVisibility(visible = expandHistoryForum) {
            FlowRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = M3ESpacing.Xs, bottom = M3ESpacing.Xs),
                horizontalArrangement = Arrangement.spacedBy(M3ESpacing.Sm),
                verticalArrangement = Arrangement.spacedBy(M3ESpacing.Sm),
            ) {
                history.forEach { item ->
                    HistoryItem(
                        title = item.name,
                        avatar = {
                            if (item.avatar.isNotBlank()) {
                                ForumRealAvatar(avatar = item.avatar, modifier = Modifier)
                            }
                        },
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        contentColor = MaterialTheme.colorScheme.onSurface,
                        onClick = { onClick(item) },
                    )
                }
            }
        }
    }
}

@Composable
private fun ForumRealAvatar(
    avatar: String,
    modifier: Modifier = Modifier,
) {
    var loadFailed by remember(avatar) { mutableStateOf(false) }
    if (avatar.isBlank() || loadFailed) return
    val context = LocalContext.current
    AsyncImage(
        model = ImageRequest.Builder(context)
            .data(avatar)
            .size(96)
            .build(),
        onError = { loadFailed = true },
        contentDescription = null,
        contentScale = ContentScale.Crop,
        modifier = modifier
            .size(24.dp)
            .clip(CircleShape),
    )
}

@NonRestartableComposable
@Composable
private fun ForumItemContent(
    forum: LikedForum,
    showAvatar: Boolean = true,
    position: M3EGroupPosition = M3EGroupPosition.Single,
) {
    val levelColor = remember(forum.level) { Color(com.huanchengfly.tieba.post.utils.ColorUtils.getIconColorByLevel(forum.level.filter { it.isDigit() }.toIntOrNull() ?: 1)) }
    M3ESegmentedItem(
        position = position,
        containerColor = MaterialTheme.colorScheme.m3eCardContainer,
        contentPadding = PaddingValues(horizontal = M3ESpacing.Md, vertical = M3ESpacing.Md),
        leadingContent = if (showAvatar && forum.avatar.isNotBlank()) {
            { ForumRealAvatar(avatar = forum.avatar) }
        } else null,
        headlineContent = {
            Text(
                text = forum.name,
                modifier = Modifier.localSharedBounds(key = ForumTitleSharedBoundsKey(forum.name, null)),
                overflow = TextOverflow.Ellipsis,
                maxLines = 1,
                style = MaterialTheme.typography.titleSmall,
            )
        },
        trailingContent = {
            M3EPillTag(
                text = forum.level,
                leadingIcon = if (forum.signed) Icons.Rounded.Check else null,
                containerColor = if (forum.signed) levelColor.copy(alpha = 0.18f) else MaterialTheme.colorScheme.m3eElevatedContainer,
                contentColor = if (forum.signed) levelColor else MaterialTheme.colorScheme.onSurfaceVariant,
            )
        },
    )
}

private fun LazyGridScope.forumItems(
    forums: LazyPagingItems<LikedForum>,
    isTopPinnedForum: Boolean,
    showAvatar: Boolean,
    listSingle: Boolean,
    onClick: (forum: LikedForum) -> Unit,
    onUnfollow: (forum: LikedForum) -> Unit,
    onPinnedForumChanged: (forum: LikedForum, isTop: Boolean) -> Unit,
) {
    val contentType: (index: Int) -> Any? = forums.itemContentType { ForumType.ListItem }

    items(count = forums.itemCount, key = forums.itemKey { it.id }, contentType = contentType) { index ->
        val context = LocalContext.current
        val forum = forums[index]
        val position = if (listSingle) {
            M3EGroupPosition.of(index = index, count = forums.itemCount)
        } else {
            M3EGroupPosition.Single
        }
        val spacingModifier = if (listSingle) {
            Modifier.padding(horizontal = M3ESpacing.ScreenHorizontal, vertical = M3ESpacing.GroupItemGap / 2)
        } else {
            Modifier.padding(horizontal = M3ESpacing.Sm, vertical = M3ESpacing.Sm)
        }

        if (forum != null) {
            LongClickMenu(
                menuContent = {
                    TextMenuItem(text = if (isTopPinnedForum) R.string.menu_top_del else R.string.menu_top) {
                        onPinnedForumChanged(forum, !isTopPinnedForum)
                    }
                    TextMenuItem(text = R.string.title_copy_forum_name) {
                        TiebaUtil.copyText(context, forum.name)
                    }
                    TextMenuItem(text = R.string.button_unfollow) {
                        onUnfollow(forum)
                    }
                },
                modifier = Modifier
                    .animateItem(fadeInSpec = null, fadeOutSpec = null)
                    .then(spacingModifier),
                shape = RoundedCornerShape(M3ERadius.GroupOuter),
                onClick = { onClick(forum) },
            ) {
                ForumItemContent(forum = forum, showAvatar = showAvatar, position = position)
            }
        } else {
            Box(modifier = spacingModifier) {
                ForumItemPlaceholder(false)
            }
        }
    }
}

private val DefaultGridSpan: LazyGridItemSpanScope.() -> GridItemSpan = {
    GridItemSpan(maxLineSpan)
}

private sealed interface ForumType {
    object Header : ForumType
    object History : ForumType
    object ListItem : ForumType
    object GridItem : ForumType
}

@Composable
fun AnimatedContentScope.ForumsPage(
    onExploreClicked: () -> Unit = {},
    onLoginClicked: () -> Unit,
    onForumClicked: (LikedForum) -> Unit,
    onHistoryClicked: (History) -> Unit,
    viewModel: HomeViewModel = hiltViewModel<HomeViewModel>(),
) {
    val loggedIn = LocalAccount.current != null
    val hazeState = LocalHazeState.current
    val sharedTransitionScope = LocalSharedTransitionScope.current
    val context = LocalContext.current
    val navigationSuiteType = LocalNavSuiteScaffoldState.current.layoutType
    val isFloatingNavigationBar = navigationSuiteType.isFloatingNavigationBar
    val isNavigationBar = isFloatingNavigationBar || navigationSuiteType.isNavigationBar
    val gridState = rememberLazyGridState()
    val scrollBehavior = if (hazeState != null) TopAppBarDefaults.pinnedScrollBehavior() else null

    var unfollowForum by remember { mutableStateOf<LikedForum?>(null) }
    val confirmUnfollowDialog = rememberDialogState()
    unfollowForum?.let {
        ConfirmDialog(
            dialogState = confirmUnfollowDialog,
            onConfirm = {
                viewModel.onDislikeForum(forum = it)
            },
            onDismiss = { unfollowForum = null },
            title = { Text(text = stringResource(R.string.button_unfollow)) },
        ) {
            Text(text = stringResource(R.string.title_dialog_unfollow_forum, it.name))
        }
    }

    MyScaffold(
        useMD2Layout = hazeState == null,
        backgroundColor = MaterialTheme.colorScheme.m3ePageCanvas,
        topBar = {
            TopAppBarPaged(
                modifier = Modifier
                    .topAppBarBlurEffect(
                        hazeState = hazeState,
                        blurEnabled = { gridState.canScrollBackward || scrollBehavior?.isOverlapping == true },
                    ),
                title = {
                    Text(
                        text = stringResource(R.string.title_forums_tab),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                    )
                },
                actions = {
                    if (loggedIn) {
                        val isSigning by viewModel.isOkSignWorkerRunning.collectAsStateWithLifecycle(true)
                        var pendingOkSignBurst by remember { mutableStateOf(false) }
                        var okSignBurstKey by remember { mutableIntStateOf(0) }
                        LaunchedEffect(isSigning) {
                            if (!isSigning && pendingOkSignBurst) {
                                pendingOkSignBurst = false
                                okSignBurstKey += 1
                            }
                        }
                        M3EShapeBurst(
                            burstKey = okSignBurstKey,
                            canvasSize = 54.dp,
                        ) {
                            ActionItem(
                                icon = ImageVector.vectorResource(id = R.drawable.ic_oksign),
                                contentDescription = stringResource(R.string.title_oksign),
                                enabled = !isSigning,
                                onClick = {
                                    if (!isSigning) {
                                        pendingOkSignBurst = true
                                        TiebaUtil.startSign(context)
                                    }
                                },
                            )
                        }
                    }
                    ActionItem(
                        icon = Icons.Outlined.ViewAgenda,
                        contentDescription = stringResource(R.string.title_switch_list_single),
                        onClick = viewModel::onListModeChanged,
                    )
                },
                scrollBehavior = scrollBehavior,
                canScrollBackward = {
                    sharedTransitionScope?.isTransitionActive != true && !transition.isRunning && gridState.canScrollBackward
                },
            )
        },
        bottomBar = bottomNavigationPlaceholder,
        bottomBarAtop = isFloatingNavigationBar,
    ) { contentPaddings ->
        val coroutineScope = rememberCoroutineScope()
        val uiState by viewModel.uiState.collectAsStateWithLifecycle()
        val forums = viewModel.forums.collectAsLazyPagingItems()
        val pinnedForums = viewModel.pinnedForums.collectAsLazyPagingItems()
        val historyForums by viewModel.historyFlow.collectAsStateWithLifecycle()

        val isEmpty = pinnedForums.itemCount == 0 && forums.itemCount == 0
        val isPinnedNotEmpty = pinnedForums.itemCount > 0
        val hasHistory = !historyForums.isNullOrEmpty()

        val listSingle = LocalUISettings.current.homeForumList
        val gridCells = remember(listSingle) {
            if (listSingle) GridCells.Fixed(1) else GridCells.Adaptive(180.dp)
        }

        val onUnfollow: (LikedForum) -> Unit = {
            unfollowForum = it
            confirmUnfollowDialog.show()
        }

        OnMainNavigationScrollTopEvent<MainDestination.Forums>(
            coroutineScope = coroutineScope,
            topAppBarState = scrollBehavior?.state,
            scrollableState = { gridState },
        )

        Box(modifier = Modifier.fillMaxSize()) {
            PullToRefreshBox(
                isRefreshing = historyForums != null && uiState.isLoading && loggedIn,
                onRefresh = viewModel::onRefresh,
                enabled = loggedIn,
                contentPadding = contentPaddings,
            ) {
                MyLazyVerticalGrid(
                    columns = gridCells,
                    modifier = Modifier
                        .fillMaxSize()
                        .onNotNull(hazeState?.state) { hazeSource(state = it) }
                        .onNotNull(scrollBehavior) { nestedScroll(it.nestedScrollConnection) },
                    state = gridState,
                    contentPadding = contentPaddings + PaddingValues(bottom = M3ESpacing.Lg),
                ) {
                    if (hasHistory) {
                        item(key = ForumType.History.hashCode(), DefaultGridSpan, { ForumType.History }) {
                            HistoryCard(
                                history = historyForums.orEmpty(),
                                onClick = onHistoryClicked,
                                onClear = viewModel::onClearForumHistory,
                                modifier = Modifier.padding(
                                    horizontal = M3ESpacing.ScreenHorizontal,
                                    vertical = M3ESpacing.Sm,
                                ),
                            )
                        }
                    }

                    if (!loggedIn) {
                        item(key = "guest_login_banner", DefaultGridSpan, { ForumType.Header }) {
                            GuestLoginBanner(
                                onLoginClicked = onLoginClicked,
                                onExploreClicked = onExploreClicked,
                                modifier = Modifier.padding(
                                    horizontal = M3ESpacing.ScreenHorizontal,
                                    vertical = M3ESpacing.Sm,
                                ),
                            )
                        }
                    } else if (uiState.error != null && isEmpty && !hasHistory) {
                        item(key = "error_state", DefaultGridSpan, { ForumType.Header }) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = M3ESpacing.ScreenHorizontal, vertical = M3ESpacing.Md),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(M3ESpacing.Sm),
                            ) {
                                Text(
                                    text = stringResource(R.string.title_empty),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                TextButton(onClick = viewModel::onRefresh) {
                                    Text(text = stringResource(R.string.btn_refresh))
                                }
                            }
                        }
                    } else {
                        if (isPinnedNotEmpty) {
                            item(key = R.string.title_top_forum, DefaultGridSpan, { ForumType.Header }) {
                                Header(
                                    text = stringResource(id = R.string.title_top_forum),
                                    modifier = Modifier.padding(horizontal = M3ESpacing.ScreenHorizontal, vertical = M3ESpacing.Xs),
                                )
                            }
                            forumItems(
                                forums = pinnedForums,
                                isTopPinnedForum = true,
                                showAvatar = true,
                                listSingle = listSingle,
                                onClick = onForumClicked,
                                onUnfollow = onUnfollow,
                                onPinnedForumChanged = viewModel::onPinnedForumChanged,
                            )
                        }

                        item(key = R.string.forum_list_title, DefaultGridSpan, { ForumType.Header }) {
                            Header(
                                text = stringResource(id = R.string.forum_list_title),
                                modifier = Modifier.padding(horizontal = M3ESpacing.ScreenHorizontal, vertical = M3ESpacing.Sm),
                            )
                        }
                        if (!uiState.isLoading && forums.itemCount == 0) {
                            item(key = "empty_followed", DefaultGridSpan, { ForumType.Header }) {
                                EmptyFollowedHint(
                                    onExploreClicked = onExploreClicked,
                                    modifier = Modifier.padding(horizontal = M3ESpacing.ScreenHorizontal),
                                )
                            }
                        }
                        forumItems(
                            forums = forums,
                            isTopPinnedForum = false,
                            showAvatar = true,
                            listSingle = listSingle,
                            onClick = onForumClicked,
                            onUnfollow = onUnfollow,
                            onPinnedForumChanged = viewModel::onPinnedForumChanged,
                        )
                    }
                }
            }

        }

        ReportDrawnWhen { !uiState.isLoading }
    }
}

@Composable
private fun GuestLoginBanner(
    onLoginClicked: () -> Unit,
    onExploreClicked: () -> Unit,
    modifier: Modifier = Modifier,
) {
    M3EGroupedCard(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.m3eCardContainer,
        contentPadding = PaddingValues(horizontal = M3ESpacing.Lg, vertical = M3ESpacing.Md),
    ) {
        Text(
            text = stringResource(R.string.tip_login_for_pin),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = M3ESpacing.Sm),
            horizontalArrangement = Arrangement.spacedBy(M3ESpacing.Sm),
        ) {
            PositiveButton(
                textRes = R.string.button_login,
                onClick = onLoginClicked,
            )
            ExploreButton(onClick = onExploreClicked)
        }
    }
}

@Composable
private fun EmptyFollowedHint(
    onExploreClicked: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = M3ESpacing.Md),
        horizontalAlignment = Alignment.Start,
        verticalArrangement = Arrangement.spacedBy(M3ESpacing.Sm),
    ) {
        Text(
            text = stringResource(R.string.title_empty),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        ExploreButton(onClick = onExploreClicked)
    }
}

@NonRestartableComposable
@Composable
private fun ExploreButton(modifier: Modifier = Modifier, onClick: () -> Unit) {
    PositiveButton(
        textRes = R.string.button_go_to_explore,
        modifier = modifier,
        colors = ButtonDefaults.filledTonalButtonColors(),
        onClick = onClick,
    )
}

@Composable
private fun HomePageSkeletonScreen(
    modifier: Modifier = Modifier,
    listSingle: Boolean,
    gridCells: GridCells,
) {
    MyLazyVerticalGrid(
        columns = gridCells,
        modifier = modifier.padding(horizontal = M3ESpacing.Sm),
        userScrollEnabled = false,
    ) {
        items(24, key = { it }) {
            ForumItemPlaceholder(listSingle)
        }
    }
}

@Composable
private fun GuestScreen(
    modifier: Modifier = Modifier,
    onExploreClicked: () -> Unit,
    onLoginClicked: () -> Unit,
) {
    TipScreen(
        title = {
            Text(text = stringResource(id = R.string.title_not_logged_in))
        },
        modifier = modifier,
        image = {
            if (isWindowHeightCompact()) return@TipScreen
            val composition by rememberLottieComposition(LottieCompositionSpec.RawRes(R.raw.lottie_astronaut))
            LottieAnimation(
                composition = composition,
                iterations = LottieConstants.IterateForever,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(2f),
            )
        },
        message = {
            Text(text = stringResource(R.string.home_empty_login), textAlign = TextAlign.Center)
        },
        actions = {
            Column(Modifier.widthIn(max = 400.dp)) {
                PositiveButton(R.string.button_login, Modifier.fillMaxWidth(), onClick = onLoginClicked)

                ExploreButton(modifier = Modifier.fillMaxWidth(), onClick = onExploreClicked)
            }
        },
    )
}

@Composable
private fun EmptyScreen(modifier: Modifier = Modifier, onExploreClicked: () -> Unit) {
    TipScreen(
        title = {
            Text(text = stringResource(id = R.string.title_empty))
        },
        modifier = modifier,
        image = {
            if (isWindowHeightCompact()) return@TipScreen
            val composition by rememberLottieComposition(LottieCompositionSpec.RawRes(R.raw.lottie_astronaut))
            LottieAnimation(
                composition = composition,
                iterations = LottieConstants.IterateForever,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(2f),
            )
        },
        actions = {
            ExploreButton(Modifier.widthIn(max = 400.dp).fillMaxWidth(), onClick = onExploreClicked)
        },
    )
}

@Preview("HomePageSkeletonScreen")
@Composable
private fun HomePageSkeletonScreenPreview() = TiebaLiteTheme {
    Surface {
        HomePageSkeletonScreen(listSingle = true, gridCells = GridCells.Fixed(1))
    }
}

@Preview("ForumItemContent")
@Composable
private fun ForumItemContentPreview() = TiebaLiteTheme {
    val forums = (0..15).map { i ->
        LikedForum(id = i.toLong(), name = "Forum $i", level = "Lv.${Random.nextInt(1, 99)}")
    }
    Surface {
        Column(verticalArrangement = Arrangement.spacedBy(M3ESpacing.GroupItemGap)) {
            forums.forEachIndexed { index, forum ->
                ForumItemContent(
                    forum = forum,
                    showAvatar = false,
                    position = M3EGroupPosition.of(index, forums.size),
                )
            }
        }
    }
}
