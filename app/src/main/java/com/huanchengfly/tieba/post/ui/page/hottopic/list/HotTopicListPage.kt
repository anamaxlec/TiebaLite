package com.huanchengfly.tieba.post.ui.page.hottopic.list

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.plus
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.computedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.arch.collectCommonUiEventWithLifecycle
import com.huanchengfly.tieba.post.arch.isOverlapping
import com.huanchengfly.tieba.post.core.designsystem.theme.BebasFamily
import com.huanchengfly.tieba.post.core.designsystem.theme.Grey300
import com.huanchengfly.tieba.post.core.designsystem.theme.OrangeA700
import com.huanchengfly.tieba.post.core.designsystem.theme.RedA700
import com.huanchengfly.tieba.post.core.designsystem.theme.YellowA700
import com.huanchengfly.tieba.post.core.network.model.protos.topicList.NewTopicList
import com.huanchengfly.tieba.post.ui.page.Destination
import com.huanchengfly.tieba.post.ui.page.main.explore.hot.TopicTag
import com.huanchengfly.tieba.post.ui.page.main.explore.hot.TopicTagType
import com.huanchengfly.tieba.post.ui.utils.rememberScrollOrientationConnection
import com.huanchengfly.tieba.post.ui.widgets.compose.BlurScaffold
import com.huanchengfly.tieba.post.core.ui.component.M3ETopAppBar
import com.huanchengfly.tieba.post.core.ui.component.M3EPillTag
import com.huanchengfly.tieba.post.core.ui.util.m3eSmoothScrollToTop
import com.huanchengfly.tieba.post.core.designsystem.theme.m3eCardContainer
import com.huanchengfly.tieba.post.core.designsystem.theme.m3eElevatedContainer
import com.huanchengfly.tieba.post.core.designsystem.theme.m3ePageCanvas
import com.huanchengfly.tieba.post.core.designsystem.theme.M3ERadius
import androidx.compose.foundation.shape.RoundedCornerShape
import com.huanchengfly.tieba.post.ui.widgets.compose.Container
import com.huanchengfly.tieba.post.ui.widgets.compose.DefaultBackToTopFAB
import com.huanchengfly.tieba.post.ui.widgets.compose.MyLazyColumn
import com.huanchengfly.tieba.post.ui.widgets.compose.NetworkImage
import com.huanchengfly.tieba.post.ui.widgets.compose.PullToRefreshBox
import com.huanchengfly.tieba.post.ui.widgets.compose.Sizes
import com.huanchengfly.tieba.post.ui.widgets.compose.states.StateScreen
import com.huanchengfly.tieba.post.utils.StringUtil.getShortNumString
import kotlinx.coroutines.launch

@Composable
private fun TopicImage(
    index: Int,
    imageUri: String,
) {
    val boxModifier = if (index < 3) {
        Modifier
            .fillMaxWidth()
            .aspectRatio(2.39f)
            .clip(RoundedCornerShape(M3ERadius.Media))
    } else {
        Modifier
            .size(Sizes.Medium)
            .clip(RoundedCornerShape(M3ERadius.Small))
    }
    Box(modifier = boxModifier) {
        NetworkImage(
            modifier = Modifier.fillMaxSize(),
            imageUrl = imageUri,
        )

        Text(
            text = "${index + 1}",
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            color = if (index < 3) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
            fontFamily = BebasFamily,
            modifier = Modifier
                .align(Alignment.TopStart)
                .background(
                    color = when (index) {
                        0 -> RedA700
                        1 -> OrangeA700
                        2 -> YellowA700
                        else -> MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.85f)
                    },
                    shape = RoundedCornerShape(topStart = M3ERadius.Small, bottomEnd = M3ERadius.ExtraSmall),
                )
                .padding(horizontal = 8.dp, vertical = 4.dp),
        )
    }
}

