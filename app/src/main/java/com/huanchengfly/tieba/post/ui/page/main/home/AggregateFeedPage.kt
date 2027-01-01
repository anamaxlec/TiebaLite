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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.material3.SheetValue
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import androidx.compose.material.icons.rounded.Tune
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.core.designsystem.theme.M3ERadius
import com.huanchengfly.tieba.post.core.designsystem.component.M3EGroupedColumn
import com.huanchengfly.tieba.post.core.designsystem.component.M3ESegmentedSwitchItem
import com.huanchengfly.tieba.post.core.designsystem.theme.M3EGroupPosition
import com.huanchengfly.tieba.post.core.designsystem.theme.M3ESpacing
import com.huanchengfly.tieba.post.core.designsystem.theme.m3eCardContainer
import com.huanchengfly.tieba.post.core.designsystem.theme.m3ePageCanvas
import com.huanchengfly.tieba.post.core.ui.component.FeedLazyVerticalStaggeredGrid
import com.huanchengfly.tieba.post.core.ui.component.M3EModalBottomSheet
import com.huanchengfly.tieba.post.core.ui.component.M3EPillTag
import com.huanchengfly.tieba.post.core.ui.component.defaultGridCells
import com.huanchengfly.tieba.post.core.ui.component.isList
import com.huanchengfly.tieba.post.core.ui.theme.m3eFeedCardShape
import com.huanchengfly.tieba.post.core.ui.theme.m3eFeedCardVerticalGap
import com.huanchengfly.tieba.post.core.ui.theme.m3eFeedOuterHorizontalPadding
import com.huanchengfly.tieba.post.ui.page.main.explore.ThreadClickListeners
import com.huanchengfly.tieba.post.ui.page.main.explore.exploreFeedItemModifier
import com.huanchengfly.tieba.post.ui.page.main.explore.exploreFeedItemShape
import com.huanchengfly.tieba.post.ui.models.ThreadItem
import com.huanchengfly.tieba.post.ui.widgets.compose.ThreadQuickActionHost
import com.huanchengfly.tieba.post.ui.widgets.compose.ThreadQuickActionLogic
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
    var showCustomizeSheet by remember { mutableStateOf(false) }
    var renderedCustomizeSheet by remember { mutableStateOf(false) }
    var quickActionThread by remember { mutableStateOf<ThreadItem?>(null) }
    val customizeSheetState = rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
    )
    LaunchedEffect(showCustomizeSheet) {
        if (showCustomizeSheet) {
            renderedCustomizeSheet = true
            customizeSheetState.show()
        } else if (renderedCustomizeSheet) {
            customizeSheetState.hide()
            renderedCustomizeSheet = false
        }
    }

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

    val selectedForumFilter = uiState.selectedForumFilter
    val displayedData = remember(uiState.data, selectedForumFilter) {
        if (selectedForumFilter == null) uiState.data
        else uiState.data.filter { it.simpleForum.second == selectedForumFilter }
    }

    Column(modifier = modifier.fillMaxSize()) {
        if (uiState.allForums.isNotEmpty()) {
            AggregateFilterChipRow(
                forums = uiState.sourcePlan.forums,
                selectedForum = selectedForumFilter,
                onSelectForum = viewModel::onForumFilterSelected,
                onCustomizeClick = { showCustomizeSheet = true },
            )
        }
        StateScreen(
            modifier = Modifier.fillMaxSize(),
            isEmpty = uiState.data.isEmpty() && !uiState.isInitialLoading,
            isLoading = uiState.isInitialLoading,
            error = uiState.error.takeIf { uiState.data.isEmpty() },
            onReload = { viewModel.refresh(forceReload = true) },
            screenPadding = contentPadding,
            emptyScreen = {
                if (uiState.sourcePlan.forums.isEmpty() && uiState.allForums.isNotEmpty()) {
                    Box(
                        modifier = Modifier.fillMaxSize().padding(horizontal = 24.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = stringResource(R.string.aggregate_all_excluded),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                        )
                    }
                } else {
                    DefaultEmptyScreen()
                }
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

                    if (displayedData.isEmpty() && selectedForumFilter != null) {
                        item(key = "aggregate_filter_empty", contentType = "empty") {
                            Box(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 40.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = stringResource(R.string.aggregate_filter_empty),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }

                    itemsIndexed(
                        items = displayedData,
                        key = { _, thread -> thread.id },
                        contentType = { _, _ -> ThreadContentType },
                    ) { index, thread ->
                        FeedCard(
                            modifier = Modifier.exploreFeedItemModifier(
                                cardLayout = isCardLayout,
                                position = com.huanchengfly.tieba.post.core.designsystem.theme.M3EGroupPosition.of(
                                    index,
                                    displayedData.size,
                                ),
                            ),
                            containerShape = exploreFeedItemShape(
                                cardLayout = isCardLayout,
                                position = com.huanchengfly.tieba.post.core.designsystem.theme.M3EGroupPosition.of(
                                    index,
                                    displayedData.size,
                                ),
                            ),
                            thread = thread,
                            readState = uiState.readStates[thread.id],
                            onClick = threadClickListeners.onClicked,
                            onLongClick = { quickActionThread = thread },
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

    if (renderedCustomizeSheet) {
        AggregateCustomizeSheet(
            uiState = uiState,
            sheetState = customizeSheetState,
            onDismissRequest = { showCustomizeSheet = false },
            onForumExcludedChanged = viewModel::onForumExcludedChanged,
            onMaxItemsPerForumSelected = viewModel::onMaxItemsPerForumSelected,
            onMaxSharePercentSelected = viewModel::onMaxSharePercentSelected,
        )
    }

    ThreadQuickActionHost(
        thread = quickActionThread,
        onDismissRequest = { quickActionThread = null },
        onBlocked = { rule ->
            viewModel.onThreadBlocked { thread -> ThreadQuickActionLogic.ruleMatches(rule, thread) }
        },
    )
}

@Composable
private fun AggregateFilterChipRow(
    forums: List<AggregateFeedMerger.SourceForum>,
    selectedForum: String?,
    onSelectForum: (String?) -> Unit,
    onCustomizeClick: () -> Unit,
) {
    LazyRow(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = M3ESpacing.ScreenHorizontal, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        item(key = "filter_all") {
            AggregateFilterPill(
                text = stringResource(R.string.aggregate_filter_all),
                selected = selectedForum == null,
                onClick = { onSelectForum(null) },
            )
        }
        items(forums.size, key = { index -> forums[index].name }) { index ->
            val forum = forums[index]
            AggregateFilterPill(
                text = forum.name,
                selected = selectedForum == forum.name,
                onClick = { onSelectForum(forum.name) },
            )
        }
        item(key = "filter_customize") {
            AggregateFilterPill(
                text = stringResource(R.string.aggregate_filter_customize),
                selected = false,
                leadingIcon = Icons.Rounded.Tune,
                onClick = onCustomizeClick,
            )
        }
    }
}

@Composable
private fun AggregateFilterPill(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    leadingIcon: androidx.compose.ui.graphics.vector.ImageVector? = null,
) {
    val colors = MaterialTheme.colorScheme
    M3EPillTag(
        text = text,
        leadingIcon = leadingIcon,
        onClick = onClick,
        containerColor = if (selected) colors.primaryContainer else colors.surfaceContainerHigh,
        contentColor = if (selected) colors.onPrimaryContainer else colors.onSurfaceVariant,
    )
}

@Composable
private fun AggregateCustomizeSheet(
    uiState: AggregateFeedUiState,
    sheetState: androidx.compose.material3.SheetState,
    onDismissRequest: () -> Unit,
    onForumExcludedChanged: (String, Boolean) -> Unit,
    onMaxItemsPerForumSelected: (Int) -> Unit,
    onMaxSharePercentSelected: (Int) -> Unit,
) {
    M3EModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = sheetState,
        title = stringResource(R.string.aggregate_customize_title),
        subtitle = stringResource(R.string.aggregate_customize_subtitle),
        contentPadding = PaddingValues(horizontal = M3ESpacing.Xl, vertical = M3ESpacing.Lg),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(M3ESpacing.Md),
        ) {
            Text(
                text = stringResource(R.string.aggregate_customize_sources),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            M3EGroupedColumn {
                val count = uiState.allForums.size
                uiState.allForums.forEachIndexed { index, forum ->
                    val excluded = forum.name in uiState.excludedForums
                    M3ESegmentedSwitchItem(
                        position = M3EGroupPosition.of(index, count),
                        checked = !excluded,
                        onCheckedChange = { included -> onForumExcludedChanged(forum.name, !included) },
                        headlineContent = { Text(text = forum.name) },
                        supportingContent = if (excluded) {
                            { Text(text = stringResource(R.string.aggregate_customize_excluded)) }
                        } else {
                            null
                        },
                    )
                }
            }

            Text(
                text = stringResource(R.string.aggregate_customize_limit_title),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            AggregateOptionRow(
                options = listOf(
                    0 to stringResource(R.string.aggregate_option_unlimited),
                    3 to stringResource(R.string.aggregate_limit_items, 3),
                    5 to stringResource(R.string.aggregate_limit_items, 5),
                    8 to stringResource(R.string.aggregate_limit_items, 8),
                    12 to stringResource(R.string.aggregate_limit_items, 12),
                ),
                selectedValue = uiState.maxItemsPerForum,
                onSelect = onMaxItemsPerForumSelected,
            )

            Text(
                text = stringResource(R.string.aggregate_customize_share_title),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            AggregateOptionRow(
                options = listOf(
                    0 to stringResource(R.string.aggregate_option_unlimited),
                    25 to stringResource(R.string.aggregate_share_percent, 25),
                    33 to stringResource(R.string.aggregate_share_percent, 33),
                    50 to stringResource(R.string.aggregate_share_percent, 50),
                ),
                selectedValue = uiState.maxSharePercent,
                onSelect = onMaxSharePercentSelected,
            )
        }
    }
}

@Composable
private fun AggregateOptionRow(
    options: List<Pair<Int, String>>,
    selectedValue: Int,
    onSelect: (Int) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        options.forEach { (value, label) ->
            M3EPillTag(
                text = label,
                modifier = Modifier.weight(1f),
                onClick = { onSelect(value) },
                containerColor = if (value == selectedValue) {
                    MaterialTheme.colorScheme.primaryContainer
                } else {
                    MaterialTheme.colorScheme.surfaceContainerHigh
                },
                contentColor = if (value == selectedValue) {
                    MaterialTheme.colorScheme.onPrimaryContainer
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
            )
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
