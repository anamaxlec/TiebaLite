package com.huanchengfly.tieba.post.ui.page.user

import androidx.compose.runtime.Immutable
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import com.huanchengfly.tieba.post.core.ui.animation.LocalHeroTransitionCoordinator
import com.huanchengfly.tieba.post.core.ui.animation.localSharedAvatarElement

/** 用户头像过渡动画唯一标识键（使用完整字符串避免 32-bit hash 碰撞） */
@Immutable
@JvmInline
value class UserAvatarSharedBoundsKey(val value: String) {

    constructor(uid: Long, extraKey: Any?) : this(
        if (extraKey != null) "user\u0000$uid\u0000$extraKey" else "user\u0000$uid"
    )
}

/** 用户昵称过渡动画唯一标识键 */
@Immutable
@JvmInline
value class UserNicknameSharedBoundsKey(val value: String) {

    constructor(nickname: String, extraKey: Any?) : this(
        if (extraKey != null) "user_nick\u0000$nickname\u0000$extraKey" else "user_nick\u0000$nickname"
    )
}

/** 用户名过渡动画唯一标识键 */
@Immutable
@JvmInline
value class UsernameSharedBoundsKey(val value: String) {

    constructor(name: String, extraKey: Any?) : this(
        if (extraKey != null) "username\u0000$name\u0000$extraKey" else "username\u0000$name"
    )
}

/**
 * Instance-scoped circular Hero transition for user avatars across Feed / Thread / SubPosts /
 * Search / History -> UserProfile.
 *
 * Only attaches `Modifier.sharedElement` when [transitionKey] is non-null AND matches the single
 * active key in [LocalHeroTransitionCoordinator]. All other visible avatars for the same user
 * remain plain modifiers, eliminating duplicate-key flickering on return.
 */
fun Modifier.sharedUserAvatar(
    transitionKey: String?,
    zIndexInOverlay: Float = 2f,
): Modifier = composed {
    if (transitionKey.isNullOrEmpty()) return@composed Modifier
    val coordinator = LocalHeroTransitionCoordinator.current ?: return@composed Modifier
    if (!coordinator.isUserActive(transitionKey)) return@composed Modifier
    localSharedAvatarElement(
        key = UserAvatarSharedBoundsKey(transitionKey),
        isActive = true,
        zIndexInOverlay = zIndexInOverlay,
    )
}

/** Text shared bounds intentionally disabled to avoid awkward stretching/clipping during navigation. */
fun Modifier.sharedUserNickname(
    nickname: String,
    extraKey: Any? = null
) = this

/** Text shared bounds intentionally disabled to avoid awkward stretching/clipping during navigation. */
fun Modifier.sharedUsername(
    username: String,
    extraKey: Any? = null
) = this
