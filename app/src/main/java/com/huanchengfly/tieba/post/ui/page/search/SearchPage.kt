package com.huanchengfly.tieba.post.ui.page.search

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.util.lerp
import androidx.navigation3.ui.LocalNavAnimatedContentScope
import com.huanchengfly.tieba.post.core.designsystem.component.rememberM3EReduceMotion
import com.huanchengfly.tieba.post.core.designsystem.theme.M3EMetrics
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerDefaults
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.movableContentOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.fastForEach
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.arch.CommonUiEvent
import com.huanchengfly.tieba.post.arch.collectUiEventWithLifecycle
import com.huanchengfly.tieba.post.arch.isOverlapping
import com.huanchengfly.tieba.post.arch.isScrolling
import com.huanchengfly.tieba.post.core.designsystem.theme.M3ESpacing
import com.huanchengfly.tieba.post.core.designsystem.theme.TiebaLiteTheme
import com.huanchengfly.tieba.post.core.designsystem.theme.m3eCardContainer
import com.huanchengfly.tieba.post.core.designsystem.theme.m3eFloatingContainer
import com.huanchengfly.tieba.post.core.designsystem.theme.m3ePageCanvas
import com.huanchengfly.tieba.post.core.navigation.Navigator
import com.huanchengfly.tieba.post.core.ui.component.M3EConnectedButtonGroup
import com.huanchengfly.tieba.post.core.ui.component.M3EConnectedOption
import com.huanchengfly.tieba.post.core.ui.component.M3EMediumTopAppBar
import com.huanchengfly.tieba.post.core.ui.component.M3EPillTag
import com.huanchengfly.tieba.post.core.ui.modifier.clickableNoIndication
import com.huanchengfly.tieba.post.ui.SearchToolbarSharedBoundsKey
import com.huanchengfly.tieba.post.ui.models.search.SearchForum
import com.huanchengfly.tieba.post.ui.models.search.SearchSuggestion
import com.huanchengfly.tieba.post.ui.page.Destination
import com.huanchengfly.tieba.post.ui.page.main.rememberTopAppBarScrollBehaviors
import com.huanchengfly.tieba.post.ui.page.search.forum.SearchForumItem
import com.huanchengfly.tieba.post.ui.page.search.forum.SearchForumPage
import com.huanchengfly.tieba.post.ui.page.search.thread.SearchThreadPage
import com.huanchengfly.tieba.post.ui.page.search.thread.SearchThreadSortType
import com.huanchengfly.tieba.post.ui.page.search.user.SearchUserPage
import com.huanchengfly.tieba.post.ui.widgets.compose.BlurScaffold
import com.huanchengfly.tieba.post.ui.widgets.compose.Container
import com.huanchengfly.tieba.post.ui.widgets.compose.rememberPagerListStates
import com.huanchengfly.tieba.post.ui.widgets.compose.rememberSnackbarHostState
import kotlinx.collections.immutable.persistentMapOf
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs

private enum class SearchPages(val titleRes: Int) {
    Forum(titleRes = R.string.title_search_forum),
    Thread(titleRes = R.string.title_search_thread),
    User(titleRes = R.string.title_search_user)
}

