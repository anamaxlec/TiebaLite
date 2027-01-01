package com.huanchengfly.tieba.post.ui.page.main.home

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.spring
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.snapshotFlow
import com.huanchengfly.tieba.post.core.designsystem.component.rememberM3EReduceMotion
import com.huanchengfly.tieba.post.core.designsystem.theme.m3eFloatingContainer
import com.huanchengfly.tieba.post.core.ui.animation.HeroTransitionKeys
import com.huanchengfly.tieba.post.core.ui.animation.LocalFeedHeroScope
import com.huanchengfly.tieba.post.core.ui.animation.LocalHeroTransitionCoordinator
import com.huanchengfly.tieba.post.core.ui.util.m3eSmoothScrollToTop
import com.huanchengfly.tieba.post.ui.sharedForumAvatar
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.roundToInt
import kotlin.math.sin
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.staggeredgrid.LazyStaggeredGridState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerDefaults
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.arch.GlobalEvent
import com.huanchengfly.tieba.post.arch.emitGlobalEvent
import com.huanchengfly.tieba.post.core.designsystem.component.LocalM3EFloatingDockClearance
import com.huanchengfly.tieba.post.core.designsystem.component.LocalM3EFloatingDockState
import com.huanchengfly.tieba.post.core.designsystem.theme.m3ePageCanvas
import com.huanchengfly.tieba.post.core.designsystem.util.isDarkScheme
import com.huanchengfly.tieba.post.ui.models.LikedForum
import com.huanchengfly.tieba.post.ui.page.Destination
import com.huanchengfly.tieba.post.ui.page.main.MainDestination
import com.huanchengfly.tieba.post.ui.page.main.explore.ThreadClickListeners
import com.huanchengfly.tieba.post.ui.page.main.explore.concern.ConcernPage
import com.huanchengfly.tieba.post.ui.page.main.explore.createThreadClickListeners
import com.huanchengfly.tieba.post.ui.page.main.explore.hot.HotPage
import com.huanchengfly.tieba.post.ui.page.main.explore.personalized.PersonalizedPage
import com.huanchengfly.tieba.post.ui.widgets.compose.Avatar
import com.huanchengfly.tieba.post.utils.ColorUtils
import com.huanchengfly.tieba.post.utils.LocalAccount
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

enum class AggregateTab(val labelRes: Int) {
    Aggregate(R.string.title_aggregate),
    Concern(R.string.title_concern),
    Hot(R.string.title_hot),
}

private const val TabStripHeightDp = 50f
private const val MaxFlowPinnedPills = 24
private const val InitialPillsHeightEstimateDp = 164f

/**
 * Pure persistence helper for [AggregateHomePage] staggered-grid scroll positions across Nav3
 * push/pop (`rememberSaveableStateHolderNavEntryDecorator`). Kept unit-testable without Compose.
 */
internal object HomeScrollPersistence {
    fun encodePositions(positions: List<Pair<Int, Int>>): List<Int> = buildList(positions.size * 2) {
        positions.forEach { (index, offset) ->
            add(index.coerceAtLeast(0))
            add(offset.coerceAtLeast(0))
        }
    }

    fun decodePositions(raw: List<Int>, expectedSize: Int): List<Pair<Int, Int>> =
        List(expectedSize) { i ->
            val base = i * 2
            val index = raw.getOrElse(base) { 0 }.coerceAtLeast(0)
            val offset = raw.getOrElse(base + 1) { 0 }.coerceAtLeast(0)
            index to offset
        }

    fun resolveRestoredCollapseFraction(
        savedFraction: Float,
        firstVisibleItemIndex: Int,
        firstVisibleItemScrollOffset: Int,
    ): Float = if (firstVisibleItemIndex > 0 || firstVisibleItemScrollOffset > 0) {
        1f
    } else {
        savedFraction.coerceIn(0f, 1f)
    }

    fun pagerGridStatesSaver(size: Int): Saver<List<LazyStaggeredGridState>, Any> =
        listSaver<List<LazyStaggeredGridState>, Int>(
            save = { states ->
                encodePositions(states.map { it.firstVisibleItemIndex to it.firstVisibleItemScrollOffset })
            },
            restore = { raw ->
                decodePositions(raw, size).map { (index, offset) ->
                    LazyStaggeredGridState(
                        initialFirstVisibleItemIndex = index,
                        initialFirstVisibleItemOffset = offset,
                    )
                }
            },
        )
}

