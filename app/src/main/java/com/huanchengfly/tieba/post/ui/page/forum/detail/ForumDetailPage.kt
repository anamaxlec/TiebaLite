package com.huanchengfly.tieba.post.ui.page.forum.detail

import androidx.annotation.StringRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.isTraversalGroup
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.core.designsystem.theme.BebasFamily
import com.huanchengfly.tieba.post.core.designsystem.theme.TiebaLiteTheme
import com.huanchengfly.tieba.post.core.designsystem.theme.m3ePageCanvas
import com.huanchengfly.tieba.post.core.ui.component.Chip
import com.huanchengfly.tieba.post.core.ui.modifier.clickableNoIndication
import com.huanchengfly.tieba.post.ui.models.forum.ForumManager
import com.huanchengfly.tieba.post.ui.page.forum.detail.ForumDetailViewModel.Companion.ForumDetailVmFactory
import com.huanchengfly.tieba.post.ui.page.photoview.PhotoViewActivity
import com.huanchengfly.tieba.post.ui.widgets.compose.Avatar
import com.huanchengfly.tieba.post.ui.widgets.compose.BackNavigationIcon
import com.huanchengfly.tieba.post.ui.widgets.compose.Sizes
import com.huanchengfly.tieba.post.ui.widgets.compose.states.StateScreen
import com.huanchengfly.tieba.post.utils.StringUtil.getShortNumString

