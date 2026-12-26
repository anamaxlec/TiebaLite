package com.huanchengfly.tieba.post.ui.page.forum

import android.util.SparseIntArray
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.computedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.fastForEachIndexed
import androidx.compose.ui.util.lerp
import androidx.core.util.getOrDefault
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.core.common.ktx.unsafeLazy
import com.huanchengfly.tieba.post.core.data.model.settings.ForumSortType
import com.huanchengfly.tieba.post.core.designsystem.theme.M3ESpacing
import com.huanchengfly.tieba.post.core.designsystem.theme.m3eFloatingBorder
import com.huanchengfly.tieba.post.core.designsystem.theme.m3eFloatingContainer
import com.huanchengfly.tieba.post.core.network.model.protos.FrsTabInfo
import com.huanchengfly.tieba.post.core.ui.context.LocalHabitSettings
import com.huanchengfly.tieba.post.ui.widgets.compose.ClickMenu
import com.huanchengfly.tieba.post.ui.widgets.compose.preference.Options
import kotlinx.collections.immutable.persistentMapOf
import kotlinx.coroutines.launch
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.roundToInt

const val TAB_FORUM_LATEST = 0
const val TAB_FORUM_GOOD = 1

private val TabSortTypes: Options<Int> by unsafeLazy {
    persistentMapOf(
        ForumSortType.BY_REPLY to R.string.title_sort_by_reply,
        ForumSortType.BY_SEND to R.string.title_sort_by_send,
    )
}

private val FORUM_TAB_HEIGHT = 44.dp
private val FORUM_TAB_CONTAINER_PADDING = 4.dp

@Composable
private fun ForumSortButton(
    modifier: Modifier = Modifier,
    currentSortType: () -> Int,
    onSortTypeChanged: (sortType: Int) -> Unit,
    enabled: Boolean = true,
) {
    Surface(
        modifier = modifier.size(FORUM_TAB_HEIGHT),
        shape = CircleShape,
        color = MaterialTheme.colorScheme.m3eFloatingContainer,
        shadowElevation = 2.dp,
        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.m3eFloatingBorder),
    ) {
        ClickMenu(
            modifier = Modifier.fillMaxSize(),
            menuContent = {
                ListPickerMenuItems(
                    items = TabSortTypes,
                    picked = currentSortType(),
                    onItemPicked = onSortTypeChanged,
                )
            },
            triggerShape = CircleShape,
            enabled = enabled,
        ) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.Sort,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.let {
                        if (enabled) it else it.copy(alpha = 0.36f)
                    },
                )
            }
        }
    }
}

/**
 * Material 3 Expressive floating pill tab strip for ForumPage ("最新 / 精华 / ...").
 *
 * Features a subtle pill track with elevation shadow and an elevated sliding active pill
 * indicator that tracks [PagerState.currentPage] and [PagerState.currentPageOffsetFraction]
 * smoothly in real time during horizontal swipe gestures.
 */
@Composable
fun ForumTab(
    modifier: Modifier = Modifier,
    pagerState: PagerState,
    tabs: List<FrsTabInfo>,
    sortTypes: SparseIntArray,
    onSortTypeChanged: (sortType: Int) -> Unit,
) {
    if (tabs.isEmpty()) return

    val coroutineScope = rememberCoroutineScope()
    val defaultSortType = LocalHabitSettings.current.forumSortType
    val haptic = LocalHapticFeedback.current
    val sortEnabled = remember { computedStateOf { pagerState.currentPage != TAB_FORUM_GOOD } }.value

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = M3ESpacing.ScreenHorizontal, vertical = M3ESpacing.Sm),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        ForumSortButton(
            currentSortType = {
                val currentTabId = tabs.getOrNull(pagerState.currentPage)?.tabId ?: TAB_FORUM_LATEST
                sortTypes.getOrDefault(currentTabId, defaultSortType)
            },
            onSortTypeChanged = onSortTypeChanged,
            enabled = sortEnabled,
        )

        Surface(
            modifier = Modifier
                .weight(1f)
                .height(FORUM_TAB_HEIGHT),
            shape = CircleShape,
            color = MaterialTheme.colorScheme.m3eFloatingContainer,
            shadowElevation = 2.dp,
            border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.m3eFloatingBorder),
        ) {
            if (tabs.size <= 4) {
                EqualWidthSlidingPillTabs(
                    tabs = tabs,
                    pagerState = pagerState,
                    onSelect = { index ->
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        coroutineScope.launch { pagerState.animateScrollToPage(index) }
                    },
                )
            } else {
                ScrollableSlidingPillTabs(
                    tabs = tabs,
                    pagerState = pagerState,
                    onSelect = { index ->
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        coroutineScope.launch { pagerState.animateScrollToPage(index) }
                    },
                )
            }
        }
    }
}

