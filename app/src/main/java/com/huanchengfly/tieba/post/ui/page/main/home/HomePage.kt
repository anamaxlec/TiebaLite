package com.huanchengfly.tieba.post.ui.page.main.home

import androidx.compose.animation.core.animate
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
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
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.rounded.Add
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
import androidx.compose.ui.draw.clipToBounds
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
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private enum class AggregateTab(val labelRes: Int) {
    Concern(R.string.title_concern),
    Personalized(R.string.title_personalized),
    Hot(R.string.title_hot),
}

private const val TabStripHeightDp = 50f
private const val MaxFlowPinnedPills = 24
private const val InitialPillsHeightEstimateDp = 150f

/**
 * Tab 1 — Re:Source-style aggregate home.
 *
 * Pinned "常看贴吧" pills wrap in a FlowRow above a trackless 3-tab feed (关注 / 推荐 / 热榜) with no
 * top app bar. Scrolling up collapses the FlowRow 1:1 by its measured height until the tab strip
 * pins cleanly below the status bar.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AggregateHomePage(
    onForumClicked: (LikedForum) -> Unit,
    onNavigate: (Destination) -> Unit,
    onGoToForums: () -> Unit,
    onLoginClicked: () -> Unit,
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

    val pinnedForumsOrNull by viewModel.pinnedForums.collectAsStateWithLifecycle()
    val pinnedForums = pinnedForumsOrNull.orEmpty()
    val suggestedForums by viewModel.suggestedForums.collectAsStateWithLifecycle()

    val tabs = AggregateTab.entries
    // Default: 关注 (index 0) for logged-in users, 推荐 (index 1) for guests.
    val defaultTab = if (loggedIn) 0 else 1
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

    val gridStates = remember {
        List(tabs.size) { LazyStaggeredGridState() }
    }

    val density = LocalDensity.current
    val initialPillsHeightPx = with(density) { InitialPillsHeightEstimateDp.dp.toPx() }
    var measuredPillsHeightPx by remember { mutableFloatStateOf(0f) }
    val fullPillsHeightPx = measuredPillsHeightPx.takeIf { it > 0f } ?: initialPillsHeightPx

    var collapseFraction by remember { mutableFloatStateOf(0f) }
    var springJob by remember { mutableStateOf<Job?>(null) }
    val collapseSpring = remember {
        spring<Float>(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow,
            visibilityThreshold = 0.002f,
        )
    }

    fun settleTo(target: Float, immediate: Boolean = false) {
        springJob?.cancel()
        springJob = coroutineScope.launch {
            if (immediate) {
                collapseFraction = target
            } else {
                animate(
                    initialValue = collapseFraction,
                    targetValue = target,
                    animationSpec = collapseSpring,
                ) { value, _ -> collapseFraction = value }
            }
        }
    }

    val collapseConnection = remember(fullPillsHeightPx, coroutineScope) {
        object : NestedScrollConnection {
            override fun onPreScroll(
                available: androidx.compose.ui.geometry.Offset,
                source: NestedScrollSource,
            ): androidx.compose.ui.geometry.Offset {
                val dy = available.y
                if (dy == 0f) return androidx.compose.ui.geometry.Offset.Zero
                springJob?.cancel()
                collapseFraction = (collapseFraction - dy / fullPillsHeightPx).coerceIn(0f, 1f)
                return androidx.compose.ui.geometry.Offset.Zero
            }

            override suspend fun onPreFling(
                available: androidx.compose.ui.unit.Velocity,
            ): androidx.compose.ui.unit.Velocity {
                if (collapseFraction <= 0.001f) return androidx.compose.ui.unit.Velocity.Zero
                val target = when {
                    available.y < -250f -> 1f
                    available.y > 250f -> 0f
                    collapseFraction >= 0.5f -> 1f
                    else -> 0f
                }
                if (kotlin.math.abs(target - collapseFraction) > 0.01f) {
                    animate(
                        initialValue = collapseFraction,
                        targetValue = target,
                        animationSpec = collapseSpring,
                    ) { value, _ -> collapseFraction = value }
                }
                return androidx.compose.ui.unit.Velocity.Zero
            }
        }
    }

    // Reselect handling: reset collapse and scroll active sub-list to top.
    com.huanchengfly.tieba.post.arch.onGlobalEvent<GlobalEvent.ScrollToTop>(
        coroutineScope,
        filter = { it.tag is MainDestination.Home },
    ) {
        settleTo(0f)
        dockState?.show()
        gridStates.getOrNull(pagerState.currentPage)?.let { state ->
            if (state.canScrollBackward) state.animateScrollToItem(0)
        }
    }

    val threadClickListeners: ThreadClickListeners = remember(onNavigate) {
        createThreadClickListeners(onNavigate)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(canvasColor)
            .nestedScroll(collapseConnection),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(canvasColor)
                .statusBarsPadding(),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .layout { measurable, constraints ->
                        val placeable = measurable.measure(
                            constraints.copy(minHeight = 0)
                        )
                        val fullHeight = placeable.height
                        if (fullHeight > 0) {
                            measuredPillsHeightPx = fullHeight.toFloat()
                        }
                        val visibleHeight = (fullHeight * (1f - collapseFraction)).roundToInt()
                            .coerceIn(0, fullHeight)
                        layout(constraints.maxWidth, visibleHeight) {
                            val parallaxY = (-fullHeight * 0.24f * collapseFraction).roundToInt()
                            placeable.placeRelative(0, parallaxY)
                        }
                    }
                    .clipToBounds(),
            ) {
                PinnedPillFlowRow(
                    loggedIn = loggedIn,
                    pinnedForums = pinnedForums,
                    suggestedForums = suggestedForums,
                    onForumClick = onForumClicked,
                    onAddClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.KeyboardTap)
                        onGoToForums()
                    },
                    onLoginClick = onLoginClicked,
                    modifier = Modifier
                        .fillMaxWidth()
                        .onSizeChanged { size ->
                            if (size.height > 0) measuredPillsHeightPx = size.height.toFloat()
                        }
                        .graphicsLayer {
                            val f = collapseFraction.coerceIn(0f, 1f)
                            alpha = 1f - f
                            val scale = 1f - 0.06f * f
                            scaleX = scale
                            scaleY = scale
                        },
                )
            }

            AggregateTracklessTabs(
                tabs = tabs,
                pagerState = pagerState,
                onSelect = { index ->
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    coroutineScope.launch {
                        pagerState.animateScrollToPage(index)
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(TabStripHeightDp.dp),
            )
        }

        HorizontalPager(
            state = pagerState,
            key = { tabs[it].name },
            verticalAlignment = Alignment.Top,
            flingBehavior = PagerDefaults.flingBehavior(pagerState, snapPositionalThreshold = 0.75f),
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
        ) { index ->
            val listContentPadding = PaddingValues(bottom = dockClearance + 8.dp)
            val gridState = gridStates[index]

            when (tabs[index]) {
                AggregateTab.Concern -> {
                    if (loggedIn) {
                        ConcernPage(
                            contentPadding = listContentPadding,
                            threadClickListeners = threadClickListeners,
                            gridState = gridState,
                            onHideFab = {},
                        )
                    } else {
                        GuestPromptFeedState(
                            contentPadding = listContentPadding,
                            onAction = onLoginClicked,
                        )
                    }
                }

                AggregateTab.Personalized -> PersonalizedPage(
                    contentPadding = listContentPadding,
                    threadClickListeners = threadClickListeners,
                    gridState = gridState,
                    onHideFab = {},
                )

                AggregateTab.Hot -> HotPage(
                    contentPadding = listContentPadding,
                    gridState = gridState,
                    threadClickListeners = threadClickListeners,
                    onNavigateHotTopic = { topic -> onNavigate(topic) },
                    onHideFab = {},
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PinnedPillFlowRow(
    loggedIn: Boolean,
    pinnedForums: List<LikedForum>,
    suggestedForums: List<LikedForum>,
    onForumClick: (LikedForum) -> Unit,
    onAddClick: () -> Unit,
    onLoginClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    FlowRow(
        modifier = modifier.padding(horizontal = 14.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        when {
            !loggedIn -> {
                GuestLoginPill(onClick = onLoginClick)
                AddPinPill(onClick = onAddClick)
            }

            pinnedForums.isNotEmpty() -> {
                pinnedForums.take(MaxFlowPinnedPills).forEach { forum ->
                    PinnedForumPill(
                        forum = forum,
                        onClick = { onForumClick(forum) },
                    )
                }
                AddPinPill(onClick = onAddClick)
            }

            else -> {
                PinnedGuidePill(onClick = onAddClick)
                suggestedForums.take(5).forEach { forum ->
                    PinnedForumPill(forum = forum, onClick = { onForumClick(forum) })
                }
            }
        }
    }
}

@Composable
private fun GuestLoginPill(onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        shadowElevation = 0.dp,
        border = null,
        modifier = Modifier.height(44.dp),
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
private fun PinnedGuidePill(onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = MaterialTheme.colorScheme.secondaryContainer,
        shadowElevation = 0.dp,
        border = null,
        modifier = Modifier.height(44.dp),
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
    onClick: () -> Unit,
) {
    val levelNum = forum.level.filter { it.isDigit() }.toIntOrNull() ?: 1
    val levelColor = Color(ColorUtils.getIconColorByLevel(levelNum))

    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        shadowElevation = 0.dp,
        border = null,
        modifier = Modifier.height(44.dp),
    ) {
        Row(
            modifier = Modifier.padding(start = 8.dp, end = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Avatar(
                data = forum.avatar,
                size = 24.dp,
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
            Surface(
                shape = CircleShape,
                color = levelColor.copy(alpha = 0.16f),
                shadowElevation = 0.dp,
            ) {
                Text(
                    text = forum.level.ifBlank { "Lv.$levelNum" },
                    style = MaterialTheme.typography.labelSmall,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = levelColor,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                )
            }
        }
    }
}

@Composable
private fun AddPinPill(onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        shadowElevation = 0.dp,
        border = null,
        modifier = Modifier.size(44.dp),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = Icons.Rounded.Add,
                contentDescription = stringResource(R.string.tip_pin_feed_manage),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(22.dp),
            )
        }
    }
}

/**
 * Trackless M3E tab row for Aggregate Home — one sliding soft tonal pill and pure text for unselected.
 */
@Composable
private fun AggregateTracklessTabs(
    tabs: List<AggregateTab>,
    pagerState: androidx.compose.foundation.pager.PagerState,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    BoxWithConstraints(modifier = modifier) {
        val density = LocalDensity.current
        val count = tabs.size
        val slotWidth = maxWidth / count
        val slotWidthPx = with(density) { slotWidth.toPx() }
        val pagePosition = (pagerState.currentPage + pagerState.currentPageOffsetFraction)
            .coerceIn(0f, (count - 1).toFloat())

        Box(
            modifier = Modifier
                .offset { IntOffset(x = (pagePosition * slotWidthPx).roundToInt(), y = 0) }
                .width(slotWidth)
                .fillMaxHeight()
                .padding(horizontal = 10.dp, vertical = 5.dp)
                .clip(CircleShape)
                .background(
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.75f),
                    shape = CircleShape,
                ),
        )

        Row(
            modifier = Modifier.fillMaxSize().selectableGroup(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            tabs.forEachIndexed { index, tab ->
                val selected = pagerState.currentPage == index
                val textColor by androidx.compose.animation.animateColorAsState(
                    targetValue = if (selected) {
                        MaterialTheme.colorScheme.primary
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
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                        color = textColor,
                        maxLines = 1,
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
