package com.huanchengfly.tieba.post.ui.page.main.explore

import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedContentScope
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.ScrollableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.staggeredgrid.rememberLazyStaggeredGridState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerDefaults
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.FabPosition
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.surfaceColorAtElevation
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.arch.GlobalEvent
import com.huanchengfly.tieba.post.arch.emitGlobalEvent
import com.huanchengfly.tieba.post.arch.isScrolling
import com.huanchengfly.tieba.post.arch.onGlobalEvent
import com.huanchengfly.tieba.post.core.designsystem.component.navigationsuite.LocalNavSuiteScaffoldState
import com.huanchengfly.tieba.post.core.designsystem.theme.M3ERadius
import com.huanchengfly.tieba.post.core.designsystem.theme.m3eCardContainer
import com.huanchengfly.tieba.post.core.ui.component.M3EConnectedButtonGroup
import com.huanchengfly.tieba.post.core.ui.component.M3EConnectedOption
import com.huanchengfly.tieba.post.core.designsystem.component.navigationsuite.TbNavigationSuiteType
import com.huanchengfly.tieba.post.core.designsystem.component.navigationsuite.TbNavigationSuiteType.Companion.isFloatingNavigationBar
import com.huanchengfly.tieba.post.core.designsystem.component.navigationsuite.TbNavigationSuiteType.Companion.isNavigationBar
import com.huanchengfly.tieba.post.core.designsystem.util.isTranslucent
import com.huanchengfly.tieba.post.core.navigation.Navigator
import com.huanchengfly.tieba.post.core.network.model.protos.OriginThreadInfo
import com.huanchengfly.tieba.post.core.ui.animation.HeroTransitionCoordinator
import com.huanchengfly.tieba.post.core.ui.animation.HeroTransitionKeys
import com.huanchengfly.tieba.post.core.ui.animation.LocalFeedHeroScope
import com.huanchengfly.tieba.post.core.ui.animation.LocalHeroTransitionCoordinator
import com.huanchengfly.tieba.post.core.ui.animation.LocalSharedTransitionScope
import com.huanchengfly.tieba.post.core.ui.component.ActionItem
import com.huanchengfly.tieba.post.core.ui.layout.isWindowHeightCompact
import com.huanchengfly.tieba.post.core.ui.modifier.withNonNull
import com.huanchengfly.tieba.post.core.ui.util.toastShort
import com.huanchengfly.tieba.post.ui.models.ThreadItem
import com.huanchengfly.tieba.post.ui.models.explore.ExploreType
import com.huanchengfly.tieba.post.ui.page.Destination
import com.huanchengfly.tieba.post.ui.page.ThreadPreview
import com.huanchengfly.tieba.post.utils.DateTimeUtils
import com.huanchengfly.tieba.post.ui.page.main.MainDestination
import com.huanchengfly.tieba.post.ui.page.main.OnMainNavigationScrollTopEvent
import com.huanchengfly.tieba.post.ui.page.main.bottomNavigationPlaceholder
import com.huanchengfly.tieba.post.ui.page.main.explore.concern.ConcernPage
import com.huanchengfly.tieba.post.ui.page.main.explore.hot.HotPage
import com.huanchengfly.tieba.post.ui.page.main.explore.personalized.PersonalizedPage
import com.huanchengfly.tieba.post.ui.page.thread.ThreadLikeUiEvent
import com.huanchengfly.tieba.post.ui.utils.rememberScrollOrientationConnection
import com.huanchengfly.tieba.post.ui.widgets.compose.DefaultBackToTopFAB
import com.huanchengfly.tieba.post.ui.widgets.compose.LocalHazeState
import com.huanchengfly.tieba.post.ui.widgets.compose.MyScaffold
import com.huanchengfly.tieba.post.ui.widgets.compose.TbHazeState
import com.huanchengfly.tieba.post.ui.widgets.compose.TopAppBarPaged
import com.huanchengfly.tieba.post.ui.widgets.compose.hazeSource
import com.huanchengfly.tieba.post.utils.BooleanBitSet
import kotlinx.coroutines.launch
import kotlin.math.abs

