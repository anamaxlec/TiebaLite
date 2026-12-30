package com.huanchengfly.tieba.post.core.ui.animation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import coil3.memory.MemoryCache
import java.util.concurrent.ConcurrentHashMap

/**
 * Pure, deterministic, instance-unique transition key builders for shared Hero avatar transitions.
 *
 * Every source node in the app must use one of these instance-scoped keys rather than a bare
 * `forumName` or `uid`, guaranteeing that even when the same forum or user appears multiple times
 * on screen (e.g. a pinned pill + 4 feed cards for the same forum), keys never collide.
 */
object HeroTransitionKeys {
    fun pinnedForum(forumId: Long, forumName: String): String =
        "pinned_forum_${forumId}_${forumName}"

    fun feedForum(scope: String, threadId: Long, forumName: String): String =
        "${scope}_feed_${threadId}_forum_${forumName}"

    fun feedUser(scope: String, threadId: Long, uid: Long): String =
        "${scope}_feed_${threadId}_user_${uid}"

    fun postUser(postId: Long, uid: Long): String =
        "post_${postId}_user_${uid}"

    fun subPostUser(subPostId: Long, uid: Long): String =
        "subpost_${subPostId}_user_${uid}"

    fun threadForum(threadId: Long, forumName: String): String =
        "thread_${threadId}_forum_${forumName}"

    fun searchForum(scope: String, forumId: Long, index: Int = 0): String =
        "search_${scope}_forum_${forumId}_${index}"

    fun searchThreadForum(listKey: Any, forumName: String): String =
        "search_thread_${listKey}_forum_${forumName}"

    fun searchThreadUser(listKey: Any, uid: Long): String =
        "search_thread_${listKey}_user_${uid}"

    fun searchUser(uid: Long, index: Int = 0): String =
        "search_user_${uid}_${index}"

    fun historyForum(id: Long, index: Int = 0): String =
        "history_forum_${id}_${index}"

    fun historyUser(uid: Long, index: Int = 0): String =
        "history_user_${uid}_${index}"

    fun threadCardContainer(threadId: Long): String = "thread_card_container_$threadId"

    fun threadCardAvatar(cardKey: String): String = "${cardKey}_avatar"
}

/**
 * Coordinates which single source/target Hero avatar key is allowed to attach
 * `Modifier.sharedElement` at any given moment.
 *
 * Invariant: at most ONE forum key and ONE user key are active simultaneously, and every source
 * key is instance-unique. Non-matching items never attach `sharedElement`, making duplicate-key
 * return flickering structurally impossible.
 */
@Stable
class HeroTransitionCoordinator {
    var activeForumKey: String? by mutableStateOf(null)
        private set

    var activeUserKey: String? by mutableStateOf(null)
        private set

    private val avatarCacheKeys = ConcurrentHashMap<String, MemoryCache.Key>()

    fun activateForum(key: String?, sourceCacheKey: MemoryCache.Key? = null) {
        if (!key.isNullOrEmpty() && sourceCacheKey != null) {
            avatarCacheKeys[key] = sourceCacheKey
        }
        activeForumKey = key?.takeIf { it.isNotEmpty() }
        activeThreadCardKey = null
        activeThreadAvatarKey = null
    }

    fun activateUser(key: String?, sourceCacheKey: MemoryCache.Key? = null) {
        if (!key.isNullOrEmpty() && sourceCacheKey != null) {
            avatarCacheKeys[key] = sourceCacheKey
        }
        activeUserKey = key?.takeIf { it.isNotEmpty() }
        activeThreadCardKey = null
        activeThreadAvatarKey = null
    }

    fun isForumActive(key: String?): Boolean = !key.isNullOrEmpty() && activeForumKey == key

    fun isUserActive(key: String?): Boolean = !key.isNullOrEmpty() && activeUserKey == key

    fun recordAvatarCacheKey(url: String?, cacheKey: MemoryCache.Key?) {
        if (!url.isNullOrEmpty() && cacheKey != null) {
            avatarCacheKeys[url] = cacheKey
            canonicalAvatarKey(url)?.let { avatarCacheKeys[it] = cacheKey }
        }
    }

    fun lookupAvatarCacheKey(keyOrUrl: String?): MemoryCache.Key? {
        if (keyOrUrl.isNullOrEmpty()) return null
        return avatarCacheKeys[keyOrUrl]
            ?: canonicalAvatarKey(keyOrUrl)?.let { avatarCacheKeys[it] }
    }

