package com.huanchengfly.tieba.post.ui.page.search.forum

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.arch.collectCommonUiEventWithLifecycle
import com.huanchengfly.tieba.post.core.designsystem.theme.M3EGroupPosition
import com.huanchengfly.tieba.post.core.designsystem.theme.M3ESpacing
import com.huanchengfly.tieba.post.core.designsystem.theme.m3eGroupedItemContainer
import com.huanchengfly.tieba.post.core.designsystem.theme.m3eGroupedShape
import com.huanchengfly.tieba.post.core.ui.animation.HeroTransitionKeys
import com.huanchengfly.tieba.post.core.ui.animation.LocalHeroTransitionCoordinator
import com.huanchengfly.tieba.post.core.ui.component.M3EPillTag
import com.huanchengfly.tieba.post.ui.sharedForumAvatar
import com.huanchengfly.tieba.post.ui.models.search.SearchForum
import com.huanchengfly.tieba.post.ui.page.Destination
import com.huanchengfly.tieba.post.ui.page.Destination.Forum
import com.huanchengfly.tieba.post.ui.widgets.compose.Avatar
import com.huanchengfly.tieba.post.ui.widgets.compose.MyLazyColumn
import com.huanchengfly.tieba.post.ui.widgets.compose.PullToRefreshBox
import com.huanchengfly.tieba.post.ui.widgets.compose.Sizes
import com.huanchengfly.tieba.post.ui.widgets.compose.states.StateScreen

@Composable
fun SearchForumPage(
    modifier: Modifier = Modifier,
    keyword: String,
    contentPadding: PaddingValues,
    listState: LazyListState = rememberLazyListState(),
    viewModel: SearchForumViewModel = hiltViewModel(),
    onNavigateForum: (Destination.Forum) -> Unit = {},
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
            contentPadding = contentPadding,
        ) {
            val headerContentType = Integer.MAX_VALUE

            val heroCoordinator = LocalHeroTransitionCoordinator.current
            val onForumClickedListener: (SearchForum, String) -> Unit = { forum, key ->
                heroCoordinator?.activateForum(key)
                onNavigateForum(Forum(forumName = forum.name, avatar = forum.avatar, transitionKey = key))
            }

            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            val exactMatchForum = uiState.exactMatch
            val fuzzyMatchForums = uiState.fuzzyMatch

            val topPadding = M3ESpacing.Sm
            val bottomPadding = M3ESpacing.Xxl

            MyLazyColumn(
                modifier = modifier.fillMaxSize(),
                state = listState,
                contentPadding = PaddingValues(
                    start = contentPadding.calculateLeftPadding(androidx.compose.ui.unit.LayoutDirection.Ltr) + M3ESpacing.ScreenHorizontal,
                    end = contentPadding.calculateRightPadding(androidx.compose.ui.unit.LayoutDirection.Ltr) + M3ESpacing.ScreenHorizontal,
                    top = contentPadding.calculateTopPadding() + topPadding,
                    bottom = contentPadding.calculateBottomPadding() + bottomPadding,
                ),
            ) {
                if (exactMatchForum != null) {
                    item(key = "ExactMatchHeader", contentType = headerContentType) {
                        M3EPillTag(
                            text = stringResource(id = R.string.title_exact_match),
                            leadingIcon = Icons.Rounded.Search,
                            modifier = Modifier.padding(horizontal = M3ESpacing.Xs, vertical = M3ESpacing.Sm),
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                        )
                    }
                    item(key = exactMatchForum.id) {
                        val shape = m3eGroupedShape(M3EGroupPosition.Single)
                        val key = HeroTransitionKeys.searchForum("exact", exactMatchForum.id, 0)
                        SearchForumItem(
                            forum = exactMatchForum,
                            transitionKey = key,
                            onClick = { onForumClickedListener(it, key) },
                            modifier = Modifier
                                .animateItem()
                                .clip(shape)
                                .background(color = MaterialTheme.colorScheme.m3eGroupedItemContainer, shape = shape),
                        )
                    }
                }

                if (fuzzyMatchForums.isNotEmpty()) {
                    item(key = "FuzzyMatchHeader", contentType = headerContentType) {
                        M3EPillTag(
                            text = stringResource(id = R.string.title_fuzzy_match),
                            modifier = Modifier.padding(horizontal = M3ESpacing.Xs, vertical = M3ESpacing.Sm),
                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        )
                    }
                    itemsIndexed(fuzzyMatchForums, key = { _, it -> it.id }) { index, forum ->
                        val shape = m3eGroupedShape(M3EGroupPosition.of(index, fuzzyMatchForums.size))
                        val key = HeroTransitionKeys.searchForum("fuzzy", forum.id, index)
                        SearchForumItem(
                            forum = forum,
                            transitionKey = key,
                            onClick = { onForumClickedListener(it, key) },
                            modifier = Modifier
                                .animateItem()
                                .padding(bottom = if (index < fuzzyMatchForums.lastIndex) M3ESpacing.GroupItemGap else 0.dp)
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
fun SearchForumItem(forum: SearchForum, transitionKey: String? = null, onClick: (SearchForum) -> Unit) {
    SearchForumItem(
        forum = forum,
        transitionKey = transitionKey,
        onClick = onClick,
        modifier = Modifier,
    )
}

@Composable
fun SearchForumItem(
    forum: SearchForum,
    transitionKey: String? = null,
    onClick: (SearchForum) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable { onClick(forum) }
            .padding(M3ESpacing.CardPadding),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(M3ESpacing.Lg),
    ) {
        Avatar(
            data = forum.avatar,
            size = Sizes.Medium,
            modifier = Modifier.sharedForumAvatar(transitionKey)
        )

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp, alignment = Alignment.CenterVertically)
        ) {
            Text(
                text = stringResource(id = R.string.title_forum, forum.name),
                maxLines = 1,
                style = MaterialTheme.typography.titleMedium,
            )

            if (!forum.slogan.isNullOrEmpty()) {
                Text(
                    text = forum.slogan,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    style = MaterialTheme.typography.bodyMedium
                )
            }

            if (!forum.postNum.isNullOrEmpty() && !forum.concernNum.isNullOrEmpty()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(M3ESpacing.Sm),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    M3EPillTag(
                        text = stringResource(R.string.title_search_concern_num, forum.concernNum),
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    )
                    M3EPillTag(
                        text = stringResource(R.string.title_search_post_num, forum.postNum),
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    )
                }
            }
        }
    }
}