private val ExploreType.title: Int
    @StringRes get() = when(this) {
        ExploreType.CONCERN -> R.string.title_concern
        ExploreType.PERSONALIZED -> R.string.title_personalized
        ExploreType.HOT -> R.string.title_hot
    }

/**
 * Common [ThreadItem] onClick listeners for [ConcernPage], [PersonalizedPage] and [HotPage]
 * */
@Immutable
class ThreadClickListeners(
    val onClicked: (ThreadItem) -> Unit,
    val onReplyClicked: (ThreadItem) -> Unit,
    val onAuthorClicked: (ThreadItem) -> Unit,
    val onForumClicked: (ThreadItem) -> Unit,
    val onOriginThreadClicked: (OriginThreadInfo) -> Unit,
    val onNavigateHotTopicList: () -> Unit // Not a thread click listener, place here just for convenience
)

fun createThreadClickListeners(
    onNavigate: (Destination) -> Unit,
    heroScope: String = "feed",
    heroCoordinator: HeroTransitionCoordinator? = null,
    context: android.content.Context? = null,
    imageLoadTypeProvider: () -> Int = { 0 },
) = ThreadClickListeners(
    onClicked = { thread ->
        val (forumId, _, _) = thread.simpleForum
        val cardKey = HeroTransitionKeys.threadCardContainer(thread.id)
        val avatarKey = HeroTransitionKeys.threadCardAvatar(cardKey)
        heroCoordinator?.activateThread(cardKey, avatarKey)
        val preview = ThreadPreview.fromThread(
            thread = thread,
            replyTime = context?.let { DateTimeUtils.getRelativeTimeString(it, thread.lastTimeMill) },
            cardKey = cardKey,
            imageLoadType = imageLoadTypeProvider(),
        )
        onNavigate(
            Destination.Thread(
                threadId = thread.id,
                forumId = forumId,
                preview = preview,
            )
        )
    },
    onReplyClicked = { thread ->
        val (forumId, _, _) = thread.simpleForum
        onNavigate(Destination.Thread(threadId = thread.id, forumId, scrollToReply = true))
    },
    onAuthorClicked = { thread ->
        val transitionKey = HeroTransitionKeys.feedUser(heroScope, thread.id, thread.author.id)
        heroCoordinator?.activateUser(transitionKey)
        val navKey = Destination.UserProfile(user = thread.author, transitionKey = transitionKey)
        onNavigate(navKey)
    },
    onForumClicked = { thread ->
        val (_, forumName, forumAvatar) = thread.simpleForum
        val transitionKey = HeroTransitionKeys.feedForum(heroScope, thread.id, forumName)
        heroCoordinator?.activateForum(transitionKey)
        onNavigate(Destination.Forum(forumName, forumAvatar, transitionKey))
    },
    onOriginThreadClicked = {
        val navKey = Destination.Thread(threadId = it.tid.toLong(), forumId = it.fid)
        onNavigate(navKey)
    },
    onNavigateHotTopicList = { onNavigate(Destination.HotTopicList) }
)

@Composable
private fun ExploreTabRow(
    modifier: Modifier = Modifier,
    pagerState: PagerState,
    pages: List<ExploreType>,
) {
    val coroutineScope = rememberCoroutineScope()
    val selectedIndex = pagerState.currentPage.coerceIn(0, pages.lastIndex)
    M3EConnectedButtonGroup(
        options = pages.map { type -> M3EConnectedOption(value = type, label = stringResource(id = type.title)) },
        selectedValue = pages[selectedIndex],
        onSelect = { target ->
            val index = pages.indexOf(target)
            if (index < 0 || index == pagerState.currentPage) return@M3EConnectedButtonGroup
            coroutineScope.launch {
                if (abs(pagerState.currentPage - index) > 1) {
                    pagerState.scrollToPage(index)
                } else {
                    pagerState.animateScrollToPage(index)
                }
            }
        },
        modifier = modifier.fillMaxWidth(),
        fillWidth = true,
    )
}