    companion object {
        /**
         * Normalizes Tieba avatar URLs / portraits across feed & pbPage API variants
         * (different `?t=` timestamps, `http` vs `https`, `portrait` vs `portraith`) so the
         * already-decoded bitmap is reused with zero placeholder flash on preview -> loaded swap.
         */
        fun canonicalAvatarKey(urlOrPortrait: String?): String? {
            if (urlOrPortrait.isNullOrBlank()) return null
            val trimmed = urlOrPortrait.trim()
                .substringBefore('?')
                .substringBefore('#')
                .trimEnd('/')
            if (trimmed.isEmpty()) return null
            val itemMarker = "/item/"
            val idx = trimmed.lastIndexOf(itemMarker)
            val id = if (idx >= 0) {
                trimmed.substring(idx + itemMarker.length)
            } else if (!trimmed.contains('/')) {
                trimmed
            } else {
                return null
            }
            return id.takeIf { it.isNotEmpty() }?.let { "portrait:$it" }
        }

        private val IMAGE_EXTENSIONS = setOf(".jpg", ".jpeg", ".png", ".webp", ".gif", ".bmp")

        /**
         * Strips query params, fragments and common image extensions so `.jpg` vs `.webp`
         * variants of the same Tieba photo share one memory-cache bridge entry.
         */
        fun canonicalPicId(picId: String?): String? {
            if (picId.isNullOrBlank()) return null
            var cleaned = picId.trim()
                .substringBefore('?')
                .substringBefore('#')
                .substringAfterLast('/')
            if (cleaned.isEmpty()) return null
            val lower = cleaned.lowercase()
            for (ext in IMAGE_EXTENSIONS) {
                if (lower.endsWith(ext) && cleaned.length > ext.length) {
                    cleaned = cleaned.dropLast(ext.length)
                    break
                }
            }
            return cleaned.takeIf { it.isNotEmpty() }
        }

        fun canonicalPicIdFromUrl(url: String?): String? {
            if (url.isNullOrBlank()) return null
            return canonicalPicId(url)
        }
    }

    /**
     * Image memory-cache bridge across different URL forms of the same photo (e.g. feed thumbnail
     * `srcPic` vs thread inline `bigCdnSrc` vs size-suffixed Coil cache keys). Indexed by BOTH full
     * URL and photo `picId` so feed thumbnails, preview images and thread inline pictures hit the
     * exact same already-decoded bitmap with zero placeholder flash and zero crossfade.
     */
    private val picCacheKeys = ConcurrentHashMap<String, MemoryCache.Key>()
    private val picIdByUrl = ConcurrentHashMap<String, String>()

    fun recordPicCacheKey(url: String?, picId: String?, cacheKey: MemoryCache.Key?) {
        if (cacheKey == null) return
        val normalizedId = canonicalPicId(picId) ?: canonicalPicIdFromUrl(url)
        if (!url.isNullOrEmpty()) {
            picCacheKeys[url] = cacheKey
            if (normalizedId != null) {
                picIdByUrl[url] = normalizedId
                picCacheKeys["id:$normalizedId"] = cacheKey
            }
        }
        if (normalizedId != null) {
            picCacheKeys["id:$normalizedId"] = cacheKey
        }
    }

    fun lookupPicCacheKey(url: String?, picId: String?): MemoryCache.Key? {
        val normalizedId = canonicalPicId(picId) ?: canonicalPicIdFromUrl(url)
        if (normalizedId != null) {
            picCacheKeys["id:$normalizedId"]?.let { return it }
        }
        if (!url.isNullOrEmpty()) {
            picCacheKeys[url]?.let { return it }
            picIdByUrl[url]?.let { pid -> picCacheKeys["id:$pid"]?.let { return it } }
        }
        return null
    }

    fun clearForumIfIdle(currentForumKey: String?) {
        activeForumKey = currentForumKey?.takeIf { it.isNotEmpty() }
    }

    fun clearUserIfIdle(currentUserKey: String?) {
        activeUserKey = currentUserKey?.takeIf { it.isNotEmpty() }
    }

    /**
     * Single instance gate for the official sharedBounds thread container transition:
     * at most ONE source FeedCard key and ONE target avatar key are active simultaneously.
     */
    var activeThreadCardKey: String? by mutableStateOf(null)
        private set

    var activeThreadAvatarKey: String? by mutableStateOf(null)
        private set

    fun activateThread(cardKey: String?, avatarKey: String?) {
        activeThreadCardKey = cardKey?.takeIf { it.isNotEmpty() }
        activeThreadAvatarKey = avatarKey?.takeIf { it.isNotEmpty() }
    }

    fun isThreadCardActive(key: String?): Boolean = !key.isNullOrEmpty() && activeThreadCardKey == key

    fun isThreadAvatarActive(key: String?): Boolean = !key.isNullOrEmpty() && activeThreadAvatarKey == key

    fun clearThreadIfIdle(currentCardKey: String?, currentAvatarKey: String?) {
        activeThreadCardKey = currentCardKey?.takeIf { it.isNotEmpty() }
        activeThreadAvatarKey = currentAvatarKey?.takeIf { it.isNotEmpty() }
    }
}

val LocalHeroTransitionCoordinator = staticCompositionLocalOf<HeroTransitionCoordinator?> { null }

/**
 * Scope prefix distinguishing feed lists that may display the same thread simultaneously
 * (e.g. inside `HorizontalPager` tabs on Home or Explore).
 */
val LocalFeedHeroScope = compositionLocalOf { "feed" }

@Composable
fun rememberHeroTransitionCoordinator(): HeroTransitionCoordinator = remember {
    HeroTransitionCoordinator()
}
