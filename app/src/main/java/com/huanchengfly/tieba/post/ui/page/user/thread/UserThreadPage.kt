package com.huanchengfly.tieba.post.ui.page.user.thread

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.arch.onGlobalEvent
import com.huanchengfly.tieba.post.core.designsystem.theme.TiebaLiteTheme
import com.huanchengfly.tieba.post.core.designsystem.theme.M3ERadius
import com.huanchengfly.tieba.post.core.designsystem.theme.M3ESpacing
import com.huanchengfly.tieba.post.core.designsystem.theme.m3eCardContainer
import com.huanchengfly.tieba.post.core.ui.util.toastShort
import com.huanchengfly.tieba.post.ui.models.Author
import com.huanchengfly.tieba.post.ui.models.SimpleForum
import com.huanchengfly.tieba.post.ui.models.ThreadItem
import com.huanchengfly.tieba.post.ui.page.Destination
import com.huanchengfly.tieba.post.ui.page.main.explore.createThreadClickListeners
import com.huanchengfly.tieba.post.ui.page.thread.ThreadLikeUiEvent
import com.huanchengfly.tieba.post.ui.page.user.thread.UserThreadViewModel.Companion.UserThreadVmFactory
import com.huanchengfly.tieba.post.ui.widgets.compose.Card
import com.huanchengfly.tieba.post.ui.widgets.compose.Container
import com.huanchengfly.tieba.post.ui.widgets.compose.PbContentText
import com.huanchengfly.tieba.post.ui.widgets.compose.SwipeUpLazyLoadColumn
import com.huanchengfly.tieba.post.ui.widgets.compose.ThreadContentType
import com.huanchengfly.tieba.post.ui.widgets.compose.ThreadMedia
import com.huanchengfly.tieba.post.ui.widgets.compose.UserHeader
import com.huanchengfly.tieba.post.ui.widgets.compose.defaultBottomIndicator
import com.huanchengfly.tieba.post.ui.widgets.compose.states.StateScreen
import com.huanchengfly.tieba.post.utils.DateTimeUtils

@Composable
fun UserThreadPage(
    uid: Long,
    fluid: Boolean = false,
    lazyListState: LazyListState = rememberLazyListState(),
    onNavigate: (Destination) -> Unit,
    viewModel: UserThreadViewModel = hiltViewModel<UserThreadViewModel, UserThreadVmFactory> { it.create(uid) },
) {
    val context = LocalContext.current
    val threadClickListeners = remember { createThreadClickListeners(onNavigate) }
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    onGlobalEvent<ThreadLikeUiEvent> {
        context.toastShort(it.toMessage(context))
    }

    StateScreen(
        isEmpty = uiState.isEmpty,
        isLoading = uiState.isRefreshing,
        error = uiState.error,
        onReload = viewModel::onRefresh,
        screenPadding = PaddingValues.Zero,
    ) {
        Container(fluid = fluid) {
            val data = uiState.data
            val fullWidth = com.huanchengfly.tieba.post.core.ui.context.LocalUISettings.current.fullWidthCard
            val cardShape = com.huanchengfly.tieba.post.core.ui.theme.m3eFeedCardShape(com.huanchengfly.tieba.post.core.designsystem.theme.M3EGroupPosition.Single)
            val hasMore = uiState.hasMore

            SwipeUpLazyLoadColumn(
                modifier = Modifier.fillMaxSize(),
                state = lazyListState,
                contentPadding = PaddingValues(
                    start = com.huanchengfly.tieba.post.core.ui.theme.m3eFeedOuterHorizontalPadding,
                    end = com.huanchengfly.tieba.post.core.ui.theme.m3eFeedOuterHorizontalPadding,
                    top = 4.dp,
                    bottom = M3ESpacing.Xxl,
                ),
                verticalArrangement = Arrangement.spacedBy(com.huanchengfly.tieba.post.core.ui.theme.m3eFeedCardVerticalGap),
                isLoading = uiState.isLoadingMore,
                onLazyLoad = viewModel::onLoadMore.takeIf { hasMore },
                bottomIndicator = defaultBottomIndicator,
            ) {
                itemsIndexed(data, key = { _, it -> it.id }, ThreadContentType) { _, thread ->
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = com.huanchengfly.tieba.post.core.ui.theme.m3eFeedOuterHorizontalPadding)
                            .animateItem(),
                        shape = com.huanchengfly.tieba.post.core.ui.theme.m3eFeedCardShape(com.huanchengfly.tieba.post.core.designsystem.theme.M3EGroupPosition.Single),
                        color = MaterialTheme.colorScheme.m3eCardContainer,
                        contentColor = MaterialTheme.colorScheme.onSurface,
                    ) {
                        UserThread(
                            thread = thread,
                            onClick = threadClickListeners.onClicked,
                            onClickForum = threadClickListeners.onForumClicked,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun UserThread(
    modifier: Modifier = Modifier,
    thread: ThreadItem,
    onClick: (ThreadItem) -> Unit,
    onClickForum: (ThreadItem) -> Unit,
) {
    val context = LocalContext.current
    val (forumId, forumName, _) = thread.simpleForum

    Card(
        modifier = modifier,
        header = {
            UserHeader(
                name = thread.author.name,
                avatar = thread.author.avatarUrl,
                desc = remember { DateTimeUtils.getRelativeTimeString(context, thread.lastTimeMill) },
            ) {
                Surface(
                    onClick = { onClickForum(thread) },
                    shape = MaterialTheme.shapes.extraSmall,
                    color = MaterialTheme.colorScheme.secondaryContainer,
                ) {
                    Text(
                        text = stringResource(id = R.string.title_forum_name, forumName),
                        modifier = Modifier.padding(4.dp),
                        maxLines = 1,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
        },
        content = {
            if (!thread.content.isNullOrEmpty()) {
                PbContentText(
                    text = thread.content,
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(modifier),
                    fontSize = 15.sp,
                    lineSpacing = 0.8.sp,
                    overflow = TextOverflow.Ellipsis,
                    maxLines = 5,
                    style = MaterialTheme.typography.bodyLarge
                )
            }

            ThreadMedia(
                forumId = forumId,
                forumName = forumName,
                threadId = thread.id,
                medias = thread.medias ?: emptyList(),
                videoInfo = thread.video,
            )
        },
        onClick = { onClick(thread) },
    )
}

@Preview("UserThreadPreview")
@Composable
private fun UserThreadPreview() = TiebaLiteTheme {
    Surface {
        UserThread(
            thread = ThreadItem(
                author = Author(0, name = "User", avatarUrl = ""),
                title = "预览",
                lastTimeMill = System.currentTimeMillis(),
                simpleForum = SimpleForum(-1, "测试", null)
            ),
            onClick = {},
            onClickForum = {},
        )
    }
}
