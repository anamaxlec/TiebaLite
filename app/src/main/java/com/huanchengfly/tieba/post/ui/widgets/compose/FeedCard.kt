package com.huanchengfly.tieba.post.ui.widgets.compose

import androidx.compose.foundation.Indication
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.OndemandVideo
import androidx.compose.material.icons.rounded.Photo
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PhotoSizeSelectActual
import androidx.compose.material.icons.rounded.PictureInPictureAlt
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DividerDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.NonRestartableComposable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.movableContentOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onVisibilityChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.fastForEach
import androidx.media3.exoplayer.ExoPlayer
import com.google.accompanist.placeholder.PlaceholderHighlight
import com.huanchengfly.tieba.post.App
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.activities.VideoViewActivity
import com.huanchengfly.tieba.post.api.models.protos.aspectRatio
import com.huanchengfly.tieba.post.api.models.protos.buildRenders
import com.huanchengfly.tieba.post.api.models.protos.getPicUrl
import com.huanchengfly.tieba.post.api.models.protos.isExpired
import com.huanchengfly.tieba.post.arch.GlobalEvent
import com.huanchengfly.tieba.post.arch.ImmutableHolder
import com.huanchengfly.tieba.post.arch.emitGlobalEvent
import com.huanchengfly.tieba.post.arch.wrapImmutable
import com.huanchengfly.tieba.post.core.common.ktx.unsafeLazy
import com.huanchengfly.tieba.post.core.designsystem.theme.m3eCardContainer
import com.huanchengfly.tieba.post.core.designsystem.theme.M3ERadius
import com.huanchengfly.tieba.post.core.designsystem.theme.TiebaLiteTheme
import com.huanchengfly.tieba.post.core.media.PreviewVideoPlayer
import com.huanchengfly.tieba.post.core.media.VideoThumbnail
import com.huanchengfly.tieba.post.core.media.state.LocalVideoPreviewState
import com.huanchengfly.tieba.post.core.media.util.MediaUtil
import com.huanchengfly.tieba.post.core.network.model.protos.Media
import com.huanchengfly.tieba.post.core.network.model.protos.OriginThreadInfo
import com.huanchengfly.tieba.post.core.network.model.protos.VideoInfo
import com.huanchengfly.tieba.post.core.ui.ProvideContentColorTextStyle
import com.huanchengfly.tieba.post.core.ui.component.M3EPillTag
import com.huanchengfly.tieba.post.core.ui.animation.HeroTransitionKeys
import com.huanchengfly.tieba.post.core.ui.animation.LocalFeedHeroScope
import com.huanchengfly.tieba.post.ui.common.threadContainerSharedBounds
import com.huanchengfly.tieba.post.core.ui.context.LocalHabitSettings
import com.huanchengfly.tieba.post.ui.sharedForumAvatar
import com.huanchengfly.tieba.post.core.ui.layout.isWindowWidthCompact
import com.huanchengfly.tieba.post.core.ui.modifier.block
import com.huanchengfly.tieba.post.core.ui.modifier.clickableNoIndication
import com.huanchengfly.tieba.post.core.ui.modifier.onCase
import com.huanchengfly.tieba.post.core.ui.modifier.onNotNull
import com.huanchengfly.tieba.post.core.ui.util.ThemeUtil
import com.huanchengfly.tieba.post.ui.models.Author
import com.huanchengfly.tieba.post.ui.models.SimpleForum
import com.huanchengfly.tieba.post.ui.models.ThreadItem
import com.huanchengfly.tieba.post.ui.models.ThreadReadUiState
import com.huanchengfly.tieba.post.ui.models.ThreadTitleVisual
import com.huanchengfly.tieba.post.ui.utils.getPhotoViewData
import com.huanchengfly.tieba.post.utils.DateTimeUtils
import com.huanchengfly.tieba.post.utils.EmoticonUtil.emoticonString
import com.huanchengfly.tieba.post.utils.TiebaUtil
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import kotlin.math.max
import kotlin.math.min
import com.huanchengfly.tieba.post.core.media.R as MediaUiR

enum class FeedType {
    Top, PlainText, SingleMedia, MultiMedia, Video
}

