package com.huanchengfly.tieba.post.ui.page.forum.searchpost

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.computedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.arch.collectUiEventWithLifecycle
import com.huanchengfly.tieba.post.arch.isOverlapping
import com.huanchengfly.tieba.post.core.designsystem.theme.M3EGroupPosition
import com.huanchengfly.tieba.post.core.designsystem.theme.M3ESpacing
import com.huanchengfly.tieba.post.core.designsystem.theme.m3eCardContainer
import com.huanchengfly.tieba.post.core.designsystem.theme.m3ePageCanvas
import com.huanchengfly.tieba.post.core.navigation.Navigator
import com.huanchengfly.tieba.post.core.ui.theme.m3eFeedCardShape
import com.huanchengfly.tieba.post.core.ui.theme.m3eFeedCardVerticalGap
import com.huanchengfly.tieba.post.core.ui.theme.m3eFeedOuterHorizontalPadding
import com.huanchengfly.tieba.post.ui.models.search.SearchThreadInfo
import com.huanchengfly.tieba.post.ui.page.Destination.SubPosts
import com.huanchengfly.tieba.post.ui.page.Destination.Thread
import com.huanchengfly.tieba.post.ui.page.Destination.UserProfile
import com.huanchengfly.tieba.post.ui.page.forum.searchpost.ForumSearchPostViewModel.Companion.ForumSearchPostVmFactory
import com.huanchengfly.tieba.post.ui.page.search.M3EBottomSearchMorphBar
import com.huanchengfly.tieba.post.ui.page.search.SearchHistoryList
import com.huanchengfly.tieba.post.ui.page.search.SearchUiEvent
import com.huanchengfly.tieba.post.ui.widgets.compose.BlurScaffold
import com.huanchengfly.tieba.post.ui.widgets.compose.ClickMenu
import com.huanchengfly.tieba.post.ui.widgets.compose.Container
import com.huanchengfly.tieba.post.ui.widgets.compose.PullToRefreshBox
import com.huanchengfly.tieba.post.ui.widgets.compose.SearchThreadItem
import com.huanchengfly.tieba.post.ui.widgets.compose.SwipeUpLazyLoadColumn
import com.huanchengfly.tieba.post.ui.widgets.compose.defaultBottomIndicator
import com.huanchengfly.tieba.post.ui.widgets.compose.preference.Options
import com.huanchengfly.tieba.post.ui.widgets.compose.rememberMenuState
import com.huanchengfly.tieba.post.ui.widgets.compose.rememberSnackbarHostState
import com.huanchengfly.tieba.post.ui.widgets.compose.states.StateScreen
import kotlinx.collections.immutable.persistentMapOf
import kotlinx.coroutines.delay

