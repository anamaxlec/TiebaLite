package com.huanchengfly.tieba.post.ui.page.threadstore

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.arch.CommonUiEvent
import com.huanchengfly.tieba.post.arch.collectUiEventWithLifecycle
import com.huanchengfly.tieba.post.core.designsystem.icon.TbIcons
import com.huanchengfly.tieba.post.core.designsystem.theme.M3ERadius
import com.huanchengfly.tieba.post.core.designsystem.theme.M3ESpacing
import com.huanchengfly.tieba.post.core.designsystem.theme.m3eCardContainer
import com.huanchengfly.tieba.post.core.designsystem.theme.m3eGroupedItemContainer
import com.huanchengfly.tieba.post.core.designsystem.theme.m3ePageCanvas
import com.huanchengfly.tieba.post.core.navigation.Navigator
import com.huanchengfly.tieba.post.core.ui.component.M3ELargeTopAppBar
import com.huanchengfly.tieba.post.core.ui.component.M3EPillTag
import com.huanchengfly.tieba.post.core.ui.context.LocalHabitSettings
import com.huanchengfly.tieba.post.core.ui.theme.m3eFeedCardShape
import com.huanchengfly.tieba.post.core.ui.theme.m3eFeedCardVerticalGap
import com.huanchengfly.tieba.post.core.ui.theme.m3eFeedOuterHorizontalPadding
import com.huanchengfly.tieba.post.ui.models.Author
import com.huanchengfly.tieba.post.ui.models.ThreadStore
import com.huanchengfly.tieba.post.ui.page.Destination.Thread
import com.huanchengfly.tieba.post.ui.page.Destination.UserProfile
import com.huanchengfly.tieba.post.ui.page.thread.ThreadFrom
import com.huanchengfly.tieba.post.ui.page.thread.ThreadSortType
import com.huanchengfly.tieba.post.ui.widgets.compose.LoadMoreIndicator
import com.huanchengfly.tieba.post.ui.widgets.compose.LocalSnackbarHostState
import com.huanchengfly.tieba.post.ui.widgets.compose.LongClickMenu
import com.huanchengfly.tieba.post.ui.widgets.compose.MyScaffold
import com.huanchengfly.tieba.post.ui.widgets.compose.PullToRefreshBox
import com.huanchengfly.tieba.post.ui.widgets.compose.SharedTransitionUserHeader
import com.huanchengfly.tieba.post.ui.widgets.compose.SwipeUpLazyLoadColumn
import com.huanchengfly.tieba.post.ui.widgets.compose.states.StateScreen