@Composable
fun ForumDetailPage(
    forumName: String,
    onManagerClicked: (uid: Long) -> Unit,
    onBack: () -> Unit,
    viewModel: ForumDetailViewModel = hiltViewModel<ForumDetailViewModel, ForumDetailVmFactory> {
        it.create(forumName)
    },
) {
    val uiState by viewModel.state.collectAsStateWithLifecycle()

    Scaffold(
        containerColor = MaterialTheme.colorScheme.m3ePageCanvas,
        topBar = {
            com.huanchengfly.tieba.post.core.ui.component.M3ETopAppBar(
                title = stringResource(id = R.string.title_forum_info),
                onBack = onBack,
            )
        }
    ) { paddingValues ->
        StateScreen(
            modifier = Modifier.fillMaxSize(),
            error = uiState.error,
            isLoading = uiState.isLoading,
            onReload = viewModel::reload,
            screenPadding = paddingValues,
        ) {
            val forumDetail = uiState.detail ?: return@StateScreen
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .padding(horizontal = 16.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                ForumDetailContent(
                    avatar = forumDetail.avatar,
                    name = forumDetail.name,
                    memberCount = forumDetail.memberCount,
                    threadCount = forumDetail.threadCount,
                    postCount = forumDetail.postCount
                )

                com.huanchengfly.tieba.post.core.designsystem.component.M3EGroupedSection(
                    title = stringResource(id = R.string.title_forum_intro),
                ) {
                    com.huanchengfly.tieba.post.core.designsystem.component.M3EGroupedCard {
                        if (forumDetail.slogan.isNotEmpty()) {
                            Text(
                                text = forumDetail.slogan,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                        }
                        if (forumDetail.intro != null) {
                            Text(
                                text = forumDetail.intro!!,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }

                if (forumDetail.managers != null) {
                    com.huanchengfly.tieba.post.core.designsystem.component.M3EGroupedSection(
                        title = stringResource(id = R.string.title_forum_manager),
                    ) {
                        com.huanchengfly.tieba.post.core.designsystem.component.M3EGroupedCard {
                            LazyRow {
                                items(forumDetail.managers, key = { it.id }) {
                                    ManagerItem(manager = it) {
                                        onManagerClicked(it.id)
                                    }
                                }
                            }
                        }
                    }
                } else {
                    com.huanchengfly.tieba.post.core.ui.component.M3EPillTag(text = stringResource(id = R.string.title_forum_manager_none))
                }
            }
        }
    }
}

@Composable
private fun ForumDetailContent(
    avatar: String,
    name: String,
    memberCount: Int,
    threadCount: Int,
    postCount: Int
) {
    val context = LocalContext.current
    val photoViewer = com.huanchengfly.tieba.post.core.ui.photoview.LocalPhotoViewerController.current
    var avatarBounds by androidx.compose.runtime.remember {
        androidx.compose.runtime.mutableStateOf<androidx.compose.ui.geometry.Rect?>(null)
    }
    val sourceKey = androidx.compose.runtime.remember(name, avatar) { "forum_detail_avatar_${name}_${avatar.hashCode()}" }
    val isHiddenByViewer = photoViewer?.activeSourceKey == sourceKey
    Row(
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Avatar(
            data = avatar,
            size = Sizes.Medium,
            modifier = Modifier
                .onGloballyPositioned { coords ->
                    if (coords.isAttached) avatarBounds = coords.boundsInWindow()
                }
                .graphicsLayer { alpha = if (isHiddenByViewer) 0f else 1f }
                .clickableNoIndication {
                    if (photoViewer != null) {
                        photoViewer.openSinglePhoto(
                            url = avatar,
                            picId = com.huanchengfly.tieba.post.utils.ImageUtil.getPicId(avatar),
                            source = avatarBounds?.let {
                                com.huanchengfly.tieba.post.core.ui.photoview.PhotoLaunchSource(
                                    boundsInWindow = it,
                                    isCircle = true,
                                    thumbnailUrl = avatar,
                                    aspectRatio = 1f,
                                    sourceKey = sourceKey,
                                )
                            },
                        )
                    } else {
                        PhotoViewActivity.launchSinglePhoto(context, url = avatar)
                    }
                },
        )
        Text(
            text = stringResource(id = R.string.title_forum, name),
            style = MaterialTheme.typography.titleLarge
        )
    }

    com.huanchengfly.tieba.post.core.ui.component.M3EStatPillBar(
        stats = listOf(
            com.huanchengfly.tieba.post.core.ui.component.M3EStatItem(
                value = memberCount.getShortNumString(),
                label = stringResource(R.string.text_stat_follow),
            ),
            com.huanchengfly.tieba.post.core.ui.component.M3EStatItem(
                value = threadCount.getShortNumString(),
                label = stringResource(R.string.text_stat_threads),
            ),
            com.huanchengfly.tieba.post.core.ui.component.M3EStatItem(
                value = postCount.getShortNumString(),
                label = stringResource(R.string.text_stat_posts),
            ),
        ),
    )
}

@Composable
private fun IntroItem(modifier: Modifier = Modifier, slogan: String, intro: String?) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Chip(text = stringResource(id = R.string.title_forum_intro))

        Text(
            text = slogan,
            modifier = Modifier.padding(horizontal = 16.dp),
            style = MaterialTheme.typography.bodyLarge
        )

        if (intro != null) {
            Text(
                text = intro,
                modifier = Modifier.padding(horizontal = 16.dp),
                style = MaterialTheme.typography.bodyLarge
            )
        }
    }
}

@Composable
private fun ManagerItem(
    modifier: Modifier = Modifier,
    manager: ForumManager,
    onClick: () -> Unit
) {
    Column(
        modifier = modifier
            .clip(MaterialTheme.shapes.medium)
            .semantics {
                role = Role.Image
                isTraversalGroup = true
                contentDescription = manager.name
            }
            .clickable(onClick = onClick)
            .padding(6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Avatar(data = manager.avatarUrl, size = Sizes.Medium)
        Text(text = manager.name, modifier = Modifier.padding(top = 4.dp))
    }
}

@Composable
private fun RowScope.StatCardItem(statNum: Int, @StringRes statTitle: Int) {
    Column(
        modifier = Modifier.weight(1f),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = statNum.getShortNumString(),
            fontFamily = BebasFamily,
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(text = stringResource(statTitle), fontSize = 14.sp)
    }
}

@Preview("ForumDetailPage", backgroundColor = 0xFFFFFFFF, showBackground = true)
@Composable
fun PreviewForumDetailPage() {
    TiebaLiteTheme {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            ForumDetailContent(
                avatar = "",
                name = "minecraft",
                memberCount = 2520287,
                threadCount = 31531580,
                postCount = 10297773,
            )
            IntroItem(
                slogan = "位于百度贴吧的像素点之家",
                intro = "minecraft……"
            )
        }
    }
}