val ThreadContentType: (index: Int, item: ThreadItem) -> FeedType by unsafeLazy {
    { _, item ->
        when {
            item.isTop -> FeedType.Top
            item.video != null -> FeedType.Video
            item.medias?.size == 1 -> FeedType.SingleMedia
            (item.medias?.size ?: 0) > 1 -> FeedType.MultiMedia
            else -> FeedType.PlainText
        }
    }
}

internal val CardHorizontalSpacing = 12.dp

internal val DefaultCardPaddings = PaddingValues(horizontal = CardHorizontalSpacing)

/** The default amount of time that [FeedVideoPreview] should be considered visible. */
private const val VIDEO_MIN_VISIBLE_DURATION_MS = 500L

fun Modifier.cardBottomDivider(
    color: Color,
    horizontalSpacing: Dp = CardHorizontalSpacing,
    thickness: Dp = DividerDefaults.Thickness,
): Modifier = this.drawWithCache {
    onDrawBehind {
        drawLine(
            color = color,
            strokeWidth = thickness.toPx(),
            start = Offset(horizontalSpacing.toPx(), size.height),
            end = Offset(size.width - horizontalSpacing.toPx(), size.height - thickness.toPx() / 2),
        )
    }
}

@Composable
fun Card(
    modifier: Modifier = Modifier,
    header: @Composable ColumnScope.() -> Unit = {},
    content: @Composable ColumnScope.() -> Unit = {},
    action: @Composable (ColumnScope.() -> Unit)? = null,
    onClick: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null,
    indication: Indication? = LocalIndication.current,
    contentPadding: PaddingValues = DefaultCardPaddings,
) {
    val interactionSource = remember { MutableInteractionSource() }
    Column(
        modifier = modifier
            .block {
                if (onLongClick != null) {
                    combinedClickable(
                        interactionSource = interactionSource,
                        indication = indication,
                        onClick = { onClick?.invoke() },
                        onLongClick = onLongClick,
                    )
                } else {
                    onClick?.let {
                        clickable(
                            interactionSource = interactionSource,
                            indication = indication,
                            onClick = it,
                        )
                    }
                }
            }
            .padding(vertical = 11.dp)
            .padding(contentPadding)
    ) {
        CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onSurface) {
        ProvideTextStyle(
            value = LocalTextStyle.current.copy(color = MaterialTheme.colorScheme.onSurface),
        ) {
        header()

        Column(
            verticalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.padding(top = 5.dp),
            content = content
        )

        action?.invoke(this)
        }
        }
    }
}

@Composable
fun MediaSizeBadge(
    modifier: Modifier = Modifier,
    size: Int,
    backgroundColor: Color = Color.Black.copy(0.5f),
    contentColor: Color = Color.White,
) {
    Row(
        modifier = modifier
            .background(color = backgroundColor, shape = MaterialTheme.shapes.extraSmall)
            .padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(
            imageVector = Icons.Rounded.PhotoSizeSelectActual,
            contentDescription = null,
            tint = contentColor,
            modifier = Modifier.size(12.dp)
        )
        Text(text = size.toString(), fontSize = 12.sp, color = contentColor)
    }
}

const val ThreadTitleAnnotationTag = "m3e_thread_title"

fun buildThreadContent(
    title: String?,
    abstractText: String,
    tabName: String? = null,
    isGood: Boolean = false
): AnnotatedString = buildAnnotatedString {
    val colorScheme = ThemeUtil.currentColorScheme()
    val showTitle = !title.isNullOrBlank()
    val showAbstract = abstractText.isNotBlank()

    if (showTitle) {
        withStyle(
            style = SpanStyle(
                fontSize = 15.sp, // Compact feed title size
                fontWeight = FontWeight.Bold
            )
        ) {
            if (isGood) {
                withStyle(style = SpanStyle(color = colorScheme.tertiary)) {
                    append(App.INSTANCE.getString(R.string.tip_good))
                }
                append(" ")
            }

            if (!tabName.isNullOrBlank()) {
                append(tabName)
                append(" | ")
            }

            val titleStart = length
            append(title)
            addStringAnnotation(ThreadTitleAnnotationTag, "", titleStart, length)
        }
    }
    if (showTitle && showAbstract) {
        append('\n')
    }
    if (showAbstract) {
        append(abstractText.emoticonString)
    }
}

