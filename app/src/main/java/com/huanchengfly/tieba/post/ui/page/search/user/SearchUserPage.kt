package com.huanchengfly.tieba.post.ui.page.search.user

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.arch.collectCommonUiEventWithLifecycle
import com.huanchengfly.tieba.post.core.designsystem.theme.M3EGroupPosition
import com.huanchengfly.tieba.post.core.designsystem.theme.M3ESpacing
import com.huanchengfly.tieba.post.core.designsystem.theme.m3eGroupedItemContainer
import com.huanchengfly.tieba.post.core.designsystem.theme.m3eGroupedShape
import com.huanchengfly.tieba.post.core.ui.component.M3EPillTag
import com.huanchengfly.tieba.post.ui.models.search.SearchUser
import com.huanchengfly.tieba.post.ui.page.Destination
import com.huanchengfly.tieba.post.ui.page.Destination.UserProfile
import com.huanchengfly.tieba.post.ui.page.user.sharedUserAvatar
import com.huanchengfly.tieba.post.ui.page.user.sharedUserNickname
import com.huanchengfly.tieba.post.ui.page.user.sharedUsername
import com.huanchengfly.tieba.post.ui.widgets.compose.Avatar
import com.huanchengfly.tieba.post.ui.widgets.compose.MyLazyColumn
import com.huanchengfly.tieba.post.ui.widgets.compose.PullToRefreshBox
import com.huanchengfly.tieba.post.ui.widgets.compose.Sizes
import com.huanchengfly.tieba.post.ui.widgets.compose.states.StateScreen

@Composable
fun SearchUserPage(
    modifier: Modifier = Modifier,
    keyword: String,
    contentPadding: PaddingValues,
    listState: LazyListState = rememberLazyListState(),
    viewModel: SearchUserViewModel = hiltViewModel(),
    onNavigateUser: (Destination.UserProfile) -> Unit = {},
) {

    LaunchedEffect(keyword) {
        viewModel.onKeywordChanged(keyword)
    }

    viewModel.uiEvent.collectCommonUiEventWithLifecycle()

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    StateScreen(
        isEmpty = uiState.isEmpty,
        isLoading = uiState.isRefreshing,
        error = uiState.error,
        onReload = viewModel::onRefresh,
        screenPadding = contentPadding,
    ) {
        PullToRefreshBox(
            isRefreshing = uiState.isRefreshing,
            onRefresh = viewModel::onRefresh,
            modifier = Modifier.fillMaxSize(),
            contentPadding = contentPadding,
        ) {
            val heroCoordinator = com.huanchengfly.tieba.post.core.ui.animation.LocalHeroTransitionCoordinator.current
            val onUserClickedListener: (SearchUser, String) -> Unit = { user, transitionKey ->
                heroCoordinator?.activateUser(transitionKey)
                onNavigateUser(user.run { UserProfile(id, avatar, nickname, username, transitionKey) })
            }

            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            val exactMatchUser = uiState.exactMatch
            val fuzzyMatchUsers = uiState.fuzzyMatch

            MyLazyColumn(
                modifier = modifier.fillMaxSize(),
                state = listState,
                contentPadding = PaddingValues(
                    start = contentPadding.calculateLeftPadding(LayoutDirection.Ltr) + M3ESpacing.ScreenHorizontal,
                    end = contentPadding.calculateRightPadding(LayoutDirection.Ltr) + M3ESpacing.ScreenHorizontal,
                    top = contentPadding.calculateTopPadding() + M3ESpacing.Sm,
                    bottom = contentPadding.calculateBottomPadding() + M3ESpacing.Xxl,
                ),
            ) {
                val headerContentType = Integer.MAX_VALUE

                if (exactMatchUser != null) {
                    item(key = "ExactMatchHeader", contentType = headerContentType) {
                        M3EPillTag(
                            text = stringResource(id = R.string.title_exact_match),
                            leadingIcon = Icons.Rounded.Person,
                            modifier = Modifier.padding(horizontal = M3ESpacing.Xs, vertical = M3ESpacing.Sm),
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                        )
                    }

                    item(key = exactMatchUser.id) {
                        val shape = m3eGroupedShape(M3EGroupPosition.Single)
                        val transitionKey = com.huanchengfly.tieba.post.core.ui.animation.HeroTransitionKeys.searchUser(exactMatchUser.id, -1)
                        SearchUserItem(
                            user = exactMatchUser,
                            transitionKey = transitionKey,
                            onClick = { onUserClickedListener(it, transitionKey) },
                            modifier = Modifier
                                .animateItem()
                                .clip(shape)
                                .background(
                                    color = MaterialTheme.colorScheme.m3eGroupedItemContainer,
                                    shape = shape,
                                ),
                        )
                    }
                }

                if (fuzzyMatchUsers.isNotEmpty()) {
                    item(key = "FuzzyMatchHeader", contentType = headerContentType) {
                        M3EPillTag(
                            text = stringResource(id = R.string.title_fuzzy_match_user),
                            modifier = Modifier.padding(horizontal = M3ESpacing.Xs, vertical = M3ESpacing.Sm),
                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        )
                    }
                    itemsIndexed(fuzzyMatchUsers, key = { _, it -> it.id }) { index, user ->
                        val shape = m3eGroupedShape(M3EGroupPosition.of(index, fuzzyMatchUsers.size))
                        val transitionKey = com.huanchengfly.tieba.post.core.ui.animation.HeroTransitionKeys.searchUser(user.id, index)
                        SearchUserItem(
                            user = user,
                            transitionKey = transitionKey,
                            onClick = { onUserClickedListener(it, transitionKey) },
                            modifier = Modifier
                                .animateItem()
                                .padding(bottom = if (index < fuzzyMatchUsers.lastIndex) M3ESpacing.GroupItemGap else 0.dp)
                                .clip(shape)
                                .background(
                                    color = MaterialTheme.colorScheme.m3eGroupedItemContainer,
                                    shape = shape,
                                ),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SearchUserItem(
    user: SearchUser,
    transitionKey: String,
    onClick: (SearchUser) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable { onClick(user) }
            .semantics(mergeDescendants = true) {
                role = Role.DropdownList
                contentDescription = user.nickname
            }
            .padding(M3ESpacing.CardPadding),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(M3ESpacing.Lg),
    ) {
        val extraKey = transitionKey
        Avatar(
            modifier = Modifier.sharedUserAvatar(transitionKey),
            data = user.avatar,
            size = Sizes.Medium
        )

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(M3ESpacing.Xs)
        ) {
            Row(
                verticalAlignment = Alignment.Bottom
            ) {
                Text(
                    text = user.nickname,
                    modifier = Modifier.sharedUserNickname(user.nickname, extraKey = extraKey),
                    maxLines = 1,
                    style = MaterialTheme.typography.titleMedium
                )

                if (!user.username.isNullOrEmpty()) {
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = remember { "(${user.username})" },
                        modifier = Modifier.sharedUsername(user.username, extraKey = extraKey),
                        maxLines = 1,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            if (!user.intro.isNullOrEmpty()) {
                Text(
                    text = user.intro,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }
    }
}
