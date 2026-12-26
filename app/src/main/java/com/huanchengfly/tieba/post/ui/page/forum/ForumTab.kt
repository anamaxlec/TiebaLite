package com.huanchengfly.tieba.post.ui.page.forum

import android.util.SparseIntArray
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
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
import androidx.compose.ui.layout.layout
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

private val FORUM_TAB_HEIGHT = 40.dp

@Composable
private fun ForumSortButton(
    modifier: Modifier = Modifier,
    currentSortType: () -> Int,
    onSortTypeChanged: (sortType: Int) -> Unit,
    enabled: Boolean = true,
) {
    val tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = if (enabled) 0.85f else 0.32f)
    ClickMenu(
        modifier = modifier.size(width = 32.dp, height = FORUM_TAB_HEIGHT),
        menuContent = {
            ListPickerMenuItems(
                items = TabSortTypes,
                picked = currentSortType(),
                onItemPicked = onSortTypeChanged,
            )
        },
        triggerShape = CircleShape,
        enabled = enabled,
        indication = ripple(bounded = true, radius = 18.dp),
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.Sort,
                contentDescription = null,
                modifier = Modifier.size(19.dp),
                tint = tint,
            )
        }
    }
}

/**
 * Trackless Material 3 Expressive tab strip for ForumPage ("最新 / 精华 / ...").
 *
 * Tabs sit directly on the page canvas (no outer pill track, no grey tray).
 * Only the active tab receives a single light tonal pill that glides smoothly with
 * [PagerState.currentPage] and [PagerState.currentPageOffsetFraction] during pager swipes.
 * The sort entry is a bare, lightweight icon trigger aligned with the tab row baseline.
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
    val sortEnabled by remember(pagerState) { computedStateOf { pagerState.currentPage != TAB_FORUM_GOOD } }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 10.dp, end = M3ESpacing.ScreenHorizontal, top = 2.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        ForumSortButton(
            currentSortType = {
                val currentTabId = tabs.getOrNull(pagerState.currentPage)?.tabId ?: TAB_FORUM_LATEST
                sortTypes.getOrDefault(currentTabId, defaultSortType)
            },
            onSortTypeChanged = onSortTypeChanged,
            enabled = sortEnabled,
        )

        Box(
            modifier = Modifier
                .weight(1f)
                .height(FORUM_TAB_HEIGHT),
        ) {
            if (tabs.size <= 4) {
                EqualWidthTonalTabs(
                    tabs = tabs,
                    pagerState = pagerState,
                    onSelect = { index ->
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        coroutineScope.launch { pagerState.animateScrollToPage(index) }
                    },
                )
            } else {
                ScrollableTonalTabs(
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
private fun EqualWidthTonalTabs(
    tabs: List<FrsTabInfo>,
    pagerState: PagerState,
    onSelect: (Int) -> Unit,
) {
    BoxWithConstraints(
        modifier = Modifier.fillMaxSize(),
    ) {
        val density = LocalDensity.current
        val count = tabs.size.coerceAtLeast(1)
        val slotWidth = maxWidth / count
        val slotWidthPx = with(density) { slotWidth.toPx() }
        val maxPage = (count - 1).toFloat().coerceAtLeast(0f)

        // Single lightweight tonal active pill (zero elevation, zero shadow)
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .offset {
                    val pagePosition = (pagerState.currentPage + pagerState.currentPageOffsetFraction)
                        .coerceIn(0f, maxPage)
                    IntOffset(x = (pagePosition * slotWidthPx).roundToInt(), y = 0)
                }
                .width(slotWidth)
                .fillMaxHeight()
                .padding(horizontal = 3.dp)
                .clip(CircleShape)
                .background(color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.72f), shape = CircleShape),
        )

        Row(
            modifier = Modifier
                .fillMaxSize()
                .selectableGroup(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            tabs.fastForEachIndexed { index, tab ->
                val selected by remember(pagerState, index) {
                    androidx.compose.runtime.derivedStateOf { pagerState.currentPage == index }
                }
                val textColor by animateColorAsState(
                    targetValue = if (selected) {
                        MaterialTheme.colorScheme.primary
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
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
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
private fun ScrollableTonalTabs(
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
            .horizontalScroll(scrollState),
    ) {
        val lastTabIndex = tabs.lastIndex.coerceAtLeast(0)
        Box(
            modifier = Modifier
                .offset {
                    val pagePosition = (pagerState.currentPage + pagerState.currentPageOffsetFraction)
                        .coerceIn(0f, lastTabIndex.toFloat())
                    val lower = floor(pagePosition).toInt()
                    val upper = ceil(pagePosition).toInt()
                    val lowerBounds = tabBounds[lower] ?: tabBounds[0]
                    val upperBounds = tabBounds[upper] ?: lowerBounds
                    val x = if (lowerBounds != null && upperBounds != null) {
                        lerp(lowerBounds.first, upperBounds.first, pagePosition - lower)
                    } else 0f
                    IntOffset(x = x.roundToInt(), y = 0)
                }
                .layout { measurable, constraints ->
                    val pagePosition = (pagerState.currentPage + pagerState.currentPageOffsetFraction)
                        .coerceIn(0f, lastTabIndex.toFloat())
                    val lower = floor(pagePosition).toInt()
                    val upper = ceil(pagePosition).toInt()
                    val lowerBounds = tabBounds[lower] ?: tabBounds[0]
                    val upperBounds = tabBounds[upper] ?: lowerBounds
                    val w = if (lowerBounds != null && upperBounds != null) {
                        lerp(lowerBounds.second, upperBounds.second, pagePosition - lower).roundToInt()
                    } else 0
                    val placeable = measurable.measure(constraints.copy(minWidth = w, maxWidth = w))
                    layout(placeable.width, placeable.height) {
                        placeable.placeRelative(0, 0)
                    }
                }
                .padding(horizontal = 2.dp, vertical = 2.dp)
                .clip(CircleShape)
                .background(color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.72f), shape = CircleShape),
        )

        Row(
            modifier = Modifier
                .fillMaxHeight()
                .selectableGroup(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            tabs.fastForEachIndexed { index, tab ->
                val selected by remember(pagerState, index) {
                    androidx.compose.runtime.derivedStateOf { pagerState.currentPage == index }
                }
                val textColor by animateColorAsState(
                    targetValue = if (selected) {
                        MaterialTheme.colorScheme.primary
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
                        .padding(horizontal = 14.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = tab.tabName,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                        color = textColor,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}