@Composable
private fun rememberPagerStaggeredGridStates(size: Int): List<LazyStaggeredGridState> =
    rememberSaveable(size, saver = HomeScrollPersistence.pagerGridStatesSaver(size)) {
        List(size) { LazyStaggeredGridState() }
    }

/**
 * Tab 1 — Aggregate home with unified `m3ePageCanvas` top surface and top-anchored M3E motion.
 *
 * The status bar area, pinned "常看贴吧" pill tray, and 3-tab strip (聚合 / 关注 / 热榜) all share
 * the exact same [m3ePageCanvas] background so there is zero horizontal color seam in either
 * expanded or sticky states. Pills perform a staggered depth micro-scale + upward lift fade as
 * the sheet closes, and re-expand with an expressive spring ONLY when the active feed returns
 * to its absolute top (`!canScrollBackward`).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AggregateHomePage(
    onForumClicked: (LikedForum, transitionKey: String) -> Unit,
    onNavigate: (Destination) -> Unit,
    onGoToForums: () -> Unit,
    onLoginClicked: () -> Unit,
    onSearchClicked: () -> Unit = {},
    modifier: Modifier = Modifier,
    viewModel: HomeAggregateViewModel = hiltViewModel(),
) {
    val loggedIn = LocalAccount.current != null
    val context = androidx.compose.ui.platform.LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val canvasColor = MaterialTheme.colorScheme.m3ePageCanvas
    val dockState = LocalM3EFloatingDockState.current
    val dockClearance = LocalM3EFloatingDockClearance.current
    val refreshRequests = remember { MutableSharedFlow<Unit>(extraBufferCapacity = 1) }

    val pinnedForumsOrNull by viewModel.pinnedForums.collectAsStateWithLifecycle()
    val pinnedForums = pinnedForumsOrNull.orEmpty()
    val suggestedForums by viewModel.suggestedForums.collectAsStateWithLifecycle()
    val recentForums by viewModel.recentForums.collectAsStateWithLifecycle()

    val tabs = AggregateTab.entries
    // 聚合 is always index 0 and the initial page for both guests and logged-in users.
    val defaultTab = 0
    val pagerState = rememberPagerState(initialPage = defaultTab, pageCount = { tabs.size })

    var defaultTabResolved by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(loggedIn, defaultTabResolved) {
        if (!defaultTabResolved) {
            defaultTabResolved = true
            if (pagerState.currentPage != defaultTab && !pagerState.isScrollInProgress) {
                pagerState.scrollToPage(defaultTab)
            }
        }
    }

    val gridStates = rememberPagerStaggeredGridStates(tabs.size)

    val density = LocalDensity.current
    val initialPillsHeightPx = with(density) { InitialPillsHeightEstimateDp.dp.toPx() }
    var measuredPillsHeightPx by rememberSaveable { mutableFloatStateOf(0f) }
    val fullPillsHeightPx by remember {
        derivedStateOf { measuredPillsHeightPx.takeIf { it > 0f } ?: initialPillsHeightPx }
    }
    val reduceMotion = rememberM3EReduceMotion()

    // 0f = fully expanded (at top), 1f = fully covered by the foreground Material sheet.
    // Persisted via rememberSaveable (and initialized from restored grid scroll offset on first
    // composition only) so returning from ThreadPage keeps pills collapsed without ever teleporting
    // visiblePills to 0 on the first pixel of a live scroll gesture.
    var collapseFraction by rememberSaveable {
        val initialGrid = gridStates[pagerState.currentPage.coerceIn(0, gridStates.lastIndex)]
        mutableFloatStateOf(
            HomeScrollPersistence.resolveRestoredCollapseFraction(
                savedFraction = 0f,
                firstVisibleItemIndex = initialGrid.firstVisibleItemIndex,
                firstVisibleItemScrollOffset = initialGrid.firstVisibleItemScrollOffset,
            ),
        )
    }
    var settleJob by remember { mutableStateOf<Job?>(null) }
    val collapseSpring = remember {
        spring<Float>(dampingRatio = 0.78f, stiffness = 420f, visibilityThreshold = 0.001f)
    }
    val currentPageGridState: () -> LazyStaggeredGridState = {
        gridStates[pagerState.currentPage.coerceIn(0, gridStates.lastIndex)]
    }
    val atListTop: () -> Boolean = {
        val state = currentPageGridState()
        !state.canScrollBackward &&
            state.firstVisibleItemIndex == 0 &&
            state.firstVisibleItemScrollOffset == 0
    }

    fun settleCollapseTo(target: Float, immediate: Boolean = false) {
        settleJob?.cancel()
        settleJob = coroutineScope.launch {
            if (immediate || reduceMotion) {
                collapseFraction = target
            } else {
                animate(
                    initialValue = collapseFraction,
                    targetValue = target,
                    animationSpec = collapseSpring,
                ) { value, _ ->
                    collapseFraction = value.coerceIn(0f, 1f)
                }
                collapseFraction = target
            }
        }
    }

    val collapseConnection = remember(fullPillsHeightPx) {
        object : NestedScrollConnection {
            override fun onPreScroll(
                available: androidx.compose.ui.geometry.Offset,
                source: NestedScrollSource,
            ): androidx.compose.ui.geometry.Offset {
                val dy = available.y
                if (dy == 0f || fullPillsHeightPx <= 0f) return androidx.compose.ui.geometry.Offset.Zero

                return when {
                    // Finger pushes feed up (dy < 0): consume only the vertical delta needed to
                    // fold the pill backdrop 1:1 under the Material sheet before the list scrolls.
                    dy < 0f && collapseFraction < 1f -> {
                        settleJob?.cancel()
                        val previous = collapseFraction
                        val next = (previous - dy / fullPillsHeightPx).coerceIn(0f, 1f)
                        collapseFraction = next
                        val consumedY = -((next - previous) * fullPillsHeightPx)
                        androidx.compose.ui.geometry.Offset(0f, consumedY)
                    }

                    // Finger pulls down (dy > 0): ONLY expand the top-anchored pill zone when the
                    // active feed is truly at its absolute top AND pills are partially/fully collapsed.
                    // Consuming the expansion delta prevents PullToRefresh from firing prematurely;
                    // once collapseFraction == 0f, returns Zero so PullToRefresh gets 100% of pull.
                    dy > 0f && atListTop() && collapseFraction > 0f -> {
                        settleJob?.cancel()
                        val previous = collapseFraction
                        val next = (previous - dy / fullPillsHeightPx).coerceIn(0f, 1f)
                        collapseFraction = next
                        val consumedY = -((next - previous) * fullPillsHeightPx)
                        androidx.compose.ui.geometry.Offset(0f, consumedY)
                    }

                    else -> androidx.compose.ui.geometry.Offset.Zero
                }
            }

            override fun onPostScroll(
                consumed: androidx.compose.ui.geometry.Offset,
                available: androidx.compose.ui.geometry.Offset,
                source: NestedScrollSource,
            ): androidx.compose.ui.geometry.Offset {
                // Continuous upward scroll reaching the absolute top: smoothly pull the pinned
                // pill tray back out in the same gesture using leftover downward overscroll delta.
                val dy = available.y
                if (
                    source == NestedScrollSource.UserInput &&
                    dy > 0f &&
                    collapseFraction > 0f &&
                    fullPillsHeightPx > 0f &&
                    atListTop()
                ) {
                    settleJob?.cancel()
                    val previous = collapseFraction
                    val next = (previous - dy / fullPillsHeightPx).coerceIn(0f, 1f)
                    collapseFraction = next
                    val consumedY = -((next - previous) * fullPillsHeightPx)
                    return androidx.compose.ui.geometry.Offset(0f, consumedY)
                }
                return androidx.compose.ui.geometry.Offset.Zero
            }

            override suspend fun onPreFling(
                available: androidx.compose.ui.unit.Velocity,
            ): androidx.compose.ui.unit.Velocity {
                val f = collapseFraction
                if (f <= 0f || f >= 1f) return androidx.compose.ui.unit.Velocity.Zero
                val target = when {
                    !atListTop() -> 1f
                    available.y < -120f -> 1f
                    available.y > 120f -> 0f
                    else -> if (f < 0.5f) 0f else 1f
                }
                settleCollapseTo(target)
                return androidx.compose.ui.unit.Velocity.Zero
            }
        }
    }

    // Safety guard: once scrolling settles (never fighting an active drag), ensure pills stay
    // tucked if the feed is scrolled away, and guarantee the floating dock is visible at top.
    LaunchedEffect(gridStates, pagerState) {
        snapshotFlow {
            val state = currentPageGridState()
            val scrolledAway = state.canScrollBackward || state.firstVisibleItemIndex > 0 ||
                state.firstVisibleItemScrollOffset > 0
            listOf(scrolledAway, state.isScrollInProgress, collapseFraction, reduceMotion)
        }.collect { values ->
            val scrolledAway = values[0] as Boolean
            val isScrolling = values[1] as Boolean
            val fraction = values[2] as Float
            val noMotion = values[3] as Boolean
            if (!isScrolling && scrolledAway && fraction < 1f) {
                settleCollapseTo(1f, immediate = noMotion)
            } else if (!scrolledAway && fraction <= 0.001f) {
                // Guarantee the floating dock is always visible when resting at the absolute top of Home.
                dockState?.show()
            } else if (!isScrolling && noMotion) {
                collapseFraction = if (atListTop()) 0f else 1f
            }
        }
    }

    val scrollHomeToTop: () -> Unit = {
        dockState?.show()
        settleJob?.cancel()
        coroutineScope.launch {
            gridStates.getOrNull(pagerState.currentPage)?.let { state ->
                if (state.canScrollBackward || state.firstVisibleItemIndex != 0 || state.firstVisibleItemScrollOffset != 0) {
                    state.m3eSmoothScrollToTop(reduceMotion = reduceMotion)
                }
            }
            settleCollapseTo(0f)
        }
    }

    // Reselect handling: smoothly scroll active feed to top and restore the pill layer once at top.
    com.huanchengfly.tieba.post.arch.onGlobalEvent<GlobalEvent.ScrollToTop>(
        coroutineScope,
        filter = { it.tag is MainDestination.Home },
    ) {
        scrollHomeToTop()
    }

    // Double-tap Home: scroll to top + refresh the currently active Home tab content.
    com.huanchengfly.tieba.post.arch.onGlobalEvent<GlobalEvent.DoubleTapRefresh>(
        coroutineScope,
        filter = { it.tag is MainDestination.Home },
    ) {
        scrollHomeToTop()
        refreshRequests.tryEmit(Unit)
    }

    val heroCoordinator = LocalHeroTransitionCoordinator.current
    val imageLoadType = com.huanchengfly.tieba.post.core.ui.context.LocalHabitSettings.current.imageLoadType
    val tabClickListeners = remember(onNavigate, heroCoordinator, imageLoadType) {
        tabs.associateWith { tab ->
            createThreadClickListeners(
                onNavigate = onNavigate,
                heroScope = "home_${tab.name.lowercase()}",
                heroCoordinator = heroCoordinator,
                context = context,
                imageLoadTypeProvider = { imageLoadType },
            )
        }
    }

    // Unified canvas across status bar, pinned pill tray, tab strip, and feed container:
    // guarantees zero color banding in both expanded and sticky states.
    val uniformCanvasColor = MaterialTheme.colorScheme.m3ePageCanvas
    val statusBarTopPx = with(density) { WindowInsets.statusBars.getTop(this) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(uniformCanvasColor)
            .nestedScroll(collapseConnection),
    ) {
        CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onSurface) {
        ProvideTextStyle(
            value = LocalTextStyle.current.copy(color = MaterialTheme.colorScheme.onSurface),
        ) {
        // 1. Stationary top-anchored pill tray sharing exact m3ePageCanvas with status bar & tabs.
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .background(uniformCanvasColor),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .layout { measurable, constraints ->
                        val placeable = measurable.measure(constraints.copy(minHeight = 0))
                        val height = placeable.height
                        if (height > 0) measuredPillsHeightPx = height.toFloat()
                        layout(constraints.maxWidth, height) {
                            placeable.placeRelative(0, 0)
                        }
                    },
            ) {
                PinnedPillFlowRow(
                    loggedIn = loggedIn,
                    pinnedForums = pinnedForums,
                    recentForums = recentForums,
                    suggestedForums = suggestedForums,
                    collapseFraction = { collapseFraction },
                    reduceMotion = reduceMotion,
                    modifier = Modifier
                        .fillMaxWidth()
                        .onSizeChanged { size ->
                            if (size.height > 0) measuredPillsHeightPx = size.height.toFloat()
                        },
                    onForumClick = onForumClicked,
                    onGuideClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.KeyboardTap)
                        onGoToForums()
                    },
                    onLoginClick = onLoginClicked,
                )
            }
        }

        // 2. Foreground feed container: [聚合 / 关注 / 热榜] + pager on the exact same
        //    m3ePageCanvas color. Placement via layout{} keeps hit-testing 1:1 every frame.
        //    Background stays on the inner Column so it starts at sheetTop (never covers pills #1).
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .layout { measurable, constraints ->
                    val fullPills = measuredPillsHeightPx.roundToInt()
                    val visiblePills = (fullPills * (1f - collapseFraction.coerceIn(0f, 1f)))
                        .roundToInt()
                        .coerceIn(0, fullPills)
                    val sheetTop = statusBarTopPx + visiblePills
                    val sheetHeight = (constraints.maxHeight - sheetTop).coerceAtLeast(0)
                    val placeable = measurable.measure(
                        constraints.copy(minHeight = sheetHeight, maxHeight = sheetHeight)
                    )
                    layout(constraints.maxWidth, constraints.maxHeight) {
                        placeable.placeRelative(0, sheetTop)
                    }
                },
        ) {
            Column(modifier = Modifier.fillMaxSize().background(uniformCanvasColor)) {
                AggregateTracklessTabs(
                    tabs = tabs,
                    pagerState = pagerState,
                    reduceMotion = reduceMotion,
                    onSelect = { index ->
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        coroutineScope.launch {
                            pagerState.animateScrollToPage(index)
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(TabStripHeightDp.dp)
                        .background(uniformCanvasColor),
                )

                HorizontalPager(
                    state = pagerState,
                    key = { tabs[it].name },
                    verticalAlignment = Alignment.Top,
                    beyondViewportPageCount = 0,
                    flingBehavior = PagerDefaults.flingBehavior(pagerState, snapPositionalThreshold = 0.75f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .background(uniformCanvasColor),
                ) { index ->
                    val listContentPadding = PaddingValues(bottom = dockClearance + 8.dp)
                    val gridState = gridStates[index]
                    val currentTab = tabs[index]
                    val tabHeroScope = "home_${currentTab.name.lowercase()}"
                    val threadClickListeners = tabClickListeners[currentTab]
                        ?: createThreadClickListeners(onNavigate, tabHeroScope, heroCoordinator, context)

                    CompositionLocalProvider(LocalFeedHeroScope provides tabHeroScope) {
                    when (currentTab) {
                        AggregateTab.Concern -> {
                            if (loggedIn) {
                                ConcernPage(
                                    contentPadding = listContentPadding,
                                    threadClickListeners = threadClickListeners,
                                    gridState = gridState,
                                    onHideFab = {},
                                    refreshRequests = refreshRequests,
                                    isRefreshTarget = pagerState.currentPage == index,
                                )
                            } else {
                                GuestPromptFeedState(
                                    contentPadding = listContentPadding,
                                    onAction = onLoginClicked,
                                )
                            }
                        }

                        AggregateTab.Aggregate -> AggregateFeedPage(
                            contentPadding = listContentPadding,
                            threadClickListeners = threadClickListeners,
                            gridState = gridState,
                            onGoToForums = onGoToForums,
                            onSearchClicked = onSearchClicked,
                            onLoginClicked = onLoginClicked,
                            refreshRequests = refreshRequests,
                            isRefreshTarget = pagerState.currentPage == index,
                        )

                        AggregateTab.Hot -> HotPage(
                            contentPadding = listContentPadding,
                            gridState = gridState,
                            threadClickListeners = threadClickListeners,
                            onNavigateHotTopic = { topic -> onNavigate(topic) },
                            onHideFab = {},
                            refreshRequests = refreshRequests,
                            isRefreshTarget = pagerState.currentPage == index,
                        )
                    }
                    }
                }
            }
        }
        }
        }
    }
}

/**
 * Applies staggered depth micro-scale + upward lift fade per pill index purely in `graphicsLayer`
 * (zero recomposition, 120Hz). Degrades to a clean uniform fade when [reduceMotion] is enabled.
 */