@Composable
private fun TopicBody(
    index: Int,
    item: NewTopicList
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = item.topic_name,
                modifier = Modifier.weight(1.0f),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            when (item.topic_tag) {
                2 -> TopicTag(isHot = true)
                1 -> TopicTag(isHot = false)
                3 -> TopicTag(tagType = TopicTagType.Boiling)
            }
        }
        Text(
            text = item.topic_desc,
            maxLines = if (index < 3) 3 else 1,
            overflow = TextOverflow.Ellipsis,
            style = MaterialTheme.typography.bodyMedium
        )
        M3EPillTag(
            text = stringResource(id = R.string.hot_num, item.discuss_num.getShortNumString()),
            containerColor = MaterialTheme.colorScheme.m3eElevatedContainer,
            contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 4.dp),
        )
    }
}

@Composable
private fun HotTopicList(
    uiState: HotTopicListUiState,
    onRefresh: () -> Unit = {},
    onTopicClicked: (NewTopicList) -> Unit = {},
    navigateUp: () -> Unit = {},
) {
    val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()
    val coroutineScope = rememberCoroutineScope()

    StateScreen(
        isEmpty = uiState.topicList.isEmpty(),
        isLoading = uiState.isRefreshing && uiState.topicList.isEmpty(),
        error = uiState.error,
        onReload = onRefresh
    ) {
        val lazyListState = rememberLazyListState()
        val scrollOrientationConnection = rememberScrollOrientationConnection()

        BlurScaffold(
            backgroundColor = MaterialTheme.colorScheme.m3ePageCanvas,
            topHazeBlock = {
                blurEnabled = scrollBehavior.isOverlapping
            },
            topBar = {
                M3ETopAppBar(
                    title = stringResource(id = R.string.title_hot_message_list),
                    onBack = navigateUp,
                    scrollBehavior = scrollBehavior,
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.m3ePageCanvas,
                        scrolledContainerColor = MaterialTheme.colorScheme.m3ePageCanvas,
                    ),
                )
            },
            floatingActionButton = {
                val fabVisible by remember {
                    computedStateOf { lazyListState.canScrollBackward && scrollOrientationConnection.isScrollingForward }
                }
                DefaultBackToTopFAB(visible = fabVisible) {
                    coroutineScope.launch {
                        lazyListState.m3eSmoothScrollToTop()
                        scrollBehavior.state.contentOffset = 0f
                    }
                }
            },
        ) { contentPaddings ->
            Container {
                PullToRefreshBox(
                    modifier = Modifier.fillMaxSize(),
                    isRefreshing = uiState.isRefreshing,
                    onRefresh = onRefresh,
                    contentPadding = contentPaddings,
                ) {
                    MyLazyColumn(
                        state = lazyListState,
                        modifier = Modifier
                            .nestedScroll(connection = scrollOrientationConnection)
                            .nestedScroll(scrollBehavior.nestedScrollConnection),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        contentPadding = contentPaddings + PaddingValues(
                            horizontal = 16.dp,
                            vertical = 12.dp,
                        ),
                    ) {
                        item {
                            Spacer(modifier = Modifier.height(8.dp))
                        }

                        itemsIndexed(
                            items = uiState.topicList,
                            key = { _, item -> item.topic_id },
                        ) { index, item ->
                            val topicClickedListener: () -> Unit = { onTopicClicked(item) }

                            androidx.compose.material3.Surface(
                                onClick = topicClickedListener,
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(M3ERadius.Card),
                                color = MaterialTheme.colorScheme.m3eCardContainer,
                            ) {
                                if (index < 3) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        TopicImage(index = index, imageUri = item.topic_image)
                                        TopicBody(index = index, item = item)
                                    }
                                } else {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    ) {
                                        TopicImage(index = index, imageUri = item.topic_image)
                                        Box(modifier = Modifier.weight(1f)) {
                                            TopicBody(index = index, item = item)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun HotTopicListPage(
    onBack: () -> Unit,
    onNavigateHotTopic: (Destination.HotTopicDetail) -> Unit,
    viewModel: HotTopicListViewModel = hiltViewModel<HotTopicListViewModel>(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    viewModel.uiEvent.collectCommonUiEventWithLifecycle()

    HotTopicList(
        uiState = uiState,
        onRefresh = viewModel::onRefresh,
        onTopicClicked = { item ->
            onNavigateHotTopic(Destination.HotTopicDetail(item.topic_id, item.topic_name))
        },
        navigateUp = onBack,
    )
}