@Composable
fun AnimatedContentScope.ExplorePage(
    loggedIn: Boolean,
    navigator: Navigator,
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val navigationSuiteType = LocalNavSuiteScaffoldState.current.layoutType
    // Hide FAB on FloatingNavigationBarCompact
    val isFloatingNavBarCompat = navigationSuiteType === TbNavigationSuiteType.FloatingNavigationBarCompact
    val compactTopAppBar = isFloatingNavBarCompat || navigationSuiteType.isNavigationBar || isWindowHeightCompact()
    val hazeState = LocalHazeState.current
    val sharedTransitionScope = LocalSharedTransitionScope.current

    val pages = remember(loggedIn) {
        listOfNotNull(
            ExploreType.CONCERN.takeIf { loggedIn },
            ExploreType.PERSONALIZED,
            ExploreType.HOT
        )
    }
    val pagerState = rememberPagerState(initialPage = if (loggedIn) 1 else 0) { pages.size }
    val gridStates = MutableList(pages.size) {
        rememberLazyStaggeredGridState()
    }

    val scrollOrientationConnection = rememberScrollOrientationConnection()
    val scrollBehavior = if (hazeState != null) TopAppBarDefaults.pinnedScrollBehavior() else null

    // FAB visibility of each page
    var fabHideStates by remember(pages) { mutableStateOf(BooleanBitSet()) }

    val heroCoordinator = LocalHeroTransitionCoordinator.current
    val imageLoadType = com.huanchengfly.tieba.post.core.ui.context.LocalHabitSettings.current.imageLoadType
    val tabClickListeners = remember(navigator, heroCoordinator, pages, imageLoadType) {
        pages.associateWith { type ->
            createThreadClickListeners(
                onNavigate = navigator::navigate,
                heroScope = "explore_${type.name.lowercase()}",
                heroCoordinator = heroCoordinator,
                context = context,
                imageLoadTypeProvider = { imageLoadType },
            )
        }
    }

    // Like event from explorePages
    onGlobalEvent<ThreadLikeUiEvent>(coroutineScope) {
        context.toastShort(it.toMessage(context))
    }

    OnMainNavigationScrollTopEvent<MainDestination.Explore>(
        coroutineScope = coroutineScope,
        topAppBarState = scrollBehavior?.state,
        scrollableState = { gridStates.getOrNull(pagerState.currentPage) }
    )

    MyScaffold(
        useMD2Layout = hazeState == null,
        topBar = {
            TopAppBarPaged(
                modifier = Modifier
                    .topAppBarBlurEffect(
                        hazeState = hazeState,
                        blurEnabled = { !fabHideStates[pagerState.currentPage] || pagerState.isScrolling }
                    ),
                title = {
                    if (compactTopAppBar) {
                        ExploreTabRow(
                    modifier = Modifier.padding(end = 8.dp),
                    pagerState = pagerState,
                    pages = pages,
                )
                    } else {
                        Text(text = stringResource(R.string.title_explore))
                    }
                },
                actions = {},
                scrollBehavior = scrollBehavior,
                canScrollBackward = { // No transition running && canScrollBackward
                    sharedTransitionScope?.isTransitionActive != true && !transition.isRunning &&
                            gridStates[pagerState.currentPage].canScrollBackward
                }
            ) {
                if (!compactTopAppBar) {
                    ExploreTabRow(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp).padding(bottom = 4.dp),
                        pagerState = pagerState,
                        pages = pages,
                    )
                }
            }
        },
        bottomBar = bottomNavigationPlaceholder, // MainPage BottomNavBar placeholder
        bottomBarAtop = navigationSuiteType.isFloatingNavigationBar,
        floatingActionButton = {
            if (isFloatingNavBarCompat) return@MyScaffold
            // FAB visibility: scrolling forward, pager !scrolling, list !scrolling, not refreshing
            val visible by remember {
                derivedStateOf {
                    !transition.isRunning && scrollOrientationConnection.isScrollingForward &&
                            navigator.state.currentKey === MainDestination.Explore && // No FAB on list pane
                            !pagerState.isScrolling && !gridStates[pagerState.currentPage].isScrollInProgress &&
                            !fabHideStates[pagerState.currentPage]
                }
            }
            DefaultBackToTopFAB(visible = visible) {
                coroutineScope.emitGlobalEvent(GlobalEvent.ScrollToTop(MainDestination.Explore))
            }
        },
        floatingActionButtonPosition = if (isFloatingNavBarCompat) FabPosition.EndOverlay else FabPosition.End,
    ) { contentPadding ->
        Box(
            modifier = Modifier.hazeSource(hazeState?.state),
        ) {
            HorizontalPager(
                state = pagerState,
                key = { pages[it].title },
                modifier = Modifier
                    .fillMaxSize()
                    .nestedScroll(scrollOrientationConnection),
                verticalAlignment = Alignment.Top,
                flingBehavior = PagerDefaults.flingBehavior(pagerState, snapPositionalThreshold = 0.75f)
            ) { index ->
                // Attach ScrollBehavior connections
                val modifier = scrollBehavior?.let { Modifier.nestedScroll(it.nestedScrollConnection) } ?: Modifier
                val onHideFab: (Boolean) -> Unit = { hideFab ->
                    fabHideStates = fabHideStates.set(index, hideFab)
                }

                val currentType = pages[index]
                val tabHeroScope = "explore_${currentType.name.lowercase()}"
                val threadClickListeners = tabClickListeners[currentType]
                    ?: createThreadClickListeners(navigator::navigate, tabHeroScope, heroCoordinator, context)

                CompositionLocalProvider(LocalFeedHeroScope provides tabHeroScope) {
                when (currentType) {
                    ExploreType.CONCERN -> ConcernPage(
                        modifier = modifier,
                        contentPadding = contentPadding,
                        threadClickListeners = threadClickListeners,
                        gridState = gridStates[index],
                        onHideFab = onHideFab
                    )

                    ExploreType.PERSONALIZED -> PersonalizedPage(
                        modifier = modifier,
                        contentPadding = contentPadding,
                        threadClickListeners = threadClickListeners,
                        gridState = gridStates[index],
                        onHideFab = onHideFab
                    )

                    ExploreType.HOT -> HotPage(
                        modifier = modifier,
                        contentPadding = contentPadding,
                        gridState = gridStates[index],
                        threadClickListeners = threadClickListeners,
                        onNavigateHotTopic = { navigator.navigate(key = it) },
                        onHideFab = onHideFab,
                    )
                }
                }
            }
        }
    }
}

