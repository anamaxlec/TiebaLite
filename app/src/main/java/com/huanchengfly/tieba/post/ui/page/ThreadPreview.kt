package com.huanchengfly.tieba.post.ui.page

import com.huanchengfly.tieba.post.ui.models.ThreadItem
import kotlinx.serialization.Serializable

/**
 * Lightweight, serializable snapshot of a thread card at tap time.
 *
 * Carried inside [Destination.Thread] so that ThreadPage can render the REAL 1L main post
 * (title, author avatar/nickname/time, abstract, cached first image and forum pill) on frame 0
 * before the network `pbPage` response arrives — never a blank grey box or centered loading dot.
 *
 * Only small strings / URLs are stored (no Bitmaps, no complex objects), safe for Nav3 saved state.
 */
@Serializable
data class ThreadPreview(
    val title: String? = null,
    val authorName: String? = null,
    val avatarUrl: String? = null,
    val replyTime: String? = null,
    val abstractText: String? = null,
    val firstImageUrl: String? = null,
    val firstImageWidth: Int = 0,
    val firstImageHeight: Int = 0,
    val forumName: String? = null,
    val forumAvatarUrl: String? = null,
    val cardKey: String? = null,
) {
    val hasRichContent: Boolean
        get() = !title.isNullOrBlank() || !abstractText.isNullOrBlank() || !firstImageUrl.isNullOrBlank()

    companion object {
        /**
         * Pure mapping from feed [ThreadItem] to [ThreadPreview].
         *
         * Feed `content` is built by `buildThreadContent(title, abstractText, tabName, isGood)` as
         * `"[title line]\n[abstract]"`. We extract the pure abstract text cleanly so ThreadPage's 1L
         * preview renders the abstract body without duplicating the title line.
         */
        fun resolvePreviewImageUrl(
            srcPic: String,
            smallPicUrl: String,
            loadType: Int,
            isMeteredNetwork: Boolean = false,
        ): String {
            // Mirrors ImageUtil.getThumbnail without touching App.INSTANCE singletons:
            // SMART_ORIGIN(0) & ALL_ORIGIN(2) use srcPic (srcPic empty or SMART_LOAD(1)/metered -> smallPicUrl).
            val loadWorst = when (loadType) {
                0 -> isMeteredNetwork
                1 -> true
                else -> false
            }
            val url = if (srcPic.isEmpty() || loadWorst) smallPicUrl else srcPic
            return url
        }

        fun fromThread(
            thread: ThreadItem,
            replyTime: String? = null,
            cardKey: String? = null,
            imageLoadType: Int = 0,
            isMeteredNetwork: Boolean = false,
        ): ThreadPreview {
            val (forumId, forumName, forumAvatar) = thread.simpleForum
            return ThreadPreview(
                title = thread.title.takeIf { it.isNotBlank() },
                authorName = thread.author.name.takeIf { it.isNotBlank() },
                avatarUrl = thread.author.avatarUrl.takeIf { it.isNotBlank() },
                replyTime = replyTime?.takeIf { it.isNotBlank() },
                abstractText = extractAbstract(thread.content?.toString(), thread.title),
                firstImageUrl = thread.medias?.firstOrNull()?.let { media ->
                    // SMART_ORIGIN (0) resolves to `srcPic` medium URL — the exact thumbnail URL that
                    // FeedCard renders over Wi-Fi by default, guaranteeing a Coil memory-cache hit.
                    resolvePreviewImageUrl(media.srcPic, media.bigPic, imageLoadType, isMeteredNetwork)
                        .ifEmpty { media.originPic.orEmpty() }
                        .takeIf { it.isNotBlank() }
                },
                firstImageWidth = thread.medias?.firstOrNull()?.width ?: 0,
                firstImageHeight = thread.medias?.firstOrNull()?.height ?: 0,
                forumName = forumName.takeIf { it.isNotBlank() },
                forumAvatarUrl = forumAvatar?.takeIf { it.isNotBlank() },
                cardKey = cardKey,
            )
        }

        fun extractAbstract(feedContent: String?, title: String?): String? {
            if (feedContent.isNullOrBlank()) return null
            val trimmed = feedContent.trim()
            if (trimmed.isEmpty()) return null
            val newline = trimmed.indexOf('\n')
            val candidate = if (newline >= 0) {
                trimmed.substring(newline + 1).trim()
            } else if (!title.isNullOrBlank() && trimmed.startsWith(title)) {
                trimmed.removePrefix(title).trimStart(' ', '|', '丨')
            } else {
                trimmed
            }
            // If content had no separate abstract line (only title line), avoid repeating the title as body.
            if (candidate.isEmpty()) return null
            if (!title.isNullOrBlank() && candidate == title) return null
            return candidate
        }
    }
}
