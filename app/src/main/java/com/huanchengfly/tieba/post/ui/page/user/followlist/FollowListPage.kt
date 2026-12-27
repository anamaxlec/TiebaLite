package com.huanchengfly.tieba.post.ui.page.user.followlist

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.plus
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.TipsAndUpdates
import androidx.compose.material.icons.rounded.VerticalAlignTop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FloatingToolbarDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.NonRestartableComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ComposeUiFlags
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.fastForEach
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.arch.CommonUiEvent
import com.huanchengfly.tieba.post.arch.collectUiEventWithLifecycle
import com.huanchengfly.tieba.post.core.designsystem.icon.TbIcons
import com.huanchengfly.tieba.post.core.designsystem.theme.M3EGroupPosition
import com.huanchengfly.tieba.post.core.designsystem.theme.M3ERadius
import com.huanchengfly.tieba.post.core.designsystem.theme.M3ESpacing
import com.huanchengfly.tieba.post.core.designsystem.theme.TiebaLiteTheme
import com.huanchengfly.tieba.post.core.designsystem.theme.m3eCardContainer
import com.huanchengfly.tieba.post.core.designsystem.theme.m3eGroupedItemContainer
import com.huanchengfly.tieba.post.core.designsystem.theme.m3eGroupedShape
import com.huanchengfly.tieba.post.core.designsystem.theme.m3ePageCanvas
import com.huanchengfly.tieba.post.core.designsystem.component.M3EFloatingPillContainer
import com.huanchengfly.tieba.post.core.ui.component.M3EMediumTopAppBar
import com.huanchengfly.tieba.post.core.ui.component.M3EPillTag
import com.huanchengfly.tieba.post.core.ui.component.m3eTopAppBarColors
import com.huanchengfly.tieba.post.core.ui.modifier.onNotNull
import com.huanchengfly.tieba.post.core.ui.util.m3eSmoothScrollToTop
import com.huanchengfly.tieba.post.ui.models.user.ConcernType
import com.huanchengfly.tieba.post.ui.models.user.FollowUser
import com.huanchengfly.tieba.post.ui.page.user.followlist.FollowListViewModel.Companion.FollowListFilter
import com.huanchengfly.tieba.post.ui.page.user.followlist.FollowListViewModel.Companion.FollowListVmFactory
import com.huanchengfly.tieba.post.ui.widgets.compose.Avatar
import com.huanchengfly.tieba.post.ui.widgets.compose.ClickMenu
import com.huanchengfly.tieba.post.ui.widgets.compose.ConfirmDialog
import com.huanchengfly.tieba.post.ui.widgets.compose.DialogState
import com.huanchengfly.tieba.post.ui.widgets.compose.MoreMenuItem
import com.huanchengfly.tieba.post.ui.widgets.compose.MyScaffold
import com.huanchengfly.tieba.post.ui.widgets.compose.Sizes
import com.huanchengfly.tieba.post.ui.widgets.compose.SwipeUpLazyLoadColumn
import com.huanchengfly.tieba.post.ui.widgets.compose.rememberDialogState
import com.huanchengfly.tieba.post.ui.widgets.compose.rememberSnackbarHostState
import com.huanchengfly.tieba.post.ui.widgets.compose.states.StateScreen
import com.huanchengfly.tieba.post.ui.widgets.compose.stickyHeaderBackground
import com.huanchengfly.tieba.post.utils.LocalAccount
import kotlinx.coroutines.launch
import kotlin.random.Random

private val FollowListFilter.contentDescription: Int
    get() = when (this) {
        FollowListFilter.All -> R.string.title_concern
        FollowListFilter.Mutual -> R.string.filter_follow_mutual
    }

private const val TipsContentType = Int.MIN_VALUE
private const val HeaderContentType = ""
// FollowUserContentType is Null by default

