package com.huanchengfly.tieba.post.ui.page.main.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.staggeredgrid.LazyStaggeredGridState
import androidx.compose.foundation.lazy.staggeredgrid.itemsIndexed
import androidx.compose.foundation.lazy.staggeredgrid.rememberLazyStaggeredGridState
import androidx.compose.foundation.layout.plus
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Login
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.core.designsystem.theme.M3ERadius
import com.huanchengfly.tieba.post.core.designsystem.theme.M3ESpacing
import com.huanchengfly.tieba.post.core.designsystem.theme.m3eCardContainer
import com.huanchengfly.tieba.post.core.designsystem.theme.m3ePageCanvas
import com.huanchengfly.tieba.post.core.ui.component.FeedLazyVerticalStaggeredGrid
import com.huanchengfly.tieba.post.core.ui.component.defaultGridCells
import com.huanchengfly.tieba.post.core.ui.component.isList
import com.huanchengfly.tieba.post.core.ui.theme.m3eFeedCardShape
import com.huanchengfly.tieba.post.core.ui.theme.m3eFeedCardVerticalGap
import com.huanchengfly.tieba.post.core.ui.theme.m3eFeedOuterHorizontalPadding
import com.huanchengfly.tieba.post.ui.page.main.explore.ThreadClickListeners
import com.huanchengfly.tieba.post.ui.page.main.explore.exploreFeedItemModifier
import com.huanchengfly.tieba.post.ui.page.main.explore.exploreFeedItemShape
import com.huanchengfly.tieba.post.ui.widgets.compose.FeedCard
import com.huanchengfly.tieba.post.ui.widgets.compose.PullToRefreshBox
import com.huanchengfly.tieba.post.ui.widgets.compose.ThreadContentType
import com.huanchengfly.tieba.post.ui.widgets.compose.states.DefaultEmptyScreen
import com.huanchengfly.tieba.post.ui.widgets.compose.states.StateScreen
import kotlinx.coroutines.flow.Flow

/**
 * Re:Source / Flare multi-pinned-forum aggregate feed page (`聚合` tab, index 0 on Home).
 */
@Composable
fun AggregateFeedPage(
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues,
    threadClickListeners: ThreadClickListeners,
    onGoToForums: () -> Unit,
    onSearchClicked: () -> Unit,
    onLoginClicked: () -> Unit,
    gridState: LazyStaggeredGridState = rememberLazyStaggeredGridState(),
    refreshRequests: Flow<Unit>? = null,
    isRefreshTarget: Boolean = true,
    viewModel: AggregateFeedViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(viewModel, refreshRequests, isRefreshTarget) {
        val requests = refreshRequests ?: return@LaunchedEffect
        if (!isRefreshTarget) return@LaunchedEffect
        requests.collect { viewModel.onReselectRefresh() }
    }
    val plan = uiState.sourcePlan
    val outerH = m3eFeedOuterHorizontalPadding
    val cardGap = m3eFeedCardVerticalGap
    // HomePage already positions the pager sheet below statusBars; match ConcernPage/HotPage top padding.
    val gridContentPadding = contentPadding

    if (plan is AggregateFeedMerger.SourcePlan.GuestEmpty) {
        AggregateGuestEmptyGuide(
            modifier = modifier,
            contentPadding = contentPadding,
            onSearchClicked = onSearchClicked,
            onLoginClicked = onLoginClicked,
        )
        return
    }

    StateScreen(
        modifier = modifier,
        isEmpty = uiState.data.isEmpty() && !uiState.isInitialLoading,
        isLoading = uiState.isInitialLoading,
        error = uiState.error.takeIf { uiState.data.isEmpty() },
        onReload = { viewModel.refresh(forceReload = true) },
        screenPadding = contentPadding,
        emptyScreen = {
            DefaultEmptyScreen()
        },
    ) {
        val gridColumns = defaultGridCells()
        val isCardLayout = !gridColumns.isList
        val showGuide = plan is AggregateFeedMerger.SourcePlan.FollowedFallback

        PullToRefreshBox(
            isRefreshing = uiState.isRefreshing,
            onRefresh = { viewModel.refresh(forceReload = true) },
            contentPadding = contentPadding,
        ) {
            FeedLazyVerticalStaggeredGrid(
                columns = gridColumns,
                state = gridState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = gridContentPadding + PaddingValues(horizontal = outerH, vertical = 2.dp),
                verticalItemSpacing = if (isCardLayout && outerH != 0.dp) 8.dp else cardGap,
                horizontalArrangement = Arrangement.spacedBy(if (isCardLayout) 8.dp else 0.dp),
                isLoading = { uiState.isLoadingMore },
                onLazyLoad = if (uiState.hasMore && !uiState.isLoadingMore && !uiState.isRefreshing) {
                    viewModel::loadMore
                } else {
                    null
                },
            ) {
                if (showGuide) {
                    item(key = "aggregate_source_guide", contentType = "guide") {
                        FollowedSourceGuideBar(
                            onClick = onGoToForums,
                            modifier = Modifier.padding(bottom = if (outerH != 0.dp) 4.dp else 2.dp),
                        )
                    }
                }

                itemsIndexed(
                    items = uiState.data,
                    key = { _, thread -> thread.id },
                    contentType = { _, _ -> ThreadContentType },
                ) { index, thread ->
                    FeedCard(
                        modifier = Modifier.exploreFeedItemModifier(
                            cardLayout = isCardLayout,
                            position = com.huanchengfly.tieba.post.core.designsystem.theme.M3EGroupPosition.of(
                                index,
                                uiState.data.size,
                            ),
                        ),
                        containerShape = exploreFeedItemShape(
                            cardLayout = isCardLayout,
                            position = com.huanchengfly.tieba.post.core.designsystem.theme.M3EGroupPosition.of(
                                index,
                                uiState.data.size,
                            ),
                        ),
                        thread = thread,
                        readState = uiState.readStates[thread.id],
                        onClick = threadClickListeners.onClicked,
                        onLike = {},
                        onClickReply = threadClickListeners.onReplyClicked,
                        onClickUser = threadClickListeners.onAuthorClicked,
                        onClickForum = threadClickListeners.onForumClicked,
                        onClickOriginThread = threadClickListeners.onOriginThreadClicked,
                    )
                }
            }
        }
    }
}