private fun Modifier.staggeredPillCollapse(
    index: Int,
    collapseFraction: () -> Float,
    reduceMotion: Boolean,
): Modifier = graphicsLayer {
    val p = collapseFraction().coerceIn(0f, 1f)
    if (reduceMotion) {
        alpha = (1f - p).coerceIn(0f, 1f)
        scaleX = 1f
        scaleY = 1f
        translationY = 0f
    } else {
        // Wave phase across first 9 pills so each pill cascades in/out with subtle depth.
        val stagger = index.coerceAtMost(8) * 0.045f
        val localP = ((p - stagger) / (1f - stagger).coerceAtLeast(0.2f)).coerceIn(0f, 1f)
        val eased = localP * localP * (3f - 2f * localP)
        val s = lerp(1f, 0.86f, eased)
        scaleX = s
        scaleY = s
        translationY = -eased * 14.dp.toPx()
        alpha = (1f - eased * 1.18f).coerceIn(0f, 1f)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PinnedPillFlowRow(
    loggedIn: Boolean,
    pinnedForums: List<LikedForum>,
    recentForums: List<LikedForum>,
    suggestedForums: List<LikedForum>,
    collapseFraction: () -> Float,
    reduceMotion: Boolean,
    modifier: Modifier = Modifier,
    onForumClick: (LikedForum, transitionKey: String) -> Unit,
    onGuideClick: () -> Unit,
    onLoginClick: () -> Unit,
) {
    val heroCoordinator = LocalHeroTransitionCoordinator.current
    FlowRow(
        modifier = modifier
            .padding(horizontal = 14.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        val displayForums = when {
            pinnedForums.isNotEmpty() -> pinnedForums.take(MaxFlowPinnedPills)
            recentForums.isNotEmpty() -> recentForums.take(8)
            else -> emptyList()
        }

        when {
            displayForums.isNotEmpty() -> {
                displayForums.forEachIndexed { index, forum ->
                    val transitionKey = HeroTransitionKeys.pinnedForum(forum.id, forum.name)
                    PinnedForumPill(
                        forum = forum,
                        transitionKey = transitionKey,
                        modifier = Modifier.staggeredPillCollapse(index, collapseFraction, reduceMotion),
                        onClick = {
                            heroCoordinator?.activateForum(transitionKey)
                            onForumClick(forum, transitionKey)
                        },
                    )
                }
            }

            !loggedIn -> GuestLoginPill(
                modifier = Modifier.staggeredPillCollapse(0, collapseFraction, reduceMotion),
                onClick = onLoginClick,
            )

            else -> {
                PinnedGuidePill(
                    modifier = Modifier.staggeredPillCollapse(0, collapseFraction, reduceMotion),
                    onClick = onGuideClick,
                )
                suggestedForums.take(5).forEachIndexed { index, forum ->
                    val transitionKey = HeroTransitionKeys.pinnedForum(forum.id, forum.name)
                    PinnedForumPill(
                        forum = forum,
                        transitionKey = transitionKey,
                        modifier = Modifier.staggeredPillCollapse(index + 1, collapseFraction, reduceMotion),
                        onClick = {
                            heroCoordinator?.activateForum(transitionKey)
                            onForumClick(forum, transitionKey)
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun GuestLoginPill(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = MaterialTheme.colorScheme.m3eFloatingContainer,
        shadowElevation = 0.dp,
        border = null,
        modifier = modifier.height(42.dp),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.Person,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
                tint = MaterialTheme.colorScheme.primary,
            )
            Text(
                text = stringResource(R.string.tip_login_for_pin),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

@Composable
private fun PinnedGuidePill(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = MaterialTheme.colorScheme.secondaryContainer,
        shadowElevation = 0.dp,
        border = null,
        modifier = modifier.height(42.dp),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                imageVector = Icons.Outlined.PushPin,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
                tint = MaterialTheme.colorScheme.onSecondaryContainer,
            )
            Text(
                text = stringResource(R.string.tip_pin_forums_guide),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
            )
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
                tint = MaterialTheme.colorScheme.onSecondaryContainer,
            )
        }
    }
}

@Composable
private fun PinnedForumPill(
    forum: LikedForum,
    transitionKey: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val levelNum = remember(forum.level) { forum.level.filter { it.isDigit() }.toIntOrNull() ?: 1 }
    val isDark = MaterialTheme.colorScheme.isDarkScheme
    val (levelBg, levelFg) = when (levelNum) {
        in 1..4 -> MaterialTheme.colorScheme.secondaryContainer to MaterialTheme.colorScheme.onSecondaryContainer
        in 5..8 -> MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.onPrimaryContainer
        in 9..11 -> MaterialTheme.colorScheme.tertiaryContainer to MaterialTheme.colorScheme.onTertiaryContainer
        else -> {
            if (isDark) Color(0xFF4A3508) to Color(0xFFF5D17A)
            else Color(0xFFF7E3B5) to Color(0xFF5C4100)
        }
    }

    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = MaterialTheme.colorScheme.m3eFloatingContainer,
        shadowElevation = 0.dp,
        border = null,
        modifier = modifier.height(42.dp),
    ) {
        Row(
            modifier = Modifier.padding(start = 8.dp, end = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Avatar(
                data = forum.avatar,
                size = 24.dp,
                modifier = Modifier.sharedForumAvatar(transitionKey),
            )
            Text(
                text = forum.name,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.widthIn(max = 116.dp),
            )
            if (forum.level.any { it.isDigit() }) {
            Surface(
                shape = CircleShape,
                color = levelBg,
                shadowElevation = 0.dp,
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                ) {
                    Text(
                        text = forum.level.ifBlank { "Lv.$levelNum" },
                        style = MaterialTheme.typography.labelSmall,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = levelFg,
                        maxLines = 1,
                    )
                }
            }
            }
        }
    }
}

/**
 * Trackless M3E tab row for Aggregate Home — elastic jelly capsule indicator tracking
 * [HorizontalPager] offset strictly in `graphicsLayer` (120Hz zero recomposition).
 */
@Composable
private fun AggregateTracklessTabs(
    tabs: List<AggregateTab>,
    pagerState: androidx.compose.foundation.pager.PagerState,
    reduceMotion: Boolean,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    BoxWithConstraints(modifier = modifier) {
        val count = tabs.size
        val slotWidth = maxWidth / count
        val density = LocalDensity.current
        val slotWidthPx = with(density) { slotWidth.toPx() }
        val maxPage = (count - 1).toFloat().coerceAtLeast(0f)

        Box(
            modifier = Modifier
                .width(slotWidth)
                .fillMaxHeight()
                .graphicsLayer {
                    val pagePosition = (pagerState.currentPage + pagerState.currentPageOffsetFraction)
                        .coerceIn(0f, maxPage)
                    translationX = pagePosition * slotWidthPx
                    if (!reduceMotion) {
                        val frac = pagePosition - floor(pagePosition)
                        val travel = sin(frac * PI).toFloat()
                        scaleX = 1f + 0.16f * travel
                        scaleY = 1f - 0.08f * travel
                    }
                }
                .padding(horizontal = 10.dp, vertical = 5.dp)
                .clip(CircleShape)
                .background(
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.86f),
                    shape = CircleShape,
                ),
        )

        Row(
            modifier = Modifier.fillMaxSize().selectableGroup(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            tabs.forEachIndexed { index, tab ->
                val selected by remember(pagerState, index) {
                    derivedStateOf { pagerState.currentPage == index }
                }
                val textColor by animateColorAsState(
                    targetValue = if (selected) {
                        MaterialTheme.colorScheme.onSecondaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
                    label = "AggregateTabColor",
                )
                val interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(CircleShape)
                        .selectable(
                            selected = selected,
                            onClick = { onSelect(index) },
                            role = Role.Tab,
                            interactionSource = interactionSource,
                            indication = null,
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = stringResource(tab.labelRes),
                        style = MaterialTheme.typography.titleSmall,
                        fontSize = 15.sp,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                        color = textColor,
                        maxLines = 1,
                        modifier = Modifier.graphicsLayer {
                            if (!reduceMotion) {
                                val pagePos = (pagerState.currentPage + pagerState.currentPageOffsetFraction)
                                    .coerceIn(0f, maxPage)
                                val proximity = (1f - abs(pagePos - index)).coerceIn(0f, 1f)
                                val s = lerp(0.96f, 1.04f, proximity)
                                scaleX = s
                                scaleY = s
                            }
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun GuestPromptFeedState(
    contentPadding: PaddingValues,
    onAction: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(contentPadding)
            .padding(horizontal = 24.dp, vertical = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            text = stringResource(R.string.title_not_logged_in),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
        )
        Spacer(modifier = Modifier.height(16.dp))
        Surface(
            onClick = onAction,
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        ) {
            Text(
                text = stringResource(R.string.button_login),
                style = MaterialTheme.typography.labelLarge,
                modifier = Modifier.padding(horizontal = 28.dp, vertical = 10.dp),
            )
        }
    }
}