@Composable
fun SearchPage(
    navigator: Navigator,
    viewModel: SearchViewModel = hiltViewModel(),
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val snackbarHostState = rememberSnackbarHostState()

    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current

    viewModel.uiEvent.collectUiEventWithLifecycle {
        val message = when (it) {
            is SearchUiEvent -> it.toMessage(context)
            is CommonUiEvent.Toast -> it.message.toString()
            else -> it.toString()
        }
        snackbarHostState.currentSnackbarData?.dismiss()
        snackbarHostState.showSnackbar(message)
    }

    val sortTypes = remember {
        persistentMapOf(
            SearchThreadSortType.NEWEST to R.string.title_search_order_new,
            SearchThreadSortType.OLDEST to R.string.title_search_order_old,
            SearchThreadSortType.RELATIVE to R.string.title_search_order_relevant
        )
    }

    val pages: List<SearchPages> = SearchPages.entries
    val pagerState = rememberPagerState(0) { pages.size }
    val listStates = rememberPagerListStates(pages.size)
    val scrollBehaviors = rememberTopAppBarScrollBehaviors(pages.size) {
        TopAppBarDefaults.pinnedScrollBehavior(state = it)
    }

    fun resetCurrentListState() {
        coroutineScope.launch {
            listStates[pagerState.currentPage].scrollToItem(0)
            scrollBehaviors.fastForEach { b -> b.state.contentOffset = 0f } // reset all scroll behavior
        }
    }

    val movablePageContents = remember {
        pages.map { page ->
            movableContentOf<PaddingValues, String, Int> { contentPadding, keyword, threadSortType ->
                // attach ScrollBehavior connection
                val modifier = Modifier.nestedScroll(scrollBehaviors[page.ordinal].nestedScrollConnection)
                val listState = listStates[page.ordinal]
                when (page) {
                    SearchPages.Forum -> SearchForumPage(modifier, keyword, contentPadding, listState) {
                        navigator.navigate(it)
                    }

                    SearchPages.Thread -> SearchThreadPage(
                        modifier = modifier,
                        keyword = keyword,
                        threadSortType = threadSortType,
                        contentPadding = contentPadding,
                        onNavigateForum = navigator::navigate,
                        onNavigateThread = navigator::navigate,
                        onNavigateUser = navigator::navigate,
                        listState = listState,
                    )

                    SearchPages.User -> SearchUserPage(modifier, keyword, contentPadding, listState) {
                        navigator.navigate(it)
                    }
                }
            }
        }
    }

    var inputKeyword by rememberSaveable { mutableStateOf("") }

    // Callback for HistoryList, SearchBox and SuggestionList
    val onKeywordSubmit: (String) -> Unit = {
        keyboardController?.hide()
        val newKeyword = it.trim()
        viewModel.onSubmitKeyword(newKeyword)
        if (inputKeyword != newKeyword) inputKeyword = newKeyword
        focusManager.clearFocus(force = true)
        resetCurrentListState()
    }

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    // Submitted search keyword
    val isKeywordNotEmpty = uiState.isKeywordNotEmpty
    // Input search keyword
    val isInputKeywordNotEmpty by remember {
        derivedStateOf { inputKeyword.isNotEmpty() && inputKeyword.isNotBlank() }
    }

    val showSuggestion by remember {
        derivedStateOf { isInputKeywordNotEmpty && inputKeyword != uiState.submittedKeyword }
    }

    // Only intercept Back while un-submitted suggestion input is showing; normal result/history
    // browsing must fall through to Nav3 predictive back so edge swipes never get swallowed.
    BackHandler(enabled = showSuggestion) {
        onKeywordSubmit("")
    }

    val reduceMotion = rememberM3EReduceMotion()
    val navTransition = LocalNavAnimatedContentScope.current.transition
    val searchMorphProgress by navTransition.animateFloat(
        transitionSpec = {
            if (reduceMotion) {
                tween(110)
            } else {
                when {
                    EnterExitState.PreEnter isTransitioningTo EnterExitState.Visible ->
                        spring(dampingRatio = 0.78f, stiffness = 400f)
                    else ->
                        spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMedium)
                }
            }
        },
        label = "SearchCapsuleMorph",
    ) { state ->
        if (reduceMotion || state == EnterExitState.Visible) 1f else 0f
    }

    val searchFocusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        // Delay slightly so the horizontal capsule expansion finishes before IME animates in.
        delay(240)
        runCatching { searchFocusRequester.requestFocus() }
    }

    val fabStartColor = MaterialTheme.colorScheme.tertiaryContainer
    val fabStartContentColor = MaterialTheme.colorScheme.onTertiaryContainer
    val capsuleEndColor = MaterialTheme.colorScheme.surfaceContainerHigh
    val morphCapsuleShape: Shape = remember {
        object : Shape {
            override fun createOutline(
                size: Size,
                layoutDirection: LayoutDirection,
                density: Density,
            ): Outline {
                val p = searchMorphProgress.coerceIn(0f, 1f)
                val collapsedWidth = size.height.coerceAtMost(size.width)
                val leftEdge = lerp(size.width - collapsedWidth, 0f, p)
                    .coerceIn(0f, (size.width - collapsedWidth).coerceAtLeast(0f))
                val r = size.height * 0.5f
                return Outline.Rounded(
                    RoundRect(
                        left = leftEdge,
                        top = 0f,
                        right = size.width,
                        bottom = size.height,
                        cornerRadius = CornerRadius(r, r),
                    )
                )
            }
        }
    }

    BlurScaffold(
        backgroundColor = MaterialTheme.colorScheme.m3ePageCanvas,
        topHazeBlock = {
            blurEnabled = isKeywordNotEmpty && scrollBehaviors.isOverlapping(pagerState) || pagerState.isScrolling
        },
        bottomHazeBlock = {
            blurEnabled = isKeywordNotEmpty || pagerState.isScrolling
        },
        topBar = {
            AnimatedVisibility(
                visible = isInputKeywordNotEmpty && isKeywordNotEmpty && !showSuggestion,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.m3ePageCanvas)
                        .statusBarsPadding()
                        .padding(vertical = M3ESpacing.Xs),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    SearchTabRow(
                        modifier = Modifier.padding(horizontal = M3ESpacing.ScreenHorizontal, vertical = M3ESpacing.Xs),
                        pagerState = pagerState,
                        pages = pages,
                        sortTypes = sortTypes,
                        selectedSortType = uiState.sortType,
                        onSelectSortType = viewModel::onSortTypeChanged
                    )
                }
            }
        },
        bottomBar = {
            // Reversible horizontal capsule morph anchored at bottom-right 52dp Search circle FAB
            // (exact match with M3EFloatingNavDock's trailing search button). Transparent wrapper
            // keeps underlying content clean during Predictive Back scrubbing.
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .imePadding()
                    .padding(
                        horizontal = M3EMetrics.FloatingDockHorizontalMargin,
                        vertical = M3EMetrics.FloatingDockBottomMargin,
                    ),
                contentAlignment = Alignment.CenterEnd,
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(M3EMetrics.FloatingDockCompactFabSize)
                        .graphicsLayer {
                            shape = morphCapsuleShape
                            clip = true
                        }
                        .drawBehind {
                            val p = searchMorphProgress.coerceIn(0f, 1f)
                            drawRect(color = lerp(fabStartColor, capsuleEndColor, p))
                        },
                    contentAlignment = Alignment.CenterEnd,
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                val p = searchMorphProgress.coerceIn(0f, 1f)
                                if (reduceMotion) {
                                    alpha = p
                                    translationX = 0f
                                } else {
                                    alpha = ((p - 0.22f) / 0.62f).coerceIn(0f, 1f)
                                    translationX = (1f - p) * 20.dp.toPx()
                                }
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        SearchTopBar(
                            modifier = Modifier.fillMaxSize(),
                            keyword = inputKeyword,
                            onKeywordChange = {
                                inputKeyword = it
                                viewModel.onKeywordInputChanged(keyword = it.trim())
                            },
                            onKeywordSubmit = onKeywordSubmit,
                            onBack = {
                                keyboardController?.hide()
                                focusManager.clearFocus(force = true)
                                navigator.navigateUp()
                            },
                            focusRequester = searchFocusRequester,
                            borderless = true,
                            transparentContainer = true,
                        )
                    }

                    // Crossfaded resting Search icon matching the dock's 52dp FAB during morph endpoints.
                    // Always composed so morphing reads progress strictly inside graphicsLayer (zero recomposition).
                    if (!reduceMotion) {
                        Box(
                            modifier = Modifier
                                .size(M3EMetrics.FloatingDockCompactFabSize)
                                .graphicsLayer {
                                    val p = searchMorphProgress.coerceIn(0f, 1f)
                                    alpha = (1f - p * 2.4f).coerceIn(0f, 1f)
                                    val s = lerp(1f, 0.78f, p)
                                    scaleX = s
                                    scaleY = s
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Search,
                                contentDescription = null,
                                tint = fabStartContentColor,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                    }
                }
            }
        },
        snackbarHostState = snackbarHostState
    ) { contentPadding ->
        var isSearchHistoryExpanded by rememberSaveable { mutableStateOf(false) }

        if (!isInputKeywordNotEmpty) { // History list: empty input keyword
            Container(
                modifier = Modifier.padding(contentPadding)
            ) {
                val history by viewModel.searchHistories.collectAsStateWithLifecycle()
                SearchHistoryList(
                    modifier = Modifier.fillMaxWidth(),
                    history = history,
                    onHistoryClick = onKeywordSubmit,
                    expanded = { isSearchHistoryExpanded },
                    onToggleExpand = { isSearchHistoryExpanded = !isSearchHistoryExpanded },
                    onDelete = viewModel::onDeleteHistory,
                    onClear = viewModel::onClearHistory
                )
                LaunchedEffect(Unit) {
                    resetCurrentListState()
                }
            }
        } else if (showSuggestion) { // Suggestion list: input keyword != submitted keyword
            uiState.suggestion?.let {
                SearchSuggestionList(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = contentPadding,
                    suggestion = it,
                    onForumClick = { f ->
                        keyboardController?.hide()
                        focusManager.clearFocus(force = true)
                        val transitionKey = f.id.toString() // use forum ID as transition animation key
                        navigator.navigate(Destination.Forum(forumName = f.name, avatar = f.avatar, transitionKey))
                    },
                    onItemClick = onKeywordSubmit
                )
            }
        } else if (isKeywordNotEmpty) { // Search result pager
            HorizontalPager(
                state = pagerState,
                key = { pages[it].titleRes },
                beyondViewportPageCount = 0,
                modifier = Modifier.fillMaxSize(),
                flingBehavior = PagerDefaults.flingBehavior(pagerState, snapPositionalThreshold = 0.75f)
            ) { i ->
                movablePageContents[i](contentPadding, uiState.submittedKeyword, uiState.sortType)
            }
        }
    }
}