@Composable
fun ForumSearchPostPage(
    forumName: String,
    forumId: Long,
    navigator: Navigator,
    viewModel: ForumSearchPostViewModel = hiltViewModel<ForumSearchPostViewModel, ForumSearchPostVmFactory> {
        it.create(forumName, forumId)
    },
) {
    val context = LocalContext.current
    val snackbarHostState = rememberSnackbarHostState()
    val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()

    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current

    viewModel.uiEvent.collectUiEventWithLifecycle {
        snackbarHostState.currentSnackbarData?.dismiss()
        when (it) {
            is SearchUiEvent -> snackbarHostState.showSnackbar(message = it.toMessage(context))
            else -> {/* Unknown UI Event */}
        }
    }

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val isKeywordNotEmpty = uiState.isKeywordNotEmpty

    var inputKeyword by rememberSaveable { mutableStateOf("") }

    // Input search keyword
    val isInputKeywordNotEmpty by remember {
        computedStateOf { inputKeyword.isNotEmpty() && inputKeyword.isNotBlank() }
    }

    val onKeywordSubmit: (String) -> Unit = {
        val newKeyword = it.trim()
        viewModel.onSubmitKeyword(newKeyword)
        keyboardController?.hide()
        if (inputKeyword != newKeyword) inputKeyword = newKeyword
        focusManager.clearFocus(force = true)
        scrollBehavior.state.contentOffset = 0f // reset
    }

    val searchFocusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        // Delay slightly so the horizontal capsule expansion settles before IME animates in.
        delay(240)
        runCatching { searchFocusRequester.requestFocus() }
    }

    val threadClickListener: (SearchThreadInfo) -> Unit = {
        val navKey = when {
            it.postInfoContent != null -> SubPosts(threadId = it.tid, subPostId = it.cid)

            it.mainPostTitle != null -> Thread(threadId = it.tid, postId = it.pid, scrollToReply = true)

            else -> Thread(threadId = it.tid)
        }
        navigator.navigate(navKey)
    }

    BlurScaffold(
        backgroundColor = MaterialTheme.colorScheme.m3ePageCanvas,
        topHazeBlock = {
            blurEnabled = isKeywordNotEmpty && scrollBehavior.isOverlapping
        },
        topBar = {
            AnimatedVisibility(visible = isInputKeywordNotEmpty && isKeywordNotEmpty) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.m3ePageCanvas)
                        .statusBarsPadding()
                        .padding(vertical = M3ESpacing.Xs),
                ) {
                    SortToolBar(
                        modifier = Modifier.fillMaxWidth(),
                        sortType = { uiState.sortType },
                        filterType = { uiState.filterType },
                        onSortTypeChanged = viewModel::onSortTypeChanged,
                        onFilterTypeChanged = viewModel::onFilterTypeChanged
                    )
                }
            }
        },
        bottomBar = {
            // Identical bottom capsule + reversible horizontal morph as global SearchPage,
            // sized to Forum's 48dp companion Search FAB and centered on its exact Y axis.
            M3EBottomSearchMorphBar(
                keyword = inputKeyword,
                onKeywordChange = { inputKeyword = it },
                onKeywordSubmit = onKeywordSubmit,
                onBack = {
                    keyboardController?.hide()
                    focusManager.clearFocus(force = true)
                    navigator.navigateUp()
                },
                placeholderText = stringResource(R.string.hint_search_in_ba, forumName),
                focusRequester = searchFocusRequester,
                barHeight = com.huanchengfly.tieba.post.core.designsystem.theme.M3EMetrics.ContextualPrimaryActionSize,
                verticalCenterLift = (
                    com.huanchengfly.tieba.post.core.designsystem.theme.M3EMetrics.ContextualCapsuleHeight -
                        com.huanchengfly.tieba.post.core.designsystem.theme.M3EMetrics.ContextualPrimaryActionSize
                    ) / 2f,
            )
        },
        snackbarHostState = snackbarHostState
    ) { contentPadding ->
        var isSearchHistoryExpanded by rememberSaveable { mutableStateOf(false) }
        val error = uiState.error
        val isLoadingMore = uiState.isLoadingMore
        val hasMore = uiState.hasMore
        val data = uiState.data

        if (!isInputKeywordNotEmpty) {
            Container(
                modifier = Modifier.padding(contentPadding)
            ) {
                val history by viewModel.searchHistories.collectAsStateWithLifecycle()
                SearchHistoryList(
                    history = history,
                    onHistoryClick = onKeywordSubmit,
                    expanded = { isSearchHistoryExpanded },
                    onToggleExpand = { isSearchHistoryExpanded = !isSearchHistoryExpanded },
                    onDelete = viewModel::onDeleteHistory,
                    onClear = viewModel::onClearHistory
                )
            }
        } else if (isKeywordNotEmpty) {
            StateScreen(
                isEmpty = data.isEmpty(),
                isLoading = uiState.isRefreshing,
                error = error,
                onReload = viewModel::onRefresh,
                screenPadding = contentPadding,
            ) {
                PullToRefreshBox(
                    isRefreshing = uiState.isRefreshing,
                    onRefresh = viewModel::onRefresh,
                    contentPadding = contentPadding
                ) {
                    SwipeUpLazyLoadColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .nestedScroll(scrollBehavior.nestedScrollConnection),
                        contentPadding = PaddingValues(
                            start = contentPadding.calculateLeftPadding(LayoutDirection.Ltr),
                            end = contentPadding.calculateRightPadding(LayoutDirection.Ltr),
                            top = contentPadding.calculateTopPadding() + 4.dp,
                            bottom = contentPadding.calculateBottomPadding() + M3ESpacing.Xxl,
                        ),
                        verticalArrangement = Arrangement.spacedBy(m3eFeedCardVerticalGap),
                        isLoading = isLoadingMore,
                        onLazyLoad = viewModel::onLoadMore.takeIf { hasMore },
                        bottomIndicator = defaultBottomIndicator
                    ) {
                        itemsIndexed(data) { index, item ->
                            SearchThreadItem(
                                modifier = Modifier
                                    .padding(horizontal = m3eFeedOuterHorizontalPadding, vertical = 0.dp)
                                    .clip(m3eFeedCardShape(M3EGroupPosition.of(index, data.size)))
                                    .background(MaterialTheme.colorScheme.m3eCardContainer),
                                item = item,
                                onClick = threadClickListener,
                                onValidUserClick = {
                                    val transitionKey = item.lazyListKey.toString()
                                    navigator.navigate(UserProfile(item.author, transitionKey))
                                },
                                onForumClick = null, // Hide forum info
                                onQuotePostClick = {
                                    navigator.navigate(
                                        Thread(threadId = item.tid, postId = item.pid, scrollToReply = true)
                                    )
                                },
                                onMainPostClick = {
                                    navigator.navigate(Thread(threadId = item.tid))
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SortToolBar(
    modifier: Modifier = Modifier,
    sortType: () -> Int,
    filterType: () -> Int,
    onSortTypeChanged: (type: Int) -> Unit,
    onFilterTypeChanged: (type: Int) -> Unit
) {
    val sortTypes: Options<Int> = remember {
        persistentMapOf(
            ForumSearchPostSortType.NEWEST to R.string.title_search_post_sort_by_time,
            ForumSearchPostSortType.RELATIVE to R.string.title_search_post_sort_by_relevant,
        )
    }

    val filterTypes: List<Int> = remember {
        listOf(
            ForumSearchPostFilterType.ALL,
            ForumSearchPostFilterType.ONLY_THREAD
        )
    }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .padding(horizontal = 16.dp, vertical = 4.dp)
            .height(IntrinsicSize.Min)
    ) {
        val menuState = rememberMenuState()

        val rotate by animateFloatAsState(
            targetValue = if (menuState.expanded) 180f else 0f,
            label = "ArrowIndicatorRotate"
        )

        ClickMenu(
            menuContent = {
                ListPickerMenuItems(items = sortTypes, picked = sortType(), onItemPicked = onSortTypeChanged)
            },
            menuState = menuState,
            triggerShape = CircleShape,
            indication = null
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            ) {
                Row(
                    modifier = Modifier.padding(start = M3ESpacing.Md, end = M3ESpacing.Sm, top = 8.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = stringResource(sortTypes[sortType()]!!),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                    )
                    Icon(
                        imageVector = Icons.Rounded.ArrowDropDown,
                        contentDescription = null,
                        modifier = Modifier
                            .size(18.dp)
                            .graphicsLayer { rotationZ = rotate }
                    )
                }
            }
        }
        Spacer(modifier = Modifier.weight(1f))

        com.huanchengfly.tieba.post.core.ui.component.M3EConnectedButtonGroup(
            options = filterTypes.map { type ->
                com.huanchengfly.tieba.post.core.ui.component.M3EConnectedOption(
                    value = type,
                    label = stringResource(
                        id = when (type) {
                            ForumSearchPostFilterType.ALL -> R.string.title_search_filter_all
                            ForumSearchPostFilterType.ONLY_THREAD -> R.string.title_search_filter_only_thread
                            else -> R.string.title_search_filter_all
                        },
                    ),
                )
            },
            selectedValue = filterType(),
            onSelect = onFilterTypeChanged,
            fillWidth = false,
        )
    }
}