@Composable
private fun EqualWidthSlidingPillTabs(
    tabs: List<FrsTabInfo>,
    pagerState: PagerState,
    onSelect: (Int) -> Unit,
) {
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .padding(FORUM_TAB_CONTAINER_PADDING),
    ) {
        val density = LocalDensity.current
        val count = tabs.size.coerceAtLeast(1)
        val slotWidth = maxWidth / count
        val slotWidthPx = with(density) { slotWidth.toPx() }
        val pagePosition = (pagerState.currentPage + pagerState.currentPageOffsetFraction)
            .coerceIn(0f, (count - 1).toFloat())

        // Elevated sliding active pill indicator synced 1:1 with HorizontalPager swipe
        Surface(
            modifier = Modifier
                .offset { IntOffset(x = (pagePosition * slotWidthPx).roundToInt(), y = 0) }
                .width(slotWidth)
                .fillMaxHeight(),
            shape = CircleShape,
            color = MaterialTheme.colorScheme.secondaryContainer,
            shadowElevation = 3.dp,
        ) {}

        Row(
            modifier = Modifier
                .fillMaxSize()
                .selectableGroup(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            tabs.fastForEachIndexed { index, tab ->
                val selected = pagerState.currentPage == index
                val textColor by animateColorAsState(
                    targetValue = if (selected) {
                        MaterialTheme.colorScheme.onSecondaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
                    label = "ForumTabTextColor",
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
                            indication = ripple(bounded = true),
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = tab.tabName,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                        color = textColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
private fun ScrollableSlidingPillTabs(
    tabs: List<FrsTabInfo>,
    pagerState: PagerState,
    onSelect: (Int) -> Unit,
) {
    val scrollState = rememberScrollState()
    val density = LocalDensity.current
    val tabBounds = remember { mutableStateMapOf<Int, Pair<Float, Float>>() } // index -> (xPx, widthPx)

    LaunchedEffect(pagerState.currentPage, tabBounds.size) {
        tabBounds[pagerState.currentPage]?.let { (xPx, widthPx) ->
            val target = (xPx - widthPx).roundToInt().coerceAtLeast(0)
            scrollState.animateScrollTo(target)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .horizontalScroll(scrollState)
            .padding(FORUM_TAB_CONTAINER_PADDING),
    ) {
        val pagePosition = (pagerState.currentPage + pagerState.currentPageOffsetFraction)
            .coerceIn(0f, (tabs.lastIndex).coerceAtLeast(0).toFloat())
        val lower = floor(pagePosition).toInt()
        val upper = ceil(pagePosition).toInt()
        val fraction = pagePosition - lower

        val lowerBounds = tabBounds[lower]
        val upperBounds = tabBounds[upper] ?: lowerBounds
        if (lowerBounds != null && upperBounds != null) {
            val indicatorX = lerp(lowerBounds.first, upperBounds.first, fraction)
            val indicatorW = lerp(lowerBounds.second, upperBounds.second, fraction)
            Surface(
                modifier = Modifier
                    .offset { IntOffset(x = indicatorX.roundToInt(), y = 0) }
                    .width(with(density) { indicatorW.toDp() })
                    .fillMaxHeight(),
                shape = CircleShape,
                color = MaterialTheme.colorScheme.secondaryContainer,
                shadowElevation = 3.dp,
            ) {}
        }

        Row(
            modifier = Modifier
                .fillMaxHeight()
                .selectableGroup(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            tabs.fastForEachIndexed { index, tab ->
                val selected = pagerState.currentPage == index
                val textColor by animateColorAsState(
                    targetValue = if (selected) {
                        MaterialTheme.colorScheme.onSecondaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
                    label = "ForumScrollTabTextColor",
                )
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .onGloballyPositioned { coords ->
                            tabBounds[index] = coords.positionInParent().x to coords.size.width.toFloat()
                        }
                        .clip(CircleShape)
                        .clickable(
                            role = Role.Tab,
                            onClick = { onSelect(index) },
                        )
                        .padding(horizontal = 16.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = tab.tabName,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                        color = textColor,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}
