package com.huanchengfly.tieba.post.ui

import androidx.compose.runtime.Immutable
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import com.huanchengfly.tieba.post.core.ui.animation.LocalHeroTransitionCoordinator
import com.huanchengfly.tieba.post.core.ui.animation.localSharedAvatarElement

/**
 * 贴吧头像过渡动画唯一标识键（使用不可见分隔符避免拼接碰撞）
 */
@Immutable
@JvmInline
value class ForumAvatarSharedBoundsKey(val value: String) {

    constructor(forumName: String, extraKey: Any?) : this(
        if (extraKey != null) "forum\u0000$forumName\u0000$extraKey" else "forum\u0000$forumName"
    )
}

/**
 * 贴吧吧名过渡动画唯一标识键（使用不可见分隔符避免拼接碰撞）
 */
@Immutable
@JvmInline
value class ForumTitleSharedBoundsKey(val value: String) {

    constructor(forumName: String, extraKey: Any?) : this(
        if (extraKey != null) "forum_title\u0000$forumName\u0000$extraKey" else "forum_title\u0000$forumName"
    )
}

/**
 * Instance-scoped circular Hero transition for forum avatars.
 *
 * Only attaches `Modifier.sharedElement` when [transitionKey] is non-null AND matches the single
 * active key in [LocalHeroTransitionCoordinator]. All other visible badges for the same forum
 * remain plain modifiers, eliminating duplicate-key flickering on return.
 */
fun Modifier.sharedForumAvatar(
    transitionKey: String?,
    zIndexInOverlay: Float = 2f,
): Modifier = composed {
    if (transitionKey.isNullOrEmpty()) return@composed Modifier
    val coordinator = LocalHeroTransitionCoordinator.current ?: return@composed Modifier
    if (!coordinator.isForumActive(transitionKey)) return@composed Modifier
    localSharedAvatarElement(
        key = ForumAvatarSharedBoundsKey(transitionKey),
        isActive = true,
        zIndexInOverlay = zIndexInOverlay,
    )
}

object SearchToolbarSharedBoundsKey
