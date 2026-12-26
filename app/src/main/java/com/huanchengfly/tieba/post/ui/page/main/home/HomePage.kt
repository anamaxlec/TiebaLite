package com.huanchengfly.tieba.post.ui.page.main.home

import androidx.compose.animation.core.animate
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import com.huanchengfly.tieba.post.core.designsystem.component.rememberM3EReduceMotion
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlin.math.PI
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
private const val InitialPillsHeightEstimateDp = 164f
private const val WaveAmplitudeDp = 20f
private const val MaxStaggerSpan = 0.42f
private const val PillSinkDistanceDp = 38f

/**
 * Tab 1 — Re:Source-style aggregate home.
 *
 * Pinned "常看贴吧" pills wrap in a FlowRow above a trackless 3-tab feed (关注 / 推荐 / 热榜) with no
 * top app bar. Scrolling up triggers the M3E "Tidal Wave Swallow" — a dual-frequency organic wave
 * curtain rises seamlessly from the tab strip surface, while pills sink, tilt, and fade in a
 * staggered bottom-right -> top-left ripple behind the wave crest. Reduce motion falls back to a
 * plain crossfade.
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

    val reduceMotion = rememberM3EReduceMotion()
    var collapseFraction by remember { mutableFloatStateOf(0f) }
    var springJob by remember { mutableStateOf<Job?>(null) }
    val collapseSpring = remember {
        spring<Float>(
            dampingRatio = 0.72f,
            stiffness = Spring.StiffnessMediumLow,
            visibilityThreshold = 0.002f,
        )
    }

    fun settleTo(target: Float, immediate: Boolean = false) {
        springJob?.cancel()
        springJob = coroutineScope.launch {
            if (immediate || reduceMotion) {
                collapseFraction = target
            } else {
                animate(
                    initialValue = collapseFraction,
                    targetValue = target,
                    animationSpec = collapseSpring,
                ) { value, _ ->
                    // Allow tiny spring overshoot around 0 for buoyant float-out, never beyond 1
                    collapseFraction = value.coerceIn(-0.06f, 1f)
                }
                if (target == 0f) collapseFraction = 0f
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
                springJob?.cancel()
                if (kotlin.math.abs(target - collapseFraction) > 0.002f) {
                    springJob = coroutineScope.launch {
                        if (reduceMotion) {
                            collapseFraction = target
                        } else {
                            animate(
                                initialValue = collapseFraction,
                                targetValue = target,
                                animationSpec = collapseSpring,
                            ) { value, _ ->
                                collapseFraction = value.coerceIn(-0.06f, 1f)
                            }
                            if (target == 0f) collapseFraction = 0f
                        }
                    }
                } else {
                    collapseFraction = target
                }
                return androidx.compose.ui.unit.Velocity.Zero
            }
        }
    }

    // Gentle, throttled haptic only when fully swallowed (1f) or fully re-emerged (0f)
    val lastEdgeZone = remember { intArrayOf(0) }
    val hapticArmed = remember { booleanArrayOf(false) }
    LaunchedEffect(reduceMotion) {
        if (reduceMotion) return@LaunchedEffect
        snapshotFlow {
            when {
                collapseFraction >= 0.995f -> 2
                collapseFraction <= 0.005f -> 0
                else -> 1
            }
        }.distinctUntilChanged().collect { zone ->
            if (zone == 1) {
                hapticArmed[0] = true
            } else if (hapticArmed[0] && lastEdgeZone[0] != zone) {
                hapticArmed[0] = false
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            }
            lastEdgeZone[0] = zone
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

    Surface(
        modifier = modifier
            .fillMaxSize(),
        color = canvasColor,
        contentColor = MaterialTheme.colorScheme.onSurface,
    ) {
    CompositionLocalProvider(
        LocalContentColor provides MaterialTheme.colorScheme.onSurface,
    ) {
    ProvideTextStyle(
        value = LocalTextStyle.current.copy(color = MaterialTheme.colorScheme.onSurface),
    ) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(canvasColor)
            .nestedScroll(collapseConnection),
    ) {
        val statusBarTopPx = WindowInsets.statusBars.getTop(LocalDensity.current)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(canvasColor),
        ) {
            // 1) Header content layer (clipped only for the pill zone so layout follows height)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding(),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .layout { measurable, constraints ->
                            val placeable = measurable.measure(constraints.copy(minHeight = 0))
                            val fullHeight = placeable.height
                            if (fullHeight > 0) measuredPillsHeightPx = fullHeight.toFloat()
                            val visibleFraction = collapseFraction.coerceIn(0f, 1f)
                            val visibleHeight = (fullHeight * (1f - visibleFraction)).roundToInt()
                                .coerceIn(0, fullHeight)
                            layout(constraints.maxWidth, visibleHeight) {
                                placeable.placeRelative(0, 0)
                            }
                        }
                        .clipToBounds(),
                ) {
                    PinnedPillFlowRow(
                        loggedIn = loggedIn,
                        pinnedForums = pinnedForums,
                        suggestedForums = suggestedForums,
                        collapseFraction = { collapseFraction },
                        reduceMotion = reduceMotion,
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

            // 2) Foreground organic tidal wave curtain — NOT clipped to the shrinking pill zone,
            //    drawn above pills so pills genuinely sink behind a rising opaque tide sheet.
            //    Pure draw modifier (no pointerInput), never intercepts touches.
            val waveCrestColor = MaterialTheme.colorScheme.primary
            Spacer(
                modifier = Modifier
                    .matchParentSize()
                    .drawWithContent {
                        drawContent()
                        if (reduceMotion) return@drawWithContent
                        val p = collapseFraction.coerceIn(0f, 1f)
                        if (p <= 0.001f || p >= 0.999f) return@drawWithContent
                        val envelope = sin(p * PI).toFloat()
                        if (envelope <= 0.002f) return@drawWithContent

                        val w = size.width
                        val h = size.height
                        val maxAmp = WaveAmplitudeDp.dp.toPx()
                        val amp = maxAmp * envelope
                        val junctionY = (statusBarTopPx + fullPillsHeightPx * (1f - p)).coerceIn(statusBarTopPx.toFloat(), h)
                        // Crest baseline sits above the tab strip junction so the opaque tide body
                        // overlaps the bottom of the pill zone (true swallowing), never paints on tabs.
                        val waveDepth = 72.dp.toPx() * envelope
                        val crestBaseY = (junctionY - waveDepth).coerceAtLeast(statusBarTopPx + 6.dp.toPx())
                        val phase = p * 6.4f
                        val primaryCycles = 1.35f
                        val secondaryCycles = 3.1f

                        fun crestY(x: Float): Float {
                            val nx = x / w.coerceAtLeast(1f)
                            val primary = sin((2f * PI.toFloat() * primaryCycles) * nx + phase)
                            val secondary = sin((2f * PI.toFloat() * secondaryCycles) * nx - phase * 1.45f + 0.8f)
                            return crestBaseY - amp * (0.76f * primary + 0.24f * secondary)
                        }

                        val wavePath = Path()
                        val meniscusPath = Path()
                        val ridgePath = Path()
                        val innerContourPath = Path()
                        val steps = 96
                        val bottomY = junctionY + 2.dp.toPx()

                        fun traceCrestInto(path: Path, yOffset: Float) {
                            for (i in 0..steps) {
                                val x = w * (i.toFloat() / steps)
                                val y = crestY(x) + yOffset
                                if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                            }
                        }

                        traceCrestInto(meniscusPath, -5.dp.toPx())
                        meniscusPath.lineTo(w, bottomY)
                        meniscusPath.lineTo(0f, bottomY)
                        meniscusPath.close()

                        traceCrestInto(wavePath, 0f)
                        wavePath.lineTo(w, bottomY)
                        wavePath.lineTo(0f, bottomY)
                        wavePath.close()

                        traceCrestInto(ridgePath, 0f)
                        traceCrestInto(innerContourPath, 10.dp.toPx())

                        // Translucent leading water lip
                        drawPath(path = meniscusPath, color = waveCrestColor.copy(alpha = 0.08f * envelope))
                        // Opaque tide body (canvas surface color) merging cleanly into the tab strip
                        drawPath(path = wavePath, color = canvasColor)
                        // Soft ambient crest glow + crisp ridge line + inner wave-face contour
                        drawPath(
                            path = ridgePath,
                            color = waveCrestColor.copy(alpha = 0.13f * envelope),
                            style = Stroke(width = 7.dp.toPx(), cap = StrokeCap.Round),
                        )
                        drawPath(
                            path = ridgePath,
                            color = waveCrestColor.copy(alpha = 0.32f * envelope),
                            style = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round),
                        )
                        drawPath(
                            path = innerContourPath,
                            color = waveCrestColor.copy(alpha = 0.11f * envelope),
                            style = Stroke(width = 1.3.dp.toPx(), cap = StrokeCap.Round),
                        )
                    },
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
    }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PinnedPillFlowRow(
    loggedIn: Boolean,
    pinnedForums: List<LikedForum>,
    suggestedForums: List<LikedForum>,
    collapseFraction: () -> Float,
    reduceMotion: Boolean,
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
        val itemsCount = when {
            !loggedIn -> 2
            pinnedForums.isNotEmpty() -> minOf(pinnedForums.size, MaxFlowPinnedPills) + 1
            else -> 1 + minOf(suggestedForums.size, 5)
        }.coerceAtLeast(1)

        @Composable
        fun StaggeredPillItem(index: Int, content: @Composable () -> Unit) {
            Box(
                modifier = Modifier.graphicsLayer {
                    val rawF = collapseFraction()
                    if (reduceMotion) {
                        // Reduced motion: simple gentle fade only, no rotation, wave, or scale bounce
                        alpha = (1f - rawF.coerceIn(0f, 1f)).coerceIn(0f, 1f)
                    } else {
                        val denom = (itemsCount - 1).coerceAtLeast(1).toFloat()
                        // Bottom rows / rightmost pills get swallowed first -> ripple travels up-left.
                        // Uniform phase span (1 - MaxStaggerSpan) ensures every pill completes its full
                        // sink cycle and finishes cleanly by collapseFraction = 1.
                        val normalizedPos = index.coerceIn(0, itemsCount - 1).toFloat() / denom
                        val delay = (1f - normalizedPos) * MaxStaggerSpan
                        val span = (1f - MaxStaggerSpan).coerceAtLeast(0.1f)
                        val t = ((rawF - delay) / span).coerceIn(0f, 1f)
                        val sinkT = ((t - 0.12f) / 0.88f).coerceIn(0f, 1f)
                        val sinkEase = sinkT * sinkT * (3f - 2f * sinkT)
                        // Initial gentle buoyant lift in the first 15% before being pulled under
                        val lift = if (t < 0.15f) sin((t / 0.15f) * PI).toFloat() * 6.dp.toPx() else 0f
                        // Spring overshoot buoyancy when rebounding past 0f
                        val reboundLift = if (rawF < 0f) {
                            (rawF / 0.06f) * (4.dp.toPx()) * normalizedPos
                        } else 0f
                        translationY = sinkEase * PillSinkDistanceDp.dp.toPx() - lift + reboundLift
                        val s = lerp(1f, 0.76f, sinkEase)
                        scaleX = s
                        scaleY = s
                        val tiltDir = if (index % 2 == 0) -1f else 1f
                        rotationZ = tiltDir * 2.6f * sin(t * PI).toFloat()
                        // Keep crisp until partially swallowed behind wave, then dissolve
                        val fadeT = ((t - 0.38f) / 0.62f).coerceIn(0f, 1f)
                        val fadeEase = fadeT * fadeT * (3f - 2f * fadeT)
                        alpha = (1f - fadeEase).coerceIn(0f, 1f)
                    }
                },
            ) {
                content()
            }
        }

        when {
            !loggedIn -> {
                StaggeredPillItem(0) { GuestLoginPill(onClick = onLoginClick) }
                StaggeredPillItem(1) { AddPinPill(onClick = onAddClick) }
            }

            pinnedForums.isNotEmpty() -> {
                pinnedForums.take(MaxFlowPinnedPills).forEachIndexed { index, forum ->
                    StaggeredPillItem(index) {
                        PinnedForumPill(
                            forum = forum,
                            onClick = { onForumClick(forum) },
                        )
                    }
                }
                StaggeredPillItem(itemsCount - 1) { AddPinPill(onClick = onAddClick) }
            }

            else -> {
                StaggeredPillItem(0) { PinnedGuidePill(onClick = onAddClick) }
                suggestedForums.take(5).forEachIndexed { idx, forum ->
                    StaggeredPillItem(idx + 1) {
                        PinnedForumPill(forum = forum, onClick = { onForumClick(forum) })
                    }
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