@Composable
fun ThreadStorePage(
    navigator: Navigator,
    viewModel: ThreadStoreViewModel = hiltViewModel()
) {
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    MyScaffold(
        topBar = {
            M3ELargeTopAppBar(
                title = stringResource(id = R.string.title_my_collect),
                onBack = navigator::navigateUp,
                scrollBehavior = scrollBehavior,
            )
        },
        backgroundColor = MaterialTheme.colorScheme.m3ePageCanvas,
    ) { contentPadding ->
        val context = LocalContext.current
        val snackbarHostState = LocalSnackbarHostState.current

        val uiState by viewModel.uiState.collectAsStateWithLifecycle()

        viewModel.uiEvent.collectUiEventWithLifecycle { event ->
            val message = when (event) {
                is ThreadStoreUiEvent -> event.toMessage(context)

                is CommonUiEvent.Toast -> event.message.toString()

                else -> Unit
            }
            if (message is String) {
                snackbarHostState.currentSnackbarData?.dismiss()
                snackbarHostState.showSnackbar(message)
            }
        }

        StateScreen(
            isEmpty = uiState.isEmpty,
            isLoading = uiState.isRefreshing,
            error = uiState.error,
            onReload = viewModel::onRefresh,
            screenPadding = contentPadding,
        ) {
            val habit = LocalHabitSettings.current

            // Initialize click listeners now
            val onUserClicked: (Author, String) -> Unit = { author, extraKey ->
                val route = author.run { UserProfile(id, avatarUrl, name, transitionKey = extraKey) }
                navigator.navigate(route)
            }

            val onThreadClicked: (ThreadStore) -> Unit = { thread ->
                navigator.navigate(
                    key = Thread(
                        threadId = thread.id,
                        postId = thread.markPid,
                        seeLz = habit.favoriteSeeLz,
                        sortType = if (habit.favoriteDesc) ThreadSortType.BY_DESC else ThreadSortType.DEFAULT,
                        from = ThreadFrom.Store(maxPid = thread.maxPid, maxFloor = thread.postNo)
                    )
                )
            }

            val outerH = m3eFeedOuterHorizontalPadding
            val listContentPadding = PaddingValues(
                start = contentPadding.calculateLeftPadding(androidx.compose.ui.unit.LayoutDirection.Ltr) + outerH,
                end = contentPadding.calculateRightPadding(androidx.compose.ui.unit.LayoutDirection.Ltr) + outerH,
                top = M3ESpacing.Sm,
                bottom = contentPadding.calculateBottomPadding() + M3ESpacing.Xxl,
            )

            PullToRefreshBox(
                isRefreshing = uiState.isRefreshing,
                onRefresh = viewModel::onRefresh,
                modifier = Modifier.fillMaxSize(),
                contentPadding = listContentPadding,
            ) {
                val data = uiState.data
                SwipeUpLazyLoadColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .nestedScroll(scrollBehavior.nestedScrollConnection),
                    contentPadding = listContentPadding,
                    verticalArrangement = Arrangement.spacedBy(m3eFeedCardVerticalGap),
                    isLoading = uiState.isLoadingMore,
                    onLoad = viewModel::onLoadMore,
                    onLazyLoad = viewModel::onLoadMore.takeIf { uiState.hasMore },
                    bottomIndicator = {
                        LoadMoreIndicator(noMore = !uiState.hasMore, onThreshold = it)
                    }
                ) {
                    itemsIndexed(items = data, key = { _, it -> it.id }) { index, info ->
                        StoreItem(
                            position = com.huanchengfly.tieba.post.core.designsystem.theme.M3EGroupPosition.of(index, data.size),
                            modifier = Modifier.animateItem(),
                            info = info,
                            onUserClick = onUserClicked,
                            onClick = onThreadClicked,
                            onDelete = viewModel::onDelete
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StoreItem(
    info: ThreadStore,
    onUserClick: (Author, transitionKey: String) -> Unit,
    onDelete: (ThreadStore) -> Unit,
    onClick: (ThreadStore) -> Unit,
    modifier: Modifier = Modifier,
    position: com.huanchengfly.tieba.post.core.designsystem.theme.M3EGroupPosition = com.huanchengfly.tieba.post.core.designsystem.theme.M3EGroupPosition.Single,
) {
    val hasUpdate = info.count != 0 && info.postNo != 0

    LongClickMenu(
        menuContent = {
            TextMenuItem(text = R.string.title_collect_on, onClick = { onDelete(info) })
        },
        onClick = { onClick(info) }
    ) {
        val colorScheme = MaterialTheme.colorScheme
        Surface(
            modifier = modifier.fillMaxWidth(),
            shape = m3eFeedCardShape(position),
            color = colorScheme.m3eCardContainer,
            contentColor = colorScheme.onSurface,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                SharedTransitionUserHeader(
                    user = info.author,
                    extraKey = info.id,
                    desc = if (hasUpdate) {
                        stringResource(id = R.string.tip_thread_store_update, info.postNo)
                    } else {
                        null
                    },
                    onClick = { onUserClick(info.author, info.id.toString()) },
                    content = {
                        M3EPillTag(
                            text = stringResource(id = R.string.title_forum_name, info.forumName),
                            containerColor = colorScheme.secondaryContainer,
                        )
                    },
                )

                Text(
                    text = info.title,
                    color = if (info.isDeleted) colorScheme.outline else colorScheme.onSurface,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Medium,
                    overflow = TextOverflow.Ellipsis,
                    maxLines = 3,
                    textDecoration = if (info.isDeleted) TextDecoration.LineThrough else null
                )

                if (info.isDeleted) {
                    M3EPillTag(
                        text = stringResource(id = R.string.tip_thread_store_deleted),
                        containerColor = colorScheme.errorContainer,
                    )
                }
            }
        }
    }
}