@Composable
fun FollowListPage(
    uid: Long = 0,
    onBack: () -> Unit,
    onUserClicked: (uid: Long) -> Unit,
    viewModel: FollowListViewModel = hiltViewModel<FollowListViewModel, FollowListVmFactory> { factory ->
        factory.create(uid)
    },
) {
    val showActions = (uid == 0L || uid == LocalAccount.current?.uid)
    val lazyListState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()
    val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()
    val snackbarHostState = rememberSnackbarHostState()

    viewModel.uiEvent.collectUiEventWithLifecycle {
        val uiMessage = when (it) {
            is FollowListUiEvent.FollowFailed -> getString(R.string.toast_like_failed, it.message)

            is FollowListUiEvent.UnfollowFailed -> getString(R.string.toast_unlike_failed, it.message)

            is CommonUiEvent.Toast -> it.message

            else -> Unit
        }
        if (uiMessage is String) {
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(uiMessage)
        }
    }

    var markedUnfollowUser: FollowUser? by remember { mutableStateOf(null) }
    ConfirmUnfollowDialog(
        user = markedUnfollowUser,
        onConfirm = viewModel::onUnfollowClicked,
        onDismiss = { markedUnfollowUser = null }
    )

    MyScaffold(
        topBar = {
            M3EMediumTopAppBar(
                title = stringResource(id = R.string.title_follow_list),
                onBack = onBack,
                actions = {
                    ClickMenu(
                        menuContent = {
                            TextIconMenuItem(
                                text = stringResource(R.string.btn_refresh),
                                icon = Icons.Rounded.Refresh
                            ) {
                                coroutineScope.launch {
                                    lazyListState.m3eSmoothScrollToTop()
                                    scrollBehavior.state.contentOffset = 0f
                                }
                                viewModel.onRefresh()
                            }

                            TextIconMenuItem(
                                text = stringResource(R.string.btn_back_to_top),
                                icon = Icons.Rounded.VerticalAlignTop,
                                onClick = {
                                    coroutineScope.launch {
                                        lazyListState.m3eSmoothScrollToTop()
                                        scrollBehavior.state.contentOffset = 0f
                                    }
                                }
                            )
                        },
                        triggerShape = CircleShape,
                        content = MoreMenuItem,
                    )
                },
                scrollBehavior = scrollBehavior,
            )
        },
        snackbarHostState = snackbarHostState,
        backgroundColor = MaterialTheme.colorScheme.m3ePageCanvas,
    ) { contentPaddings ->
        val uiState by viewModel.uiState.collectAsStateWithLifecycle()
        val filter = uiState.filter
        val filteredUsers by viewModel.filteredUsers.collectAsStateWithLifecycle()

        StateScreen(
            isEmpty = uiState.users.isEmpty(),
            isLoading = uiState.isRefreshing,
            error = uiState.error,
            onReload = viewModel::onRefresh,
            screenPadding = contentPaddings,
        ) {
            FollowList(
                data = filteredUsers,
                tipsText = uiState.tipsText,
                totalFollowNum = uiState.totalFollowNum,
                modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
                contentPadding = if (showActions) {
                    contentPaddings + PaddingValues(bottom = 72.dp) // Bottom padding for FollowListFilter
                } else {
                    contentPaddings + PaddingValues(bottom = 16.dp)
                },
                state = lazyListState,
                scrollBehavior = scrollBehavior,
                isLoading = {
                    uiState.isLoadingMore
                },
                onLazyLoad = viewModel::onLoadMore.takeIf { uiState.hasMore },
                onClick = {
                    onUserClicked(it.uid)
                },
                onFollowActionClicked = { user: FollowUser ->
                    when (user.concernType) {
                        ConcernType.FOLLOWING,
                        ConcernType.MUTUAL -> markedUnfollowUser = user // Show confirm Dialog
                        ConcernType.NONE,
                        ConcernType.FANS -> viewModel.onFollowClicked(user)
                        else -> Unit
                    }
                }.takeIf { showActions }
            )

            if (showActions) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
                    FollowListFilter(
                        modifier = Modifier.padding(contentPaddings),
                        filter = filter,
                        onFilterChange = viewModel::onFilterChanged,
                    )
                }
            }
        }
    }
}

@Composable
fun FollowListFilter(
    filter: FollowListFilter,
    onFilterChange: (FollowListFilter) -> Unit,
    modifier: Modifier = Modifier,
) {
    val filters = remember {
        listOf(
            FollowListFilter.All to TbIcons.PersonHeart,
            FollowListFilter.Mutual to TbIcons.PartnerHeart,
        )
    }

    M3EFloatingPillContainer(
        modifier = modifier.padding(bottom = FloatingToolbarDefaults.ScreenOffset / 2),
    ) {
        filters.fastForEach { (item, icon) ->
            val selected = filter === item
            M3EPillTag(
                text = stringResource(id = item.contentDescription),
                leadingIcon = icon,
                onClick = {
                    if (filter != item) onFilterChange(item)
                },
                containerColor = if (selected) {
                    MaterialTheme.colorScheme.secondaryContainer
                } else {
                    MaterialTheme.colorScheme.surfaceContainerHigh
                },
                contentColor = if (selected) {
                    MaterialTheme.colorScheme.onSecondaryContainer
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
            )
        }
    }
}

@NonRestartableComposable
@Composable
fun FollowListTipsItem(modifier: Modifier = Modifier, tips: String) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = M3ESpacing.ScreenHorizontal, vertical = M3ESpacing.Sm),
        shape = RoundedCornerShape(M3ERadius.Card),
        color = MaterialTheme.colorScheme.m3eCardContainer,
        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = M3ESpacing.CardPadding, vertical = M3ESpacing.Md),
            horizontalArrangement = Arrangement.spacedBy(M3ESpacing.Md),
            verticalAlignment = Alignment.Top,
        ) {
            Icon(
                imageVector = Icons.Rounded.TipsAndUpdates,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(22.dp),
            )
            Text(
                text = tips,
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.bodyMedium
            )
        }
    }
}

