package com.huanchengfly.tieba.post.ui.page.user.likeforum

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.huanchengfly.tieba.post.arch.LoadStatus
import com.huanchengfly.tieba.post.core.designsystem.theme.M3EGroupPosition
import com.huanchengfly.tieba.post.core.designsystem.theme.M3ESpacing
import com.huanchengfly.tieba.post.core.designsystem.theme.m3eGroupedItemContainer
import com.huanchengfly.tieba.post.core.designsystem.theme.m3eGroupedShape
import com.huanchengfly.tieba.post.core.network.exception.TiebaNotLoggedInException
import com.huanchengfly.tieba.post.ui.models.user.UserLikeForum
import com.huanchengfly.tieba.post.ui.page.Destination
import com.huanchengfly.tieba.post.ui.page.user.likeforum.UserLikeForumViewModel.Companion.UserLikeForumVmFactory
import com.huanchengfly.tieba.post.ui.widgets.compose.Avatar
import com.huanchengfly.tieba.post.ui.widgets.compose.Container
import com.huanchengfly.tieba.post.ui.widgets.compose.ErrorScreen
import com.huanchengfly.tieba.post.ui.widgets.compose.Sizes
import com.huanchengfly.tieba.post.ui.widgets.compose.SwipeUpLazyLoadColumn
import com.huanchengfly.tieba.post.ui.widgets.compose.defaultBottomIndicator
import com.huanchengfly.tieba.post.ui.widgets.compose.states.StateScreen

@Composable
fun UserLikeForumPage(
    uid: Long,
    fluid: Boolean = false,
    lazyListState: LazyListState = rememberLazyListState(),
    onNavigate: (navKey: Destination) -> Unit = {},
    viewModel: UserLikeForumViewModel = hiltViewModel<UserLikeForumViewModel, UserLikeForumVmFactory>(
        key = uid.toString(),
        creationCallback = { it.create(uid) }
    ),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val isRefreshing = state.refresh == LoadStatus.Loading
    val error = (state.refresh as? LoadStatus.Error)?.error

    StateScreen(
        isEmpty = state.items.isEmpty(),
        isLoading = isRefreshing,
        isError = error != null,
        onReload = viewModel::refresh,
        errorScreen = {
            error?.let { ErrorScreen(it, showReload = it !is TiebaNotLoggedInException) }
        },
        screenPadding = PaddingValues.Zero,
    ) {
        Container(fluid = fluid) {
            val items = state.items
            val isLoadingMore = state.append == LoadStatus.Loading
            val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
            SwipeUpLazyLoadColumn(
                modifier = Modifier.fillMaxSize(),
                state = lazyListState,
                contentPadding = PaddingValues(
                    start = M3ESpacing.ScreenHorizontal,
                    end = M3ESpacing.ScreenHorizontal,
                    top = M3ESpacing.Sm,
                    bottom = M3ESpacing.Xxl + navBarBottom,
                ),
                isLoading = isLoadingMore,
                onLazyLoad = viewModel::loadMore.takeIf { state.hasMore && !isLoadingMore },
                bottomIndicator = defaultBottomIndicator,
            ) {
                itemsIndexed(items = items, key = { _, it -> it.id }) { index, forum ->
                    UserLikeForumItem(
                        modifier = Modifier
                            .animateItem()
                            .fillMaxWidth()
                            .padding(bottom = if (index < items.lastIndex) M3ESpacing.GroupItemGap else 0.dp),
                        position = M3EGroupPosition.of(index = index, count = items.size),
                        item = forum,
                    ) {
                        onNavigate(Destination.Forum(forumName = forum.name))
                    }
                }
            }
        }
    }
}

@Composable
private fun UserLikeForumItem(
    modifier: Modifier = Modifier,
    position: M3EGroupPosition = M3EGroupPosition.Single,
    item: UserLikeForum,
    onClick: () -> Unit
) {
    Surface(
        modifier = modifier,
        shape = m3eGroupedShape(position),
        color = MaterialTheme.colorScheme.m3eGroupedItemContainer,
        contentColor = MaterialTheme.colorScheme.onSurface,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick)
                .padding(horizontal = M3ESpacing.CardPadding, vertical = M3ESpacing.Md),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(M3ESpacing.Md)
        ) {
            Avatar(
                data = item.avatar,
                size = Sizes.Medium,
                contentDescription = item.name
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(text = item.name, style = MaterialTheme.typography.titleMedium, maxLines = 1)
                if (item.slogan != null) {
                    Text(
                        text = item.slogan,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                    )
                }
            }
        }
    }
}