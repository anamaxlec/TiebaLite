package com.huanchengfly.tieba.post.ui.page.user

import androidx.compose.runtime.Immutable
import androidx.compose.ui.Modifier
import com.huanchengfly.tieba.post.core.ui.animation.localSharedAvatarElement
import java.util.Objects

/** 用户头像过渡动画唯一标识键 */
@Immutable
@JvmInline
value class UserAvatarSharedBoundsKey(val value: Int) {

    /**
     * @param uid 用户ID
     * @param extraKey 额外标识键. 确保推荐页, 搜索页中包含多个相同用户时过渡动画的唯一性
     * */
    constructor(uid: Long, extraKey: Any?): this(Objects.hash(uid, extraKey?.toString()))
}

/** 用户昵称过渡动画唯一标识键 */
@Immutable
@JvmInline
value class UserNicknameSharedBoundsKey(val value: Int) {

    /**
     * @param nickname 用户昵称
     * @param extraKey 额外标识键. 确保推荐页, 搜索页中包含多个相同用户时过渡动画的唯一性
     * */
    constructor(nickname: String, extraKey: Any?): this(Objects.hash(nickname, extraKey?.toString()))
}

/** 用户名过渡动画唯一标识键 */
@Immutable
@JvmInline
value class UsernameSharedBoundsKey(val value: Int) {

    /**
     * @param name 用户名
     * @param extraKey 额外标识键. 确保推荐页, 搜索页中包含多个相同用户时过渡动画的唯一性
     * */
    constructor(name: String, extraKey: Any?): this(Objects.hash(name, extraKey?.toString()))
}

/**
 * Circular Hero transition for user avatars across Feed / Thread / SubPosts / Search / History -> UserProfile.
 * Uses strict `CircleShape` overlay clipping and expressive spring motion with zero text distortion.
 */
fun Modifier.sharedUserAvatar(
    uid: Long,
    extraKey: Any? = null
) = this.localSharedAvatarElement(
    key = UserAvatarSharedBoundsKey(uid = uid, extraKey = extraKey)
)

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