@Composable
private fun FollowList(
    data: List<FollowUser>,
    tipsText: String?,
    totalFollowNum: Int,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues.Zero,
    state: LazyListState = rememberLazyListState(),
    scrollBehavior: TopAppBarScrollBehavior? = null,
    isLoading: () -> Boolean = { false },
    onLazyLoad: (() -> Unit)? = null,
    onClick: (FollowUser) -> Unit = {},
    onFollowActionClicked: ((FollowUser) -> Unit)? = null,
) {
    SwipeUpLazyLoadColumn(
        modifier = Modifier.fillMaxSize() then modifier,
        state = state,
        contentPadding = contentPadding,
        isLoading = isLoading(),
        onLazyLoad = onLazyLoad,
        bottomIndicator = {},
    ) {
        tipsText?.let {
            item(key = TipsContentType, contentType = TipsContentType) {
                FollowListTipsItem(tips = it)
            }
        }

        stickyHeader(key = HeaderContentType, contentType = HeaderContentType) {
            val colors = m3eTopAppBarColors()
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .onNotNull(scrollBehavior?.state) { stickyHeaderBackground(it, colors, state) }
                    .padding(horizontal = M3ESpacing.ScreenHorizontal, vertical = M3ESpacing.Sm),
            ) {
                Text(
                    text = stringResource(id = R.string.text_follow_list_count, totalFollowNum),
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold,
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }

        itemsIndexed(items = data, key = { _, it -> it.uid }) { index, user ->
            val position = M3EGroupPosition.of(index = index, count = data.size)
            val containerColor = MaterialTheme.colorScheme.m3eGroupedItemContainer
            Surface(
                modifier = Modifier
                    .animateItem()
                    .fillMaxWidth()
                    .padding(horizontal = M3ESpacing.ScreenHorizontal)
                    .padding(bottom = if (index < data.lastIndex) M3ESpacing.GroupItemGap else 0.dp),
                shape = m3eGroupedShape(position),
                color = containerColor,
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onClick(user) }
                        .padding(horizontal = M3ESpacing.CardPadding, vertical = M3ESpacing.Md),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(M3ESpacing.Md),
                ) {
                    Avatar(data = user.avatar, size = Sizes.Small)

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = user.displayName,
                            overflow = TextOverflow.Ellipsis,
                            maxLines = 2,
                            style = MaterialTheme.typography.titleMedium
                        )
                        user.intro?.let {
                            Text(
                                text = it,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                style = MaterialTheme.typography.bodyMedium,
                            )
                        }
                    }

                    onFollowActionClicked?.let {
                        UserFollowButton(
                            concernType = user.concernType,
                            onClick = { onFollowActionClicked(user) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun UserFollowButton(
    @ConcernType concernType: Int,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Button(
        onClick = onClick,
        modifier = modifier,
        enabled = concernType != ConcernType.UPDATING,
        shape = CircleShape,
        colors = if (concernType <= ConcernType.NONE) {
            ButtonDefaults.buttonColors()
        } else {
            ButtonDefaults.filledTonalButtonColors()
        },
        elevation = null,
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 8.dp),
    ) {
        if (concernType != ConcernType.UPDATING) {
            Text(
                text = when (concernType) {
                    ConcernType.FANS,
                    ConcernType.NONE -> stringResource(id = R.string.button_follow)
                    ConcernType.FOLLOWING -> stringResource(id = R.string.text_followed)
                    ConcernType.MUTUAL -> stringResource(id = R.string.filter_follow_mutual)
                    else -> throw IllegalStateException()
                },
                style = MaterialTheme.typography.labelMedium,
            )
        } else {
            CircularProgressIndicator(modifier = Modifier.size(Sizes.Tiny), strokeWidth = 2.dp)
        }
    }
}

@Composable
private fun ConfirmUnfollowDialog(
    dialogState: DialogState = rememberDialogState(),
    user: FollowUser?,
    onConfirm: (FollowUser) -> Unit,
    onDismiss: () -> Unit,
) {
    LaunchedEffect(user) {
        dialogState.show = user != null
    }

    if (!dialogState.show || user == null) return
    ConfirmDialog(
        dialogState = dialogState,
        onConfirm = {
            onConfirm(user)
        },
        onDismiss = onDismiss,
        title = {
            Text(text = stringResource(R.string.button_unfollow))
        },
        content = {
            Text(text = stringResource(R.string.title_dialog_unfollow_user, user.displayName))
        }
    )
}

@Preview("FollowListPreview")
@Composable
private fun FollowListPreview() = TiebaLiteTheme {
    ComposeUiFlags.isMediaQueryIntegrationEnabled = true
    val users = LongRange(0, 20).map { i ->
        FollowUser(
            uid = i,
            avatar = "",
            displayName = "Test User · $i",
            portrait = "",
            intro = "This is a test user $i".takeIf { Random.nextBoolean() },
            concernType = Random.nextInt(0, 3),
        )
    }

    Surface {
        FollowList(
            data = users,
            tipsText = "仅展示登录的用户和正常账号",
            totalFollowNum = users.size,
            onFollowActionClicked = {},
        )
    }
}
