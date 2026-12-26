package com.huanchengfly.tieba.post.ui.page.main.home

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.Spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.staggeredgrid.LazyStaggeredGridState
import androidx.compose.foundation.lazy.staggeredgrid.rememberLazyStaggeredGridState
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
import androidx.compose.runtime.derivedStateOf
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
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
import com.huanchengfly.tieba.post.core.designsystem.theme.M3EGroupPosition
import com.huanchengfly.tieba.post.core.designsystem.theme.M3ESpacing
import com.huanchengfly.tieba.post.core.designsystem.theme.m3ePageCanvas
import com.huanchengfly.tieba.post.core.ui.animation.LocalSharedTransitionScope
import com.huanchengfly.tieba.post.core.ui.animation.localSharedBounds
import com.huanchengfly.tieba.post.core.ui.util.toastShort
import com.huanchengfly.tieba.post.ui.models.LikedForum
import com.huanchengfly.tieba.post.ui.page.Destination
import com.huanchengfly.tieba.post.ui.page.main.MainDestination
import com.huanchengfly.tieba.post.ui.page.main.OnMainNavigationScrollTopEvent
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
    Pinned(R.string.title_top_forum),
    Concern(R.string.title_concern),
    Personalized(R.string.title_personalized),
    Hot(R.string.title_hot),
}

private const val PillSectionHeightDp = 64f
private const val CollapseTravelDp = 64f
private const val TabStripHeightDp = 50f