context(animatedContentScope: AnimatedContentScope)
fun Modifier.topAppBarBlurEffect(
    hazeState: TbHazeState?,
    blurEnabled: () -> Boolean,
): Modifier = this.withNonNull(hazeState) {
    Modifier.defaultHazeEffect {
        // Disable background blur when MainNavHost transition is running
        this.blurEnabled = !animatedContentScope.transition.isRunning && blurEnabled()
    }
}

fun exploreFeedItemShape(
    cardLayout: Boolean,
    position: com.huanchengfly.tieba.post.core.designsystem.theme.M3EGroupPosition = com.huanchengfly.tieba.post.core.designsystem.theme.M3EGroupPosition.Single,
): androidx.compose.ui.graphics.Shape = if (cardLayout) {
    RoundedCornerShape(M3ERadius.Medium)
} else {
    com.huanchengfly.tieba.post.core.designsystem.theme.m3eFeedItemShape(position)
}

/**
 * Layout-only outer modifier for feed items. The opaque card surface background is painted by
 * [com.huanchengfly.tieba.post.ui.widgets.compose.FeedCard] INSIDE its `sharedBounds` content so the
 * surface cannot be lost when the shared element layer detaches after a return transition.
 */
fun Modifier.exploreFeedItemModifier(
    cardLayout: Boolean,
    position: com.huanchengfly.tieba.post.core.designsystem.theme.M3EGroupPosition = com.huanchengfly.tieba.post.core.designsystem.theme.M3EGroupPosition.Single,
): Modifier = this

@Composable
fun LaunchedFabStateEffect(
    scrollableState: ScrollableState,
    onHideFab: (Boolean) -> Unit,
    isRefreshing: Boolean,
    isError: Boolean
) {
    val noScrollBackward = !scrollableState.canScrollBackward
    LaunchedEffect(noScrollBackward, onHideFab, isRefreshing, isError) {
        onHideFab(noScrollBackward || isRefreshing || isError)
    }
}
