package com.huanchengfly.tieba.post.ui.page.thread

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import com.huanchengfly.tieba.post.ui.page.user.sharedUserAvatar
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.fastForEach
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.core.ui.context.LocalHabitSettings
import com.huanchengfly.tieba.post.core.designsystem.theme.M3EGroupPosition
import com.huanchengfly.tieba.post.core.designsystem.theme.m3eCardContainer
import com.huanchengfly.tieba.post.core.designsystem.theme.m3eGroupedItemContainer
import com.huanchengfly.tieba.post.core.designsystem.theme.m3eGroupedShape
import com.huanchengfly.tieba.post.core.designsystem.theme.m3ePageCanvas
import com.huanchengfly.tieba.post.core.designsystem.util.isDarkScheme
import com.huanchengfly.tieba.post.core.ui.component.M3EPillTag
import com.huanchengfly.tieba.post.core.ui.modifier.clickableNoIndication
import com.huanchengfly.tieba.post.core.ui.modifier.withNonNull
import com.huanchengfly.tieba.post.ui.common.LocalThreadReadingLineHeight
import com.huanchengfly.tieba.post.ui.models.PostData
import com.huanchengfly.tieba.post.ui.models.SubPostItemData
import com.huanchengfly.tieba.post.ui.page.subposts.PostLikeButton
import com.huanchengfly.tieba.post.ui.widgets.compose.Avatar
import com.huanchengfly.tieba.post.ui.widgets.compose.BlockTip
import com.huanchengfly.tieba.post.ui.widgets.compose.BlockableContent
import com.huanchengfly.tieba.post.ui.widgets.compose.LongClickMenu
import com.huanchengfly.tieba.post.ui.widgets.compose.MenuScope
import com.huanchengfly.tieba.post.ui.widgets.compose.PbContentText
import com.huanchengfly.tieba.post.ui.widgets.compose.Sizes
import com.huanchengfly.tieba.post.utils.DateTimeUtils
import com.huanchengfly.tieba.post.utils.LocalAccount
import com.huanchengfly.tieba.post.utils.StringUtil

/** Avatar size for clean, badge-free floor headers. */
internal val ThreadAvatarSize: androidx.compose.ui.unit.Dp = 36.dp

@Deprecated("Avatar sticky offsets are now per-row without overlapping floor badges", ReplaceWith("0.dp"))
internal val FloorBadgePaddingTop = 0.dp

internal val PostContainerPadding = PaddingValues(horizontal = 12.dp, vertical = 11.dp)

/** Avatar width (36.dp) + nickname gap (10.dp): content left-aligns to nickname when indented. */
internal val PostIndentWidth: androidx.compose.ui.unit.Dp = ThreadAvatarSize + 10.dp

@Immutable
internal class PostClickListeners(
    val onUserClick: (PostData) -> Unit,
    val onLikeClick: ((PostData) -> Unit)? = null,
    val onReplyClick: ((PostData) -> Unit)? = null,
    val onSubPostReplyClick: ((PostData, SubPostItemData) -> Unit)? = null,
    val onOpenSubPosts: ((PostData, subPostId: Long) -> Unit)? = null,
    val onMenuCopyClick: (String) -> Unit,
    val onMenuFavoriteClick: ((PostData) -> Unit)? = null,
    val onMenuDeleteClick: ((PostData) -> Unit)? = null,
    val onMenuReportClick: ((postId: Long) -> Unit)? = null,
    val onMenuOnlyAuthorClick: ((PostData) -> Unit)? = null,
)

private fun PostClickListeners.postMenuItems(
    post: PostData,
    isCollected: Boolean,
): @Composable MenuScope.() -> Unit = {
    if (onReplyClick != null) {
        TextMenuItem(text = R.string.btn_reply, onClick = { onReplyClick(post) })
    }

    if (onMenuOnlyAuthorClick != null && post.floor != 1) {
        TextMenuItem(text = stringResource(R.string.menu_only_author)) {
            onMenuOnlyAuthorClick(post)
        }
    }

    TextMenuItem(text = R.string.menu_copy) {
        onMenuCopyClick(if (post.floor == 1) post.title + "\n" + post.plainText else post.plainText)
    }

    if (onMenuReportClick != null) {
        TextMenuItem(text = R.string.title_report, onClick = { onMenuReportClick(post.id) })
    }

    if (onMenuFavoriteClick != null) {
        TextMenuItem(
            text = if (isCollected) R.string.title_collect_on else R.string.title_collect_floor,
            onClick = { onMenuFavoriteClick(post) }
        )
    }
    if (onMenuDeleteClick != null && post.author.id == LocalAccount.current?.uid) {
        TextMenuItem(text = R.string.title_delete, onClick = { onMenuDeleteClick(post) })
    }
}