@Composable
fun FeedCardPlaceholder() {
    val indentContent = !com.huanchengfly.tieba.post.core.ui.context.LocalUISettings.current.fullWidthContent
    val contentIndent = if (indentContent) {
        com.huanchengfly.tieba.post.core.designsystem.theme.M3EFeedTokens.contentStartIndent(false, avatarWidth = Sizes.Small, avatarGap = 10.dp)
    } else 0.dp

    Card(
        header = { UserHeaderPlaceholder(avatarSize = Sizes.Small) },
        content = {
            Column(
                modifier = Modifier.padding(start = contentIndent),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = "TitlePlaceholder",
                    style = MaterialTheme.typography.titleMedium,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.placeholder(highlight = PlaceholderHighlight.fade())
                )

                Text(
                    text = "Text",
                    style = MaterialTheme.typography.bodyLarge,
                    fontSize = 15.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .fillMaxWidth()
                        .placeholder(highlight = PlaceholderHighlight.fade())
                )
            }
        },
        action = {
            Row(modifier = Modifier.padding(start = contentIndent).fillMaxWidth()) {
                repeat(3) {
                    ActionBtnPlaceholder(
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    )
}

@Composable
fun ForumInfoChip(
    modifier: Modifier = Modifier,
    forumName: String,
    avatarUrl: String? = null,
    transitionKey: String? = null,
    onClick: () -> Unit
) {
    Row(
        modifier = modifier
            .heightIn(min = 24.dp)
            .clip(CircleShape)
            .background(color = MaterialTheme.colorScheme.secondaryContainer)
            .clickable(onClick = onClick)
            .padding(start = 3.dp, end = 9.dp, top = 3.dp, bottom = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        avatarUrl?.let {
            Avatar(
                data = avatarUrl,
                size = 18.dp,
                modifier = Modifier.sharedForumAvatar(transitionKey),
                shape = CircleShape
            )
        }
        Text(
            text = stringResource(id = R.string.title_forum_name, forumName),
            color = MaterialTheme.colorScheme.onSecondaryContainer,
            maxLines = 1,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Medium,
            ),
        )
    }
}

@Composable
private fun MediaPlaceholder(
    icon: @Composable BoxScope.() -> Unit,
    text: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
) {
    ProvideContentColorTextStyle(
        contentColor = MaterialTheme.colorScheme.onSurface,
        textStyle = MaterialTheme.typography.labelMedium
    ) {
        Row(
            modifier = modifier
                .clip(RoundedCornerShape(12.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                .onNotNull(onClick) {
                    clickable(onClick = it)
                }
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(modifier = Modifier.size(16.dp), content = icon)
            text()
        }
    }
}

const val MAX_PHOTO_IN_ROW = 3

val singleMediaFraction: Float
    @Composable @ReadOnlyComposable get() = if (isWindowWidthCompact()) 1.0f else 0.5f

@Composable
fun ThreadMedia(
    modifier: Modifier = Modifier,
    forumId: Long,
    forumName: String,
    threadId: Long,
    medias: List<Media> = persistentListOf(),
    videoInfo: ImmutableHolder<VideoInfo>? = null,
) {
    if (medias.isEmpty() && videoInfo == null) return

    val context = LocalContext.current
    val habitSettings = LocalHabitSettings.current
    val mediaCount = medias.size
    val isSinglePhoto = mediaCount == 1

    Box(modifier = modifier) {
        if (videoInfo != null) {
            if (habitSettings.hideMedia) {
                MediaPlaceholder(
                    icon = {
                        Icon(
                            imageVector = Icons.Rounded.OndemandVideo,
                            contentDescription = stringResource(id = MediaUiR.string.desc_video)
                        )
                    },
                    text = {
                        Text(text = stringResource(id = MediaUiR.string.desc_video))
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            } else {
                FeedVideoPreview(
                    modifier = Modifier
                        .fillMaxWidth(singleMediaFraction)
                        .aspectRatio(ratio = max(videoInfo.item.aspectRatio(), 16f / 9))
                        .clip(RoundedCornerShape(12.dp)),
                    url = videoInfo.item.videoUrl,
                    thumbnailUrl = videoInfo.item.thumbnailUrl,
                    mediaId = videoInfo.item.videoMD5,
                    onClick = { positionMs ->
                        VideoViewActivity.launch(context, videoInfo.item, positionMs)
                    }
                )
            }
        } else {
            if (habitSettings.hideMedia) {
                val coroutineScope = rememberCoroutineScope()
                MediaPlaceholder(
                    icon = {
                        Icon(
                            imageVector = if (isSinglePhoto) Icons.Rounded.Photo else Icons.Rounded.PhotoLibrary,
                            contentDescription = stringResource(id = R.string.desc_image)
                        )
                    },
                    text = {
                        Text(text = stringResource(id = R.string.btn_open_photos, mediaCount))
                    },
                    modifier = Modifier.fillMaxWidth(),
                    onClick = {
                        val data = getPhotoViewData(medias, forumId, forumName, threadId, index = 0)
                        coroutineScope.emitGlobalEvent(GlobalEvent.ThreadPhotoViewForResult(data))
                    }
                )
            } else if (medias.first().isExpired) {
                ErrorImage(tip = stringResource(R.string.desc_expired_image))
            } else {
                val hasMoreMedia = medias.size > MAX_PHOTO_IN_ROW
                val mediaWidthFraction = if (isSinglePhoto) singleMediaFraction else 1f

                Box(
                    modifier = Modifier
                        .fillMaxWidth(mediaWidthFraction)
                        .aspectRatio(if (isSinglePhoto) 2.1f else 3.2f)
                ) {
                    Row(
                        modifier = Modifier
                            .matchParentSize()
                            .clip(RoundedCornerShape(12.dp)),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        for (index in 0 until min(medias.size, MAX_PHOTO_IN_ROW)) {
                            Box(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .weight(1f),
                                contentAlignment = Alignment.TopEnd
                            ) {
                                NetworkImage(
                                    modifier = Modifier.matchParentSize(),
                                    imageUrl = medias[index].getPicUrl(habitSettings.imageLoadType),
                                    dimensions = IntSize(width = medias[index].width, height = medias[index].height),
                                    photoViewDataProvider = {
                                        getPhotoViewData(
                                            medias = medias.toImmutableList(),
                                            forumId = forumId,
                                            forumName = forumName,
                                            threadId = threadId,
                                            index = index
                                        )
                                    },
                                )
                                if (medias[index].isLongPic == 1) {
                                    LongPicChip(modifier = Modifier.padding(6.dp))
                                }
                            }
                        }
                    }
                    if (hasMoreMedia) {
                        MediaSizeBadge(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(8.dp),
                            size = medias.size,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LongPicChip(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .background(
                color = MaterialTheme.colorScheme.secondaryContainer,
                shape = MaterialTheme.shapes.extraSmall
            )
            .padding(4.dp)
    ) {
        Text(
            text = stringResource(R.string.tip_long_pic),
            color = MaterialTheme.colorScheme.onSecondaryContainer,
            style = MaterialTheme.typography.bodyMedium
        )
    }
}

@Composable
fun OriginThreadCard(
    originThreadInfo: ImmutableHolder<OriginThreadInfo>,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    val imageLoadType = LocalHabitSettings.current.imageLoadType
    val contentRenders = remember(originThreadInfo.item.tid) {
        originThreadInfo.get { content.buildRenders(imageLoadType) }
    }

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .onNotNull(onClick) { clickable(onClick = it) }
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Column {
            contentRenders.fastForEach {
                it.Render()
            }
        }
        ThreadMedia(
            forumId = originThreadInfo.get { fid },
            forumName = originThreadInfo.get { fname },
            threadId = originThreadInfo.get { tid.toLong() },
            medias = originThreadInfo.item.media,
            videoInfo = originThreadInfo.get { video_info }?.wrapImmutable()
        )
    }
}

@Composable
fun FeedCard(
    thread: ThreadItem,
    onClick: (ThreadItem) -> Unit,
    onLike: (ThreadItem) -> Unit,
    modifier: Modifier = Modifier,
    onClickReply: (ThreadItem) -> Unit = onClick,
    onClickUser: (ThreadItem) -> Unit = {},
    onClickForum: ((ThreadItem) -> Unit)? = null, // Parse Null to Hide ForumInfo
    onClickOriginThread: (OriginThreadInfo) -> Unit = {},
    cardDivider: Boolean = false,
    onLongClick: (() -> Unit)? = null,
    sharedBoundsKey: String? = null,
    containerShape: androidx.compose.ui.graphics.Shape = MaterialTheme.shapes.medium,
    containerColor: Color? = null,
    readState: ThreadReadUiState? = null,
    dislikeAction: (@Composable RowScope.() -> Unit)? = null,
) {
    val context = LocalContext.current
    val (forumId, forumName, forumAvatar) = thread.simpleForum
    val feedHeroScope = LocalFeedHeroScope.current
    val userTransitionKey = remember(feedHeroScope, thread.id, thread.author.id) {
        HeroTransitionKeys.feedUser(feedHeroScope, thread.id, thread.author.id)
    }
    val forumTransitionKey = remember(feedHeroScope, thread.id, forumName) {
        HeroTransitionKeys.feedForum(feedHeroScope, thread.id, forumName)
    }
    val resolvedCardBoundsKey = sharedBoundsKey ?: HeroTransitionKeys.threadCardContainer(thread.id)

    val indentContent = !com.huanchengfly.tieba.post.core.ui.context.LocalUISettings.current.fullWidthContent
    val contentIndent = if (indentContent) {
        com.huanchengfly.tieba.post.core.designsystem.theme.M3EFeedTokens.contentStartIndent(false, avatarWidth = 32.dp, avatarGap = 10.dp)
    } else 0.dp

    Card(
        header = {
            SharedTransitionUserHeader(
                user = thread.author,
                extraKey = userTransitionKey,
                desc = remember(thread.lastTimeMill) { DateTimeUtils.getRelativeTimeString(context, thread.lastTimeMill) },
                onClick = { onClickUser(thread) },
                content = {
                    if (thread.isGood) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.tertiaryContainer,
                            contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                            modifier = Modifier.padding(end = 6.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.tip_good),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                            )
                        }
                    }
                    dislikeAction?.invoke(this)
                }
            )
        },
        content = {
            Column(modifier = Modifier.padding(start = contentIndent)) {
                if (!thread.content.isNullOrEmpty()) {
                    val dimTitleColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.84f)
                    val displayContent = remember(thread.content, readState?.titleVisual, dimTitleColor) {
                        if (readState?.titleVisual == ThreadTitleVisual.Dimmed) {
                            dimThreadTitle(thread.content, dimTitleColor)
                        } else {
                            thread.content
                        }
                    }
                    PbContentText(
                        text = displayContent,
                        modifier = Modifier.fillMaxWidth(),
                        fontSize = 14.sp,
                        lineSpacing = 0.6.sp,
                        overflow = TextOverflow.Ellipsis,
                        maxLines = 3,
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

                thread.originThreadInfo?.let {
                    OriginThreadCard(
                        originThreadInfo = it,
                        modifier = Modifier.fillMaxWidth(),
                        onClick = { onClickOriginThread(it.item) },
                    )
                }
            }
        },
        action = {
            Row(
                modifier = Modifier.padding(start = contentIndent).fillMaxWidth().padding(top = 6.dp).heightIn(min = 26.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(modifier = Modifier.weight(1.0f)) {
                    if (onClickForum != null) {
                        ForumInfoChip(
                            forumName = forumName,
                            avatarUrl = forumAvatar,
                            transitionKey = forumTransitionKey,
                            onClick = { onClickForum(thread) }
                        )
                    }
                }

                if (readState?.newReplyBadge != null) {
                    M3EPillTag(
                        text = readState.newReplyBadge,
                        modifier = Modifier.padding(end = 6.dp),
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                }

                ThreadActionButtonRow(
                    shares = thread.shareNum,
                    replies = thread.replyNum,
                    likes = thread.like.count,
                    liked = thread.like.liked,
                    onShareClicked = {
                        val userName = thread.author.name
                        TiebaUtil.shareThread(context, thread.title, thread.id, userName)
                    },
                    onReplyClicked = if (LocalHabitSettings.current.hideReply) {
                        null
                    } else {
                        { onClickReply(thread) }
                    },
                    onAgreeClicked = { onLike(thread) }
                )
            }
        },
        onClick = { onClick(thread) },
        onLongClick = onLongClick,
        // Suppress Card ripple state-layer so neither the open sharedBounds snapshot nor the
        // return landing frame ever retains a lingering grayish-blue tint over m3eCardContainer.
        indication = null,
        modifier = modifier
            // Official Jetpack Compose sharedBounds: attached ONLY to the single FeedCard matching
            // activeThreadCardKey; cross-dissolves at z=5f over ThreadPage's opaque solid shell (z=4f).
            .threadContainerSharedBounds(candidateCardKey = resolvedCardBoundsKey)
            // Surface background MUST live INSIDE the sharedBounds content (after it) so it is recorded
            // in the shared element layer and drawn in-place after detach, never dropped outside the layer.
            .clip(containerShape)
            .background(containerColor ?: MaterialTheme.colorScheme.m3eCardContainer, containerShape)
            .onCase(cardDivider) { cardBottomDivider(DividerDefaults.color) },
    )
}

private fun dimThreadTitle(content: AnnotatedString, color: Color): AnnotatedString {
    val ranges = content.getStringAnnotations(ThreadTitleAnnotationTag, 0, content.length)
    if (ranges.isEmpty()) return content
    return buildAnnotatedString {
        append(content)
        ranges.forEach { range ->
            addStyle(SpanStyle(color = color), range.start, range.end)
        }
    }
}

@Composable
@NonRestartableComposable
fun FeedVideoShutter(
    thumbnailUrl: String,
    modifier: Modifier = Modifier,
    isPipMode: Boolean = false,
    contentScale: ContentScale = ContentScale.Crop,
) {
    if (!isPipMode) {
        VideoThumbnail(modifier = modifier.fillMaxSize(), thumbnailUrl, contentScale)
    } else {
        Box(
            modifier = modifier.fillMaxSize().background(Color.Black),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.PictureInPictureAlt,
                contentDescription = stringResource(MediaUiR.string.btn_picture_in_picture),
                modifier = Modifier.size(Sizes.Large),
                tint = Color.White
            )
        }
    }
}

@Composable
private fun FeedVideoPreview(
    url: String,
    thumbnailUrl: String,
    mediaId: String,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
    onClick: (positionMs: Long) -> Unit = {},
) {
    val previewState = LocalVideoPreviewState.current
    var player by remember { mutableStateOf<ExoPlayer?>(null) }
    var isFullyVisible by remember { mutableStateOf(false) }

    val shutter = remember {
        movableContentOf<Boolean> { FeedVideoShutter(thumbnailUrl, isPipMode = it, contentScale = contentScale) }
    }

    Box(
        modifier = modifier
            .onNotNull(previewState) {
                onVisibilityChanged(
                    minDurationMs = VIDEO_MIN_VISIBLE_DURATION_MS,
                    minFractionVisible = 1f, // 100%
                    callback = { isFullyVisible = it }
                )
            }
            .clickableNoIndication {
                previewState?.onEnterVideoView(mediaId)
                onClick(MediaUtil.getCurrentPositionMs(player))
            },
    ) {
        if (previewState == null || previewState.isInVideoViewMode) {
            shutter(previewState?.videoViewMediaId == mediaId && previewState.isInPipMode)
            return@Box
        }

        if (player != null) {
            PreviewVideoPlayer(
                player = player,
                modifier = Modifier.matchParentSize(),
                contentScale = contentScale,
                shutter = { shutter(false) },
            )
        } else {
            shutter(false)
        }

        LaunchedEffect(isFullyVisible) {
            if (!isFullyVisible) return@LaunchedEffect
            player = player ?: previewState.preparePreview(url, mediaId)
            previewState.play(mediaId, player)
        }

        if (isFullyVisible && player != null) {
            DisposableEffect(player) {
                onDispose {
                    previewState.disposePreview(mediaId, player)
                    player = null
                }
            }
        }
    }
}

@Composable
private fun ActionBtnPlaceholder(
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = Modifier
            .padding(vertical = 16.dp)
            .then(modifier),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        Text(
            text = "Button",
            style = MaterialTheme.typography.labelLarge,
            modifier = Modifier.placeholder(highlight = PlaceholderHighlight.fade())
        )
    }
}

@Preview("FeedCardPreview")
@Composable
private fun FeedCardPreview() = TiebaLiteTheme {
    Surface {
        FeedCard(
            thread = ThreadItem(
                author = Author(0, name = "FeedCardPreview", avatarUrl = ""),
                title = "预览",
                lastTimeMill = System.currentTimeMillis(),
                replyNum = 99999,
                shareNum = 20,
                simpleForum = SimpleForum(-1, "Test", "")
            ),
            onClick = {},
            onLike = {},
        )
    }
}