@Composable
private fun FollowedSourceGuideBar(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        shape = m3eFeedCardShape(com.huanchengfly.tieba.post.core.designsystem.theme.M3EGroupPosition.Single),
        color = MaterialTheme.colorScheme.secondaryContainer,
        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
        shadowElevation = 0.dp,
        tonalElevation = 0.dp,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = com.huanchengfly.tieba.post.core.designsystem.theme.M3EFeedTokens.CardContentHorizontal, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(M3ESpacing.Sm),
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
            ) {
                Box(modifier = Modifier.padding(7.dp), contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
            Text(
                text = androidx.compose.ui.res.stringResource(R.string.summary_aggregate_followed_guide),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.weight(1f),
            )
            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

@Composable
private fun AggregateGuestEmptyGuide(
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues,
    onSearchClicked: () -> Unit,
    onLoginClicked: () -> Unit,
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(contentPadding)
            .padding(horizontal = 20.dp, vertical = 20.dp),
        contentAlignment = Alignment.TopCenter,
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(M3ERadius.GroupOuter),
            color = MaterialTheme.colorScheme.m3eCardContainer,
            contentColor = MaterialTheme.colorScheme.onSurface,
            shadowElevation = 0.dp,
            tonalElevation = 0.dp,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(M3ESpacing.Md),
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                ) {
                    Box(modifier = Modifier.padding(16.dp), contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Forum,
                            contentDescription = null,
                            modifier = Modifier.size(28.dp),
                        )
                    }
                }

                Text(
                    text = androidx.compose.ui.res.stringResource(R.string.title_aggregate),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = androidx.compose.ui.res.stringResource(R.string.summary_aggregate_guest_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.widthIn(max = 280.dp),
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = M3ESpacing.Sm),
                    horizontalArrangement = Arrangement.spacedBy(M3ESpacing.Sm, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    FilledTonalButton(
                        onClick = onSearchClicked,
                        contentPadding = ButtonDefaults.ContentPadding,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = androidx.compose.ui.res.stringResource(R.string.action_aggregate_go_search),
                            modifier = Modifier.padding(start = 6.dp),
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }

                    Button(
                        onClick = onLoginClicked,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Login,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = androidx.compose.ui.res.stringResource(R.string.action_aggregate_go_login),
                            modifier = Modifier.padding(start = 6.dp),
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }
                }
            }
        }
    }
}