/**
 * Clean M3E forum reading layout:
 * - Floor 1 (OP) is a reader-style "front page" surface: wide 8dp outer margins, comfortable 16dp text margins,
 *   prominent title first, clean author strip (avatar + name + tiny Lz tag, meta line with time · IP),
 *   soft monospaced-like floor number aligned on the right (`1L`), and ~1.52x reading line height.
 * - Replies are compact 8dp-margin / 2dp-gap segmented cards (`[position]` = Top/Middle/Bottom/Single)
 *   with `12.dp x 10.dp` inner padding, `12.dp` inner surface sub-post preview containers, and inline like button.
 */
@Composable
internal fun PostCard(
    post: PostData,
    immersiveMode: Boolean = false,
    isCollected: Boolean = false,
    clickListeners: PostClickListeners,
    position: M3EGroupPosition = M3EGroupPosition.Single,
    isHighlighted: Boolean = false,
) {
    val context = LocalContext.current
    val isOp = post.floor == 1
    val author = post.author
    // Card outer margin and rounded corners always stay Flare-grade (4.dp horizontal, 14/4dp shape).
    val shape: androidx.compose.ui.graphics.Shape = if (isOp) {
        RoundedCornerShape(12.dp)
    } else {
        m3eGroupedShape(position = position, outerRadius = 14.dp, innerRadius = 4.dp)
    }
    val cardColor by animateColorAsState(
        targetValue = if (isHighlighted) {
            MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.55f)
        } else {
            MaterialTheme.colorScheme.m3eCardContainer
        },
        animationSpec = tween(durationMillis = if (isHighlighted) 180 else 420),
        label = "PostHighlightColor",
    )

    BlockableContent(
        blocked = post.blocked,
        modifier = Modifier.fillMaxWidth(),
        blockedTip = {
            BlockTip {
                Text(stringResource(id = R.string.tip_blocked_post, post.floor))
            }
        },
        hideBlockedContent = immersiveMode,
    ) {
        LongClickMenu(
            menuContent = remember(post, isCollected) {
                clickListeners.postMenuItems(post, isCollected)
            },
            indication = null,
            shape = shape,
        ) {
            Surface(
                modifier = Modifier
                    .padding(horizontal = 4.dp)
                    .fillMaxWidth(),
                shape = shape,
                color = cardColor,
            ) {
                var floorHeight by remember { mutableIntStateOf(0) }
                Column(
                    modifier = Modifier
                        .padding(
                            horizontal = 12.dp,
                            vertical = if (isOp) 12.dp else 11.dp,
                        )
                        .onSizeChanged { floorHeight = it.height },
                    verticalArrangement = Arrangement.spacedBy(if (isOp) 10.dp else 8.dp),
                ) {
                    if (isOp) {
                        // Title-first reader front page
                        if (!post.title.isNullOrEmpty()) {
                            Text(
                                text = post.title,
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                                lineHeight = 29.sp,
                                letterSpacing = 0.1.sp,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }

                    if (!immersiveMode) {
                        PostAuthorRow(
                            post = post,
                            isCollected = isCollected,
                            floorHeight = floorHeight,
                            onUserClick = { clickListeners.onUserClick(post) },
                            onLikeClick = clickListeners.onLikeClick?.takeIf { !isOp }?.let {
                                { clickListeners.onLikeClick(post) }
                            },
                        )
                    }

                    val indentContent = com.huanchengfly.tieba.post.core.ui.context.LocalUISettings.current.let {
                        !it.fullWidthContent
                    } && !isOp
                    Column(
                        verticalArrangement = Arrangement.spacedBy(if (isOp) 10.dp else 8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .then(
                                if (indentContent) Modifier.padding(start = PostIndentWidth)
                                else Modifier
                            ),
                    ) {
                        AnimatedVisibility(isCollected) {
                            M3EPillTag(
                                text = stringResource(id = R.string.title_collected_floor),
                                leadingIcon = Icons.Rounded.Star,
                                containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                                contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                            )
                        }

                        CompositionLocalProvider(
                            LocalThreadReadingLineHeight provides if (isOp) 25.sp else 23.sp,
                        ) {
                            post.contentRenders.fastForEach {
                                it.Render()
                            }
                        }

                        if (!post.subPosts.isNullOrEmpty() && !immersiveMode) {
                            SubPostContent(post, clickListeners, modifier = Modifier.fillMaxWidth())
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PostAuthorRow(
    post: PostData,
    isCollected: Boolean,
    floorHeight: Int,
    onUserClick: () -> Unit,
    onLikeClick: (() -> Unit)?,
) {
    val context = LocalContext.current
    val author = post.author
    val levelColor = Color(com.huanchengfly.tieba.post.utils.ColorUtils.getIconColorByLevel(author.levelId))
    val isOp = post.floor == 1
    val userTransitionKey = remember(post.id, author.id) {
        com.huanchengfly.tieba.post.core.ui.animation.HeroTransitionKeys.postUser(post.id, author.id)
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Avatar(
            modifier = Modifier
                .size(ThreadAvatarSize)
                .sharedUserAvatar(userTransitionKey)

                .clickableNoIndication(onClick = onUserClick),
            data = author.avatarUrl.ifEmpty { StringUtil.getAvatarUrl(author.portrait) },
            contentDescription = author.nameShow.ifEmpty { author.name },
        )

        Spacer(modifier = Modifier.width(10.dp))

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = author.userShowBothName ?: author.nameShow,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                if (author.isLz) {
                    Text(
                        text = stringResource(id = R.string.tip_lz),
                        style = MaterialTheme.typography.labelSmall,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier
                            .background(MaterialTheme.colorScheme.primaryContainer, RoundedCornerShape(4.dp))
                            .padding(horizontal = 4.dp, vertical = 1.dp),
                    )
                } else {
                    Text(
                        text = "Lv.${author.levelId}",
                        style = MaterialTheme.typography.labelSmall,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Medium,
                        color = levelColor,
                    )
                }
                if (!author.bawuType.isNullOrBlank()) {
                    Text(
                        text = author.bawuType,
                        style = MaterialTheme.typography.labelSmall,
                        fontSize = 10.sp,
                        color = MaterialTheme.colorScheme.tertiary,
                    )
                }
            }

            Text(
                text = buildString {
                    if (post.time != 0L) {
                        append(DateTimeUtils.getRelativeTimeString(context, post.time))
                    }
                    if (author.ip.isNotEmpty()) {
                        if (isNotEmpty()) append(" · ")
                        append(author.ip)
                    }
                },
                style = MaterialTheme.typography.bodySmall,
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        Spacer(modifier = Modifier.width(8.dp))

        if (onLikeClick != null && !LocalHabitSettings.current.hideLike) {
            PostLikeButton(like = post.like, onClick = onLikeClick)
            Spacer(modifier = Modifier.width(6.dp))
        }

        Text(
            text = "${post.floor}L",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 0.3.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
        )
    }
}

@Composable
private fun SubPostContent(
    post: PostData,
    clickListeners: PostClickListeners,
    modifier: Modifier = Modifier,
) {
    if (post.subPosts.isNullOrEmpty() || clickListeners.onOpenSubPosts == null) return

    val subPostContainerColor = if (MaterialTheme.colorScheme.isDarkScheme) {
        MaterialTheme.colorScheme.surfaceContainer
    } else {
        MaterialTheme.colorScheme.surfaceContainerLow
    }
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = subPostContainerColor,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            post.subPosts.fastForEach { item ->
                BlockableContent(
                    blocked = item.blocked,
                    blockedTip = {
                        Text(
                            text = stringResource(id = R.string.tip_blocked_sub_post),
                            modifier = Modifier.fillMaxWidth(),
                            style = MaterialTheme.typography.labelLarge,
                        )
                    },
                    hideBlockedContent = false // filtered in repository
                ) {
                    SubPostItem(
                        subPost = item,
                        modifier = Modifier.fillMaxWidth(),
                        onReplyClick = clickListeners.onSubPostReplyClick?.let {
                            { it.invoke(post, item) }
                        },
                        onOpenSubPosts = { subPostId ->
                            clickListeners.onOpenSubPosts(post, subPostId)
                        },
                        onMenuCopyClick = clickListeners.onMenuCopyClick
                    )
                }
            }

            if (post.subPostNumber <= post.subPosts.size) return@Column
            Text(
                text = stringResource(R.string.open_all_sub_posts, post.subPostNumber),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(6.dp))
                    .clickable {
                        clickListeners.onOpenSubPosts(post, 0)
                    }
                    .padding(vertical = 2.dp),
                color = MaterialTheme.colorScheme.primary,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
            )
        }
    }
}

@Composable
private fun SubPostItem(
    subPost: SubPostItemData,
    modifier: Modifier = Modifier,
    onReplyClick: (() -> Unit)? = null,
    onOpenSubPosts: (Long) -> Unit = {},
    onMenuCopyClick: (String) -> Unit = {},
    onMenuReportClick: ((subPostId: Long) -> Unit)? = null,
) {
    LongClickMenu(
        menuContent = {
            if (onReplyClick != null) {
                TextMenuItem(text = R.string.title_reply, onClick = onReplyClick)
            }
            TextMenuItem(text = R.string.menu_copy) {
                onMenuCopyClick(subPost.plainText)
            }
            if (onMenuReportClick != null) {
                TextMenuItem(text = R.string.title_report) {
                    onMenuReportClick(subPost.id)
                }
            }
        },
        onClick = { onOpenSubPosts(subPost.id) },
    ) {
        PbContentText(
            text = subPost.abstractContent!!,
            modifier = modifier,
            overflow = TextOverflow.Ellipsis,
            maxLines = 4,
            lineSpacing = 1.sp,
            style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 19.sp),
        )
    }
}