/**
 * Tab 1 — Re:Source-style aggregate home.
 *
 * Pinned forum pills (avatar + name + Lv badge) and the 置顶/关注/推荐/热榜 feed live on one shared
 * canvas with no top app bar. Scrolling up collapses the pill strip 1:1 (height + fade + parallax +
 * depth scale) until the trackless tonal tab strip pins cleanly below the status bar.
 */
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
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val canvasColor = MaterialTheme.colorScheme.m3ePageCanvas
    val dockState = LocalM3EFloatingDockState.current
    val dockClearance = LocalM3EFloatingDockClearance.current

    val pinnedForumsOrNull by viewModel.pinnedForums.collectAsStateWithLifecycle()
    val pinnedForums = pinnedForumsOrNull.orEmpty()
    val suggestedForums by viewModel.suggestedForums.collectAsStateWithLifecycle()

    val tabs = AggregateTab.entries
    // Default to 推荐 for guests; logged-in users start on 置顶 (falling back to 推荐 when nothing pinned).
    val pagerState = rememberPagerState(initialPage = if (loggedIn) 0 else 2, pageCount = { tabs.size })
    val gridStates = remember {
        List(tabs.size) { LazyStaggeredGridState() }
    }

    var defaultTabResolved by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(pinnedForums, loggedIn) {
        if (!defaultTabResolved && pinnedForumsOrNull != null) {
            defaultTabResolved = true
            val target = when {
                !loggedIn -> 2 // 推荐
                pinnedForums.isEmpty() -> 2 // 推荐 when nothing pinned
                else -> 0 // 置顶
            }
            if (pagerState.currentPage != target && !pagerState.isScrollInProgress) {
                pagerState.scrollToPage(target)
            }
        }
    }

    // Also re-evaluate 置顶 -> 推荐 fallback later if user unpins everything while sitting on 置顶.
    LaunchedEffect(pinnedForums, loggedIn, defaultTabResolved) {
        if (defaultTabResolved && loggedIn && pinnedForums.isEmpty() &&
            tabs.getOrNull(pagerState.currentPage) == AggregateTab.Pinned
        ) {
            pagerState.animateScrollToPage(2)
        }
    }

    val density = LocalDensity.current
    val collapseRangePx = with(density) { CollapseTravelDp.dp.toPx() }

    // Fraction lives in snapshot state read only inside layout/graphicsLayer phases (no recomposition).
    var collapseFraction by remember { mutableFloatStateOf(0f) }
    var springJob by remember { mutableStateOf<Job?>(null) }
    val expressiveSpringExplicit = remember {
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
                    animationSpec = expressiveSpringExplicit,
                ) { value, _ -> collapseFraction = value }
            }
        }
    }

    val collapseConnection = remember(collapseRangePx, coroutineScope) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: androidx.compose.ui.geometry.Offset, source: NestedScrollSource): androidx.compose.ui.geometry.Offset {
                val dy = available.y
                if (dy == 0f) return androidx.compose.ui.geometry.Offset.Zero
                springJob?.cancel()
                // Finger moves up (dy < 0) -> collapse grows; pull down (dy > 0) -> expand.
                collapseFraction = (collapseFraction - dy / collapseRangePx).coerceIn(0f, 1f)
                return androidx.compose.ui.geometry.Offset.Zero
            }

            override suspend fun onPreFling(available: androidx.compose.ui.unit.Velocity): androidx.compose.ui.unit.Velocity {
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
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioNoBouncy,
                            stiffness = Spring.StiffnessMediumLow,
                            visibilityThreshold = 0.002f,
                        ),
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

    val threadClickListeners = remember(onNavigate) {
        createThreadClickListeners(onNavigate)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(canvasColor)
            .nestedScroll(collapseConnection),
    ) {
        // Status bar + collapsible pills + trackless tab strip share the exact same surface background.
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(canvasColor)
                .statusBarsPadding(),
        ) {
            val densityLocal = LocalDensity.current
            val pillFullHeightPx = with(densityLocal) { PillSectionHeightDp.dp.toPx() }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .layout { measurable, constraints ->
                        val placeable = measurable.measure(
                            constraints.copy(minHeight = 0, maxHeight = Constraints.Infinity)
                        )
                        val heightPx = (placeable.height * (1f - collapseFraction)).roundToInt().coerceAtLeast(0)
                        layout(constraints.maxWidth, heightPx) {
                            placeable.placeRelative(0, 0)
                        }
                    }
                    .clipToBounds(),
            ) {
                PinnedPillRow(
                    loggedIn = loggedIn,
                    pinnedForums = pinnedForums,
                    suggestedForums = suggestedForums,
                    collapseFraction = collapseFraction,
                    onForumClick = { forum ->
                        onForumClicked(forum)
                    },
                    onAddClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.KeyboardTap)
                        onGoToForums()
                    },
                    onLoginClick = onLoginClicked,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(PillSectionHeightDp.dp)
                        .graphicsLayer {
                            val f = collapseFraction.coerceIn(0f, 1f)
                            alpha = lerp(1f, 0f, (f * 1.18f).coerceIn(0f, 1f))
                            val scale = lerp(1f, 0.94f, f)
                            scaleX = scale
                            scaleY = scale
                            translationY = -pillFullHeightPx * 0.28f * f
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
            val navigateDest: (Destination) -> Unit = { dest -> onNavigate(dest) }

            when (tabs[index]) {
                AggregateTab.Pinned -> {
                    if (loggedIn) {
                        PinnedFeedPage(
                            contentPadding = listContentPadding,
                            threadClickListeners = threadClickListeners,
                            onGoToForums = onGoToForums,
                            gridState = gridState,
                        )
                    } else {
                        GuestPromptFeedState(
                            contentPadding = listContentPadding,
                            onAction = onLoginClicked,
                        )
                    }
                }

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

@Composable
private fun PinnedPillRow(
    loggedIn: Boolean,
    pinnedForums: List<LikedForum>,
    suggestedForums: List<LikedForum>,
    collapseFraction: Float,
    onForumClick: (LikedForum) -> Unit,
    onAddClick: () -> Unit,
    onLoginClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyRow(
        modifier = modifier,
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        when {
            !loggedIn -> {
                item(key = "guest_login_pill") {
                    Surface(
                        onClick = onLoginClick,
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        shadowElevation = 0.dp,
                        border = null,
                        modifier = Modifier.height(44.dp),
                    ) {
                        Row(
                            modifier = Modifier.padding(start = 12.dp, end = 16.dp),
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
            }

            pinnedForums.isNotEmpty() -> {
                items(items = pinnedForums, key = { it.id }) { forum ->
                    PinnedForumPill(
                        forum = forum,
                        onClick = { onForumClick(forum) },
                    )
                }
                item(key = "add_pin_pill") {
                    AddPinPill(onClick = onAddClick)
                }
            }

            else -> {
                item(key = "empty_guide_pill") {
                    Surface(
                        onClick = onAddClick,
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        shadowElevation = 0.dp,
                        border = null,
                        modifier = Modifier.height(44.dp),
                    ) {
                        Row(
                            modifier = Modifier.padding(start = 14.dp, end = 14.dp),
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
                items(items = suggestedForums.take(5), key = { "suggest_${it.id}" }) { forum ->
                    PinnedForumPill(forum = forum, onClick = { onForumClick(forum) })
                }
            }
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
                val interactionSource = remember { MutableInteractionSource() }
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