@Composable
private fun SearchSuggestionList(
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues.Zero,
    suggestion: SearchSuggestion,
    onForumClick: (SearchForum) -> Unit = {},
    onItemClick: (String) -> Unit = {},
) {
    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(
            start = com.huanchengfly.tieba.post.core.ui.theme.m3eFeedOuterHorizontalPadding,
            end = com.huanchengfly.tieba.post.core.ui.theme.m3eFeedOuterHorizontalPadding,
            top = contentPadding.calculateTopPadding() + 4.dp,
            bottom = contentPadding.calculateBottomPadding() + 12.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(com.huanchengfly.tieba.post.core.ui.theme.m3eFeedCardVerticalGap),
    ) {
        suggestion.forum?.let { forum ->
            item(key = forum.id, contentType = 0) {
                com.huanchengfly.tieba.post.core.designsystem.component.M3EGroupedSection(title = null) {
                    SearchForumItem(
                        forum = forum,
                        transitionKey = forum.id.toString(),
                        onClick = onForumClick,
                        modifier = Modifier.animateItem(),
                    )
                }
            }
        }

        items(items = suggestion.suggestions, key = { it }) { suggestionText ->
            Row(
                horizontalArrangement = Arrangement.spacedBy(M3ESpacing.Md),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .animateItem()
                    .clickable { onItemClick(suggestionText) }
                    .padding(horizontal = M3ESpacing.Lg, vertical = M3ESpacing.Md)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = stringResource(id = R.string.desc_search_sug, suggestionText),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                Text(
                    text = suggestionText,
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun SearchTabRow(
    modifier: Modifier = Modifier,
    pagerState: PagerState,
    pages: List<SearchPages>,
    sortTypes: Map<Int, Int>,
    @SearchThreadSortType selectedSortType: Int,
    onSelectSortType: (Int) -> Unit,
) {
    val coroutineScope = rememberCoroutineScope()
    var sortMenuExpanded by remember { mutableStateOf(false) }

    val onTabClicked: (index: Int) -> Unit = remember { { index ->
        coroutineScope.launch {
            if (abs(pagerState.currentPage - index) > 1) {
                pagerState.scrollToPage(index)
            } else {
                pagerState.animateScrollToPage(index)
            }
        }
    } }

    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        M3EConnectedButtonGroup(
            options = pages.mapIndexed { index, page ->
                M3EConnectedOption(
                    value = index,
                    label = stringResource(page.titleRes),
                )
            },
            selectedValue = pagerState.currentPage,
            onSelect = onTabClicked,
        )

        if (pagerState.currentPage == SearchPages.Thread.ordinal) {
            androidx.compose.material3.Surface(
                onClick = { sortMenuExpanded = true },
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = M3ESpacing.Md, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(M3ESpacing.Xs),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.TrendingUp,
                        contentDescription = stringResource(R.string.title_search_order_new),
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = stringResource(sortTypes[selectedSortType] ?: R.string.title_search_order_new),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                    )
                }
            }
            SortPickerMenu(
                expanded = sortMenuExpanded,
                onDismissRequest = { sortMenuExpanded = false },
                items = sortTypes,
                picked = selectedSortType,
                onItemPicked = {
                    onSelectSortType(it)
                    sortMenuExpanded = false
                },
            )
        }
    }
}

@Composable
private fun SortPickerMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    items: Map<Int, Int>,
    picked: Int,
    onItemPicked: (Int) -> Unit,
) {
    androidx.compose.material3.DropdownMenuPopup(
        expanded = expanded,
        onDismissRequest = onDismissRequest,
    ) {
        androidx.compose.material3.DropdownMenuGroup(
            shapes = androidx.compose.material3.MenuDefaults.groupShapes(),
            containerColor = MaterialTheme.colorScheme.m3eFloatingContainer,
        ) {
            items.forEach { (option, titleRes) ->
                val selected = option == picked
                androidx.compose.material3.CheckableDropdownMenuItem(
                    checked = selected,
                    onCheckedChange = { if (it) onItemPicked(option) },
                    text = { Text(text = stringResource(titleRes)) },
                    shapes = androidx.compose.material3.MenuDefaults.itemShapes(),
                    contentPadding = androidx.compose.material3.MenuDefaults.DropdownMenuSelectableItemContentPadding,
                )
            }
        }
    }
}

@Composable
fun SearchHistoryList(
    modifier: Modifier = Modifier,
    history: List<String>,
    onHistoryClick: (String) -> Unit,
    expanded: () -> Boolean,
    onToggleExpand: () -> Unit = {},
    onDelete: (String) -> Unit = {},
    onClear: () -> Unit = {},
) {
    val hasMore = history.size > 6

    Column(
        modifier = Modifier
            .fillMaxHeight()
            .verticalScroll(rememberScrollState())
            .then(modifier)
            .padding(horizontal = M3ESpacing.ScreenHorizontal),
        verticalArrangement = Arrangement.spacedBy(M3ESpacing.Md),
    ) {
        SearchSectionHeader(
            title = stringResource(id = R.string.title_search_history),
            modifier = Modifier.padding(top = M3ESpacing.Sm),
            action = if (history.isNotEmpty()) {
                {
                    M3EPillTag(
                        text = stringResource(id = R.string.button_clear_all),
                        onClick = onClear,
                        containerColor = MaterialTheme.colorScheme.errorContainer,
                        leadingIcon = Icons.Rounded.ExpandLess,
                    )
                }
            } else {
                null
            },
        )

        if (history.isNotEmpty()) {
            FlowRow(
                modifier = Modifier.animateContentSize(),
                horizontalArrangement = Arrangement.spacedBy(M3ESpacing.Sm),
                verticalArrangement = Arrangement.spacedBy(M3ESpacing.Sm)
            ) {
                val maxItemViewSize = if (!expanded() && hasMore) 6 else history.size
                val historyBackground = MaterialTheme.colorScheme.m3eFloatingContainer

                for (i in 0 until maxItemViewSize) {
                    val searchHistory = history[i]
                    androidx.compose.material3.Surface(
                        shape = CircleShape,
                        color = historyBackground,
                        contentColor = MaterialTheme.colorScheme.onSurface,
                        border = androidx.compose.foundation.BorderStroke(
                            0.5.dp,
                            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.32f),
                        ),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(M3ESpacing.Xs),
                            modifier = Modifier
                                .combinedClickable(
                                    onClick = { onHistoryClick(searchHistory) },
                                    onLongClick = { onDelete(searchHistory) }
                                )
                                .padding(start = M3ESpacing.Md, end = M3ESpacing.Md, top = 8.dp, bottom = 8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.History,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = searchHistory,
                                style = MaterialTheme.typography.bodyMedium,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
        }

        if (hasMore) {
            TextButton(
                onClick = onToggleExpand,
                modifier = Modifier.align(Alignment.CenterHorizontally),
                shape = CircleShape,
                contentPadding = PaddingValues(horizontal = M3ESpacing.Lg, vertical = M3ESpacing.Sm),
            ) {
                Icon(
                    imageVector = if (expanded()) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = if (expanded()) {
                        stringResource(id = R.string.button_expand_less_history)
                    } else {
                        stringResource(id = R.string.button_expand_more_history)
                    },
                    modifier = Modifier.padding(start = M3ESpacing.Xs),
                    fontWeight = FontWeight.Medium,
                )
            }
        } else if (history.isEmpty()) {
            androidx.compose.material3.Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.m3eCardContainer,
                contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = M3ESpacing.Xxl),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(M3ESpacing.Sm),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.History,
                            contentDescription = null,
                            modifier = Modifier.size(32.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = stringResource(id = R.string.title_empty),
                            style = MaterialTheme.typography.bodyLarge,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SearchTopBar(
    modifier: Modifier = Modifier,
    keyword: String,
    onKeywordChange: (String) -> Unit,
    onKeywordSubmit: (String) -> Unit = {},
    onBack: () -> Unit = {},
    focusRequester: FocusRequester? = null,
    borderless: Boolean = false,
    transparentContainer: Boolean = false,
) {
    M3ESearchField(
        keyword = keyword,
        onKeywordChange = onKeywordChange,
        modifier = modifier.fillMaxWidth(),
        onKeywordSubmit = onKeywordSubmit,
        onBack = onBack,
        focusRequester = focusRequester,
        containerColor = if (transparentContainer) Color.Transparent else MaterialTheme.colorScheme.surfaceContainerHigh,
        border = if (borderless) null else androidx.compose.foundation.BorderStroke(
            0.5.dp,
            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.32f),
        ),
        shadowElevation = 0.dp,
        placeholder = {
            Text(
                text = stringResource(id = R.string.hint_search),
                style = MaterialTheme.typography.bodyMedium,
            )
        },
    )
}

@Preview("SearchHistoryList")
@Composable
private fun PreviewSearchHistoryList() {
    TiebaLiteTheme {
        var expanded by remember { mutableStateOf(false) }
        SearchHistoryList(
            history = (0..20).map { if (it % 2 == 0) "记录$it" else "搜索记录$it" },
            onHistoryClick = {},
            expanded = { expanded },
            onToggleExpand = { expanded = !expanded },
        )
    }
}
